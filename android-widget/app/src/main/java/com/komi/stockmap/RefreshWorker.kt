package com.komi.stockmap

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

/** 서버에서 보유 종목+시세를 받아 저장하고 위젯을 다시 그린다 */
class RefreshWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val ctx = applicationContext
        val url = Prefs.pageUrl(ctx)
        if (Api.dataUrl(url) == null) {
            StockMapWidget.drawAll(ctx)
            return Result.success()
        }
        return try {
            val json = Api.fetch(url)
            Portfolio.parse(json)  // 형식 확인
            Prefs.setLastJson(ctx, json)
            StockMapWidget.drawAll(ctx)
            Result.success()
        } catch (e: Exception) {
            StockMapWidget.drawAll(ctx, message = "연결 실패")
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }
}
