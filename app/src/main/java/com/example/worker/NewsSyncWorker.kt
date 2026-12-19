package com.example.worker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import com.example.data.local.PreferencesStore
import com.example.data.repository.NewsRepository
import com.example.util.NewsNotificationHelper
import com.example.widget.NegmLiveNewsWidgetProvider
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
                NegmLiveNewsWidgetProvider.updateAllWidgets(applicationContext)
                if (prefs.notificationsEnabled && NewsNotificationHelper.hasNotificationPermission(applicationContext)) {
                    val candidates = repository.getRecentPublishedArticlesOnce(prefs.appLanguage, limit = 30)
                        .filter { !prefs.hasAlreadyNotified(it.id) && prefs.matchesNotificationFilter(it) }
                    val breakingFirst = candidates.sortedByDescending { it.breaking || it.pinned }
                    val toNotify = breakingFirst.take(5)
                    val currentHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                    val inQuietHours = prefs.isInQuietHours(currentHour)
                    val effectiveSound = prefs.notificationSoundEnabled && !inQuietHours
                    val effectiveVibration = prefs.notificationVibrationEnabled && !inQuietHours

                    if (prefs.breakingDigestEnabled && toNotify.size >= 3) {
                        val shown = NewsNotificationHelper.showBreakingDigestNotification(
                            context = applicationContext,
                            articles = toNotify,
                            language = prefs.appLanguage,
                            soundEnabled = effectiveSound,
                            vibrationEnabled = effectiveVibration
                        )
                        if (shown) {
                            toNotify.forEach { prefsStore.setLastNotifiedArticleId(it.id) }
                        }
                    } else {
                        for (article in toNotify) {
                            if (NewsNotificationHelper.showLatestNewsNotification(
                                    context = applicationContext,
                                    article = article,
                                    language = prefs.appLanguage,
                                    soundEnabled = effectiveSound,
                                    vibrationEnabled = effectiveVibration
                                )
                            ) {
                                prefsStore.setLastNotifiedArticleId(article.id)
                            }
                        }
                    }
                }
                if (prefs.autoSyncEnabled) {
                    NewsSyncScheduler.scheduleIdleAlarmWakeup(applicationContext)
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

class NewsSyncAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action.orEmpty()
        Log.d("NewsSyncAlarmReceiver", "Background sync trigger received: $action")
        val appCtx = context.applicationContext
        NewsSyncScheduler.schedulePeriodicSync(appCtx)
        NewsSyncScheduler.triggerImmediateSync(appCtx)
    }
}

object NewsSyncScheduler {
    const val REFRESH_INTERVAL_MINUTES = 15L
    const val REFRESH_INTERVAL_MS = REFRESH_INTERVAL_MINUTES * 60L * 1000L
    const val UNIQUE_PERIODIC_WORK_NAME = "negm_news_15min_online_sync"
    const val UNIQUE_ONE_TIME_WORK_NAME = "negm_news_immediate_online_sync"
    const val ACTION_NEGM_BG_SYNC = "com.example.ACTION_NEGM_BG_SYNC"
    private const val ALARM_REQUEST_CODE = 202615

    fun schedulePeriodicSync(context: Context) {
        val appCtx = context.applicationContext
        try {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<NewsSyncWorker>(
                REFRESH_INTERVAL_MINUTES,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.LINEAR,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .build()

            WorkManager.getInstance(appCtx).enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        } catch (e: Exception) {
            Log.w("NewsSyncScheduler", "WorkManager scheduling note: ${e.message}")
        }
        scheduleIdleAlarmWakeup(appCtx)
    }

    fun scheduleIdleAlarmWakeup(context: Context) {
        try {
            val appCtx = context.applicationContext
            val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(appCtx, NewsSyncAlarmReceiver::class.java).apply {
                action = ACTION_NEGM_BG_SYNC
            }
            val pending = PendingIntent.getBroadcast(
                appCtx,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val triggerAt = SystemClock.elapsedRealtime() + REFRESH_INTERVAL_MS
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pending)
            } else {
                alarmManager.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pending)
            }
        } catch (e: Exception) {
            Log.w("NewsSyncScheduler", "Idle alarm scheduling note: ${e.message}")
        }
    }

    fun triggerImmediateSync(context: Context) {
        try {
            val appCtx = context.applicationContext
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<NewsSyncWorker>()
                .setConstraints(constraints)
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .build()
            WorkManager.getInstance(appCtx).enqueueUniqueWork(
                UNIQUE_ONE_TIME_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        } catch (e: Exception) {
            Log.w("NewsSyncScheduler", "Immediate sync note: ${e.message}")
        }
    }

    fun cancelPeriodicSync(context: Context) {
        val appCtx = context.applicationContext
        try {
            WorkManager.getInstance(appCtx)
                .cancelUniqueWork(UNIQUE_PERIODIC_WORK_NAME)
        } catch (e: Exception) {
            Log.w("NewsSyncScheduler", "Cancel sync note: ${e.message}")
        }
        try {
            val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(appCtx, NewsSyncAlarmReceiver::class.java).apply {
                action = ACTION_NEGM_BG_SYNC
            }
            val pending = PendingIntent.getBroadcast(
                appCtx,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pending != null) alarmManager.cancel(pending)
        } catch (e: Exception) {
            Log.w("NewsSyncScheduler", "Cancel alarm note: ${e.message}")
        }
    }
}

