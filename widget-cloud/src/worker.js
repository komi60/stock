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
    if (url.pathname === "/" || url.pathname === "/index.html") return page(PAGE);
    // 개인 전용 주소: /p/<비밀토큰> → 환경변수 PRESETS 에 저장된 보유 종목을 미리 채운 페이지
    const m = url.pathname.match(/^\/p\/([A-Za-z0-9_-]{12,64})\/?$/);
    if (m) {
      const preset = loadPresets(env)[m[1]];
      if (!preset) return new Response("Not found", { status: 404 });
      const inject = `<script>window.__PRESET__=${JSON.stringify(preset).replace(/</g, "\\u003c")};</script>`;
      return page(PAGE.replace("</head>", inject + "</head>"), true);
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

  const out = {};
  await Promise.all(symbols.map(async s => {
    out[s] = s.endsWith(".KR") ? await quoteKR(s.slice(0, -3), ctx) : await quote(s, ctx);
  }));

  const currencies = [...new Set(Object.values(out).map(q => q && q.currency)
    .filter(c => c && c !== "KRW"))];
  const fx = { KRW: 1 };
  await Promise.all(currencies.map(async c => {
    const q = await quote(`${c}KRW=X`, ctx);
    if (q && q.price) fx[c] = q.price;
  }));

  return json({ quotes: out, fx, updated_at: Math.floor(Date.now() / 1000) });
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
