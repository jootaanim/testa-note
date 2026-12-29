package com.jootaanim.testanote

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.Purchase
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

/**
 * v1.0.2 인앱 결제 — 광고 제거(remove_ads, ₩2,900) 검증.
 * - AdFreeStore 캐시(SharedPreferences) 왕복
 * - Play 미연결(Robolectric) 환경에서 크래시 0건 + 기본가 ₩2,900 + 구매 복원 버튼
 * - Play 가 알려 준 실시간 가격(formattedPrice)으로 버튼 문구 갱신
 * - 구매 완료 시 즉시 배너 숨김·여백 복구·재로드 차단·`광고 제거 완료 ✓` 배지·재시작 후 유지
 * - 환불·취소로 구매 내역이 사라지면 캐시를 지우고 광고를 다시 보여 준다
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BillingTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        AdBannerTestOverride.reset()
        QuoteFetcher.resetTestOverride()
        clearPrefs()
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
    }

    @After
    fun tearDown() {
        AdBannerTestOverride.reset()
        QuoteFetcher.resetTestOverride()
        clearPrefs()
    }

    private fun clearPrefs() {
        ctx.getSharedPreferences(TestaStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        ctx.getSharedPreferences("billing_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    // ───────────── 도우미 ─────────────

    private fun scrollTo(tag: String) {
        runCatching { compose.onNodeWithTag(tag).performScrollTo() }
        compose.waitForIdle()
    }

    private fun click(tag: String) {
        scrollTo(tag)
        compose.onNodeWithTag(tag).performClick()
        compose.waitForIdle()
    }

    private fun assertShown(tag: String) {
        scrollTo(tag)
        compose.onNodeWithTag(tag).assertIsDisplayed()
    }

    private fun exists(tag: String): Boolean =
        compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun bannerHeightDp(): Float {
        val b = compose.onNodeWithTag("banner_slot").getUnclippedBoundsInRoot()
        return (b.bottom - b.top).value
    }

    private fun ok(): BillingResult =
        BillingResult.newBuilder().setResponseCode(BillingClient.BillingResponseCode.OK).build()

    private fun code(c: Int): BillingResult =
        BillingResult.newBuilder().setResponseCode(c).build()

    private fun purchase(token: String, state: Int = 0, acknowledged: Boolean = false): Purchase =
        Purchase(
            """{"orderId":"GPA.1234-5678-1234-56789","packageName":"com.jootaanim.testanote",""" +
                """"productId":"remove_ads","purchaseTime":1767000000000,"purchaseState":$state,""" +
                """"purchaseToken":"$token","acknowledged":$acknowledged}""",
            "sig"
        )

    /** Play Billing 7.x JSON 에서 purchaseState 4 가 PENDING, 그 외는 PURCHASED 로 해석된다. */
    private val pendingState = 4

    private fun relaunch() {
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
    }

    // ───────────── AdFreeStore ─────────────

    @Test
    fun adFreeStore_roundTrip_productIdAndDefaultPrice() {
        assertEquals("remove_ads", AdFreeStore.PRODUCT_ID)
        assertEquals("₩2,900", AdFreeStore.DEFAULT_PRICE)
        assertFalse(AdFreeStore.isAdFree(ctx))
        AdFreeStore.setAdFree(ctx, true, "tok-1")
        assertTrue(AdFreeStore.isAdFree(ctx))
        assertEquals("tok-1", AdFreeStore.purchaseToken(ctx))
        AdFreeStore.setAdFree(ctx, false)
        assertFalse(AdFreeStore.isAdFree(ctx))
        assertNull(AdFreeStore.purchaseToken(ctx))
    }

    // ───────────── 설정 화면 '광고 제거' 카드 (Play 미연결 fallback) ─────────────

    @Test
    fun settings_removeAdsCard_showsDefaultPriceRestoreAndFallback_noCrash() {
        val act = compose.activity
        assertTrue("스토어 빌드는 결제 사용", act.resources.getBoolean(R.bool.billing_enabled))
        assertTrue("결제 사용 시 기본 배너 슬롯은 접힘 상태", bannerHeightDp() < 1f)

        // 헤더의 ⚙ 설정 버튼으로 설정 화면에 들어간다
        assertShown("btn_settings")
        click("btn_settings")
        assertShown("settings_screen")
        assertShown("remove_ads_card")
        compose.onNodeWithTag("remove_ads_title").assertTextContains("광고 제거")
        assertEquals("광고 제거 · ₩2,900", buttonText("remove_ads_price_btn"))
        assertShown("remove_ads_price_btn")
        assertEquals("구매 복원", buttonText("remove_ads_restore_btn"))
        assertShown("remove_ads_restore_btn")
        assertFalse("구매 전에는 완료 배지 없음", exists("remove_ads_badge"))
        compose.onNodeWithTag("remove_ads_sub").assertTextContains("영구히", substring = true)
        compose.onNodeWithTag("remove_ads_play_note").assertTextContains("Google Play", substring = true)
        // Play 스토어가 없는 Robolectric 에서는 연결할 수 없다는 안내만 남는다(크래시 0건)
        assertShown("remove_ads_status")
        compose.onNodeWithTag("remove_ads_status")
            .assertTextContains("Google Play 스토어에 연결할 수 없어요. 잠시 후 다시 시도해 주세요.")
        assertFalse(act.billing.state.connected)
        assertFalse(act.billing.state.productReady)
        assertFalse(act.billing.state.adFree)
        assertEquals(BillingManager.Status.UNAVAILABLE, act.billing.state.status)

        // 버튼을 눌러도 예외 없이 안내 상태를 유지한다
        click("remove_ads_price_btn")
        assertEquals(BillingManager.Status.UNAVAILABLE, act.billing.state.status)
        click("remove_ads_restore_btn")
        assertEquals(BillingManager.Status.UNAVAILABLE, act.billing.state.status)
        assertFalse(AdFreeStore.isAdFree(ctx))

        // 닫기 → 종목 탭으로 돌아온다
        click("settings_close")
        compose.waitForIdle()
        assertFalse(exists("settings_screen"))
        assertShown("stocks_screen")
    }

    /** FinButton(Box + clickable)의 병합된 텍스트를 읽는다. */
    private fun buttonText(tag: String): String {
        val node = compose.onNodeWithTag(tag).fetchSemanticsNode()
        return node.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)
            ?.joinToString("") { it.text } ?: ""
    }

    @Test
    fun formattedPriceFromPlay_isShownOnButton() {
        click("btn_settings")
        compose.activity.billing.simulateConnectedForTest("$2.99")
        compose.waitForIdle()
        assertEquals("광고 제거 · $2.99", buttonText("remove_ads_price_btn"))
        assertTrue(compose.activity.billing.state.productReady)
        assertTrue(compose.activity.billing.state.connected)
        compose.onNodeWithTag("remove_ads_status").assertTextContains("Google Play 스토어에 연결됐어요.")
    }

    // ───────────── 구매 → 즉시 배너 숨김 · 여백 복구 · 배지 · 재시작 유지 ─────────────

    @Test
    fun purchase_hidesBannerImmediately_showsBadge_persistsAndSurvivesRelaunch() {
        // 배너가 떠 있던 상태를 흉내 낸다(테스트 환경에서는 AdMob SDK를 부르지 않음)
        AdBannerTestOverride.forceLoaded = true
        relaunch()
        val shownHeight = bannerHeightDp()
        assertTrue("구매 전 배너 높이($shownHeight dp)가 60dp 이상", shownHeight >= 60f)
        val contentBefore = compose.onNodeWithTag("content_host").getUnclippedBoundsInRoot()
        val slotBefore = compose.onNodeWithTag("banner_slot").getUnclippedBoundsInRoot()
        assertTrue("본문이 배너 위에서 끝난다", contentBefore.bottom <= slotBefore.top + 0.5.dp)

        click("btn_settings")
        val act = compose.activity
        act.billing.simulatePurchasesUpdatedForTest(ok(), listOf(purchase("tok-purchase-001")))
        compose.waitForIdle()

        assertTrue(act.billing.state.adFree)
        assertEquals(BillingManager.Status.PURCHASED, act.billing.state.status)
        assertTrue(AdFreeStore.isAdFree(ctx))
        assertEquals("tok-purchase-001", AdFreeStore.purchaseToken(ctx))

        // 즉시 배너 슬롯을 접어(높이 0) 본문 여백을 되돌린다
        assertEquals("광고 제거 후 배너 슬롯 높이 0", 0f, bannerHeightDp(), 0.5f)
        val contentAfter = compose.onNodeWithTag("content_host").getUnclippedBoundsInRoot()
        val barAfter = compose.onNodeWithTag("bottom_bar").getUnclippedBoundsInRoot()
        assertTrue("본문이 탭바 위에서 끝난다", contentAfter.bottom <= barAfter.top + 0.5.dp)
        assertTrue(
            "배너가 사라진 만큼 본문이 넓어진다",
            (contentAfter.bottom - contentAfter.top).value > (contentBefore.bottom - contentBefore.top).value,
        )

        // 설정 카드: 완료 배지 표시, 가격 버튼 숨김, 안내 문구 교체
        assertShown("remove_ads_badge")
        compose.onNodeWithTag("remove_ads_badge").assertTextContains("광고 제거 완료 ✓")
        assertFalse("구매 후에는 가격 버튼이 사라진다", exists("remove_ads_price_btn"))
        compose.onNodeWithTag("remove_ads_sub").assertTextContains("광고가 더 이상 표시되지 않아요.")
        compose.onNodeWithTag("remove_ads_status").assertTextContains("광고 제거가 완료됐어요.")
        assertShown("remove_ads_restore_btn")

        // 앱을 껐다 켜도(재시작) 캐시로 광고 숨김 유지 — 배너가 있어야 할 상태(forceLoaded)여도 접혀 있다
        relaunch()
        assertTrue(compose.activity.billing.state.adFree)
        assertEquals("재시작 후에도 배너 슬롯 높이 0", 0f, bannerHeightDp(), 0.5f)
        click("btn_settings")
        assertShown("remove_ads_badge")
        compose.onNodeWithTag("remove_ads_badge").assertTextContains("광고 제거 완료 ✓")
        assertFalse(exists("remove_ads_price_btn"))
    }

    @Test
    fun cachedAdFree_removesBannerAtLaunch() {
        AdFreeStore.setAdFree(ctx, true, "tok-cached")
        AdBannerTestOverride.forceLoaded = true
        relaunch()
        assertTrue(compose.activity.billing.state.adFree)
        assertEquals("캐시가 true면 시작부터 배너 슬롯 높이 0", 0f, bannerHeightDp(), 0.5f)
        click("btn_settings")
        assertShown("remove_ads_badge")
        assertFalse(exists("remove_ads_price_btn"))
    }

    @Test
    fun pendingPurchase_showsPendingMessage_andKeepsAds() {
        click("btn_settings")
        compose.activity.billing.simulatePurchasesUpdatedForTest(ok(), listOf(purchase("tok-pending", state = pendingState)))
        compose.waitForIdle()
        assertFalse(compose.activity.billing.state.adFree)
        assertEquals(BillingManager.Status.PENDING, compose.activity.billing.state.status)
        compose.onNodeWithTag("remove_ads_status")
            .assertTextContains("결제를 승인하고 있어요. 승인되면 광고가 자동으로 사라져요.")
        assertFalse(exists("remove_ads_badge"))
        assertShown("remove_ads_price_btn")
        assertFalse(AdFreeStore.isAdFree(ctx))
    }

    @Test
    fun canceledPurchase_showsCanceledMessage() {
        click("btn_settings")
        compose.activity.billing.simulatePurchasesUpdatedForTest(
            code(BillingClient.BillingResponseCode.USER_CANCELED), emptyList()
        )
        compose.waitForIdle()
        assertFalse(compose.activity.billing.state.adFree)
        assertEquals(BillingManager.Status.CANCELED, compose.activity.billing.state.status)
        compose.onNodeWithTag("remove_ads_status").assertTextContains("결제가 취소됐어요.")
    }

    @Test
    fun restoreWithCachedPurchase_reportsRestored() {
        AdFreeStore.setAdFree(ctx, true, "tok-restore")
        relaunch()
        click("btn_settings")
        click("remove_ads_restore_btn")
        assertEquals(BillingManager.Status.RESTORED, compose.activity.billing.state.status)
        assertTrue(compose.activity.billing.state.adFree)
        compose.onNodeWithTag("remove_ads_status").assertTextContains("기존 구매를 복원했어요.")
        assertShown("remove_ads_badge")
    }

    @Test
    fun refundedPurchase_clearsCacheAndTurnsAdsBackOn() {
        AdFreeStore.setAdFree(ctx, true, "tok-refund")
        AdBannerTestOverride.forceLoaded = true
        relaunch()
        assertTrue(compose.activity.billing.state.adFree)
        assertEquals(0f, bannerHeightDp(), 0.5f)
        // Play 구매 내역 조회 결과 구매가 사라진 것이 확인된다(환불·취소)
        compose.activity.billing.simulateQueryPurchasesForTest(BillingClient.BillingResponseCode.OK, emptyList(), manual = false)
        compose.waitForIdle()
        assertFalse(compose.activity.billing.state.adFree)
        assertFalse(AdFreeStore.isAdFree(ctx))
        assertTrue("환불이 확인되면 배너가 다시 보인다", bannerHeightDp() >= 60f)
        click("btn_settings")
        assertShown("remove_ads_price_btn")
        assertFalse(exists("remove_ads_badge"))
    }

    @Test
    fun restoreFromPlayQuery_restoresPurchaseAndHidesAds() {
        AdBannerTestOverride.forceLoaded = true
        relaunch()
        assertTrue("복원 전에는 배너가 보인다", bannerHeightDp() >= 60f)
        click("btn_settings")
        // 재설치·기기 변경 후: 캐시는 비어 있지만 Play에 구매가 남아 있다
        compose.activity.billing.simulateQueryPurchasesForTest(
            BillingClient.BillingResponseCode.OK,
            listOf(purchase("tok-restored-002", acknowledged = true)),
            manual = true,
        )
        compose.waitForIdle()
        assertTrue(compose.activity.billing.state.adFree)
        assertEquals(BillingManager.Status.RESTORED, compose.activity.billing.state.status)
        assertTrue(AdFreeStore.isAdFree(ctx))
        assertEquals("tok-restored-002", AdFreeStore.purchaseToken(ctx))
        assertEquals("복원 즉시 배너 슬롯 높이 0", 0f, bannerHeightDp(), 0.5f)
        assertShown("remove_ads_badge")
        compose.onNodeWithTag("remove_ads_status").assertTextContains("기존 구매를 복원했어요.")
    }

    @Test
    fun restoreQuery_empty_showsNoPurchaseMessage() {
        click("btn_settings")
        compose.activity.billing.simulateQueryPurchasesForTest(BillingClient.BillingResponseCode.OK, emptyList(), manual = true)
        compose.waitForIdle()
        assertFalse(compose.activity.billing.state.adFree)
        assertEquals(BillingManager.Status.RESTORE_EMPTY, compose.activity.billing.state.status)
        compose.onNodeWithTag("remove_ads_status").assertTextContains("복원할 구매 내역이 없어요.")
        assertShown("remove_ads_price_btn")
    }

    @Test
    fun pendingQuery_showsPendingMessage() {
        click("btn_settings")
        compose.activity.billing.simulateQueryPurchasesForTest(
            BillingClient.BillingResponseCode.OK,
            listOf(purchase("tok-pending-query", state = pendingState)),
            manual = false,
        )
        compose.waitForIdle()
        assertFalse(compose.activity.billing.state.adFree)
        assertEquals(BillingManager.Status.PENDING, compose.activity.billing.state.status)
        compose.onNodeWithTag("remove_ads_status")
            .assertTextContains("결제를 승인하고 있어요. 승인되면 광고가 자동으로 사라져요.")
    }
}
