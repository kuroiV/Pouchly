package com.pouchly.app.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.pouchly.app.data.local.db.McpServerDao
import com.pouchly.app.domain.repository.McpRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * Periodic background health check for configured MCP servers.
 * Uses battery-friendly constraints, unique work scheduling, and graceful stop handling.
 */
@HiltWorker
class McpHealthWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val mcpServerDao: McpServerDao,
    private val mcpRepository: McpRepository
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val servers = mcpServerDao.getAll()
        if (servers.isEmpty()) return Result.success()

        var anyFailure = false
        for (server in servers) {
            if (isStopped) return Result.success()
            val res = mcpRepository.testAndDiscover(server.id)
            if (res.isFailure) anyFailure = true
        }
        return if (anyFailure && runAttemptCount < MAX_RETRIES) {
            Result.retry()
        } else {
            Result.success()
        }
    }

    companion object {
        const val WORK_NAME = "pouchly_mcp_health_check"
        private const val INTERVAL_HOURS = 6L
        private const val MAX_RETRIES = 2

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()

            val request = PeriodicWorkRequestBuilder<McpHealthWorker>(INTERVAL_HOURS, TimeUnit.HOURS)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
