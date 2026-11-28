/*
 * Copyright © All Contributors. See LICENSE and AUTHORS in the root directory for details.
 */
package at.bitfire.davdroid.sync.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.Operation
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import at.bitfire.davdroid.repository.AccountRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import java.util.logging.Level
import java.util.logging.Logger

/** Persist the tile request before the TileService can be destroyed. */
@HiltWorker
class ManualSyncAllWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val accountRepository: AccountRepository,
    private val syncWorkerManager: SyncWorkerManager,
    private val logger: Logger
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = try {
        for (accountId in accountRepository.getAll())
            syncWorkerManager.enqueueOneTimeAllAuthorities(accountId, manual = true)
        Result.success()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        logger.log(Level.WARNING, "Could not enqueue manual synchronization", error)
        Result.retry()
    }

    companion object {
        private const val WORK_NAME = "manual-sync-all-tile"

        fun enqueue(context: Context): Operation =
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<ManualSyncAllWorker>()
                    .apply {
                        // Pre-Android 12 expedited work requires foreground info.
                        // This small dispatch worker does not need a foreground service.
                        if (android.os.Build.VERSION.SDK_INT >= 31)
                            setExpedited(androidx.work.OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                    }
                    .build()
            )
    }
}
