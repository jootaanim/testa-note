#!/usr/bin/env python3
"""테스타 투자노트 스캐너 — 누적 히스토리(history)·일별 종가 추적(track) 단위 테스트.

실행: python3 -m unittest tools/test_scan.py   (저장소 루트에서)
"""
from __future__ import annotations

import datetime as dt
import importlib.util
import json
import tempfile
import unittest
from pathlib import Path
from unittest import mock

ROOT = Path(__file__).resolve().parent.parent
_spec = importlib.util.spec_from_file_location("testa_scan", ROOT / "tools" / "scan.py")
scan = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(scan)


def mkpick(ticker, price=100.0, stop=90.0, target=130.0, **kw):
    p = {"ticker": ticker, "name": "종목" + ticker, "price": price, "changePct": 1.0,
         "volRatio": 1.2, "match": "NEAR", "ma5": price * 0.98,
         "stopPrice": stop, "targetPrice": target, "weakVolume": False,
         "below75": False, "notConfirmed": False, "reason": "사유"}
    p.update(kw)
    return p


def mkmarket(as_of, picks, **kw):
    e = {"asOfDate": as_of, "status": "ok", "stale": False, "lastError": None,
         "note": "테스트 메모", "candidatesCount": 10, "analyzedCount": 10,
         "qualifiedCount": len(picks), "updatedAt": as_of + "T15:58:46+09:00",
         "picks": picks}
    e.update(kw)
    return e


def mkchart(closes, start="2026-12-20", session="closed", local_today=None):
    """closes: {date: (close, high, low)} → decode_chart 형태의 chart dict."""
    bars = []
    for date in sorted(closes):
        c, h, lo = closes[date]
        bars.append({"date": date, "open": c, "high": h, "low": lo, "close": c, "volume": 100.0})
    return {"symbol": "X", "name": "X", "currency": "KRW", "gmtoffset": 32400, "bars": bars,
            "session": session, "localToday": local_today}


def business_days_ending(last_date: str, n: int):
    out = []
    d = dt.date.fromisoformat(last_date)
    while len(out) < n:
        if d.weekday() < 5:
            out.append(d)
        d -= dt.timedelta(days=1)
    out.reverse()
    return out


def rising_chart(last_date: str, session="closed", local_today=None, n=90):
    """5>25>75 정배열·우상향·5일선 위를 만족하는 결정론적 상승 시계열."""
    dates = business_days_ending(last_date, n)
    bars = []
    for i, d in enumerate(dates):
        c = 100.0 + i
        bars.append({"date": d.isoformat(), "open": c - 0.5, "high": c + 1.0, "low": c - 1.5,
                     "close": c, "volume": 100.0 + (i % 5)})
    return {"symbol": "X", "name": "X", "currency": "KRW", "gmtoffset": 32400, "bars": bars,
            "session": session, "localToday": local_today}


def yahoo_payload(last_date: str, n: int, gmtoffset=32400, start_h=9, end_h=15, end_m=30, session_date=None):
    """decode_chart 단위 테스트용 Yahoo chart v8 응답(일봉 n개, 마지막 날짜 last_date).

    session_date: meta.currentTradingPeriod.regular 가 가리키는 거래일(기본: last_date).
    """
    dates = business_days_ending(last_date, n)

    def epoch(d, h, m):
        local = dt.datetime(d.year, d.month, d.day, h, m, tzinfo=dt.timezone.utc)
        return int((local - dt.timedelta(seconds=gmtoffset)).timestamp())

    ts, closes, opens, highs, lows, vols = [], [], [], [], [], []
    for i, d in enumerate(dates):
        c = 100.0 + i
        ts.append(epoch(d, start_h, 0))
        closes.append(c)
        opens.append(c - 0.5)
        highs.append(c + 1.0)
        lows.append(c - 1.5)
        vols.append(1000 + i)
    last = dates[-1]
    sd = dt.date.fromisoformat(session_date) if session_date else last
    return {
        "chart": {"result": [{
            "meta": {
                "currency": "KRW", "symbol": "X.KS", "instrumentType": "EQUITY", "gmtoffset": gmtoffset,
                "regularMarketPrice": closes[-1], "regularMarketTime": ts[-1],
                "currentTradingPeriod": {"regular": {
                    "start": epoch(sd, start_h, 0), "end": epoch(sd, end_h, end_m), "gmtoffset": gmtoffset,
                }},
            },
            "timestamp": ts,
            "indicators": {"quote": [{"open": opens, "high": highs, "low": lows, "close": closes, "volume": vols}]},
        }], "error": None},
    }


class CloseBasisUnitTest(unittest.TestCase):
    """장마감 직후 당일 종가 기준 / 장중·개장 전 직전 확정 종가 기준 / 혼합 시장."""

    def _decode(self, now_local: dt.datetime, last_bar="2026-12-31", session_date=None):
        kst = dt.timezone(dt.timedelta(hours=9))
        now = now_local.replace(tzinfo=kst).astimezone(dt.timezone.utc)
        payload = yahoo_payload(last_bar, 85, session_date=session_date)
        return scan.decode_chart(payload, now)

    def test_after_close_includes_same_day_close_bar(self):
        chart = self._decode(dt.datetime(2026, 12, 31, 16, 0))
        self.assertEqual(chart["session"], "closed")
        self.assertEqual(chart["localToday"], "2026-12-31")
        self.assertEqual(chart["bars"][-1]["date"], "2026-12-31")  # 당일 종가 봉 포함
        self.assertEqual(chart["bars"][-1]["close"], 100.0 + 84)

    def test_during_session_excludes_partial_bar_and_marks_open(self):
        chart = self._decode(dt.datetime(2026, 12, 31, 11, 0))
        self.assertEqual(chart["session"], "open")
        self.assertEqual(chart["bars"][-1]["date"], "2026-12-30")  # 오늘 미완성 봉 제외 → 직전 확정 종가
        self.assertEqual(chart["localToday"], "2026-12-31")

    def test_pre_open_uses_previous_confirmed_close(self):
        # 개장 전(08:30)에는 오늘 봉이 아직 없으므로 마지막 봉이 직전 거래일(12-30) 종가
        chart = self._decode(dt.datetime(2026, 12, 31, 8, 30), last_bar="2026-12-30", session_date="2026-12-31")
        self.assertEqual(chart["session"], "pre")
        self.assertEqual(chart["localToday"], "2026-12-31")
        self.assertEqual(chart["bars"][-1]["date"], "2026-12-30")
        # 개장 전인데 실수로 오늘 봉이 응답에 있어도 미확정 봉은 잘라내 직전 확정 종가만 남긴다
        chart2 = self._decode(dt.datetime(2026, 12, 31, 8, 30), session_date="2026-12-31")
        self.assertEqual(chart2["session"], "pre")
        self.assertEqual(chart2["bars"][-1]["date"], "2026-12-30")


class ScanMarketBasisTest(unittest.TestCase):
    """scan_market 이 시장별 asOfDate·asOfBasis·session 을 정확히 남기는지."""

    def _args(self, lag_retry_delay=0.0):
        return mock.Mock(workers=1, delay=0.0, timeout=1.0, retries=0, lag_retry_delay=lag_retry_delay)

    def _run(self, charts, now_local=dt.datetime(2026, 12, 31, 16, 0), args=None):
        kst = dt.timezone(dt.timedelta(hours=9))
        now = now_local.replace(tzinfo=kst).astimezone(dt.timezone.utc)
        candidates = [{"code": c, "name": "종목" + c} for c in charts]
        counter = {"n": 0}

        def fake_fetch(market, code, a, idx, n):
            ch = charts[code]
            if callable(ch):
                counter["n"] += 1
                ch = ch(counter["n"])
            return ("ok", ch, scan.analyze(ch))

        with mock.patch.object(scan, "fetch_symbol", side_effect=fake_fetch):
            return scan.scan_market("KR", candidates, args or self._args(), now)

    def test_closed_market_with_today_bar_uses_today_close(self):
        result = self._run({c: rising_chart("2026-12-31", session="closed", local_today="2026-12-31")
                            for c in ("A", "B", "C")})
        self.assertTrue(result["ok"])
        e = result["entry"]
        self.assertEqual(e["asOfDate"], "2026-12-31")
        self.assertEqual(e["asOfBasis"], "today_close")
        self.assertEqual(e["session"], "closed")
        self.assertEqual(e["analyzedCount"], 3)
        self.assertTrue(all(p["price"] == 189.0 for p in e["picks"]))
        self.assertIn("당일 종가 반영", e["note"])

    def test_open_market_uses_previous_confirmed_close(self):
        result = self._run({c: rising_chart("2026-12-30", session="open", local_today="2026-12-31")
                            for c in ("A", "B", "C")},
                           now_local=dt.datetime(2026, 12, 31, 11, 0))
        e = result["entry"]
        self.assertEqual(e["asOfDate"], "2026-12-30")
        self.assertEqual(e["asOfBasis"], "prev_close")
        self.assertEqual(e["session"], "open")
        self.assertIn("직전 확정 종가 기준", e["note"])

    def test_partial_today_bars_retry_lagging_symbols_then_succeed(self):
        # 첫 조회 때 A 만 오늘 봉, B·C 는 어제 봉(logging) → 재조회에서 오늘 봉으로 갱신된다
        calls = {}

        def chart(code):
            def pick(n):
                calls[code] = calls.get(code, 0) + 1
                if code != "A" and calls[code] == 1:
                    return rising_chart("2026-12-30", session="closed", local_today="2026-12-31")
                return rising_chart("2026-12-31", session="closed", local_today="2026-12-31")
            return pick

        result = self._run({c: chart(c) for c in ("A", "B", "C")}, args=self._args(lag_retry_delay=0.01))
        e = result["entry"]
        self.assertEqual(e["asOfDate"], "2026-12-31")
        self.assertEqual(e["asOfBasis"], "today_close")
        self.assertEqual(e["analyzedCount"], 3)
        self.assertEqual(calls, {"A": 1, "B": 2, "C": 2})

    def test_majority_lagging_falls_back_to_previous_confirmed_date(self):
        # 재시도(0초)에도 A 만 오늘 봉 → 과반이 아니므로 오늘 봉을 버리고 어제 기준으로 선정
        charts = {
            "A": rising_chart("2026-12-31", session="closed", local_today="2026-12-31"),
            "B": rising_chart("2026-12-30", session="closed", local_today="2026-12-31"),
            "C": rising_chart("2026-12-30", session="closed", local_today="2026-12-31"),
        }
        result = self._run(charts, args=self._args(lag_retry_delay=0.0))
        e = result["entry"]
        self.assertEqual(e["asOfDate"], "2026-12-30")
        self.assertEqual(e["asOfBasis"], "prev_close")
        self.assertEqual(e["analyzedCount"], 2)
        self.assertEqual([p["ticker"] for p in e["picks"]], ["B", "C"])


class HistoryUnitTest(unittest.TestCase):
    def test_compact_pick_drops_invalid_and_extra_fields(self):
        good = scan.compact_history_pick(mkpick("A", 100.0, 90.0, 130.0))
        self.assertEqual(good["ticker"], "A")
        self.assertEqual(good["stopPrice"], 90.0)
        self.assertNotIn("reason", good)
        self.assertNotIn("weakVolume", good)
        self.assertIsNone(scan.compact_history_pick(mkpick("B", 100.0, 100.0, 130.0)))  # stop >= price
        self.assertIsNone(scan.compact_history_pick(mkpick("C", 100.0, 90.0, 100.0)))   # target <= price
        self.assertIsNone(scan.compact_history_pick({"ticker": "", "name": "x"}))
        self.assertIsNone(scan.compact_history_pick("not a dict"))

    def test_normalize_history_filters_broken_and_sorts_track(self):
        raw = [
            {"market": "KR", "asOfDate": "2026-12-29", "source": "scan", "picks": [mkpick("A")],
             "track": [{"date": "2026-12-30", "close": [101.0], "high": [102.0], "low": [100.0]},
                       {"date": "2026-12-29", "close": [100.0], "high": [101.0], "low": [99.0]},
                       {"date": "bad", "close": [1.0], "high": [1.0], "low": [1.0]},
                       {"date": "2026-12-31", "close": [1.0, 2.0], "high": [1.0], "low": [1.0]}]},
            {"market": "XX", "asOfDate": "2026-12-29", "picks": [mkpick("A")]},
            {"market": "KR", "asOfDate": "nope", "picks": [mkpick("A")]},
            {"market": "KR", "asOfDate": "2026-12-28", "picks": []},
            "broken",
        ]
        out = scan.normalize_history(raw)
        self.assertEqual(len(out), 1)
        self.assertEqual(out[0]["id"], "scan-KR-2026-12-29")
        self.assertEqual([d["date"] for d in out[0]["track"]], ["2026-12-29", "2026-12-30"])

    def test_seed_history_from_markets(self):
        prev = {"KR": mkmarket("2026-12-29", [mkpick("A")]), "JP": mkmarket("2026-12-29", []),
                "US": {"asOfDate": None, "picks": [mkpick("B")]}}
        seeded = scan.seed_history_from_markets(prev)
        self.assertEqual([h["market"] for h in seeded], ["KR"])
        self.assertEqual(seeded[0]["id"], "scan-KR-2026-12-29")
        self.assertEqual(seeded[0]["track"], [])
        self.assertEqual(seeded[0]["picks"][0]["ticker"], "A")

    def test_upsert_adds_updates_and_never_touches_builtin(self):
        history = [{"id": "r1-KR-2026-12-29", "market": "KR", "asOfDate": "2026-12-29",
                    "source": "builtin", "note": "", "updatedAt": "", "candidatesCount": None,
                    "qualifiedCount": None, "picks": [scan.compact_history_pick(mkpick("OLD"))], "track": []}]
        # 같은 (시장, 기준일)의 내장(r1) 회차는 스캔이 덮어쓰지 않고 새 스캔 회차가 추가된다
        self.assertTrue(scan.upsert_scan_history(history, "KR", mkmarket("2026-12-29", [mkpick("A")])))
        self.assertEqual(len(history), 2)
        self.assertEqual(history[0]["picks"][0]["ticker"], "OLD")
        self.assertEqual(history[1]["source"], "scan")

        # 같은 (시장, 기준일) 스캔 회차를 다시 스캔하면 종목만 갱신하고 track은 보존
        history[1]["track"] = [{"date": "2026-12-30", "close": [101.0], "high": [102.0], "low": [100.0]}]
        self.assertTrue(scan.upsert_scan_history(history, "KR", mkmarket("2026-12-29", [mkpick("B")])))
        self.assertEqual(len(history), 2)
        self.assertEqual(history[1]["picks"][0]["ticker"], "B")
        self.assertEqual(len(history[1]["track"]), 1)

        # 새 기준일은 새 회차로 추가
        scan.upsert_scan_history(history, "KR", mkmarket("2026-12-30", [mkpick("C")]))
        self.assertEqual(len(history), 3)

        # 조건 충족 종목이 0개면 회차를 만들지 않는다
        scan.upsert_scan_history(history, "JP", mkmarket("2026-12-30", []))
        self.assertEqual(len(history), 3)

    def test_prune_keeps_recent_rounds_per_market(self):
        history = []
        base = dt.date(2026, 11, 1)
        for i in range(scan.HISTORY_MAX_ROUNDS_PER_MARKET + 5):
            d = (base + dt.timedelta(days=i)).isoformat()
            history.append({"id": f"scan-KR-{d}", "market": "KR", "asOfDate": d, "source": "scan",
                            "updatedAt": "", "picks": [scan.compact_history_pick(mkpick("A"))], "track": []})
        history.append({"id": "scan-JP-2026-12-29", "market": "JP", "asOfDate": "2026-12-29",
                        "source": "scan", "updatedAt": "", "picks": [scan.compact_history_pick(mkpick("J"))],
                        "track": []})
        kept = scan.prune_history(history)
        kr = [h for h in kept if h["market"] == "KR"]
        self.assertEqual(len(kr), scan.HISTORY_MAX_ROUNDS_PER_MARKET)
        self.assertEqual(max(h["asOfDate"] for h in kr), (base + dt.timedelta(days=scan.HISTORY_MAX_ROUNDS_PER_MARKET + 4)).isoformat())
        self.assertEqual(min(h["asOfDate"] for h in kr), (base + dt.timedelta(days=5)).isoformat())
        self.assertEqual(len([h for h in kept if h["market"] == "JP"]), 1)

    def test_sort_history_numbers_rounds_and_orders_newest_first(self):
        history = [
            {"id": "scan-KR-2026-12-29", "market": "KR", "asOfDate": "2026-12-29", "source": "scan", "updatedAt": "b"},
            {"id": "r1-KR-2026-12-28", "market": "KR", "asOfDate": "2026-12-28", "source": "builtin", "updatedAt": ""},
            {"id": "scan-KR-2026-12-28", "market": "KR", "asOfDate": "2026-12-28", "source": "scan", "updatedAt": "a"},
            {"id": "scan-JP-2026-12-29", "market": "JP", "asOfDate": "2026-12-29", "source": "scan", "updatedAt": "c"},
        ]
        out = scan.sort_history(history)
        # 전체는 최신순(같은 날짜면 스캔이 내장보다 앞, 같은 조건이면 시장 순)
        self.assertEqual([h["id"] for h in out],
                         ["scan-KR-2026-12-29", "scan-JP-2026-12-29", "scan-KR-2026-12-28", "r1-KR-2026-12-28"])
        rounds = {h["id"]: h["round"] for h in out}
        self.assertEqual(rounds["r1-KR-2026-12-28"], 1)
        self.assertEqual(rounds["scan-KR-2026-12-28"], 2)
        self.assertEqual(rounds["scan-KR-2026-12-29"], 3)
        self.assertEqual(rounds["scan-JP-2026-12-29"], 1)


class TrackUnitTest(unittest.TestCase):
    def test_build_track_uses_dates_after_asof_and_keeps_prev_fallback(self):
        picks = [scan.compact_history_pick(mkpick("A")), scan.compact_history_pick(mkpick("B"))]
        charts = {
            "A": mkchart({"2026-12-24": (100.0, 101.0, 99.0), "2026-12-29": (103.0, 104.0, 102.0),
                          "2026-12-30": (105.0, 106.0, 104.0)}),
            "B": mkchart({"2026-12-24": (200.0, 201.0, 199.0), "2026-12-29": (198.0, 199.0, 197.0)}),
        }
        prev = [{"date": "2026-12-26", "close": [100.5, 201.5], "high": [101.0, 202.0], "low": [100.0, 200.0]}]
        track = scan.build_track(picks, "2026-12-24", charts, "KR", prev)
        # 12-24는 기준일이라 제외, 12-26은 이전 기록 보존, 12-29는 두 종목 모두 있는 날만, 12-30은 B가 없어 기록 안 함
        self.assertEqual([d["date"] for d in track], ["2026-12-26", "2026-12-29"])
        self.assertEqual(track[1]["close"], [103.0, 198.0])
        self.assertEqual(track[1]["high"], [104.0, 199.0])
        self.assertEqual(track[1]["low"], [102.0, 197.0])
        self.assertEqual(track[0]["close"], [100.5, 201.5])

    def test_build_track_returns_none_when_a_chart_is_missing(self):
        picks = [scan.compact_history_pick(mkpick("A")), scan.compact_history_pick(mkpick("B"))]
        self.assertIsNone(scan.build_track(picks, "2026-12-24", {"A": mkchart({})}, "KR", []))

    def test_build_track_caps_track_days(self):
        picks = [scan.compact_history_pick(mkpick("A"))]
        base = dt.date(2027, 1, 1)
        closes = {(base + dt.timedelta(days=i)).isoformat(): (100.0 + i, 101.0 + i, 99.0 + i)
                  for i in range(scan.HISTORY_MAX_TRACK_DAYS + 10)}
        track = scan.build_track(picks, "2026-12-31", {"A": mkchart(closes)}, "KR", [])
        self.assertEqual(len(track), scan.HISTORY_MAX_TRACK_DAYS)
        self.assertEqual(track[0]["date"], "2027-01-01")

    def test_build_track_rounds_to_market_decimals(self):
        picks = [scan.compact_history_pick(mkpick("A"))]
        charts = {"A": mkchart({"2026-12-29": (103.4567, 104.987, 102.111)})}
        track = scan.build_track(picks, "2026-12-24", charts, "JP", [])
        self.assertEqual(track[0]["close"], [103.5])
        self.assertEqual(track[0]["high"], [105.0])
        self.assertEqual(track[0]["low"], [102.1])

    def test_refresh_tracks_partial_failure_keeps_previous_track(self):
        prev = [{"date": "2026-12-29", "close": [101.0, 201.0], "high": [102.0, 202.0], "low": [100.0, 200.0]}]
        history = [
            {"id": "scan-KR-2026-12-24", "market": "KR", "asOfDate": "2026-12-24", "source": "scan",
             "picks": [scan.compact_history_pick(mkpick("A")), scan.compact_history_pick(mkpick("B"))],
             "track": list(prev)},
            {"id": "scan-JP-2026-12-24", "market": "JP", "asOfDate": "2026-12-24", "source": "scan",
             "picks": [scan.compact_history_pick(mkpick("C"))], "track": []},
        ]
        charts = {
            ("KR", "A"): mkchart({"2026-12-29": (105.0, 106.0, 104.0), "2026-12-30": (107.0, 108.0, 106.0)}),
            ("KR", "B"): None,  # B 조회 실패 → KR 회차는 이전 정상 track 유지
            ("JP", "C"): mkchart({"2026-12-29": (300.0, 301.0, 299.0)}),
        }
        args = mock.Mock()
        with mock.patch.object(scan, "fetch_chart_for", side_effect=lambda m, c, a, i, n, cache: charts[(m, c)]):
            stats = scan.refresh_tracks(history, args, dt.datetime(2026, 12, 30, tzinfo=dt.timezone.utc), {})
        self.assertEqual(stats, {"ok": 1, "failed": 1, "skipped": 0})
        self.assertEqual(history[0]["track"], prev)  # 실패한 회차는 이전 값 그대로
        self.assertEqual(history[1]["track"][0]["close"], [300.0])

    def test_refresh_tracks_crashes_never_and_skips_frozen(self):
        frozen = [{"date": f"2026-11-{i + 1:02d}", "close": [1.0], "high": [1.0], "low": [1.0]}
                  for i in range(scan.HISTORY_MAX_TRACK_DAYS)]
        history = [{"id": "scan-KR-2026-10-01", "market": "KR", "asOfDate": "2026-10-01", "source": "scan",
                    "picks": [scan.compact_history_pick(mkpick("A"))], "track": list(frozen)}]
        with mock.patch.object(scan, "fetch_chart_for", side_effect=RuntimeError("boom should not be called")):
            stats = scan.refresh_tracks(history, mock.Mock(), dt.datetime(2026, 12, 30, tzinfo=dt.timezone.utc), {})
        self.assertEqual(stats, {"ok": 0, "failed": 0, "skipped": 1})


class StoredPicksLimitTest(unittest.TestCase):
    """조건 충족 종목이 3개를 넘을 때 상위 30개(MAX_STORED_PICKS)까지 저장·정렬되고 note 가 실제 개수에 맞는지."""

    def _args(self):
        return mock.Mock(workers=1, delay=0.0, timeout=1.0, retries=0, lag_retry_delay=0.0)

    def _chart(self, last_date, vol_mult):
        # 모두 같은 상승 시계열 — 마지막 거래일 거래량 배수만 달리해 점수(_tie) 순서를 결정한다
        ch = rising_chart(last_date, session="closed", local_today=last_date)
        ch["bars"][-1]["volume"] = 100.0 * vol_mult
        return ch

    def _run(self, n, last_date="2026-12-31"):
        codes = [f"S{i:02d}" for i in range(n)]
        charts = {c: self._chart(last_date, i + 1) for i, c in enumerate(codes)}
        candidates = [{"code": c, "name": "종목" + c} for c in codes]
        kst = dt.timezone(dt.timedelta(hours=9))
        now = dt.datetime(2026, 12, 31, 16, 0, tzinfo=kst).astimezone(dt.timezone.utc)

        def fake_fetch(market, code, a, idx, n_):
            ch = charts[code]
            return ("ok", ch, scan.analyze(ch))

        with mock.patch.object(scan, "fetch_symbol", side_effect=fake_fetch):
            return scan.scan_market("KR", candidates, self._args(), now)

    def test_more_than_three_qualified_keeps_top_30_sorted(self):
        self.assertEqual(scan.MAX_STORED_PICKS, 30)
        result = self._run(35)
        self.assertTrue(result["ok"])
        e = result["entry"]
        self.assertEqual(e["qualifiedCount"], 35)
        self.assertEqual(len(e["picks"]), 30)
        # _tie 내림차순 = 거래량 배수(여기서는 vol_mult) 내림차순
        self.assertEqual([p["ticker"] for p in e["picks"]], [f"S{i:02d}" for i in range(34, 4, -1)])
        ratios = [p["volRatio"] for p in e["picks"]]
        self.assertEqual(ratios, sorted(ratios, reverse=True))
        self.assertIn("조건 충족 35종목 중 상위 30종목", e["note"])

    def test_three_to_thirty_qualified_are_all_stored(self):
        seven = self._run(7)["entry"]
        self.assertEqual(seven["qualifiedCount"], 7)
        self.assertEqual(len(seven["picks"]), 7)
        self.assertIn("조건 충족 7종목", seven["note"])
        self.assertNotIn("억지로", seven["note"])
        self.assertNotIn("상위", seven["note"])

        three = self._run(3)["entry"]
        self.assertEqual(len(three["picks"]), 3)
        self.assertEqual(three["note"].split(" · ")[0], "후보 3개 중 3개 분석")
        self.assertIn("조건 충족 3종목", three["note"])
        self.assertNotIn("상위", three["note"])

        thirty = self._run(30)["entry"]
        self.assertEqual(len(thirty["picks"]), 30)
        self.assertIn("조건 충족 30종목", thirty["note"])
        self.assertNotIn("상위", thirty["note"])

    def test_fewer_than_three_qualified_are_not_padded(self):
        two = self._run(2)["entry"]
        self.assertEqual(two["qualifiedCount"], 2)
        self.assertEqual([p["ticker"] for p in two["picks"]], ["S01", "S00"])
        self.assertIn("조건 충족 2종목뿐 — 억지로 채우지 않음", two["note"])

    def test_history_stores_the_same_top_list(self):
        entry = self._run(35)["entry"]
        history = []
        self.assertTrue(scan.upsert_scan_history(history, "KR", entry))
        self.assertEqual(len(history[0]["picks"]), 30)
        self.assertEqual([p["ticker"] for p in history[0]["picks"]], [p["ticker"] for p in entry["picks"]])


class MainFlowTest(unittest.TestCase):
    """scan.main() 전체 흐름 — 네트워크 없이 scan_market / fetch_chart_for 를 대체."""

    def _write_universe(self, tmp: Path):
        uni = {"markets": {m: [{"code": "A", "name": "에이"}] for m in scan.MARKET_ORDER}}
        p = tmp / "universe.json"
        p.write_text(json.dumps(uni), encoding="utf-8")
        return p

    def _run_main(self, tmp: Path, out: Path, universe: Path, results: dict, charts: dict, extra=None):
        argv = ["scan.py", "--out", str(out), "--universe", str(universe), "--now", "2026-12-29T16:30:00+09:00"]
        if extra:
            argv += extra
        args = mock.Mock()

        def fake_scan_market(market, candidates, a, now, chart_cache=None):
            res = results[market]
            if res.get("ok"):
                return {"ok": True, "entry": res["entry"], "elapsed": 0.1, "total": 1, "analyzed": 1,
                        "qualified": len(res["entry"]["picks"]), "fetchErrors": 0, "unavailable": 0}
            return {"ok": False, "error": res.get("error", "boom"), "elapsed": 0.1, "total": 1,
                    "fetchErrors": 1, "unavailable": 0}

        def fake_fetch_chart(market, code, a, idx, now, cache):
            return charts.get((market, code))

        with mock.patch.object(scan, "scan_market", side_effect=fake_scan_market), \
             mock.patch.object(scan, "fetch_chart_for", side_effect=fake_fetch_chart), \
             mock.patch.object(scan.argparse.ArgumentParser, "parse_args", return_value=mock.Mock(
                 out=str(out), universe=str(universe), markets="", merge=False, workers=1, delay=0.0,
                 retries=0, timeout=1.0, now="2026-12-29T16:30:00+09:00", skip_track=False)):
            scan.main()

    def test_history_seeded_accumulated_and_tracked(self):
        with tempfile.TemporaryDirectory() as td:
            tmp = Path(td)
            out = tmp / "picks.json"
            universe = self._write_universe(tmp)

            # 1) history가 없는 기존 picks.json (2026-12-28 KR 회차) → 첫 실행에서 편입 + 새 회차(12-29) 추가
            prev_doc = {"schemaVersion": 1, "generatedAt": "2026-12-28T16:00:00+09:00",
                        "markets": {"KR": mkmarket("2026-12-28", [mkpick("A", 100.0, 90.0, 130.0)])}}
            out.write_text(json.dumps(prev_doc, ensure_ascii=False), encoding="utf-8")
            results = {m: {"ok": True, "entry": mkmarket("2026-12-29", [mkpick("A", 105.0, 95.0, 135.0)])}
                       for m in scan.MARKET_ORDER}
            results["KR"]["entry"] = mkmarket("2026-12-29", [mkpick("A", 105.0, 95.0, 135.0)])
            charts = {("KR", "A"): mkchart({"2026-12-28": (100.0, 101.0, 99.0), "2026-12-29": (105.0, 106.0, 104.0),
                                            "2026-12-30": (107.0, 108.0, 106.0)})}
            self._run_main(tmp, out, universe, results, charts)
            doc = json.loads(out.read_text(encoding="utf-8"))
            self.assertEqual(doc["schemaVersion"], 1)
            self.assertIn("markets", doc)
            kr = [h for h in doc["history"] if h["market"] == "KR"]
            self.assertEqual([h["asOfDate"] for h in kr], ["2026-12-29", "2026-12-28"])  # 최신순
            self.assertEqual([h["round"] for h in kr], [2, 1])
            self.assertEqual(kr[1]["picks"][0]["price"], 100.0)   # 이전 회차 보존
            self.assertEqual(kr[0]["track"][0]["date"], "2026-12-30")   # 12-29 기준일 이후만
            self.assertEqual(kr[1]["track"][0]["date"], "2026-12-29")   # 12-28 기준일 → 12-29·30 추적
            self.assertEqual(len(kr[1]["track"]), 2)

            # 2) 같은 날짜(12-29)로 다시 스캔 → 회차가 늘지 않고 종목만 갱신(중복 방지)
            results2 = dict(results)
            results2["KR"] = {"ok": True, "entry": mkmarket("2026-12-29", [mkpick("A", 106.0, 96.0, 136.0)])}
            self._run_main(tmp, out, universe, results2, charts)
            doc2 = json.loads(out.read_text(encoding="utf-8"))
            kr2 = [h for h in doc2["history"] if h["market"] == "KR"]
            self.assertEqual(len(kr2), 2)
            self.assertEqual(kr2[0]["picks"][0]["price"], 106.0)

            # 3) KR 스캔 실패 → markets는 stale로 이전 유지, history는 그대로
            results3 = dict(results)
            results3["KR"] = {"ok": False, "error": "Yahoo Finance 요청 실패 1/1건: HTTP 429"}
            self._run_main(tmp, out, universe, results3, {})
            doc3 = json.loads(out.read_text(encoding="utf-8"))
            self.assertTrue(doc3["markets"]["KR"]["stale"])
            self.assertEqual(doc3["markets"]["KR"]["asOfDate"], "2026-12-29")
            kr3 = [h for h in doc3["history"] if h["market"] == "KR"]
            self.assertEqual(len(kr3), 2)
            # track 조회 실패(차트 없음) → 이전 정상 track 유지, 크래시 없음
            self.assertEqual(kr3[0]["track"], kr2[0]["track"])
            self.assertEqual(kr3[1]["track"], kr2[1]["track"])

    def test_all_markets_failed_keeps_history(self):
        with tempfile.TemporaryDirectory() as td:
            tmp = Path(td)
            out = tmp / "picks.json"
            universe = self._write_universe(tmp)
            prev_doc = {"schemaVersion": 1, "generatedAt": "2026-12-29T16:00:00+09:00",
                        "markets": {"KR": mkmarket("2026-12-29", [mkpick("A")])},
                        "history": [{"id": "scan-KR-2026-12-29", "market": "KR", "asOfDate": "2026-12-29",
                                     "source": "scan", "note": "n", "updatedAt": "x",
                                     "picks": [mkpick("A")], "track": []}]}
            out.write_text(json.dumps(prev_doc, ensure_ascii=False), encoding="utf-8")
            results = {m: {"ok": False, "error": "down"} for m in scan.MARKET_ORDER}
            with self.assertRaises(SystemExit):
                self._run_main(tmp, out, universe, results, {})
            doc = json.loads(out.read_text(encoding="utf-8"))
            self.assertEqual(len(doc["history"]), 1)
            self.assertEqual(doc["history"][0]["id"], "scan-KR-2026-12-29")
            self.assertTrue(all(m["stale"] for m in doc["markets"].values()))

    def test_same_day_after_close_scan_adds_today_round_and_tracks(self):
        # 16:05 KST(장마감 후) 실행 — KR 은 당일(12-31) 종가 기준 새 회차가 추가되고 이전 회차는 보존·추적된다
        with tempfile.TemporaryDirectory() as td:
            tmp = Path(td)
            out = tmp / "picks.json"
            universe = self._write_universe(tmp)
            prev_doc = {"schemaVersion": 1, "generatedAt": "2026-12-30T16:00:00+09:00",
                        "markets": {"KR": mkmarket("2026-12-30", [mkpick("A", 100.0, 90.0, 130.0)])},
                        "history": [{"id": "scan-KR-2026-12-30", "market": "KR", "asOfDate": "2026-12-30",
                                     "source": "scan", "note": "n", "updatedAt": "x",
                                     "picks": [mkpick("A", 100.0, 90.0, 130.0)], "track": []}]}
            out.write_text(json.dumps(prev_doc, ensure_ascii=False), encoding="utf-8")
            results = {m: {"ok": True, "entry": mkmarket(
                "2026-12-31", [mkpick("A", 105.0, 95.0, 135.0)], asOfBasis="today_close", session="closed")}
                for m in scan.MARKET_ORDER}
            charts = {("KR", "A"): mkchart({"2026-12-30": (100.0, 101.0, 99.0),
                                              "2026-12-31": (105.0, 106.0, 104.0)})}
            argv_extra = []
            with mock.patch.object(scan, "scan_market", side_effect=lambda m, c, a, n, cache=None: {
                    "ok": True, "entry": results[m]["entry"], "elapsed": 0.1, "total": 1, "analyzed": 1,
                    "qualified": len(results[m]["entry"]["picks"]), "fetchErrors": 0, "unavailable": 0}), \
                 mock.patch.object(scan, "fetch_chart_for", side_effect=lambda m, c, a, i, n, cache: charts.get((m, c))), \
                 mock.patch.object(scan.argparse.ArgumentParser, "parse_args", return_value=mock.Mock(
                     out=str(out), universe=str(universe), markets="", merge=False, workers=1, delay=0.0,
                     retries=0, timeout=1.0, now="2026-12-31T16:05:00+09:00", skip_track=False)):
                scan.main()
            doc = json.loads(out.read_text(encoding="utf-8"))
            kr = doc["markets"]["KR"]
            self.assertEqual(kr["asOfDate"], "2026-12-31")
            self.assertEqual(kr["asOfBasis"], "today_close")
            self.assertEqual(doc["generatedAt"], "2026-12-31T16:05:00+09:00")
            rounds = [h for h in doc["history"] if h["market"] == "KR"]
            self.assertEqual([h["asOfDate"] for h in rounds], ["2026-12-31", "2026-12-30"])
            self.assertEqual([h["round"] for h in rounds], [2, 1])
            # 이전 회차(12-30) 추천도 12-31 종가가 track 에 누적된다
            self.assertEqual([d["date"] for d in rounds[1]["track"]], ["2026-12-31"])
            self.assertEqual(rounds[1]["track"][0]["close"], [105.0])

    def test_prev_picks_json_extra_history_fields_are_preserved(self):
        # builtin(r1) 회차와 track이 들어 있는 기존 history가 스캔 후에도 남는다
        with tempfile.TemporaryDirectory() as td:
            tmp = Path(td)
            out = tmp / "picks.json"
            universe = self._write_universe(tmp)
            builtin = {"id": "r1-KR-2026-12-24", "market": "KR", "asOfDate": "2026-12-24", "source": "builtin",
                       "note": "", "updatedAt": "", "picks": [mkpick("A", 100.0, 90.0, 130.0)], "track": []}
            scan_h = {"id": "scan-KR-2026-12-29", "market": "KR", "asOfDate": "2026-12-29", "source": "scan",
                      "note": "n", "updatedAt": "x", "picks": [mkpick("A")], "track": []}
            prev_doc = {"schemaVersion": 1, "generatedAt": "x", "markets": {"KR": mkmarket("2026-12-29", [mkpick("A")])},
                        "history": [scan_h, builtin]}
            out.write_text(json.dumps(prev_doc, ensure_ascii=False), encoding="utf-8")
            results = {m: {"ok": True, "entry": mkmarket("2026-12-29", [mkpick("A", 105.0, 95.0, 135.0)])}
                       for m in scan.MARKET_ORDER}
            charts = {("KR", "A"): mkchart({"2026-12-24": (100.0, 101.0, 99.0), "2026-12-29": (105.0, 106.0, 104.0)})}
            self._run_main(tmp, out, universe, results, charts)
            doc = json.loads(out.read_text(encoding="utf-8"))
            kr = [h for h in doc["history"] if h["market"] == "KR"]
            self.assertEqual([h["id"] for h in kr], ["scan-KR-2026-12-29", "r1-KR-2026-12-24"])
            self.assertEqual(kr[1]["source"], "builtin")
            self.assertEqual(kr[1]["round"], 1)
            self.assertEqual(kr[0]["picks"][0]["price"], 105.0)
            self.assertEqual(kr[1]["picks"][0]["price"], 100.0)  # 내장 회차는 스캔이 덮어쓰지 않음
            self.assertEqual(kr[1]["track"][0]["date"], "2026-12-29")


if __name__ == "__main__":
    unittest.main(verbosity=2)
