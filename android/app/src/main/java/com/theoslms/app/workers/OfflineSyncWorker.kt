package com.theoslms.app.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.theoslms.app.TheosApplication
import com.theoslms.app.data.remote.SyncOperationDto
import com.theoslms.app.data.remote.SyncPushRequestDto
import kotlinx.coroutines.flow.first

/**
 * Replays durable local commands and then refreshes the read cache from the authoritative server.
 * A missing cloud session is a valid no-op for the demo flavor.
 */
class OfflineSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as TheosApplication
        val token = app.sessionStore.accessToken.first() ?: return Result.success()
        if (token.isBlank()) return Result.success()

        val pending = app.database.dao().pendingSyncOperations()
        return runCatching {
            if (pending.isNotEmpty()) {
                val response = app.remoteApi.pushSync(
                    SyncPushRequestDto(
                        pending.map {
                            SyncOperationDto(
                                clientOperationId = it.id,
                                entityType = it.entityType,
                                entityId = it.entityId,
                                operation = it.operation,
                                payloadJson = it.payloadJson,
                                clientUpdatedAt = it.updatedAt
                            )
                        }
                    )
                )
                val rejected = response.rejected.associateBy { it.clientOperationId }
                pending.forEach { operation ->
                    val failure = rejected[operation.id]
                    app.database.dao().updateSyncOperationStatus(
                        id = operation.id,
                        status = if (failure == null) "SYNCED" else "FAILED",
                        attemptCount = operation.attemptCount + 1,
                        lastError = failure?.message
                    )
                }
                app.database.dao().purgeSyncedOperations(System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000)
            }

            // Even without local commands, refresh the presentation cache so changes made on the
            // web portal become visible on Android after the next WorkManager execution.
            app.cloudRepository.refreshPresentationCache()
            Result.success()
        }.getOrElse { failure ->
            pending.forEach { operation ->
                app.database.dao().updateSyncOperationStatus(
                    id = operation.id,
                    status = "FAILED",
                    attemptCount = operation.attemptCount + 1,
                    lastError = failure.message
                )
            }
            if (runAttemptCount < 6) Result.retry() else Result.failure()
        }
    }
}
