package com.example.data.remote

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.storage.FirebaseStorage

object FirebaseSafe {
    private const val TAG = "FirebaseSafe"
    private const val DEFAULT_DB_ID = "ai-studio-android-negmnews-77496c56-4f2e-43ed-aac1-1966e855728c"

    fun isAvailable(context: Context): Boolean {
        return try {
            val appCtx = context.applicationContext
            if (FirebaseApp.getApps(appCtx).isNotEmpty()) {
                true
            } else {
                FirebaseApp.initializeApp(appCtx) != null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Firebase not initialized (missing google-services.json): ${e.message}")
            false
        }
    }

    fun getFirestore(context: Context): FirebaseFirestore? {
        if (!isAvailable(context)) return null
        return try {
            val dbId = getFirestoreDatabaseId(context)
            FirebaseFirestore.getInstance(dbId)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to obtain named Firestore instance", e)
            null
        }
    }

    fun getAuth(context: Context): FirebaseAuth? {
        if (!isAvailable(context)) return null
        return try {
            FirebaseAuth.getInstance()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to obtain FirebaseAuth", e)
            null
        }
    }

    fun getStorage(context: Context): FirebaseStorage? {
        if (!isAvailable(context)) return null
        return try {
            FirebaseStorage.getInstance()
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseStorage unavailable: ${e.message}")
            null
        }
    }

    fun getMessaging(context: Context): FirebaseMessaging? {
        if (!isAvailable(context)) return null
        return try {
            FirebaseMessaging.getInstance()
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseMessaging unavailable: ${e.message}")
            null
        }
    }

    fun getDefaultWebClientId(context: Context): String? {
        return try {
            val resId = context.resources.getIdentifier(
                "default_web_client_id",
                "string",
                context.packageName
            )
            if (resId != 0) context.getString(resId).takeIf { it.isNotBlank() } else null
        } catch (_: Exception) {
            null
        }
    }

    fun getFirestoreDatabaseId(context: Context): String {
        return try {
            val resId = context.resources.getIdentifier(
                "firestore_database_id",
                "string",
                context.packageName
            )
            if (resId != 0) context.getString(resId).ifBlank { DEFAULT_DB_ID } else DEFAULT_DB_ID
        } catch (_: Exception) {
            DEFAULT_DB_ID
        }
    }
}
