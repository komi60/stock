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
            // 직접 편집해 저장한 적이 없으면 매번 서버 목록을 따라감 (서버에서 갱신하면 자동 반영)
            val local = HoldingsStore.load(ctx)
            val holdings = if (local != null && HoldingsStore.userEdited(ctx)) local
                else runCatching { Net.fetchServerHoldings(url) }.getOrNull()
                    ?.also { HoldingsStore.save(ctx, it, edited = false) }
                    ?: local ?: error("목록 없음")
            val json = Net.computePortfolioJson(url, holdings)
            Portfolio.parse(json)  // 형식 확인
            Prefs.setLastJson(ctx, json)
            runCatching { Updater.checkIfDue(ctx) }  // 새 버전 확인 (하루 1~2번)
            StockMapWidget.drawAll(ctx)
            Result.success()
        } catch (e: Exception) {
            StockMapWidget.drawAll(ctx, message = "연결 실패")
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }
}
