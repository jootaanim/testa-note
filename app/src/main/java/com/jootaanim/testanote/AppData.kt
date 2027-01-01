package com.jootaanim.testanote

/** 앱 전역 상수와 검증된 시장 데이터. 가격·수치는 모두 실제 조회값만 사용한다. */
object AppInfo {
    const val OPERATOR = "psdus"
    const val EMAIL = "psdus0331@gmail.com"
    const val CONTACT_URL = "https://jootaanim.github.io/testa-note/contact.html"
    const val PRIVACY_URL = "https://jootaanim.github.io/testa-note/privacy-policy.html"
    const val MARKET_URL_PREFIX = "https://jootaanim.github.io/testa-note/"
    /** Play 스토어 앱 상세 링크 (applicationId 와 동일). */
    const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.jootaanim.testanote"
    /** 개발자의 다른 앱을 모아 둔 페이지. */
    const val DEVELOPER_URL = "https://jootaanim.github.io/"
}

private fun day(date: String, prices: Map<String, Double>, tag: DayTag = DayTag.BASE,
                noteRes: Int = R.string.note_basis_close, high: Map<String, Double> = emptyMap(),
                low: Map<String, Double> = emptyMap()) = BacktestDay(
    date = date, tag = tag, noteRes = noteRes, prices = prices, high = high, low = low,
)

private fun snapshotFor(spec: Market, id: String, recDate: String, picks: List<StockPick>): BacktestSnapshot =
    BacktestSnapshot(
        id = id,
        market = spec,
        round = 1,
        recDate = recDate,
        recNoteRes = R.string.rec_note_close,
        holidayNoteRes = null,
        stocks = picks,
        days = listOf(day(recDate, picks.associate { it.code to it.entry })),
    )

object AppData {

    /**
     * picks.json 으로 교체된 시장별 최신 추천(없으면 null → 내장 검증 데이터 사용).
     * TestaStore 가 앱 시작 시 캐시를 읽어 [applyFeed] 로 채우고, 갱신 버튼이 성공하면 통째로 교체한다.
     */
    @Volatile
    private var dynamicSpecs: Map<Market, MarketSpec>? = null

    /** picks.json 피드로 시장별 추천 종목·기준일을 통째로 교체한다. null 이면 내장 데이터로 되돌린다. */
    fun applyFeed(feed: PicksFeed?, fetchedAtMillis: Long) {
        if (feed == null) {
            dynamicSpecs = null
            return
        }
        val out = LinkedHashMap<Market, MarketSpec>()
        for ((market, fm) in feed.markets) {
            val base = MARKETS.getValue(market)
            val snapshots = buildSnapshots(market, fm, feed.historyFor(market))
            // 기본 스냅샷 = 이 시장의 현재 추천(markets)과 같은 회차. 히스토리에 현재 기준일보다
            // 더 새로운 날짜의 회차가 남아 있는 날(스캔이 직전 확정 거래일로 되돌아간 경우)에도
            // spec.picks·asOfDate 와 기본 스냅샷이 어긋나지 않게 한다.
            val latest = snapshots.firstOrNull { it.recDate == fm.asOfDate && it.stocks == fm.picks }
                ?: snapshots.last()
            out[market] = base.copy(
                asOfDate = fm.asOfDate,
                retrievedDate = dateKst(feed.generatedAtMillis),
                candidatesCount = fm.candidatesCount ?: base.candidatesCount,
                perfectCount = fm.picks.count { it.match == MatchLevel.PERFECT },
                nearCount = fm.picks.count { it.match == MatchLevel.NEAR },
                picks = fm.picks,
                snapshot = latest,
                snapshots = snapshots,
                // 내장 "2026-12-24 종가 기준 검증 완료" 배지는 동적 데이터에 붙이지 않는다
                verifiedNoteRes = null,
                stale = fm.stale,
                staleReason = fm.lastError,
                scanNote = fm.note,
                feedGeneratedAtMillis = feed.generatedAtMillis,
                feedFetchedAtMillis = fetchedAtMillis,
                asOfBasis = fm.asOfBasis,
            )
        }
        dynamicSpecs = out
    }

    /**
     * 시장 1개의 모든 회차 스냅샷(오래된 회차 → 최신 회차).
     *
     * - history 회차를 스캐너와 같은 순서(기준일 → 내장 → updatedAt → id)로 정렬해 회차 번호를 매기고,
     *   각 회차의 track(일별 종가·고가·저가)을 BASE 다음의 CLOSE 일들로 붙인다.
     * - markets 의 최신 추천도 마지막 회차로 포함한다. history 에 같은 회차가 있으면 track 을 합치고,
     *   최신 추천의 종목 정보(선정 사유 등)를 쓴다.
     */
    private fun buildSnapshots(
        market: Market,
        fm: FeedMarket,
        rounds: List<FeedHistoryRound>,
    ): List<BacktestSnapshot> {
        val sorted = rounds.sortedWith(
            compareBy<FeedHistoryRound>(
                { it.asOfDate },
                { if (it.source == "builtin") 0 else 1 },
                { it.updatedAt ?: "" },
                { it.id },
            )
        )
        // 스캐너가 매긴 회차 번호가 정렬 순서와 1..n 으로 맞으면 그대로 쓰고, 아니면 순서대로 다시 매긴다.
        val sequential = sorted.indices.all { sorted[it].round == it + 1 }
        val latestId = "scan-${market.id}-${fm.asOfDate}"
        val matchedIdx = sorted.indexOfFirst { it.id == latestId }.let { idx ->
            if (idx >= 0) idx else sorted.indexOfFirst { it.asOfDate == fm.asOfDate && it.source != "builtin" }
        }
        val out = ArrayList<BacktestSnapshot>()
        for ((i, h) in sorted.withIndex()) {
            val round = if (sequential) (h.round ?: (i + 1)) else (i + 1)
            if (i == matchedIdx) {
                out += BacktestSnapshot(
                    id = latestId,
                    market = market,
                    round = round,
                    recDate = fm.asOfDate,
                    recNoteRes = R.string.rec_note_close,
                    holidayNoteRes = null,
                    stocks = fm.picks,
                    days = snapshotDays(fm.asOfDate, fm.picks, h.picks, h.track),
                )
            } else {
                out += BacktestSnapshot(
                    id = h.id,
                    market = market,
                    round = round,
                    recDate = h.asOfDate,
                    recNoteRes = R.string.rec_note_close,
                    holidayNoteRes = null,
                    stocks = h.picks,
                    days = snapshotDays(h.asOfDate, h.picks, h.picks, h.track),
                )
            }
        }
        if (matchedIdx < 0) {
            val nextRound = (out.maxOfOrNull { it.round } ?: 0) + 1
            out += BacktestSnapshot(
                id = latestId,
                market = market,
                round = nextRound,
                recDate = fm.asOfDate,
                recNoteRes = R.string.rec_note_close,
                holidayNoteRes = null,
                stocks = fm.picks,
                days = snapshotDays(fm.asOfDate, fm.picks, fm.picks, emptyList()),
            )
        }
        return out.sortedBy { it.round }.distinctBy { it.id }
    }

    /** 추천일 BASE 행 + track 일별 CLOSE 행(날짜 오름차순, 중복 날짜 제거). track 배열은 trackStocks 순서와 같다. */
    private fun snapshotDays(
        recDate: String,
        stocks: List<StockPick>,
        trackStocks: List<StockPick>,
        track: List<FeedTrackDay>,
    ): List<BacktestDay> {
        val days = ArrayList<BacktestDay>()
        days += BacktestDay(
            date = recDate,
            tag = DayTag.BASE,
            noteRes = R.string.note_basis_close,
            prices = stocks.associate { it.code to it.entry },
        )
        val seen = HashSet<String>().apply { add(recDate) }
        for (t in track.sortedBy { it.date }) {
            if (t.date <= recDate || !seen.add(t.date)) continue
            val rawClose = LinkedHashMap<String, Double>()
            val rawHigh = LinkedHashMap<String, Double>()
            val rawLow = LinkedHashMap<String, Double>()
            for (j in trackStocks.indices) {
                val code = trackStocks[j].code
                val c = t.close.getOrNull(j) ?: continue
                if (c <= 0.0) continue
                rawClose[code] = c
                rawHigh[code] = t.high.getOrNull(j)?.takeIf { it > 0.0 } ?: c
                rawLow[code] = t.low.getOrNull(j)?.takeIf { it > 0.0 } ?: c
            }
            if (stocks.any { !rawClose.containsKey(it.code) }) continue
            days += BacktestDay(
                date = t.date,
                tag = DayTag.CLOSE,
                noteRes = null,
                prices = stocks.associate { it.code to rawClose.getValue(it.code) },
                high = stocks.associate { it.code to rawHigh.getValue(it.code) },
                low = stocks.associate { it.code to rawLow.getValue(it.code) },
            )
        }
        return days
    }

    /**
     * `↻ 갱신` 이 이 시장에서 시세를 조회해야 할 종목 — 최신 추천뿐 아니라 모든 과거 회차 종목까지
     * 코드 기준 중복 없이 모은다. 피드가 있으면 새 피드(적용 예정) 기준, 없으면 현재 스펙 기준.
     */
    fun quotePicksFor(market: Market, feed: PicksFeed?): List<StockPick> {
        if (feed != null && feed.markets.containsKey(market)) return feed.picksForQuotes(market)
        val out = LinkedHashMap<String, StockPick>()
        for (s in spec(market).snapshots) {
            for (p in s.stocks) out.putIfAbsent(p.code, p)
        }
        return out.values.toList()
    }

    /** 시장의 화면용 스펙 — picks.json 교체본이 있으면 그것을, 없으면 내장 데이터를 돌려준다. */
    fun spec(market: Market): MarketSpec = dynamicSpecs?.get(market) ?: MARKETS.getValue(market)

    /** 내장(검증) 원본 스펙. */
    fun builtInSpec(market: Market): MarketSpec = MARKETS.getValue(market)

    /** 추천 목록이 바뀌었는지 비교하기 위한 서명. */
    fun picksSignature(spec: MarketSpec): String =
        spec.asOfDate + "|" + spec.picks.joinToString(";") {
            "${it.code}:${it.entry}:${it.stop}:${it.target}:${it.match}:${it.volRatio}"
        }

    private fun dateKst(epochMillis: Long): String {
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        fmt.timeZone = java.util.TimeZone.getTimeZone("Asia/Seoul")
        return fmt.format(java.util.Date(epochMillis))
    }

    // ───────────── 한국 (KRX) — 2026-12-24 종가 검증 완료 + 2026-12-28 장중(13:19) 가격 ─────────────
    val KR_PICKS = listOf(
        StockPick(
            code = "018260", name = "삼성에스디에스", entry = 305500.0, stop = 267000.0, target = 421000.0,
            changePct = 5.53, volRatio = 1.22, match = MatchLevel.PERFECT, ma5 = 298000.0,
        ),
        StockPick(
            code = "086280", name = "현대글로비스", entry = 234500.0, stop = 207500.0, target = 315500.0,
            changePct = 1.96, volRatio = 1.87, match = MatchLevel.NEAR, ma5 = 224000.0,
        ),
        StockPick(
            code = "218410", name = "RFHIC", entry = 89900.0, stop = 79500.0, target = 121100.0,
            changePct = 4.29, volRatio = 0.62, match = MatchLevel.NEAR, weakVolume = true, ma5 = 85600.0,
        ),
    )

    private val KR_SNAPSHOT = BacktestSnapshot(
        id = "r1-KR-2026-12-24",
        market = Market.KR,
        round = 1,
        recDate = "2026-12-24",
        recNoteRes = R.string.rec_note_close,
        holidayNoteRes = R.string.holiday_kr,
        stocks = KR_PICKS,
        days = listOf(
            BacktestDay(
                date = "2026-12-24", tag = DayTag.BASE, noteRes = R.string.note_basis_close,
                prices = mapOf("018260" to 305500.0, "086280" to 234500.0, "218410" to 89900.0),
            ),
            BacktestDay(
                date = "2026-12-28", tag = DayTag.LIVE, noteRes = R.string.note_intraday_1319,
                prices = mapOf("018260" to 302500.0, "086280" to 222500.0, "218410" to 94400.0),
                high = mapOf("018260" to 311000.0, "086280" to 234500.0, "218410" to 94700.0),
                low = mapOf("018260" to 299500.0, "086280" to 222000.0, "218410" to 86800.0),
            ),
        ),
    )

    // ───────────── 일본 (TSE) — 2026-12-28 종가 (Yahoo Finance chart API) ─────────────
    val JP_PICKS = listOf(
        StockPick(
            code = "5108", name = "ブリヂストン", entry = 4424.0, stop = 4246.0, target = 4958.0,
            changePct = 0.36, volRatio = 0.37, match = MatchLevel.NEAR, weakVolume = true, ma5 = 4396.4,
        ),
        StockPick(
            code = "4568", name = "第一三共", entry = 3043.0, stop = 2828.0, target = 3688.0,
            changePct = 0.60, volRatio = 0.25, match = MatchLevel.NEAR, weakVolume = true, ma5 = 3027.6,
        ),
        StockPick(
            code = "7267", name = "本田技研工業", entry = 1883.5, stop = 1765.0, target = 2239.0,
            changePct = 0.72, volRatio = 0.34, match = MatchLevel.NEAR, weakVolume = true, ma5 = 1880.14,
        ),
    )

    // ───────────── 미국 (US) — 2026-12-24 종가 (성탄절 휴장 전 마지막 거래일) ─────────────
    val US_PICKS = listOf(
        StockPick(
            code = "RTX", name = "RTX Corporation", entry = 211.38, stop = 194.32, target = 262.56,
            changePct = 0.95, volRatio = 0.42, match = MatchLevel.NEAR, weakVolume = true, ma5 = 206.94,
        ),
        StockPick(
            code = "MA", name = "Mastercard", entry = 685.49, stop = 631.25, target = 848.21,
            changePct = 1.80, volRatio = 0.32, match = MatchLevel.NEAR, weakVolume = true, ma5 = 668.51,
        ),
        StockPick(
            code = "GE", name = "GE Aerospace", entry = 360.12, stop = 320.08, target = 480.24,
            changePct = 1.14, volRatio = 0.36, match = MatchLevel.NEAR, weakVolume = true, ma5 = 350.55,
        ),
    )

    // ───────────── 대만 (TWSE) — 2026-12-28 종가 ─────────────
    val TW_PICKS = listOf(
        StockPick(
            code = "2207", name = "和泰車", entry = 568.0, stop = 542.0, target = 646.0,
            changePct = 0.89, volRatio = 0.56, match = MatchLevel.NEAR, weakVolume = true, ma5 = 565.4,
        ),
        StockPick(
            code = "5522", name = "遠雄", entry = 66.5, stop = 59.6, target = 87.2,
            changePct = 1.53, volRatio = 1.01, match = MatchLevel.NEAR, below75 = true, ma5 = 65.46,
        ),
    )

    // ───────────── 브라질 (B3) — 2026-12-23 종가 ─────────────
    val BR_PICKS = listOf(
        StockPick(
            code = "VIVT3", name = "Telefônica Brasil", entry = 36.10, stop = 34.17, target = 41.89,
            changePct = 0.59, volRatio = 0.34, match = MatchLevel.NEAR, weakVolume = true, ma5 = 35.69,
        ),
    )

    // ───────────── 독일 (Xetra) — 2026-12-23 종가 ─────────────
    val DE_PICKS = listOf(
        StockPick(
            code = "SHL", name = "Siemens Healthineers", entry = 46.03, stop = 42.73, target = 55.93,
            changePct = 1.66, volRatio = 1.23, match = MatchLevel.PERFECT, ma5 = 44.95,
        ),
        StockPick(
            code = "AIR", name = "Airbus", entry = 210.40, stop = 193.10, target = 262.30,
            changePct = 1.42, volRatio = 1.74, match = MatchLevel.NEAR, below75 = true, ma5 = 204.27,
        ),
        StockPick(
            code = "DTE", name = "Deutsche Telekom", entry = 29.17, stop = 26.70, target = 36.58,
            changePct = 1.04, volRatio = 0.74, match = MatchLevel.NEAR, weakVolume = true, ma5 = 28.36,
        ),
    )

    // ───────────── 프랑스 (Euronext Paris) — 2026-12-24 종가 ─────────────
    val FR_PICKS = listOf(
        StockPick(
            code = "CAP", name = "Capgemini", entry = 129.75, stop = 119.05, target = 161.85,
            changePct = 0.62, volRatio = 0.16, match = MatchLevel.NEAR, weakVolume = true, ma5 = 128.34,
        ),
        StockPick(
            code = "CS", name = "AXA", entry = 48.73, stop = 45.61, target = 58.09,
            changePct = 0.47, volRatio = 0.12, match = MatchLevel.NEAR, weakVolume = true, ma5 = 47.90,
        ),
        StockPick(
            code = "ENGI", name = "Engie", entry = 26.61, stop = 25.66, target = 29.46,
            changePct = 0.26, volRatio = 0.11, match = MatchLevel.NEAR, weakVolume = true, ma5 = 26.25,
        ),
    )

    // ───────────── 스페인 (BME) — 2026-12-24 종가 ─────────────
    val ES_PICKS = listOf(
        StockPick(
            code = "GEST", name = "Gestamp Automoción", entry = 3.30, stop = 3.035, target = 4.095,
            changePct = 1.38, volRatio = 0.99, match = MatchLevel.PERFECT, ma5 = 3.21,
        ),
        StockPick(
            code = "ROVI", name = "Laboratorios Rovi", entry = 69.35, stop = 63.50, target = 86.90,
            changePct = 0.58, volRatio = 0.57, match = MatchLevel.NEAR, weakVolume = true, ma5 = 68.52,
        ),
        StockPick(
            code = "CIE", name = "CIE Automotive", entry = 30.75, stop = 28.20, target = 38.40,
            changePct = 2.16, volRatio = 0.44, match = MatchLevel.NEAR, weakVolume = true, ma5 = 29.76,
        ),
    )

    // ───────────── 인도네시아 (IDX) — 2026-12-28 종가 ─────────────
    val ID_PICKS = listOf(
        StockPick(
            code = "PWON", name = "Pakuwon Jati", entry = 318.0, stop = 296.0, target = 384.0,
            changePct = 1.92, volRatio = 0.66, match = MatchLevel.NEAR, weakVolume = true, ma5 = 315.2,
        ),
        StockPick(
            code = "KKGI", name = "Resource Alam Indonesia", entry = 344.0, stop = 310.0, target = 446.0,
            changePct = 1.18, volRatio = 0.51, match = MatchLevel.NEAR, weakVolume = true, ma5 = 342.0,
        ),
        StockPick(
            code = "ASII", name = "Astra International", entry = 5650.0, stop = 5450.0, target = 6250.0,
            changePct = 0.00, volRatio = 0.11, match = MatchLevel.NEAR, weakVolume = true, notConfirmed = true,
            ma5 = 5630.0,
        ),
    )

    // ───────────── 베트남 (HOSE) — 2026-12-28 종가 ─────────────
    val VN_PICKS = listOf(
        StockPick(
            code = "VJC", name = "Vietjet Aviation", entry = 141000.0, stop = 131900.0, target = 168300.0,
            changePct = 1.08, volRatio = 0.60, match = MatchLevel.NEAR, weakVolume = true, ma5 = 138400.0,
        ),
        StockPick(
            code = "PET", name = "PetroVietnam General Services", entry = 54400.0, stop = 50000.0, target = 67600.0,
            changePct = 4.02, volRatio = 0.51, match = MatchLevel.NEAR, weakVolume = true, ma5 = 52440.0,
        ),
    )

    val MARKETS: Map<Market, MarketSpec> = listOf(
        MarketSpec(
            market = Market.KR, nameRes = R.string.market_kr, siteNameRes = R.string.site_naver,
            asOfDate = "2026-12-24", retrievedDate = "2026-12-28",
            unitRes = R.string.unit_kr, prefixUnit = false, decimals = 0, trimZeros = false,
            defaultPrincipal = 10_000_000.0, candidatesCount = 67, perfectCount = 1, nearCount = 2,
            picks = KR_PICKS, snapshot = KR_SNAPSHOT, searchExample = "018260",
            verifiedNoteRes = R.string.market_verified_kr,
        ),
        MarketSpec(
            market = Market.JP, nameRes = R.string.market_jp, siteNameRes = R.string.site_yahoo_jp,
            asOfDate = "2026-12-28", retrievedDate = "2026-12-28",
            unitRes = R.string.unit_jp, prefixUnit = false, decimals = 1, trimZeros = true,
            defaultPrincipal = 1_000_000.0, candidatesCount = 71, perfectCount = 0, nearCount = 3,
            picks = JP_PICKS,
            snapshot = snapshotFor(Market.JP, "r1-JP-2026-12-28", "2026-12-28", JP_PICKS),
            searchExample = "7203",
        ),
        MarketSpec(
            market = Market.US, nameRes = R.string.market_us, siteNameRes = R.string.site_yahoo_us,
            asOfDate = "2026-12-24", retrievedDate = "2026-12-28",
            unitRes = R.string.unit_us, prefixUnit = true, decimals = 2, trimZeros = false,
            defaultPrincipal = 10_000.0, candidatesCount = 91, perfectCount = 0, nearCount = 3,
            picks = US_PICKS,
            snapshot = snapshotFor(Market.US, "r1-US-2026-12-24", "2026-12-24", US_PICKS),
            searchExample = "AAPL",
        ),
        MarketSpec(
            market = Market.TW, nameRes = R.string.market_tw, siteNameRes = R.string.site_yahoo_tw,
            asOfDate = "2026-12-28", retrievedDate = "2026-12-28",
            unitRes = R.string.unit_tw, prefixUnit = true, decimals = 1, trimZeros = true,
            defaultPrincipal = 1_000_000.0, candidatesCount = 155, perfectCount = 0, nearCount = 2,
            picks = TW_PICKS,
            snapshot = snapshotFor(Market.TW, "r1-TW-2026-12-28", "2026-12-28", TW_PICKS),
            searchExample = "2330",
        ),
        MarketSpec(
            market = Market.BR, nameRes = R.string.market_br, siteNameRes = R.string.site_yahoo_br,
            asOfDate = "2026-12-23", retrievedDate = "2026-12-28",
            unitRes = R.string.unit_br, prefixUnit = true, decimals = 2, trimZeros = false,
            defaultPrincipal = 50_000.0, candidatesCount = 116, perfectCount = 0, nearCount = 1,
            picks = BR_PICKS,
            snapshot = snapshotFor(Market.BR, "r1-BR-2026-12-23", "2026-12-23", BR_PICKS),
            searchExample = "PETR4",
        ),
        MarketSpec(
            market = Market.DE, nameRes = R.string.market_de, siteNameRes = R.string.site_yahoo_de,
            asOfDate = "2026-12-23", retrievedDate = "2026-12-28",
            unitRes = R.string.unit_de, prefixUnit = false, decimals = 2, trimZeros = false,
            defaultPrincipal = 10_000.0, candidatesCount = 56, perfectCount = 1, nearCount = 2,
            picks = DE_PICKS,
            snapshot = snapshotFor(Market.DE, "r1-DE-2026-12-23", "2026-12-23", DE_PICKS),
            searchExample = "SAP",
        ),
        MarketSpec(
            market = Market.FR, nameRes = R.string.market_fr, siteNameRes = R.string.site_yahoo_fr,
            asOfDate = "2026-12-24", retrievedDate = "2026-12-28",
            unitRes = R.string.unit_fr, prefixUnit = false, decimals = 2, trimZeros = false,
            defaultPrincipal = 10_000.0, candidatesCount = 47, perfectCount = 0, nearCount = 3,
            picks = FR_PICKS,
            snapshot = snapshotFor(Market.FR, "r1-FR-2026-12-24", "2026-12-24", FR_PICKS),
            searchExample = "MC",
        ),
        MarketSpec(
            market = Market.ES, nameRes = R.string.market_es, siteNameRes = R.string.site_yahoo_es,
            asOfDate = "2026-12-24", retrievedDate = "2026-12-28",
            unitRes = R.string.unit_es, prefixUnit = false, decimals = 2, trimZeros = false,
            defaultPrincipal = 10_000.0, candidatesCount = 42, perfectCount = 1, nearCount = 2,
            picks = ES_PICKS,
            snapshot = snapshotFor(Market.ES, "r1-ES-2026-12-24", "2026-12-24", ES_PICKS),
            searchExample = "SAN",
        ),
        MarketSpec(
            market = Market.ID, nameRes = R.string.market_id, siteNameRes = R.string.site_yahoo_id,
            asOfDate = "2026-12-28", retrievedDate = "2026-12-28",
            unitRes = R.string.unit_id, prefixUnit = true, decimals = 0, trimZeros = false,
            defaultPrincipal = 100_000_000.0, candidatesCount = 129, perfectCount = 0, nearCount = 3,
            picks = ID_PICKS,
            snapshot = snapshotFor(Market.ID, "r1-ID-2026-12-28", "2026-12-28", ID_PICKS),
            searchExample = "BBCA",
        ),
        MarketSpec(
            market = Market.VN, nameRes = R.string.market_vn, siteNameRes = R.string.site_tradingview,
            asOfDate = "2026-12-28", retrievedDate = "2026-12-28",
            unitRes = R.string.unit_vn, prefixUnit = false, decimals = 0, trimZeros = false,
            defaultPrincipal = 100_000_000.0, candidatesCount = 137, perfectCount = 0, nearCount = 2,
            picks = VN_PICKS,
            snapshot = snapshotFor(Market.VN, "r1-VN-2026-12-28", "2026-12-28", VN_PICKS),
            searchExample = "VNM",
        ),
    ).associateBy { it.market }

    val CHECKLIST_RES = listOf(
        R.string.check_1, R.string.check_2, R.string.check_3, R.string.check_4,
        R.string.check_5, R.string.check_6, R.string.check_7,
    )

    data class RuleItem(val titleRes: Int, val bodies: List<Int>)

    val RULES_A = listOf(
        RuleItem(R.string.rule_a1_title, listOf(R.string.rule_a1_body)),
        RuleItem(R.string.rule_a2_title, listOf(R.string.rule_a2_body)),
        RuleItem(R.string.rule_a3_title, listOf(R.string.rule_a3_body)),
        RuleItem(R.string.rule_a4_title, listOf(R.string.rule_a4_body)),
        RuleItem(R.string.rule_a5_title, listOf(R.string.rule_a5_b1, R.string.rule_a5_b2)),
        RuleItem(R.string.rule_a6_title, listOf(R.string.rule_a6_b1, R.string.rule_a6_b2, R.string.rule_a6_b3)),
        RuleItem(R.string.rule_a7_title, listOf(R.string.rule_a7_body, R.string.rule_a7_example)),
    )

    val RULES_B = listOf(
        RuleItem(R.string.rule_b1_title, listOf(R.string.rule_b1_body)),
        RuleItem(R.string.rule_b2_title, listOf(R.string.rule_b2_body)),
        RuleItem(R.string.rule_b3_title, listOf(R.string.rule_b3_body)),
        RuleItem(R.string.rule_b4_title, listOf(R.string.rule_b4_body)),
        RuleItem(R.string.rule_b5_title, listOf(R.string.rule_b5_body)),
        RuleItem(R.string.rule_b6_title, listOf(R.string.rule_b6_body)),
        RuleItem(R.string.rule_b7_title, listOf(R.string.rule_b7_body)),
    )

    data class SourceItem(val nameRes: Int, val metaRes: Int, val url: String)

    val SOURCES = listOf(
        SourceItem(R.string.source_1_name, R.string.source_1_meta, "https://youtu.be/SFOLFjJtCnE"),
        SourceItem(R.string.source_2_name, R.string.source_2_meta, "https://www.youtube.com/watch?v=bMhE5sJaW4Y"),
        SourceItem(R.string.source_3_name, R.string.source_3_meta, "https://www.sc.mufg.jp/learn/article/221123.html"),
    )
}
