package com.jootaanim.testanote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
 * 저장 위치: downloads/testa-note-store-v1.0.4/screenshots/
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
                File("/workspace/downloads/testa-note-store-v1.0.4/screenshots")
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
          }
        }
    """.trimIndent()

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

        // 05 문의하기 / 앱 정보 (보너스 검수용)
        compose.onNodeWithTag("btn_info").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("contact_screen").fetchSemanticsNode()
        capture("05_contact.png")

        // 06 v1.0.4 — 장마감 후 '갱신': 당일 종가 기준 추천·시세·손절/목표·평가 표시
        compose.onNodeWithTag("contact_close").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("tab_stocks").performClick()
        compose.waitForIdle()
        PicksFetcher.testOverride = { sampleFeed() }
        QuoteFetcher.testOverride = { _, picks ->
            val all = todayCloseQuotes()
            picks.associate { it.code to (all[it.code] ?: LiveQuote(1.0, 0.0, null, "2026-12-31")) }
        }
        compose.onNodeWithTag("btn_refresh_stocks").performScrollTo().performClick()
        waitUntil { TestaStore(ctx).liveMeta(Market.KR) != null }
        runCatching { compose.onNodeWithTag("stocks_asof").performScrollTo() }
        compose.waitForIdle()
        capture("06_today_close_basis.png")
        runCatching { compose.onNodeWithTag("stock_card_018260").performScrollTo() }
        compose.waitForIdle()
        capture("07_today_close_stocks.png")
    }
}
