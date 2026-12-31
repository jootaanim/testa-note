package com.jootaanim.testanote

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.OffsetDateTime

/**
 * v1.0.3 — 매일 자동 스캔 picks.json 파서·캐시·AppData 교체 검증.
 * - 정상 스키마 파싱(시장별 picks/asOfDate/stale/lastError/note)
 * - 깨진 JSON·구버전 schemaVersion·잘못된 값(가격 0 이하, 손절가 ≥ 진입가 등) 거부
 * - 유효 피드는 시장별 추천·기준일·백테스트 스냅샷을 통째로 교체하고, 나머지 시장은 내장 데이터 유지
 * - SharedPreferences 캐시에서 앱 재시작 시 복원, 지우면 내장 데이터로 복귀
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PicksFeedTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private val validFeed = """
        {
          "schemaVersion": 1,
          "generatedAt": "2026-12-29T15:05:00+09:00",
          "source": "Yahoo Finance chart API v8",
          "markets": {
            "KR": {
              "asOfDate": "2026-12-29",
              "status": "ok",
              "stale": false,
              "lastError": null,
              "note": "후보 89개 중 89개 분석 · 조건 충족 3종목",
              "candidatesCount": 89,
              "analyzedCount": 89,
              "qualifiedCount": 3,
              "updatedAt": "2026-12-29T15:05:00+09:00",
              "picks": [
                {"ticker":"000660","name":"SK하이닉스","price":500000.0,"changePct":2.35,
                 "ma5":480000.0,"ma25":450000.0,"ma75":400000.0,"volRatio":1.42,"match":"PERFECT",
                 "weakVolume":false,"below75":false,"notConfirmed":false,
                 "stopPrice":450000.0,"targetPrice":650000.0,"reason":"양봉으로 5일선 회복 / 거래량 1.42배"},
                {"ticker":"018260","name":"삼성에스디에스","price":303500.0,"changePct":-0.82,
                 "ma5":296500.0,"ma25":253540.0,"ma75":227862.67,"volRatio":0.6,"match":"NEAR",
                 "weakVolume":true,"below75":false,"notConfirmed":true,
                 "stopPrice":264000.0,"targetPrice":422000.0,"reason":"거래량 0.60배로 약세"}
              ]
            },
            "US": {
              "asOfDate": "2026-12-28",
              "status": "stale",
              "stale": true,
              "lastError": "Yahoo Finance 요청 실패 132/132건: HTTP 429",
              "note": "최신 스캔 실패 — 이전 데이터 유지",
              "candidatesCount": 132,
              "picks": [
                {"ticker":"DHR","name":"Danaher","price":239.1,"changePct":-0.16,"ma5":238.23,
                 "ma25":230.16,"ma75":226.31,"volRatio":0.75,"match":"NEAR",
                 "weakVolume":true,"below75":true,"notConfirmed":true,
                 "stopPrice":220.2,"targetPrice":295.8,"reason":"정배열 유지 / 거래량 0.75배로 약세"}
              ]
            },
            "JP": {
              "asOfDate": "2026-12-29",
              "status": "ok",
              "stale": false,
              "lastError": null,
              "note": "후보 97개 중 96개 분석 · 조건 충족 종목 없음 — 억지로 채우지 않음",
              "candidatesCount": 97,
              "picks": []
            }
          }
        }
    """.trimIndent()

    @Before
    fun setUp() {
        ctx.getSharedPreferences(TestaStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        AppData.applyFeed(null, 0L)
    }

    @After
    fun tearDown() {
        ctx.getSharedPreferences(TestaStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        AppData.applyFeed(null, 0L)
    }

    // ───────────── 파서 ─────────────

    @Test
    fun parse_validFeed_readsAllFields() {
        val feed = PicksFeedParser.parse(validFeed)
        assertNotNull(feed)
        feed!!
        assertEquals(1, feed.schemaVersion)
        assertEquals(OffsetDateTime.parse("2026-12-29T15:05:00+09:00").toInstant().toEpochMilli(), feed.generatedAtMillis)
        assertEquals(setOf(Market.KR, Market.US, Market.JP), feed.markets.keys)

        val kr = feed.markets.getValue(Market.KR)
        assertEquals("2026-12-29", kr.asOfDate)
        assertFalse(kr.stale)
        assertNull(kr.lastError)
        assertEquals(89, kr.candidatesCount)
        assertEquals(2, kr.picks.size)
        val p = kr.picks[0]
        assertEquals("000660", p.code)
        assertEquals("SK하이닉스", p.name)
        assertEquals(500000.0, p.entry, 0.001)
        assertEquals(450000.0, p.stop, 0.001)
        assertEquals(650000.0, p.target, 0.001)
        assertEquals(2.35, p.changePct, 0.001)
        assertEquals(1.42, p.volRatio, 0.001)
        assertEquals(MatchLevel.PERFECT, p.match)
        assertFalse(p.weakVolume)
        assertFalse(p.below75)
        assertFalse(p.notConfirmed)
        assertEquals(480000.0, p.ma5!!, 0.001)
        assertEquals("양봉으로 5일선 회복 / 거래량 1.42배", p.reason)
        // flag 류
        val p2 = kr.picks[1]
        assertEquals(MatchLevel.NEAR, p2.match)
        assertTrue(p2.weakVolume)
        assertTrue(p2.notConfirmed)
        assertEquals(0.6, p2.volRatio, 0.001)

        val us = feed.markets.getValue(Market.US)
        assertTrue(us.stale)
        assertEquals("Yahoo Finance 요청 실패 132/132건: HTTP 429", us.lastError)
        assertEquals(1, us.picks.size)

        // 조건 충족 0종목 시장 — 빈 picks 도 유효(억지로 채우지 않은 정직한 결과)
        val jp = feed.markets.getValue(Market.JP)
        assertEquals("2026-12-29", jp.asOfDate)
        assertTrue(jp.picks.isEmpty())
        assertTrue(jp.note!!.contains("억지로 채우지 않음"))
    }

    @Test
    fun parse_rejectsBrokenSchemasAndInvalidValues() {
        assertNull(PicksFeedParser.parse(null))
        assertNull(PicksFeedParser.parse(""))
        assertNull(PicksFeedParser.parse("not json"))
        assertNull(PicksFeedParser.parse("[]"))
        // 구버전·미래 버전 schemaVersion
        assertNull(PicksFeedParser.parse(validFeed.replace("\"schemaVersion\": 1", "\"schemaVersion\": 0")))
        assertNull(PicksFeedParser.parse(validFeed.replace("\"schemaVersion\": 1", "\"schemaVersion\": 2")))
        // generatedAt 없음·형식 오류
        assertNull(PicksFeedParser.parse(validFeed.replace("\"generatedAt\": \"2026-12-29T15:05:00+09:00\",", "")))
        assertNull(PicksFeedParser.parse(validFeed.replace("\"generatedAt\": \"2026-12-29T15:05:00+09:00\"", "\"generatedAt\": \"어제\"")))
        // markets 없음 / 빈 객체
        assertNull(PicksFeedParser.parse("{\"schemaVersion\":1,\"generatedAt\":\"2026-12-29T15:05:00+09:00\"}"))
        assertNull(PicksFeedParser.parse("{\"schemaVersion\":1,\"generatedAt\":\"2026-12-29T15:05:00+09:00\",\"markets\":{}}"))

        // 잘못된 값이 든 시장은 통째로 건너뛰고, 나머지 시장은 받아들인다
        val invalidCases = listOf(
            "잘못된 asOfDate" to validFeed.replace("\"asOfDate\": \"2026-12-29\"", "\"asOfDate\": \"2026-13-99\""),
            "손절가가 진입가 이상" to validFeed.replace("\"stopPrice\":450000.0", "\"stopPrice\":500000.0"),
            "목표가가 진입가 이하" to validFeed.replace("\"targetPrice\":650000.0", "\"targetPrice\":400000.0"),
            "가격 0 이하" to validFeed.replace("\"price\":500000.0", "\"price\":0.0"),
            "티커 없음" to validFeed.replace("\"ticker\":\"000660\"", "\"ticker\":\"\""),
        )
        for ((label, body) in invalidCases) {
            val partial = PicksFeedParser.parse(body)
            assertNotNull("$label: 피드 자체는 나머지 시장으로 유효", partial)
            assertFalse("$label: 깨진 KR 시장은 건너뜀", partial!!.markets.containsKey(Market.KR))
            assertTrue("$label: 나머지 시장은 유지", partial.markets.containsKey(Market.US))
        }

        // 모든 시장이 잘못되면 null
        val allBroken = validFeed
            .replace("\"price\":500000.0", "\"price\":0.0")
            .replace("\"price\":239.1", "\"price\":0.0")
            .replace("\"asOfDate\": \"2026-12-29\"", "\"asOfDate\": \"bad-date\"")
        assertNull(PicksFeedParser.parse(allBroken))
    }

    // ───────────── AppData 교체·캐시 ─────────────

    @Test
    fun applyFeed_replacesPicksAsOfDateAndSnapshot_onlyForFeedMarkets() {
        val feed = PicksFeedParser.parse(validFeed)!!
        val fetchedAt = 1798524000000L
        AppData.applyFeed(feed, fetchedAt)

        // KR: 추천·기준일이 통째로 교체
        val kr = AppData.spec(Market.KR)
        assertEquals(listOf("000660", "018260"), kr.picks.map { it.code })
        assertEquals("2026-12-29", kr.asOfDate)
        assertEquals("2026-12-29", kr.retrievedDate) // generatedAt 의 KST 날짜
        assertEquals(89, kr.candidatesCount)
        assertEquals(1, kr.perfectCount)
        assertEquals(1, kr.nearCount)
        assertNull("동적 데이터에는 내장 검증 배지 없음", kr.verifiedNoteRes)
        assertFalse(kr.stale)
        assertEquals(feed.generatedAtMillis, kr.feedGeneratedAtMillis)
        assertEquals(fetchedAt, kr.feedFetchedAtMillis)
        assertEquals("후보 89개 중 89개 분석 · 조건 충족 3종목", kr.scanNote)
        // 백테스트 스냅샷도 새 추천·추천일 기준으로 재구성된다
        assertEquals("2026-12-29", kr.snapshot.recDate)
        assertEquals(listOf("000660", "018260"), kr.snapshot.stocks.map { it.code })
        assertEquals(1, kr.snapshot.days.size)
        assertEquals(500000.0, kr.snapshot.days[0].prices.getValue("000660"), 0.001)

        // US: stale 표시·사유
        val us = AppData.spec(Market.US)
        assertTrue(us.stale)
        assertEquals("Yahoo Finance 요청 실패 132/132건: HTTP 429", us.staleReason)
        assertEquals("2026-12-28", us.asOfDate)
        assertTrue(us.picks.any { it.code == "DHR" })

        // JP: 빈 picks 도 그대로 반영 (억지로 내장 종목을 채우지 않는다)
        assertTrue(AppData.spec(Market.JP).picks.isEmpty())

        // 피드에 없는 시장은 내장 데이터 그대로
        val tw = AppData.builtInSpec(Market.TW)
        assertEquals(tw.picks, AppData.spec(Market.TW).picks)
        assertEquals("2026-12-28", AppData.spec(Market.TW).asOfDate)

        // 내장 원본은 보존된다
        assertEquals("018260", AppData.builtInSpec(Market.KR).picks.first().code)
        assertEquals("2026-12-24", AppData.builtInSpec(Market.KR).asOfDate)

        // null 을 적용하면 내장 데이터로 되돌아간다
        AppData.applyFeed(null, 0L)
        assertEquals("018260", AppData.spec(Market.KR).picks.first().code)
        assertEquals("2026-12-24", AppData.spec(Market.KR).asOfDate)
        assertNull(AppData.spec(Market.KR).feedGeneratedAtMillis)
        assertNull(AppData.spec(Market.KR).scanNote)
    }

    @Test
    fun store_cachesFeedAndRestoresOnNextCreate() {
        val store = TestaStore(ctx)
        val feed = PicksFeedParser.parse(validFeed)!!
        val at = 1798524000123L
        store.savePicksFeed(validFeed, at)
        assertEquals(at, store.picksFeedFetchedAt())
        assertEquals("000660", AppData.spec(Market.KR).picks.first().code)

        // 앱 재시작을 흉내: 내장 상태로 돌아간 뒤 새 TestaStore 가 캐시에서 복원한다
        AppData.applyFeed(null, 0L)
        assertNull(AppData.spec(Market.KR).feedGeneratedAtMillis)
        TestaStore(ctx)
        assertEquals("000660", AppData.spec(Market.KR).picks.first().code)
        assertEquals(feed.generatedAtMillis, AppData.spec(Market.KR).feedGeneratedAtMillis)
        assertEquals(at, AppData.spec(Market.KR).feedFetchedAtMillis)

        // 캐시가 깨져 있으면 내장 데이터 유지
        ctx.getSharedPreferences(TestaStore.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(TestaStore.KEY_PICKS_FEED, "{broken").commit()
        AppData.applyFeed(null, 0L)
        TestaStore(ctx)
        assertNull(AppData.spec(Market.KR).feedGeneratedAtMillis)
        assertEquals("018260", AppData.spec(Market.KR).picks.first().code)

        // 캐시 삭제 → 내장 데이터
        store.clearPicksFeed()
        AppData.applyFeed(PicksFeedParser.parse(validFeed), 1L)
        TestaStore(ctx)
        assertEquals("018260", AppData.spec(Market.KR).picks.first().code)
        assertNull(AppData.spec(Market.KR).feedGeneratedAtMillis)
        assertEquals(0L, store.picksFeedFetchedAt())
    }

    // ───────────── v1.0.4: asOfBasis·캐시 우회 갱신 ─────────────

    @Test
    fun parse_asOfBasis_todayCloseAndPrevClose() {
        val today = validFeed.replace("\"asOfDate\": \"2026-12-29\",", "\"asOfDate\": \"2026-12-29\", \"asOfBasis\": \"today_close\",")
        val f1 = PicksFeedParser.parse(today)!!
        assertEquals("today_close", f1.markets.getValue(Market.KR).asOfBasis)
        // asOfBasis 가 없는 구버전 피드도 그대로 유효(필드 null)
        assertNull(PicksFeedParser.parse(validFeed)!!.markets.getValue(Market.KR).asOfBasis)
        // 알 수 없는 값은 null 로 무시
        val weird = validFeed.replace("\"asOfDate\": \"2026-12-29\",", "\"asOfDate\": \"2026-12-29\", \"asOfBasis\": \"whatever\",")
        assertNull(PicksFeedParser.parse(weird)!!.markets.getValue(Market.KR).asOfBasis)
        // AppData 에도 반영
        AppData.applyFeed(f1, 1L)
        assertEquals("today_close", AppData.spec(Market.KR).asOfBasis)
        AppData.applyFeed(null, 0L)
        assertNull(AppData.spec(Market.KR).asOfBasis)
    }

    @Test
    fun picksFetcher_appendsCacheBustingTimestampToUrl() {
        assertEquals(
            "https://jootaanim.github.io/testa-note/picks.json?t=1798700000123",
            PicksFetcher.cacheBustedUrl(PicksFetcher.URL, 1798700000123L),
        )
        assertEquals(
            "https://example.com/picks.json?x=1&t=42",
            PicksFetcher.cacheBustedUrl("https://example.com/picks.json?x=1", 42L),
        )
        // 실제 조회 경로 — 테스트 대역을 꽂아도 요청 URL(캐시 우회 쿼리 포함)이 기록된다
        PicksFetcher.testOverride = { validFeed }
        try {
            PicksFetcher.resetTestOverride()
            PicksFetcher.testOverride = { validFeed }
            val body = PicksFetcher.fetch(PicksFetcher.URL, 1798700000999L)
            assertEquals(validFeed, body)
            assertEquals(
                "https://jootaanim.github.io/testa-note/picks.json?t=1798700000999",
                PicksFetcher.lastRequestUrl,
            )
        } finally {
            PicksFetcher.resetTestOverride()
        }
    }

    // ───────────── v1.0.3 호환: 알 수 없는 최상위 필드(history 등) 무시 ─────────────

    @Test
    fun parse_ignoresUnknownTopLevelHistoryAndTrackFields() {
        // 누적 히스토리(history·track)가 추가된 picks.json — 기존 v1.0.3 파서는 모르는 필드를 무시하고 같은 결과를 낸다
        val body = validFeed.trimEnd()
        assertTrue(body.endsWith("}"))
        val withHistory = body.dropLast(1).trimEnd() + """
          ,
          "history": [
            {"id":"scan-KR-2026-12-29","market":"KR","asOfDate":"2026-12-29","round":2,"source":"scan",
             "note":"후보 89개 중 89개 분석","updatedAt":"2026-12-29T16:52:52+09:00","candidatesCount":89,"qualifiedCount":6,
             "picks":[{"ticker":"028050","name":"삼성E&A","price":71600.0,"changePct":3.32,"volRatio":0.87,
                       "match":"NEAR","ma5":71140.0,"stopPrice":63200.0,"targetPrice":96800.0}],
             "track":[{"date":"2026-12-30","close":[72000.0],"high":[72500.0],"low":[71000.0]}]}
          ]
        }"""
        val base = PicksFeedParser.parse(validFeed)
        val withHistoryFeed = PicksFeedParser.parse(withHistory)
        assertNotNull(base)
        assertNotNull(withHistoryFeed)
        assertEquals(base!!.schemaVersion, withHistoryFeed!!.schemaVersion)
        assertEquals(base.generatedAtMillis, withHistoryFeed.generatedAtMillis)
        assertEquals(base.markets.keys, withHistoryFeed.markets.keys)
        for (m in base.markets.keys) {
            val a = base.markets.getValue(m)
            val b = withHistoryFeed.markets.getValue(m)
            assertEquals(a.asOfDate, b.asOfDate)
            assertEquals(a.stale, b.stale)
            assertEquals(a.picks.map { it.code }, b.picks.map { it.code })
            assertEquals(a.picks.map { it.entry }, b.picks.map { it.entry })
            assertEquals(a.picks.map { it.stop }, b.picks.map { it.stop })
            assertEquals(a.picks.map { it.target }, b.picks.map { it.target })
        }
        // history만 있어도 markets 가 없으면 종전처럼 거부한다
        assertNull(PicksFeedParser.parse("{\"schemaVersion\":1,\"generatedAt\":\"2026-12-29T16:52:52+09:00\",\"history\":[]}"))
    }

    // ───────────── v1.0.5: 누적 히스토리(history·track) · 과거 회차 백테스트 ─────────────

    /** markets KR 최신(12-30) + history 회차 3개(내장 1회차 · 스캔 2회차 · 최신 3회차 track 포함) + 깨진 항목들. */
    private val historyFeed = """
        {
          "schemaVersion": 1,
          "generatedAt": "2026-12-31T08:03:37+09:00",
          "markets": {
            "KR": {
              "asOfDate": "2026-12-30", "asOfBasis": "prev_close", "status": "ok", "stale": false, "lastError": null,
              "note": "후보 89개 중 89개 분석 · 조건 충족 10종목 중 상위 3종목", "candidatesCount": 89,
              "picks": [
                {"ticker":"011200","name":"HMM","price":24700.0,"changePct":4.22,"volRatio":2.91,"match":"PERFECT",
                 "stopPrice":21700.0,"targetPrice":33700.0,"reason":"5·25·75 정배열"},
                {"ticker":"035900","name":"JYP Ent.","price":53300.0,"changePct":9.67,"volRatio":5.58,"match":"NEAR",
                 "stopPrice":45500.0,"targetPrice":76700.0}
              ]
            }
          },
          "history": [
            {"id":"r1-KR-2026-12-24","market":"KR","asOfDate":"2026-12-24","source":"builtin","round":1,
             "note":"내장 검증 추천","updatedAt":"",
             "picks":[
               {"ticker":"018260","name":"삼성에스디에스","price":305500.0,"changePct":5.53,"stopPrice":267000.0,"targetPrice":421000.0},
               {"ticker":"086280","name":"현대글로비스","price":234500.0,"changePct":1.96,"stopPrice":207500.0,"targetPrice":315500.0}
             ],
             "track":[
               {"date":"2026-12-28","close":[302500.0,222500.0],"high":[311000.0,234500.0],"low":[299500.0,222000.0]},
               {"date":"2026-12-25","close":[301000.0,230000.0],"high":[302000.0,231000.0],"low":[300000.0,229000.0]},
               {"date":"2026-12-28","close":[302500.0,222500.0],"high":[311000.0,234500.0],"low":[299500.0,222000.0]}
             ]},
            {"id":"scan-KR-2026-12-29","market":"KR","asOfDate":"2026-12-29","source":"scan","round":2,
             "note":"직전 확정 종가 기준","updatedAt":"2026-12-29T16:52:52+09:00",
             "picks":[{"ticker":"028050","name":"삼성E&A","price":71600.0,"stopPrice":63200.0,"targetPrice":96800.0}],
             "track":[{"date":"2026-12-30","close":[72000.0],"high":[72500.0],"low":[71000.0]}]},
            {"id":"scan-KR-2026-12-30","market":"KR","asOfDate":"2026-12-30","source":"scan","round":3,
             "note":"직전 확정 종가 기준","updatedAt":"2026-12-31T08:03:37+09:00",
             "picks":[
               {"ticker":"011200","name":"HMM","price":24700.0,"changePct":4.22,"volRatio":2.91,"match":"PERFECT","stopPrice":21700.0,"targetPrice":33700.0},
               {"ticker":"035900","name":"JYP Ent.","price":53300.0,"changePct":9.67,"volRatio":5.58,"match":"NEAR","stopPrice":45500.0,"targetPrice":76700.0}
             ],
             "track":[{"date":"2026-12-31","close":[25000.0,54000.0],"high":[25200.0,54500.0],"low":[24800.0,53200.0]}]},
            {"id":"bad-market","market":"XX","asOfDate":"2026-12-29","picks":[{"ticker":"A","name":"A","price":10.0,"stopPrice":9.0,"targetPrice":13.0}]},
            {"id":"bad-date","market":"KR","asOfDate":"2026-13-99","picks":[{"ticker":"B","name":"B","price":10.0,"stopPrice":9.0,"targetPrice":13.0}]},
            {"id":"bad-empty","market":"KR","asOfDate":"2026-12-29","picks":[]},
            {"id":"bad-pick","market":"KR","asOfDate":"2026-12-29","picks":[{"ticker":"C","name":"C","price":10.0,"stopPrice":11.0,"targetPrice":13.0}]},
            {"id":"bad-track","market":"KR","asOfDate":"2026-12-26","round":9,
             "picks":[{"ticker":"D","name":"D","price":10.0,"stopPrice":9.0,"targetPrice":13.0}],
             "track":[{"date":"2026-12-30","close":[11.0,12.0]},{"date":"2026-12-31","close":[11.0,12.0]},{"date":"bad-date","close":[11.0]}]},
            7,
            "not-an-object"
          ]
        }
    """.trimIndent()

    @Test
    fun parse_history_readsRoundsAndTrack_andSkipsBrokenRounds() {
        val feed = PicksFeedParser.parse(historyFeed)!!
        assertEquals(4, feed.history.size) // 정상 3회차 + picks 유효(track 만 깨진 bad-track) 1회차
        assertEquals(4, feed.historyFor(Market.KR).size)
        assertTrue(feed.historyFor(Market.US).isEmpty())

        val r1 = feed.history.first { it.id == "r1-KR-2026-12-24" }
        assertEquals(Market.KR, r1.market)
        assertEquals("2026-12-24", r1.asOfDate)
        assertEquals(1, r1.round)
        assertEquals("builtin", r1.source)
        assertEquals(listOf("018260", "086280"), r1.picks.map { it.code })
        assertEquals(305500.0, r1.picks[0].entry, 0.001)
        assertEquals(267000.0, r1.picks[0].stop, 0.001)
        assertEquals(421000.0, r1.picks[0].target, 0.001)
        // track: 날짜 오름차순 + 중복 날짜 제거, 종가·고가·저가 유지
        assertEquals(listOf("2026-12-25", "2026-12-28"), r1.track.map { it.date })
        assertEquals(listOf(302500.0, 222500.0), r1.track[1].close)
        assertEquals(listOf(311000.0, 234500.0), r1.track[1].high)
        assertEquals(listOf(299500.0, 222000.0), r1.track[1].low)

        // changePct·volRatio 가 빠진 compact pick 도 받아들인다(0.0 으로)
        val r2 = feed.history.first { it.id == "scan-KR-2026-12-29" }
        assertEquals(2, r2.round)
        assertEquals(0.0, r2.picks.single().changePct, 0.001)
        assertEquals(0.0, r2.picks.single().volRatio, 0.001)
        assertEquals("028050", r2.picks.single().code)

        // bad-track: 길이가 안 맞는 track 은 버리지만 회차·종목은 살린다
        val badTrack = feed.history.first { it.id == "bad-track" }
        assertEquals("D", badTrack.picks.single().code)
        assertTrue(badTrack.track.isEmpty())
        assertFalse(feed.history.any { it.id.startsWith("bad-") && it.id != "bad-track" })
    }

    @Test
    fun parse_historyMalformed_doesNotBreakMarkets() {
        val base = PicksFeedParser.parse(validFeed)!!
        // history 가 배열이 아니거나 없어도 markets 는 그대로 유효
        val notArray = validFeed.dropLast(1) + ",\"history\":{\"x\":1}}"
        val f1 = PicksFeedParser.parse(notArray)!!
        assertEquals(base.markets.keys, f1.markets.keys)
        assertTrue(f1.history.isEmpty())
        val nullHistory = validFeed.dropLast(1) + ",\"history\":null}"
        assertTrue(PicksFeedParser.parse(nullHistory)!!.history.isEmpty())
    }

    @Test
    fun applyFeed_buildsMultiRoundSnapshots_latestDefault_andMergesTrack() {
        val feed = PicksFeedParser.parse(historyFeed)!!
        AppData.applyFeed(feed, 1234L)
        val kr = AppData.spec(Market.KR)

        // 회차 스냅샷: 오래된 회차 → 최신 회차 (정렬: 12-24 → 12-26 → 12-29 → 12-30, 순서대로 번호 재부여)
        assertEquals(4, kr.snapshots.size)
        assertEquals(listOf(1, 2, 3, 4), kr.snapshots.map { it.round })
        assertEquals("r1-KR-2026-12-24", kr.snapshots[0].id)
        assertEquals("bad-track", kr.snapshots[1].id)
        assertEquals("scan-KR-2026-12-29", kr.snapshots[2].id)
        assertEquals("scan-KR-2026-12-30", kr.snapshots[3].id)

        // 최신 회차가 기본 snapshot — markets picks(사유 포함) + history 3회차 track(12-31) 이 합쳐진다
        assertEquals("scan-KR-2026-12-30", kr.snapshot.id)
        assertEquals(4, kr.snapshot.round)
        assertEquals(listOf("011200", "035900"), kr.snapshot.stocks.map { it.code })
        assertEquals("5·25·75 정배열", kr.snapshot.stocks[0].reason)
        assertEquals(listOf("2026-12-30", "2026-12-31"), kr.snapshot.days.map { it.date })
        assertEquals(DayTag.BASE, kr.snapshot.days[0].tag)
        assertEquals(DayTag.CLOSE, kr.snapshot.days[1].tag)
        assertEquals(25000.0, kr.snapshot.days[1].prices.getValue("011200"), 0.001)
        assertEquals(54500.0, kr.snapshot.days[1].high.getValue("035900"), 0.001)
        assertEquals(24800.0, kr.snapshot.days[1].low.getValue("011200"), 0.001)

        // 1회차: 추천일 BASE + track 일별 CLOSE (12-25, 12-28) 날짜순, 중복 없음
        val r1 = kr.snapshots[0]
        assertEquals("2026-12-24", r1.recDate)
        assertEquals(listOf("2026-12-24", "2026-12-25", "2026-12-28"), r1.days.map { it.date })
        assertEquals(listOf(DayTag.BASE, DayTag.CLOSE, DayTag.CLOSE), r1.days.map { it.tag })
        assertEquals(301000.0, r1.days[1].prices.getValue("018260"), 0.001)
        assertEquals(302500.0, r1.days[2].prices.getValue("018260"), 0.001)
        assertEquals(234500.0, r1.days[2].high.getValue("086280"), 0.001)
        // 추천일 BASE 가격 = 추천 진입가
        assertEquals(305500.0, r1.days[0].prices.getValue("018260"), 0.001)
        assertEquals(234500.0, r1.days[0].prices.getValue("086280"), 0.001)

        // 3회차(scan 12-29): 1종목 · track 12-30
        val r2 = kr.snapshots[2]
        assertEquals(listOf("2026-12-29", "2026-12-30"), r2.days.map { it.date })
        assertEquals(72000.0, r2.days[1].prices.getValue("028050"), 0.001)
        assertEquals(72500.0, r2.days[1].high.getValue("028050"), 0.001)

        // 피드에 없는 시장은 내장 데이터 그대로 + 내장 스펙의 snapshots 는 기본 1개
        val tw = AppData.spec(Market.TW)
        assertEquals(listOf(AppData.builtInSpec(Market.TW).snapshot), tw.snapshots)

        // null 적용 시 내장(단일 회차)으로 복귀
        AppData.applyFeed(null, 0L)
        assertEquals(1, AppData.spec(Market.KR).snapshots.size)
        assertEquals("r1-KR-2026-12-24", AppData.spec(Market.KR).snapshot.id)
    }

    @Test
    fun applyFeed_marketOlderThanNewestHistoryRound_defaultSnapshotFollowsCurrentPicks() {
        // 라이브 사례: markets KR 은 12-29(직전 확정 종가)인데 history 에는 12-30 회차가 남아 있다.
        val feedText = """
            {
              "schemaVersion": 1,
              "generatedAt": "2026-12-31T11:11:12+09:00",
              "markets": {
                "KR": {
                  "asOfDate": "2026-12-29", "status": "ok", "stale": false, "lastError": null,
                  "note": "직전 확정 종가 기준", "candidatesCount": 89,
                  "picks": [
                    {"ticker":"028050","name":"삼성E&A","price":71600.0,"changePct":3.32,"volRatio":0.87,"match":"NEAR","stopPrice":63200.0,"targetPrice":96800.0}
                  ]
                }
              },
              "history": [
                {"id":"scan-KR-2026-12-29","market":"KR","asOfDate":"2026-12-29","source":"scan","round":1,
                 "picks":[{"ticker":"028050","name":"삼성E&A","price":71600.0,"stopPrice":63200.0,"targetPrice":96800.0}],
                 "track":[{"date":"2026-12-30","close":[72000.0],"high":[72500.0],"low":[71000.0]}]},
                {"id":"scan-KR-2026-12-30","market":"KR","asOfDate":"2026-12-30","source":"scan","round":2,
                 "picks":[{"ticker":"011200","name":"HMM","price":24700.0,"stopPrice":21700.0,"targetPrice":33700.0}],
                 "track":[]}
              ]
            }
        """.trimIndent()
        val feed = PicksFeedParser.parse(feedText)!!
        AppData.applyFeed(feed, 1L)
        val kr = AppData.spec(Market.KR)
        assertEquals("2026-12-29", kr.asOfDate)
        assertEquals("2026-12-29", kr.snapshot.recDate)
        assertEquals("scan-KR-2026-12-29", kr.snapshot.id)
        assertEquals(listOf("028050"), kr.snapshot.stocks.map { it.code })
        assertEquals(kr.picks.map { it.code }, kr.snapshot.stocks.map { it.code })
        // 두 회차가 모두 남아 있고(오래된 12-29 → 최신 12-30), 라운드 번호도 연속이다
        assertEquals(listOf(1, 2), kr.snapshots.map { it.round })
        assertEquals(listOf("scan-KR-2026-12-29", "scan-KR-2026-12-30"), kr.snapshots.map { it.id })
        assertEquals(listOf("2026-12-29", "2026-12-30"), kr.snapshots.map { it.recDate })
        // 12-29 회차는 현재 추천 종목 + 12-30 track 종가를 합친다
        assertEquals(listOf("2026-12-29", "2026-12-30"), kr.snapshot.days.map { it.date })
        assertEquals(72000.0, kr.snapshot.days[1].prices.getValue("028050"), 0.001)
        AppData.applyFeed(null, 0L)
    }

    @Test
    fun applyFeed_feedWithoutHistory_keepsSingleLatestSnapshot() {
        val feed = PicksFeedParser.parse(validFeed)!!
        AppData.applyFeed(feed, 1L)
        assertEquals(1, AppData.spec(Market.KR).snapshots.size)
        assertEquals(AppData.spec(Market.KR).snapshot, AppData.spec(Market.KR).snapshots.last())
        assertEquals(1, AppData.spec(Market.KR).snapshot.days.size) // BASE 1일
    }

    @Test
    fun picksForQuotes_collectsLatestAndAllHistoryCodesDistinct() {
        val feed = PicksFeedParser.parse(historyFeed)!!
        // 최신 011200·035900 (P3 picks 011200·035900 은 제외) + 과거 018260·086280·028050·D
        val codes = feed.picksForQuotes(Market.KR).map { it.code }
        assertEquals(listOf("011200", "035900", "018260", "086280", "028050", "D"), codes)
        assertEquals(codes.size, codes.toSet().size)
        assertEquals(codes, AppData.quotePicksFor(Market.KR, feed).map { it.code })

        // 피드가 없을 때는 현재 스펙의 모든 회차 스냅샷 종목(중복 제거)
        AppData.applyFeed(feed, 1L)
        val fromSpec = AppData.quotePicksFor(Market.KR, null).map { it.code }
        assertEquals(codes.toSet(), fromSpec.toSet())
        assertEquals(fromSpec.size, fromSpec.toSet().size)
        // 피드에 없는 시장은 기존 스펙(내장) 종목
        val us = AppData.quotePicksFor(Market.US, feed).map { it.code }
        assertTrue(us.contains("RTX"))
    }

    @Test
    fun pastRoundBacktest_withTodayLiveQuote_reflectsTodayReturnAndOverridesTrackDay() {
        AppData.applyFeed(PicksFeedParser.parse(historyFeed)!!, 1L)
        val r1 = AppData.spec(Market.KR).snapshots.first { it.id == "r1-KR-2026-12-24" }
        val liveToday = BacktestDay(
            date = "2026-12-31", tag = DayTag.CLOSE, noteText = "17:20 기준",
            prices = mapOf("018260" to 320000.0, "086280" to 240000.0),
            high = mapOf("018260" to 321000.0, "086280" to 241000.0),
            low = mapOf("018260" to 318000.0, "086280" to 238000.0),
        )
        val data = BacktestCalc.compute(r1, 10_000_000.0, emptyMap(), liveToday)
        assertEquals(listOf("2026-12-24", "2026-12-25", "2026-12-28", "2026-12-31"), data.days.map { it.date })
        assertEquals("2026-12-31", data.latest!!.date)
        assertEquals(DayTag.CLOSE, data.latest!!.tag)
        // (320000-305500)/305500 = +4.7463%, (240000-234500)/234500 = +2.3454% → +3.5459%
        assertEquals(3.5459, data.portRet, 0.001)
        assertEquals(10_354_587.0, data.value, 100.0)

        // track 에 이미 있는 날짜(12-28)라도 더 최신 시세가 오면 그 날을 덮어쓴다
        val override28 = liveToday.copy(
            date = "2026-12-28", tag = DayTag.CLOSE,
            prices = mapOf("018260" to 305500.0, "086280" to 234500.0),
        )
        val d2 = BacktestCalc.compute(r1, 10_000_000.0, emptyMap(), override28)
        assertEquals(listOf("2026-12-24", "2026-12-25", "2026-12-28"), d2.days.map { it.date })
        assertEquals(0.0, d2.latest!!.port, 0.001)
        assertEquals(305500.0, d2.latest!!.prices.getValue("018260"), 0.001)
    }

    /** 저장소의 실제 docs/picks.json(라이브 스캐너 산출물)을 그대로 파싱해 회차 스냅샷이 유효한지 확인한다. */
    @Test
    fun parse_realDocsPicksJson_buildsValidRoundSnapshotsForEveryMarket() {
        var dir: java.io.File? = java.io.File(System.getProperty("user.dir")).absoluteFile
        var file: java.io.File? = null
        while (dir != null) {
            val f = java.io.File(dir, "docs/picks.json")
            if (f.isFile) { file = f; break }
            dir = dir.parentFile
        }
        val f = file ?: return
        val feed = PicksFeedParser.parse(f.readText())
        assertNotNull(feed)
        assertTrue("history 회차가 있어야 한다", feed!!.history.isNotEmpty())
        AppData.applyFeed(feed, 1L)
        for (m in Market.displayOrder) {
            val spec = AppData.spec(m)
            assertTrue("$m snapshots", spec.snapshots.isNotEmpty())
            assertEquals("$m round 순번", spec.snapshots.indices.map { it + 1 }, spec.snapshots.map { it.round })
            // 기본 스냅샷은 현재 추천(markets)과 같은 회차 — 라이브 데이터에 현재보다 새 날짜의 히스토리 회차가
            // 남아 있어도(스캔이 직전 확정 거래일로 되돌아간 날) 기준일·종목이 picks 와 일치한다.
            assertEquals("$m 기본 스냅샷 기준일", spec.asOfDate, spec.snapshot.recDate)
            assertEquals("$m 최신 종목", spec.snapshot.stocks.map { it.code }, spec.picks.map { it.code })
            assertTrue("$m 스냅샷 날짜 순서", spec.snapshots.last().recDate >= spec.snapshot.recDate)
            for (s in spec.snapshots) {
                assertTrue("$m ${s.id} days", s.days.isNotEmpty())
                assertEquals(s.recDate, s.days.first().date)
                assertEquals(DayTag.BASE, s.days.first().tag)
                assertEquals("$m ${s.id} 날짜순", s.days.map { it.date }.sorted(), s.days.map { it.date })
                assertEquals("$m ${s.id} 날짜 중복 없음", s.days.size, s.days.map { it.date }.toSet().size)
                for (d in s.days.drop(1)) {
                    assertEquals(DayTag.CLOSE, d.tag)
                    for (p in s.stocks) assertTrue("$m ${s.id} ${d.date} ${p.code}", d.prices.containsKey(p.code))
                }
            }
        }
        assertTrue("KR 은 회차가 2개 이상", AppData.spec(Market.KR).snapshots.size >= 2)
        AppData.applyFeed(null, 0L)
    }
}
