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
        val bmp = TreemapRenderer.render(p, 1000, 760, 2.75f, bgOpacity = 25, tileOpacity = 85,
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
    fun setupScreenShowsSavedHoldingsAndSaves() {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        androidx.work.testing.WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        Prefs.setPageUrl(ctx, "https://example.invalid/p/testtoken123456")
        HoldingsStore.save(ctx, listOf(Holding("005930", "삼성전자", 523.0, null), Holding("NVDA", "엔비디아", 80.0, 120.5)), edited = true)
        val act = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val root = act.window.decorView
        root.measure(android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(1500, android.view.View.MeasureSpec.EXACTLY))
        root.layout(0, 0, 1080, 1500)
        System.getenv("STOCKMAP_SETUP_OUT")?.let { out ->
            val bmp = Bitmap.createBitmap(1080, 1500, Bitmap.Config.ARGB_8888)
            root.draw(android.graphics.Canvas(bmp))
            File(out).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        // 수량 바꿔서 저장 → 휴대폰 저장소에 반영
        val content = act.findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0) as android.view.ViewGroup
        val scroll = (0 until content.childCount).map { content.getChildAt(it) }.first { it is android.widget.ScrollView } as android.widget.ScrollView
        val rows = scroll.getChildAt(0) as android.view.ViewGroup
        assertEquals(2, rows.childCount)
        ((rows.getChildAt(0) as android.view.ViewGroup).getChildAt(2) as android.widget.EditText).setText("600")
        val buttons = content.getChildAt(content.childCount - 1) as android.view.ViewGroup
        (buttons.getChildAt(1) as android.widget.Button).performClick()
        val saved = HoldingsStore.load(ctx)!!
        assertEquals(600.0, saved[0].q, 0.0)
        assertEquals(120.5, saved[1].a!!, 0.0)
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
