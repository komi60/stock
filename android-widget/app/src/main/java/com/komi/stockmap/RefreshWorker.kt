package com.komi.stockmap

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

/** 내 종목 목록(휴대폰 저장) + 공개 시세 → 위젯 다시 그리기 */
class RefreshWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val ctx = applicationContext
        AutoRefresh.scheduleNext(ctx)  // 알람이 끊겼으면 여기서 다시 이어 줌
        if (Api.dataUrl(Prefs.pageUrl(ctx)) == null) {
            StockMapWidget.drawAll(ctx)
            return Result.success()
        }
        return if (AutoRefresh.refreshBlocking(ctx).isSuccess) Result.success()
            else if (runAttemptCount < 2) Result.retry() else Result.failure()
    }
}
