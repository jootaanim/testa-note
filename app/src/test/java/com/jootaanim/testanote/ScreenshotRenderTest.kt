package com.jootaanim.testanote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Robolectric API 35 · 1080×1920(xhdpi 360×640dp) 환경에서 핵심 화면을 실제로 렌더해 PNG 로 저장한다.
 * 저장 위치: downloads/testa-note-store-v1.0.10/screenshots/
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotRenderTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private val outDir: File
        get() {
            val env = System.getenv("SCREENSHOT_OUT_DIR")
            val candidates = listOfNotNull(
                env?.takeIf { it.isNotBlank() }?.let { File(it) },
                File("/workspace/downloads/testa-note-store-v1.0.10/screenshots")
                    .takeIf { File("/workspace/downloads").isDirectory },
                File("build/screenshots"),
            )
            for (dir in candidates) {
                if (dir.isDirectory || dir.mkdirs()) return dir
            }
            return File("build/screenshots").apply { mkdirs() }
        }

    @Before
    fun setUp() {
        AdBannerTestOverride.reset()
        QuoteFetcher.resetTestOverride()
        PicksFetcher.resetTestOverride()
        PicksFetcher.testOverride = { null }
        ctx.getSharedPreferences(TestaStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
    }

    @After
    fun tearDown() {
        AdBannerTestOverride.reset()
        QuoteFetcher.resetTestOverride()
        PicksFetcher.resetTestOverride()
        ctx.getSharedPreferences(TestaStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun capture(name: String): File {
        compose.waitForIdle()
        val file = File(outDir, name)
        val decor = compose.activity.window.decorView
        val w = if (decor.width > 0) decor.width else 1080
        val h = if (decor.height > 0) decor.height else 1920
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(242, 244, 246))
        decor.draw(canvas)
        FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
        assertEquals(1080, bmp.width)
        assertEquals(1920, bmp.height)
        assertTrue(file.length() > 10_000)
        println("SCREENSHOT ${file.absolutePath} ${bmp.width}x${bmp.height} ${file.length()} bytes")
        return file
    }

    private fun waitUntil(timeoutMs: Long = 6000, cond: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMs
        while (!cond() && System.currentTimeMillis() < end) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            Thread.sleep(20)
            compose.waitForIdle()
        }
        compose.waitForIdle()
        assertTrue("condition not met within ${timeoutMs}ms", cond())
    }

    private fun tap(tag: String) {
        runCatching { compose.onNodeWithTag(tag).performScrollTo() }
        compose.waitForIdle()
        val node = compose.onNodeWithTag(tag)
        val displayed = runCatching { node.assertIsDisplayed() }.isSuccess
        if (displayed) {
            node.performClick()
        } else {
            // 가로 스크롤 줄 안의 칩 등 세로 화면 밖에 있는 노드는 시맨틱 클릭으로 누른다.
            node.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        }
        compose.waitForIdle()
    }

    private fun sampleFeed(): String = """
        {
          "schemaVersion": 1,
          "generatedAt": "2026-12-31T16:05:00+09:00",
          "source": "Yahoo Finance chart API v8",
          "markets": {
            "KR": {
              "asOfDate": "2026-12-31", "asOfBasis": "today_close", "session": "closed",
              "status": "ok", "stale": false, "lastError": null,
              "note": "후보 89개 중 89개 분석 · 조건 충족 3종목 · 당일 종가 반영",
              "candidatesCount": 89, "analyzedCount": 89, "qualifiedCount": 3,
              "updatedAt": "2026-12-31T16:05:00+09:00",
              "picks": [
                {"ticker":"018260","name":"삼성에스디에스","price":308000.0,"changePct":1.32,"ma5":302000.0,"ma25":264000.0,
                 "ma75":231000.0,"volRatio":1.21,"match":"PERFECT","weakVolume":false,"below75":false,"notConfirmed":false,
                 "stopPrice":291000.0,"targetPrice":359000.0,"reason":"5·25·75 정배열·세 선 우상향 / 양봉으로 5일선 회복 / 거래량 1.21배"},
                {"ticker":"086280","name":"현대글로비스","price":226500.0,"changePct":0.89,"ma5":223000.0,"ma25":210000.0,
                 "ma75":198000.0,"volRatio":0.92,"match":"NEAR","weakVolume":true,"below75":false,"notConfirmed":false,
                 "stopPrice":213000.0,"targetPrice":267000.0,"reason":"5·25·75 정배열·세 선 우상향, 종가 5일선 위 / 거래량 0.92배로 1배 미만"},
                {"ticker":"218410","name":"RFHIC","price":95200.0,"changePct":-0.31,"ma5":93100.0,"ma25":87200.0,
                 "ma75":79800.0,"volRatio":0.74,"match":"NEAR","weakVolume":true,"below75":false,"notConfirmed":true,
                 "stopPrice":88900.0,"targetPrice":114100.0,"reason":"5·25·75 정배열·세 선 우상향, 종가 5일선 위 / 거래량 0.74배로 약세"}
              ]
            }
          },
          "history": [
            {"id":"r1-KR-2026-12-24","market":"KR","asOfDate":"2026-12-24","source":"builtin","round":1,
             "note":"내장 검증 추천 (2026-12-28 앱 내장값)",
             "picks":[
               {"ticker":"018260","name":"삼성에스디에스","price":305500.0,"changePct":5.53,"volRatio":1.22,"match":"PERFECT","ma5":298000.0,"stopPrice":267000.0,"targetPrice":421000.0},
               {"ticker":"086280","name":"현대글로비스","price":234500.0,"changePct":1.96,"volRatio":1.87,"match":"NEAR","ma5":224000.0,"stopPrice":207500.0,"targetPrice":315500.0},
               {"ticker":"218410","name":"RFHIC","price":89900.0,"changePct":4.29,"volRatio":0.62,"match":"NEAR","ma5":85600.0,"stopPrice":79500.0,"targetPrice":121100.0}
             ],
             "track":[
               {"date":"2026-12-28","close":[302500.0,222500.0,94400.0],"high":[311000.0,234500.0,94700.0],"low":[299500.0,222000.0,86800.0]},
               {"date":"2026-12-29","close":[303500.0,223500.0,94100.0],"high":[308000.0,225000.0,95000.0],"low":[300000.0,221000.0,92000.0]},
               {"date":"2026-12-30","close":[305000.0,225000.0,95000.0],"high":[307000.0,227000.0,96000.0],"low":[302000.0,223000.0,93500.0]}
             ]},
            {"id":"scan-KR-2026-12-29","market":"KR","asOfDate":"2026-12-29","source":"scan","round":2,
             "note":"후보 89개 중 89개 분석 · 조건 충족 10종목 중 상위 3종목",
             "picks":[
               {"ticker":"000660","name":"SK하이닉스","price":498000.0,"changePct":3.1,"volRatio":1.8,"match":"PERFECT","stopPrice":450000.0,"targetPrice":642000.0},
               {"ticker":"035420","name":"NAVER","price":215000.0,"changePct":1.4,"volRatio":1.1,"match":"NEAR","stopPrice":196000.0,"targetPrice":272000.0}
             ],
             "track":[{"date":"2026-12-30","close":[501000.0,216500.0],"high":[505000.0,218000.0],"low":[495000.0,213000.0]}]},
            {"id":"scan-KR-2026-12-31","market":"KR","asOfDate":"2026-12-31","source":"scan","round":3,
             "note":"후보 89개 중 89개 분석 · 조건 충족 3종목 · 당일 종가 반영",
             "picks":[
               {"ticker":"018260","name":"삼성에스디에스","price":308000.0,"changePct":1.32,"volRatio":1.21,"match":"PERFECT","stopPrice":291000.0,"targetPrice":359000.0},
               {"ticker":"086280","name":"현대글로비스","price":226500.0,"changePct":0.89,"volRatio":0.92,"match":"NEAR","stopPrice":213000.0,"targetPrice":267000.0},
               {"ticker":"218410","name":"RFHIC","price":95200.0,"changePct":-0.31,"volRatio":0.74,"match":"NEAR","stopPrice":88900.0,"targetPrice":114100.0}
             ],
             "track":[]}
          ]
        }
    """.trimIndent()

    /** v1.0.6 — KR 12종목 충족 피드(기본 5개·3개·10개·전체 선택을 비교하기 위한 샘플). */
    private fun countFeed(): String {
        fun pick(i: Int, price: Double): String {
            val code = "P%02d".format(i)
            val stop = "%.1f".format(price * 0.9)
            val target = "%.1f".format(price * 1.3)
            val match = if (i == 1) "PERFECT" else "NEAR"
            return """{"ticker":"$code","name":"종목$code","price":$price,"changePct":1.0,"volRatio":1.2,"match":"$match","stopPrice":$stop,"targetPrice":$target,"reason":"5·25·75 정배열·세 선 우상향, 종가 5일선 위"}"""
        }
        val picks = (1..12).joinToString(",\n") { pick(it, 1000.0 + it * 10) }
        return """{
          "schemaVersion": 1,
          "generatedAt": "2026-12-31T16:05:00+09:00",
          "markets": {
            "KR": {
              "asOfDate": "2026-12-31", "asOfBasis": "today_close", "session": "closed",
              "status": "ok", "stale": false, "lastError": null,
              "note": "후보 89개 중 89개 분석 · 조건 충족 12종목 · 당일 종가 반영",
              "candidatesCount": 89, "analyzedCount": 89, "qualifiedCount": 12,
              "updatedAt": "2026-12-31T16:05:00+09:00",
              "picks": [$picks]
            }
          }
        }""".trimIndent()
    }

    private fun todayCloseQuotes(): Map<String, LiveQuote> = mapOf(
        "018260" to LiveQuote(308000.0, 1.32, 1.21, "2026-12-31", 309500.0, 303000.0, false,
            ma5 = 302000.0, ma25 = 264000.0, ma75 = 231000.0, aligned = true, above5 = true, qualified = true,
            stop = 291000.0, target = 359000.0),
        "086280" to LiveQuote(226500.0, 0.89, 0.92, "2026-12-31", 227500.0, 224000.0, false,
            ma5 = 223000.0, ma25 = 210000.0, ma75 = 198000.0, aligned = true, above5 = true, qualified = true,
            stop = 213000.0, target = 267000.0),
        "218410" to LiveQuote(91500.0, -3.89, 0.74, "2026-12-31", 95200.0, 91000.0, false,
            ma5 = 93100.0, ma25 = 87200.0, ma75 = 79800.0, aligned = true, above5 = false, qualified = false,
            stop = 88900.0, target = 114100.0),
    )

    @Test
    fun renderStoreScreens() {
        // 01 종목 탭 (한국 · 기본) — 소개 카드가 위에 오도록 스크롤해 기준일 카드의 갱신 버튼까지 보여 준다
        compose.onNodeWithTag("stocks_screen").fetchSemanticsNode()
        runCatching { compose.onNodeWithTag("stocks_intro").performScrollTo() }
        compose.waitForIdle()
        println("SCREENSHOT_BOUNDS intro=" + compose.onNodeWithTag("stocks_intro").getUnclippedBoundsInRoot())
        capture("01_stocks.png")

        // 02 백테스트 탭 — 상단의 갱신 버튼과 요약 카드가 함께 보이도록 스크롤
        compose.onNodeWithTag("tab_backtest").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("backtest_screen").fetchSemanticsNode()
        runCatching { compose.onNodeWithTag("btn_refresh_backtest").performScrollTo() }
        compose.waitForIdle()
        capture("02_backtest.png")

        // 03 원칙 탭 (체크리스트 4개 체크된 상태로 렌더)
        val store = TestaStore(ctx)
        for (i in 1..4) store.setChecked(i, true)
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        compose.onNodeWithTag("tab_principles").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("principles_screen").fetchSemanticsNode()
        capture("03_principles.png")

        // 04 계산기 탭 (삼성에스디에스 계산기에 넣기)
        compose.onNodeWithTag("tab_stocks").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("stock_calc_018260").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("calc_screen").fetchSemanticsNode()
        runCatching { compose.onNodeWithTag("calc_profit").performScrollTo() }
        compose.waitForIdle()
        capture("04_calculator.png")

        // 05 앱정보 탭(v1.0.10) — 헤더 i 버튼 없이 하단 '앱정보' 탭, 첫 카드에 앱 공유하기·개발자의 다른 앱 보기
        compose.onNodeWithTag("tab_info").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("contact_screen").fetchSemanticsNode()
        capture("05_contact.png")

        // 06 v1.0.5 — '갱신' 전: history 피드(1·2·3회차)가 적용된 백테스트에서 1회차 선택 화면
        compose.onNodeWithTag("tab_stocks").performClick()
        compose.waitForIdle()
        TestaStore(ctx).savePicksFeed(sampleFeed(), 1_700_000_000_000L)
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        tap("tab_backtest")
        tap("bt_round_current")
        tap("bt_round_picker_item_r1-KR-2026-12-24")
        runCatching { compose.onNodeWithTag("bt_round_selector").performScrollTo() }
        compose.waitForIdle()
        capture("08_backtest_past_round.png")

        // 06 v1.0.4 — 장마감 후 '갱신': 당일 종가 기준 추천·시세·손절/목표·평가 표시
        compose.onNodeWithTag("tab_stocks").performClick()
        compose.waitForIdle()
        PicksFetcher.testOverride = { sampleFeed() }
        QuoteFetcher.testOverride = { _, picks ->
            val all = todayCloseQuotes()
            picks.associate { it.code to (all[it.code] ?: LiveQuote(500000.0, 0.0, null, "2026-12-31")) }
        }
        compose.onNodeWithTag("btn_refresh_stocks").performScrollTo().performClick()
        waitUntil { TestaStore(ctx).liveMeta(Market.KR) != null }
        runCatching { compose.onNodeWithTag("stocks_asof").performScrollTo() }
        compose.waitForIdle()
        capture("06_today_close_basis.png")
        runCatching { compose.onNodeWithTag("stock_card_018260").performScrollTo() }
        compose.waitForIdle()
        capture("07_today_close_stocks.png")

        // 09 v1.0.5 — '갱신' 후: 과거 1회차에 오늘(2026-12-31) 시세가 반영된 모습(상단 요약·회차 칩)
        tap("tab_backtest")
        tap("bt_round_current")
        tap("bt_round_picker_item_r1-KR-2026-12-24")
        runCatching { compose.onNodeWithTag("bt_round_selector").performScrollTo() }
        compose.waitForIdle()
        capture("09_backtest_past_round_today.png")
        // 오늘 시세가 붙은 일별 상세 표까지 보이도록 스크롤
        runCatching { compose.onNodeWithTag("bt_day_2026-12-31").performScrollTo() }
        compose.waitForIdle()
        capture("10_backtest_past_round_today_days.png")
        // 1회차 오늘 기준 수익률·평가금액 요약으로 다시 스크롤
        runCatching { compose.onNodeWithTag("bt_port_return").performScrollTo() }
        compose.waitForIdle()
        capture("11_backtest_past_round_today_return.png")

        // v1.0.6 — 표시 개수 선택: 기본 5개(상위 5개) 화면과 전체·10개 선택 화면
        TestaStore(ctx).savePicksFeed(countFeed(), 1_700_000_000_000L)
        TestaStore(ctx).clearLiveQuotes(Market.KR)
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        tap("count_chip_5")
        runCatching { compose.onNodeWithTag("filter_all").performScrollTo() }
        compose.waitForIdle()
        capture("01_top5_default.png")
        tap("count_chip_all")
        runCatching { compose.onNodeWithTag("filter_all").performScrollTo() }
        compose.waitForIdle()
        capture("02_count_selector.png")
        tap("count_chip_10")
        runCatching { compose.onNodeWithTag("filter_all").performScrollTo() }
        compose.waitForIdle()
        capture("03_count_10.png")

        // v1.0.7 — 백테스트 한 줄 회차 선택 바 + 열린 전체 회차 선택 목록
        TestaStore(ctx).savePicksFeed(sampleFeed(), 1_700_000_000_000L)
        TestaStore(ctx).clearLiveQuotes(Market.KR)
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        tap("tab_backtest")
        // 기본 선택은 가장 최근에 생성한 회차(3회차 · 12/31)
        runCatching { compose.onNodeWithTag("bt_round_selector").performScrollTo() }
        compose.waitForIdle()
        capture("01_bt_single_line.png")
        tap("bt_round_current")
        compose.onNodeWithTag("bt_round_picker").fetchSemanticsNode()
        compose.waitForIdle()
        capture("02_bt_picker_open.png")
    }

    /** v1.0.10 — 영어(360dp)에서도 하단 5탭 라벨이 한 줄로 잘리지 않고 헤더에 i 버튼이 없는지 육안 검수용. */
    @Test
    @Config(sdk = [35], qualifiers = "en-rUS-w360dp-h640dp-xxhdpi")
    fun renderEnglishMainAndInfoTabs() {
        compose.onNodeWithTag("stocks_screen").fetchSemanticsNode()
        runCatching { compose.onNodeWithTag("stocks_intro").performScrollTo() }
        compose.waitForIdle()
        capture("01_stocks_en.png")
        compose.onNodeWithTag("tab_info").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("contact_screen").fetchSemanticsNode()
        capture("05_contact_en.png")
    }
}
