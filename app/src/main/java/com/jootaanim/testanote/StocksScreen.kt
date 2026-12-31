package com.jootaanim.testanote

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class StockFilter(val key: String, val labelRes: Int) {
    ALL("all", R.string.filter_all),
    PERFECT("perfect", R.string.filter_perfect),
    NEAR("near", R.string.filter_near),
}

/** 종목 탭 표시 개수 선택 칩(v1.0.6) — 기본 상위 5개. */
enum class PickCount(val key: String, val limit: Int, val labelRes: Int) {
    THREE("3", 3, R.string.count_chip_3),
    FIVE("5", 5, R.string.count_chip_5),
    TEN("10", 10, R.string.count_chip_10),
    ALL("all", Int.MAX_VALUE, R.string.count_chip_all);

    companion object {
        val DEFAULT = FIVE
        fun fromKey(key: String?): PickCount? = entries.firstOrNull { it.key == key }
    }
}

/**
 * 충족 종목 중 위에서 [count]개만 — 조건 충족이 그보다 적으면 억지로 채우지 않고 있는 만큼만 보여 준다.
 * [PickCount.ALL] 이면 저장된 충족 종목 전체.
 */
fun visiblePicks(picks: List<StockPick>, count: PickCount): List<StockPick> =
    if (count == PickCount.ALL) picks else picks.take(count.limit)

@Composable
fun MarketChipsRow(
    selected: Market,
    onSelect: (Market) -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (m in Market.displayOrder) {
            val spec = AppData.spec(m)
            PillChip(
                text = stringResource(spec.nameRes),
                selected = m == selected,
                onClick = { onSelect(m) },
                modifier = Modifier.testTag("${tagPrefix}_${m.id}"),
            )
        }
    }
}

@Composable
fun StocksScreen(
    market: Market,
    filter: StockFilter,
    onFilterChange: (StockFilter) -> Unit,
    pickCount: PickCount,
    onPickCountChange: (PickCount) -> Unit,
    onMarketChange: (Market) -> Unit,
    onUseInCalculator: (StockPick) -> Unit,
    onOpenUrl: (String) -> Unit,
    liveQuotes: Map<String, LiveQuote>,
    liveMeta: LiveMeta?,
    refreshing: Boolean,
    refreshFailed: Boolean,
    picksFailed: Boolean = false,
    onRefresh: () -> Unit,
) {
    val c = finColors
    val spec = AppData.spec(market)
    val siteName = stringResource(spec.siteNameRes)
    var searchText by remember(market) { mutableStateOf("") }
    var searchError by remember(market) { mutableStateOf(false) }

    val totalQualified = spec.picks.size
    // v1.0.6: 상위 5개(기본)·3개·10개·전체 중 고른 개수만 보여 준다. 0~N개면 있는 만큼만 표시.
    val shownPicks = visiblePicks(spec.picks, pickCount)
    val cappedByCount = pickCount != PickCount.ALL && totalQualified > pickCount.limit
    val filtered = shownPicks.filter {
        when (filter) {
            StockFilter.ALL -> true
            StockFilter.PERFECT -> it.match == MatchLevel.PERFECT
            StockFilter.NEAR -> it.match == MatchLevel.NEAR
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp)
            .testTag("stocks_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 소개 배지 + 투자 주의 문구
        FinCard(padding = 18.dp) {
            Text(
                text = stringResource(R.string.intro_badge),
                color = c.text,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 24.sp,
                modifier = Modifier.testTag("stocks_intro"),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.intro_sub),
                color = c.sub,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            )
        }
        DisclaimerCard(
            text = stringResource(R.string.disclaimer_line),
            modifier = Modifier.testTag("stocks_disclaimer"),
        )

        // 시장 선택 칩
        MarketChipsRow(
            selected = market,
            onSelect = onMarketChange,
            tagPrefix = "market_chip",
            modifier = Modifier.testTag("market_chips"),
        )

        // 기준일 안내 카드 + 최신 시세 갱신 버튼
        FinCard(padding = 18.dp) {
            Text(
                text = stringResource(R.string.stocks_asof, spec.asOfDate, spec.retrievedDate),
                color = c.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 20.sp,
                modifier = Modifier.testTag("stocks_asof"),
            )
            // 기준일이 당일 종가인지 직전 확정 종가인지 배지로 분명히 표시한다(asOfBasis).
            if (spec.asOfBasis == "today_close" || spec.asOfBasis == "prev_close") {
                Spacer(Modifier.height(6.dp))
                val today = spec.asOfBasis == "today_close"
                SmallBadge(
                    text = stringResource(if (today) R.string.asof_basis_today else R.string.asof_basis_prev),
                    fg = if (today) c.green else c.amberText,
                    bg = if (today) c.greenSoft else c.amberBg,
                    modifier = Modifier.testTag("stocks_asof_basis"),
                )
            }
            if (spec.feedGeneratedAtMillis != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.picks_updated_fmt, Fmt.shortDateTime(spec.feedGeneratedAtMillis)),
                    color = c.blueDeep,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 18.sp,
                    modifier = Modifier.testTag("stocks_picks_updated"),
                )
            }
            if (spec.stale) {
                Spacer(Modifier.height(6.dp))
                SmallBadge(
                    text = stringResource(R.string.stale_badge),
                    fg = c.amberText,
                    bg = c.amberBg,
                    modifier = Modifier.testTag("stocks_stale_badge"),
                )
                val reason = spec.staleReason
                if (!reason.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.stale_reason_fmt, reason),
                        color = c.amberText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        modifier = Modifier.testTag("stocks_stale_reason"),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = stringResource(R.string.stocks_status_note),
                    color = c.sub,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                RefreshChip(
                    refreshing = refreshing,
                    onClick = onRefresh,
                    modifier = Modifier.testTag("btn_refresh_stocks"),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(
                        R.string.stocks_meta,
                        spec.candidatesCount,
                        spec.perfectCount,
                        spec.nearCount,
                    ),
                    color = c.sub,
                    fontSize = 12.5.sp,
                    modifier = Modifier.weight(1f).testTag("stocks_meta"),
                )
            }
            if (!spec.scanNote.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = spec.scanNote,
                    color = c.sub,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.testTag("stocks_scan_note"),
                )
            }
            if (liveMeta != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.refresh_success_fmt, Fmt.shortDateTime(liveMeta.fetchedAtMillis)),
                    color = c.blueDeep,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 18.sp,
                    modifier = Modifier.testTag("stocks_last_updated"),
                )
                // 시세 기준일 — 장마감 후면 "당일 종가", 장중이면 "장중(현재가)"
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        if (liveMeta.marketOpen) R.string.live_basis_open_fmt else R.string.live_basis_close_fmt,
                        liveMeta.quoteDate,
                    ),
                    color = c.blueDeep,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 18.sp,
                    modifier = Modifier.testTag("stocks_live_basis"),
                )
            }
            if (refreshFailed) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.refresh_fail),
                    color = c.up,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 18.sp,
                    modifier = Modifier.testTag("stocks_refresh_error"),
                )
            }
            if (picksFailed) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.refresh_picks_fail),
                    color = c.amberText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 18.sp,
                    modifier = Modifier.testTag("stocks_picks_error"),
                )
            }
            if (spec.verifiedNoteRes != null) {
                Spacer(Modifier.height(8.dp))
                SmallBadge(
                    text = stringResource(spec.verifiedNoteRes),
                    fg = c.green,
                    bg = c.greenSoft,
                    modifier = Modifier.testTag("stocks_verified"),
                )
            }
        }

        // 표시 개수 선택 칩(v1.0.6) — 기본 5개, 선택값은 TestaStore(SharedPreferences)에 저장
        FinCard(padding = 16.dp) {
            Text(
                text = stringResource(R.string.count_label),
                color = c.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("count_label"),
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("count_chips"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (pc in PickCount.entries) {
                    PillChip(
                        text = stringResource(pc.labelRes),
                        selected = pc == pickCount,
                        onClick = { onPickCountChange(pc) },
                        modifier = Modifier.testTag("count_chip_${pc.key}"),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (cappedByCount) {
                    stringResource(R.string.count_summary_fmt, totalQualified, pickCount.limit)
                } else {
                    stringResource(R.string.count_summary_all_fmt, totalQualified)
                },
                color = c.sub,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                modifier = Modifier.testTag("count_summary"),
            )
        }

        // 필터 칩
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (f in StockFilter.entries) {
                PillChip(
                    text = stringResource(f.labelRes),
                    selected = f == filter,
                    onClick = { onFilterChange(f) },
                    modifier = Modifier.testTag("filter_${f.key}"),
                )
            }
        }

        // 종목 카드
        if (filtered.isEmpty()) {
            Text(
                text = stringResource(R.string.empty_filter),
                color = c.sub,
                fontSize = 13.5.sp,
                modifier = Modifier.padding(vertical = 12.dp).testTag("stocks_empty"),
            )
        } else {
            for (pick in filtered) {
                StockCard(
                    market = market,
                    spec = spec,
                    pick = pick,
                    live = liveQuotes[pick.code],
                    siteName = siteName,
                    onOpenUrl = { onOpenUrl(StockLinks.quoteUrl(market, pick.code)) },
                    onUseInCalculator = { onUseInCalculator(pick) },
                )
            }
        }

        if (totalQualified < 3) {
            Text(
                text = stringResource(R.string.picks_few, totalQualified, spec.asOfDate),
                color = c.sub,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                modifier = Modifier.testTag("picks_few"),
            )
        }

        // 다른 종목 검색
        FinCard(padding = 18.dp) {
            Text(
                text = stringResource(R.string.search_title),
                color = c.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.search_desc, siteName),
                color = c.sub,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                FinTextField(
                    value = searchText,
                    onValueChange = {
                        searchText = it.uppercase()
                        searchError = false
                    },
                    hint = stringResource(R.string.search_hint, spec.searchExample),
                    modifier = Modifier.weight(1f).testTag("stocks_search_input"),
                    keyboardType = KeyboardType.Ascii,
                )
                Spacer(Modifier.width(8.dp))
                FinButton(
                    text = stringResource(R.string.search_button),
                    onClick = {
                        if (StockLinks.isPlausibleTicker(searchText)) {
                            onOpenUrl(StockLinks.quoteUrl(market, searchText))
                        } else {
                            searchError = true
                        }
                    },
                    modifier = Modifier.testTag("btn_search_open"),
                    compact = true,
                )
            }
            if (searchError) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.search_invalid),
                    color = c.up,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("search_error"),
                )
            }
        }

        Text(
            text = stringResource(R.string.stocks_footer_note),
            color = c.muted,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            modifier = Modifier.padding(horizontal = 4.dp).testTag("stocks_footer_note"),
        )
    }
}

@Composable
private fun StockCard(
    market: Market,
    spec: MarketSpec,
    pick: StockPick,
    live: LiveQuote?,
    siteName: String,
    onOpenUrl: () -> Unit,
    onUseInCalculator: () -> Unit,
) {
    val c = finColors
    // 갱신된 공개 시세가 있으면 그 값을, 없으면 기존 검증 데이터(추천일 기준)를 보여 준다.
    val price = live?.price ?: pick.entry
    val changePct = live?.changePct ?: pick.changePct
    val volRatio: Double? = if (live != null) live.volumeRatio else pick.volRatio
    val weakVolume = if (live != null) (volRatio?.let { it < 1.0 } ?: false) else pick.weakVolume
    // 최신 종가(현재가) 기준으로 테스타 룰을 다시 계산해 진입 요건을 충족하면 손절·목표를 그 값으로 갱신한다.
    val liveQualified = live?.qualified == true && live.stop != null && live.target != null
    val stop = if (liveQualified) live!!.stop!! else pick.stop
    val target = if (liveQualified) live!!.target!! else pick.target
    FinCard(modifier = Modifier.testTag("stock_card_${pick.code}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            // 종목명 + 코드 + 증권사 배지 → 클릭 시 국가별 증권 사이트 열기
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onOpenUrl() }
                    .testTag("stock_link_${pick.code}")
                    .padding(vertical = 2.dp),
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = pick.name,
                        color = c.text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 23.sp,
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = pick.code,
                        color = c.sub,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Spacer(Modifier.height(4.dp))
                SmallBadge(
                    text = stringResource(R.string.site_badge, siteName),
                    fg = c.blueDeep,
                    bg = c.blueSoft,
                    modifier = Modifier.testTag("stock_site_${pick.code}"),
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                when (pick.match) {
                    MatchLevel.PERFECT -> SmallBadge(
                        text = "● " + stringResource(R.string.badge_perfect),
                        fg = c.green,
                        bg = c.greenSoft,
                        modifier = Modifier.testTag("stock_badge_${pick.code}"),
                    )
                    MatchLevel.NEAR -> SmallBadge(
                        text = "● " + stringResource(R.string.badge_near),
                        fg = c.amberText,
                        bg = c.amberBg,
                        modifier = Modifier.testTag("stock_badge_${pick.code}"),
                    )
                }
                if (pick.weakVolume) {
                    Spacer(Modifier.height(4.dp))
                    SmallBadge(
                        text = stringResource(R.string.badge_weak),
                        fg = c.amberText,
                        bg = c.amberBg,
                        modifier = Modifier.testTag("stock_badge_weak_${pick.code}"),
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = moneyText(spec, price),
                color = c.text,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.testTag("stock_price_${pick.code}"),
            )
            Spacer(Modifier.width(9.dp))
            Text(
                text = Fmt.formatSignedPct(changePct),
                color = if (changePct > 0) c.up else if (changePct < 0) c.down else c.sub,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("stock_change_${pick.code}"),
            )
            if (live != null) {
                Spacer(Modifier.width(8.dp))
                SmallBadge(
                    text = stringResource(
                        if (live.marketOpen) R.string.live_badge_open else R.string.live_badge_close
                    ),
                    fg = c.blueDeep,
                    bg = c.blueSoft,
                    modifier = Modifier.testTag("stock_live_${pick.code}"),
                )
            }
        }

        // 최신 종가 기준 평가 — 조건 충족 / 5일선 아래·정배열 이탈
        val liveEval: Boolean? = live?.qualified
        if (liveEval != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(
                    if (liveEval) R.string.live_eval_ok else R.string.live_eval_bad
                ),
                color = if (liveEval) c.green else c.amberText,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 18.sp,
                modifier = Modifier.testTag("stock_live_eval_${pick.code}"),
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(c.fill)
                .padding(horizontal = 12.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.label_volume), color = c.sub, fontSize = 11.5.sp)
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (volRatio != null) stringResource(R.string.vol_ratio_fmt, volRatio) else "—",
                    color = if (weakVolume) c.amberText else c.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("stock_vol_${pick.code}"),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.label_stop), color = c.sub, fontSize = 11.5.sp)
                Spacer(Modifier.height(3.dp))
                Text(
                    text = moneyText(spec, stop),
                    color = c.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("stock_stop_${pick.code}"),
                )
                Text(
                    text = stringResource(
                        R.string.stop_pct_fmt,
                        Fmt.formatPct((price - stop) / price * 100.0),
                    ),
                    color = c.sub,
                    fontSize = 11.sp,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.label_target), color = c.sub, fontSize = 11.5.sp)
                Spacer(Modifier.height(3.dp))
                Text(
                    text = moneyText(spec, target),
                    color = c.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("stock_target_${pick.code}"),
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        if (!pick.reason.isNullOrBlank()) {
            Text(
                text = stringResource(R.string.scan_reason_prefix, pick.reason),
                color = c.sub,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                modifier = Modifier.testTag("stock_reason_${pick.code}"),
            )
            Spacer(Modifier.height(4.dp))
        }
        Text(
            text = stringResource(R.string.caution_title) + " · " + stringResource(stockNoteRes(pick)),
            color = c.sub,
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            modifier = Modifier.testTag("stock_note_${pick.code}"),
        )

        Spacer(Modifier.height(12.dp))
        FinButton(
            text = stringResource(R.string.btn_add_to_calc),
            onClick = onUseInCalculator,
            modifier = Modifier.fillMaxWidth().testTag("stock_calc_${pick.code}"),
        )
    }
}
