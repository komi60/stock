"""보유 종목 트리맵 위젯.

휴대폰 홈 화면 위젯/바로가기로 띄우기 위한 단일 페이지.
- GET /widget              : 트리맵 페이지 (사각형 크기=평가금액, 색=등락률)
- GET /api/widget/holdings : 보유 종목 + 실시간 시세 JSON

보유 종목은 config/holdings.yaml 의 sources 에 따라 증권사 계좌(KIS/토스)에서 직접 읽거나,
yaml 에 직접 적은 목록을 쓴다 (broker/holdings_sources.py).
시세는 서버에서 Yahoo Finance 차트 API 로 가져온다 (국내 .KS/.KQ, 미국 티커 모두 지원).
"""

from __future__ import annotations

import asyncio
import time
from pathlib import Path
from typing import Any

import httpx
import yaml
from fastapi import FastAPI
from fastapi.responses import HTMLResponse
from loguru import logger

from broker.holdings_sources import build_sources, manual_holdings, merge_holdings

CONFIG_DIR = Path(__file__).resolve().parents[2] / "config"
HOLDINGS_FILE = CONFIG_DIR / "holdings.yaml"
EXAMPLE_FILE = CONFIG_DIR / "holdings.example.yaml"

YAHOO_CHART_URL = "https://query1.finance.yahoo.com/v8/finance/chart/{symbol}"
QUOTE_TTL_SECONDS = 15
_HEADERS = {"User-Agent": "Mozilla/5.0 (compatible; stock-widget/1.0)"}

_quote_cache: dict[str, tuple[float, dict[str, Any]]] = {}


def load_holdings_config() -> dict[str, Any]:
    """holdings.yaml (없으면 예시 파일) 을 읽는다."""
    path = HOLDINGS_FILE if HOLDINGS_FILE.exists() else EXAMPLE_FILE
    with path.open(encoding="utf-8") as f:
        data = yaml.safe_load(f) or {}
    data["_is_example"] = path == EXAMPLE_FILE
    data.setdefault("holdings", [])
    data.setdefault("refresh_seconds", 30)
    data.setdefault("sources", ["manual"])
    return data


async def fetch_quote_kr(client: httpx.AsyncClient, symbol: str) -> dict[str, Any]:
    """'005930.KR' 처럼 시장 미지정 국내 종목: 코스피(.KS) 먼저, 없으면 코스닥(.KQ)."""
    code = symbol[:-3]
    known = _kr_market.get(code)
    if known:
        return await fetch_quote(client, f"{code}{known}")
    # 시장을 잘못 붙이면 Yahoo 가 엉뚱한 MUTUALFUND 항목(다른 가격)을 돌려주므로 거래소·종류 확인
    q: dict[str, Any] = {}
    for suffix, exchange in ((".KS", "KSC"), (".KQ", "KOE")):
        q = await fetch_quote(client, f"{code}{suffix}")
        if (q.get("price") is not None and q.get("exchange") == exchange
                and q.get("type") in ("EQUITY", "ETF")):
            _kr_market[code] = suffix
            return q
    return {**q, "price": None, "error": "국내 종목을 찾지 못함"}


_kr_market: dict[str, str] = {}


def parse_chart_meta(meta: dict[str, Any]) -> dict[str, Any]:
    """Yahoo 차트 응답의 meta 에서 현재가/전일종가/통화를 뽑는다."""
    price = meta.get("regularMarketPrice")
    prev = meta.get("chartPreviousClose") or meta.get("previousClose")
    change_pct = None
    if price is not None and prev:
        change_pct = (price - prev) / prev * 100
    return {
        "price": price,
        "prev_close": prev,
        "change_pct": change_pct,
        "currency": meta.get("currency") or "KRW",
        "market_time": meta.get("regularMarketTime"),
        "exchange": meta.get("exchangeName"),
        "type": meta.get("instrumentType"),
    }


async def fetch_quote(client: httpx.AsyncClient, symbol: str) -> dict[str, Any]:
    cached = _quote_cache.get(symbol)
    now = time.time()
    if cached and now - cached[0] < QUOTE_TTL_SECONDS:
        return cached[1]
    try:
        resp = await client.get(
            YAHOO_CHART_URL.format(symbol=symbol),
            params={"range": "1d", "interval": "1d"},
        )
        resp.raise_for_status()
        meta = resp.json()["chart"]["result"][0]["meta"]
        quote = parse_chart_meta(meta)
        _quote_cache[symbol] = (now, quote)
        return quote
    except Exception as e:  # 네트워크/심볼 오류 시 직전 값이라도 반환
        logger.warning(f"[widget] 시세 조회 실패 {symbol}: {e}")
        if cached:
            return {**cached[1], "stale": True}
        return {"price": None, "prev_close": None, "change_pct": None,
                "currency": None, "market_time": None, "error": str(e)}


def build_rows(holdings: list[dict[str, Any]], quotes: dict[str, dict[str, Any]],
               fx: dict[str, float]) -> list[dict[str, Any]]:
    """보유 종목과 시세를 합쳐 원화 평가금액/손익을 계산한다."""
    rows = []
    for h in holdings:
        sym = str(h["symbol"])
        q = quotes.get(sym, {})
        qty = float(h.get("qty", 0))
        price = q.get("price")
        currency = q.get("currency") or "KRW"
        rate = fx.get(currency, 1.0)
        value_krw = price * qty * rate if price is not None else None
        day_pl_krw = None
        if price is not None and q.get("prev_close"):
            day_pl_krw = (price - q["prev_close"]) * qty * rate
        avg = h.get("avg_price")
        return_pct = (price - avg) / avg * 100 if (avg and price is not None) else None
        rows.append({
            "symbol": sym,
            "name": h.get("name") or sym,
            "qty": qty,
            "price": price,
            "currency": currency,
            "change_pct": q.get("change_pct"),
            "avg_price": avg,
            "return_pct": return_pct,
            "value_krw": value_krw,
            "day_pl_krw": day_pl_krw,
            "stale": bool(q.get("stale") or q.get("error")),
        })
    return rows


_sources_cache: dict[str, Any] = {}


def _get_sources(names: list[str]) -> list[Any]:
    """소스 객체는 토큰/캐시를 들고 있으므로 재사용한다."""
    key = ",".join(names)
    if key not in _sources_cache:
        _sources_cache[key] = build_sources(names)
    return _sources_cache[key]


async def collect_holdings(cfg: dict[str, Any]) -> tuple[list[dict[str, Any]], dict[str, Any]]:
    names = [str(n).lower() for n in cfg["sources"]]
    items: list[dict[str, Any]] = []
    status: dict[str, Any] = {}
    if "manual" in names:
        items += manual_holdings(cfg)
        status["manual"] = {"ok": True}
    sources = _get_sources([n for n in names if n != "manual"])
    results = await asyncio.gather(*(src.get() for src in sources))
    for src, got in zip(sources, results):
        items += got
        status[src.name] = {"ok": src.last_error is None, "error": src.last_error,
                            "count": len(got)}
    return merge_holdings([h for h in items if h["qty"] > 0]), status


async def get_widget_data() -> dict[str, Any]:
    cfg = load_holdings_config()
    holdings, source_status = await collect_holdings(cfg)
    symbols = sorted({str(h["symbol"]) for h in holdings})

    async with httpx.AsyncClient(timeout=8.0, headers=_HEADERS) as client:
        results = await asyncio.gather(*(
            fetch_quote_kr(client, s) if s.endswith(".KR") else fetch_quote(client, s)
            for s in symbols))
        quotes = dict(zip(symbols, results))

        # 원화가 아닌 통화는 환율로 환산
        currencies = {q["currency"] for q in quotes.values()
                      if q.get("currency") and q["currency"] != "KRW"}
        fx: dict[str, float] = {"KRW": 1.0}
        fx_results = await asyncio.gather(
            *(fetch_quote(client, f"{c}KRW=X") for c in currencies))
        for c, q in zip(currencies, fx_results):
            if q.get("price"):
                fx[c] = q["price"]

    rows = build_rows(holdings, quotes, fx)
    total = sum(r["value_krw"] or 0 for r in rows)
    day_pl = sum(r["day_pl_krw"] or 0 for r in rows)
    prev_total = total - day_pl
    return {
        "holdings": rows,
        "total_krw": total,
        "day_pl_krw": day_pl,
        "day_pl_pct": (day_pl / prev_total * 100) if prev_total else None,
        "fx": fx,
        "is_example": cfg["_is_example"],
        "sources": source_status,
        "refresh_seconds": int(cfg["refresh_seconds"]),
        "updated_at": int(time.time()),
    }


def register_widget_routes(app: FastAPI) -> None:
    @app.get("/api/widget/holdings")
    async def widget_holdings():
        return await get_widget_data()

    @app.get("/widget", response_class=HTMLResponse)
    async def widget_page():
        return WIDGET_HTML


WIDGET_HTML = r"""<!doctype html>
<html lang="ko">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<meta name="mobile-web-app-capable" content="yes">
<meta name="apple-mobile-web-app-capable" content="yes">
<meta name="theme-color" content="#ffffff">
<title>내 종목 맵</title>
<style>
:root{
  --bg:#ffffff; --fg:#191f28; --sub:#8b95a1; --gap:4px;
  --up1:#f4505a; --up2:#d32f3c; --up3:#b4202d; --up4:#8a1421;
  --dn1:#4c9bff; --dn2:#2f78e6; --dn3:#1d58c0; --dn4:#123e8f;
  --flat:#a0a9b6; --none:#c9ced6;
}
@media (prefers-color-scheme: dark){
  :root:not([data-theme="light"]){ --bg:#101216; --fg:#f2f4f6; --sub:#8b95a1; --flat:#5d6573; --none:#3a3f47; }
}
:root[data-theme="dark"]{ --bg:#101216; --fg:#f2f4f6; --sub:#8b95a1; --flat:#5d6573; --none:#3a3f47; }
:root[data-bg="transparent"]{ --bg:transparent; }
*{box-sizing:border-box;margin:0;padding:0}
html,body{height:100%;background:var(--bg);color:var(--fg);
  font-family:-apple-system,BlinkMacSystemFont,"Pretendard","Apple SD Gothic Neo","Noto Sans KR","Malgun Gothic",sans-serif;
  -webkit-font-smoothing:antialiased;overflow:hidden}
body{display:flex;flex-direction:column;padding:max(10px,env(safe-area-inset-top)) 10px max(10px,env(safe-area-inset-bottom))}
header{display:flex;align-items:flex-end;justify-content:space-between;gap:8px;padding:2px 4px 10px}
.total{font-size:22px;font-weight:700;letter-spacing:-.3px;font-variant-numeric:tabular-nums}
.pl{font-size:14px;font-weight:600;font-variant-numeric:tabular-nums}
.meta{text-align:right;font-size:11px;color:var(--sub);line-height:1.5}
.mode{display:inline-block;border:0;border-radius:8px;padding:4px 9px;font:600 12px inherit;
  background:rgba(127,127,127,.14);color:var(--fg);cursor:pointer}
.up{color:var(--up2)} .down{color:var(--dn2)}
#map{position:relative;flex:1;min-height:0}
.tile{position:absolute;border-radius:6px;overflow:hidden;color:#fff;display:flex;flex-direction:column;
  align-items:center;justify-content:center;text-align:center;padding:4px;transition:background-color .6s}
.tile .n{font-weight:700;letter-spacing:-.3px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;max-width:100%}
.tile .p{font-weight:500;font-variant-numeric:tabular-nums;opacity:.95;margin-top:2px}
.tile .v{font-size:11px;opacity:.75;margin-top:3px;font-variant-numeric:tabular-nums}
.tile.stale::after{content:"";position:absolute;top:6px;right:6px;width:6px;height:6px;border-radius:50%;background:#ffd54a}
.notice{font-size:11px;color:var(--sub);padding:6px 4px 0;text-align:center}
.compact header,.compact .notice{display:none}
.compact{padding:0}
</style>
</head>
<body>
<header>
  <div>
    <div class="total" id="total">—</div>
    <div class="pl" id="pl">&nbsp;</div>
  </div>
  <div class="meta">
    <button class="mode" id="mode" type="button">오늘 등락</button><br>
    <span id="time">불러오는 중…</span>
  </div>
</header>
<div id="map"></div>
<div class="notice" id="notice"></div>
<script>
(() => {
  const qs = new URLSearchParams(location.search);
  if (qs.get("theme")) document.documentElement.dataset.theme = qs.get("theme");
  if (qs.get("bg")) document.documentElement.dataset.bg = qs.get("bg");
  if (qs.get("compact") === "1") document.body.classList.add("compact");

  let mode = "day";             // day: 오늘 등락률, total: 매입가 대비 수익률
  try { mode = localStorage.getItem("widget-mode") || "day"; } catch (e) {}
  let data = null, timer = null;

  const won = v => v == null ? "—" : Math.round(v).toLocaleString("ko-KR") + "원";
  const signed = (v, d = 1) => v == null ? "—" : (v > 0 ? "+" : "") + v.toFixed(d) + "%";
  const cls = v => v > 0 ? "up" : v < 0 ? "down" : "";

  function color(pct) {
    if (pct == null) return "var(--none)";
    const a = Math.abs(pct);
    if (a < 0.005) return "var(--flat)";
    const s = pct > 0 ? "up" : "dn";
    const lv = a < 1 ? 1 : a < 3 ? 2 : a < 5 ? 3 : 4;
    return `var(--${s}${lv})`;
  }

  // Squarified treemap (Bruls et al.)
  function squarify(items, x, y, w, h) {
    const out = [];
    const total = items.reduce((s, i) => s + i.value, 0);
    if (!total) return out;
    const scale = (w * h) / total;
    let rest = items.map(i => ({ ...i, area: i.value * scale }));
    const worst = (row, len) => {
      const s = row.reduce((a, r) => a + r.area, 0);
      let max = 0, min = Infinity;
      for (const r of row) { max = Math.max(max, r.area); min = Math.min(min, r.area); }
      return Math.max((len * len * max) / (s * s), (s * s) / (len * len * min));
    };
    while (rest.length) {
      const len = Math.min(w, h);
      let row = [rest[0]], i = 1;
      while (i < rest.length && worst([...row, rest[i]], len) <= worst(row, len)) row.push(rest[i++]);
      rest = rest.slice(i);
      const s = row.reduce((a, r) => a + r.area, 0);
      if (w >= h) {               // 왼쪽에 세로 열로 배치
        const cw = s / h; let cy = y;
        for (const r of row) { const rh = r.area / cw; out.push({ ...r, x, y: cy, w: cw, h: rh }); cy += rh; }
        x += cw; w -= cw;
      } else {                    // 위쪽에 가로 행으로 배치
        const rh = s / w; let cx = x;
        for (const r of row) { const rw = r.area / rh; out.push({ ...r, x: cx, y, w: rw, h: rh }); cx += rw; }
        y += rh; h -= rh;
      }
    }
    return out;
  }

  function render() {
    if (!data) return;
    const label = { kis: "한국투자", toss: "토스" };
    const errs = Object.entries(data.sources || {}).filter(([, v]) => !v.ok)
      .map(([k, v]) => `${label[k] || k} 연결 실패: ${v.error}`);
    document.getElementById("notice").textContent = errs.length ? errs.join(" · ")
      : data.is_example ? "예시 종목입니다. config/holdings.yaml 에 내 종목을 넣으세요." : "";
    const map = document.getElementById("map");
    const W = map.clientWidth, H = map.clientHeight;
    const gap = 4;
    const items = data.holdings
      .map(h => ({ ...h, value: h.value_krw || 0 }))
      .filter(h => h.value > 0)
      .sort((a, b) => b.value - a.value);
    const rects = squarify(items, 0, 0, W, H);
    map.innerHTML = "";
    for (const r of rects) {
      const pct = mode === "day" ? r.change_pct : r.return_pct;
      const el = document.createElement("div");
      el.className = "tile" + (r.stale ? " stale" : "");
      const w = Math.max(0, r.w - gap), h = Math.max(0, r.h - gap);
      Object.assign(el.style, {
        left: r.x + gap / 2 + "px", top: r.y + gap / 2 + "px",
        width: w + "px", height: h + "px", background: color(pct),
      });
      const fs = Math.max(10, Math.min(26, Math.sqrt(w * h) / 6.5));
      const share = data.total_krw ? (r.value / data.total_krw * 100).toFixed(1) + "%" : "";
      el.innerHTML =
        `<div class="n" style="font-size:${fs}px"></div>` +
        (h > fs * 2.4 ? `<div class="p" style="font-size:${fs * 0.82}px">${signed(pct, Math.abs(pct ?? 0) < 0.1 ? 2 : 1)}</div>` : "") +
        (h > fs * 4.2 && w > 70 ? `<div class="v">${share}</div>` : "");
      el.querySelector(".n").textContent = r.name;
      el.title = `${r.name} ${r.price ?? "—"} ${r.currency ?? ""}`;
      map.appendChild(el);
    }
    const t = document.getElementById("total");
    t.textContent = won(data.total_krw);
    const pl = document.getElementById("pl");
    pl.className = "pl " + cls(data.day_pl_krw);
    pl.textContent = `오늘 ${data.day_pl_krw > 0 ? "+" : ""}${won(data.day_pl_krw)} (${signed(data.day_pl_pct, 2)})`;
    document.getElementById("mode").textContent = mode === "day" ? "오늘 등락" : "총 수익률";
    const d = new Date(data.updated_at * 1000);
    document.getElementById("time").textContent =
      d.toLocaleTimeString("ko-KR", { hour: "2-digit", minute: "2-digit", second: "2-digit" }) + " 기준";
  }

  async function load() {
    try {
      const res = await fetch("/api/widget/holdings", { cache: "no-store" });
      if (!res.ok) throw new Error(res.status);
      data = await res.json();
      render();
    } catch (e) {
      document.getElementById("time").textContent = "연결 끊김 · 재시도 중";
    }
    clearTimeout(timer);
    timer = setTimeout(load, ((data && data.refresh_seconds) || 30) * 1000);
  }

  document.getElementById("mode").addEventListener("click", () => {
    mode = mode === "day" ? "total" : "day";
    try { localStorage.setItem("widget-mode", mode); } catch (e) {}
    render();
  });
  document.getElementById("map").addEventListener("click", () => document.getElementById("mode").click());
  addEventListener("resize", render);
  document.addEventListener("visibilitychange", () => { if (!document.hidden) load(); });
  load();
})();
</script>
</body>
</html>
"""
