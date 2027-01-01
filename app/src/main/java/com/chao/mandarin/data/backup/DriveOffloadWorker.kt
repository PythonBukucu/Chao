package com.chao.mandarin.data.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.chao.mandarin.data.local.AppPreferencesRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

@EntryPoint
@InstallIn(SingletonComponent::class)
interface DriveOffloadEntryPoint {
    fun driveAuthManager(): GoogleDriveAuthManager
    fun driveOffloadManager(): DriveOffloadManager
    fun preferencesRepository(): AppPreferencesRepository
}

/**
 * Background Wi-Fi-only WorkManager task archiving completed sessions to Google Drive
 * and freeing local Galaxy S23 recording files after SHA-256 verification.
 * Uses Hilt EntryPoint (no hilt-work processor dependency needed).
 */
class DriveOffloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            DriveOffloadEntryPoint::class.java
        )
        val prefs = entryPoint.preferencesRepository().preferences.first()
        if (!prefs.driveConnected || !prefs.driveAutoOffloadWifiOnly) {
            return Result.success()
        }

        val token = entryPoint.driveAuthManager().getSilentAccessToken()
            ?: return Result.success() // Wait silently until user next opens Drive settings

        val offloadResult = entryPoint.driveOffloadManager().offloadPendingSessions(token)
        return if (offloadResult.isSuccess) Result.success() else Result.retry()
    }
}

object DriveWorkScheduler {
    private const val UNIQUE_WORK_NAME = "chao_drive_auto_offload"

    fun schedulePeriodicOffload(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.UNMETERED)
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<DriveOffloadWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelPeriodicOffload(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
    }
}
