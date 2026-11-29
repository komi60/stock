// Node 용 실행기: Cloudflare Worker(src/worker.js)를 그대로 Node HTTP 서버에서 돌린다.
// Cloudflare 외 호스팅(Ample 등)에 올릴 때 사용.  실행: node server.mjs  (PORT 기본 8080)
import { createServer } from "node:http";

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

createServer(async (req, res) => {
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
