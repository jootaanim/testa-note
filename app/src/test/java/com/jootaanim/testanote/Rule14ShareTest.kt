package com.jootaanim.testanote

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/**
 * 가이드 14번 — `문의하기 / 앱 정보` 화면 제일 상단의 '앱 공유하기' · '개발자의 다른 앱 보기'.
 *
 * - 두 버튼이 화면(스크롤 영역)의 가장 위 — 운영자·이메일 카드보다 위 — 에 표시된다.
 * - 앱 공유하기: ACTION_SEND(text/plain) 시스템 공유 시트 + 앱 이름·간단 소개·Play 스토어 링크.
 * - 개발자의 다른 앱 보기: ACTION_VIEW 로 https://jootaanim.github.io/ 열기.
 * - 처리할 앱이 없을 때(ActivityNotFoundException) 앱이 죽지 않는다.
 * - 10개 언어 문자열이 모두 채워져 있고 금지어·인앱 결제 잔재가 없다.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Rule14ShareTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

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

    private fun openContact() {
        // v1.0.10 — 헤더 i 버튼 대신 하단 맨 오른쪽 '앱정보' 탭(v1.0.10)으로 연다.
        compose.onNodeWithTag("tab_info").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("contact_screen").assertIsDisplayed()
    }

    private fun ctxFor(tag: String): Context {
        val locale = when (tag) {
            "zh-TW" -> Locale.forLanguageTag("zh-TW")
            "pt-BR" -> Locale.forLanguageTag("pt-BR")
            "id" -> Locale("in", "ID") // Android 리소스 qualifier values-in
            else -> Locale(tag)
        }
        val config = Configuration(ctx.resources.configuration).apply { setLocale(locale) }
        return ctx.createConfigurationContext(config)
    }

    @Test
    fun contactScreen_shareAndDeveloperApps_areTheFirstCardAtTheVeryTop() {
        openContact()
        // 스크롤 없이 첫 화면에서 두 버튼이 그대로 보인다.
        compose.onNodeWithTag("btn_share_app").assertIsDisplayed()
        compose.onNodeWithTag("btn_developer_apps").assertIsDisplayed()
        compose.onNodeWithText("앱 공유하기").assertIsDisplayed()
        compose.onNodeWithText("개발자의 다른 앱 보기").assertIsDisplayed()

        // 스크롤 전 좌표 기준 — 헤더 아래 · 앱정보 탭의 첫 번째 카드로 놓인다.
        val header = compose.onNodeWithTag("header_title").getUnclippedBoundsInRoot()
        val heading = compose.onNodeWithTag("share_card_heading").getUnclippedBoundsInRoot()
        val share = compose.onNodeWithTag("btn_share_app").getUnclippedBoundsInRoot()
        val dev = compose.onNodeWithTag("btn_developer_apps").getUnclippedBoundsInRoot()
        val operator = compose.onNodeWithTag("contact_operator").getUnclippedBoundsInRoot()

        assertTrue("공유 카드가 헤더 아래: header=${header.bottom}, heading=${heading.top}", heading.top.value >= header.bottom.value - 0.5f)
        assertTrue("앱 공유하기가 카드 제목 아래: heading=${heading.bottom}, share=${share.top}", share.top.value >= heading.bottom.value - 0.5f)
        assertTrue("앱 공유하기가 개발자 앱 보기보다 위: share=${share.top}, dev=${dev.top}", share.top < dev.top)
        assertTrue("개발자 앱 보기가 운영자 카드보다 위: dev=${dev.bottom}, operator=${operator.top}", dev.bottom.value <= operator.top.value + 0.5f)
        // 앱 공유하기가 운영자·이메일 카드보다 화면 위쪽(먼저)에 있다.
        assertTrue("앱 공유하기가 운영자 카드보다 위", share.bottom.value <= operator.top.value + 0.5f)
    }

    @Test
    fun shareButton_opensSystemShareSheet_withAppNameDescriptionAndPlayStoreLink() {
        openContact()
        compose.onNodeWithTag("btn_share_app").performClick()
        compose.waitForIdle()

        val started = shadowOf(compose.activity).nextStartedActivity
        assertNotNull("공유 시트 인텐트가 시작되지 않음", started)
        assertEquals(Intent.ACTION_CHOOSER, started!!.action)
        @Suppress("DEPRECATION")
        val send = started.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull("공유 시트 안에 ACTION_SEND 가 없음", send)
        assertEquals(Intent.ACTION_SEND, send!!.action)
        assertEquals("text/plain", send.type)
        assertEquals("테스타 투자노트", send.getStringExtra(Intent.EXTRA_SUBJECT))
        val text = send.getStringExtra(Intent.EXTRA_TEXT)
        assertNotNull(text)
        assertTrue("앱 이름 포함: $text", text!!.contains("테스타 투자노트"))
        assertTrue("간단 소개 포함: $text", text.contains("5·25·75일 이평선 요건, 3:1 손익비 계산, 추천 이후 백테스트"))
        assertTrue(
            "Play 스토어 링크 포함: $text",
            text.contains("https://play.google.com/store/apps/details?id=com.jootaanim.testanote"),
        )
    }

    @Test
    fun developerAppsButton_opensDeveloperPage() {
        openContact()
        compose.onNodeWithTag("btn_developer_apps").performClick()
        compose.waitForIdle()

        val started = shadowOf(compose.activity).nextStartedActivity
        assertNotNull("개발자 페이지 인텐트가 시작되지 않음", started)
        assertEquals(Intent.ACTION_VIEW, started!!.action)
        assertEquals(Uri.parse("https://jootaanim.github.io/"), started.data)
        assertEquals("https://jootaanim.github.io/", started.dataString)
    }

    @Test
    fun intentBuilders_useExactUrlsAndPayload() {
        val send = AppShare.shareAppIntent(ctx)
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals("text/plain", send.type)
        assertEquals("테스타 투자노트", send.getStringExtra(Intent.EXTRA_SUBJECT))
        val text = send.getStringExtra(Intent.EXTRA_TEXT)!!
        assertEquals(
            "테스타 투자노트 — 5·25·75일 이평선 요건, 3:1 손익비 계산, 추천 이후 백테스트\n" +
                "https://play.google.com/store/apps/details?id=com.jootaanim.testanote",
            text,
        )
        assertEquals("https://play.google.com/store/apps/details?id=com.jootaanim.testanote", AppShare.PLAY_STORE_URL)
        assertEquals(AppInfo.PLAY_STORE_URL, AppShare.PLAY_STORE_URL)

        val view = AppShare.developerAppsIntent()
        assertEquals(Intent.ACTION_VIEW, view.action)
        assertEquals(Uri.parse("https://jootaanim.github.io/"), view.data)
        assertEquals("https://jootaanim.github.io/", AppShare.DEVELOPER_PAGE_URL)
        assertEquals(AppInfo.DEVELOPER_URL, AppShare.DEVELOPER_PAGE_URL)
    }

    @Test
    fun launchHelpers_swallowActivityNotFound() {
        val throwing = object : ContextWrapper(ctx) {
            override fun startActivity(intent: Intent?) {
                throw ActivityNotFoundException("no activity can handle this intent")
            }
        }
        assertFalse("공유 시트 처리 앱이 없어도 예외 없이 false", AppShare.shareApp(throwing))
        assertFalse("브라우저가 없어도 예외 없이 false", AppShare.openDeveloperApps(throwing))
    }

    @Test
    fun rule14Strings_allTenLanguages_includePlayStoreLink_andNoForbiddenWords() {
        val locales = listOf("en", "ko", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "id", "vi")
        val forbidden = listOf("토스", "Toss", "トス", "피클", "Pickle", "remove_ads", "billing", "BILLING")
        val english = ctxFor("en").resources
        val koRes = ctxFor("ko").resources
        assertEquals("앱 공유하기", koRes.getString(R.string.btn_share_app))
        assertEquals("개발자의 다른 앱 보기", koRes.getString(R.string.btn_developer_apps))
        for (tag in locales) {
            val res = ctxFor(tag).resources
            for (id in listOf(
                R.string.share_card_heading, R.string.btn_share_app, R.string.btn_developer_apps,
                R.string.share_app_not_found, R.string.open_link_failed,
            )) {
                val value = res.getString(id)
                assertTrue("빈 문자열 ${res.getResourceEntryName(id)} [$tag]", value.isNotBlank())
                for (word in forbidden) {
                    assertFalse("금지어 '$word' [$tag]: $value", value.contains(word, ignoreCase = true))
                }
            }
            val message = AppShare.shareText(ctxFor(tag))
            assertTrue("앱 이름 [$tag]: $message", message.contains(res.getString(R.string.app_name)))
            assertTrue("소개 [$tag]: $message", message.contains(res.getString(R.string.app_subtitle)))
            assertTrue(
                "스토어 링크 [$tag]: $message",
                message.contains("https://play.google.com/store/apps/details?id=com.jootaanim.testanote"),
            )
            if (tag != "en") {
                assertTrue(
                    "번역 확인 [$tag]: ${res.getString(R.string.btn_share_app)}",
                    res.getString(R.string.btn_share_app) != english.getString(R.string.btn_share_app),
                )
                assertTrue(
                    "번역 확인 [$tag]: ${res.getString(R.string.btn_developer_apps)}",
                    res.getString(R.string.btn_developer_apps) != english.getString(R.string.btn_developer_apps),
                )
                assertTrue(
                    "번역 확인 [$tag]: ${res.getString(R.string.share_card_heading)}",
                    res.getString(R.string.share_card_heading) != english.getString(R.string.share_card_heading),
                )
            }
        }
    }
}
