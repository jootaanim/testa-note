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
}
