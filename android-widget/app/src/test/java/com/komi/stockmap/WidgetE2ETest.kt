package com.komi.stockmap

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/**
 * '위젯에 반영' 끝까지: 실제 서버(STOCKMAP_E2E_URL)에서 시세를 받아 → lastJson 저장 → 위젯 RemoteViews 갱신.
 * 환경변수가 없으면 건너뜀 (CI 에서는 네트워크 없이 통과).
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class WidgetE2ETest {
    @Test
    fun applyButtonUpdatesWidget() {
        val url = System.getenv("STOCKMAP_E2E_URL") ?: return
        val ctx = RuntimeEnvironment.getApplication()
        androidx.work.testing.WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        Prefs.setPageUrl(ctx, url)
        val awm = AppWidgetManager.getInstance(ctx)
        val shadow = shadowOf(awm)
        // 큰 위젯(4x6 정도)으로 설치된 상태
        val id = shadow.createWidget(StockMapWidget::class.java, R.layout.widget)
        shadow.setAlwaysRecreateViewsDuringUpdate(true)
        awm.updateAppWidgetOptions(id, Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 380); putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 400)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 600); putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 700)
        })
        assertEquals(1, awm.getAppWidgetIds(ComponentName(ctx, StockMapWidget::class.java)).size)

        val act = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        // 서버 목록 불러오기 기다림
        val deadline = System.currentTimeMillis() + 20000
        while (System.currentTimeMillis() < deadline && HoldingsStore.load(ctx) == null) {
            Thread.sleep(200); ShadowLooper.idleMainLooper()
        }
        val before = Prefs.lastJson(ctx)
        act.applyToWidget(showResult = true)
        val end = System.currentTimeMillis() + 30000
        while (System.currentTimeMillis() < end && Prefs.lastJson(ctx) == before) {
            Thread.sleep(200); ShadowLooper.idleMainLooper()
        }
        ShadowLooper.idleMainLooper()
        val json = Prefs.lastJson(ctx)
        assertNotNull("반영 후 시세 데이터가 저장돼야 함", json)
        val p = Portfolio.parse(json!!)
        println("E2E: items=${p.items.size} total=${p.totalKrw.toLong()}")
        assertTrue(p.items.isNotEmpty())

        // 위젯 RemoteViews 가 실제로 갱신됐는지: 뷰를 펼쳐서 지도 이미지 확인
        val v = shadow.getViewFor(id)
        assertNotNull(v)
        val img = v.findViewById<android.widget.ImageView>(R.id.map)
        val bmp = (img.drawable as android.graphics.drawable.BitmapDrawable).bitmap
        println("E2E: widget bitmap ${bmp.width}x${bmp.height} = ${bmp.byteCount / 1024}KB")
        assertTrue("위젯 그림은 ${StockMapWidget.MAX_BITMAP_BYTES} 바이트 이하", bmp.byteCount <= StockMapWidget.MAX_BITMAP_BYTES)
        // 반영 결과 문구
        println("E2E: status shown = " + act.window.decorView.let { root ->
            val found = ArrayList<android.view.View>(); root.findViewsWithText(found, "반영했어요", android.view.View.FIND_VIEWS_WITH_TEXT)
            (found.firstOrNull() as? android.widget.TextView)?.text })
        val placeholder = v.findViewById<android.view.View>(R.id.placeholder)
        assertEquals(android.view.View.GONE, placeholder.visibility)
        System.getenv("STOCKMAP_E2E_OUT")?.let { out ->
            java.io.File(out).outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
