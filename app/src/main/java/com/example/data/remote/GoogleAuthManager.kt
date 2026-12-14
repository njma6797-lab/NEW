package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialCustomException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

object GoogleAuthManager {
    private const val TAG = "Auth"
    private const val REGISTERED_DEBUG_SHA1 = "425afbadc70bfe9643d58cab12018d2b0ae85d36"

    fun attemptAutoSignIn(
        context: Context,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit
    ) {
        val auth = FirebaseSafe.getAuth(context) ?: run {
            onUnauthenticated()
            return
        }
        if (auth.currentUser != null) {
            onAuthSuccess()
            return
        }
        val clientId = FirebaseSafe.getDefaultWebClientId(context) ?: run {
            onUnauthenticated()
            return
        }
        val activity = context.findActivity() ?: run {
            onUnauthenticated()
            return
        }

        val credentialManager = CredentialManager.create(activity)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        scope.launch {
            try {
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    fun handlePendingWebAuthResult(
        context: Context,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit
    ) {
        val auth = FirebaseSafe.getAuth(context) ?: return
        val pendingTask = auth.pendingAuthResult ?: return
        scope.launch {
            try {
                pendingTask.await()
                if (auth.currentUser != null) {
                    onAuthSuccess()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Pending Google OAuth result failed: ${e.message}", e)
                onAuthError(formatFirebaseAuthError(e))
            }
        }
    }

    fun signInInteractive(
        context: Context,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: (String?) -> Unit
    ) {
        val auth = FirebaseSafe.getAuth(context) ?: run {
            val detail = FirebaseSafe.lastInitError?.let { " ($it)" }.orEmpty()
            onAuthError("تعذر تهيئة خدمة تسجيل الدخول السحابية حالياً$detail.")
            return
        }
        val activity = context.findActivity() ?: run {
            onAuthError("تعذر بدء نافذة تسجيل الدخول من هذا السياق.")
            return
        }
        val clientId = FirebaseSafe.getDefaultWebClientId(context)
        if (clientId.isNullOrBlank()) {
            signInWithGoogleWebOAuth(context, scope, onAuthSuccess, onAuthError, { onAuthCancelled(null) })
            return
        }

        val credentialManager = CredentialManager.create(activity)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            val startedAtMs = SystemClock.elapsedRealtime()
            try {
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onAuthSuccess()
                } else {
                    Log.w(TAG, "Unsupported credential type: ${cred.type}, switching to Google Web OAuth")
                    launchGoogleWebOAuthSuspend(activity, auth, onAuthSuccess, onAuthError, onAuthCancelled)
                }
            } catch (e: GetCredentialCancellationException) {
                val elapsedMs = SystemClock.elapsedRealtime() - startedAtMs
                val shaMismatch = isApkSigningShaMismatch(context)
                val configFailure = isLikelyTokenOrConfigCancellation(e.message)
                Log.w(
                    TAG,
                    "CredentialManager cancelled after ${elapsedMs}ms (shaMismatch=$shaMismatch, msg=${e.message})",
                    e
                )
                if (configFailure || shaMismatch || elapsedMs < 1500L) {
                    launchGoogleWebOAuthSuspend(activity, auth, onAuthSuccess, onAuthError, onAuthCancelled)
                } else {
                    onAuthCancelled(
                        "لم يكتمل تسجيل الدخول السريع. يمكنك المحاولة مرة أخرى أو استخدام زر «الدخول عبر متصفح Google»."
                    )
                }
            } catch (e: NoCredentialException) {
                Log.w(TAG, "No Google credential via Play Services (${e.message}), trying Google Web OAuth")
                launchGoogleWebOAuthSuspend(activity, auth, onAuthSuccess, onAuthError, onAuthCancelled)
            } catch (e: GetCredentialProviderConfigurationException) {
                Log.w(TAG, "Credential provider config error (${e.message}), trying Google Web OAuth")
                launchGoogleWebOAuthSuspend(activity, auth, onAuthSuccess, onAuthError, onAuthCancelled)
            } catch (e: GetCredentialUnsupportedException) {
                Log.w(TAG, "Credential Manager unsupported (${e.message}), trying Google Web OAuth")
                launchGoogleWebOAuthSuspend(activity, auth, onAuthSuccess, onAuthError, onAuthCancelled)
            } catch (e: GetCredentialCustomException) {
                Log.w(TAG, "Custom credential error (${e.message}), trying Google Web OAuth")
                launchGoogleWebOAuthSuspend(activity, auth, onAuthSuccess, onAuthError, onAuthCancelled)
            } catch (e: GetCredentialUnknownException) {
                Log.w(TAG, "Unknown credential error (${e.message}), trying Google Web OAuth")
                launchGoogleWebOAuthSuspend(activity, auth, onAuthSuccess, onAuthError, onAuthCancelled)
            } catch (e: GetCredentialException) {
                Log.w(TAG, "CredentialException (${e.type}: ${e.message}), trying Google Web OAuth")
                launchGoogleWebOAuthSuspend(activity, auth, onAuthSuccess, onAuthError, onAuthCancelled)
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                onAuthError(formatFirebaseAuthError(e))
            }
        }
    }

    fun signInWithGoogleWebOAuth(
        context: Context,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: (String?) -> Unit = {}
    ) {
        val auth = FirebaseSafe.getAuth(context) ?: run {
            val detail = FirebaseSafe.lastInitError?.let { " ($it)" }.orEmpty()
            onAuthError("تعذر تهيئة خدمة تسجيل الدخول السحابية حالياً$detail.")
            return
        }
        val activity = context.findActivity() ?: run {
            onAuthError("تعذر فتح متصفح تسجيل الدخول من هذا السياق.")
            return
        }
        scope.launch {
            launchGoogleWebOAuthSuspend(activity, auth, onAuthSuccess, onAuthError, onAuthCancelled)
        }
    }

    private suspend fun launchGoogleWebOAuthSuspend(
        activity: Activity,
        auth: FirebaseAuth,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: (String?) -> Unit
    ) {
        try {
            val pending = auth.pendingAuthResult
            if (pending != null) {
                pending.await()
                if (auth.currentUser != null) {
                    onAuthSuccess()
                    return
                }
            }
            val provider = OAuthProvider.newBuilder("google.com")
                .addCustomParameter("prompt", "select_account")
                .build()
            val result = auth.startActivityForSignInWithProvider(activity, provider).await()
            if (result.user != null || auth.currentUser != null) {
                onAuthSuccess()
            } else {
                onAuthError("تعذر استلام بيانات الحساب من Google.")
            }
        } catch (e: Exception) {
            val msg = e.message.orEmpty().lowercase()
            if (msg.contains("cancel") || msg.contains("web context was canceled")) {
                Log.w(TAG, "Google Web OAuth cancelled by user", e)
                onAuthCancelled("تم إغلاق نافذة تسجيل الدخول عبر Google قبل إتمام العملية.")
            } else {
                Log.e(TAG, "Google Web OAuth failed", e)
                onAuthError(formatFirebaseAuthError(e))
            }
        }
    }

    fun signInWithEmail(
        context: Context,
        scope: CoroutineScope,
        email: String,
        password: String,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit
    ) {
        val auth = FirebaseSafe.getAuth(context) ?: run {
            val detail = FirebaseSafe.lastInitError?.let { " ($it)" }.orEmpty()
            onAuthError("تعذر تهيئة خدمة تسجيل الدخول السحابية حالياً$detail.")
            return
        }
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || password.length < 6) {
            onAuthError("أدخل بريداً إلكترونياً صحيحاً وكلمة مرور من 6 أحرف فأكثر.")
            return
        }
        scope.launch {
            try {
                auth.signInWithEmailAndPassword(cleanEmail, password).await()
                onAuthSuccess()
            } catch (e: Exception) {
                Log.e(TAG, "Email sign-in failed", e)
                onAuthError(formatFirebaseAuthError(e))
            }
        }
    }

    fun createEmailAccount(
        context: Context,
        scope: CoroutineScope,
        displayName: String,
        email: String,
        password: String,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit
    ) {
        val auth = FirebaseSafe.getAuth(context) ?: run {
            val detail = FirebaseSafe.lastInitError?.let { " ($it)" }.orEmpty()
            onAuthError("تعذر تهيئة خدمة إنشاء الحساب حالياً$detail.")
            return
        }
        val cleanEmail = email.trim()
        val cleanName = displayName.trim().ifBlank { "قارئ نجم نيوز" }
        if (cleanEmail.isBlank() || password.length < 6) {
            onAuthError("أدخل بريداً إلكترونياً صحيحاً وكلمة مرور من 6 أحرف فأكثر.")
            return
        }
        scope.launch {
            try {
                val res = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
                val user = res.user
                if (user != null) {
                    val req = UserProfileChangeRequest.Builder()
                        .setDisplayName(cleanName)
                        .build()
                    runCatching { user.updateProfile(req).await() }
                }
                onAuthSuccess()
            } catch (e: Exception) {
                Log.e(TAG, "Email account creation failed", e)
                onAuthError(formatFirebaseAuthError(e))
            }
        }
    }

    fun signOut(
        context: Context,
        scope: CoroutineScope,
        onBeforeSignOut: suspend () -> Unit = {},
        onSignOutComplete: () -> Unit = {}
    ) {
        val credentialManager = CredentialManager.create(context)
        val auth = FirebaseSafe.getAuth(context)
        scope.launch {
            withContext(NonCancellable) {
                try {
                    onBeforeSignOut()
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    auth?.signOut()
                    onSignOutComplete()
                }
            }
        }
    }

    data class ApkSigningFingerprints(
        val sha1Hex: String,
        val sha1Colon: String,
        val sha256Colon: String,
        val matchesRegisteredDebugKey: Boolean
    )

    internal fun isLikelyTokenOrConfigCancellation(message: String?): Boolean {
        val m = message.orEmpty().lowercase()
        return m.contains("16:") ||
            m.contains("10:") ||
            m.contains("developer") ||
            m.contains("authorized") ||
            m.contains("caller") ||
            m.contains("reauth") ||
            m.contains("sha") ||
            m.contains("config") ||
            m.contains("token") ||
            m.contains("credential") ||
            m.contains("internal")
    }

    fun isCertificateHashErrorMessage(message: String?): Boolean {
        val m = message.orEmpty().lowercase()
        return m.contains("certificate hash") ||
            m.contains("بصمة توقيع") ||
            m.contains("sha-1") ||
            m.contains("sha-256") ||
            m.contains("10:") ||
            m.contains("developer") ||
            m.contains("authorized") ||
            m.contains("invalid_cert_hash")
    }

    fun isApkSigningShaMismatch(context: Context): Boolean {
        val sha = getApkSigningSha1Hex(context) ?: return false
        return !sha.equals(REGISTERED_DEBUG_SHA1, ignoreCase = true)
    }

    fun getApkSigningSha1Hex(context: Context): String? =
        getApkSigningFingerprints(context)?.sha1Hex

    @Suppress("DEPRECATION")
    fun getApkSigningFingerprints(context: Context): ApkSigningFingerprints? {
        return try {
            val pm = context.packageManager
            val pkgName = context.packageName
            val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo
                val sigs = if (signingInfo?.hasMultipleSigners() == true) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo?.signingCertificateHistory
                }
                sigs?.firstOrNull()?.toByteArray()
            } else {
                val info = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNATURES)
                info.signatures?.firstOrNull()?.toByteArray()
            }
            if (certBytes == null) return null
            val sha1Bytes = MessageDigest.getInstance("SHA-1").digest(certBytes)
            val sha256Bytes = MessageDigest.getInstance("SHA-256").digest(certBytes)
            val sha1Hex = sha1Bytes.joinToString("") { "%02x".format(it) }
            val sha1Colon = sha1Bytes.joinToString(":") { "%02X".format(it) }
            val sha256Colon = sha256Bytes.joinToString(":") { "%02X".format(it) }
            ApkSigningFingerprints(
                sha1Hex = sha1Hex,
                sha1Colon = sha1Colon,
                sha256Colon = sha256Colon,
                matchesRegisteredDebugKey = sha1Hex.equals(REGISTERED_DEBUG_SHA1, ignoreCase = true)
            )
        } catch (_: Throwable) {
            null
        }
    }

    internal fun formatFirebaseAuthError(error: Throwable): String {
        val code = (error as? FirebaseAuthException)?.errorCode.orEmpty()
        val msg = error.localizedMessage.orEmpty()
        return when {
            msg.contains("package certificate hash", ignoreCase = true) ||
                msg.contains("INVALID_CERT_HASH", ignoreCase = true) ||
                msg.contains("DEVELOPER_ERROR", ignoreCase = true) ->
                "بصمة توقيع هذه النسخة (SHA-1 / SHA-256) غير مسجلة في Firebase Console لحزمة $BuildConfigPackageNote. انسخ البصمتين أدناه وأضفهما في إعدادات مشروع Firebase ليعمل الدخول مباشرة."
            code == "ERROR_NETWORK_REQUEST_FAILED" || msg.contains("network", ignoreCase = true) ->
                "تعذر الاتصال بخوادم المصادقة. تأكد من اتصالك بالإنترنت ثم أعد المحاولة."
            code == "ERROR_OPERATION_NOT_ALLOWED" ->
                "هذه الطريقة غير مفعّلة في إعدادات Firebase Authentication."
            code == "ERROR_EMAIL_ALREADY_IN_USE" ->
                "هذا البريد مسجل مسبقاً — اختر «دخول بحساب» لتسجيل الدخول."
            code == "ERROR_WRONG_PASSWORD" || code == "ERROR_INVALID_LOGIN_CREDENTIALS" ->
                "البريد الإلكتروني أو كلمة المرور غير صحيحة."
            code == "ERROR_USER_NOT_FOUND" ->
                "لا يوجد حساب مسجل بهذا البريد — اختر «إنشاء حساب جديد»."
            code == "ERROR_WEAK_PASSWORD" ->
                "كلمة المرور ضعيفة جداً — استخدم 6 أحرف على الأقل."
            code == "ERROR_INVALID_EMAIL" ->
                "صيغة البريد الإلكتروني غير صحيحة."
            code == "ERROR_INVALID_CREDENTIAL" ->
                "انتهت صلاحية رمز المصادقة، يرجى المحاولة مرة أخرى."
            else ->
                if (msg.isNotBlank()) "تعذر إتمام تسجيل الدخول: $msg"
                else "تعذر إتمام تسجيل الدخول حالياً."
        }
    }

    private const val BuildConfigPackageNote = "com.aistudio.negmnews.k7v4qx"

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
