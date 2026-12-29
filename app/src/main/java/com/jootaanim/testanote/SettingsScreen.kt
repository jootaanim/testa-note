package com.jootaanim.testanote

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 헤더의 ⚙ 버튼으로 여는 `설정` 화면 (v1.0.2).
 * Google Play Billing 1회성 비소모성 상품 `remove_ads`(광고 제거 · ₩2,900) 카드와 `구매 복원` 버튼을 둔다.
 */
@Composable
fun SettingsScreen(
    state: BillingManager.State,
    billingEnabled: Boolean,
    onBuy: () -> Unit,
    onRestore: () -> Unit,
    onClose: () -> Unit,
) {
    val c = finColors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.ground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("settings_screen"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                color = c.text,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f).testTag("settings_title"),
            )
            FinButton(
                text = stringResource(R.string.contact_close),
                onClick = { onClose() },
                modifier = Modifier.testTag("settings_close"),
                style = ButtonStyle.SECONDARY,
                compact = true,
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 광고 제거(인앱 결제) 카드 — 광고 없는 개인용 빌드(billing_enabled=false)에는 나오지 않는다.
            if (billingEnabled) {
                RemoveAdsCard(state = state, onBuy = onBuy, onRestore = onRestore)
            }
        }
    }
}

@Composable
private fun RemoveAdsCard(state: BillingManager.State, onBuy: () -> Unit, onRestore: () -> Unit) {
    val c = finColors
    val price = state.priceText.ifBlank { AdFreeStore.DEFAULT_PRICE }
    val purchasing = state.status == BillingManager.Status.PURCHASING
    val busy = purchasing || state.status == BillingManager.Status.CONNECTING

    FinCard(modifier = Modifier.testTag("remove_ads_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.remove_ads_title),
                color = c.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("remove_ads_title"),
            )
            if (state.adFree) {
                SmallBadge(
                    text = stringResource(R.string.remove_ads_done_badge),
                    fg = c.blueDeep,
                    bg = c.blueSoft,
                    modifier = Modifier.testTag("remove_ads_badge"),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(if (state.adFree) R.string.remove_ads_done_sub else R.string.remove_ads_sub),
            color = c.sub,
            fontSize = 13.5.sp,
            lineHeight = 20.sp,
            modifier = Modifier.testTag("remove_ads_sub"),
        )
        if (!state.adFree) {
            Spacer(Modifier.height(16.dp))
            FinButton(
                text = stringResource(R.string.remove_ads_button, price),
                onClick = onBuy,
                enabled = !purchasing,
                modifier = Modifier.fillMaxWidth().testTag("remove_ads_price_btn"),
            )
        }
        Spacer(Modifier.height(10.dp))
        FinButton(
            text = stringResource(R.string.remove_ads_restore),
            onClick = onRestore,
            enabled = !busy,
            style = ButtonStyle.SECONDARY,
            modifier = Modifier.fillMaxWidth().testTag("remove_ads_restore_btn"),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.remove_ads_play_note),
            color = c.muted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("remove_ads_play_note"),
        )
        val msg = removeAdsStatusMessage(state)
        if (msg != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = msg,
                color = when (state.status) {
                    BillingManager.Status.PURCHASED,
                    BillingManager.Status.RESTORED,
                    BillingManager.Status.CONNECTED -> c.blueDeep
                    BillingManager.Status.CANCELED,
                    BillingManager.Status.RESTORE_EMPTY -> c.sub
                    else -> c.amberText
                },
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().testTag("remove_ads_status"),
            )
        }
    }
}

/** 결제 상태에 맞는 안내 문구 — 보여 줄 문구가 없으면 null. */
@Composable
private fun removeAdsStatusMessage(state: BillingManager.State): String? = when (state.status) {
    BillingManager.Status.IDLE -> null
    BillingManager.Status.CONNECTING -> stringResource(R.string.remove_ads_status_connecting)
    BillingManager.Status.CONNECTED ->
        if (state.adFree) null else stringResource(R.string.remove_ads_status_connected)
    BillingManager.Status.UNAVAILABLE -> stringResource(R.string.remove_ads_status_unavailable)
    BillingManager.Status.PRODUCT_UNAVAILABLE -> stringResource(R.string.remove_ads_status_product_unavailable)
    BillingManager.Status.PURCHASING -> stringResource(R.string.remove_ads_status_purchasing)
    BillingManager.Status.PENDING -> stringResource(R.string.remove_ads_status_pending)
    BillingManager.Status.PURCHASED -> stringResource(R.string.remove_ads_status_purchased)
    BillingManager.Status.RESTORED -> stringResource(R.string.remove_ads_status_restored)
    BillingManager.Status.RESTORE_EMPTY -> stringResource(R.string.remove_ads_status_restore_empty)
    BillingManager.Status.CANCELED -> stringResource(R.string.remove_ads_status_canceled)
    BillingManager.Status.FAILED -> stringResource(R.string.remove_ads_status_failed)
    BillingManager.Status.ALREADY_OWNED -> stringResource(R.string.remove_ads_status_already_owned)
}
