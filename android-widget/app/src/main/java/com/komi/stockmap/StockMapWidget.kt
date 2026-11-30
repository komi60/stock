package com.komi.stockmap

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Constraints
import java.util.concurrent.TimeUnit
import kotlin.math.min
import kotlin.math.roundToInt

class StockMapWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        // 마지막 데이터로 즉시 그리고, 새 시세를 받아 온다
        drawAll(context)
        refreshNow(context)
        schedulePeriodic(context)
        AutoRefresh.scheduleNext(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        draw(context, manager, id)  // 크기 바뀌면 다시 그리기 (네트워크 없이)
    }

    override fun onEnabled(context: Context) {
        schedulePeriodic(context)
        AutoRefresh.scheduleNext(context)
    }

    override fun onDisabled(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(PERIODIC)
        AutoRefresh.cancel(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            drawAll(context, message = "갱신 중…")
            refreshNow(context)
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.komi.stockmap.REFRESH"
        private const val PERIODIC = "stockmap-periodic"
        private const val ONCE = "stockmap-once"

        fun refreshNow(context: Context) {
            val req = OneTimeWorkRequestBuilder<RefreshWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(ONCE, ExistingWorkPolicy.REPLACE, req)
        }

        /** 안드로이드가 허용하는 최소 주기(15분)로 자동 갱신 */
        fun schedulePeriodic(context: Context) {
            val req = PeriodicWorkRequestBuilder<RefreshWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.KEEP, req)
        }

        /** 결과: 홈 화면 위젯 수, 갱신 성공 수, 마지막 오류 */
        data class DrawResult(val widgets: Int, val updated: Int, val error: String?)

        fun drawAll(context: Context, message: String? = null): DrawResult {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, StockMapWidget::class.java))
            var ok = 0
            var err: String? = null
            for (id in ids) {
                // 큰 위젯은 그림이 커서 갱신이 거부될 수 있음 → 실패하면 해상도를 줄여 다시 시도
                var quality = 1f
                for (attempt in 0 until 4) {
                    try {
                        draw(context, manager, id, message, quality); ok++; err = null; break
                    } catch (e: Exception) {
                        err = "${e.javaClass.simpleName}: ${e.message?.take(120)}"
                        quality *= 0.6f
                    }
                }
            }
            context.getSharedPreferences("stockmap", Context.MODE_PRIVATE).edit()
                .putString("last_widget_error", err).apply()
            return DrawResult(ids.size, ok, err)
        }

        /** 위젯 그림 최대 크기: 화면 크기 한도와 별개로 3.5MB (≈ 92만 화소) 이하 — 너무 크면 홈 화면이 갱신을 버림 */
        const val MAX_BITMAP_BYTES = 3_500_000

        /**
         * 모서리 반지름(비트맵 픽셀). 휴대폰 홈 화면이 위젯 바깥을 항상 둥글게 자르므로,
         * 바깥은 그 시스템 곡률, 종목 칸은 같은 계열의 안쪽 곡률을 써서 모양을 통일한다.
         */
        fun cornerRadii(context: Context, scale: Float): Pair<Float, Float> {
            val res = context.resources
            val density = res.displayMetrics.density
            val outer = if (Build.VERSION.SDK_INT >= 31)
                res.getDimension(android.R.dimen.system_app_widget_background_radius) else 16 * density
            val inner = if (Build.VERSION.SDK_INT >= 31)
                res.getDimension(android.R.dimen.system_app_widget_inner_radius) else 8 * density
            return outer * scale to inner * scale
        }

        fun draw(context: Context, manager: AppWidgetManager, id: Int, message: String? = null, quality: Float = 1f) {
            val views = RemoteViews(context.packageName, R.layout.widget)
            val density = context.resources.displayMetrics.density
            val opts = manager.getAppWidgetOptions(id)
            // 세로 화면 기준: 가로=minWidth, 세로=maxHeight (dp)
            var wDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
            var hDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 180)
            if (wDp <= 0) wDp = 250
            if (hDp <= 0) hDp = 180
            // 휴대폰 실제 해상도로 그리되, 위젯 비트맵 메모리 한도(화면 크기 x 1.5)를 넘지 않게
            val dm = context.resources.displayMetrics
            val limit = minOf(dm.widthPixels.toFloat() * dm.heightPixels * 1.2f, MAX_BITMAP_BYTES / 4f * 0.97f) * quality  // 반올림 여유
            val full = wDp * density * hDp * density
            val scale = min(1f, kotlin.math.sqrt(limit / full))
            val d = density * scale
            val wPx = (wDp * d).roundToInt()
            val hPx = (hDp * d).roundToInt()

            val (outerR, innerR) = cornerRadii(context, scale)
            // 새 버전이 있으면 시각 자리에 표시 (다른 안내가 있으면 그게 먼저)
            val note = message ?: Updater.availableName(context)?.let { "새 버전 있음" }

            val json = Prefs.lastJson(context)
            val portfolio = json?.let { runCatching { Portfolio.parse(it) }.getOrNull() }
                ?.forWidget(Prefs.cashMode(context), Prefs.excludeCash(context))
            val noUrl = Api.dataUrl(Prefs.pageUrl(context)) == null
            if (portfolio == null) {
                views.setViewVisibility(R.id.placeholder, View.VISIBLE)
                views.setTextViewText(R.id.placeholder,
                    if (noUrl) "앱을 열어 내 주소를 넣어 주세요" else (message ?: "불러오는 중…"))
                views.setImageViewBitmap(R.id.map, TreemapRenderer.render(null, wPx, hPx, d, "",
                    Prefs.bgOpacity(context), Prefs.tileOpacity(context), outerR, innerR, Prefs.hideTotal(context),
                    if (Prefs.showTicker(context)) Market.load(context)?.tickerItems() else null))
            } else {
                views.setViewVisibility(R.id.placeholder, View.GONE)
                views.setImageViewBitmap(R.id.map, TreemapRenderer.render(portfolio, wPx, hPx, d, note,
                    Prefs.bgOpacity(context), Prefs.tileOpacity(context), outerR, innerR, Prefs.hideTotal(context),
                    if (Prefs.showTicker(context)) Market.load(context)?.tickerItems() else null))
            }

            // 지도 누르면 앱 열기, 오른쪽 위 버튼은 즉시 새로고침
            val open = PendingIntent.getActivity(context, 0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            views.setOnClickPendingIntent(R.id.map, open)
            views.setOnClickPendingIntent(R.id.placeholder, open)
            val refresh = PendingIntent.getBroadcast(context, 1,
                Intent(context, StockMapWidget::class.java).setAction(ACTION_REFRESH),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            views.setOnClickPendingIntent(R.id.refresh, refresh)

            manager.updateAppWidget(id, views)
        }
    }
}
