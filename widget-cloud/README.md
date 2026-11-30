# 내 종목 맵 (Cloudflare Worker 버전)

PC·증권사 키 없이 휴대폰에서 바로 보는 보유 종목 트리맵.

- 보유 종목은 **휴대폰 브라우저에만 저장**됩니다 (서버에 저장 안 함).
- 시세는 공개 정보(Yahoo Finance)를 이 Worker 가 대신 받아 줍니다 (브라우저 직접 조회는 CORS 로 막힘). 15초 캐시.
- 사각형 크기 = 원화 평가금액, 색 = 오늘 등락률 (빨강 상승 / 파랑 하락). 탭하면 평단 대비 수익률.

## 쓰는 법
1. 배포된 주소를 휴대폰에서 열고 → 편집 → 종목코드(국내 6자리 / 미국 티커)·수량·평단 입력 → 저장
2. 브라우저 메뉴 → "홈 화면에 추가"
3. 위젯 앱(웹페이지 위젯)에 넣을 때는 편집 화면의 **링크 복사** → 그 링크를 붙여 넣기
   (위젯 앱은 브라우저와 저장공간이 달라서, 링크 안에 종목 목록이 담겨 있습니다)
   - `?compact=1` 합계 숨기고 사각형만, `?theme=dark`, `?bg=transparent`

## 현재 배포
- https://my-stock-map.ample.run (Ample, `server.mjs` 로 같은 Worker 코드를 Node 에서 실행)
- 다시 올릴 때: `node build-single.mjs` 후 `server.mjs`, `package.json`, `dist/worker-single.js` 를 Ample 에 배포

## 배포 (Cloudflare, 토큰 없이 대시보드에 붙여 넣기)
1. https://dash.cloudflare.com 로그인 → **Workers & Pages** → **Create** → **Start with Hello World!** → 이름 `my-stock-map` → **Deploy**
2. **Edit code** → 왼쪽 `worker.js` 내용을 전부 지우고 [`dist/worker-single.js`](dist/worker-single.js) 내용을 붙여 넣기 → **Deploy**
3. 나오는 주소(`https://my-stock-map.<계정>.workers.dev`)를 휴대폰에서 열기

`src/` 를 고친 뒤에는 `node build-single.mjs` 로 `dist/worker-single.js` 를 다시 만듭니다.

## 개발 / 배포 (CLI)
```bash
npm install
npx wrangler dev      # http://127.0.0.1:8787
npx wrangler deploy   # CLOUDFLARE_API_TOKEN 필요 ("Edit Cloudflare Workers" 템플릿)
```
