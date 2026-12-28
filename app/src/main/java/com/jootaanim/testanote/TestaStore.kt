package com.jootaanim.testanote

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate
import java.util.Locale

/** 기기 내부 SharedPreferences 저장소 — 시장 선택, 체크리스트, 백테스트 원금·수동 가격. */
class TestaStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        const val PREFS_NAME = "testa_note_prefs"
        const val KEY_MARKET = "selected_market"
        const val KEY_CHECK_PREFIX = "check_"
        const val KEY_PRINCIPAL_PREFIX = "bt_principal_"
        const val KEY_MANUAL_PREFIX = "bt_manual_"
        const val CHECK_COUNT = 7

        fun isValidDate(date: String): Boolean {
            return try {
                LocalDate.parse(date)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    // ───── 시장 선택 ─────
    /** 아직 저장된 값이 없으면 기기 언어에 맞는 시장을 기본값으로 저장한다. */
    fun ensureMarket(locale: Locale = Locale.getDefault()): Market {
        val saved = Market.fromId(prefs.getString(KEY_MARKET, null))
        if (saved != null) return saved
        val def = defaultMarketForLocale(locale)
        prefs.edit().putString(KEY_MARKET, def.id).commit()
        return def
    }

    fun selectedMarket(locale: Locale = Locale.getDefault()): Market =
        Market.fromId(prefs.getString(KEY_MARKET, null)) ?: ensureMarket(locale)

    fun setMarket(market: Market) {
        prefs.edit().putString(KEY_MARKET, market.id).commit()
    }

    // ───── 체크리스트 ─────
    fun isChecked(index: Int): Boolean = prefs.getBoolean(KEY_CHECK_PREFIX + index, false)

    fun setChecked(index: Int, checked: Boolean) {
        prefs.edit().putBoolean(KEY_CHECK_PREFIX + index, checked).commit()
    }

    fun checkedCount(): Int = (1..CHECK_COUNT).count { isChecked(it) }

    fun resetChecklist() {
        val e = prefs.edit()
        for (i in 1..CHECK_COUNT) e.remove(KEY_CHECK_PREFIX + i)
        e.commit()
    }

    // ───── 백테스트 원금 (시장별) ─────
    fun principal(market: Market): Double {
        val raw = prefs.getString(KEY_PRINCIPAL_PREFIX + market.id, null)
        val v = raw?.toDoubleOrNull()
        return if (v != null && v > 0.0) v else AppData.spec(market).defaultPrincipal
    }

    fun setPrincipal(market: Market, value: Double) {
        prefs.edit().putString(KEY_PRINCIPAL_PREFIX + market.id, value.toString()).commit()
    }

    // ───── 수동 일별 가격 ─────
    private fun manualPrefix(market: Market) = KEY_MANUAL_PREFIX + market.id + "_"

    fun manualDays(market: Market): Map<String, Map<String, Double>> {
        val out = LinkedHashMap<String, Map<String, Double>>()
        val prefix = manualPrefix(market)
        val spec = AppData.spec(market)
        for ((key, value) in prefs.all) {
            if (!key.startsWith(prefix)) continue
            val date = key.substring(prefix.length)
            if (!isValidDate(date)) continue
            val raw = value as? String ?: continue
            try {
                val obj = JSONObject(raw)
                val prices = LinkedHashMap<String, Double>()
                var ok = true
                for (pick in spec.picks) {
                    val p = obj.optDouble(pick.code, Double.NaN)
                    if (p.isNaN() || p <= 0.0) { ok = false; break }
                    prices[pick.code] = p
                }
                if (ok) out[date] = prices
            } catch (_: Exception) {
                // 깨진 값은 건너뛴다
            }
        }
        return out
    }

    fun saveManualDay(market: Market, date: String, prices: Map<String, Double>) {
        val obj = JSONObject()
        for ((code, price) in prices) obj.put(code, price)
        prefs.edit().putString(manualPrefix(market) + date, obj.toString()).commit()
    }

    fun deleteManualDay(market: Market, date: String) {
        prefs.edit().remove(manualPrefix(market) + date).commit()
    }

    fun resetManualDays(market: Market) {
        val prefix = manualPrefix(market)
        val e = prefs.edit()
        for (key in prefs.all.keys) {
            if (key.startsWith(prefix)) e.remove(key)
        }
        e.commit()
    }
}
