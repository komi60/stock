package com.komi.stockmap

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * 자동 갱신 (v2.5)
 * - 장중(한국장 09:00~15:30 KST, 미국장 09:30~16:00 뉴욕시각·서머타임 자동)에는 5분, 그 외 30분마다
 * - 휴대폰이 대기 중이어도 울리는 알람(setAndAllowWhileIdle) 사용 → WorkManager 15분 주기는 예비로 유지
 * - 재부팅하면 다시 예약
 */
object AutoRefresh {
    const val MARKET_MINUTES = 5L
    const val IDLE_MINUTES = 30L
    private const val ACTION = "com.komi.stockmap.AUTO_REFRESH"

    fun isMarketOpen(now: ZonedDateTime = ZonedDateTime.now()): Boolean {
        fun open(zone: String, from: LocalTime, to: LocalTime): Boolean {
            val t = now.withZoneSameInstant(ZoneId.of(zone))
            if (t.dayOfWeek == DayOfWeek.SATURDAY || t.dayOfWeek == DayOfWeek.SUNDAY) return false
            val lt = t.toLocalTime()
            return !lt.isBefore(from) && lt.isBefore(to)
        }
        return open("Asia/Seoul", LocalTime.of(8, 55), LocalTime.of(15, 40)) ||
            open("America/New_York", LocalTime.of(9, 25), LocalTime.of(16, 10))
    }

    fun intervalMinutes(now: ZonedDateTime = ZonedDateTime.now()) =
        if (isMarketOpen(now)) MARKET_MINUTES else IDLE_MINUTES

    private fun pending(c: Context) = PendingIntent.getBroadcast(c, 7,
        Intent(c, AutoRefreshReceiver::class.java).setAction(ACTION),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    /** 다음 자동 갱신 예약 (이미 있으면 교체) */
    fun scheduleNext(c: Context) {
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        val at = System.currentTimeMillis() + intervalMinutes() * 60_000
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(c))
        sp(c).edit().putLong("next_refresh_at", at).apply()
    }

    fun cancel(c: Context) {
        c.getSystemService(AlarmManager::class.java)?.cancel(pending(c))
    }

    private fun sp(c: Context) = c.getSharedPreferences("stockmap", Context.MODE_PRIVATE)
    fun lastRefreshAt(c: Context): Long = sp(c).getLong("last_refresh_at", 0)
    fun nextRefreshAt(c: Context): Long = sp(c).getLong("next_refresh_at", 0)

    /**
     * 지금 목록 + 최신 시세로 위젯 갱신 (네트워크, 백그라운드 스레드에서 호출).
     * 직접 편집한 목록이 없으면 서버 목록을 따라간다.
     */
    fun refreshBlocking(c: Context): Result<Portfolio> = runCatching {
        val url = Prefs.pageUrl(c)
        val local = HoldingsStore.load(c)
        val holdings = if (local != null && HoldingsStore.userEdited(c)) local
            else runCatching { Net.fetchServerHoldings(url) }.getOrNull()
                ?.also { HoldingsStore.save(c, it, edited = false) }
                ?: local ?: error("목록 없음")
        val json = Net.computePortfolioJson(url, holdings)
        val p = Portfolio.parse(json)
        Prefs.setLastJson(c, json)
        Market.refresh(c, url, holdings)  // 미국장 프리·애프터 + 뉴스
        sp(c).edit().putLong("last_refresh_at", System.currentTimeMillis()).apply()
        runCatching { Updater.checkIfDue(c) }
        StockMapWidget.drawAll(c)
        p
    }.onFailure { StockMapWidget.drawAll(c, message = "연결 실패") }
}

/** 알람·재부팅 시 호출: 갱신하고 다음 알람 예약 */
class AutoRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        AutoRefresh.scheduleNext(app)  // 실패해도 다음 갱신은 예약
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            StockMapWidget.schedulePeriodic(app)
        }
        val ids = android.appwidget.AppWidgetManager.getInstance(app)
            .getAppWidgetIds(android.content.ComponentName(app, StockMapWidget::class.java))
        if (ids.isEmpty()) return  // 홈 화면에 위젯이 없으면 네트워크 쓰지 않음
        val done = goAsync()
        Thread {
            try { AutoRefresh.refreshBlocking(app) } finally { done.finish() }
        }.start()
    }
}
