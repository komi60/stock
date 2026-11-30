# 내 종목 맵 — 갤럭시(안드로이드) 홈 화면 위젯 앱

배경화면에 보유 종목 트리맵을 띄우는 위젯. 크기 = 원화 평가금액, 색 = 오늘 등락률(빨강 상승 / 파랑 하락).

- 데이터: 개인 주소(`https://…/p/<토큰>`)의 서버(`widget-cloud`)에서 `/api/p/<토큰>` 으로 보유 종목+시세를 받아 그린다.
- 갱신: 15분마다 자동(안드로이드가 허용하는 최소 주기), 위젯 오른쪽 위 ↻ 를 누르면 즉시.
- 위젯을 누르면 앱이 열리고, 앱은 개인 주소의 전체 페이지를 보여 준다.
- Android 10 이상.
- 새 버전 알림(v2.0+): 앱을 열 때와 위젯 갱신 때(12시간마다) `/dl/<토큰>/version.json` 과 비교해서 알려 준다.
  새 APK 를 올릴 때 `apk/version.json` 의 versionCode 를 같이 올려야 한다.

## 빌드
```bash
export ANDROID_HOME=/path/to/android-sdk
export STOCKMAP_KEYSTORE=/path/stockmap.keystore STOCKMAP_KEYSTORE_PASSWORD=...
./gradlew assembleRelease -PstockMapUrl="https://my-stock-map.ample.run/p/<토큰>"
# → app/build/outputs/apk/release/app-release.apk
```
`-PstockMapUrl` 를 빼면 앱을 처음 열 때 주소를 입력받는다. 개인 주소·키스토어는 저장소에 넣지 않는다.

## 테스트 (Robolectric, 실제 위젯 비트맵 렌더링 포함)
```bash
ROBOLECTRIC_DEPS_DIR=/path/with/android-all-instrumented-jar \
STOCKMAP_SAMPLE_JSON=sample.json STOCKMAP_RENDER_OUT=out.png ./gradlew testReleaseUnitTest
```
