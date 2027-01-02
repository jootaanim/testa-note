package com.jootaanim.testanote

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.google.android.gms.ads.RequestConfiguration
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * v1.0.10 — ① 하단 맨 오른쪽 **`앱정보`** 탭 신설 · ② 규칙 15(헤더 `i`/문의 버튼 제거) ·
 * ③ 규칙 13(`MAX_AD_CONTENT_RATING_G` 를 `MobileAds.initialize` 직전에 전역 설정).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class V1010InfoTabTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private val tabKeys = listOf("stocks", "backtest", "principles", "calc", "info")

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
        RuntimeEnvironment.setQualifiers("ko-w360dp-h640dp-xxhdpi")
    }

    private fun exists(tag: String): Boolean =
        compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun textLayout(tag: String): TextLayoutResult {
        val node = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
        val results = ArrayList<TextLayoutResult>()
        val action = node.config[SemanticsActions.GetTextLayoutResult].action
        assertNotNull("no GetTextLayoutResult action for $tag", action)
        action!!.invoke(results)
        assertTrue("no TextLayoutResult for $tag", results.isNotEmpty())
        return results.first()
    }

    private fun readSource(rel: String): String {
        val cwd = File("").absoluteFile
        for (r in listOf(cwd, cwd.parentFile ?: cwd)) {
            val f = File(r, rel)
            if (f.isFile) return f.readText(Charsets.UTF_8)
        }
        error("source not found: $rel (cwd=$cwd)")
    }

    // ───────────────────────── 규칙 13 — MAX_AD_CONTENT_RATING_G ─────────────────────────

    @Test
    fun rule13_requestConfiguration_locksMaxAdContentRatingToG() {
        assertEquals("G", RequestConfiguration.MAX_AD_CONTENT_RATING_G)
        assertEquals("G", AdSafety.MAX_CONTENT_RATING)
        val config = AdSafety.requestConfiguration()
        assertEquals("G", config.maxAdContentRating)
    }

    @Test
    fun rule13_configureThenInitialize_appliesGBeforeInitialize() {
        val calls = ArrayList<String>()
        var seen: RequestConfiguration? = null
        AdSafety.configureThenInitialize(
            applyConfig = { cfg ->
                seen = cfg
                calls.add("setRequestConfiguration:${cfg.maxAdContentRating}")
            },
            initialize = { calls.add("MobileAds.initialize") },
        )
        assertEquals("G", seen?.maxAdContentRating)
        assertEquals(listOf("setRequestConfiguration:G", "MobileAds.initialize"), calls)
    }

    @Test
    fun rule13_bannerSetsRequestConfigurationImmediatelyBeforeInitialize() {
        val banner = readSource("app/src/main/java/com/jootaanim/testanote/AdBanner.kt")
        assertEquals(
            "MobileAds.initialize 호출은 AdBanner 의 딱 한 곳",
            1,
            Regex("MobileAds\\.initialize\\(").findAll(banner).count(),
        )
        assertTrue(
            "AdSafety.configureThenInitialize 로 감싸 initialize 직전에 G 등급을 설정",
            banner.contains("AdSafety.configureThenInitialize(initialize = { MobileAds.initialize(context.applicationContext) {} })"),
        )
        assertFalse(
            "AdBanner 가 RequestConfiguration 을 직접 설정하지 않는다(AdSafety 한 곳에서만)",
            banner.contains("MobileAds.setRequestConfiguration("),
        )
        val safety = readSource("app/src/main/java/com/jootaanim/testanote/AdSafety.kt")
        assertTrue(safety.contains("RequestConfiguration.MAX_AD_CONTENT_RATING_G"))
        assertTrue(safety.contains(".setMaxAdContentRating(MAX_CONTENT_RATING)"))
        val iApply = safety.indexOf("applyConfig(configuration)")
        val iInit = safety.indexOf("initialize()")
        assertTrue("applyConfig → initialize 순서", iApply in 0 until iInit)
    }

    // ───────────────────────── 규칙 15 — 헤더 i / 문의 버튼 제거 ─────────────────────────

    @Test
    fun rule15_headerHasNoInfoOrContactButton_onEveryTab() {
        for (key in tabKeys) {
            compose.onNodeWithTag("tab_$key").performClick()
            compose.waitForIdle()
            assertNull("헤더 i 버튼 없음 — tab_$key", findTagOrNull("btn_info"))
            val texts = ArrayList<String>()
            collectTexts(texts)
            assertFalse("헤더에 i 버튼 없음 — tab_$key: $texts", texts.any { it == "i" || it == "ⓘ" })
            assertTrue("헤더 제목은 유지 — tab_$key", texts.contains("테스타 투자노트"))
            assertTrue("헤더 부제는 유지 — tab_$key", texts.any { it.contains("5·25·75") })
        }
        val source = readSource("app/src/main/java/com/jootaanim/testanote/TestaApp.kt")
        assertFalse(source.contains("btn_info"))
        assertFalse(source.contains("InfoGlyph"))
    }

    private fun findTagOrNull(tag: String): androidx.compose.ui.semantics.SemanticsNode? =
        compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()

    private fun collectTexts(out: MutableList<String>) {
        fun walk(node: androidx.compose.ui.semantics.SemanticsNode) {
            node.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)
                ?.forEach { out.add(it.text) }
            node.children.forEach { walk(it) }
        }
        walk(compose.onNodeWithTag("content_host").fetchSemanticsNode())
    }

    // ───────────────────────── 하단 '앱정보' 탭 ─────────────────────────

    @Test
    fun infoTab_isRightmostFifthTab_andOpensAppInfoContent() {
        val bar = compose.onNodeWithTag("bottom_bar").getUnclippedBoundsInRoot()
        val items = tabKeys.map { key ->
            key to compose.onNodeWithTag("tab_$key").getUnclippedBoundsInRoot()
        }
        // 5개 탭이 모두 보이고 한 줄에 균등하게 놓인다
        for ((key, b) in items) {
            assertTrue("tab_$key 보임", b.right.value > b.left.value && b.bottom.value > b.top.value)
            assertTrue("tab_$key 탭바 안: $b vs $bar", b.left.value >= bar.left.value - 0.5f && b.right.value <= bar.right.value + 0.5f)
            assertTrue("tab_$key 탭바 위쪽 줄: $b vs $bar", b.top.value >= bar.top.value - 0.5f && b.bottom.value <= bar.bottom.value + 0.5f)
        }
        // 왼쪽→오른쪽 순서: 종목 · 백테스트 · 원칙 · 계산기 · 앱정보(맨 오른쪽)
        for (i in 1 until items.size) {
            assertTrue(
                "탭 순서 ${items[i - 1].first} < ${items[i].first}",
                items[i - 1].second.left.value < items[i].second.left.value,
            )
        }
        val info = items.last().second
        for (i in 0 until items.size - 1) {
            assertTrue("앱정보가 ${items[i].first} 보다 오른쪽", info.left.value > items[i].second.right.value - 0.5f || info.left.value > items[i].second.left.value)
        }
        assertEquals("앱정보", compose.onNodeWithTag("tab_label_info", useUnmergedTree = true).let { textOf(it) })

        // 앱정보 탭을 누르면 앱 정보·문의 화면이 탭 본문으로 열린다(오버레이·닫기 버튼 없음)
        compose.onNodeWithTag("tab_info").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("contact_screen").assertIsDisplayed()
        assertFalse("닫기 버튼 없음(탭 전환으로 나감)", exists("contact_close"))
        compose.onNodeWithTag("share_card").assertIsDisplayed()
        compose.onNodeWithTag("btn_share_app").assertIsDisplayed()
        compose.onNodeWithTag("btn_developer_apps").assertIsDisplayed()

        // 기존 안내 요소 모두 보존
        compose.onNodeWithTag("contact_operator").performScrollTo()
        compose.onNodeWithTag("contact_operator").assertTextContains("psdus", substring = true)
        compose.onNodeWithTag("contact_email").performScrollTo()
        compose.onNodeWithTag("contact_email").assertTextContains("psdus0331@gmail.com")
        compose.onNodeWithTag("contact_disclaimer").performScrollTo()
        compose.onNodeWithTag("contact_disclaimer").assertTextContains("참고용으로만 활용해 주세요", substring = true)
        compose.onNodeWithTag("contact_disclaimer").assertTextContains("투자 판단과 책임은 본인에게 있습니다", substring = true)
        compose.onNodeWithTag("btn_contact_page").performScrollTo()
        compose.onNodeWithTag("btn_contact_page").assertIsDisplayed()
        compose.onNodeWithTag("btn_privacy_page").performScrollTo()
        compose.onNodeWithTag("btn_privacy_page").assertIsDisplayed()
        compose.onNodeWithTag("contact_unofficial").performScrollTo()
        compose.onNodeWithTag("contact_unofficial").assertTextContains("테스타 본인 및 공식 제휴 앱이 아닌", substring = true)
        compose.onNodeWithTag("contact_version").performScrollTo()
        compose.onNodeWithTag("contact_version").assertTextContains("v1.0.10")
        compose.onNodeWithText("앱 공유하기").assertExists()
        compose.onNodeWithText("개발자의 다른 앱 보기").assertExists()
    }

    private fun textOf(node: androidx.compose.ui.test.SemanticsNodeInteraction): String =
        node.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text]
            .joinToString("") { it.text }

    @Test
    fun infoTab_shareCardIsTheFirstCardAtTheVeryTop() {
        compose.onNodeWithTag("tab_info").performClick()
        compose.waitForIdle()
        val header = compose.onNodeWithTag("header_title").getUnclippedBoundsInRoot()
        val heading = compose.onNodeWithTag("share_card_heading").getUnclippedBoundsInRoot()
        val share = compose.onNodeWithTag("btn_share_app").getUnclippedBoundsInRoot()
        val dev = compose.onNodeWithTag("btn_developer_apps").getUnclippedBoundsInRoot()
        val operator = compose.onNodeWithTag("contact_operator").getUnclippedBoundsInRoot()
        assertTrue("공유 카드가 헤더 바로 아래 첫 카드: ${header.bottom} / ${heading.top}", heading.top.value >= header.bottom.value - 0.5f)
        assertTrue("앱 공유하기가 카드 제목 아래", share.top.value >= heading.bottom.value - 0.5f)
        assertTrue("개발자의 다른 앱 보기가 앱 공유하기 아래", dev.top.value >= share.bottom.value - 0.5f)
        assertTrue("개발자의 다른 앱 보기가 운영자 카드 위", dev.bottom.value <= operator.top.value + 0.5f)
    }

    @Test
    fun infoTab_layoutNeverOverlapsBannerOrBottomBar() {
        compose.onNodeWithTag("tab_info").performClick()
        compose.waitForIdle()
        assertTrue(
            "본문이 배너 슬롯 위에서 끝난다",
            compose.onNodeWithTag("content_host").getUnclippedBoundsInRoot().bottom <=
                compose.onNodeWithTag("banner_slot").getUnclippedBoundsInRoot().top + 0.5.dp,
        )
        assertTrue(
            "배너 슬롯이 하단 탭바 위에서 끝난다",
            compose.onNodeWithTag("banner_slot").getUnclippedBoundsInRoot().bottom <=
                compose.onNodeWithTag("bottom_bar").getUnclippedBoundsInRoot().top + 0.5.dp,
        )
        assertTrue(
            "하단 탭바가 화면(640dp) 안",
            compose.onNodeWithTag("bottom_bar").getUnclippedBoundsInRoot().bottom.value <= 640f + 0.5f,
        )

        // 배너가 로드된 상태에서도 앱정보 탭 본문·탭바가 겹치지 않는다
        AdBannerTestOverride.forceLoaded = true
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        compose.onNodeWithTag("tab_info").performClick()
        compose.waitForIdle()
        val content = compose.onNodeWithTag("content_host").getUnclippedBoundsInRoot()
        val slot = compose.onNodeWithTag("banner_slot").getUnclippedBoundsInRoot()
        val bar = compose.onNodeWithTag("bottom_bar").getUnclippedBoundsInRoot()
        assertTrue("배너 로드 시 본문이 배너 위에서 끝난다", content.bottom <= slot.top + 0.5.dp)
        assertTrue("배너 로드 시 배너가 탭바 위에서 끝난다", slot.bottom <= bar.top + 0.5.dp)
        assertTrue("배너 로드 시에도 탭바가 화면 안", bar.bottom.value <= 640f + 0.5f)
        compose.onNodeWithTag("share_card").assertIsDisplayed()
    }

    // ───────────────────────── 하단 5탭 라벨 — 360dp 한 줄, 잘림 없음 ─────────────────────────

    /** 탭 라벨이 그 탭 칸(360dp ÷ 5 = 72dp) 안에 한 줄로 꽉 차게 그려지는지 — 줄바꿈·잘림·말줄임 없음. */
    private fun assertTabLabelFits(prefix: String, key: String) {
        val layout = textLayout("tab_label_$key")
        val availPx = with(compose.density) { 72.dp.roundToPx() }
        val lineWidth = layout.getLineRight(0) - layout.getLineLeft(0)
        val text = layout.layoutInput.text.text
        assertEquals("$prefix tab_label_$key 한 줄: '$text'", 1, layout.lineCount)
        assertTrue(
            "$prefix tab_label_$key 가로 잘림: '$text' 줄폭=${lineWidth}px > 칸=${availPx}px " +
                "(overflowW=${layout.didOverflowWidth}, overflowH=${layout.didOverflowHeight}, size=${layout.size.width}x${layout.size.height}, mp=${layout.multiParagraph.width})",
            lineWidth <= availPx + 0.5f,
        )
        assertEquals(
            "$prefix tab_label_$key 가용 폭은 탭 칸(72dp) 이하",
            availPx,
            layout.layoutInput.constraints.maxWidth,
        )
        // 말줄임표(…)가 실제로 붙지 않았는지 — 잘린 줄은 말줄임 문자를 포함하거나 줄폭이 칸을 넘는다.
        assertFalse("$prefix tab_label_$key 말줄임 없음: '$text'", text.contains("…"))
    }

    @Test
    fun bottomTabLabels_fitOnOneLineWithoutClipping_korean() {
        for (key in tabKeys) assertTabLabelFits("[ko]", key)
        assertEquals("앱정보", textOf(compose.onNodeWithTag("tab_label_info", useUnmergedTree = true)))
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-rUS-w360dp-h640dp-xxhdpi")
    fun bottomTabLabels_fitOnOneLineWithoutClipping_english() {
        val expected = listOf("Stocks", "Backtest", "Principles", "Calculator", "App info")
        for ((i, key) in tabKeys.withIndex()) {
            assertTabLabelFits("[en]", key)
            assertEquals(expected[i], textLayout("tab_label_$key").layoutInput.text.text)
        }
    }

    @Test
    fun bottomTabLabels_allTenLanguages_fitOnOneLineAt360dp() {
        val qualifiers = listOf(
            "en-rUS", "ko", "ja", "zh-rTW", "es", "pt-rBR", "de", "fr", "in", "vi",
        )
        for (q in qualifiers) {
            RuntimeEnvironment.setQualifiers("$q-w360dp-h640dp-xxhdpi")
            compose.activityRule.scenario.recreate()
            compose.waitForIdle()
            for (key in tabKeys) assertTabLabelFits("[$q]", key)
            // 앱정보 탭을 누르면 그 언어로 앱 정보 화면이 열린다
            compose.onNodeWithTag("tab_info").performClick()
            compose.waitForIdle()
            compose.onNodeWithTag("contact_screen").assertIsDisplayed()
            compose.onNodeWithTag("tab_stocks").performClick()
            compose.waitForIdle()
        }
    }
}
