package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.storage.FirebaseStorage

object FirebaseSafe {
    private const val TAG = "FirebaseSafe"
    private const val DEFAULT_DB_ID = "ai-studio-android-negmnews-77496c56-4f2e-43ed-aac1-1966e855728c"

    @Volatile
    var lastInitError: String? = null
        private set

    fun ensureFirebaseApp(context: Context): FirebaseApp? {
        val appCtx = context.applicationContext
        return try {
            FirebaseApp.getApps(appCtx).firstOrNull()?.also {
                lastInitError = null
                return it
            }

            FirebaseApp.initializeApp(appCtx)?.also {
                lastInitError = null
                return it
            }

            // Fallback to generated google-services strings or bundled firebase_applet_config strings
            val appId = resolveString(appCtx, "google_app_id", "negm_google_app_id")
            val apiKey = resolveString(appCtx, "google_api_key", "negm_google_api_key")
            val projectId = resolveString(appCtx, "project_id", "negm_project_id")
            val gcmSenderId = resolveString(appCtx, "gcm_defaultSenderId", "negm_gcm_sender_id")
            val storageBucket = resolveString(appCtx, "google_storage_bucket", "negm_storage_bucket")

            if (!appId.isNullOrBlank() && !apiKey.isNullOrBlank() && !projectId.isNullOrBlank()) {
                val builder = FirebaseOptions.Builder()
                    .setApplicationId(appId)
                    .setApiKey(apiKey)
                    .setProjectId(projectId)
                if (!gcmSenderId.isNullOrBlank()) {
                    builder.setGcmSenderId(gcmSenderId)
                }
                if (!storageBucket.isNullOrBlank()) {
                    builder.setStorageBucket(storageBucket)
                }
                FirebaseApp.initializeApp(appCtx, builder.build()).also {
                    lastInitError = null
                }
            } else {
                lastInitError = "موارد Firebase غير مكتملة داخل الحزمة (appId=${!appId.isNullOrBlank()})."
                Log.w(TAG, lastInitError!!)
                null
            }
        } catch (t: Throwable) {
            lastInitError = t.localizedMessage ?: t::class.java.simpleName
            Log.w(TAG, "Firebase initialization fallback error: $lastInitError", t)
            null
        }
    }

    fun isAvailable(context: Context): Boolean = ensureFirebaseApp(context) != null

    fun getFirestore(context: Context): FirebaseFirestore? {
        val app = ensureFirebaseApp(context) ?: return null
        return try {
            val dbId = getFirestoreDatabaseId(context)
            FirebaseFirestore.getInstance(app, dbId)
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to obtain named Firestore instance", t)
            null
        }
    }

    fun getAuth(context: Context): FirebaseAuth? {
        val app = ensureFirebaseApp(context) ?: return null
        return try {
            FirebaseAuth.getInstance(app)
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to obtain FirebaseAuth", t)
            null
        }
    }

    fun getStorage(context: Context): FirebaseStorage? {
        val app = ensureFirebaseApp(context) ?: return null
        return try {
            FirebaseStorage.getInstance(app)
        } catch (t: Throwable) {
            Log.w(TAG, "FirebaseStorage unavailable: ${t.message}")
            null
        }
    }

    fun getMessaging(context: Context): FirebaseMessaging? {
        if (!isAvailable(context)) return null
        return try {
            FirebaseMessaging.getInstance()
        } catch (t: Throwable) {
            Log.w(TAG, "FirebaseMessaging unavailable: ${t.message}")
            null
        }
    }

    fun getDefaultWebClientId(context: Context): String? =
        resolveString(context, "default_web_client_id", "negm_default_web_client_id")
            ?: runCatching { context.getString(R.string.negm_default_web_client_id).takeIf { it.isNotBlank() } }.getOrNull()

    fun getFirestoreDatabaseId(context: Context): String =
        runCatching { context.getString(R.string.firestore_database_id).takeIf { it.isNotBlank() } }.getOrNull()
            ?: resolveString(context, "firestore_database_id")
            ?: DEFAULT_DB_ID

    private fun resolveString(context: Context, vararg resNames: String): String? {
        // Direct typed R.string fast-paths for fallback keys that are guaranteed compiled
        for (name in resNames) {
            val direct = when (name) {
                "negm_google_app_id" -> runCatching { context.getString(R.string.negm_google_app_id) }.getOrNull()
                "negm_google_api_key" -> runCatching { context.getString(R.string.negm_google_api_key) }.getOrNull()
                "negm_project_id" -> runCatching { context.getString(R.string.negm_project_id) }.getOrNull()
                "negm_gcm_sender_id" -> runCatching { context.getString(R.string.negm_gcm_sender_id) }.getOrNull()
                "negm_storage_bucket" -> runCatching { context.getString(R.string.negm_storage_bucket) }.getOrNull()
                "negm_default_web_client_id" -> runCatching { context.getString(R.string.negm_default_web_client_id) }.getOrNull()
                else -> null
            }?.trim()
            if (!direct.isNullOrBlank()) return direct
        }

        val res = context.resources
        val rPkg = runCatching { res.getResourcePackageName(R.string.app_name) }.getOrNull()
        val candidatePackages = listOfNotNull(
            context.packageName,
            BuildConfig.APPLICATION_ID,
            rPkg,
            "com.example"
        ).distinct()

        for (resName in resNames) {
            for (pkg in candidatePackages) {
                try {
                    val resId = res.getIdentifier(resName, "string", pkg)
                    if (resId != 0) {
                        val value = res.getString(resId).trim()
                        if (value.isNotBlank()) return value
                    }
                } catch (_: Throwable) {
                }
            }
        }
        return null
    }
}
