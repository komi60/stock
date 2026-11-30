// Cloudflare 대시보드 편집기에 그대로 붙여 넣을 수 있는 단일 파일 생성
import { readFileSync, writeFileSync, mkdirSync } from "node:fs";
const page = readFileSync("src/page.html", "utf8");
const worker = readFileSync("src/worker.js", "utf8")
  .replace('import PAGE from "./page.html";', `const PAGE = ${JSON.stringify(page)};`);
mkdirSync("dist", { recursive: true });
writeFileSync("dist/worker-single.js", "// 자동 생성: node build-single.mjs\n" + worker);
console.log("dist/worker-single.js", worker.length, "bytes");
