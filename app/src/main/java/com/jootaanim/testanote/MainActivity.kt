package com.jootaanim.testanote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {

    // 인앱 결제: 광고 제거 (remove_ads, 1회성 영구 · v1.0.2)
    internal lateinit var billing: BillingManager

    /** BillingManager 상태를 Compose 화면과 공유한다 — 구매·복원 즉시 화면과 배너가 갱신된다. */
    internal var billingState by mutableStateOf(
        BillingManager.State(adFree = false, priceText = AdFreeStore.DEFAULT_PRICE)
    )
        private set

    /** 스토어용 빌드는 true, 광고 없는 개인용 빌드는 false 로 두어 결제 UI를 분리한다. */
    internal fun billingEnabled(): Boolean = resources.getBoolean(R.bool.billing_enabled)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = TestaStore(applicationContext)
        billing = BillingManager(applicationContext, object : BillingManager.Listener {
            override fun onBillingStateChanged(state: BillingManager.State) {
                billingState = state
            }
        })
        billingState = billing.state
        if (billingEnabled()) billing.start()
        setContent {
            TestaTheme {
                TestaApp(
                    store = store,
                    billingState = billingState,
                    billingEnabled = billingEnabled(),
                    onBuyAds = { billing.buy(this) },
                    onRestorePurchase = { billing.restore() },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // 앱으로 돌아올 때마다 Play 구매 내역을 다시 확인해 기기 변경·재설치 구매를 자동 복원한다.
        if (::billing.isInitialized && billingEnabled()) billing.onResume()
    }

    override fun onDestroy() {
        if (::billing.isInitialized) billing.destroy()
        super.onDestroy()
    }
}
