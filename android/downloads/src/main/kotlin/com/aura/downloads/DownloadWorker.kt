package com.aura.downloads

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/**
 * WorkManager worker for a single song download (Section 24). Handles
 * progress reporting, pause/resume/cancel/retry, and writes into the
 * `downloads` Room table on completion. Full implementation lands in
 * Phase 10, once `/songs/{id}/download` exists server-side.
 */
class DownloadWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return Result.success()
    }
}
