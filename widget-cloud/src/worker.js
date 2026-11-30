// 내 종목 맵 — Cloudflare Worker
//
//  GET /                      위젯 페이지 (보유 종목은 휴대폰 브라우저에 저장, 서버에는 저장 안 함)
//  GET /api/quotes?s=AAPL,005930.KR
//                             공개 시세 중계 (Yahoo Finance). 브라우저가 직접 못 가져오는(CORS) 시세를 대신 받아 줌
//
// 증권사 키·계좌 정보는 전혀 다루지 않는다.

import PAGE from "./page.html";

const YAHOO = "https://query1.finance.yahoo.com/v8/finance/chart/";
const CACHE_SECONDS = 15;
const MAX_SYMBOLS = 40;
const SYMBOL_RE = /^[A-Z0-9.\-=^]{1,20}$/;

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);
    if (url.pathname === "/api/quotes") return quotes(url, ctx);
    if (url.pathname === "/api/market") return market(url, ctx);
    if (url.pathname === "/" || url.pathname === "/index.html") return page(PAGE);
    // 개인 전용 주소: /p/<비밀토큰> → 환경변수 PRESETS 에 저장된 보유 종목을 미리 채운 페이지
    const m = url.pathname.match(/^\/p\/([A-Za-z0-9_-]{12,64})\/?$/);
    if (m) {
      const preset = loadPresets(env)[m[1]];
      if (!preset) return new Response("Not found", { status: 404 });
      const inject = `<script>window.__PRESET__=${JSON.stringify(preset).replace(/</g, "\\u003c")};</script>`;
      return page(PAGE.replace("</head>", inject + "</head>"), true);
    }
    const api = url.pathname.match(/^\/api\/p\/([A-Za-z0-9_-]{12,64})(\/holdings)?$/);
    if (api) {
      const preset = loadPresets(env)[api[1]];
      if (!preset) return json({ error: "not found" }, 404);
      // /holdings: 서버에 넣어 둔 종목 목록 그대로 (앱 편집 화면의 초기값)
      if (api[2]) return json({ holdings: preset });
      return json(await portfolio(preset, ctx));
    }
    return new Response("Not found", { status: 404 });
  },
};

function page(html, isPrivate = false) {
  return new Response(html, {
    headers: {
      "content-type": "text/html; charset=utf-8",
      "cache-control": isPrivate ? "private, no-store" : "no-cache",
      ...(isPrivate ? { "x-robots-tag": "noindex", "referrer-policy": "no-referrer" } : {}),
    },
  });
}

function loadPresets(env) {
  try { return JSON.parse((env && env.PRESETS) || "{}"); } catch { return {}; }
}

async function quotes(url, ctx) {
  const symbols = [...new Set((url.searchParams.get("s") || "")
    .split(",").map(s => s.trim().toUpperCase()).filter(Boolean))];
  if (!symbols.length || symbols.length > MAX_SYMBOLS || !symbols.every(s => SYMBOL_RE.test(s))) {
    return json({ error: "s 파라미터: 쉼표로 구분한 심볼 1~40개" }, 400);
  }
  return json({ ...(await getQuotes(symbols, ctx)), updated_at: Math.floor(Date.now() / 1000) });
}

async function getQuotes(symbols, ctx) {
  const out = {};
  await Promise.all(symbols.map(async s => {
    // KRW: 시세 없는 자산(현금·예금·펀드). 수량 = 원화 금액, 등락 없음(회색)
    if (s === "KRW") { out[s] = { symbol: "KRW", price: 1, prev_close: 1, change_pct: null, currency: "KRW", name: "현금" }; return; }
    out[s] = s.endsWith(".KR") ? await quoteKR(s.slice(0, -3), ctx) : await quote(s, ctx);
  }));
  const currencies = [...new Set(Object.values(out).map(q => q && q.currency)
    .filter(c => c && c !== "KRW"))];
  const fx = { KRW: 1 };
  await Promise.all(currencies.map(async c => {
    const q = await quote(`${c}KRW=X`, ctx);
    if (q && q.price) fx[c] = q.price;
  }));
  return { quotes: out, fx };
}

const normSymbol = raw => {
  const s = String(raw || "").trim().toUpperCase();
  // 국내 종목코드: 6자리 숫자, 또는 신규 ETF 처럼 숫자로 시작하는 6자리 영숫자 (예: 0101N0)
  return /^\d[0-9A-Z]{4}\d$/.test(s) && /\d{2}/.test(s) ? s + ".KR" : s;
};

// 현금성 자산 종류 추정 (k 가 없을 때)
const guessKind = n => /예금|적금|저축/.test(n) ? "deposit"
  : /TDF|펀드|투자신탁|채권|채|퀄리티|증권/.test(n) ? "fund"
  : /현금|CMA|MMF|예수금|RP/.test(n) ? "cash" : "etc";

// 위젯 앱용: 보유 종목 + 시세를 합쳐 원화 평가금액/등락까지 계산해서 돌려준다
async function portfolio(holdings, ctx) {
  const symbols = [...new Set(holdings.map(h => normSymbol(h.s)))].filter(s => SYMBOL_RE.test(s));
  const { quotes: qs, fx } = await getQuotes(symbols, ctx);
  const items = holdings.map(h => {
    const q = qs[normSymbol(h.s)];
    const rate = q ? fx[q.currency] : undefined;
    const ok = q && q.price != null && rate != null;
    return {
      name: h.n || (q && q.name) || h.s,
      kind: h.s === "KRW" ? (h.k || guessKind(h.n || "")) : null,  // 시세 없는 자산 종류
      value_krw: ok ? q.price * h.q * rate : 0,
      day_pl_krw: ok && q.prev_close ? (q.price - q.prev_close) * h.q * rate : 0,
      change_pct: q ? q.change_pct : null,
      return_pct: h.a && q && q.price != null ? (q.price - h.a) / h.a * 100 : null,
    };
  }).sort((a, b) => b.value_krw - a.value_krw);
  const total = items.reduce((s, i) => s + i.value_krw, 0);
  const dayPl = items.reduce((s, i) => s + i.day_pl_krw, 0);
  return {
    items, total_krw: total, day_pl_krw: dayPl,
    day_pl_pct: total - dayPl ? dayPl / (total - dayPl) * 100 : null,
    updated_at: Math.floor(Date.now() / 1000),
  };
}

// 시장을 모르는 국내 6자리 코드: 코스피(.KS) → 코스닥(.KQ) 순으로 시도.
// 시장을 잘못 붙이면 Yahoo 가 엉뚱한 MUTUALFUND 항목(다른 가격)을 돌려주므로 거래소·종류를 확인한다.
const KR_EXCHANGE = { ".KS": "KSC", ".KQ": "KOE" };
async function quoteKR(code, ctx) {
  for (const suffix of [".KS", ".KQ"]) {
    const q = await quote(code + suffix, ctx);
    if (q && q.price != null && q.exchange === KR_EXCHANGE[suffix]
        && (q.type === "EQUITY" || q.type === "ETF")) return q;
  }
  return null;
}

async function quote(symbol, ctx) {
  const target = `${YAHOO}${encodeURIComponent(symbol)}?range=1d&interval=1d`;
  const cache = caches.default;
  const key = new Request(target);
  let res = await cache.match(key);
  if (!res) {
    const upstream = await fetch(target, { headers: { "user-agent": "Mozilla/5.0 (stock-widget)" } });
    if (!upstream.ok) return null;
    res = new Response(upstream.body, upstream);
    res.headers.set("cache-control", `public, max-age=${CACHE_SECONDS}`);
    ctx.waitUntil(cache.put(key, res.clone()));
  }
  try {
    const meta = (await res.json()).chart.result[0].meta;
    const price = meta.regularMarketPrice;
    const prev = meta.chartPreviousClose ?? meta.previousClose;
    return {
      symbol,
      price,
      prev_close: prev,
      change_pct: price != null && prev ? (price - prev) / prev * 100 : null,
      currency: meta.currency || "KRW",
      exchange: meta.exchangeName,
      type: meta.instrumentType,
      name: meta.shortName || meta.longName || symbol,
    };
  } catch {
    return null;
  }
}

// ─── 미국장: 프리·애프터 추세 + 관련 뉴스 ───────────────────────

// 국내 보유 종목 → 같이 봐야 할 미국 종목
const US_RELATED = {
  "005930": ["MU"], "000660": ["MU"],  // 메모리: 마이크론
  "373220": ["TSLA"],                   // 2차전지: 테슬라
  "0101N0": ["VRT"],                    // AI 전력 인프라: 버티브
};
const US_NAMES = { NVDA: "엔비디아", TSLA: "테슬라", MU: "마이크론", VRT: "버티브", QQQ: "QQQ", SCHD: "SCHD",
  SPCX: "스페이스X", MSFT: "마이크로소프트", META: "메타", AAPL: "애플", AVGO: "브로드컴", AMD: "AMD" };
const FUTURES = [["ES=F", "S&P선물"], ["NQ=F", "나스닥선물"]];

async function cachedJson(target, seconds, ctx) {
  const cache = caches.default;
  const key = new Request(target);
  let res = await cache.match(key);
  if (!res) {
    const up = await fetch(target, { headers: { "user-agent": "Mozilla/5.0 (stock-widget)" } });
    if (!up.ok) return null;
    res = new Response(up.body, up);
    res.headers.set("cache-control", `public, max-age=${seconds}`);
    ctx.waitUntil(cache.put(key, res.clone()));
  }
  try { return await res.json(); } catch { return null; }
}

/** 미국 종목의 지금 세션(프리/정규/애프터)과 등락. 정규장 밖이면 시간외 마지막 체결 기준 */
async function usSession(symbol, ctx) {
  const d = await cachedJson(`${YAHOO}${encodeURIComponent(symbol)}?range=1d&interval=5m&includePrePost=true`, 60, ctx);
  const r = d && d.chart && d.chart.result && d.chart.result[0];
  if (!r) return null;
  const m = r.meta, tp = m.currentTradingPeriod || {};
  const ts = r.timestamp || [], cl = (r.indicators.quote[0] || {}).close || [];
  const reg = m.regularMarketPrice, prev = m.chartPreviousClose ?? m.previousClose;
  const now = Date.now() / 1000;
  let last = null;
  for (let i = ts.length - 1; i >= 0; i--) if (cl[i] != null) { last = [ts[i], cl[i]]; break; }
  const inR = p => p && now >= p.start && now < p.end;
  let session = "closed", price = reg, base = prev;
  if (symbol.endsWith("=F")) {
    session = "futures"; price = reg; base = prev;
  } else if (inR(tp.regular)) {
    session = "regular"; price = last ? last[1] : reg; base = prev;
  } else if (inR(tp.pre)) {
    session = "pre"; price = last && last[0] >= tp.pre.start ? last[1] : reg; base = reg;
  } else if (last && tp.regular && last[0] >= tp.regular.end) {
    session = "post"; price = last[1]; base = reg;  // 애프터(장 마감 후 마지막 시간외 체결)
  }
  return {
    symbol, name: US_NAMES[symbol] || FUTURES.find(f => f[0] === symbol)?.[1] || symbol,
    session, price, regular_price: reg,
    regular_pct: reg != null && prev ? (reg - prev) / prev * 100 : null,
    pct: price != null && base ? (price - base) / base * 100 : null,
    time: last ? last[0] : m.regularMarketTime,
  };
}

async function usNews(symbols, ctx) {
  const lists = await Promise.all(symbols.map(s =>
    cachedJson(`https://query2.finance.yahoo.com/v1/finance/search?q=${encodeURIComponent(s)}&quotesCount=0&newsCount=4`, 600, ctx)));
  const seen = new Set(), out = [];
  lists.forEach((d, i) => (d && d.news || []).forEach(n => {
    if (!n.title || seen.has(n.title)) return;
    seen.add(n.title);
    const rel = (n.relatedTickers || []).filter(t => symbols.includes(t));
    out.push({ title: n.title, publisher: n.publisher, time: n.providerPublishTime, link: n.link,
      tickers: rel.length ? rel : [symbols[i]] });
  }));
  return out.sort((a, b) => b.time - a.time).slice(0, 12);
}

/** /api/market?s=<보유 종목 코드들> → 선물·관련 미국 종목 세션 등락 + 뉴스 */
async function market(url, ctx) {
  const held = (url.searchParams.get("s") || "").split(",").map(s => s.trim().toUpperCase()).filter(Boolean).slice(0, 60);
  const us = new Set();
  for (const s of held) {
    if (/^[A-Z]{1,5}$/.test(s) && s !== "KRW") us.add(s);       // 직접 보유한 미국 종목
    (US_RELATED[s] || []).forEach(t => us.add(t));                // 국내 종목과 연관된 미국 종목
  }
  const tickers = [...us].slice(0, 12);
  const [fut, stocks, news] = await Promise.all([
    Promise.all(FUTURES.map(f => usSession(f[0], ctx))),
    Promise.all(tickers.map(t => usSession(t, ctx))),
    usNews(tickers.filter(t => !["QQQ", "SCHD"].includes(t)).slice(0, 8), ctx),
  ]);
  return json({ futures: fut.filter(Boolean), stocks: stocks.filter(Boolean), news,
    updated_at: Math.floor(Date.now() / 1000) });
}

function json(body, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "access-control-allow-origin": "*",
      "cache-control": "no-store",
    },
  });
}
