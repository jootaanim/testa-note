package com.jootaanim.testanote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale
import kotlin.math.abs

/** 순수 로직(계산기·백테스트·링크·포맷·시장 기본값) 단위 테스트. */
class TestaLogicTest {

    @Test
    fun defaultMarket_followsDeviceLocale() {
        assertEquals(Market.KR, defaultMarketForLocale(Locale.KOREAN))
        assertEquals(Market.JP, defaultMarketForLocale(Locale.JAPANESE))
        assertEquals(Market.US, defaultMarketForLocale(Locale.US))
        assertEquals(Market.US, defaultMarketForLocale(Locale.ENGLISH))
        assertEquals(Market.TW, defaultMarketForLocale(Locale.forLanguageTag("zh-TW")))
        assertEquals(Market.ES, defaultMarketForLocale(Locale.forLanguageTag("es-ES")))
        assertEquals(Market.BR, defaultMarketForLocale(Locale.forLanguageTag("pt-BR")))
        assertEquals(Market.DE, defaultMarketForLocale(Locale.GERMAN))
        assertEquals(Market.FR, defaultMarketForLocale(Locale.FRENCH))
        assertEquals(Market.ID, defaultMarketForLocale(Locale.forLanguageTag("id-ID")))
        assertEquals(Market.ID, defaultMarketForLocale(Locale.forLanguageTag("in-ID")))
        assertEquals(Market.VN, defaultMarketForLocale(Locale.forLanguageTag("vi-VN")))
    }

    @Test
    fun quoteUrl_matchesCountryBestSite() {
        assertEquals("https://m.stock.naver.com/domestic/stock/018260/total", StockLinks.quoteUrl(Market.KR, "018260"))
        assertEquals("https://finance.yahoo.co.jp/quote/5108.T", StockLinks.quoteUrl(Market.JP, "5108"))
        assertEquals("https://finance.yahoo.com/quote/RTX", StockLinks.quoteUrl(Market.US, "rtx"))
        assertEquals("https://tw.stock.yahoo.com/quote/2207.TW", StockLinks.quoteUrl(Market.TW, "2207"))
        assertEquals("https://es.finance.yahoo.com/quote/GEST", StockLinks.quoteUrl(Market.ES, "GEST"))
        assertEquals("https://br.financas.yahoo.com/quote/VIVT3.SA", StockLinks.quoteUrl(Market.BR, "VIVT3"))
        assertEquals("https://de.finance.yahoo.com/quote/SHL.DE", StockLinks.quoteUrl(Market.DE, "SHL"))
        assertEquals("https://fr.finance.yahoo.com/quote/CAP.PA", StockLinks.quoteUrl(Market.FR, "CAP"))
        assertEquals("https://finance.yahoo.com/quote/PWON.JK", StockLinks.quoteUrl(Market.ID, "PWON"))
        assertEquals("https://vn.tradingview.com/symbols/HOSE-VJC/", StockLinks.quoteUrl(Market.VN, "VJC"))
    }

    @Test
    fun plausibleTicker() {
        assertTrue(StockLinks.isPlausibleTicker("005930"))
        assertTrue(StockLinks.isPlausibleTicker("AAPL"))
        assertTrue(StockLinks.isPlausibleTicker("BRK-B"))
        assertTrue(StockLinks.isPlausibleTicker("VIVT3"))
        assertFalse(StockLinks.isPlausibleTicker(""))
        assertFalse(StockLinks.isPlausibleTicker("  "))
        assertFalse(StockLinks.isPlausibleTicker("삼성"))
        assertFalse(StockLinks.isPlausibleTicker("A".repeat(20)))
    }

    @Test
    fun numberAndPercentFormatting() {
        assertEquals("305,500", Fmt.formatNumber(305500.0, 0))
        assertEquals("4,424", Fmt.formatNumber(4424.0, 1, trimZeros = true))
        assertEquals("1,883.5", Fmt.formatNumber(1883.5, 1, trimZeros = true))
        assertEquals("46.03", Fmt.formatNumber(46.03, 2))
        assertEquals("+5.53%", Fmt.formatSignedPct(5.53))
        assertEquals("-5.12%", Fmt.formatSignedPct(-5.117))
        assertEquals("0.00%", Fmt.formatSignedPct(0.0))
        assertEquals("12.6%", Fmt.formatPct(12.602))
        assertEquals("0.69%", Fmt.formatPct(0.69))
        assertEquals("12/28", Fmt.shortDate("2026-12-28"))
        assertEquals(1234.5, Fmt.parseNumber("1,234.5")!!, 0.0001)
        assertNull(Fmt.parseNumber("abc"))
        assertNull(Fmt.parseNumber(""))
        assertEquals("305500", Fmt.sanitizeNumberInput("00305,500", 0))
        assertEquals("12.34", Fmt.sanitizeNumberInput("12.345", 2))
        assertEquals("0.5", Fmt.sanitizeNumberInput("0.5", 2))
    }

    @Test
    fun calculator_matchesWorkedExample() {
        // 계좌 1,000만 · 손실 2% · 진입 305,500 · 손절 267,000 (R=38,500)
        val r = Calculator.compute(10_000_000.0, 2.0, 305_500.0, 267_000.0, null)
        assertEquals(CalcError.NONE, r.error)
        assertEquals(200_000.0, r.maxLoss, 0.001)
        assertEquals(12.60196, r.stopPct, 0.001)
        assertEquals(5L, r.qty)
        assertEquals(1_527_500.0, r.invested, 0.001)
        assertEquals(344_000.0, r.r1, 0.001)
        assertEquals(421_000.0, r.target, 0.001)
        assertEquals(577_500.0, r.profit, 0.001)
        assertEquals(LimitMode.NONE, r.limitMode)
        assertEquals(ResistMode.NONE, r.resistMode)
    }

    @Test
    fun calculator_limitModesAndErrors() {
        // 허용 손실이 1주당 손절폭보다 작아 0주
        val zeroRisk = Calculator.compute(1_000_000.0, 0.5, 100_000.0, 90_000.0, null)
        assertEquals(0L, zeroRisk.qty)
        assertEquals(LimitMode.RISK_ZERO, zeroRisk.limitMode)

        // 손실 한도로는 살 수 있지만 계좌 금액 한도에 걸려 0주
        val zeroAfford = Calculator.compute(50_000.0, 50.0, 100_000.0, 90_000.0, null)
        assertEquals(0L, zeroAfford.qty)
        assertEquals(LimitMode.AFFORD_ZERO, zeroAfford.limitMode)

        // 손실 한도 기준 수량이 계좌 금액 한도로 조정됨
        val adjusted = Calculator.compute(1_000_000.0, 50.0, 100_000.0, 99_000.0, null)
        assertEquals(10L, adjusted.qty)
        assertEquals(500L, adjusted.riskQty)
        assertEquals(10L, adjusted.affordQty)
        assertEquals(LimitMode.ADJUSTED, adjusted.limitMode)

        assertEquals(CalcError.ACCOUNT, Calculator.compute(null, 2.0, 100.0, 90.0, null).error)
        assertEquals(CalcError.LOSS_PCT, Calculator.compute(1000.0, 0.0, 100.0, 90.0, null).error)
        assertEquals(CalcError.LOSS_PCT, Calculator.compute(1000.0, 101.0, 100.0, 90.0, null).error)
        assertEquals(CalcError.ENTRY_STOP, Calculator.compute(1000.0, 2.0, null, 90.0, null).error)
        assertEquals(CalcError.STOP_GE, Calculator.compute(1000.0, 2.0, 100.0, 100.0, null).error)
        assertEquals(CalcError.STOP_GE, Calculator.compute(1000.0, 2.0, 100.0, 120.0, null).error)
    }

    @Test
    fun calculator_resistanceModes() {
        // 3:1 목표 421,000
        val belowEntry = Calculator.compute(10_000_000.0, 2.0, 305_500.0, 267_000.0, 300_000.0)
        assertEquals(ResistMode.CHECK_VALUE, belowEntry.resistMode)
        val belowTarget = Calculator.compute(10_000_000.0, 2.0, 305_500.0, 267_000.0, 380_000.0)
        assertEquals(ResistMode.HALF_EXIT, belowTarget.resistMode)
        val atTarget = Calculator.compute(10_000_000.0, 2.0, 305_500.0, 267_000.0, 421_000.0)
        assertEquals(ResistMode.OK, atTarget.resistMode)
    }

    @Test
    fun krBacktest_matchesVerifiedPrices() {
        val snap = AppData.spec(Market.KR).snapshot
        val data = BacktestCalc.compute(snap, 10_000_000.0, emptyMap())
        assertEquals(2, data.days.size)
        assertEquals("2026-12-28", data.latest!!.date)
        // 018260 -0.982%, 086280 -5.117%, 218410 +5.006% → 동일비중 -0.3646%
        assertEquals(-0.36457, data.portRet, 0.001)
        assertEquals(9_963_543.1, data.value, 1.0)
        assertEquals(-36_456.9, data.pnl, 1.0)
        assertEquals(1, data.trackDays.size)

        val s0 = data.stats[0]
        assertEquals(1.8003, s0.mfe!!, 0.001)
        assertEquals(-1.9640, s0.mae!!, 0.001)
        assertFalse(s0.hitStop); assertFalse(s0.hit1R); assertFalse(s0.hit3R)
        val s2 = data.stats[2]
        assertEquals(5.3393, s2.mfe!!, 0.001)
        assertEquals(-3.4483, s2.mae!!, 0.001)
        assertEquals(94_400.0, s2.lastPrice, 0.001)

        // 추천일 행은 0% 출발점
        val base = data.days[0]
        assertTrue(base.isBase)
        assertEquals(0.0, base.port, 0.0001)
    }

    @Test
    fun backtest_manualDays_addEditDeleteAndBadges() {
        val snap = AppData.spec(Market.KR).snapshot
        // 추천일 이전·당일 수동 입력은 무시
        val ignored = BacktestCalc.compute(
            snap, 10_000_000.0,
            mapOf("2026-12-24" to mapOf("018260" to 1.0, "086280" to 1.0, "218410" to 1.0)),
        )
        assertEquals(2, ignored.days.size)

        val manual = mapOf(
            "2026-12-29" to mapOf("018260" to 310_000.0, "086280" to 240_000.0, "218410" to 95_000.0),
        )
        val data = BacktestCalc.compute(snap, 10_000_000.0, manual)
        assertEquals(3, data.days.size)
        assertEquals("2026-12-29", data.latest!!.date)
        assertEquals(DayTag.MANUAL, data.latest!!.tag)
        assertTrue(data.latest!!.manual)
        // (+1.473% +2.345% +5.673%) / 3 = +3.1638%
        assertEquals(3.1638, data.portRet, 0.001)
        assertEquals(10_316_380.0, data.value, 2.0)

        // 같은 날짜를 덮어쓰면 수정
        val edited = BacktestCalc.compute(
            snap, 10_000_000.0,
            mapOf("2026-12-29" to mapOf("018260" to 305_500.0, "086280" to 234_500.0, "218410" to 89_900.0)),
        )
        assertEquals(0.0, edited.portRet, 0.0001)

        // +1R 도달 (218410 r1=100,300), +3R 도달 (121,100), 손절 도달 (79,500)
        val hit = BacktestCalc.compute(
            snap, 10_000_000.0,
            mapOf(
                "2026-12-29" to mapOf("018260" to 350_000.0, "086280" to 234_500.0, "218410" to 125_000.0),
                "2026-12-30" to mapOf("018260" to 260_000.0, "086280" to 234_500.0, "218410" to 89_900.0),
            ),
        )
        assertTrue(hit.stats[0].hit1R)
        assertTrue(hit.stats[0].hitStop)
        assertTrue(hit.stats[2].hit3R)
        assertFalse(hit.stats[1].hitStop)
    }

    @Test
    fun allMarkets_haveVerifiedDataAndValidLevels() {
        assertEquals(10, Market.displayOrder.size)
        for (m in Market.displayOrder) {
            val spec = AppData.spec(m)
            assertTrue("$m picks", spec.picks.size in 1..3)
            assertTrue("$m snapshot", spec.snapshot.stocks == spec.picks)
            assertEquals(spec.asOfDate, spec.snapshot.recDate)
            assertEquals(spec.asOfDate, spec.snapshot.days.first().date)
            assertEquals(DayTag.BASE, spec.snapshot.days.first().tag)
            assertTrue("$m retrieved", spec.retrievedDate >= spec.asOfDate)
            for (p in spec.picks) {
                assertTrue("$m ${p.code} stop<entry", p.stop < p.entry)
                assertTrue("$m ${p.code} entry<target", p.entry < p.target)
                assertEquals(p.entry, spec.snapshot.days.first().prices[p.code]!!, 0.0001)
                assertTrue(StockLinks.quoteUrl(m, p.code).startsWith("https://"))
                assertTrue(p.code.isNotBlank() && p.name.isNotBlank())
                assertTrue(p.volRatio > 0)
            }
            assertEquals(spec.perfectCount, spec.picks.count { it.match == MatchLevel.PERFECT })
            assertEquals(spec.nearCount, spec.picks.count { it.match == MatchLevel.NEAR })
            val data = BacktestCalc.compute(spec.snapshot, spec.defaultPrincipal, emptyMap())
            assertNotNull(data.latest)
            if (m != Market.KR) {
                // 추천일이 최신 거래일이므로 추천 이후 추적일은 아직 없다 (지어내지 않는다)
                assertEquals(0.0, data.portRet, 0.0001)
                assertTrue(abs(data.pnl) < 0.001)
                assertTrue("$m trackDays empty", data.trackDays.isEmpty())
                assertNull(data.pMfe)
            }
        }
        // KR 완벽 일치 1 + 근접 2
        assertEquals(1, AppData.KR_PICKS.count { it.match == MatchLevel.PERFECT })
        assertEquals("삼성에스디에스", AppData.KR_PICKS[0].name)
        assertEquals(305_500.0, AppData.KR_PICKS[0].entry, 0.001)
    }

    // ───────────── 공개 시세 갱신 (QuoteFetcher · liveDay) ─────────────

    @Test
    fun yahooSymbols_coverAllTenMarkets() {
        assertEquals(listOf("018260.KS", "018260.KQ"), QuoteFetcher.symbolCandidates(Market.KR, "018260"))
        assertEquals(listOf("5108.T"), QuoteFetcher.symbolCandidates(Market.JP, "5108"))
        assertEquals(listOf("RTX"), QuoteFetcher.symbolCandidates(Market.US, "rtx"))
        assertEquals(listOf("2207.TW"), QuoteFetcher.symbolCandidates(Market.TW, "2207"))
        assertEquals(listOf("VIVT3.SA"), QuoteFetcher.symbolCandidates(Market.BR, "VIVT3"))
        assertEquals(listOf("SHL.DE"), QuoteFetcher.symbolCandidates(Market.DE, "SHL"))
        assertEquals(listOf("CAP.PA"), QuoteFetcher.symbolCandidates(Market.FR, "CAP"))
        assertEquals(listOf("GEST.MC"), QuoteFetcher.symbolCandidates(Market.ES, "GEST"))
        assertEquals(listOf("PWON.JK"), QuoteFetcher.symbolCandidates(Market.ID, "PWON"))
        assertEquals(listOf("VJC.VN"), QuoteFetcher.symbolCandidates(Market.VN, "VJC"))
        for (m in Market.displayOrder) {
            for (p in AppData.spec(m).picks) {
                val sym = QuoteFetcher.symbolCandidates(m, p.code).first()
                val url = QuoteFetcher.chartUrl(sym, 123L)
                assertTrue(url.startsWith("https://query1.finance.yahoo.com/v8/finance/chart/$sym?interval=1d&range=6mo"))
                assertTrue(url.endsWith("&_=123"))
            }
        }
    }

    @Test
    fun liveDay_refreshesLatestDay_andManualStillWins() {
        val snap = AppData.spec(Market.KR).snapshot
        val live = BacktestDay(
            date = "2026-12-28", tag = DayTag.CLOSE, noteRes = null, noteText = "17:20 기준",
            prices = mapOf("018260" to 303_500.0, "086280" to 223_500.0, "218410" to 94_100.0),
            high = mapOf("018260" to 311_000.0, "086280" to 234_500.0, "218410" to 95_000.0),
            low = mapOf("018260" to 299_500.0, "086280" to 221_500.0, "218410" to 86_800.0),
        )
        val data = BacktestCalc.compute(snap, 10_000_000.0, emptyMap(), live)
        assertEquals(2, data.days.size)
        assertEquals("2026-12-28", data.latest!!.date)
        assertEquals(DayTag.CLOSE, data.latest!!.tag)
        assertEquals("17:20 기준", data.latest!!.noteText)
        assertEquals(303_500.0, data.latest!!.prices["018260"]!!, 0.001)
        // (-0.6547% -4.6908% +4.6719%) / 3 = -0.2245%
        assertEquals(-0.2245, data.portRet, 0.001)

        // 추천일과 같거나 이전 날짜의 갱신 시세는 무시한다
        val sameDay = live.copy(date = "2026-12-24", prices = mapOf("018260" to 1.0, "086280" to 1.0, "218410" to 1.0))
        val ignored = BacktestCalc.compute(snap, 10_000_000.0, emptyMap(), sameDay)
        assertEquals(302_500.0, ignored.days.last().prices["018260"]!!, 0.001)

        // 같은 날짜의 수동 입력이 있으면 수동 입력이 우선한다
        val manual = mapOf("2026-12-28" to mapOf("018260" to 305_500.0, "086280" to 234_500.0, "218410" to 89_900.0))
        val m = BacktestCalc.compute(snap, 10_000_000.0, manual, live)
        assertEquals(DayTag.MANUAL, m.latest!!.tag)
        assertEquals(0.0, m.portRet, 0.0001)
    }

    @Test
    fun visiblePicks_limitsByPickCount_andNeverPads() {
        val picks = (1..7).map {
            StockPick("P$it", "종목$it", 1000.0 + it, 900.0 + it, 1300.0 + it, 1.0, 1.2, MatchLevel.NEAR)
        }
        // 기본은 상위 5개
        assertEquals(PickCount.FIVE, PickCount.DEFAULT)
        assertEquals("5", PickCount.FIVE.key)
        assertEquals(listOf("P1", "P2", "P3", "P4", "P5"), visiblePicks(picks, PickCount.FIVE).map { it.code })
        assertEquals(3, visiblePicks(picks, PickCount.THREE).size)
        assertEquals(7, visiblePicks(picks, PickCount.TEN).size)
        assertEquals(7, visiblePicks(picks, PickCount.ALL).size)
        // 조건 충족이 N개보다 적으면 억지로 채우지 않고 있는 만큼만
        assertEquals(3, visiblePicks(picks.take(3), PickCount.FIVE).size)
        assertEquals(listOf("P1", "P2"), visiblePicks(picks.take(2), PickCount.TEN).map { it.code })
        assertEquals(emptyList<StockPick>(), visiblePicks(emptyList(), PickCount.ALL))
        // 저장값 해석 — 모르는 값·없음은 기본(5)으로
        assertEquals(PickCount.ALL, PickCount.fromKey("all"))
        assertEquals(PickCount.THREE, PickCount.fromKey("3"))
        assertNull(PickCount.fromKey("99"))
        assertNull(PickCount.fromKey(null))
    }
}
