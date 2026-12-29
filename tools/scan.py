#!/usr/bin/env python3
"""테스타 투자노트 — 매일 자동 종목 스캐너.

Yahoo Finance chart v8 API(일봉 6개월)로 10개 시장의 후보 종목을 받아
테스타(テスタ) 5·25·75일 이동평균선 요건으로 걸러 `docs/picks.json`에 저장한다.

- 데이터 진실성: 응답 원문 시계열에서 직접 계산한다. 지어낸 숫자·결측 대체값 없음.
- `instrumentType == "EQUITY"`만 사용(ETF·펀드·상폐·NaN 제외).
- 아직 장이 열려 있는 시장은 오늘의 미완성 일봉을 제외하고 직전 확정 종가를 사용한다.
- 조건을 충족하는 종목이 3개 미만이면 억지로 채우지 않고 실제 개수 + 사유(note)만 저장한다.
- 한 시장이 실패해도 나머지 시장은 갱신하고, 실패한 시장은 기존 picks.json의
  이전 정상 데이터를 유지(stale: true, lastError 기록)한다.
"""
from __future__ import annotations

import argparse
import concurrent.futures
import datetime as dt
import json
import os
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

USER_AGENT = (
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
    "(KHTML, like Gecko) Chrome/120.0 Safari/537.36"
)
MARKET_ORDER = ["KR", "JP", "US", "TW", "BR", "DE", "FR", "ES", "ID", "VN"]
KST = dt.timezone(dt.timedelta(hours=9))

# Yahoo Finance 심볼 접미사 (한국은 KOSPI .KS → KOSDAQ .KQ 순으로 시도)
SUFFIXES = {
    "KR": [".KS", ".KQ"],
    "JP": [".T"],
    "US": [""],
    "TW": [".TW"],
    "BR": [".SA"],
    "DE": [".DE"],
    "FR": [".PA"],
    "ES": [".MC"],
    "ID": [".JK"],
    "VN": [".VN"],
}

# 시장별 표시 소수 자릿수 (앱 AppData 의 decimals 와 동일)
DECIMALS = {"KR": 0, "JP": 1, "US": 2, "TW": 2, "BR": 2, "DE": 2, "FR": 2, "ES": 2, "ID": 0, "VN": 0}

MIN_BARS = 80          # MA75 + 5거래일 전 MA75 계산에 필요
MIN_HISTORY = 75
PULLBACK_WINDOW = 10   # 직전 눌림 저점(손절가) 탐색 구간
BELOW75_WINDOW = 10    # 최근 75일선 아래 마감 이력 탐색 구간
WEAK_VOLUME_RATIO = 0.8


class FetchError(Exception):
    """네트워크·API 오류(재시도 후에도 실패)."""


class Unavailable(Exception):
    """종목을 쓸 수 없음(404·비주식·상장폐지·데이터 부족). 시장 실패로 세지 않는다."""


def http_get_json(url: str, timeout: float, retries: int, sleep=time.sleep) -> dict:
    last = None
    for attempt in range(retries + 1):
        req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT, "Accept": "application/json"})
        try:
            with urllib.request.urlopen(req, timeout=timeout) as resp:
                if resp.status != 200:
                    raise urllib.error.HTTPError(url, resp.status, "HTTP", resp.headers, None)
                return json.loads(resp.read().decode("utf-8"))
        except urllib.error.HTTPError as e:
            if e.code == 404:
                raise Unavailable("HTTP 404")
            last = f"HTTP {e.code}"
            # 429/5xx는 잠시 쉬었다 다시 시도
            if e.code in (429, 500, 502, 503, 504) and attempt < retries:
                sleep(min(20.0, 2.0 * (2 ** attempt)))
                continue
            raise FetchError(last)
        except (urllib.error.URLError, TimeoutError, OSError, json.JSONDecodeError, ValueError) as e:
            last = f"{type(e).__name__}: {e}"
            if attempt < retries:
                sleep(min(20.0, 2.0 * (2 ** attempt)))
                continue
            raise FetchError(last)
    raise FetchError(last or "unknown error")


def decode_chart(payload: dict, now: dt.datetime) -> dict:
    """Yahoo chart 응답에서 일봉 시계열을 꺼내고, 아직 진행 중인 당일 봉을 제외한다."""
    chart = payload.get("chart") or {}
    if chart.get("error"):
        raise Unavailable(f"chart.error: {chart['error']}")
    results = chart.get("result")
    if not results:
        raise Unavailable("empty chart.result")
    res = results[0]
    meta = res.get("meta") or {}
    if meta.get("instrumentType") != "EQUITY":
        raise Unavailable(f"instrumentType={meta.get('instrumentType')}")
    currency = meta.get("currency") or ""
    gmtoffset = int(meta.get("gmtoffset") or 0)
    timestamps = res.get("timestamp") or []
    quote = ((res.get("indicators") or {}).get("quote") or [{}])[0]
    closes = quote.get("close") or []
    opens = quote.get("open") or []
    highs = quote.get("high") or []
    lows = quote.get("low") or []
    volumes = quote.get("volume") or []

    bars = []
    n = min(len(timestamps), len(closes), len(opens), len(highs), len(lows))
    for i in range(n):
        c = closes[i]
        o = opens[i]
        h = highs[i]
        lo = lows[i]
        v = volumes[i] if i < len(volumes) else None
        if c is None or o is None or h is None or lo is None:
            continue
        try:
            c, o, h, lo = float(c), float(o), float(h), float(lo)
        except (TypeError, ValueError):
            continue
        if any(x != x for x in (c, o, h, lo)):  # NaN
            continue
        if c <= 0 or o <= 0 or h <= 0 or lo <= 0:
            continue
        local_dt = dt.datetime.fromtimestamp(int(timestamps[i]) + gmtoffset, tz=dt.timezone.utc)
        bars.append({
            "date": local_dt.date().isoformat(),
            "open": o, "high": h, "low": lo, "close": c,
            "volume": float(v) if isinstance(v, (int, float)) and v and v > 0 else None,
        })
    if not bars:
        raise Unavailable("no valid daily bars")

    # 아직 정규장이 열려 있으면(= 지금이 거래소 현지 정규장 시간 안) 오늘 봉은 미완성 → 제외
    now_sec = now.timestamp()
    regular = ((meta.get("currentTradingPeriod") or {}).get("regular") or {})
    start = int(regular.get("start") or 0)
    end = int(regular.get("end") or 0)
    now_local_date = dt.datetime.fromtimestamp(now_sec + gmtoffset, tz=dt.timezone.utc).date().isoformat()
    in_session = start > 0 and end > start and start <= now_sec < end
    if in_session and bars[-1]["date"] == now_local_date:
        bars = bars[:-1]
    if len(bars) < MIN_BARS:
        raise Unavailable(f"insufficient history: {len(bars)} bars")

    return {
        "symbol": meta.get("symbol") or "",
        "name": (meta.get("longName") or meta.get("shortName") or "").strip(),
        "currency": currency,
        "gmtoffset": gmtoffset,
        "bars": bars,
    }


def sma(values, end_idx, window):
    """end_idx 포함 직전 window개 종가 단순평균."""
    if end_idx - window + 1 < 0:
        return None
    return sum(values[end_idx - window + 1: end_idx + 1]) / window


def analyze(chart: dict) -> dict:
    """확정 일봉 시계열로 테스타 5·25·75 룰을 계산한다."""
    bars = chart["bars"]
    closes = [b["close"] for b in bars]
    t = len(closes) - 1
    if t < MIN_BARS - 1:
        raise Unavailable("insufficient bars")

    ma5 = sma(closes, t, 5)
    ma25 = sma(closes, t, 25)
    ma75 = sma(closes, t, 75)
    ma5_prev5 = sma(closes, t - 5, 5)
    ma25_prev5 = sma(closes, t - 5, 25)
    ma75_prev5 = sma(closes, t - 5, 75)
    prev_ma5 = sma(closes, t - 1, 5)
    if None in (ma5, ma25, ma75, ma5_prev5, ma25_prev5, ma75_prev5, prev_ma5):
        raise Unavailable("insufficient bars for MA")

    last = bars[t]
    prev = bars[t - 1]
    close = last["close"]
    open_ = last["open"]
    prev_close = prev["close"]
    change_pct = (close - prev_close) / prev_close * 100.0

    # 거래량 배수 = 당일 거래량 ÷ 직전 5거래일 평균
    prev_vols = [b["volume"] for b in bars[max(0, t - 5):t] if b["volume"] and b["volume"] > 0]
    vol_ratio = None
    if last["volume"] and prev_vols:
        avg = sum(prev_vols) / len(prev_vols)
        if avg > 0:
            vol_ratio = last["volume"] / avg

    aligned = (ma5 > ma25 > ma75) and (ma5 > ma5_prev5) and (ma25 > ma25_prev5) and (ma75 > ma75_prev5)
    above5 = close >= ma5

    # 최근 10거래일 중 75일선 아래 마감한 날이 있었나
    below75 = False
    for i in range(max(74, t - BELOW75_WINDOW + 1), t + 1):
        m75 = sma(closes, i, 75)
        if m75 is not None and closes[i] < m75:
            below75 = True
            break

    bullish = close > open_
    recovered = (prev_close < prev_ma5) and (close >= ma5)
    weak_volume = (vol_ratio is not None and vol_ratio < WEAK_VOLUME_RATIO)
    confirmed = (
        aligned and above5 and bullish and change_pct > 0 and recovered
        and vol_ratio is not None and vol_ratio >= 1.0 and not below75
    )
    qualifies = aligned and above5
    match = "PERFECT" if confirmed else "NEAR"
    not_confirmed = not (bullish and above5 and change_pct > 0 and recovered)

    # 손절가 = 직전 눌림 저점(최근 10거래일 최저 저가, 필요하면 20거래일로 확장)
    stop = None
    window_used = None
    for w in (PULLBACK_WINDOW, 20):
        lows = [b["low"] for b in bars[max(0, t - w + 1): t + 1]]
        cand = min(lows)
        if cand < close:
            stop = cand
            window_used = w
            break

    return {
        "qualifies": qualifies,
        "match": match,
        "close": close,
        "changePct": change_pct,
        "ma5": ma5, "ma25": ma25, "ma75": ma75,
        "volRatio": vol_ratio,
        "aligned": aligned,
        "above5": above5,
        "bullish": bullish,
        "recovered": recovered,
        "weakVolume": weak_volume,
        "below75": below75,
        "notConfirmed": not_confirmed,
        "stop": stop,
        "stopWindow": window_used,
        "lastDate": last["date"],
    }


def round_to(value: float, decimals: int) -> float:
    if value is None:
        return None
    q = round(value, decimals)
    return float(q)


def build_reason(a: dict) -> str:
    parts = []
    if a["match"] == "PERFECT":
        parts.append("5·25·75 정배열·세 선 우상향")
        parts.append("양봉으로 5일선 회복(전일 5일선 아래→종가 위)")
        parts.append(f"거래량 {a['volRatio']:.2f}배")
        parts.append("최근 10거래일 75일선 아래 마감 없음")
    else:
        parts.append("5·25·75 정배열·세 선 우상향, 종가 5일선 위")
        issues = []
        if a["weakVolume"]:
            issues.append(f"거래량 {a['volRatio']:.2f}배로 약세" if a["volRatio"] is not None else "거래량 확인 불가")
        elif a["volRatio"] is not None and a["volRatio"] < 1.0:
            issues.append(f"거래량 {a['volRatio']:.2f}배로 1배 미만")
        if a["below75"]:
            issues.append("최근 10거래일 내 75일선 아래 마감 이력")
        if not (a["bullish"] and a["changePct"] > 0):
            issues.append("오늘 캔들이 양봉이 아님")
        elif not a["recovered"]:
            issues.append("오늘 5일선 회복(눌림 후 양봉 돌파) 미확인")
        if not issues:
            issues.append("완벽 일치 조건 일부 미충족")
        parts.append(", ".join(issues))
    return " / ".join(parts)


def to_pick(market: str, code: str, name: str, a: dict) -> dict:
    dec = DECIMALS[market]
    price = round_to(a["close"], dec)
    stop = round_to(a["stop"], dec)
    if stop is None or stop >= price:
        # 반올림 후에도 손절가가 진입가 이상이면 이 종목은 뺀다(지어낸 손절가 금지)
        raise Unavailable("invalid stop price")
    target = round_to(price + 3.0 * (price - stop), dec)
    vol = round(a["volRatio"], 2) if a["volRatio"] is not None else None
    return {
        "ticker": code,
        "name": name,
        "price": price,
        "changePct": round(a["changePct"], 2),
        "ma5": round_to(a["ma5"], max(dec, 2)),
        "ma25": round_to(a["ma25"], max(dec, 2)),
        "ma75": round_to(a["ma75"], max(dec, 2)),
        "volRatio": vol,
        "match": a["match"],
        "weakVolume": bool(a["weakVolume"]),
        "below75": bool(a["below75"]),
        "notConfirmed": bool(a["notConfirmed"]),
        "stopPrice": stop,
        "targetPrice": target,
        "reason": build_reason(a),
    }


def fetch_symbol(market: str, code: str, args, worker_idx: int, now: dt.datetime):
    """후보 1종목을 Yahoo chart API 에서 받아 분석한다. 반환: (status, payload)."""
    suffixes = SUFFIXES[market]
    last_unavail = None
    for si, suffix in enumerate(suffixes):
        symbol = code + suffix
        host = "query1" if (worker_idx + si) % 2 == 0 else "query2"
        url = (
            f"https://{host}.finance.yahoo.com/v8/finance/chart/"
            f"{urllib.parse.quote(symbol)}?interval=1d&range=6mo"
        )
        try:
            payload = http_get_json(url, timeout=args.timeout, retries=args.retries)
            chart = decode_chart(payload, now)
            analysis = analyze(chart)
            return ("ok", chart, analysis)
        except Unavailable as e:
            last_unavail = str(e)
            continue  # KR(.KS 실패 → .KQ) 등 다음 후보 접미사 시도
        except FetchError as e:
            return ("fetch_error", str(e), None)
    return ("unavailable", last_unavail or "unavailable", None)


def load_previous(out_path: Path):
    if not out_path.is_file():
        return None
    try:
        data = json.loads(out_path.read_text(encoding="utf-8"))
        if isinstance(data, dict) and data.get("schemaVersion") == 1 and isinstance(data.get("markets"), dict):
            return data
    except Exception:
        return None
    return None


def carry_stale(prev_market: dict, error: str, now_iso: str) -> dict:
    """실패한 시장은 기존 정상 데이터를 그대로 두고 stale 표시만 단다."""
    base = dict(prev_market) if isinstance(prev_market, dict) else {}
    entry = {
        "asOfDate": base.get("asOfDate"),
        "status": "stale",
        "stale": True,
        "lastError": error,
        "note": base.get("note") or "최신 스캔 실패 — 이전 데이터 유지",
        "candidatesCount": base.get("candidatesCount"),
        "analyzedCount": base.get("analyzedCount"),
        "qualifiedCount": base.get("qualifiedCount"),
        "updatedAt": base.get("updatedAt"),
        "lastAttemptAt": now_iso,
        "picks": base.get("picks") if isinstance(base.get("picks"), list) else [],
    }
    return entry


def scan_market(market: str, candidates: list, args, now: dt.datetime):
    t0 = time.time()
    results = [None] * len(candidates)
    if args.workers <= 1 or len(candidates) <= 1:
        for i, cand in enumerate(candidates):
            results[i] = fetch_symbol(market, cand["code"], args, i, now)
            time.sleep(args.delay)
    else:
        # 워커별로 번갈아 배정하고, 요청 사이에 delay 를 둬 Yahoo 의 rate limit 을 피한다.
        def work(indices, wid):
            for i in indices:
                results[i] = fetch_symbol(market, candidates[i]["code"], args, wid, now)
                time.sleep(args.delay)

        chunks = [list(range(wid, len(candidates), args.workers)) for wid in range(args.workers)]
        with concurrent.futures.ThreadPoolExecutor(max_workers=args.workers) as ex:
            futs = [ex.submit(work, chunk, wid) for wid, chunk in enumerate(chunks)]
            for f in futs:
                f.result()

    ok_rows = []
    fetch_errors = []
    unavailable = []
    for cand, res in zip(candidates, results):
        status, first, second = res
        if status == "ok":
            # fetch_symbol 은 ("ok", chart, analysis) 를 돌려준다
            ok_rows.append((cand, second, first))
        elif status == "fetch_error":
            fetch_errors.append((cand["code"], first))
        else:
            unavailable.append((cand["code"], first))

    total = len(candidates)
    # 시장 실패 판정: 네트워크/API 오류가 후보의 절반 이상이거나 분석 가능한 종목이 하나도 없음
    if not ok_rows or len(fetch_errors) >= max(1, total * 0.5):
        if fetch_errors:
            msg = f"Yahoo Finance 요청 실패 {len(fetch_errors)}/{total}건: {fetch_errors[0][1]}"
        else:
            msg = "분석 가능한 종목 없음: " + (unavailable[0][1] if unavailable else "unknown")
        return {
            "ok": False,
            "error": msg,
            "elapsed": round(time.time() - t0, 1),
            "total": total,
            "fetchErrors": len(fetch_errors),
        }

    # 시장 기준일 = 분석된 종목들의 마지막 확정 거래일 중 가장 최근 날짜
    as_of = max(a["lastDate"] for _, a, _ in ok_rows)
    on_date = [(cand, a, c) for cand, a, c in ok_rows if a["lastDate"] == as_of]
    lagging = len(ok_rows) - len(on_date)

    qualified = []
    for cand, a, chart in on_date:
        if not a["qualifies"]:
            continue
        name = (cand.get("name") or "").strip() or chart["name"] or cand["code"]
        try:
            pick = to_pick(market, cand["code"], name, a)
        except Unavailable:
            continue
        # 정렬용 내부 값 (출력에는 넣지 않음): 완벽 일치 → 오늘 캔들 확인 종목 → 거래량 배수 → 5일선 대비 강도
        pick["_tie"] = (
            1 if pick["match"] == "PERFECT" else 0,
            0 if pick["notConfirmed"] else 1,
            pick["volRatio"] if pick["volRatio"] is not None else -1.0,
            (a["close"] / a["ma5"] - 1.0) if a["ma5"] else 0.0,
        )
        qualified.append(pick)

    qualified.sort(key=lambda p: p["_tie"], reverse=True)
    qcount = len(qualified)
    top = qualified[:3]
    for p in top:
        p.pop("_tie", None)

    analyzed = len(on_date)
    if qcount == 0:
        note = f"후보 {total}개 중 {analyzed}개 분석 · 조건 충족 종목 없음 — 억지로 채우지 않음"
    elif qcount < 3:
        note = f"후보 {total}개 중 {analyzed}개 분석 · 조건 충족 {qcount}종목뿐 — 억지로 채우지 않음"
    elif qcount > 3:
        note = f"후보 {total}개 중 {analyzed}개 분석 · 조건 충족 {qcount}종목 중 상위 3종목"
    else:
        note = f"후보 {total}개 중 {analyzed}개 분석 · 조건 충족 3종목"
    if lagging > 0:
        note += f" · 최신 거래일 이전 종목 {lagging}개 제외"
    if unavailable:
        note += f" · 조회 불가 {len(unavailable)}개"

    now_iso = now.astimezone(KST).isoformat(timespec="seconds")
    entry = {
        "asOfDate": as_of,
        "status": "ok",
        "stale": False,
        "lastError": None,
        "note": note,
        "candidatesCount": total,
        "analyzedCount": analyzed,
        "qualifiedCount": qcount,
        "updatedAt": now_iso,
        "picks": top,
    }
    return {
        "ok": True,
        "entry": entry,
        "elapsed": round(time.time() - t0, 1),
        "total": total,
        "analyzed": analyzed,
        "qualified": qcount,
        "fetchErrors": len(fetch_errors),
        "unavailable": len(unavailable),
    }


def main():
    ap = argparse.ArgumentParser(description="테스타 투자노트 데일리 스캐너")
    ap.add_argument("--out", default="docs/picks.json", help="출력 picks.json 경로")
    ap.add_argument("--universe", default="tools/universe.json", help="후보 종목 목록")
    ap.add_argument("--markets", default="", help="쉼표로 구분한 시장만 스캔(예: KR,US). 비우면 10개 시장 전체")
    ap.add_argument("--merge", action="store_true", help="--markets 로 고른 시장만 기존 --out 파일에 갱신")
    ap.add_argument("--workers", type=int, default=2)
    ap.add_argument("--delay", type=float, default=0.35)
    ap.add_argument("--retries", type=int, default=3)
    ap.add_argument("--timeout", type=float, default=15.0)
    ap.add_argument("--now", default="", help="테스트용 현재 시각 ISO-8601 (기본: 지금)")
    args = ap.parse_args()

    root = Path(__file__).resolve().parent.parent
    out_path = Path(args.out)
    if not out_path.is_absolute():
        out_path = root / out_path
    universe_path = Path(args.universe)
    if not universe_path.is_absolute():
        universe_path = root / universe_path

    now = dt.datetime.fromisoformat(args.now) if args.now else dt.datetime.now(tz=dt.timezone.utc)
    if now.tzinfo is None:
        now = now.replace(tzinfo=dt.timezone.utc)

    universe = json.loads(universe_path.read_text(encoding="utf-8"))["markets"]
    selected = [m.strip() for m in args.markets.split(",") if m.strip()] or list(MARKET_ORDER)
    for m in selected:
        if m not in universe:
            raise SystemExit(f"unknown market: {m}")

    prev = load_previous(out_path)
    prev_markets = (prev or {}).get("markets", {}) if prev else {}

    new_markets = {}
    if args.merge:
        # 선택하지 않은 시장은 기존 파일의 값을 그대로 둔다
        for m in MARKET_ORDER:
            if m not in selected and m in prev_markets:
                new_markets[m] = prev_markets[m]

    summary = []
    failed_markets = 0
    succeeded_markets = 0
    for m in MARKET_ORDER:
        if m not in selected:
            continue
        result = scan_market(m, universe[m], args, now)
        now_iso = now.astimezone(KST).isoformat(timespec="seconds")
        if result["ok"]:
            new_markets[m] = result["entry"]
            succeeded_markets += 1
            e = result["entry"]
            top_names = ", ".join(f"{p['name']}({p['ticker']})" for p in e["picks"]) or "없음"
            line = (
                f"[{m}] OK asOf={e['asOfDate']} 후보={result['total']} 분석={result['analyzed']} "
                f"조건충족={result['qualified']} 선정={len(e['picks'])} ({top_names}) "
                f"요청오류={result['fetchErrors']} 조회불가={result['unavailable']} {result['elapsed']}s"
            )
            print(line, flush=True)
            summary.append({"market": m, "ok": True, "asOfDate": e["asOfDate"], "picks": len(e["picks"]),
                            "qualified": result["qualified"], "analyzed": result["analyzed"],
                            "candidates": result["total"], "note": e["note"]})
        else:
            failed_markets += 1
            stale = carry_stale(prev_markets.get(m), result["error"], now_iso)
            new_markets[m] = stale
            print(f"[{m}] FAILED — {result['error']} (이전 데이터 유지: stale={stale['stale']})", flush=True)
            summary.append({"market": m, "ok": False, "error": result["error"],
                            "stalePicks": len(stale["picks"]), "asOfDate": stale.get("asOfDate")})

    now_iso = now.astimezone(KST).isoformat(timespec="seconds")
    doc = {
        "schemaVersion": 1,
        "generatedAt": now_iso,
        "source": "Yahoo Finance chart API v8 (interval=1d, range=6mo), instrumentType=EQUITY only",
        "rule": (
            "5일>25일>75일선 정배열·세 선 모두 우상향, 종가 5일선 위. "
            "양봉 5일선 회복 + 거래량 1배 이상 + 최근 10거래일 75일선 아래 마감 없음 = PERFECT, "
            "정배열·5일선 위이나 일부 미충족 = NEAR. 손절가=최근 눌림 저점, 목표가=진입가+3×(진입가−손절가)."
        ),
        "markets": {m: new_markets[m] for m in MARKET_ORDER if m in new_markets},
    }

    # 원자적 쓰기
    tmp_path = out_path.with_suffix(out_path.suffix + ".tmp")
    tmp_path.parent.mkdir(parents=True, exist_ok=True)
    tmp_path.write_text(json.dumps(doc, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    os.replace(tmp_path, out_path)

    print(f"wrote {out_path} — 성공 {succeeded_markets}개 시장 / 실패 {failed_markets}개 시장 / generatedAt {now_iso}")
    gh_summary = os.environ.get("GITHUB_STEP_SUMMARY")
    if gh_summary:
        try:
            with open(gh_summary, "a", encoding="utf-8") as f:
                f.write(f"## 테스타 자동 스캔 {now_iso}\n\n")
                f.write("| 시장 | 결과 | 기준일 | 분석/후보 | 조건충족 | 선정 | 비고 |\n|---|---|---|---|---|---|---|\n")
                for s in summary:
                    if s["ok"]:
                        f.write(f"| {s['market']} | OK | {s['asOfDate']} | {s['analyzed']}/{s['candidates']} | "
                                f"{s['qualified']} | {s['picks']} | {s['note']} |\n")
                    else:
                        f.write(f"| {s['market']} | STALE(실패) | {s.get('asOfDate') or '-'} | - | - | "
                                f"{s.get('stalePicks', 0)}(이전값) | {s['error']} |\n")
        except Exception:
            pass

    # 모든 시장이 실패하면 워크플로가 눈에 띄게 실패하도록 종료 코드 1
    if succeeded_markets == 0:
        sys.exit(1)


if __name__ == "__main__":
    main()
