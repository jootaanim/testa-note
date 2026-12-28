package com.jootaanim.testanote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Yahoo Finance chart JSON 파싱 검증 — org.json 실제 구현이 필요해 Robolectric 으로 실행한다.
 * 네트워크는 타지 않고 샘플 응답 문자열만 파싱한다.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class QuoteFetcherTest {

    private val sampleChart = """
    {"chart":{"result":[{"meta":{"currency":"KRW","symbol":"018260.KS","exchangeName":"KSC","instrumentType":"EQUITY","gmtoffset":32400,"regularMarketPrice":303500.0,"regularMarketChangePercent":-0.817,"regularMarketDayHigh":311000.0,"regularMarketDayLow":299500.0,"regularMarketVolume":376311,"regularMarketTime":1798439417,"currentTradingPeriod":{"regular":{"timezone":"KST","start":1798416000,"end":1798437600,"gmtoffset":32400}}},"indicators":{"quote":[{"close":[290000.0,293000.0,290000.0,306000.0,303500.0],"volume":[1026717,456084,399128,729509,376311]}]}}],"error":null}}
    """.trimIndent()

    @Test
    fun yahooChartJson_parsesRealQuoteFields() {
        // 정규장 종료(15:30) 이후 조회 → quoteDate 2026-12-28(거래소 현지 날짜), marketOpen=false
        val q = QuoteFetcher.parseYahooChart(sampleChart, 1798439417000L)!!
        assertEquals(303500.0, q.price, 0.001)
        assertEquals(-0.817, q.changePct, 0.001)
        assertEquals("2026-12-28", q.quoteDate)
        assertEquals(311000.0, q.dayHigh!!, 0.001)
        assertEquals(299500.0, q.dayLow!!, 0.001)
        // 376,311 ÷ 직전 4거래일 평균 (1,026,717+456,084+399,128+729,509)/4
        assertEquals(0.5764, q.volumeRatio!!, 0.001)
        assertFalse(q.marketOpen)

        // 장중(12:00 KST = 1798420000) 조회 → marketOpen=true
        val open = QuoteFetcher.parseYahooChart(sampleChart, 1798420000000L)!!
        assertTrue(open.marketOpen)
    }

    @Test
    fun yahooChartJson_rejectsErrorsNonEquityAndMissingData() {
        assertNull(QuoteFetcher.parseYahooChart("{\"chart\":{\"result\":null,\"error\":{\"code\":\"Not Found\"}}}", 1798439417000L))
        assertNull(QuoteFetcher.parseYahooChart("not json", 1798439417000L))
        // 같은 코드의 다른 상품(펀드)이 잡히면 주식이 아니므로 거부한다
        val fund = sampleChart.replace("\"instrumentType\":\"EQUITY\"", "\"instrumentType\":\"MUTUALFUND\"")
        assertNull(QuoteFetcher.parseYahooChart(fund, 1798439417000L))
        // 가격이 없으면 거부한다 (가짜 값을 만들지 않는다)
        val noPrice = sampleChart.replace("\"regularMarketPrice\":303500.0", "\"regularMarketPrice\":null")
        assertNull(QuoteFetcher.parseYahooChart(noPrice, 1798439417000L))
        // 오늘 거래량이 0이면 거래량 배수는 null (지어내지 않는다)
        val zeroVol = sampleChart.replace("\"regularMarketVolume\":376311", "\"regularMarketVolume\":0")
        assertNull(QuoteFetcher.parseYahooChart(zeroVol, 1798439417000L)!!.volumeRatio)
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
