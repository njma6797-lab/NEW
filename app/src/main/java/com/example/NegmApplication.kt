package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.local.PreferencesStore
import com.example.data.remote.FirebaseSafe
import com.example.util.NewsNotificationHelper
import com.example.worker.NewsSyncScheduler
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

class NegmApplication : Application(), ImageLoaderFactory {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        FirebaseSafe.ensureFirebaseApp(this)
        NewsNotificationHelper.ensureLatestChannel(this)
        NewsNotificationHelper.ensureUpdateChannel(this)
        NewsSyncScheduler.schedulePeriodicSync(this)
        appScope.launch {
            runCatching {
                val prefs = PreferencesStore(this@NegmApplication).preferences.first()
                if (prefs.notificationsEnabled) {
                    val fcm = FirebaseMessaging.getInstance()
                    if ("breaking_news" in prefs.subscribedTopics) fcm.subscribeToTopic("breaking_news")
                    if ("all_news" in prefs.subscribedTopics) fcm.subscribeToTopic("all_news")
                    if ("app_updates" in prefs.subscribedTopics) fcm.subscribeToTopic("app_updates")
                }
            }
        }
    }

    override fun newImageLoader(): ImageLoader {
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                    )
                    .header("Accept", "image/avif,image/webp,image/apng,image/jpeg,image/png,image/*,*/*;q=0.8")
                    .build()
                chain.proceed(req)
            }
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient(okHttpClient)
            .allowHardware(false)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "negm_image_cache"))
                    .maxSizeBytes(100L * 1024L * 1024L)
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(200)
            .build()
    }
}
