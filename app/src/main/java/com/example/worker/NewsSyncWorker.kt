package com.example.worker

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.PreferencesStore
import com.example.data.repository.NewsRepository
import com.example.util.NewsNotificationHelper
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class NewsSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val prefsStore = PreferencesStore(applicationContext)
            val prefs = prefsStore.preferences.first()
            val repository = NewsRepository(applicationContext)
            val wireResult = repository.refreshLiveWireNews(prefs.appLanguage)
            if (wireResult.isSuccess) {
                prefsStore.setLastSyncEpochMs(System.currentTimeMillis())
                if (prefs.notificationsEnabled && NewsNotificationHelper.hasNotificationPermission(applicationContext)) {
                    val latestArticle = repository.getLatestPublishedArticleOnce(prefs.appLanguage)
                    if (latestArticle != null && latestArticle.id != prefs.lastNotifiedArticleId) {
                        if (NewsNotificationHelper.showLatestNewsNotification(applicationContext, latestArticle, prefs.appLanguage)) {
                            prefsStore.setLastNotifiedArticleId(latestArticle.id)
                        }
                    }
                }
                Result.success()
            } else {
                Result.retry()
            }
        } catch (e: Exception) {
            Log.w(TAG, "15-min background news sync error: ${e.message}")
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "NewsSyncWorker"
    }
}

object NewsSyncScheduler {
    const val REFRESH_INTERVAL_MINUTES = 15L
    const val REFRESH_INTERVAL_MS = REFRESH_INTERVAL_MINUTES * 60L * 1000L
    const val UNIQUE_PERIODIC_WORK_NAME = "negm_news_15min_online_sync"

    fun schedulePeriodicSync(context: Context) {
        try {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<NewsSyncWorker>(
                REFRESH_INTERVAL_MINUTES,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        } catch (e: Exception) {
            Log.w("NewsSyncScheduler", "WorkManager scheduling note: ${e.message}")
        }
    }

    fun triggerImmediateSync(context: Context) {
        try {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<NewsSyncWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueue(request)
        } catch (e: Exception) {
            Log.w("NewsSyncScheduler", "Immediate sync note: ${e.message}")
        }
    }

    fun cancelPeriodicSync(context: Context) {
        try {
            WorkManager.getInstance(context.applicationContext)
                .cancelUniqueWork(UNIQUE_PERIODIC_WORK_NAME)
        } catch (e: Exception) {
            Log.w("NewsSyncScheduler", "Cancel sync note: ${e.message}")
        }
    }
}
