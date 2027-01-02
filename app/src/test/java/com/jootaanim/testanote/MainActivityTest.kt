package com.jootaanim.testanote

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        AdBannerTestOverride.reset()
        QuoteFetcher.resetTestOverride()
        PicksFetcher.resetTestOverride()
        // 기본은 picks.json 없음(네트워크 미시도) — 피드 시나리오 테스트에서만 override 한다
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

    private fun scrollTo(tag: String) {
        runCatching { compose.onNodeWithTag(tag).performScrollTo() }
        compose.waitForIdle()
    }

    private fun click(tag: String) {
        scrollTo(tag)
        val node = compose.onNodeWithTag(tag)
        val displayed = runCatching { node.assertIsDisplayed() }.isSuccess
        if (displayed) {
            node.performClick()
        } else {
            // 가로 스크롤 줄 안의 칩처럼 세로 화면 밖에 있는 노드는 시맨틱 클릭(action)으로 누른다.
            node.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        }
        compose.waitForIdle()
    }

    private fun assertShown(tag: String) {
        scrollTo(tag)
        compose.onNodeWithTag(tag).assertIsDisplayed()
    }

    private fun exists(tag: String): Boolean =
        compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    /** Dispatchers.IO 작업 완료를 기다리며 Robolectric 메인 루퍼와 Compose 를 번갈아 진행시킨다. */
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

    private fun krLiveQuotes(): Map<String, LiveQuote> = mapOf(
        "018260" to LiveQuote(303500.0, -0.817, 0.58, "2026-12-28", 311000.0, 299500.0, false),
        "086280" to LiveQuote(223500.0, -4.894, 0.66, "2026-12-28", 234500.0, 221500.0, false),
        "218410" to LiveQuote(94100.0, 4.905, 1.10, "2026-12-28", 95000.0, 86800.0, false),
    )

    // ───────────── 레이아웃 · 광고 ID ─────────────

    @Test
    fun layout_verticalColumn_bannerSlotNeverCoversContent() {
        assertShown("stocks_screen")
        val content = compose.onNodeWithTag("content_host").getUnclippedBoundsInRoot()
        val slot = compose.onNodeWithTag("banner_slot").getUnclippedBoundsInRoot()
        val bar = compose.onNodeWithTag("bottom_bar").getUnclippedBoundsInRoot()
        assertEquals("로드 전·실패 시 배너 슬롯 높이 0", 0f, (slot.bottom - slot.top).value, 0.5f)
        assertTrue("본문이 탭바 위에서 끝난다", content.bottom <= bar.top + 0.5.dp)
        assertTrue("탭바는 화면 안", bar.bottom.value <= 640f + 0.5f)

        // 배너 로드 상태: 슬롯이 배너 높이만큼 자리를 차지하고 본문은 그만큼 줄어든다.
        AdBannerTestOverride.forceLoaded = true
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        assertShown("stocks_screen")
        val content2 = compose.onNodeWithTag("content_host").getUnclippedBoundsInRoot()
        val slot2 = compose.onNodeWithTag("banner_slot").getUnclippedBoundsInRoot()
        val bar2 = compose.onNodeWithTag("bottom_bar").getUnclippedBoundsInRoot()
        val slotHeight = slot2.bottom - slot2.top
        assertTrue("배너 슬롯이 배너 높이(60dp) 이상 차지: $slotHeight", slotHeight >= 60.dp)
        assertTrue("본문이 배너 위에서 끝난다(겹침 없음)", content2.bottom <= slot2.top + 0.5.dp)
        assertTrue("배너가 탭바 위에서 끝난다", slot2.bottom <= bar2.top + 0.5.dp)
        assertEquals(
            "배너가 차지한 높이만큼 본문이 줄어든다",
            ((content.bottom - content.top) - (content2.bottom - content2.top)).value,
            slotHeight.value,
            1.5f,
        )
        assertEquals("탭바는 배너 유무와 무관하게 화면 아래 고정", bar.bottom.value, bar2.bottom.value, 0.5f)

        // 다른 탭에서도 같은 3단 구조
        click("tab_backtest")
        assertTrue(compose.onNodeWithTag("content_host").getUnclippedBoundsInRoot().bottom <= compose.onNodeWithTag("banner_slot").getUnclippedBoundsInRoot().top + 0.5.dp)
        click("tab_principles")
        assertTrue(compose.onNodeWithTag("content_host").getUnclippedBoundsInRoot().bottom <= compose.onNodeWithTag("banner_slot").getUnclippedBoundsInRoot().top + 0.5.dp)
        click("tab_calc")
        assertTrue(compose.onNodeWithTag("banner_slot").getUnclippedBoundsInRoot().bottom <= compose.onNodeWithTag("bottom_bar").getUnclippedBoundsInRoot().top + 0.5.dp)
        click("tab_info")
        assertShown("contact_screen")
        assertTrue(compose.onNodeWithTag("content_host").getUnclippedBoundsInRoot().bottom <= compose.onNodeWithTag("banner_slot").getUnclippedBoundsInRoot().top + 0.5.dp)
        assertTrue(compose.onNodeWithTag("bottom_bar").getUnclippedBoundsInRoot().bottom.value <= 640f + 0.5f)
    }

    @Test
    fun admobIds_matchBuildVariant() {
        val appInfo = ctx.packageManager.getApplicationInfo(ctx.packageName, android.content.pm.PackageManager.GET_META_DATA)
        val appId = appInfo.metaData?.getString("com.google.android.gms.ads.APPLICATION_ID")
        val bannerId = ctx.getString(R.string.admob_banner_unit_id)
        if (BuildConfig.DEBUG) {
            assertEquals("ca-app-pub-3940256099942544~3347511713", appId)
            assertEquals("ca-app-pub-3940256099942544/6300978111", bannerId)
        } else {
            assertEquals("ca-app-pub-4656291081553950~6287280434", appId)
            assertEquals("ca-app-pub-4656291081553950/3083008926", bannerId)
        }
    }

    @Test
    fun manifest_declaresAdMobPermissionsOnly() {
        val perms = ctx.packageManager
            .getPackageInfo(ctx.packageName, android.content.pm.PackageManager.GET_PERMISSIONS)
            .requestedPermissions?.toList() ?: emptyList()
        assertTrue(perms.contains("android.permission.INTERNET"))
        assertTrue(perms.contains("android.permission.ACCESS_NETWORK_STATE"))
        assertTrue(perms.contains("com.google.android.gms.permission.AD_ID"))
        assertFalse("알림 권한 없음", perms.contains("android.permission.POST_NOTIFICATIONS"))
        assertFalse("부팅 수신 없음", perms.contains("android.permission.RECEIVE_BOOT_COMPLETED"))
    }

    // ───────────── 종목 탭 ─────────────

    @Test
    fun stocksTab_showsIntroDisclaimerThreeStocksAndFilter() {
        assertShown("stocks_screen")
        compose.onNodeWithTag("header_title").assertTextContains("테스타 투자노트")
        compose.onNodeWithTag("stocks_intro").assertTextContains("일본 슈퍼개미 테스타의 매매법")
        compose.onNodeWithTag("stocks_disclaimer").assertTextContains("참고용으로만 활용해 주세요", substring = true)
        compose.onNodeWithTag("stocks_disclaimer").assertTextContains("투자 판단과 책임은 본인에게 있습니다", substring = true)
        assertShown("stock_card_018260")
        assertShown("stock_card_086280")
        assertShown("stock_card_218410")
        compose.onNodeWithTag("stock_price_018260").assertTextContains("305,500원")
        compose.onNodeWithTag("stock_site_018260").assertTextContains("네이버 증권 ↗")
        compose.onNodeWithTag("stock_badge_018260").assertTextContains("완벽 일치", substring = true)
        compose.onNodeWithTag("stocks_asof").assertTextContains("2026-12-24", substring = true)
        compose.onNodeWithTag("stocks_meta").assertTextContains("후보 67개", substring = true)

        // 필터: 완벽 일치 → 1개, 근접 → 2개, 전체 → 3개
        click("filter_perfect")
        assertShown("stock_card_018260")
        assertFalse(exists("stock_card_086280"))
        assertFalse(exists("stock_card_218410"))
        click("filter_near")
        assertFalse(exists("stock_card_018260"))
        assertShown("stock_card_086280")
        assertShown("stock_card_218410")
        click("filter_all")
        assertShown("stock_card_018260")
        assertShown("stock_card_086280")
    }

    @Test
    fun marketChips_switchAndPersist_siteBadgeAndDataFollow() {
        val store = TestaStore(ctx)
        assertEquals(Market.KR, store.selectedMarket())

        click("market_chip_JP")
        assertEquals(Market.JP, store.selectedMarket())
        assertShown("stock_card_5108")
        compose.onNodeWithTag("stock_site_5108").assertTextContains("Yahoo! 파이낸스 재팬 ↗")
        compose.onNodeWithTag("stocks_asof").assertTextContains("2026-12-28", substring = true)
        assertFalse(exists("stock_card_018260"))
        click("market_chip_US")
        assertShown("stock_card_RTX")
        assertShown("stock_card_MA")
        assertShown("stock_card_GE")
        compose.onNodeWithTag("stock_price_RTX").assertTextContains("$211.38")
        compose.onNodeWithTag("stock_site_RTX").assertTextContains("Yahoo 파이낸스 ↗")
        compose.onNodeWithTag("stocks_asof").assertTextContains("2026-12-24", substring = true)

        click("market_chip_BR")
        assertShown("stock_card_VIVT3")
        assertShown("picks_few")
        compose.onNodeWithTag("stock_price_VIVT3").assertTextContains("R$36.10")

        click("market_chip_VN")
        assertShown("stock_card_VJC")
        assertShown("stock_card_PET")
        compose.onNodeWithTag("stock_site_VJC").assertTextContains("TradingView ↗")
        compose.onNodeWithTag("stock_price_VJC").assertTextContains("141,000₫")

        // 재생성 후에도 선택한 시장이 유지된다
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        assertShown("stock_card_VJC")
        assertEquals(Market.VN, TestaStore(ctx).selectedMarket())

        // 검색창으로 다른 티커를 입력해 열기
        compose.onNodeWithTag("stocks_search_input").performTextInput("vnm")
        click("btn_search_open")
        assertFalse(exists("search_error"))
        compose.onNodeWithTag("stocks_search_input").performTextReplacement("한글")
        click("btn_search_open")
        assertShown("search_error")
    }

    @Test
    fun useInCalculator_fillsEntryStopAndNavigates() {
        click("stock_calc_018260")
        assertShown("calc_screen")
        compose.onNodeWithTag("calc_context").assertTextContains("삼성에스디에스", substring = true)
        compose.onNodeWithTag("calc_entry").assertTextContains("305,500")
        compose.onNodeWithTag("calc_stop").assertTextContains("267,000")
        compose.onNodeWithTag("calc_qty").assertTextContains("5주")
        compose.onNodeWithTag("calc_invest").assertTextContains("1,527,500원")
        compose.onNodeWithTag("calc_weight").assertTextContains("15.3%", substring = true)
        compose.onNodeWithTag("calc_max_loss").assertTextContains("200,000원")
        compose.onNodeWithTag("calc_stop_pct").assertTextContains("12.6%")
        compose.onNodeWithTag("calc_r1").assertTextContains("344,000원")
        compose.onNodeWithTag("calc_target").assertTextContains("421,000원")
        compose.onNodeWithTag("calc_profit").assertTextContains("577,500원")
        compose.onNodeWithTag("calc_ratio_badge").assertTextContains("3 : 1", substring = true)
    }

    @Test
    fun calculator_validationLimitAndResistance() {
        click("tab_calc")
        assertShown("calc_screen")
        compose.onNodeWithTag("calc_hint").assertTextContains("진입가와 손절가를 입력하면", substring = true)

        compose.onNodeWithTag("calc_entry").performTextReplacement("10000")
        compose.onNodeWithTag("calc_stop").performTextReplacement("12000")
        compose.waitForIdle()
        compose.onNodeWithTag("calc_hint").assertTextContains("손절가는 진입가보다 낮아야", substring = true)

        compose.onNodeWithTag("calc_stop").performTextReplacement("9000")
        compose.waitForIdle()
        // R=1,000 · maxLoss=200,000 → 200주 (afford 1000주)
        compose.onNodeWithTag("calc_qty").assertTextContains("200주")
        compose.onNodeWithTag("calc_target").assertTextContains("13,000원")

        compose.onNodeWithTag("calc_resist").performTextReplacement("11000")
        compose.waitForIdle()
        assertShown("calc_resist_warn")
        compose.onNodeWithTag("calc_resist_warn").assertTextContains("절반", substring = true)

        compose.onNodeWithTag("calc_resist").performTextReplacement("20000")
        compose.waitForIdle()
        assertShown("calc_resist_ok")
        assertFalse(exists("calc_resist_warn"))

        // 허용 손실이 1주당 손절폭보다 작으면 0주 안내 (손실 0.01%=1,000원 < R=2,000원)
        compose.onNodeWithTag("calc_stop").performTextReplacement("8000")
        compose.onNodeWithTag("calc_loss_pct").performTextReplacement("0.01")
        compose.waitForIdle()
        compose.onNodeWithTag("calc_limit_note").assertTextContains("0주", substring = true)
        compose.onNodeWithTag("calc_qty").assertTextContains("0주")
    }

    // ───────────── 원칙 탭 ─────────────

    @Test
    fun checklist_togglePersistProgressAndReset() {
        click("tab_principles")
        assertShown("principles_screen")
        compose.onNodeWithTag("principles_disclaimer").assertTextContains("참고용으로만", substring = true)
        compose.onNodeWithTag("checklist_progress").assertTextContains("0 / 7 확인 완료")

        click("check_1")
        compose.onNodeWithTag("checklist_progress").assertTextContains("1 / 7 확인 완료")
        assertTrue(TestaStore(ctx).isChecked(1))
        assertFalse(exists("checklist_done"))

        for (i in 2..7) click("check_$i")
        compose.onNodeWithTag("checklist_progress").assertTextContains("7 / 7 확인 완료")
        assertShown("checklist_done")

        // 재생성 후에도 유지
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        click("tab_principles")
        compose.onNodeWithTag("checklist_progress").assertTextContains("7 / 7 확인 완료")

        // 초기화
        click("btn_checklist_reset")
        compose.onNodeWithTag("checklist_progress").assertTextContains("0 / 7 확인 완료")
        assertEquals(0, TestaStore(ctx).checkedCount())
        assertFalse(exists("checklist_done"))

        // 규칙·사실 보완·출처
        assertShown("rules_a")
        assertShown("rules_b")
        compose.onNodeWithText("A. 5·25·75일 정형화 룰", substring = true).assertExists()
        compose.onNodeWithText("B. 일본 원문 인터뷰 실전 원칙", substring = true).assertExists()
        assertShown("fact_box")
        assertShown("source_1")
        assertShown("source_3")
    }

    // ───────────── 백테스트 탭 ─────────────

    @Test
    fun backtest_krOverview_manualAddEditDeleteValidationReset() {
        click("tab_backtest")
        assertShown("backtest_screen")
        compose.onNodeWithTag("bt_disclaimer").assertTextContains("참고용으로만", substring = true)
        compose.onNodeWithTag("bt_basis").assertTextContains("2026-12-24", substring = true)
        compose.onNodeWithTag("bt_basis").assertTextContains("13:19 기준", substring = true)
        compose.onNodeWithTag("bt_basis").assertTextContains("12/25", substring = true)
        compose.onNodeWithTag("bt_port_return").assertTextContains("-0.36%")
        compose.onNodeWithTag("bt_pnl").assertTextContains("-36,457원")
        compose.onNodeWithTag("bt_value").assertTextContains("9,963,543원")
        compose.onNodeWithTag("bt_mfe").assertTextContains("-0.36%", substring = true)
        compose.onNodeWithTag("bt_mae").assertTextContains("-0.36%", substring = true)
        assertShown("bt_stock_018260")
        assertShown("bt_stock_218410")
        assertShown("bt_chart")
        assertShown("bt_day_2026-12-24")
        assertShown("bt_day_2026-12-28")
        assertFalse(exists("bt_no_track"))

        // 유효성 검사: 잘못된 날짜
        compose.onNodeWithTag("bt_date_input").performTextReplacement("2026-13-99")
        click("btn_bt_save")
        compose.onNodeWithTag("bt_msg").assertTextContains("YYYY-MM-DD", substring = true)
        // 추천일 당일·이전
        compose.onNodeWithTag("bt_date_input").performTextReplacement("2026-12-24")
        click("btn_bt_save")
        compose.onNodeWithTag("bt_msg").assertTextContains("추천일(2026-12-24) 다음 날짜부터", substring = true)
        // 가격 누락
        compose.onNodeWithTag("bt_date_input").performTextReplacement("2026-12-29")
        click("btn_bt_save")
        compose.onNodeWithTag("bt_msg").assertTextContains("삼성에스디에스 가격을 숫자로", substring = true)

        // 수동 추가
        compose.onNodeWithTag("bt_price_018260").performTextInput("310000")
        compose.onNodeWithTag("bt_price_086280").performTextInput("240000")
        compose.onNodeWithTag("bt_price_218410").performTextInput("95000")
        click("btn_bt_save")
        compose.onNodeWithTag("bt_msg").assertTextContains("2026-12-29 가격을 저장했어요", substring = true)
        assertShown("bt_day_2026-12-29")
        compose.onNodeWithTag("bt_port_return").assertTextContains("+3.16%")
        assertEquals(1, TestaStore(ctx).manualDays(Market.KR).size)
        assertEquals(310000.0, TestaStore(ctx).manualDays(Market.KR)["2026-12-29"]!!["018260"]!!, 0.001)

        // 같은 날짜 다시 저장 → 수정
        compose.onNodeWithTag("bt_price_018260").performTextInput("320000")
        compose.onNodeWithTag("bt_price_086280").performTextInput("240000")
        compose.onNodeWithTag("bt_price_218410").performTextInput("95000")
        click("btn_bt_save")
        compose.onNodeWithTag("bt_day_price_018260_2026-12-29", useUnmergedTree = true).assertTextContains("320,000원")
        compose.onNodeWithTag("bt_port_return").assertTextContains("+4.25%")

        // 삭제
        click("bt_delete_2026-12-29")
        compose.onNodeWithTag("bt_msg").assertTextContains("2026-12-29 수동 가격을 삭제했어요", substring = true)
        assertFalse(exists("bt_day_2026-12-29"))
        compose.onNodeWithTag("bt_port_return").assertTextContains("-0.36%")
        assertTrue(TestaStore(ctx).manualDays(Market.KR).isEmpty())

        // 추가 후 초기화
        compose.onNodeWithTag("bt_date_input").performTextReplacement("2026-12-30")
        compose.onNodeWithTag("bt_price_018260").performTextReplacement("310000")
        compose.onNodeWithTag("bt_price_086280").performTextReplacement("240000")
        compose.onNodeWithTag("bt_price_218410").performTextReplacement("95000")
        click("btn_bt_save")
        assertShown("bt_day_2026-12-30")
        click("btn_bt_reset")
        compose.onNodeWithTag("bt_msg").assertTextContains("모두 지웠어요", substring = true)
        assertFalse(exists("bt_day_2026-12-30"))
        click("btn_bt_reset")
        compose.onNodeWithTag("bt_msg").assertTextContains("지울 수동 가격이 없어요", substring = true)
    }

    @Test
    fun backtest_marketSwitch_otherMarketsHaveNoFabricatedTrackData() {
        click("tab_backtest")
        click("bt_market_chip_US")
        assertShown("bt_no_track")
        assertShown("bt_stock_RTX")
        assertShown("bt_stock_MA")
        assertShown("bt_stock_GE")
        compose.onNodeWithTag("bt_port_return").assertTextContains("0.00%")
        compose.onNodeWithTag("bt_basis").assertTextContains("2026-12-24", substring = true)
        compose.onNodeWithTag("bt_principal_input").assertTextContains("10,000.00")

        // 원금 변경 → 평가금액·손익 반영
        compose.onNodeWithTag("bt_principal_input").performTextReplacement("20000")
        compose.waitForIdle()
        assertEquals(20000.0, TestaStore(ctx).principal(Market.US), 0.001)

        // 수동 가격 추가 → 추적 시작
        compose.onNodeWithTag("bt_date_input").performTextReplacement("2026-12-28")
        compose.onNodeWithTag("bt_price_RTX").performTextReplacement("220")
        compose.onNodeWithTag("bt_price_MA").performTextReplacement("700")
        compose.onNodeWithTag("bt_price_GE").performTextReplacement("370")
        click("btn_bt_save")
        assertShown("bt_day_2026-12-28")
        compose.onNodeWithTag("bt_port_return").assertTextContains("+2.98%")
        assertFalse(exists("bt_no_track"))

        // 시장을 바꾸면 그 시장의 저장분만 보인다
        click("bt_market_chip_KR")
        compose.onNodeWithTag("bt_port_return").assertTextContains("-0.36%")
        assertShown("bt_day_2026-12-24")
        click("bt_market_chip_US")
        compose.onNodeWithTag("bt_port_return").assertTextContains("+2.98%")
    }

    // ───────────── 문의하기 / 앱 정보 (v1.0.10 — 하단 '앱정보' 탭) ─────────────

    @Test
    fun contactScreen_showsOperatorEmailDisclaimerUnofficialAndCopy() {
        // v1.0.10 — 헤더 i 버튼 대신 하단 맨 오른쪽 '앱정보' 탭으로 연다.
        assertFalse("헤더 i 버튼 없음(규칙 15)", exists("btn_info"))
        click("tab_info")
        assertShown("contact_screen")
        compose.onNodeWithTag("contact_operator").assertTextContains("psdus", substring = true)
        compose.onNodeWithTag("contact_email").assertTextContains("psdus0331@gmail.com")
        compose.onNodeWithTag("contact_disclaimer").assertTextContains("참고용으로만 활용해 주세요", substring = true)
        compose.onNodeWithTag("contact_disclaimer").assertTextContains("투자 판단과 책임은 본인에게 있습니다", substring = true)
        compose.onNodeWithTag("contact_unofficial").assertTextContains("테스타 본인 및 공식 제휴 앱이 아닌", substring = true)
        assertShown("btn_email_open")
        assertShown("btn_contact_page")
        assertShown("btn_privacy_page")
        compose.onNodeWithTag("contact_version").assertTextContains("v1.0.10")

        click("btn_email_copy")
        assertShown("contact_email_copied")

        // 다른 탭으로 갔다가 돌아와도 '앱정보' 탭이 그대로 열린다
        click("tab_stocks")
        assertShown("stocks_screen")
        assertFalse(exists("contact_screen"))
        click("tab_info")
        assertShown("contact_screen")
    }

    // ───────────── 공개 시세 갱신 버튼 ─────────────

    @Test
    fun refreshButton_stocksTab_fetchesLiveQuotesShowsTimestampAndPersists() {
        QuoteFetcher.testOverride = { _, _ -> krLiveQuotes() }
        scrollTo("btn_refresh_stocks")
        compose.onNodeWithTag("btn_refresh_stocks").assertTextContains("갱신", substring = true)
        assertFalse(exists("stock_live_018260"))

        click("btn_refresh_stocks")
        waitUntil { TestaStore(ctx).liveMeta(Market.KR) != null }

        // 화면 값이 실제 조회값으로 바뀌고 최신 시세 배지·조회 시각이 표시된다
        assertShown("stock_live_018260")
        compose.onNodeWithTag("stock_live_018260").assertTextContains("당일 종가")
        compose.onNodeWithTag("stock_price_018260").assertTextContains("303,500원")
        compose.onNodeWithTag("stock_change_018260").assertTextContains("-0.82%")
        compose.onNodeWithTag("stock_vol_018260").assertTextContains("0.58배")
        scrollTo("stocks_last_updated")
        compose.onNodeWithTag("stocks_last_updated").assertTextContains("최신 시세 갱신 완료", substring = true)
        compose.onNodeWithTag("stocks_last_updated").assertTextContains("조회", substring = true)
        // 시세 기준일 — 장마감 후 조회(quoteDate 2026-12-28, marketOpen=false) → 당일 종가
        compose.onNodeWithTag("stocks_live_basis").assertTextContains("시세 기준일 2026-12-28", substring = true)
        compose.onNodeWithTag("stocks_live_basis").assertTextContains("당일 종가", substring = true)
        assertFalse(exists("stocks_refresh_error"))

        // SharedPreferences 에 저장된다 (종목별 값 + 시장 메타)
        val store = TestaStore(ctx)
        val saved = store.liveQuotes(Market.KR)
        assertEquals(3, saved.size)
        assertEquals(303500.0, saved.getValue("018260").price, 0.001)
        assertEquals(-0.817, saved.getValue("018260").changePct, 0.001)
        assertEquals(0.58, saved.getValue("018260").volumeRatio!!, 0.001)
        assertEquals("2026-12-28", store.liveMeta(Market.KR)!!.quoteDate)
        // 다른 시장에는 섞이지 않는다
        assertTrue(store.liveQuotes(Market.JP).isEmpty())

        // 재생성(앱 재시작) 후에도 유지된다
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        assertShown("stock_live_018260")
        compose.onNodeWithTag("stock_price_018260").assertTextContains("303,500원")
    }

    @Test
    fun refreshButton_failure_keepsVerifiedDataAndShowsHonestMessage() {
        QuoteFetcher.testOverride = { _, _ -> null }
        click("btn_refresh_stocks")
        waitUntil { exists("stocks_refresh_error") }
        compose.onNodeWithTag("stocks_refresh_error").assertTextContains("네트워크 상태를 확인하고 다시 시도해 주세요", substring = true)
        compose.onNodeWithTag("stocks_refresh_error").assertTextContains("기존 데이터는 그대로 유지", substring = true)
        // 실패 시 기존 데이터 유지 + 안내 토스트
        assertEquals(
            "시세를 불러오지 못해 기존 데이터를 유지해요",
            org.robolectric.shadows.ShadowToast.getTextOfLatestToast(),
        )
        // 기존 검증 데이터 유지 — 가짜 가격을 넣지 않는다
        compose.onNodeWithTag("stock_price_018260").assertTextContains("305,500원")
        assertFalse(exists("stock_live_018260"))
        assertTrue(TestaStore(ctx).liveQuotes(Market.KR).isEmpty())
        assertNull(TestaStore(ctx).liveMeta(Market.KR))

        // 이어서 성공하면 오류가 사라지고 갱신 값이 보인다
        QuoteFetcher.testOverride = { _, _ -> krLiveQuotes() }
        click("btn_refresh_stocks")
        waitUntil { TestaStore(ctx).liveMeta(Market.KR) != null }
        assertFalse(exists("stocks_refresh_error"))
        assertShown("stock_live_018260")
    }

    // ───────────── v1.0.4: 캐시 우회 갱신 · 당일 종가 기준 · 손절/목표 재계산 ─────────────

    /** 당일(2026-12-31) 종가 기준으로 테스타 룰을 재평가한 시세 — 000660 은 조건 충족, 000661 은 5일선 이탈. */
    private fun todayCloseQuotes(): Map<String, LiveQuote> = mapOf(
        "000660" to LiveQuote(505000.0, 2.35, 1.5, "2026-12-31", 508000.0, 495000.0, false,
            ma5 = 480000.0, ma25 = 450000.0, ma75 = 400000.0, aligned = true, above5 = true, qualified = true,
            stop = 470000.0, target = 610000.0),
    )

    @Test
    fun refreshButton_todayClose_updatesBasisStopTargetEvalAndBacktest() {
        val feed = sampleFeed(
            krPicks = """[
              {"ticker":"000660","name":"SK하이닉스","price":500000.0,"changePct":2.35,"ma5":480000.0,"ma25":450000.0,"ma75":400000.0,
               "volRatio":1.42,"match":"PERFECT","weakVolume":false,"below75":false,"notConfirmed":false,
               "stopPrice":450000.0,"targetPrice":650000.0,"reason":"5·25·75 정배열·세 선 우상향"}
            ]""",
            krAsOf = "2026-12-31",
            krBasis = "today_close",
            generatedAt = "2026-12-31T16:05:00+09:00",
        )
        PicksFetcher.testOverride = { feed }
        QuoteFetcher.testOverride = { _, picks ->
            val all = todayCloseQuotes()
            picks.associate { it.code to (all[it.code] ?: LiveQuote(1.0, 0.0, null, "2026-12-31")) }
        }

        click("btn_refresh_stocks")
        waitUntil { TestaStore(ctx).liveMeta(Market.KR) != null && AppData.spec(Market.KR).picks.any { it.code == "000660" } }

        // 1) picks.json 을 캐시 우회 쿼리(?t=시각)로 요청했다
        val url = PicksFetcher.lastRequestUrl
        assertTrue("캐시 우회 쿼리: $url", url != null && url.startsWith("https://jootaanim.github.io/testa-note/picks.json?t="))

        // 2) 추천 기준 종류 배지 — 당일 종가 기준
        scrollTo("stocks_asof")
        compose.onNodeWithTag("stocks_asof").assertTextContains("2026-12-31", substring = true)
        assertShown("stocks_asof_basis")
        compose.onNodeWithTag("stocks_asof_basis").assertTextContains("당일 종가 기준")

        // 3) 시세 기준일이 당일 종가로 명확히 표시된다
        scrollTo("stocks_live_basis")
        compose.onNodeWithTag("stocks_live_basis").assertTextContains("시세 기준일 2026-12-31", substring = true)
        compose.onNodeWithTag("stocks_live_basis").assertTextContains("당일 종가", substring = true)

        // 4) 가격·등락·손절/목표가 당일 종가 기준으로 갱신되고, 조건 충족 평가가 표시된다
        scrollTo("stock_card_000660")
        compose.onNodeWithTag("stock_price_000660").assertTextContains("505,000원")
        compose.onNodeWithTag("stock_change_000660").assertTextContains("+2.35%")
        compose.onNodeWithTag("stock_live_000660").assertTextContains("당일 종가")
        compose.onNodeWithTag("stock_stop_000660").assertTextContains("470,000원")
        compose.onNodeWithTag("stock_target_000660").assertTextContains("610,000원")
        compose.onNodeWithTag("stock_live_eval_000660").assertTextContains("조건 충족", substring = true)

        // 5) 백테스트 — 오늘 종가(2026-12-31)가 추천일이므로 기준일도 오늘 종가, 수익률 0.00% 에서 출발
        click("tab_backtest")
        scrollTo("bt_basis")
        compose.onNodeWithTag("bt_basis").assertTextContains("2026-12-31", substring = true)
        compose.onNodeWithTag("bt_basis").assertTextContains("종가", substring = true)
        compose.onNodeWithTag("bt_port_return").assertTextContains("0.00%", substring = true)

        // 6) 저장값에도 재평가 필드가 남고, 재시작 후에도 유지된다
        val saved = TestaStore(ctx).liveQuotes(Market.KR).getValue("000660")
        assertTrue(saved.qualified == true)
        assertEquals(470000.0, saved.stop!!, 0.001)
        assertEquals(610000.0, saved.target!!, 0.001)
        assertEquals("2026-12-31", TestaStore(ctx).liveMeta(Market.KR)!!.quoteDate)
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        assertShown("stocks_screen")
    }

    @Test
    fun refreshButton_todayCloseQuote_updatesBacktestReturnVsRecommendation() {
        // 추천일(내장 2026-12-24) 이후 오늘(2026-12-31) 종가를 조회하면 백테스트 수익률이 당일 종가로 즉시 갱신된다
        PicksFetcher.testOverride = { null }
        QuoteFetcher.testOverride = { _, picks ->
            val all = mapOf(
                "018260" to LiveQuote(308000.0, 1.32, 1.21, "2026-12-31", 309500.0, 303000.0, false),
                "086280" to LiveQuote(226500.0, 0.89, 0.92, "2026-12-31", 227500.0, 224000.0, false),
                "218410" to LiveQuote(95200.0, 2.15, 1.10, "2026-12-31", 95600.0, 92500.0, false),
            )
            picks.associate { it.code to all.getValue(it.code) }
        }
        click("tab_backtest")
        // 갱신 전: 내장 12-28 장중 스냅샷
        compose.onNodeWithTag("bt_port_return").assertTextContains("-0.36%", substring = true)
        click("btn_refresh_backtest")
        waitUntil { TestaStore(ctx).liveMeta(Market.KR) != null }
        scrollTo("bt_basis")
        compose.onNodeWithTag("bt_basis").assertTextContains("2026-12-31", substring = true)
        compose.onNodeWithTag("bt_basis").assertTextContains("종가", substring = true)
        // (0.8183% - 3.4115% + 5.8954%) / 3 = +1.1007% → +1.10%
        compose.onNodeWithTag("bt_port_return").assertTextContains("+1.10%", substring = true)
        scrollTo("bt_day_2026-12-31")
        compose.onNodeWithTag("bt_day_price_018260_2026-12-31", useUnmergedTree = true).assertTextContains("308,000원")
    }

    @Test
    fun refreshButton_qualifiedFalse_keepsPickStopTargetAndShowsBadge() {
        PicksFetcher.testOverride = { null }
        QuoteFetcher.testOverride = { _, picks ->
            picks.associate { it.code to
                if (it.code == "018260") {
                    LiveQuote(290000.0, -2.1, 0.7, "2026-12-31", 299000.0, 289000.0, false,
                        ma5 = 298000.0, ma25 = 260000.0, ma75 = 230000.0, aligned = true, above5 = false,
                        qualified = false, stop = 286000.0, target = 302000.0)
                } else {
                    LiveQuote(1.0, 0.0, null, "2026-12-31", qualified = false)
                }
            }
        }
        click("btn_refresh_stocks")
        waitUntil { TestaStore(ctx).liveMeta(Market.KR) != null }
        scrollTo("stock_card_018260")
        compose.onNodeWithTag("stock_price_018260").assertTextContains("290,000원")
        compose.onNodeWithTag("stock_live_eval_018260").assertTextContains("미충족", substring = true)
        // 조건을 벗어난 종가의 재계산 손절·목표를 진입 신호처럼 보여 주지 않는다 — 추천 당시 값 유지
        compose.onNodeWithTag("stock_stop_018260").assertTextContains("267,000원")
        compose.onNodeWithTag("stock_target_018260").assertTextContains("421,000원")
    }

    @Test
    fun refreshButton_picksFeedFailure_addsToastAndKeepsQuotes() {
        PicksFetcher.testOverride = { "not a json {{{ " }
        QuoteFetcher.testOverride = { _, _ -> krLiveQuotes() }
        click("btn_refresh_stocks")
        waitUntil { exists("stocks_picks_error") }
        assertEquals(
            "최신 추천을 불러오지 못해 기존 데이터를 유지해요",
            org.robolectric.shadows.ShadowToast.getTextOfLatestToast(),
        )
        // 시세는 정상 반영, 추천은 기존 내장 데이터 유지
        assertShown("stock_live_018260")
        compose.onNodeWithTag("stock_price_018260").assertTextContains("303,500원")
        assertFalse(exists("stocks_refresh_error"))
    }

    @Test
    fun refreshButton_showsLoadingWhileFetching() {
        val gate = java.util.concurrent.CountDownLatch(1)
        QuoteFetcher.testOverride = { _, _ ->
            gate.await(5, java.util.concurrent.TimeUnit.SECONDS)
            krLiveQuotes()
        }
        try {
            click("btn_refresh_stocks")
            waitUntil { compose.onAllNodesWithTag("btn_refresh_stocks").fetchSemanticsNodes().isNotEmpty() }
            // 로딩 중 문구
            compose.onNodeWithTag("btn_refresh_stocks").assertTextContains("불러오는 중", substring = true)
        } finally {
            gate.countDown()
        }
        waitUntil { TestaStore(ctx).liveMeta(Market.KR) != null }
        compose.onNodeWithTag("btn_refresh_stocks").assertTextContains("갱신", substring = true)
        assertShown("stock_live_018260")
    }

    @Test
    fun refreshButton_backtestTab_updatesLatestDayWithLiveQuote() {
        QuoteFetcher.testOverride = { _, _ -> krLiveQuotes() }
        click("tab_backtest")
        assertShown("btn_refresh_backtest")
        scrollTo("bt_refresh_status")
        compose.onNodeWithTag("bt_refresh_status").assertTextContains("공개 시세", substring = true)
        // 갱신 전: 13:19 장중 스냅샷 -0.36%
        compose.onNodeWithTag("bt_port_return").assertTextContains("-0.36%")

        click("btn_refresh_backtest")
        waitUntil { TestaStore(ctx).liveMeta(Market.KR) != null }

        scrollTo("bt_refresh_status")
        compose.onNodeWithTag("bt_refresh_status").assertTextContains("최신 시세 갱신 완료", substring = true)
        compose.onNodeWithTag("bt_basis").assertTextContains("2026-12-28", substring = true)
        compose.onNodeWithTag("bt_basis").assertTextContains("종가", substring = true)
        compose.onNodeWithTag("bt_basis").assertTextContains("기준", substring = true)
        // (-0.6547% -4.6908% +4.6719%)/3 = -0.2245% → -0.22%
        compose.onNodeWithTag("bt_port_return").assertTextContains("-0.22%")
        scrollTo("bt_day_2026-12-28")
        compose.onNodeWithTag("bt_day_price_018260_2026-12-28", useUnmergedTree = true).assertTextContains("303,500원")

        // 다른 시장으로 바꾸면 갱신 시세가 없어 기본 검증 데이터(수익률 0.00%)로 돌아간다
        click("bt_market_chip_US")
        assertShown("bt_no_track")
        compose.onNodeWithTag("bt_refresh_status").assertTextContains("공개 시세", substring = true)
        compose.onNodeWithTag("bt_port_return").assertTextContains("0.00%")
    }

    // ───────────── 매일 자동 스캔 picks.json 피드 적용 (v1.0.3) ─────────────

    /** picks.json 샘플 — KR 은 새 종목 1개(PERFECT), US 는 1개(NEAR, stale=false). */
    private fun sampleFeed(
        krPicks: String = """[
          {"ticker":"000660","name":"SK하이닉스","price":500000.0,"changePct":2.35,"ma5":480000.0,"ma25":450000.0,"ma75":400000.0,
           "volRatio":1.42,"match":"PERFECT","weakVolume":false,"below75":false,"notConfirmed":false,
           "stopPrice":450000.0,"targetPrice":650000.0,"reason":"5·25·75 정배열·세 선 우상향 / 양봉으로 5일선 회복 / 거래량 1.42배"}
        ]""",
        krAsOf: String = "2026-12-29",
        krStale: Boolean = false,
        krError: String? = null,
        generatedAt: String = "2026-12-29T15:05:00+09:00",
        krBasis: String? = null,
    ): String {
        val err = if (krError == null) "null" else "\"${krError.replace("\"", "\\\"")}\""
        val basis = if (krBasis == null) "" else ", \"asOfBasis\": \"$krBasis\""
        return """{
          "schemaVersion": 1,
          "generatedAt": "$generatedAt",
          "markets": {
            "KR": {
              "asOfDate": "$krAsOf"$basis, "status": "${if (krStale) "stale" else "ok"}", "stale": $krStale,
              "lastError": $err, "note": "후보 89개 중 89개 분석 · 조건 충족 1종목뿐 — 억지로 채우지 않음",
              "candidatesCount": 89, "analyzedCount": 89, "qualifiedCount": 1, "updatedAt": "2026-12-29T15:05:00+09:00",
              "picks": $krPicks
            },
            "US": {
              "asOfDate": "2026-12-28", "status": "ok", "stale": false, "lastError": null,
              "note": "후보 132개 중 130개 분석 · 조건 충족 3종목", "candidatesCount": 132,
              "picks": [
                {"ticker":"DHR","name":"Danaher","price":239.1,"changePct":-0.16,"ma5":238.23,"ma25":230.16,"ma75":226.31,
                 "volRatio":0.75,"match":"NEAR","weakVolume":true,"below75":true,"notConfirmed":true,
                 "stopPrice":220.2,"targetPrice":295.8,"reason":"정배열 유지 / 거래량 0.75배로 약세"}
              ]
            }
          }
        }""".trimIndent()
    }

    @Test
    fun refreshButton_picksFeed_replacesPicksShowsDatesReasonAndPersists() {
        val feed = sampleFeed()
        PicksFetcher.testOverride = { feed }
        // 교체된 KR 종목(SK하이닉스 000660)의 시세 조회를 흉내 낸다
        QuoteFetcher.testOverride = { _, picks ->
            picks.associate { it.code to LiveQuote(505000.0, 2.35, 1.5, "2026-12-29", 508000.0, 495000.0, false) }
        }

        // 교체 전: 내장 데이터
        compose.onNodeWithTag("stocks_asof").assertTextContains("2026-12-24", substring = true)
        assertShown("stock_card_018260")
        assertFalse(exists("stocks_picks_updated"))

        click("btn_refresh_stocks")
        waitUntil { AppData.spec(Market.KR).picks.any { it.code == "000660" } }

        // 1) 추천이 통째로 교체된다 (내장 3종목 → 새 1종목)
        scrollTo("stock_card_000660")
        assertShown("stock_card_000660")
        assertFalse(exists("stock_card_018260"))
        compose.onNodeWithTag("stock_price_000660").assertTextContains("505,000원")
        compose.onNodeWithTag("stock_change_000660").assertTextContains("+2.35%")
        // 2) 기준일·추천 갱신 시각·스캔 요약·선정 사유
        scrollTo("stocks_asof")
        compose.onNodeWithTag("stocks_asof").assertTextContains("2026-12-29", substring = true)
        assertShown("stocks_picks_updated")
        compose.onNodeWithTag("stocks_picks_updated").assertTextContains("추천 갱신 시각", substring = true)
        compose.onNodeWithTag("stocks_picks_updated").assertTextContains("12/29", substring = true)
        compose.onNodeWithTag("stocks_scan_note").assertTextContains("조건 충족 1종목뿐", substring = true)
        compose.onNodeWithTag("stocks_meta").assertTextContains("후보 89개", substring = true)
        compose.onNodeWithTag("stocks_meta").assertTextContains("완벽 일치 1", substring = true)
        scrollTo("stock_reason_000660")
        compose.onNodeWithTag("stock_reason_000660").assertTextContains("선정 사유", substring = true)
        compose.onNodeWithTag("stock_reason_000660").assertTextContains("양봉으로 5일선 회복", substring = true)
        // 3) 시세도 반영됐다
        assertShown("stock_live_000660")
        compose.onNodeWithTag("stocks_last_updated").assertTextContains("최신 시세 갱신 완료", substring = true)
        assertFalse(exists("stocks_picks_error"))
        assertFalse(exists("stocks_refresh_error"))

        // 4) 캐시에 저장되본다 — 앱 재시작(재생성) 후에도 피드 적용 상태 유지
        val store = TestaStore(ctx)
        assertTrue(store.picksFeedFetchedAt() > 0L)
        assertEquals("000660", store.let { AppData.spec(Market.KR).picks.single().code })
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        assertShown("stock_card_000660")
        compose.onNodeWithTag("stocks_asof").assertTextContains("2026-12-29", substring = true)

        // 5) 다른 시장(US)도 피드로 교체되어 있다
        click("market_chip_US")
        assertShown("stock_card_DHR")
        assertFalse(exists("stock_card_RTX"))
        compose.onNodeWithTag("stocks_asof").assertTextContains("2026-12-28", substring = true)
    }

    @Test
    fun refreshButton_invalidOrOldPicksFeed_keepsExistingDataAndShowsHonestNotice() {
        QuoteFetcher.testOverride = { _, _ -> krLiveQuotes() }

        // 잘못된 JSON
        PicksFetcher.testOverride = { "not a json {{{" }
        click("btn_refresh_stocks")
        waitUntil { exists("stocks_picks_error") }
        compose.onNodeWithTag("stocks_picks_error").assertTextContains("최신 추천 목록을 불러오지 못했어요", substring = true)
        compose.onNodeWithTag("stocks_picks_error").assertTextContains("기존 데이터는 그대로 유지", substring = true)
        // 기존 내장 데이터 유지 — 크래시 0건, 가짜 데이터 없음
        assertShown("stock_card_018260")
        compose.onNodeWithTag("stock_price_018260").assertTextContains("303,500원")
        assertFalse(exists("stocks_picks_updated"))
        assertNull(TestaStore(ctx).let { AppData.spec(Market.KR).feedGeneratedAtMillis })

        // 구버전 schemaVersion(0)
        PicksFetcher.testOverride = { sampleFeed().replace("\"schemaVersion\": 1", "\"schemaVersion\": 0") }
        click("btn_refresh_stocks")
        waitUntil { exists("stocks_picks_error") }
        assertShown("stock_card_018260")
        assertFalse(exists("stocks_picks_updated"))
        // 시세는 정상 반영되므로 시세 오루 안내는 없다
        assertFalse(exists("stocks_refresh_error"))
        assertShown("stock_live_018260")

        // 이후 정상 피드를 받으면 교체된다
        PicksFetcher.testOverride = { sampleFeed() }
        QuoteFetcher.testOverride = { _, picks ->
            picks.associate { it.code to LiveQuote(505000.0, 2.35, 1.5, "2026-12-29") }
        }
        click("btn_refresh_stocks")
        waitUntil { TestaStore(ctx).let { AppData.spec(Market.KR).picks.any { p -> p.code == "000660" } } }
        assertFalse(exists("stocks_picks_error"))
        assertShown("stock_card_000660")
    }

    @Test
    fun refreshButton_stalePicksFeed_showsStaleBadgeAndReason() {
        val feed = sampleFeed(krAsOf = "2026-12-24", krStale = true, krError = "Yahoo Finance 요청 실패 10/10건: HTTP 429")
        PicksFetcher.testOverride = { feed }
        QuoteFetcher.testOverride = { _, picks ->
            picks.associate { it.code to LiveQuote(450000.0, 0.0, 1.0, "2026-12-24") }
        }
        click("btn_refresh_stocks")
        waitUntil { AppData.spec(Market.KR).stale }
        scrollTo("stocks_stale_badge")
        assertShown("stocks_stale_badge")
        compose.onNodeWithTag("stocks_stale_badge").assertTextContains("이전 데이터")
        compose.onNodeWithTag("stocks_stale_reason")
            .assertTextContains("Yahoo Finance 요청 실패 10/10건: HTTP 429", substring = true)
        compose.onNodeWithTag("stocks_asof").assertTextContains("2026-12-24", substring = true)
    }

    // ───────────── v1.0.5: 과거 회차 보기 + 갱신 시 과거 회차 오늘 시세 반영 ─────────────

    /** KR 최신(12-30, 3회차) + 과거 1·2회차(추적 일별 종가 포함) history 피드. */
    private fun historyKrFeed(): String = """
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
             "note": "내장 검증 추천 (2026-12-28 앱 내장값)",
             "picks":[
               {"ticker":"018260","name":"삼성에스디에스","price":305500.0,"changePct":5.53,"volRatio":1.22,"match":"PERFECT","stopPrice":267000.0,"targetPrice":421000.0},
               {"ticker":"086280","name":"현대글로비스","price":234500.0,"changePct":1.96,"volRatio":1.87,"match":"NEAR","stopPrice":207500.0,"targetPrice":315500.0}
             ],
             "track":[{"date":"2026-12-28","close":[302500.0,222500.0],"high":[311000.0,234500.0],"low":[299500.0,222000.0]}]},
            {"id":"scan-KR-2026-12-29","market":"KR","asOfDate":"2026-12-29","source":"scan","round":2,
             "note": "직전 확정 종가 기준",
             "picks":[{"ticker":"028050","name":"삼성E&A","price":71600.0,"changePct":3.32,"volRatio":0.87,"match":"NEAR","stopPrice":63200.0,"targetPrice":96800.0}],
             "track":[{"date":"2026-12-30","close":[72000.0],"high":[72500.0],"low":[71000.0]}]},
            {"id":"scan-KR-2026-12-30","market":"KR","asOfDate":"2026-12-30","source":"scan","round":3,
             "note": "직전 확정 종가 기준",
             "picks":[
               {"ticker":"011200","name":"HMM","price":24700.0,"changePct":4.22,"volRatio":2.91,"match":"PERFECT","stopPrice":21700.0,"targetPrice":33700.0},
               {"ticker":"035900","name":"JYP Ent.","price":53300.0,"changePct":9.67,"volRatio":5.58,"match":"NEAR","stopPrice":45500.0,"targetPrice":76700.0}
             ],
             "track":[]}
          ]
        }
    """.trimIndent()

    private fun applyHistoryFeed(): String {
        val feed = historyKrFeed()
        TestaStore(ctx).savePicksFeed(feed, 1_700_000_000_000L)
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        return feed
    }

    @Test
    fun backtest_roundSelector_defaultLatest_navArrows_pickerSwitchesRound() {
        applyHistoryFeed()
        click("tab_backtest")

        // 기본 선택은 항상 가장 최근 생성한 회차(3회차 · 12/30). 여러 줄 칩(FlowRow)은 없어졌다.
        assertShown("bt_round_selector")
        assertFalse(exists("bt_round_chip"))
        compose.onNodeWithTag("bt_round_current").assertTextContains("3회차", substring = true)
        compose.onNodeWithTag("bt_round_current").assertTextContains("12/30", substring = true)
        compose.onNodeWithTag("bt_round_current").assertTextContains("최신", substring = true)
        compose.onNodeWithTag("bt_round_current").assertTextContains("종목 2개", substring = true)
        // 최신 회차에서는 `›`(더 최근) 비활성화, `‹`(더 이전)는 활성화
        compose.onNodeWithTag("bt_round_next").assertIsNotEnabled()
        compose.onNodeWithTag("bt_round_prev").assertIsEnabled()
        assertShown("bt_stock_011200")
        assertFalse(exists("bt_stock_018260"))

        // `‹` 이전 회차 → 2회차(12/29) 1종목, 추적 12-30 +0.56%
        click("bt_round_prev")
        compose.onNodeWithTag("bt_round_current").assertTextContains("2회차", substring = true)
        compose.onNodeWithTag("bt_round_current").assertTextContains("12/29", substring = true)
        compose.onNodeWithTag("bt_round_current").assertTextContains("종목 1개", substring = true)
        assertShown("bt_stock_028050")
        assertFalse(exists("bt_stock_018260"))
        compose.onNodeWithTag("bt_port_return").assertTextContains("+0.56%", substring = true)
        assertShown("bt_day_2026-12-30")
        compose.onNodeWithTag("bt_round_prev").assertIsEnabled()
        compose.onNodeWithTag("bt_round_next").assertIsEnabled()

        // `‹` 다시 → 1회차(12/24) 2종목, 추적 12-28 종가 -3.05%, 더 이전 없음
        click("bt_round_prev")
        compose.onNodeWithTag("bt_round_current").assertTextContains("1회차", substring = true)
        compose.onNodeWithTag("bt_round_current").assertTextContains("12/24", substring = true)
        compose.onNodeWithTag("bt_round_prev").assertIsNotEnabled()
        assertShown("bt_stock_018260")
        assertShown("bt_stock_086280")
        assertFalse(exists("bt_stock_011200"))
        scrollTo("bt_basis")
        compose.onNodeWithTag("bt_basis").assertTextContains("2026-12-24", substring = true)
        compose.onNodeWithTag("bt_basis").assertTextContains("2026-12-28", substring = true)
        compose.onNodeWithTag("bt_basis").assertTextContains("종가", substring = true)
        // (302500-305500)/305500 = -0.9820%, (222500-234500)/234500 = -5.1173% → -3.05%
        compose.onNodeWithTag("bt_port_return").assertTextContains("-3.05%", substring = true)
        assertShown("bt_day_2026-12-24")
        assertShown("bt_day_2026-12-28")
        scrollTo("bt_day_2026-12-28")
        compose.onNodeWithTag("bt_day_price_018260_2026-12-28", useUnmergedTree = true).assertTextContains("302,500원")

        // `›` 더 최근 회차 → 2회차
        click("bt_round_next")
        compose.onNodeWithTag("bt_round_current").assertTextContains("2회차", substring = true)

        // 선택 바 가운데를 누르면 전체 회차 목록이 최신순(3회차 → 2회차 → 1회차)으로 열린다
        click("bt_round_current")
        assertShown("bt_round_picker")
        compose.onNodeWithTag("bt_round_picker_sub").assertTextContains("전체 3회차", substring = true)
        assertShown("bt_round_picker_item_scan-KR-2026-12-30")
        assertShown("bt_round_picker_item_scan-KR-2026-12-29")
        assertShown("bt_round_picker_item_r1-KR-2026-12-24")
        compose.onNodeWithTag("bt_round_picker_item_scan-KR-2026-12-30").assertTextContains("3회차", substring = true)
        compose.onNodeWithTag("bt_round_picker_item_scan-KR-2026-12-30").assertTextContains("12/30", substring = true)
        compose.onNodeWithTag("bt_round_picker_item_scan-KR-2026-12-30").assertTextContains("종목 2개", substring = true)
        compose.onNodeWithTag("bt_round_picker_item_scan-KR-2026-12-29").assertTextContains("종목 1개", substring = true)
        compose.onNodeWithTag("bt_round_picker_item_r1-KR-2026-12-24").assertTextContains("12/24", substring = true)
        val topLatest = compose.onNodeWithTag("bt_round_picker_item_scan-KR-2026-12-30").getUnclippedBoundsInRoot().top
        val topMid = compose.onNodeWithTag("bt_round_picker_item_scan-KR-2026-12-29").getUnclippedBoundsInRoot().top
        val topOld = compose.onNodeWithTag("bt_round_picker_item_r1-KR-2026-12-24").getUnclippedBoundsInRoot().top
        assertTrue("최신 회차가 목록 맨 위여야 한다", topLatest < topMid && topMid < topOld)

        // 목록에서 1회차를 누르면 즉시 그 회차로 반영되고 목록은 닫힌다
        click("bt_round_picker_item_r1-KR-2026-12-24")
        assertFalse(exists("bt_round_picker"))
        compose.onNodeWithTag("bt_round_current").assertTextContains("1회차", substring = true)
        assertShown("bt_stock_018260")
        assertFalse(exists("bt_stock_028050"))

        // 목록을 다시 열어 `닫기`를 누르면 선택은 그대로 두고 닫힌다
        click("bt_round_current")
        assertShown("bt_round_picker")
        click("bt_round_picker_close")
        assertFalse(exists("bt_round_picker"))
        compose.onNodeWithTag("bt_round_current").assertTextContains("1회차", substring = true)

        // `›` 로 최신(3회차)까지 이동하면 `›` 비활성화
        click("bt_round_next")
        click("bt_round_next")
        compose.onNodeWithTag("bt_round_current").assertTextContains("3회차", substring = true)
        compose.onNodeWithTag("bt_round_current").assertTextContains("최신", substring = true)
        compose.onNodeWithTag("bt_round_next").assertIsNotEnabled()
        assertShown("bt_stock_011200")

        // 다른 시장 갔다 오면 기본 선택(가장 최근 회차)으로 초기화된다
        click("bt_market_chip_US")
        click("bt_market_chip_KR")
        assertShown("bt_stock_011200")
        compose.onNodeWithTag("bt_round_current").assertTextContains("3회차", substring = true)
        compose.onNodeWithTag("bt_round_current").assertTextContains("최신", substring = true)
    }

    @Test
    fun refresh_pastRound_includesAllRoundCodes_andAppliesTodayQuote() {
        val feed = applyHistoryFeed()
        PicksFetcher.testOverride = { feed }
        val requested = ArrayList<String>()
        QuoteFetcher.testOverride = { _, picks ->
            requested.clear()
            requested += picks.map { it.code }
            val quotes = mapOf(
                "011200" to LiveQuote(25000.0, 1.21, 1.2, "2026-12-31", 25200.0, 24800.0, false),
                "035900" to LiveQuote(54000.0, 1.31, 1.1, "2026-12-31", 54500.0, 53200.0, false),
                "018260" to LiveQuote(320000.0, 2.1, 1.2, "2026-12-31", 321000.0, 318000.0, false),
                "086280" to LiveQuote(240000.0, 1.4, 1.0, "2026-12-31", 241000.0, 238000.0, false),
                "028050" to LiveQuote(73000.0, 0.8, 1.0, "2026-12-31", 73500.0, 72000.0, false),
            )
            picks.associate { it.code to quotes.getValue(it.code) }
        }

        click("tab_backtest")
        // 기본 선택(3회차)에서 `‹` 로 1회차까지 내려간다
        click("bt_round_prev")
        click("bt_round_prev")
        compose.onNodeWithTag("bt_port_return").assertTextContains("-3.05%", substring = true)

        click("btn_refresh_backtest")
        waitUntil { TestaStore(ctx).liveMeta(Market.KR) != null }

        // 최신 + 과거 모든 회차 종목을 중복 없이 조회했다 (011200·035900 은 최신과 3회차에 중복)
        assertEquals(setOf("011200", "035900", "018260", "086280", "028050"), requested.toSet())
        assertEquals(5, requested.size)
        assertEquals(5, TestaStore(ctx).liveQuotes(Market.KR).size)

        // 선택했던 1회차에 오늘(12-31) 시세가 반영: 305500→320000(+4.7463%), 234500→240000(+2.3454%) → +3.55%
        assertShown("bt_stock_018260")
        scrollTo("bt_basis")
        compose.onNodeWithTag("bt_basis").assertTextContains("2026-12-31", substring = true)
        compose.onNodeWithTag("bt_port_return").assertTextContains("+3.55%", substring = true)
        assertShown("bt_day_2026-12-31")
        scrollTo("bt_day_2026-12-31")
        compose.onNodeWithTag("bt_day_price_018260_2026-12-31", useUnmergedTree = true).assertTextContains("320,000원")

        // 2회차도 같은 갱신 시세로 오늘 수익률 반영: 71600→73000 = +1.96%
        click("bt_round_next")
        compose.onNodeWithTag("bt_port_return").assertTextContains("+1.96%", substring = true)

        // 최신 3회차: HMM 24700→25000(+1.2146%), JYP 53300→54000(+1.3133%) → +1.26%
        click("bt_round_next")
        compose.onNodeWithTag("bt_port_return").assertTextContains("+1.26%", substring = true)
    }

    // ───────────── v1.0.6: 상위 5개 기본 표시 + 표시 개수 선택(3·5·10·전체) ─────────────

    /**
     * KR 최신 추천 n개(티커 P01..Pn) + 히스토리 1회차(histN개, 티커 H01.., 12-30 추적 종가 포함) 피드.
     * 모든 최신 종목은 2026-12-30(2회차), 히스토리는 2026-12-29(1회차) 기준이다.
     */
    private fun feedWithPicks(n: Int, histN: Int = 0): String {
        fun pick(prefix: String, i: Int, price: Double): String {
            val code = prefix + "%02d".format(i)
            val stop = "%.1f".format(price * 0.9)
            val target = "%.1f".format(price * 1.3)
            val match = if (i == 1) "PERFECT" else "NEAR"
            return """{"ticker":"$code","name":"종목$code","price":$price,"changePct":1.0,"volRatio":1.2,"match":"$match","stopPrice":$stop,"targetPrice":$target,"reason":"테스트 사유"}"""
        }
        val picks = (1..n).joinToString(",\n") { pick("P", it, 1000.0 + it * 10) }
        val historyBlock = if (histN > 0) {
            val hp = (1..histN).joinToString(",\n") { pick("H", it, 500.0 + it * 10) }
            val closeArr = (1..histN).joinToString(",") { "%.1f".format(505.0 + it * 10) }
            val highArr = (1..histN).joinToString(",") { "%.1f".format(510.0 + it * 10) }
            val lowArr = (1..histN).joinToString(",") { "%.1f".format(500.0 + it * 10) }
            """,
          "history": [
            {"id":"scan-KR-2026-12-29","market":"KR","asOfDate":"2026-12-29","source":"scan","round":1,
             "note": "테스트 과거 회차", "picks": [$hp],
             "track": [{"date":"2026-12-30","close":[$closeArr],"high":[$highArr],"low":[$lowArr]}]}
          ]"""
        } else ""
        return """{
          "schemaVersion": 1,
          "generatedAt": "2026-12-30T15:05:00+09:00",
          "markets": {
            "KR": {
              "asOfDate": "2026-12-30", "status": "ok", "stale": false, "lastError": null,
              "note": "후보 100개 중 100개 분석 · 조건 충족 ${n}종목", "candidatesCount": 100,
              "analyzedCount": 100, "qualifiedCount": $n, "updatedAt": "2026-12-30T15:05:00+09:00",
              "picks": [$picks]
            }
          }$historyBlock
        }""".trimIndent()
    }

    private fun applyFeed(feed: String) {
        TestaStore(ctx).savePicksFeed(feed, 1_700_000_000_000L)
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
    }

    @Test
    fun pickCount_defaultsToFive_withBuiltInThreeShowsAllThree() {
        assertEquals(PickCount.FIVE, TestaStore(ctx).pickCount())
        scrollTo("count_summary")
        compose.onNodeWithTag("count_summary").assertTextContains("총 3개 충족 · 전체 표시")
        for (tag in listOf("count_chip_3", "count_chip_5", "count_chip_10", "count_chip_all")) assertShown(tag)
        assertShown("stock_card_018260")
        assertShown("stock_card_086280")
        assertShown("stock_card_218410")
    }

    @Test
    fun pickCount_defaultsToFive_showsTopFiveOfMoreThanThree() {
        applyFeed(feedWithPicks(n = 12))
        assertEquals(PickCount.FIVE, TestaStore(ctx).pickCount())

        scrollTo("count_summary")
        compose.onNodeWithTag("count_summary").assertTextContains("총 12개 충족 · 상위 5개 표시")
        // 기본 상위 5개만 카드로 보이고 6번째부터는 그리지 않는다
        for (i in 1..5) assertShown("stock_card_P%02d".format(i))
        assertFalse(exists("stock_card_P06"))
        assertFalse(exists("stock_card_P12"))
        // 상단 메타는 저장된 12종목 전체 기준
        compose.onNodeWithTag("stocks_meta").assertTextContains("완벽 일치 1", substring = true)
        compose.onNodeWithTag("stocks_meta").assertTextContains("근접 11", substring = true)
    }

    @Test
    fun pickCount_switching3_5_10_all_changesCardsAndPersists() {
        applyFeed(feedWithPicks(n = 12))

        click("count_chip_3")
        scrollTo("count_summary")
        compose.onNodeWithTag("count_summary").assertTextContains("총 12개 충족 · 상위 3개 표시")
        assertTrue(exists("stock_card_P03"))
        assertFalse(exists("stock_card_P04"))
        assertEquals(PickCount.THREE, TestaStore(ctx).pickCount())

        click("count_chip_10")
        compose.onNodeWithTag("count_summary").assertTextContains("총 12개 충족 · 상위 10개 표시")
        assertTrue(exists("stock_card_P10"))
        assertFalse(exists("stock_card_P11"))
        assertEquals(PickCount.TEN, TestaStore(ctx).pickCount())

        click("count_chip_all")
        compose.onNodeWithTag("count_summary").assertTextContains("총 12개 충족 · 전체 표시")
        for (i in 1..12) assertTrue("P%02d".format(i), exists("stock_card_P%02d".format(i)))
        assertEquals(PickCount.ALL, TestaStore(ctx).pickCount())

        // 재시작(재생성) 후에도 선택한 값이 유지된다
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        assertEquals(PickCount.ALL, TestaStore(ctx).pickCount())
        scrollTo("count_summary")
        compose.onNodeWithTag("count_summary").assertTextContains("총 12개 충족 · 전체 표시")
        assertTrue(exists("stock_card_P12"))

        click("count_chip_5")
        compose.onNodeWithTag("count_summary").assertTextContains("총 12개 충족 · 상위 5개 표시")
        assertFalse(exists("stock_card_P06"))
        assertEquals(PickCount.FIVE, TestaStore(ctx).pickCount())
    }

    @Test
    fun pickCount_fewerThanFiveQualified_notPadded() {
        applyFeed(feedWithPicks(n = 4))
        // 기본 5개지만 4개뿐 → 있는 4개만, 5번째를 억지로 채우지 않는다
        assertShown("stock_card_P01")
        assertShown("stock_card_P04")
        assertFalse(exists("stock_card_P05"))
        scrollTo("count_summary")
        compose.onNodeWithTag("count_summary").assertTextContains("총 4개 충족 · 전체 표시")

        click("count_chip_3")
        scrollTo("count_summary")
        compose.onNodeWithTag("count_summary").assertTextContains("총 4개 충족 · 상위 3개 표시")
        assertTrue(exists("stock_card_P03"))
        assertFalse(exists("stock_card_P04"))

        click("count_chip_10")
        scrollTo("count_summary")
        compose.onNodeWithTag("count_summary").assertTextContains("총 4개 충족 · 전체 표시")
        assertTrue(exists("stock_card_P04"))
        assertFalse(exists("stock_card_P05"))
    }

    @Test
    fun backtest_roundWithManyPicks_usesAllStoredPicks() {
        // 최신 8종목 + 과거 1회차 6종목(추적 종가 포함) — 백테스트는 표시 개수와 무관하게 회차 전체 종목을 쓴다
        applyFeed(feedWithPicks(n = 8, histN = 6))
        // 종목 탭 기본은 여전히 상위 5개
        scrollTo("count_summary")
        compose.onNodeWithTag("count_summary").assertTextContains("총 8개 충족 · 상위 5개 표시")
        assertTrue(exists("stock_card_P05"))
        assertFalse(exists("stock_card_P06"))

        click("tab_backtest")
        assertShown("bt_stock_P01")
        assertShown("bt_stock_P08")
        assertFalse(exists("bt_stock_H01"))

        // 과거 1회차(6종목) → 저장된 6종목 전체로 백테스트
        click("bt_round_prev")
        assertShown("bt_stock_H01")
        assertShown("bt_stock_H06")
        assertFalse(exists("bt_stock_H07"))
        assertFalse(exists("bt_stock_P01"))
        // H01 510→515(+0.9804%) … H06 560→565(+0.8929%) 평균 +0.9355% → +0.94%
        compose.onNodeWithTag("bt_port_return").assertTextContains("+0.94%", substring = true)
        assertShown("bt_day_2026-12-30")
    }

    // ───────────── v1.0.7: 백테스트 한 줄 회차 선택기 ─────────────

    /** KR 과거 historyCount개 회차(12-01…) + 최신 회차(12-31, 2종목) 피드. */
    private fun feedWithRounds(historyCount: Int): String {
        fun pick(code: String, price: Double): String =
            """{"ticker":"$code","name":"종목$code","price":$price,"changePct":1.0,"volRatio":1.2,"match":"NEAR","stopPrice":${"%.1f".format(price * 0.9)},"targetPrice":${"%.1f".format(price * 1.3)}}"""
        val rounds = (1..historyCount).joinToString(",\n") { i ->
            val day = "2026-12-%02d".format(i)
            """{"id":"scan-KR-$day","market":"KR","asOfDate":"$day","source":"scan","round":$i,"note":"테스트 회차 $i","picks":[${pick("H%02d".format(i), 100.0 + i)}],"track":[]}"""
        }
        val hist = if (historyCount > 0) ",\n  \"history\": [$rounds]" else ""
        return """{
          "schemaVersion": 1,
          "generatedAt": "2026-12-31T15:05:00+09:00",
          "markets": {
            "KR": {
              "asOfDate": "2026-12-31", "status": "ok", "stale": false, "lastError": null,
              "note": "후보 100개 중 100개 분석 · 조건 충족 2종목", "candidatesCount": 100,
              "analyzedCount": 100, "qualifiedCount": 2, "updatedAt": "2026-12-31T15:05:00+09:00",
              "picks": [${pick("P01", 1000.0)}, ${pick("P02", 1010.0)}]
            }
          }$hist
        }""".trimIndent()
    }

    @Test
    fun backtest_roundSelector_manyRounds_keepsSingleLineHeight() {
        // 3회차 피드에서 한 줄 선택 바 높이(52dp) 확인
        applyHistoryFeed()
        click("tab_backtest")
        scrollTo("bt_round_selector")
        val h3 = compose.onNodeWithTag("bt_round_selector").getUnclippedBoundsInRoot().let { it.bottom - it.top }
        assertEquals("회차 3개 선택 바 높이", 52f, h3.value, 1f)

        // 과거 20회차 + 최신 1회차 = 21회차가 누적돼도 선택 영역은 한 줄 높이 그대로
        applyFeed(feedWithRounds(20))
        click("tab_backtest")
        scrollTo("bt_round_selector")
        val bounds = compose.onNodeWithTag("bt_round_selector").getUnclippedBoundsInRoot()
        assertEquals("21회차 누적에도 선택 바 높이 고정", 52f, (bounds.bottom - bounds.top).value, 1f)
        compose.onNodeWithTag("bt_round_current").assertTextContains("21회차", substring = true)
        compose.onNodeWithTag("bt_round_current").assertTextContains("12/31", substring = true)
        compose.onNodeWithTag("bt_round_current").assertTextContains("최신", substring = true)
        compose.onNodeWithTag("bt_round_next").assertIsNotEnabled()
        // 선택 바 외 다른 회차 칩(줄바꿈)으로 화면이 늘어나지 않는다
        assertFalse(exists("bt_round_chip"))

        // 목록을 열면 전체 21회차가 최신순으로 스크롤되고 맨 끝(1회차)까지 선택할 수 있다
        click("bt_round_current")
        assertShown("bt_round_picker")
        compose.onNodeWithTag("bt_round_picker_sub").assertTextContains("전체 21회차", substring = true)
        assertShown("bt_round_picker_item_scan-KR-2026-12-31")
        assertShown("bt_round_picker_item_scan-KR-2026-12-20")
        compose.onNodeWithTag("bt_round_picker_list")
            .performScrollToNode(hasTestTag("bt_round_picker_item_scan-KR-2026-12-01"))
        compose.waitForIdle()
        click("bt_round_picker_item_scan-KR-2026-12-01")
        assertFalse(exists("bt_round_picker"))
        compose.onNodeWithTag("bt_round_current").assertTextContains("1회차", substring = true)
        compose.onNodeWithTag("bt_round_current").assertTextContains("12/1", substring = true)
        compose.onNodeWithTag("bt_round_prev").assertIsNotEnabled()
        assertShown("bt_stock_H01")
    }

    @Test
    fun backtest_latestRoundWithZeroPicks_isStillDefault_withEmptyNotice() {
        // 최신 회차(12-30)에 조건 충족 종목이 0개여도 기본은 최신 회차 그대로
        applyFeed(feedWithPicks(n = 0, histN = 3))
        click("tab_backtest")
        compose.onNodeWithTag("bt_round_current").assertTextContains("2회차", substring = true)
        compose.onNodeWithTag("bt_round_current").assertTextContains("12/30", substring = true)
        compose.onNodeWithTag("bt_round_current").assertTextContains("최신", substring = true)
        compose.onNodeWithTag("bt_round_current").assertTextContains("종목 0개", substring = true)
        assertShown("bt_round_empty")
        compose.onNodeWithTag("bt_round_empty").assertTextContains("조건 충족 종목이 없어요", substring = true)
        assertFalse(exists("bt_stock_H01"))
        assertFalse(exists("bt_stock_P01"))
        compose.onNodeWithTag("bt_round_next").assertIsNotEnabled()

        // `‹` 이전 회차(1회차)로 가면 그 회차 추천 종목이 보인다
        click("bt_round_prev")
        compose.onNodeWithTag("bt_round_current").assertTextContains("1회차", substring = true)
        assertFalse(exists("bt_round_empty"))
        assertShown("bt_stock_H01")
        assertShown("bt_stock_H03")
    }

    // ───────────── v1.0.8: 회차 15개 보관 안내 + 하단 시트 닫기 버튼 한 줄 수정 ─────────────

    @Test
    fun backtest_roundRetentionNote_shownUnderSelector_andInsidePickerSheet() {
        applyHistoryFeed()
        click("tab_backtest")
        scrollTo("bt_round_selector")
        assertShown("bt_round_retention_note")
        compose.onNodeWithTag("bt_round_retention_note").assertTextContains(
            "최근 15회차까지 보관되며, 초과 시 가장 오래된 회차부터 자동 삭제돼요.",
        )
        // 한 줄 회차 선택 바 바로 아래, 추천일 기준 안내(bt_basis)보다 위에 놓인다
        val bar = compose.onNodeWithTag("bt_round_selector").getUnclippedBoundsInRoot()
        val note = compose.onNodeWithTag("bt_round_retention_note").getUnclippedBoundsInRoot()
        val basis = compose.onNodeWithTag("bt_basis").getUnclippedBoundsInRoot()
        assertTrue("보관 안내는 선택 바 아래여야 한다", note.top >= bar.bottom - 0.5.dp)
        assertTrue("보관 안내는 추천일 기준 안내 위여야 한다", note.bottom <= basis.top + 0.5.dp)

        // 회차 선택 하단 시트를 열면 시트 헤더 아래에도 같은 안내 문구가 있다
        click("bt_round_current")
        assertShown("bt_round_picker")
        assertShown("bt_round_picker_note")
        compose.onNodeWithTag("bt_round_picker_note").assertTextContains(
            "최근 15회차까지 보관되며, 초과 시 가장 오래된 회차부터 자동 삭제돼요.",
        )
        val header = compose.onNodeWithTag("bt_round_picker_close").getUnclippedBoundsInRoot()
        val pickerNote = compose.onNodeWithTag("bt_round_picker_note").getUnclippedBoundsInRoot()
        val list = compose.onNodeWithTag("bt_round_picker_list").getUnclippedBoundsInRoot()
        assertTrue("시트 안내는 헤더(닫기 버튼) 아래여야 한다", pickerNote.top >= header.bottom - 0.5.dp)
        assertTrue("시트 안내는 회차 목록 위여야 한다", pickerNote.bottom <= list.top + 0.5.dp)
    }

    @Test
    fun backtest_pickerCloseButton_singleLine_andTextFitsInsideButton() {
        applyHistoryFeed()
        click("tab_backtest")
        click("bt_round_current")
        assertShown("bt_round_picker")
        val button = compose.onNodeWithTag("bt_round_picker_close")
        button.assertTextEquals("닫기")
        val b = button.getUnclippedBoundsInRoot()
        val t = compose.onNodeWithText("닫기", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val bw = (b.right - b.left).value
        val bh = (b.bottom - b.top).value
        val tw = (t.right - t.left).value
        val th = (t.bottom - t.top).value
        // compact 버튼 높이 44dp, 글자는 한 줄 높이(두 줄로 접히면 30dp 이상)
        assertEquals("닫기 버튼 높이(compact 44dp)", 44f, bh, 1f)
        assertTrue("닫기 글자는 한 줄 높이여야 한다: ${th}dp", th <= 24f)
        assertTrue("닫기 버튼 최소 너비 60dp: ${bw}dp", bw >= 59f)
        // 글자가 버튼 안쪽에 들어오고 좌우에 여백이 있다
        assertTrue("글자가 버튼 왼쪽 밖으로 나감: text=${t.left} button=${b.left}", t.left.value >= b.left.value + 4f)
        assertTrue("글자가 버튼 오른쪽 밖으로 나감: text=${t.right} button=${b.right}", t.right.value <= b.right.value - 4f)
        assertTrue("좌우 패딩 확보: button=${bw} text=${tw}", bw - tw >= 16f)
        // 버튼을 누르면 시트만 닫힌다
        click("bt_round_picker_close")
        assertFalse(exists("bt_round_picker"))
    }
}
