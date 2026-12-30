package com.jootaanim.testanote

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Yahoo Finance chart JSON 파싱 검증 — org.json 실제 구현이 필요해 Robolectric 으로 실행한다.
 * 네트워크는 타지 않고 샘플 응답 문자열만 파싱한다.
 * v1.0.4: 6개월 일봉으로 5·25·75선·손절가·3:1 목표가를 그 자리에서 계산한다.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class QuoteFetcherTest {

    private val kst = ZoneOffset.ofHours(9)

    private fun businessDaysEnding(end: LocalDate, n: Int): List<LocalDate> {
        val out = ArrayList<LocalDate>()
        var d = end
        while (out.size < n) {
            if (d.dayOfWeek != DayOfWeek.SATURDAY && d.dayOfWeek != DayOfWeek.SUNDAY) out.add(d)
            d = d.minusDays(1)
        }
        out.reverse()
        return out
    }

    /**
     * 90거래일 일봉을 가진 Yahoo chart 응답.
     * rising=true 면 매일 +1 상승(5>25>75 정배열·우상향·5일선 위 → qualifies),
     * rising=false 면 매일 -1 하락(5일선 아래·정배열 이탈 → not qualified).
     */
    private fun sampleChart(
        endDate: String = "2026-12-30",
        n: Int = 90,
        rising: Boolean = true,
        instrumentType: String = "EQUITY",
        withBars: Boolean = true,
    ): String {
        val dates = businessDaysEnding(LocalDate.parse(endDate), n)
        val ts = JSONArray()
        val opens = JSONArray()
        val highs = JSONArray()
        val lows = JSONArray()
        val closes = JSONArray()
        val volumes = JSONArray()
        var lastClose = 0.0
        for ((i, d) in dates.withIndex()) {
            val c = if (rising) 100.0 + i else 200.0 - i
            lastClose = c
            ts.put(d.atTime(9, 0).toEpochSecond(kst))
            opens.put(c - 0.5)
            highs.put(c + 1.0)
            lows.put(c - 1.5)
            closes.put(c)
            volumes.put(1000 + i)
        }
        val lastTs = dates.last().atTime(15, 30).toEpochSecond(kst)
        val meta = JSONObject()
            .put("currency", "KRW")
            .put("symbol", "X.KS")
            .put("exchangeName", "KSC")
            .put("instrumentType", instrumentType)
            .put("gmtoffset", 32400)
            .put("regularMarketPrice", lastClose)
            .put("regularMarketChangePercent", 0.54)
            .put("regularMarketDayHigh", lastClose + 1.0)
            .put("regularMarketDayLow", lastClose - 1.5)
            .put("regularMarketVolume", 1000 + n - 1)
            .put("regularMarketTime", lastTs)
            .put("currentTradingPeriod", JSONObject().put("regular", JSONObject()
                .put("timezone", "KST")
                .put("start", dates.last().atTime(9, 0).toEpochSecond(kst))
                .put("end", lastTs)
                .put("gmtoffset", 32400)))
        val result = JSONObject().put("meta", meta)
        if (withBars) {
            result.put("timestamp", ts)
            result.put("indicators", JSONObject().put("quote", JSONArray().put(JSONObject()
                .put("open", opens).put("high", highs).put("low", lows)
                .put("close", closes).put("volume", volumes))))
        }
        return JSONObject().put("chart", JSONObject()
            .put("result", JSONArray().put(result)).put("error", JSONObject.NULL)).toString()
    }

    private fun closeTimeMillis(sample: String): Long {
        val meta = JSONObject(sample).getJSONObject("chart").getJSONArray("result")
            .getJSONObject(0).getJSONObject("meta")
        return (meta.getLong("regularMarketTime") + 1800) * 1000L // 마감 30분 뒤
    }

    @Test
    fun yahooChartJson_parsesQuoteAndEvaluatesTestaRulesFromDailyBars() {
        val sample = sampleChart()
        val q = QuoteFetcher.parseYahooChart(sample, closeTimeMillis(sample))!!
        // 가격·등락·기준일(거래소 현지 날짜 2026-12-30, 장마감 후 → 당일 종가)
        assertEquals(189.0, q.price, 0.001)
        assertEquals(0.54, q.changePct, 0.001)
        assertEquals("2026-12-30", q.quoteDate)
        assertEquals(190.0, q.dayHigh!!, 0.001)
        assertEquals(187.5, q.dayLow!!, 0.001)
        assertFalse(q.marketOpen)
        // 거래량 배수 = 1089 ÷ 직전 5거래일 평균(1084..1088)
        assertEquals(1089.0 / 1086.0, q.volumeRatio!!, 0.001)
        // 5·25·75일선 (closes 100..189)
        assertEquals(187.0, q.ma5!!, 0.001)
        assertEquals(177.0, q.ma25!!, 0.001)
        assertEquals(152.0, q.ma75!!, 0.001)
        assertTrue(q.aligned!!)
        assertTrue(q.above5!!)
        assertTrue(q.qualified!!)
        // 손절가 = 최근 10거래일 최저 저가(189-9-1.5), 목표가 = 3:1
        assertEquals(178.5, q.stop!!, 0.001)
        assertEquals(189.0 + 3.0 * (189.0 - 178.5), q.target!!, 0.001)

        // 장중(개장 3시간 뒤) → marketOpen=true 로 표시
        val openTime = (JSONObject(sample).getJSONObject("chart").getJSONArray("result")
            .getJSONObject(0).getJSONObject("meta").getLong("regularMarketTime") - 3 * 3600) * 1000L
        assertTrue(QuoteFetcher.parseYahooChart(sample, openTime)!!.marketOpen)
    }

    @Test
    fun yahooChartJson_fallingSeries_failsTestaEntryRules() {
        val sample = sampleChart(rising = false)
        val q = QuoteFetcher.parseYahooChart(sample, closeTimeMillis(sample))!!
        assertFalse(q.aligned!!)
        assertFalse(q.qualified!!)
        // 하락 중이라도 최근 눌림 저점(오늘 저가)은 종가 아래이므로 계산은 된다
        assertNotNull(q.stop)
    }

    @Test
    fun yahooChartJson_shortHistory_leavesEvaluationNull() {
        val sample = sampleChart(n = 30)
        val q = QuoteFetcher.parseYahooChart(sample, closeTimeMillis(sample))!!
        assertEquals(129.0, q.price, 0.001)
        assertNull(q.ma5)
        assertNull(q.qualified)
        assertNull(q.stop)
        assertNull(q.target)
    }

    @Test
    fun yahooChartJson_rejectsErrorsNonEquityAndMissingData() {
        assertNull(QuoteFetcher.parseYahooChart("{\"chart\":{\"result\":null,\"error\":{\"code\":\"Not Found\"}}}", 1798439417000L))
        assertNull(QuoteFetcher.parseYahooChart("not json", 1798439417000L))
        // 같은 코드의 다른 상품(펀드)이 잡히면 주식이 아니므로 거부한다
        assertNull(QuoteFetcher.parseYahooChart(sampleChart(instrumentType = "MUTUALFUND"), 1798439417000L))
        // 가격도 일봉도 없으면 거부한다 (가짜 값을 만들지 않는다)
        val noPriceNoBars = JSONObject(sampleChart(withBars = false))
            .getJSONObject("chart").getJSONArray("result").getJSONObject(0).getJSONObject("meta")
            .put("regularMarketPrice", JSONObject.NULL)
        val body = JSONObject().put("chart", JSONObject().put("result",
            JSONArray().put(JSONObject().put("meta", noPriceNoBars)))).toString()
        assertNull(QuoteFetcher.parseYahooChart(body, 1798439417000L))
        // 메타 가격이 없어도 일봉 종가가 있으면 그 값을 쓴다
        val metaOnly = JSONObject(sampleChart()).getJSONObject("chart").getJSONArray("result")
            .getJSONObject(0).getJSONObject("meta").put("regularMarketPrice", JSONObject.NULL)
        val res = JSONObject(sampleChart()).getJSONObject("chart").getJSONArray("result").getJSONObject(0)
            .put("meta", metaOnly)
        val fromBars = QuoteFetcher.parseYahooChart(
            JSONObject().put("chart", JSONObject().put("result", JSONArray().put(res))).toString(),
            closeTimeMillis(sampleChart()),
        )!!
        assertEquals(189.0, fromBars.price, 0.001)
    }

    @Test
    fun chartUrl_requestsSixMonthsOfDailyBarsWithoutCache() {
        val url = QuoteFetcher.chartUrl("018260.KS", 1798700000000L)
        assertTrue(url.startsWith("https://query1.finance.yahoo.com/v8/finance/chart/018260.KS?"))
        assertTrue("range=6mo 이어야 75일선 계산 가능", url.contains("interval=1d&range=6mo"))
        assertTrue("캐시 우회 타임스탬프", url.contains("_=1798700000000"))
    }

    @Test
    fun fetchOverride_allOrNothing() {
        val picks = AppData.spec(Market.KR).picks
        val quotes = picks.associate { it.code to LiveQuote(1.0, 0.0, null, "2026-12-28") }
        QuoteFetcher.testOverride = { _, _ -> quotes }
        try {
            val ok = QuoteFetcher.fetch(Market.KR, picks, 1000L)!!
            assertEquals(3, ok.quotes.size)
            assertEquals(1000L, ok.fetchedAtMillis)

            // 한 종목이라도 빠지면 전체 실패로 처리한다 (일부만 새 값으로 섞이지 않게)
            QuoteFetcher.testOverride = { _, _ -> quotes.filterKeys { it != picks.first().code } }
            assertNull(QuoteFetcher.fetch(Market.KR, picks, 1000L))

            QuoteFetcher.testOverride = { _, _ -> null }
            assertNull(QuoteFetcher.fetch(Market.KR, picks, 1000L))
        } finally {
            QuoteFetcher.resetTestOverride()
        }
    }
}
