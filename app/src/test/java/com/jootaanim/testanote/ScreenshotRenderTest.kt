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
 * 저장 위치: downloads/testa-note-store-v1.0.1/screenshots/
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
                File("/workspace/downloads/testa-note-store-v1.0.1/screenshots")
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
        ctx.getSharedPreferences(TestaStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
    }

    @After
    fun tearDown() {
        AdBannerTestOverride.reset()
        QuoteFetcher.resetTestOverride()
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
    }
}
