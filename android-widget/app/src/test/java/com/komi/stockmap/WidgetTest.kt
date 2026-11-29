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
    fun colorsFollowKoreanConvention() {
        assertEquals(0xFFF4505A.toInt(), TreemapRenderer.color(0.5))   // 소폭 상승: 밝은 빨강
        assertEquals(0xFF8A1421.toInt(), TreemapRenderer.color(6.0))   // 급등: 진한 빨강
        assertEquals(0xFF4C9BFF.toInt(), TreemapRenderer.color(-0.5))  // 소폭 하락: 밝은 파랑
    }

    /** 실제 서버 응답(live.json)이 있으면 그걸로 위젯 비트맵을 그려 PNG 로 저장 */
    @Test
    fun renderSampleBitmap() {
        val json = System.getenv("STOCKMAP_SAMPLE_JSON")?.let { File(it) }?.takeIf { it.exists() }?.readText()
            ?: """{"items":[{"name":"삼성전자","value_krw":9e7,"change_pct":4.5},{"name":"엔비디아","value_krw":2e7,"change_pct":-0.8}],
                 "total_krw":1.1e8,"day_pl_krw":3e6,"day_pl_pct":2.8,"updated_at":1795938793}"""
        val p = Portfolio.parse(json)
        val bmp = TreemapRenderer.render(p, 1000, 760, 2.75f)
        assertEquals(1000, bmp.width)
        System.getenv("STOCKMAP_RENDER_OUT")?.let { out ->
            File(out).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
