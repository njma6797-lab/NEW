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
        val appCtx = context.applicationContext ?: context
        synchronized(this) {
            return try {
                FirebaseApp.getApps(appCtx).firstOrNull()?.also {
                    lastInitError = null
                    return it
                }

                runCatching { FirebaseApp.getInstance() }.getOrNull()?.also {
                    lastInitError = null
                    return it
                }

                // Try standard Firebase auto-config first if google-services resources exist
                var autoInitFailure: Throwable? = null
                val autoInitApp = try {
                    FirebaseApp.initializeApp(appCtx)
                } catch (t: Throwable) {
                    autoInitFailure = t
                    null
                }
                if (autoInitApp != null) {
                    lastInitError = null
                    return autoInitApp
                }

                // Explicit FirebaseOptions initialization from google-services or bundled negm_* fallback XML
                val appId = resolveString(appCtx, "google_app_id", "negm_google_app_id")
                    ?: directString(appCtx, R.string.negm_google_app_id)
                val apiKey = resolveString(appCtx, "google_api_key", "negm_google_api_key")
                    ?: directString(appCtx, R.string.negm_google_api_key)
                val projectId = resolveString(appCtx, "project_id", "negm_project_id")
                    ?: directString(appCtx, R.string.negm_project_id)
                val gcmSenderId = resolveString(appCtx, "gcm_defaultSenderId", "negm_gcm_sender_id")
                    ?: directString(appCtx, R.string.negm_gcm_sender_id)
                val storageBucket = resolveString(appCtx, "google_storage_bucket", "negm_storage_bucket")
                    ?: directString(appCtx, R.string.negm_storage_bucket)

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
                    val manualApp = try {
                        FirebaseApp.initializeApp(appCtx, builder.build())
                    } catch (dupOrFail: Throwable) {
                        FirebaseApp.getApps(appCtx).firstOrNull()
                            ?: runCatching { FirebaseApp.getInstance() }.getOrNull()
                            ?: throw dupOrFail
                    }
                    lastInitError = null
                    manualApp
                } else {
                    val reason = autoInitFailure?.localizedMessage?.takeIf { it.isNotBlank() }
                    lastInitError = if (reason != null) {
                        "تعذّر إتمام التهيئة السحابية: $reason"
                    } else {
                        "مفاتيح الاتصال السحابي غير مكتملة داخل هذه النسخة من التطبيق."
                    }
                    Log.w(
                        TAG,
                        "Incomplete Firebase options: appId=${!appId.isNullOrBlank()}, apiKey=${!apiKey.isNullOrBlank()}, projectId=${!projectId.isNullOrBlank()}, autoInitErr=$reason"
                    )
                    null
                }
            } catch (t: Throwable) {
                lastInitError = "تعذّر تهيئة الاتصال السحابي حالياً، يُرجى إعادة المحاولة."
                Log.w(TAG, "Firebase initialization fallback error: ${t.localizedMessage}", t)
                null
            }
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
            ?: directString(context, R.string.negm_default_web_client_id)

    fun getFirestoreDatabaseId(context: Context): String =
        directString(context, R.string.firestore_database_id)
            ?: resolveString(context, "firestore_database_id")
            ?: DEFAULT_DB_ID

    private fun directString(context: Context, resId: Int): String? {
        runCatching { context.getString(resId).trim().takeIf { it.isNotBlank() } }.getOrNull()?.let {
            return it
        }
        val pkgCtx = runCatching { context.createPackageContext(context.packageName, 0) }.getOrNull()
        return if (pkgCtx != null && pkgCtx !== context) {
            runCatching { pkgCtx.getString(resId).trim().takeIf { it.isNotBlank() } }.getOrNull()
        } else {
            null
        }
    }

    private fun resolveString(context: Context, vararg resNames: String): String? {
        val contexts = buildList {
            add(context)
            val appCtx = context.applicationContext
            if (appCtx != null && appCtx !== context) add(appCtx)
            runCatching { context.createPackageContext(context.packageName, 0) }.getOrNull()?.let { add(it) }
        }
        for (ctx in contexts) {
            val res = ctx.resources
            val rPkg = runCatching { res.getResourcePackageName(R.string.app_name) }.getOrNull()
            val candidatePackages = listOfNotNull(
                ctx.packageName,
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
        }
        return null
    }

    data class FirebaseDiagnosticsReport(
        val firebaseAppReady: Boolean,
        val projectId: String,
        val applicationId: String,
        val hasWebClientId: Boolean,
        val firestoreDbId: String,
        val authSignedIn: Boolean,
        val authEmail: String,
        val activeSha1: String,
        val lastError: String
    ) {
        fun toSummaryText(isEnglish: Boolean): String = buildString {
            appendLine("NEGM NEWS • Firebase & Auth Diagnostics")
            appendLine("App ID: $applicationId")
            appendLine("FirebaseApp Ready: $firebaseAppReady")
            appendLine("Project ID: ${projectId.ifBlank { "MISSING" }}")
            appendLine("Firestore DB: $firestoreDbId")
            appendLine("Web Client ID Present: $hasWebClientId")
            appendLine("Auth Signed In: $authSignedIn${if (authEmail.isNotBlank()) " ($authEmail)" else ""}")
            appendLine("Signing SHA-1: ${activeSha1.ifBlank { "UNAVAILABLE" }}")
            if (lastError.isNotBlank()) appendLine("Last Error: $lastError")
            if (isEnglish) append("Status: ${if (firebaseAppReady && hasWebClientId) "OK" else "ACTION_NEEDED"}")
            else append("الحالة: ${if (firebaseAppReady && hasWebClientId) "جاهز" else "يحتاج مراجعة"}")
        }
    }

    fun collectDiagnostics(context: Context): FirebaseDiagnosticsReport {
        val app = ensureFirebaseApp(context)
        val projectId = resolveString(context, "project_id", "negm_project_id")
            ?: directString(context, R.string.negm_project_id).orEmpty()
        val hasWebClient = !getDefaultWebClientId(context).isNullOrBlank()
        val auth = if (app != null) runCatching { FirebaseAuth.getInstance(app) }.getOrNull() else null
        val activeUser = auth?.currentUser
        val sha1 = runCatching { GoogleAuthManager.getApkSigningSha1Hex(context).orEmpty() }.getOrDefault("")
        return FirebaseDiagnosticsReport(
            firebaseAppReady = app != null,
            projectId = projectId,
            applicationId = context.packageName,
            hasWebClientId = hasWebClient,
            firestoreDbId = getFirestoreDatabaseId(context),
            authSignedIn = activeUser != null,
            authEmail = activeUser?.email.orEmpty(),
            activeSha1 = sha1,
            lastError = lastInitError.orEmpty()
        )
    }
}

