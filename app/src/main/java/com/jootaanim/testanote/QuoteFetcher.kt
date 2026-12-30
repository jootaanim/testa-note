package com.jootaanim.testanote

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max

/** 시장 하나의 공개 시세 조회 결과 (실패 시 null — 지어낸 수치는 절대 만들지 않는다). */
data class QuoteFetchResult(
    val quotes: Map<String, LiveQuote>,
    val fetchedAtMillis: Long,
)

/** Yahoo chart 일봉 1개(거래소 현지 날짜 기준). */
data class DailyBar(
    val date: String,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double?,
)

/**
 * 공개 시세 엔드포인트 조회 — 10개국 모두 Yahoo Finance chart JSON API 사용.
 *
 * - URL: https://query1.finance.yahoo.com/v8/finance/chart/{symbol}?interval=1d&range=6mo
 *   (6개월 일봉 — 5·25·75일선과 최근 눌림 저점을 계산하기에 충분한 길이)
 * - 가격: meta.regularMarketPrice(없으면 마지막 일봉 종가), 등락률: meta.regularMarketChangePercent
 * - 일별 종가·고가·저가·거래량으로 테스타 5·25·75 룰을 그 자리에서 다시 계산한다(v1.0.4):
 *   - 정배열(5>25>75, 세 선 우상향) + 종가 5일선 위 → `qualified`
 *   - 손절가 = 최근 10거래일(필요하면 20거래일) 눌림 저점 중 종가 아래 최저 저가
 *   - 목표가 = 진입가 + 3×(진입가 − 손절가)
 * - 거래량 배수: 마지막 거래일 거래량 ÷ 직전 최대 5거래일 평균 거래량
 * - 조회 날짜: meta.regularMarketTime + gmtoffset (거래소 현지 날짜) — 장마감 후면 당일 종가 날짜
 * - 장중 여부: currentTradingPeriod.regular.start ≤ 지금 < end (true 면 "장중", false 면 "당일 종가")
 *
 * 시장의 종목 중 하나라도 실패하면 전체 실패(null)로 처리해, 일부만 새 값으로 섞이지 않게 한다.
 */
object QuoteFetcher {

    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"
    private const val CONNECT_TIMEOUT_MS = 6000
    private const val READ_TIMEOUT_MS = 6000

    /** 5·25·75일선 계산에 필요한 최소 일봉 수(스캐너 tools/scan.py 의 MIN_BARS 와 동일). */
    const val MIN_BARS = 80
    private const val PULLBACK_WINDOW = 10
    private const val PULLBACK_WINDOW_LONG = 20

    /** 테스트 전용 훅 — 실제 네트워크 대신 고정 응답을 돌려준다. 실제 앱에서는 항상 null. */
    internal var testOverride: ((Market, List<StockPick>) -> Map<String, LiveQuote>?)? = null

    internal fun resetTestOverride() {
        testOverride = null
    }

    /** 시장의 모든 종목 시세를 조회한다. 하나라도 실패하면 null. */
    fun fetch(
        market: Market,
        picks: List<StockPick>,
        nowMillis: Long = System.currentTimeMillis(),
    ): QuoteFetchResult? {
        if (picks.isEmpty()) return null
        val override = testOverride
        if (override != null) {
            val q = override(market, picks) ?: return null
            if (picks.any { q[it.code] == null }) return null
            return QuoteFetchResult(q, nowMillis)
        }
        val out = LinkedHashMap<String, LiveQuote>()
        for (pick in picks) {
            val quote = fetchPick(market, pick.code, nowMillis) ?: return null
            out[pick.code] = quote
        }
        return QuoteFetchResult(out, nowMillis)
    }

    /** 시장·코드 → Yahoo Finance 심볼 후보. 한국은 KOSPI(.KS) → KOSDAQ(.KQ) 순으로 시도한다. */
    fun symbolCandidates(market: Market, code: String): List<String> {
        val c = code.trim().uppercase(Locale.US)
        return when (market) {
            Market.KR -> listOf("$c.KS", "$c.KQ")
            Market.JP -> listOf("$c.T")
            Market.US -> listOf(c)
            Market.TW -> listOf("$c.TW")
            Market.BR -> listOf("$c.SA")
            Market.DE -> listOf("$c.DE")
            Market.FR -> listOf("$c.PA")
            Market.ES -> listOf("$c.MC")
            Market.ID -> listOf("$c.JK")
            Market.VN -> listOf("$c.VN")
        }
    }

    fun chartUrl(symbol: String, nowMillis: Long = System.currentTimeMillis()): String =
        "https://query1.finance.yahoo.com/v8/finance/chart/$symbol?interval=1d&range=6mo&_=$nowMillis"

    private fun fetchPick(market: Market, code: String, nowMillis: Long): LiveQuote? {
        for (symbol in symbolCandidates(market, code)) {
            val body = httpGet(chartUrl(symbol, nowMillis)) ?: continue
            val quote = parseYahooChart(body, nowMillis) ?: continue
            return quote
        }
        return null
    }

    private fun httpGet(url: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                useCaches = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Cache-Control", "no-cache")
            }
            if (conn.responseCode != 200) return null
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Exception) {
                // 무시
            }
        }
    }

    /** Yahoo Finance chart JSON 응답 1건을 LiveQuote 로 변환한다. 형식이 다르거나 값이 없으면 null. */
    fun parseYahooChart(body: String, nowMillis: Long): LiveQuote? {
        return try {
            val chart = JSONObject(body).optJSONObject("chart") ?: return null
            val result = chart.optJSONArray("result")?.optJSONObject(0) ?: return null
            val meta = result.optJSONObject("meta") ?: return null
            // 같은 코드의 다른 상품(펀드·ETF 등)이 잡히는 것을 막는다 — 주식(EQUITY)만 받는다.
            val instrumentType = meta.optString("instrumentType", "")
            if (instrumentType.isNotEmpty() && instrumentType != "EQUITY") return null

            val gmtoffsetSec = meta.optLong("gmtoffset", 0L)
            val bars = parseBars(result, gmtoffsetSec)

            val metaPrice = meta.optDouble("regularMarketPrice", Double.NaN)
                .takeIf { !it.isNaN() && !it.isInfinite() && it > 0.0 }
            val price = metaPrice ?: bars.lastOrNull()?.close ?: return null

            val regTimeSec = meta.optLong("regularMarketTime", 0L)
            val quoteEpochSec = if (regTimeSec > 0L) regTimeSec else nowMillis / 1000L
            val quoteDate = formatDate((quoteEpochSec + gmtoffsetSec) * 1000L)

            val changePct = meta.optDouble("regularMarketChangePercent", Double.NaN).let {
                if (!it.isNaN() && !it.isInfinite()) it else computeChangePct(bars, quoteDate, price)
            } ?: return null

            val lastBar = bars.lastOrNull()
            val dayHigh = meta.optDouble("regularMarketDayHigh", Double.NaN)
                .takeIf { !it.isNaN() && !it.isInfinite() && it > 0.0 }
                ?: lastBar?.takeIf { it.date == quoteDate }?.high
            val dayLow = meta.optDouble("regularMarketDayLow", Double.NaN)
                .takeIf { !it.isNaN() && !it.isInfinite() && it > 0.0 }
                ?: lastBar?.takeIf { it.date == quoteDate }?.low

            val volumeToday = meta.optLong("regularMarketVolume", 0L).takeIf { it > 0L }
                ?: lastBar?.takeIf { it.date == quoteDate }?.volume?.toLong()?.takeIf { it > 0L }
            val volRatio = computeVolumeRatio(bars, quoteDate, volumeToday)

            val regular = meta.optJSONObject("currentTradingPeriod")?.optJSONObject("regular")
            val start = regular?.optLong("start", 0L) ?: 0L
            val end = regular?.optLong("end", 0L) ?: 0L
            val nowSec = nowMillis / 1000L
            val marketOpen = start > 0L && end > start && nowSec in start until end

            val eval = evaluateBars(bars, price)

            LiveQuote(
                price = price,
                changePct = changePct,
                volumeRatio = volRatio,
                quoteDate = quoteDate,
                dayHigh = dayHigh,
                dayLow = dayLow,
                marketOpen = marketOpen,
                ma5 = eval?.ma5,
                ma25 = eval?.ma25,
                ma75 = eval?.ma75,
                aligned = eval?.aligned,
                above5 = eval?.above5,
                qualified = eval?.qualified,
                stop = eval?.stop,
                target = eval?.target,
            )
        } catch (_: Exception) {
            null
        }
    }

    /** indicators.quote[0] 의 일별 시가·고가·저가·종가·거래량을 DailyBar 목록으로 만든다. */
    private fun parseBars(result: JSONObject, gmtoffsetSec: Long): List<DailyBar> {
        val timestamps = result.optJSONArray("timestamp") ?: return emptyList()
        val quote = result.optJSONObject("indicators")?.optJSONArray("quote")?.optJSONObject(0)
            ?: return emptyList()
        val opens = quote.optJSONArray("open")
        val highs = quote.optJSONArray("high")
        val lows = quote.optJSONArray("low")
        val closes = quote.optJSONArray("close")
        val volumes = quote.optJSONArray("volume")
        val n = minOf(
            timestamps.length(),
            opens?.length() ?: 0,
            highs?.length() ?: 0,
            lows?.length() ?: 0,
            closes?.length() ?: 0,
        )
        val out = ArrayList<DailyBar>(n)
        for (i in 0 until n) {
            val c = optDoubleAt(closes, i) ?: continue
            val o = optDoubleAt(opens, i) ?: continue
            val h = optDoubleAt(highs, i) ?: continue
            val l = optDoubleAt(lows, i) ?: continue
            if (c <= 0.0 || o <= 0.0 || h <= 0.0 || l <= 0.0) continue
            val ts = timestamps.optLong(i, 0L)
            if (ts <= 0L) continue
            out.add(
                DailyBar(
                    date = formatDate((ts + gmtoffsetSec) * 1000L),
                    open = o,
                    high = h,
                    low = l,
                    close = c,
                    volume = optDoubleAt(volumes, i)?.takeIf { it > 0.0 },
                )
            )
        }
        return out
    }

    private fun optDoubleAt(arr: JSONArray?, index: Int): Double? {
        if (arr == null || index < 0 || index >= arr.length() || arr.isNull(index)) return null
        val v = arr.optDouble(index, Double.NaN)
        return if (v.isNaN() || v.isInfinite()) null else v
    }

    /** 일별 종가 배열에서 등락률을 계산한다(meta 에 값이 없을 때만). */
    private fun computeChangePct(bars: List<DailyBar>, quoteDate: String, price: Double): Double? {
        if (bars.isEmpty()) return null
        val prev = if (bars.last().date == quoteDate) bars.getOrNull(bars.size - 2) else bars.last()
        if (prev == null || prev.close <= 0.0) return null
        return (price - prev.close) / prev.close * 100.0
    }

    /** 마지막 거래일 거래량 ÷ 직전 최대 5거래일 평균 거래량. 오늘 거래량이 없으면 null. */
    private fun computeVolumeRatio(bars: List<DailyBar>, quoteDate: String, volumeToday: Long?): Double? {
        val latest = volumeToday?.takeIf { it > 0L } ?: return null
        val end = if (bars.isNotEmpty() && bars.last().date == quoteDate) bars.size - 1 else bars.size
        val prev = ArrayList<Double>()
        var i = end - 1
        while (i >= 0 && prev.size < 5) {
            val v = bars[i].volume
            if (v != null && v > 0.0) prev.add(v)
            i--
        }
        if (prev.isEmpty()) return null
        val avg = prev.average()
        if (avg <= 0.0) return null
        return latest / avg
    }

    /** 최신 종가(현재가) 기준 테스타 룰 평가 결과. */
    data class Eval(
        val ma5: Double,
        val ma25: Double,
        val ma75: Double,
        val aligned: Boolean,
        val above5: Boolean,
        val qualified: Boolean,
        val stop: Double?,
        val target: Double?,
    )

    /**
     * 일봉 종가로 5·25·75일선을 계산하고, 테스타 룰의 진입 요건(정배열·세 선 우상향·5일선 위)과
     * 손절가(최근 눌림 저점)·3:1 목표가를 구한다. 봉이 80개 미만이면 null(추정값을 만들지 않는다).
     * 스캐너 tools/scan.py 의 analyze() 와 같은 공식이다.
     */
    fun evaluateBars(bars: List<DailyBar>, price: Double): Eval? {
        if (bars.size < MIN_BARS) return null
        val closes = bars.map { it.close }
        val t = closes.size - 1
        val ma5 = sma(closes, t, 5) ?: return null
        val ma25 = sma(closes, t, 25) ?: return null
        val ma75 = sma(closes, t, 75) ?: return null
        val ma5Prev5 = sma(closes, t - 5, 5) ?: return null
        val ma25Prev5 = sma(closes, t - 5, 25) ?: return null
        val ma75Prev5 = sma(closes, t - 5, 75) ?: return null
        val aligned = ma5 > ma25 && ma25 > ma75 &&
            ma5 > ma5Prev5 && ma25 > ma25Prev5 && ma75 > ma75Prev5
        val above5 = price >= ma5
        val qualified = aligned && above5

        var stop: Double? = null
        for (w in listOf(PULLBACK_WINDOW, PULLBACK_WINDOW_LONG)) {
            val from = max(0, t - w + 1)
            var low = Double.MAX_VALUE
            for (i in from..t) if (bars[i].low < low) low = bars[i].low
            if (low < price) {
                stop = low
                break
            }
        }
        val target = stop?.let { price + 3.0 * (price - it) }
        return Eval(
            ma5 = ma5, ma25 = ma25, ma75 = ma75,
            aligned = aligned, above5 = above5, qualified = qualified,
            stop = stop, target = target,
        )
    }

    private fun sma(values: List<Double>, endIdx: Int, window: Int): Double? {
        if (endIdx - window + 1 < 0) return null
        var sum = 0.0
        for (i in endIdx - window + 1..endIdx) sum += values[i]
        return sum / window
    }

    private fun formatDate(epochMillis: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date(epochMillis))
    }
}
