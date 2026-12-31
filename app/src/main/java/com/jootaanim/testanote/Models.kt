package com.jootaanim.testanote

import java.util.Locale

/** 나라별 시장 — 앱 상단 시장 선택 칩과 종목·백테스트 데이터의 단위. */
enum class Market(val id: String) {
    KR("KR"),
    JP("JP"),
    US("US"),
    TW("TW"),
    BR("BR"),
    DE("DE"),
    FR("FR"),
    ES("ES"),
    ID("ID"),
    VN("VN");

    companion object {
        val displayOrder: List<Market> = listOf(KR, JP, US, TW, BR, DE, FR, ES, ID, VN)
        fun fromId(id: String?): Market? = entries.firstOrNull { it.id == id }
    }
}

enum class MatchLevel { PERFECT, NEAR }

/** 테스타 5·25·75일 룰로 실제 시세를 걸러 뽑은 종목 1개. */
data class StockPick(
    val code: String,
    val name: String,
    val entry: Double,
    val stop: Double,
    val target: Double,
    val changePct: Double,
    val volRatio: Double,
    val match: MatchLevel,
    val weakVolume: Boolean = false,
    val below75: Boolean = false,
    val notConfirmed: Boolean = false,
    val ma5: Double? = null,
    /** 매일 자동 스캐너(picks.json)가 남긴 선정 사유. 내장 데이터는 null. */
    val reason: String? = null,
)

enum class DayTag { BASE, CLOSE, LIVE, MANUAL }

data class BacktestDay(
    val date: String,
    val tag: DayTag,
    val noteRes: Int? = null,
    val tradeCount: Int? = null,
    val prices: Map<String, Double>,
    val high: Map<String, Double> = emptyMap(),
    val low: Map<String, Double> = emptyMap(),
    /** 동적으로 만든 메모(예: 갱신 시각 "17:20 기준"). noteRes 보다 우선한다. */
    val noteText: String? = null,
)

/** 공개 시세에서 받아온 종목 1개의 최신 값. */
data class LiveQuote(
    val price: Double,
    val changePct: Double,
    val volumeRatio: Double?,
    /** 거래소 현지 날짜 (yyyy-MM-dd). */
    val quoteDate: String,
    val dayHigh: Double? = null,
    val dayLow: Double? = null,
    /** 조회 시점이 정규장 시간 안이었는지. */
    val marketOpen: Boolean = false,
    // ── v1.0.4: 최신 종가(또는 현재가) 기준 테스타 룰 재평가 — 계산할 수 없으면 null ──
    val ma5: Double? = null,
    val ma25: Double? = null,
    val ma75: Double? = null,
    /** 5>25>75 정배열이고 세 선이 모두 우상향. */
    val aligned: Boolean? = null,
    /** 종가(현재가)가 5일선 위. */
    val above5: Boolean? = null,
    /** 정배열 + 5일선 위 (신규 진입 요건 충족). */
    val qualified: Boolean? = null,
    /** 최신 종가 기준 손절가 — 최근 눌림 저점. */
    val stop: Double? = null,
    /** 최신 종가 기준 3:1 목표가 — 진입가 + 3×(진입가 − 손절가). */
    val target: Double? = null,
)

/** 시장별 마지막 시세 갱신 정보. */
data class LiveMeta(
    val fetchedAtMillis: Long,
    val quoteDate: String,
    val count: Int,
    /** 갱신 시점에 정규장이 열려 있던 종목이 하나라도 있었는지(장중 시세). */
    val marketOpen: Boolean = false,
)

data class BacktestSnapshot(
    val id: String,
    val market: Market,
    val round: Int,
    val recDate: String,
    val recNoteRes: Int,
    val holidayNoteRes: Int? = null,
    val stocks: List<StockPick>,
    val days: List<BacktestDay>,
)

/** 시장 1개의 화면용 메타데이터. */
data class MarketSpec(
    val market: Market,
    val nameRes: Int,
    val siteNameRes: Int,
    val asOfDate: String,
    val retrievedDate: String,
    val unitRes: Int,
    val prefixUnit: Boolean,
    val decimals: Int,
    val trimZeros: Boolean,
    val defaultPrincipal: Double,
    val candidatesCount: Int,
    val perfectCount: Int,
    val nearCount: Int,
    val picks: List<StockPick>,
    /** 기본(최신) 회차 스냅샷. */
    val snapshot: BacktestSnapshot,
    /** picks.json history 의 모든 회차 스냅샷 — 오래된 회차 → 최신 회차 순. 내장 데이터는 [snapshot] 하나. */
    val snapshots: List<BacktestSnapshot> = listOf(snapshot),
    val searchExample: String,
    val verifiedNoteRes: Int? = null,
    /** picks.json 의 해당 시장이 최신 스캔 실패로 이전 데이터를 유지한 상태인지. */
    val stale: Boolean = false,
    val staleReason: String? = null,
    /** picks.json 의 해당 시장 스캔 요약(후보/분석/조건 충족 종목 수 등). */
    val scanNote: String? = null,
    /** picks.json 이 만들어진 시각(ms, epoch) — 화면에 추천 갱신 시각으로 표시. */
    val feedGeneratedAtMillis: Long? = null,
    /** 기기가 picks.json 을 마지막으로 받아 캐시한 시각(ms, epoch). */
    val feedFetchedAtMillis: Long? = null,
    /** picks.json 의 asOfBasis — today_close(당일 종가) | prev_close(직전 확정 종가). */
    val asOfBasis: String? = null,
)

/** 계산기 결과. */
enum class CalcError { NONE, ACCOUNT, LOSS_PCT, ENTRY_STOP, STOP_GE }

enum class LimitMode { NONE, RISK_ZERO, AFFORD_ZERO, ZERO, ADJUSTED }

enum class ResistMode { NONE, CHECK_VALUE, HALF_EXIT, OK }

data class CalcResult(
    val error: CalcError = CalcError.NONE,
    val qty: Long = 0,
    val invested: Double = 0.0,
    val weightPct: Double = 0.0,
    val maxLoss: Double = 0.0,
    val stopPct: Double = 0.0,
    val r1: Double = 0.0,
    val target: Double = 0.0,
    val profit: Double = 0.0,
    val riskPerShare: Double = 0.0,
    val limitMode: LimitMode = LimitMode.NONE,
    val riskQty: Long = 0,
    val affordQty: Long = 0,
    val resistMode: ResistMode = ResistMode.NONE,
    val resist: Double = 0.0,
)

data class BacktestStockStat(
    val stock: StockPick,
    val r1: Double,
    val mfe: Double?,
    val mae: Double?,
    val hitStop: Boolean,
    val hit1R: Boolean,
    val hit3R: Boolean,
    val lastPrice: Double,
    val lastRet: Double,
)

data class BacktestDayComputed(
    val date: String,
    val tag: DayTag,
    val noteRes: Int?,
    val tradeCount: Int?,
    val noteText: String? = null,
    val prices: Map<String, Double>,
    val high: Map<String, Double>,
    val low: Map<String, Double>,
    val manual: Boolean,
    val isBase: Boolean,
    val rets: List<Double>,
    val port: Double,
)

data class BacktestData(
    val days: List<BacktestDayComputed>,
    val trackDays: List<BacktestDayComputed>,
    val stats: List<BacktestStockStat>,
    val latest: BacktestDayComputed?,
    val portRet: Double,
    val value: Double,
    val pnl: Double,
    val pMfe: Double?,
    val pMae: Double?,
)

/** 기기 언어에 맞는 기본 시장. */
fun defaultMarketForLocale(locale: Locale): Market {
    val lang = locale.language.lowercase(Locale.ROOT)
    return when (lang) {
        "ko" -> Market.KR
        "ja" -> Market.JP
        "zh" -> Market.TW
        "es" -> Market.ES
        "pt" -> Market.BR
        "de" -> Market.DE
        "fr" -> Market.FR
        "id", "in" -> Market.ID
        "vi" -> Market.VN
        else -> Market.US
    }
}
