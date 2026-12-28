package com.jootaanim.testanote

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** 시장 하나의 공개 시세 조회 결과 (실패 시 null — 지어낸 수치는 절대 만들지 않는다). */
data class QuoteFetchResult(
    val quotes: Map<String, LiveQuote>,
    val fetchedAtMillis: Long,
)

/**
 * 공개 시세 엔드포인트 조회 — 10개국 모두 Yahoo Finance chart JSON API 사용.
 *
 * - URL: https://query1.finance.yahoo.com/v8/finance/chart/{symbol}?interval=1d&range=1mo
 * - 가격: meta.regularMarketPrice, 등락률: meta.regularMarketChangePercent
 * - 거래량 배수: meta.regularMarketVolume ÷ 직전 최대 5거래일 평균 거래량
 * - 고가·저가: meta.regularMarketDayHigh / regularMarketDayLow
 * - 조회 날짜: meta.regularMarketTime + gmtoffset (거래소 현지 날짜)
 * - 장중 여부: currentTradingPeriod.regular.start ≤ 지금 < end
 *
 * 시장의 종목 중 하나라도 실패하면 전체 실패(null)로 처리해, 일부만 새 값으로 섞이지 않게 한다.
 */
object QuoteFetcher {

    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"
    private const val CONNECT_TIMEOUT_MS = 6000
    private const val READ_TIMEOUT_MS = 6000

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

    fun chartUrl(symbol: String): String =
        "https://query1.finance.yahoo.com/v8/finance/chart/$symbol?interval=1d&range=1mo"

    private fun fetchPick(market: Market, code: String, nowMillis: Long): LiveQuote? {
        for (symbol in symbolCandidates(market, code)) {
            val body = httpGet(chartUrl(symbol)) ?: continue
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
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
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
            val price = meta.optDouble("regularMarketPrice", Double.NaN)
            if (price.isNaN() || price.isInfinite() || price <= 0.0) return null

            val indicators = result.optJSONObject("indicators")?.optJSONArray("quote")?.optJSONObject(0)
            val closes = indicators?.optJSONArray("close")
            val volumes = indicators?.optJSONArray("volume")

            val changePct = meta.optDouble("regularMarketChangePercent", Double.NaN).let {
                if (!it.isNaN() && !it.isInfinite()) it else computeChangePct(closes)
            } ?: return null

            val gmtoffsetSec = meta.optLong("gmtoffset", 0L)
            val regTimeSec = meta.optLong("regularMarketTime", 0L)
            val quoteEpochSec = if (regTimeSec > 0L) regTimeSec else nowMillis / 1000L
            val quoteDate = formatDate((quoteEpochSec + gmtoffsetSec) * 1000L)

            val dayHigh = meta.optDouble("regularMarketDayHigh", Double.NaN)
                .takeIf { !it.isNaN() && !it.isInfinite() && it > 0.0 }
            val dayLow = meta.optDouble("regularMarketDayLow", Double.NaN)
                .takeIf { !it.isNaN() && !it.isInfinite() && it > 0.0 }

            val volumeToday = meta.optLong("regularMarketVolume", 0L).takeIf { it > 0L }
            val volRatio = computeVolumeRatio(volumes, volumeToday)

            val regular = meta.optJSONObject("currentTradingPeriod")?.optJSONObject("regular")
            val start = regular?.optLong("start", 0L) ?: 0L
            val end = regular?.optLong("end", 0L) ?: 0L
            val nowSec = nowMillis / 1000L
            val marketOpen = start > 0L && end > start && nowSec in start until end

            LiveQuote(
                price = price,
                changePct = changePct,
                volumeRatio = volRatio,
                quoteDate = quoteDate,
                dayHigh = dayHigh,
                dayLow = dayLow,
                marketOpen = marketOpen,
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun optDoubleAt(arr: JSONArray?, index: Int): Double? {
        if (arr == null || index < 0 || index >= arr.length() || arr.isNull(index)) return null
        val v = arr.optDouble(index, Double.NaN)
        return if (v.isNaN() || v.isInfinite()) null else v
    }

    /** 일별 종가 배열의 마지막 값과 그 직전 유효 종가로 등락률을 계산한다. */
    private fun computeChangePct(closes: JSONArray?): Double? {
        if (closes == null || closes.length() < 2) return null
        val last = optDoubleAt(closes, closes.length() - 1) ?: return null
        if (last <= 0.0) return null
        var i = closes.length() - 2
        while (i >= 0) {
            val prev = optDoubleAt(closes, i)
            if (prev != null && prev > 0.0) return (last - prev) / prev * 100.0
            i--
        }
        return null
    }

    /** 최신 거래량 ÷ 직전 최대 5거래일 평균 거래량. 오늘 거래량이 없으면 null. */
    private fun computeVolumeRatio(volumes: JSONArray?, volumeToday: Long?): Double? {
        val latest = volumeToday?.takeIf { it > 0L } ?: return null
        if (volumes == null || volumes.length() < 2) return null
        val prev = ArrayList<Double>()
        var i = volumes.length() - 2
        while (i >= 0 && prev.size < 5) {
            val v = optDoubleAt(volumes, i)
            if (v != null && v > 0.0) prev.add(v)
            i--
        }
        if (prev.isEmpty()) return null
        val avg = prev.average()
        if (avg <= 0.0) return null
        return latest / avg
    }

    private fun formatDate(epochMillis: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date(epochMillis))
    }
}
