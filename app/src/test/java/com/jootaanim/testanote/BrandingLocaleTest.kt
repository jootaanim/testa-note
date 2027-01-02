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
        for (dir in listOf("testa-note-store-v1.0.4", "testa-note-store-v1.0.2")) {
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
        for (dir in listOf("testa-note-store-v1.0.4", "testa-note-store-v1.0.2")) {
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
        assertTrue(gradle.contains("versionName = \"1.0.10\""))
        assertTrue(gradle.contains("versionCode = 11"))
        assertTrue(gradle.contains("ca-app-pub-4656291081553950~6287280434"))
        val mainStrings = enStrings
        assertEquals("ca-app-pub-4656291081553950/3083008926", mainStrings["admob_banner_unit_id"])
        assertEquals("v1.0.10", mainStrings["app_version_label"])
        // 무료 + AdMob 광고 전용(v1.0.10) — 인앱 결제 라이브러리 없음
        assertFalse("billing 의존성이 남아 있다", gradle.contains("billing"))
    }

    /** v1.0.6 — 인앱 결제 코드·리소스·문서가 0건이어야 한다(무료 + 광고 전용). */
    @Test
    fun noBillingOrInAppPurchase_inAppResourcesDocsAndGradle() {
        val banned = listOf("billing", "BILLING", "Billing", "remove_ads", "AdFreeStore", "BillingManager", "billing_enabled")
        val targets = ArrayList<File>()
        File(root, "app/src/main").walkTopDown().filter { it.isFile && it.extension in setOf("kt", "xml", "kts") }.forEach { targets += it }
        File(root, "docs").walkTopDown().filter { it.isFile && it.extension in setOf("html", "md") }.forEach { targets += it }
        targets += File(root, "app/build.gradle.kts")
        File(root, "README.md").takeIf { it.isFile }?.let { targets += it }
        assertTrue("scanned files: ${targets.size}", targets.size >= 25)
        val hits = ArrayList<String>()
        for (f in targets) {
            val text = f.readText()
            for (b in banned) {
                if (text.contains(b)) hits += "${f.relativeTo(root)}: $b"
            }
        }
        assertEquals("인앱 결제 잔재 0건이어야 한다: $hits", emptyList<String>(), hits)
        // 인앱 결제 소스·테스트 파일과 고정 불리언 리소스도 없어야 한다
        assertFalse(File(root, "app/src/main/java/com/jootaanim/testanote/BillingManager.kt").exists())
        assertFalse(File(root, "app/src/main/java/com/jootaanim/testanote/AdFreeStore.kt").exists())
        assertFalse(File(root, "app/src/test/java/com/jootaanim/testanote/BillingTest.kt").exists())
        assertFalse(File(resDir, "values/bools.xml").exists())
    }

    @Test
    fun refreshButtonTexts_inAllTenLocales() {
        for ((lang, dir) in locales) {
            val map = parseStrings(dir)
            for (key in listOf(
                "refresh_btn", "refresh_loading", "refresh_success_fmt", "refresh_fail", "refresh_source_note",
                "live_badge", "live_badge_close", "live_badge_open", "note_refresh_time_fmt",
                "refresh_picks_fail", "picks_updated_fmt",
                "stale_badge", "stale_reason_fmt", "scan_reason_prefix",
                "live_basis_close_fmt", "live_basis_open_fmt", "live_eval_ok", "live_eval_bad",
                "asof_basis_today", "asof_basis_prev", "toast_quotes_fail", "toast_picks_fail",
            )) {
                assertTrue("$lang/$key missing", map.containsKey(key))
                assertTrue("$lang/$key blank", map.getValue(key).isNotBlank())
            }
            val note = map.getValue("stocks_status_note") + map.getValue("bt_auto_note")
            val refreshWord = map.getValue("refresh_btn")
            assertTrue("$lang status note mentions the refresh button: $note", note.contains(refreshWord))
            for (k in listOf("picks_updated_fmt", "stale_reason_fmt", "scan_reason_prefix",
                "live_basis_close_fmt", "live_basis_open_fmt")) {
                assertTrue("$lang/$k has placeholder", map.getValue(k).contains("%1\$s"))
            }
        }
    }

    @Test
    fun todayCloseBasisStrings_inAllTenLocales() {
        val ko = parseStrings("values-ko")
        assertEquals("당일 종가", ko["live_badge_close"])
        assertEquals("장중 시세", ko["live_badge_open"])
        assertEquals("시세 기준일 %1\$s · 당일 종가", ko["live_basis_close_fmt"])
        assertEquals("당일 종가 기준", ko["asof_basis_today"])
        assertEquals("직전 확정 종가 기준", ko["asof_basis_prev"])
        assertTrue(ko.getValue("live_eval_ok").contains("조건 충족"))
        assertTrue(ko.getValue("live_eval_bad").contains("미충족"))
        // 10개 언어 모두 한국어가 아닌 해당 언어로 번역돼 있어야 한다
        for ((lang, dir) in locales) {
            if (lang == "en" || lang == "ko") continue
            val map = parseStrings(dir)
            for (k in listOf("live_badge_close", "live_basis_close_fmt", "asof_basis_today")) {
                assertTrue("$lang/$k translated", map.getValue(k) != ko.getValue(k))
            }
        }
    }

    @Test
    fun pickCountStrings_inAllTenLocales() {
        val ko = parseStrings("values-ko")
        assertEquals("표시 개수", ko["count_label"])
        assertEquals("3개", ko["count_chip_3"])
        assertEquals("5개", ko["count_chip_5"])
        assertEquals("10개", ko["count_chip_10"])
        assertEquals("전체", ko["count_chip_all"])
        assertEquals("총 %1\$d개 충족 · 상위 %2\$d개 표시", ko["count_summary_fmt"])
        assertEquals("총 %1\$d개 충족 · 전체 표시", ko["count_summary_all_fmt"])
        val keys = listOf(
            "count_label", "count_chip_3", "count_chip_5", "count_chip_10", "count_chip_all",
            "count_summary_fmt", "count_summary_all_fmt",
        )
        for ((lang, dir) in locales) {
            val map = parseStrings(dir)
            for (k in keys) {
                assertTrue("$lang/$k missing", map.containsKey(k))
                assertTrue("$lang/$k blank", map.getValue(k).isNotBlank())
            }
            assertTrue("$lang count_summary_fmt %1\$d", map.getValue("count_summary_fmt").contains("%1\$d"))
            assertTrue("$lang count_summary_fmt %2\$d", map.getValue("count_summary_fmt").contains("%2\$d"))
            assertTrue("$lang count_summary_all_fmt %1\$d", map.getValue("count_summary_all_fmt").contains("%1\$d"))
            if (lang != "ko" && lang != "en") {
                assertTrue("$lang count_label translated", map.getValue("count_label") != ko.getValue("count_label"))
                assertTrue("$lang count_summary_fmt translated", map.getValue("count_summary_fmt") != ko.getValue("count_summary_fmt"))
                assertTrue("$lang count_summary_all_fmt translated", map.getValue("count_summary_all_fmt") != ko.getValue("count_summary_all_fmt"))
            }
        }
    }

    @Test
    fun roundSelectorStrings_inAllTenLocales() {
        val ko = parseStrings("values-ko")
        assertEquals("회차 선택", ko["bt_round_picker_title"])
        assertEquals("전체 %1\$d회차", ko["bt_round_picker_sub"])
        assertEquals("이전 회차", ko["bt_round_prev"])
        assertEquals("다음 회차", ko["bt_round_next"])
        assertEquals("종목 %1\$d개", ko["bt_round_stocks_fmt"])
        assertEquals("최신", ko["bt_round_latest_badge"])
        assertEquals("닫기", ko["bt_round_picker_close"])
        assertTrue(ko.getValue("bt_round_empty").contains("조건 충족 종목이 없어요"))
        val keys = listOf(
            "bt_round_picker_title", "bt_round_picker_sub", "bt_round_prev", "bt_round_next",
            "bt_round_open_picker", "bt_round_stocks_fmt", "bt_round_latest_badge",
            "bt_round_picker_close", "bt_round_empty",
        )
        for ((lang, dir) in locales) {
            val map = parseStrings(dir)
            for (k in keys) {
                assertTrue("$lang/$k missing", map.containsKey(k))
                assertTrue("$lang/$k blank", map.getValue(k).isNotBlank())
            }
            assertTrue("$lang bt_round_picker_sub %1\$d", map.getValue("bt_round_picker_sub").contains("%1\$d"))
            assertTrue("$lang bt_round_stocks_fmt %1\$d", map.getValue("bt_round_stocks_fmt").contains("%1\$d"))
            if (lang != "ko" && lang != "en") {
                assertTrue("$lang bt_round_picker_title translated", map.getValue("bt_round_picker_title") != ko.getValue("bt_round_picker_title"))
                assertTrue("$lang bt_round_prev translated", map.getValue("bt_round_prev") != ko.getValue("bt_round_prev"))
                assertTrue("$lang bt_round_next translated", map.getValue("bt_round_next") != ko.getValue("bt_round_next"))
                assertTrue("$lang bt_round_empty translated", map.getValue("bt_round_empty") != ko.getValue("bt_round_empty"))
            }
        }
    }

    /** v1.0.8 — 회차 보관 개수 안내(최근 15회차, 초과 시 오래된 회차 자동 삭제) 문구가 10개 언어로 완전하고 스캐너 한도와 같다. */
    @Test
    fun roundRetentionNote_inAllTenLocales_andMatchesScannerLimit() {
        val ko = parseStrings("values-ko")
        assertEquals(
            "최근 %1\$d회차까지 보관되며, 초과 시 가장 오래된 회차부터 자동 삭제돼요.",
            ko["bt_round_retention_note"],
        )
        for ((lang, dir) in locales) {
            val map = parseStrings(dir)
            val v = map["bt_round_retention_note"]
            assertTrue("$lang bt_round_retention_note missing", v != null)
            assertTrue("$lang bt_round_retention_note %1\$d", v!!.contains("%1\$d"))
            if (lang != "ko" && lang != "en") {
                assertTrue("$lang bt_round_retention_note translated", v != ko["bt_round_retention_note"])
            }
        }
        // 앱 안내 문구의 보관 한도와 스캐너가 실제로 보존하는 회차 수가 같아야 한다.
        assertEquals(15, ROUND_HISTORY_LIMIT)
        val scan = File(root, "tools/scan.py").readText()
        assertTrue(
            "tools/scan.py 의 HISTORY_MAX_ROUNDS_PER_MARKET 이 15 가 아니다",
            Regex("""^HISTORY_MAX_ROUNDS_PER_MARKET\s*=\s*15\b""", RegexOption.MULTILINE).containsMatchIn(scan),
        )
    }

    @Test
    fun storeListings_whenPresent_haveTenLanguagesDisclaimerAndNoBannedWords() {
        val v104 = File("/workspace/downloads/testa-note-store-v1.0.4/playstore_listings_10lang.json")
        val fallback = File("/workspace/downloads/testa-note-store-v1.0.2/playstore_listings_10lang.json")
        val json = if (v104.isFile) v104 else fallback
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
        for (b in listOf("토스", "Toss", "toss", "피클", "Pickle", "pickle")) {
            assertFalse("banned $b in listings", text.contains(b))
        }
        if (json.name.contains("v1.0.4")) {
            assertTrue(text.contains("\"version_name\": \"1.0.4\""))
            assertFalse("v1.0.4 문구에 인앱 결제 잔재 없음", text.contains("광고 제거") || text.contains("Remove ads"))
        }
    }
}
