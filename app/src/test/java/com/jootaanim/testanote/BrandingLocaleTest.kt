package com.jootaanim.testanote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 브랜드명 0건 · 10개 언어 완전성 · 일본어 표기(テスタ) · 비공식 안내 · 투자 주의 문구 검증.
 * 파일을 직접 읽는 순수 JUnit 테스트라 debug/release 양쪽 변형에서 실행된다.
 */
class BrandingLocaleTest {

    private val root: File by lazy {
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null) {
            if (File(dir, "settings.gradle.kts").isFile && File(dir, "app/src/main").isDirectory) return@lazy dir
            dir = dir.parentFile
        }
        error("project root not found from ${System.getProperty("user.dir")}")
    }

    private val resDir = File(root, "app/src/main/res")

    private val locales = listOf(
        "en" to "values", "ko" to "values-ko", "ja" to "values-ja", "zh-TW" to "values-zh-rTW",
        "es" to "values-es", "pt-BR" to "values-pt-rBR", "de" to "values-de", "fr" to "values-fr",
        "id" to "values-in", "vi" to "values-vi",
    )

    private fun parseStrings(dir: String): Map<String, String> {
        val f = File(resDir, "$dir/strings.xml")
        assertTrue("missing $f", f.isFile)
        val text = f.readText()
        val out = LinkedHashMap<String, String>()
        val re = Regex("""<string\s+name="([^"]+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
        for (m in re.findAll(text)) {
            out[m.groupValues[1]] = unescape(m.groupValues[2])
        }
        return out
    }

    private fun unescape(s: String): String = s
        .replace("\\'", "'")
        .replace("&quot;", "\"")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")

    private val enStrings: Map<String, String> by lazy { parseStrings("values") }

    @Test
    fun noBannedBrandWords_inAppResourcesCodeDocsAndListings() {
        val banned = listOf("토스", "Toss", "toss", "TOSS")
        val exts = setOf("kt", "xml", "html", "md", "json", "txt")
        val targets = ArrayList<File>()
        File(root, "app/src/main").walkTopDown().filter { it.isFile && it.extension in exts }.forEach { targets += it }
        File(root, "docs").walkTopDown().filter { it.isFile && it.extension in exts }.forEach { targets += it }
        File(root, "README.md").takeIf { it.isFile }?.let { targets += it }
        // 생성된 스토어 문구(작업 환경에 있을 때)
        for (dir in listOf("testa-note-store-v1.0.2")) {
            File("/workspace/downloads/$dir").listFiles()?.forEach {
                if (it.isFile && it.extension in setOf("json", "md", "txt")) targets += it
            }
        }
        assertTrue("scanned files: ${targets.size}", targets.size >= 25)
        val hits = ArrayList<String>()
        for (f in targets) {
            val text = f.readText()
            for (b in banned) {
                if (text.contains(b)) hits += "${f.relativeTo(root)}: $b"
            }
        }
        assertEquals("금지 브랜드 단어 0건이어야 한다: $hits", emptyList<String>(), hits)
    }

    /** 앱·문서·스토어 문구 어디에도 '피클'/'Pickle' 언급이 0건이어야 한다. */
    @Test
    fun noPickleMentions_inAppResourcesCodeDocsListingsAndTools() {
        val banned = listOf("피클", "Pickle", "pickle")
        val exts = setOf("kt", "xml", "html", "md", "json", "txt", "py")
        val targets = ArrayList<File>()
        File(root, "app/src/main").walkTopDown().filter { it.isFile && it.extension in exts }.forEach { targets += it }
        File(root, "docs").walkTopDown().filter { it.isFile && it.extension in exts }.forEach { targets += it }
        File(root, "tools").walkTopDown().filter { it.isFile && it.extension in exts }.forEach { targets += it }
        File(root, "README.md").takeIf { it.isFile }?.let { targets += it }
        for (dir in listOf("testa-note-store-v1.0.2")) {
            File("/workspace/downloads/$dir").listFiles()?.forEach {
                if (it.isFile && it.extension in setOf("json", "md", "txt")) targets += it
            }
        }
        assertTrue("scanned files: ${targets.size}", targets.size >= 35)
        val hits = ArrayList<String>()
        for (f in targets) {
            val text = f.readText()
            for (b in banned) {
                if (text.contains(b)) hits += "${f.absolutePath}: $b"
            }
        }
        assertEquals("피클/Pickle 언급 0건이어야 한다: $hits", emptyList<String>(), hits)
    }

    /** 기본 strings.xml 에만 두는 비번역 항목 (단위·버전·광고 ID). */
    private val fixedKeys = setOf(
        "admob_banner_unit_id", "app_version_label",
        "unit_kr", "unit_jp", "unit_us", "unit_tw", "unit_br",
        "unit_de", "unit_fr", "unit_es", "unit_id", "unit_vn",
    )

    @Test
    fun allTenLocalesExistAndHaveEveryKey() {
        val translatable = enStrings.keys.filter { it !in fixedKeys }
        for ((lang, dir) in locales) {
            val map = parseStrings(dir)
            val missing = translatable.filter { it !in map }
            val extra = if (lang == "en") emptyList() else map.keys.filter { it !in translatable }
            assertTrue("$lang missing keys: $missing", missing.isEmpty())
            assertTrue("$lang extra keys: $extra", extra.isEmpty())
            for ((k, v) in map) {
                assertTrue("$lang/$k blank", v.isNotBlank())
            }
        }
        assertEquals(10, locales.size)
    }

    @Test
    fun localesConfig_listsAllTenLocales() {
        val text = File(resDir, "xml/locales_config.xml").readText()
        val names = Regex("""<locale\s+android:name="([^"]+)"\s*/>""").findAll(text).map { it.groupValues[1] }.toList()
        assertEquals(setOf("en", "ko", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "id", "vi"), names.toSet())
        assertEquals(10, names.size)
    }

    @Test
    fun japaneseUsesKatakanaTestaAndNoOtherName() {
        val ja = parseStrings("values-ja")
        assertEquals("テスタ投資ノート", ja["app_name"])
        assertTrue(ja.getValue("intro_badge").contains("テスタ"))
        assertTrue(ja.getValue("contact_unofficial").contains("※本アプリはテスタ氏本人・公式提携アプリではありません"))
    }

    @Test
    fun disclaimerLine_inAllTenLocales() {
        val required = mapOf(
            "en" to listOf("For reference only", "risks are your own"),
            "ko" to listOf("참고용으로만 활용해 주세요", "투자 판단과 책임은 본인에게 있습니다"),
            "ja" to listOf("参考用として", "投資判断と責任はご自身"),
            "zh-TW" to listOf("僅供參考", "投資判斷與風險"),
            "es" to listOf("Solo como referencia", "riesgos"),
            "pt-BR" to listOf("Apenas para referência", "riscos"),
            "de" to listOf("Nur zur Information", "Risiken"),
            "fr" to listOf("À titre indicatif", "risques"),
            "id" to listOf("Hanya sebagai referensi", "risiko"),
            "vi" to listOf("Chỉ để tham khảo", "rủi ro"),
        )
        for ((lang, dir) in locales) {
            val v = parseStrings(dir).getValue("disclaimer_line")
            for (kw in required.getValue(lang)) {
                assertTrue("$lang disclaimer missing '$kw': $v", v.contains(kw))
            }
            assertTrue("$lang disclaimer starts with warning", v.startsWith("⚠️"))
        }
    }

    @Test
    fun unofficialNotice_inAllTenLocales() {
        val required = mapOf(
            "en" to "not affiliated with Testa",
            "ko" to "테스타 본인 및 공식 제휴 앱이 아닌",
            "ja" to "本アプリはテスタ氏本人・公式提携アプリではありません",
            "zh-TW" to "並非",
            "es" to "no está afiliada",
            "pt-BR" to "não é afiliado",
            "de" to "inoffiziell",
            "fr" to "non officiel",
            "id" to "bukan milik Testa",
            "vi" to "không liên kết với Testa",
        )
        for ((lang, dir) in locales) {
            val v = parseStrings(dir).getValue("contact_unofficial")
            assertTrue("$lang unofficial notice: $v", v.contains(required.getValue(lang)))
        }
    }

    @Test
    fun introBadge_namesTestaInAllTenLocales() {
        val nameTokens = listOf("Testa", "テスタ", "테스타")
        for ((lang, dir) in locales) {
            val v = parseStrings(dir).getValue("intro_badge")
            assertTrue("$lang intro_badge: $v", nameTokens.any { v.contains(it) })
        }
    }

    @Test
    fun packageNameVersionAndTargetSdk() {
        val gradle = File(root, "app/build.gradle.kts").readText()
        assertTrue(gradle.contains("applicationId = \"com.jootaanim.testanote\""))
        assertTrue(gradle.contains("namespace = \"com.jootaanim.testanote\""))
        assertTrue(gradle.contains("versionName = \"1.0.3\""))
        assertTrue(gradle.contains("versionCode = 4"))
        assertTrue(gradle.contains("ca-app-pub-4656291081553950~6287280434"))
        val mainStrings = enStrings
        assertEquals("ca-app-pub-4656291081553950/3083008926", mainStrings["admob_banner_unit_id"])
        assertEquals("v1.0.3", mainStrings["app_version_label"])
        // 인앱 결제 의존성 (Play Console 요구 8.0.0 이상 — 8.3.0)
        assertTrue(gradle.contains("com.android.billingclient:billing-ktx:8.3.0"))
        assertFalse("7.1.1 제거됨", gradle.contains("billing-ktx:7.1.1"))
    }

    @Test
    fun refreshButtonTexts_inAllTenLocales() {
        for ((lang, dir) in locales) {
            val map = parseStrings(dir)
            for (key in listOf(
                "refresh_btn", "refresh_loading", "refresh_success_fmt", "refresh_fail", "refresh_source_note",
                "live_badge", "note_refresh_time_fmt", "refresh_picks_fail", "picks_updated_fmt",
                "stale_badge", "stale_reason_fmt", "scan_reason_prefix",
            )) {
                assertTrue("$lang/$key missing", map.containsKey(key))
                assertTrue("$lang/$key blank", map.getValue(key).isNotBlank())
            }
            val note = map.getValue("stocks_status_note") + map.getValue("bt_auto_note")
            val refreshWord = map.getValue("refresh_btn")
            assertTrue("$lang status note mentions the refresh button: $note", note.contains(refreshWord))
            for (k in listOf("picks_updated_fmt", "stale_reason_fmt", "scan_reason_prefix")) {
                assertTrue("$lang/$k has placeholder", map.getValue(k).contains("%1\$s"))
            }
        }
    }

    @Test
    fun removeAdsStrings_inAllTenLocales() {
        val keys = listOf(
            "settings_title",
            "remove_ads_title", "remove_ads_sub", "remove_ads_button", "remove_ads_done_badge",
            "remove_ads_done_sub", "remove_ads_restore", "remove_ads_play_note",
            "remove_ads_status_connecting", "remove_ads_status_connected",
            "remove_ads_status_unavailable", "remove_ads_status_product_unavailable",
            "remove_ads_status_purchasing", "remove_ads_status_pending",
            "remove_ads_status_purchased", "remove_ads_status_restored",
            "remove_ads_status_restore_empty", "remove_ads_status_canceled",
            "remove_ads_status_failed", "remove_ads_status_already_owned",
        )
        val en = parseStrings("values")
        for ((lang, dir) in locales) {
            val map = parseStrings(dir)
            for (k in keys) {
                assertTrue("$lang/$k missing", map.containsKey(k))
                assertTrue("$lang/$k blank", map.getValue(k).isNotBlank())
            }
            assertTrue("$lang button has price placeholder", map.getValue("remove_ads_button").contains("%1\$s"))
            if (lang != "en") {
                for (k in listOf("settings_title", "remove_ads_title", "remove_ads_button", "remove_ads_done_badge", "remove_ads_restore")) {
                    assertTrue("$lang/$k translated", map.getValue(k) != en.getValue(k))
                }
            }
        }
        // 한국어 대표 문구
        val ko = parseStrings("values-ko")
        assertEquals("설정", ko["settings_title"])
        assertEquals("광고 제거", ko["remove_ads_title"])
        assertEquals("광고 제거 · %1\$s", ko["remove_ads_button"])
        assertEquals("광고 제거 완료 ✓", ko["remove_ads_done_badge"])
        assertEquals("구매 복원", ko["remove_ads_restore"])
        assertTrue(ko.getValue("remove_ads_play_note").contains("Google Play"))
    }

    @Test
    fun storeListings_whenPresent_haveTenLanguagesDisclaimerAndNoBannedWords() {
        val json = File("/workspace/downloads/testa-note-store-v1.0.2/playstore_listings_10lang.json")
        if (!json.isFile) return
        val text = json.readText()
        for (lang in listOf("en", "ko", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "id", "vi")) {
            assertTrue("listing $lang missing", text.contains("\"$lang\""))
        }
        assertTrue(text.contains("테스타 투자노트"))
        assertTrue(text.contains("テスタ投資ノート"))
        assertTrue(text.contains("참고용으로만 활용해 주세요"))
        assertTrue(text.contains("公式提携アプリではありません"))
        // 갱신 버튼 언급 (한국어·영어)
        assertTrue(text.contains("갱신"))
        assertTrue(text.contains("Refresh"))
        // 광고 제거 인앱 결제 언급 (한국어·영어)
        assertTrue(text.contains("광고 제거"))
        assertTrue(text.contains("Remove ads"))
        assertTrue(text.contains("\"version_name\": \"1.0.2\""))
        for (b in listOf("토스", "Toss", "toss", "피클", "Pickle", "pickle")) {
            assertFalse("banned $b in listings", text.contains(b))
        }
    }
}
