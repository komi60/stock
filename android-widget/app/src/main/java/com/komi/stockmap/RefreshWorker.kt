package com.komi.stockmap

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

/** 내 종목 목록(휴대폰 저장) + 공개 시세 → 위젯 다시 그리기 */
class RefreshWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val ctx = applicationContext
        val url = Prefs.pageUrl(ctx)
        if (Api.dataUrl(url) == null) {
            StockMapWidget.drawAll(ctx)
            return Result.success()
        }
        return try {
            // 아직 편집한 적 없으면 서버에 넣어 둔 목록으로 시작
            val holdings = HoldingsStore.load(ctx) ?: Net.fetchServerHoldings(url).also { HoldingsStore.save(ctx, it) }
            val json = Net.computePortfolioJson(url, holdings)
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
