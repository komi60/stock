// Node 용 실행기: Cloudflare Worker(src/worker.js)를 그대로 Node HTTP 서버에서 돌린다.
// Cloudflare 외 호스팅(Ample 등)에 올릴 때 사용.  실행: node server.mjs  (PORT 기본 8080)
import { createServer } from "node:http";
import { readFileSync, existsSync } from "node:fs";

// Workers 의 caches.default 대체: 메모리 캐시 (Cache-Control max-age 존중)
const store = new Map();
globalThis.caches = {
  default: {
    async match(req) {
      const hit = store.get(req.url);
      if (!hit || hit.expires < Date.now()) { store.delete(req.url); return undefined; }
      return new Response(hit.body, { status: hit.status, headers: hit.headers });
    },
    async put(req, res) {
      const m = /max-age=(\d+)/.exec(res.headers.get("cache-control") || "");
      if (!m) return;
      store.set(req.url, { body: await res.arrayBuffer(), status: res.status,
        headers: [...res.headers], expires: Date.now() + Number(m[1]) * 1000 });
      if (store.size > 2000) store.delete(store.keys().next().value);
    },
  },
};

const { default: worker } = await import("./dist/worker-single.js");
const port = Number(process.env.PORT) || 8080;

// 위젯 앱(APK) 내려받기: /dl/<토큰> (안내 페이지), /dl/<토큰>/StockMap.apk
// APK 에 개인 주소가 들어 있으므로 PRESETS 에 있는 토큰으로만 열린다.
const APK_PATH = "apk/StockMap.apk";
const VERSION_PATH = "apk/version.json";  // {"versionCode":11,"versionName":"2.0"}
const tokens = () => { try { return Object.keys(JSON.parse(process.env.PRESETS || "{}")); } catch { return []; } };
const DL_PAGE = `<!doctype html><html lang="ko"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><meta name="robots" content="noindex">
<title>내 종목 맵 위젯 설치</title><style>
body{font-family:-apple-system,"Noto Sans KR",sans-serif;max-width:520px;margin:0 auto;padding:24px 16px;color:#191f28;line-height:1.6}
h1{font-size:22px;margin:0 0 4px}.sub{color:#8b95a1;font-size:14px;margin:0 0 20px}
a.btn{display:block;text-align:center;background:#3182f6;color:#fff;text-decoration:none;font-weight:700;
padding:16px;border-radius:12px;font-size:17px;margin:16px 0 24px}
ol{padding-left:20px}li{margin:8px 0}.warn{background:#fff4e5;border-radius:10px;padding:12px;font-size:14px}
@media (prefers-color-scheme:dark){body{background:#101216;color:#f2f4f6}.warn{background:#3a2e1a}}
</style></head><body>
<h1>내 종목 맵 위젯</h1><p class="sub">갤럭시(안드로이드 10 이상) 홈 화면 위젯</p>
<a class="btn" href="StockMap.apk" download>APK 내려받기 (v2.7.1, 약 5MB)</a>
<ol>
<li>위 버튼을 누르고, 다운로드가 끝나면 알림이나 <b>내 파일 › 다운로드</b>에서 <b>StockMap.apk</b>를 누릅니다.</li>
<li>"출처를 알 수 없는 앱" 안내가 나오면 <b>설정</b> → <b>이 출처 허용</b>을 켜고 돌아와 <b>설치</b>를 누릅니다.
 (설치가 막히면 설정 › 보안 및 개인정보 보호 › <b>자동 차단</b>을 잠시 끄세요.)</li>
<li>홈 화면 빈 곳을 길게 누르고 → <b>위젯</b> → <b>내 종목 맵</b>을 끌어다 놓습니다.</li>
<li>잠시 뒤 지도가 나타납니다. 오른쪽 위 ↻ 를 누르면 바로 새로 고칩니다.</li>
</ol>
<p class="warn">이 페이지와 APK에는 내 보유 종목을 볼 수 있는 개인 주소가 들어 있습니다. 다른 사람에게 보내지 마세요.</p>
</body></html>`;

createServer(async (req, res) => {
  const dl = (req.url || "").split("?")[0].match(/^\/dl\/([A-Za-z0-9_-]{12,64})(\/StockMap\.apk|\/version\.json|\/)?$/);
  if (dl && tokens().includes(dl[1])) {
    if (!dl[2]) {  // 상대 경로(StockMap.apk)가 맞게 풀리도록 끝에 / 를 붙여 이동
      res.writeHead(301, { location: `/dl/${dl[1]}/` }).end();
    } else if (dl[2] === "/") {
      res.writeHead(200, { "content-type": "text/html; charset=utf-8", "cache-control": "private, no-store",
        "x-robots-tag": "noindex", "referrer-policy": "no-referrer" }).end(DL_PAGE);
    } else if (dl[2] === "/version.json") {  // 앱이 새 버전 있는지 확인할 때 씀
      const v = existsSync(VERSION_PATH) ? readFileSync(VERSION_PATH, "utf8") : "{}";
      res.writeHead(200, { "content-type": "application/json; charset=utf-8", "cache-control": "no-store" }).end(v);
    } else if (existsSync(APK_PATH)) {
      const apk = readFileSync(APK_PATH);
      res.writeHead(200, { "content-type": "application/vnd.android.package-archive",
        "content-disposition": 'attachment; filename="StockMap.apk"',
        "content-length": apk.length, "cache-control": "private, no-store" }).end(apk);
    } else {
      res.writeHead(404).end("APK 없음");
    }
    return;
  }
  try {
    const url = `http://${req.headers.host || "localhost"}${req.url}`;
    const pending = [];
    const response = await worker.fetch(new Request(url, { method: req.method, headers: req.headers }),
      { PRESETS: process.env.PRESETS }, { waitUntil: p => pending.push(p) });
    res.writeHead(response.status, Object.fromEntries(response.headers));
    res.end(Buffer.from(await response.arrayBuffer()));
    await Promise.allSettled(pending);
  } catch (e) {
    console.error(e);
    res.writeHead(500, { "content-type": "text/plain" }).end("error");
  }
}).listen(port, () => console.log(`my-stock-map on :${port}`));
