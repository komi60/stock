package com.komi.stockmap

import android.graphics.Bitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class WidgetTest {

    @Test
    fun dataUrlFromPageUrl() {
        assertEquals("https://h.run/api/p/abc_DEF123456",
            Api.dataUrl("https://h.run/p/abc_DEF123456?compact=1#d=x"))
        assertNull(Api.dataUrl("http://h.run/p/abc"))
        assertNull(Api.dataUrl("https://h.run/"))
    }

    @Test
    fun squarifyFillsAreaProportionally() {
        val items = listOf(Item("a", 600.0, 1.0), Item("b", 300.0, -2.0), Item("c", 100.0, null), Item("zero", 0.0, 1.0))
        val rects = TreemapRenderer.squarify(items, 0f, 0f, 100f, 100f)
        assertEquals(3, rects.size)
        val byName = rects.associateBy { it.item.name }
        assertEquals(6000f, byName["a"]!!.w * byName["a"]!!.h, 1f)
        assertEquals(1000f, byName["c"]!!.w * byName["c"]!!.h, 1f)
        for (r in rects) assertTrue(r.x >= -0.01f && r.y >= -0.01f && r.x + r.w <= 100.01f && r.y + r.h <= 100.01f)
    }

    @Test
    fun smallHoldingsGetMinimumArea() {
        val w = TreemapRenderer.displayWeights(listOf(900.0, 90.0, 9.0, 1.0), minShare = 0.05)
        assertEquals(1.0, w.sum(), 1e-9)
        assertTrue(w.all { it >= 0.05 - 1e-9 })            // 모두 최소 5%
        assertTrue(w[0] > w[1])                             // 큰 종목 순서 유지
        assertEquals(0.9 / 0.99, w[0] / (w[0] + w[1]), 1e-6)  // 큰 종목끼리 비율 유지
        // 종목이 아주 많으면 최소 비중 합이 60% 를 넘지 않음
        val many = TreemapRenderer.displayWeights(List(30) { if (it == 0) 1000.0 else 1.0 }, minShare = 0.05)
        assertTrue(many[0] >= 0.4 - 1e-9)
    }

    @Test
    fun colorsFollowKoreanConvention() {
        assertEquals(0xFFF4505A.toInt(), TreemapRenderer.color(0.5))   // 소폭 상승: 밝은 빨강
        assertEquals(0xFF8A1421.toInt(), TreemapRenderer.color(6.0))   // 급등: 진한 빨강
        assertEquals(0xFF4C9BFF.toInt(), TreemapRenderer.color(-0.5))  // 소폭 하락: 밝은 파랑
        assertEquals(0xFF141618.toInt(), TreemapRenderer.color(null))  // 현금성(시세 없음): 검은색
    }

    /** 실제 서버 응답(live.json)이 있으면 그걸로 위젯 비트맵을 그려 PNG 로 저장 */
    @Test
    fun renderSampleBitmap() {
        val json = System.getenv("STOCKMAP_SAMPLE_JSON")?.let { File(it) }?.takeIf { it.exists() }?.readText()
            ?: """{"items":[{"name":"삼성전자","value_krw":9e7,"change_pct":4.5},{"name":"엔비디아","value_krw":2e7,"change_pct":-0.8}],
                 "total_krw":1.1e8,"day_pl_krw":3e6,"day_pl_pct":2.8,"updated_at":1795938793}"""
        val p = Portfolio.parse(json)
        val bmp = TreemapRenderer.render(p.withCashMode(Portfolio.CASH_GROUP), 1000, 760, 2.75f, bgOpacity = 25, tileOpacity = 85,
            outerRadiusPx = 28 * 2.75f, innerRadiusPx = 20 * 2.75f)
        assertEquals(1000, bmp.width)
        // 완전 투명 배경이면 모서리 픽셀이 투명해야 함
        val clear = TreemapRenderer.render(p, 400, 300, 2.75f, bgOpacity = 0, tileOpacity = 85)
        assertEquals(0, android.graphics.Color.alpha(clear.getPixel(2, 150)))
        // 각지게: 배경 모서리 픽셀이 칠해져 있어야 함 (둥글면 모서리는 비어 있음)
        val sq = TreemapRenderer.render(p, 400, 300, 2.75f, bgOpacity = 100, outerRadiusPx = 0f, innerRadiusPx = 0f)
        assertEquals(255, android.graphics.Color.alpha(sq.getPixel(0, 0)))
        val rd = TreemapRenderer.render(p, 400, 300, 2.75f, bgOpacity = 100, outerRadiusPx = 60f, innerRadiusPx = 20f)
        assertEquals(0, android.graphics.Color.alpha(rd.getPixel(0, 0)))
        System.getenv("STOCKMAP_SQUARE_OUT")?.let { out ->
            val shot = TreemapRenderer.render(p, 1000, 760, 2.75f, bgOpacity = 25, tileOpacity = 85, outerRadiusPx = 0f, innerRadiusPx = 0f)
            val b = Bitmap.createBitmap(1000, 760, Bitmap.Config.ARGB_8888)
            val c = android.graphics.Canvas(b)
            c.drawPaint(android.graphics.Paint().apply {
                shader = android.graphics.LinearGradient(0f, 0f, 1000f, 760f,
                    0xFF3A7BD5.toInt(), 0xFFF2A65A.toInt(), android.graphics.Shader.TileMode.CLAMP)
            })
            c.drawBitmap(shot, 0f, 0f, null)
            File(out).outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        System.getenv("STOCKMAP_HIDDEN_OUT")?.let { out ->
            val hidden = TreemapRenderer.render(p, 1000, 760, 2.75f, bgOpacity = 90, hideTotal = true,
                outerRadiusPx = 28 * 2.75f, innerRadiusPx = 20 * 2.75f)
            File(out).outputStream().use { hidden.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        System.getenv("STOCKMAP_RENDER_OUT")?.let { out ->
            // 배경화면 대신 그라데이션 위에 합성해서 투명 효과가 보이게 저장
            val shot = Bitmap.createBitmap(1000, 760, Bitmap.Config.ARGB_8888)
            val c = android.graphics.Canvas(shot)
            c.drawPaint(android.graphics.Paint().apply {
                shader = android.graphics.LinearGradient(0f, 0f, 1000f, 760f,
                    0xFF3A7BD5.toInt(), 0xFFF2A65A.toInt(), android.graphics.Shader.TileMode.CLAMP)
            })
            c.drawBitmap(bmp, 0f, 0f, null)
            File(out).outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}

@RunWith(RobolectricTestRunner::class)
class SetupTest {
    @Test
    fun normSymbolKorean() {
        assertEquals("005930.KR", Holding.normSymbol(" 005930 "))
        assertEquals("AAPL", Holding.normSymbol("aapl"))
        assertEquals("GC=F", Holding.normSymbol("GC=F"))
        assertEquals("0101N0.KR", Holding.normSymbol("0101n0"))
        assertEquals("KRW", Holding.normSymbol("KRW"))
    }

    @Test
    fun portfolioFromRealQuotes() {
        val f = System.getenv("STOCKMAP_QUOTES_JSON")?.let { File(it) }?.takeIf { it.exists() } ?: return
        val holdings = listOf(Holding("005930", "삼성전자", 10.0, null), Holding("NVDA", "", 2.0, 100.0),
            Holding("ZZZZZZ", "없는종목", 1.0, null))
        val data = org.json.JSONObject(f.readText())
        val p = Portfolio.parse(Net.portfolioFromQuotes(holdings, data))
        val q = data.getJSONObject("quotes")
        val sam = q.getJSONObject("005930.KR").getDouble("price") * 10
        val nv = q.getJSONObject("NVDA").getDouble("price") * 2 * data.getJSONObject("fx").getDouble("USD")
        assertEquals(sam + nv, p.totalKrw, 1.0)
        assertEquals("삼성전자", p.items.first { it.valueKrw == sam }.name)
        assertEquals("NVIDIA Corporation", p.items.first { it.valueKrw > 0 && it.valueKrw != sam }.name)  // 이름 비우면 자동
        assertEquals(0.0, p.items.first { it.name == "없는종목" }.valueKrw, 0.0)
    }

    @Test
    @org.robolectric.annotation.Config(qualifiers = "w411dp-h891dp-xxhdpi")
    fun setupScreenGroupsAndEdits() {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        androidx.work.testing.WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        Prefs.setPageUrl(ctx, "https://example.invalid/p/testtoken123456")
        System.getenv("STOCKMAP_SAMPLE_JSON")?.let { File(it) }?.takeIf { it.exists() }?.let { Prefs.setLastJson(ctx, it.readText()) }
        HoldingsStore.save(ctx, listOf(
            Holding("005930", "삼성전자", 10.0, 70000.0),
            Holding("NVDA", "엔비디아", 2.0, 100.0),
            Holding("GC=F", "금", 1.0, null),
            Holding("KRW", "증권사 현금", 5000000.0, null, k = "cash", d = java.time.LocalDate.now().toString()),
            Holding("KRW", "저축은행 정기예금", 3000000.0, null),  // 종류·기준일 없는 옛 데이터
            Holding("KRW", "TDF2050 펀드", 1000000.0, null, k = "fund", d = "2026-01-01"),
        ), edited = true)
        val act = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup().get()
        // 구역: 국내 1 / 해외·기타 2 / 현금성 3
        val sec = act.sections(HoldingsStore.load(ctx)!!)
        assertEquals(listOf(1, 2, 3), sec.map { it.second.size })
        // 하단 고정 '위젯에 반영' 버튼
        val found = ArrayList<android.view.View>()
        act.window.decorView.findViewsWithText(found, "위젯에 반영", android.view.View.FIND_VIEWS_WITH_TEXT)
        assertEquals(1, found.size)
        assertTrue(found[0].isEnabled)
        // 옛 데이터는 이름으로 종류 추정
        assertEquals("deposit", HoldingsStore.load(ctx)!![4].kind)
        System.getenv("STOCKMAP_SETUP_OUT")?.let { out ->
            val root = act.window.decorView
            val w = root.width.takeIf { it > 0 } ?: 1233; val h = root.height.takeIf { it > 0 } ?: 2673
            root.measure(android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(h, android.view.View.MeasureSpec.EXACTLY))
            root.layout(0, 0, w, h)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            root.draw(android.graphics.Canvas(bmp))
            File(out).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        // 현금성 편집 창 모습 저장
        System.getenv("STOCKMAP_CASHDLG_OUT")?.let { out ->
            act.editCash(4)
            val dlg = org.robolectric.shadows.ShadowDialog.getLatestDialog()
            val v = dlg.window!!.decorView
            v.measure(android.view.View.MeasureSpec.makeMeasureSpec(1100, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(0, android.view.View.MeasureSpec.UNSPECIFIED))
            v.layout(0, 0, v.measuredWidth, v.measuredHeight)
            val bmp = Bitmap.createBitmap(v.measuredWidth, v.measuredHeight, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(0xFF888888.toInt())
            v.draw(android.graphics.Canvas(bmp))
            File(out).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            dlg.dismiss()
        }
        // 현금 금액 수정 → 저장, 기준일 오늘
        act.applyEdit(3, Holding("KRW", "증권사 현금", 4000000.0, null, k = "cash", d = java.time.LocalDate.now().toString()))
        assertEquals(4000000.0, HoldingsStore.load(ctx)!![3].q, 0.0)
        // 삭제
        act.applyEdit(5, null)
        assertEquals(5, HoldingsStore.load(ctx)!!.size)
        // 추가
        act.applyEdit(null, Holding("KRW", "비상금", 1000000.0, null, k = "cash", d = "2026-11-29"))
        assertEquals("비상금", HoldingsStore.load(ctx)!!.last().n)
    }

    @Test
    fun cashModesAndShortWon() {
        val p = Portfolio(listOf(Item("삼성전자", 9e7, 1.0), Item("NH", 2e8, null, "cash"),
            Item("예금", 6e7, null, "deposit"), Item("TDF", 3e6, null, "fund")), 3.53e8, 0.0, 0.0, 0)
        val g = p.withCashMode(Portfolio.CASH_GROUP)
        assertEquals(listOf("현금·예금", "삼성전자", "TDF"), g.items.map { it.name })
        assertEquals(2.6e8, g.items[0].valueKrw, 0.0)
        val s = p.withCashMode(Portfolio.CASH_SEPARATE)
        assertEquals(listOf("삼성전자", "TDF"), s.items.map { it.name })
        assertEquals(2.6e8, s.separateCashKrw, 0.0)
        assertEquals(3.53e8, s.totalKrw, 0.0)  // 총액엔 포함
        // 현금 제외: 총액에서도 빠지고 펀드는 남음
        val x = p.forWidget(Portfolio.CASH_GROUP, excludeCash = true)
        assertEquals(listOf("삼성전자", "TDF"), x.items.map { it.name })
        assertEquals(9.3e7, x.totalKrw, 0.0)
        assertEquals(0.0, x.separateCashKrw, 0.0)
        assertEquals("2.28억", TreemapRenderer.shortWon(228000000.0))
        assertEquals("6,266만", TreemapRenderer.shortWon(62660000.0))
        assertEquals("478원", TreemapRenderer.shortWon(478.0))
    }
}

@RunWith(RobolectricTestRunner::class)
class UpdaterTest {
    @Test
    fun downloadUrlsFromPageUrl() {
        assertEquals("https://h.run/dl/abcDEF123456/", Updater.downloadPageUrl("https://h.run/p/abcDEF123456?compact=1"))
        assertEquals("https://h.run/dl/abcDEF123456/StockMap.apk", Updater.apkUrl("https://h.run/p/abcDEF123456"))
        assertNull(Updater.downloadPageUrl("https://h.run/"))
    }
}

class AutoRefreshTest {
    private fun kst(s: String) = java.time.ZonedDateTime.parse(s + "+09:00[Asia/Seoul]")

    @Test
    fun marketHoursKoreaAndUsWithDst() {
        // 한국장 (월요일 10:00 KST)
        assertTrue(AutoRefresh.isMarketOpen(kst("2026-11-30T10:00:00")))
        assertEquals(5L, AutoRefresh.intervalMinutes(kst("2026-11-30T10:00:00")))
        // 장 사이 (월 18:00 KST) → 30분
        assertEquals(30L, AutoRefresh.intervalMinutes(kst("2026-11-30T18:00:00")))
        // 미국장 겨울(서머타임 해제): 뉴욕 09:30 = KST 23:30
        assertTrue(AutoRefresh.isMarketOpen(kst("2026-11-30T23:45:00")))
        // 미국장 여름(서머타임): 뉴욕 09:30 = KST 22:30
        assertTrue(AutoRefresh.isMarketOpen(kst("2026-07-06T22:45:00")))
        assertTrue(!AutoRefresh.isMarketOpen(kst("2026-11-30T22:45:00")))
        // 주말 (일요일)
        assertTrue(!AutoRefresh.isMarketOpen(kst("2026-11-29T10:00:00")))
    }
}

@RunWith(RobolectricTestRunner::class)
class MarketTest {
    @Test
    fun parsesMarketAndBuildsTicker() {
        val json = System.getenv("STOCKMAP_MARKET_JSON")?.let { File(it) }?.takeIf { it.exists() }?.readText()
            ?: """{"futures":[{"symbol":"ES=F","name":"S&P선물","session":"futures","pct":0.41,"regular_pct":0.41}],
                  "stocks":[{"symbol":"NVDA","name":"엔비디아","session":"post","pct":-0.46,"regular_pct":0.8}],
                  "news":[{"title":"t","publisher":"p","time":1,"link":"https://x","tickers":["NVDA"]}],"updated_at":1}"""
        val m = Market.parse(json)
        assertTrue(m.futures.isNotEmpty() && m.stocks.isNotEmpty())
        val t = m.tickerItems()
        assertEquals("S&P선물", t[0].first)
        assertTrue(t.any { it.first.startsWith("NVDA") })
        System.getenv("STOCKMAP_TICKER_OUT")?.let { out ->
            val p = Portfolio.parse(File(System.getenv("STOCKMAP_SAMPLE_JSON")!!).readText()).withCashMode(Portfolio.CASH_GROUP)
            val bmp = TreemapRenderer.render(p, 1000, 760, 2.75f, bgOpacity = 25, tileOpacity = 85,
                outerRadiusPx = 28 * 2.75f, innerRadiusPx = 20 * 2.75f, ticker = t)
            val shot = Bitmap.createBitmap(1000, 760, Bitmap.Config.ARGB_8888)
            val c = android.graphics.Canvas(shot)
            c.drawPaint(android.graphics.Paint().apply {
                shader = android.graphics.LinearGradient(0f, 0f, 1000f, 760f,
                    0xFF3A7BD5.toInt(), 0xFFF2A65A.toInt(), android.graphics.Shader.TileMode.CLAMP)
            })
            c.drawBitmap(bmp, 0f, 0f, null)
            File(out).outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test
    fun parsesEventsIssuesAndLanguages() {
        val now = 1_764_460_800L  // 2025-11-30 00:00 UTC (한국 09:00)
        val json = """{"futures":[],"stocks":[{"symbol":"NVDA","name":"엔비디아","session":"regular","pct":1.0,"regular_pct":1.0,
              "issue":{"title":"엔비디아 급등","publisher":"연합","time":1,"link":"https://k","lang":"ko"}}],
            "news":[{"title":"a","publisher":"p","time":2,"link":"https://a","tickers":["NVDA"],"lang":"ko"},
                    {"title":"b","publisher":"Reuters","time":1,"link":"https://b","tickers":["NVDA"]}],
            "events":[{"symbol":"NVDA","name":"엔비디아","type":"ex_dividend","time":${now + 2 * 86400}},
                      {"symbol":"MU","name":"마이크론","type":"earnings","time":${now + 30 * 86400}}],"updated_at":1}"""
        val m = Market.parse(json)
        assertEquals("엔비디아 급등", m.stocks[0].issue?.title)
        assertEquals(listOf("ko", "en"), m.news.map { it.lang })
        assertEquals(2, m.events.size)
        assertEquals("D-2", m.events[0].dDayText(now))
        assertEquals("배당락", m.events[0].typeLabel)
        assertEquals(listOf("NVDA"), m.upcoming(7, now).map { it.symbol })  // 30일 뒤 실적은 위젯 줄에 안 붙음
    }

    @Test
    @org.robolectric.annotation.Config(qualifiers = "w411dp-h891dp-xxhdpi")
    fun setupScreenShowsMarketSection() {
        val f = System.getenv("STOCKMAP_MARKET_JSON")?.let { File(it) }?.takeIf { it.exists() } ?: return
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        androidx.work.testing.WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        Prefs.setPageUrl(ctx, "https://example.invalid/p/testtoken123456")
        Market.save(ctx, f.readText())
        HoldingsStore.save(ctx, listOf(Holding("NVDA", "엔비디아", 2.0, 100.0)), edited = true)
        val act = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val found = ArrayList<android.view.View>()
        act.window.decorView.findViewsWithText(found, "관련 뉴스", android.view.View.FIND_VIEWS_WITH_TEXT)
        assertEquals(1, found.size)
        if (Market.parse(f.readText()).events.isNotEmpty()) {
            found.clear(); act.window.decorView.findViewsWithText(found, "주요 일정", android.view.View.FIND_VIEWS_WITH_TEXT)
            assertEquals(1, found.size)
        }
        System.getenv("STOCKMAP_MARKETUI_OUT")?.let { out ->
            val root = act.window.decorView
            val w = 1233; val h = (System.getenv("STOCKMAP_SHOT_H") ?: "2673").toInt()
            root.measure(android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(h, android.view.View.MeasureSpec.EXACTLY))
            root.layout(0, 0, w, h)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            root.draw(android.graphics.Canvas(bmp))
            File(out).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
