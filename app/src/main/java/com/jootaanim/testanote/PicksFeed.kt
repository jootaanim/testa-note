package com.jootaanim.testanote

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.OffsetDateTime

/** picks.json 한 시장의 최신 추천. */
data class FeedMarket(
    val market: Market,
    val asOfDate: String,
    val stale: Boolean,
    val lastError: String?,
    val note: String?,
    val candidatesCount: Int?,
    val picks: List<StockPick>,
    /** today_close = 당일 종가 반영, prev_close = 직전 확정 종가 기준, null = 구버전 피드. */
    val asOfBasis: String? = null,
)

/** 매일 자동 스캐너가 GitHub Pages 에 게시하는 picks.json 전체. */
data class PicksFeed(
    val schemaVersion: Int,
    val generatedAtMillis: Long,
    val generatedAtText: String,
    val markets: Map<Market, FeedMarket>,
)

/**
 * picks.json 스키마 검증·파싱.
 *
 * - 최상위: `schemaVersion == 1`, `generatedAt`(ISO-8601), `markets` 객체.
 * - 시장별: `asOfDate`(yyyy-MM-dd), `picks` 배열. 각 pick 은 ticker/name/price/changePct/
 *   stopPrice/targetPrice 가 유효해야 한다(0 이하·NaN·손절가 ≥ 진입가 등 거부).
 * - 한 시장 항목이 깨져 있으면 그 시장만 건너뛰고 나머지 시장은 받아들인다.
 * - 받아들일 수 있는 시장이 하나도 없거나 스키마 버전·생성 시각이 잘못되면 null
 *   → 호출 쪽은 기존 캐시/내장 데이터를 그대로 유지한다.
 */
object PicksFeedParser {

    fun parse(body: String?): PicksFeed? {
        if (body.isNullOrBlank()) return null
        return try {
            val root = JSONObject(body)
            val schema = root.optInt("schemaVersion", -1)
            if (schema != 1) return null
            val generatedText = root.optString("generatedAt", "").trim()
            if (generatedText.isEmpty()) return null
            val generatedMillis = parseIsoMillis(generatedText) ?: return null
            val marketsObj = root.optJSONObject("markets") ?: return null

            val out = LinkedHashMap<Market, FeedMarket>()
            for (market in Market.displayOrder) {
                val obj = marketsObj.optJSONObject(market.id) ?: continue
                val fm = parseMarket(market, obj) ?: continue
                out[market] = fm
            }
            if (out.isEmpty()) return null
            PicksFeed(
                schemaVersion = schema,
                generatedAtMillis = generatedMillis,
                generatedAtText = generatedText,
                markets = out,
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseMarket(market: Market, obj: JSONObject): FeedMarket? {
        val asOfDate = obj.optString("asOfDate", "").trim()
        if (!TestaStore.isValidDate(asOfDate)) return null
        val picksArr = obj.optJSONArray("picks") ?: return null
        val picks = ArrayList<StockPick>()
        for (i in 0 until picksArr.length()) {
            val p = picksArr.optJSONObject(i) ?: return null
            picks += parsePick(p) ?: return null
        }
        val note = obj.optString("note", "").takeIf { it.isNotBlank() && !obj.isNull("note") }
        val lastError = obj.optString("lastError", "").takeIf { it.isNotBlank() && !obj.isNull("lastError") }
        val stale = obj.optBoolean("stale", false) || obj.optString("status", "ok") == "stale"
        val candidates = if (obj.has("candidatesCount") && !obj.isNull("candidatesCount")) {
            obj.optInt("candidatesCount", 0).takeIf { it > 0 }
        } else null
        return FeedMarket(
            market = market,
            asOfDate = asOfDate,
            stale = stale,
            lastError = lastError,
            note = note,
            candidatesCount = candidates,
            picks = picks,
            asOfBasis = obj.optString("asOfBasis", "").takeIf {
                it == "today_close" || it == "prev_close"
            },
        )
    }

    private fun parsePick(p: JSONObject): StockPick? {
        val ticker = p.optString("ticker", "").trim()
        val name = p.optString("name", "").trim()
        if (ticker.isEmpty() || name.isEmpty()) return null
        val price = finite(p, "price") ?: return null
        if (price <= 0.0) return null
        val changePct = finite(p, "changePct") ?: return null
        val stop = finite(p, "stopPrice") ?: return null
        val target = finite(p, "targetPrice") ?: return null
        if (stop <= 0.0 || stop >= price) return null
        if (target <= price) return null
        val volRatio = finite(p, "volRatio") ?: 0.0
        if (volRatio < 0.0) return null
        val ma5 = finite(p, "ma5")?.takeIf { it > 0.0 }
        val match = if (p.optString("match", "NEAR").equals("PERFECT", ignoreCase = true)) {
            MatchLevel.PERFECT
        } else {
            MatchLevel.NEAR
        }
        val reason = p.optString("reason", "").takeIf { it.isNotBlank() && !p.isNull("reason") }
        return StockPick(
            code = ticker,
            name = name,
            entry = price,
            stop = stop,
            target = target,
            changePct = changePct,
            volRatio = volRatio,
            match = match,
            weakVolume = p.optBoolean("weakVolume", false),
            below75 = p.optBoolean("below75", false),
            notConfirmed = p.optBoolean("notConfirmed", false),
            ma5 = ma5,
            reason = reason,
        )
    }

    private fun finite(obj: JSONObject, key: String): Double? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val v = obj.optDouble(key, Double.NaN)
        return if (v.isNaN() || v.isInfinite()) null else v
    }

    /** ISO-8601(with offset) → epoch millis. 오프셋이 없으면 UTC 로 본다. */
    fun parseIsoMillis(text: String): Long? {
        return try {
            OffsetDateTime.parse(text).toInstant().toEpochMilli()
        } catch (_: Exception) {
            try {
                java.time.LocalDateTime.parse(text).toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
            } catch (_: Exception) {
                null
            }
        }
    }
}

/**
 * picks.json 조회 — GitHub Pages `https://jootaanim.github.io/testa-note/picks.json`.
 * 실패(네트워크/HTTP != 200) 시 null. 지어낸 데이터로 대체하지 않는다.
 */
object PicksFetcher {

    const val URL = "https://jootaanim.github.io/testa-note/picks.json"

    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"
    private const val CONNECT_TIMEOUT_MS = 6000
    private const val READ_TIMEOUT_MS = 8000

    /** 테스트 전용 훅 — 실제 네트워크 대신 고정 본문을 돌려준다. 실제 앱에서는 항상 null. */
    internal var testOverride: (() -> String?)? = null

    /** 마지막으로 요청한(캐시 우회 쿼리가 붙은) URL — 테스트에서 확인용. */
    internal var lastRequestUrl: String? = null

    internal fun resetTestOverride() {
        testOverride = null
        lastRequestUrl = null
    }

    /** 어떤 캐시에도 걸리지 않도록 매 요청에 현재 시각을 쿼리(`?t=`)로 붙인다. */
    fun cacheBustedUrl(baseUrl: String = URL, token: Long = System.currentTimeMillis()): String =
        baseUrl + (if (baseUrl.contains("?")) "&" else "?") + "t=" + token

    fun fetch(url: String = URL, nowMillis: Long = System.currentTimeMillis()): String? {
        val requestUrl = cacheBustedUrl(url, nowMillis)
        lastRequestUrl = requestUrl
        val override = testOverride
        if (override != null) return override()
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(requestUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                useCaches = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Cache-Control", "no-cache, no-store, must-revalidate")
                setRequestProperty("Pragma", "no-cache")
            }
            if (conn.responseCode != 200) return null
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Exception) {
                // 무시
            }
        }
    }
}
