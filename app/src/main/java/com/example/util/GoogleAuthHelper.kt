package com.example.util

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

object GoogleAuthHelper {
    private const val TAG = "Auth"
    internal const val KNOWN_REGISTERED_SHA1 = "00330CF7552F31032A98C203ACC8168218769311"

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    @SuppressLint("DiscouragedApi")
    private fun resolveWebClientId(context: Context): String {
        return try {
            val resId = context.resources.getIdentifier(
                "default_web_client_id",
                "string",
                context.packageName
            )
            if (resId != 0) context.getString(resId) else ""
        } catch (_: Exception) {
            ""
        }
    }

    @Suppress("DEPRECATION")
    fun getAppSigningSha1(context: Context): String? {
        return try {
            val pm = context.packageManager
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                val signingInfo = info.signingInfo ?: return null
                if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners else signingInfo.signingCertificateHistory
            } else {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                info.signatures
            }
            val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return null
            val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
            digest.joinToString(":") { b -> "%02X".format(b) }
        } catch (_: Throwable) {
            null
        }
    }

    internal fun isRegisteredSigningSha1(sha1: String?): Boolean {
        if (sha1.isNullOrBlank()) return true
        val normalized = sha1.replace(":", "").trim().uppercase()
        return normalized == KNOWN_REGISTERED_SHA1
    }

    internal fun buildCancellationDiagnosticMessage(
        rawMessage: String?,
        signingSha1: String?
    ): String? {
        if (!signingSha1.isNullOrBlank() && !isRegisteredSigningSha1(signingSha1)) {
            return "Google Sign-In cannot verify this APK because its signing SHA-1 ($signingSha1) is not added in Firebase Console -> Project Settings -> Android App."
        }
        val lower = rawMessage?.lowercase().orEmpty()
        return when {
            "blocked" in lower || "cooldown" in lower || "too many" in lower ->
                "Google Sign-In is temporarily paused by Google Play Services. Please wait a moment and try again."
            "developer" in lower || "10:" in lower || "28444" in lower || "reauth" in lower ->
                "Google Sign-In could not verify the app configuration (${rawMessage ?: "developer error"})."
            else -> null
        }
    }

    fun resolveFirebaseUserEmail(user: FirebaseUser?): String? {
        if (user == null) return null
        val direct = user.email?.trim()?.lowercase()?.takeIf { it.contains("@") }
        if (direct != null) return direct
        return try {
            user.providerData.firstNotNullOfOrNull { info ->
                info.email?.trim()?.lowercase()?.takeIf { it.contains("@") }
            }
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Silent auto sign-in using a single GetGoogleIdOption request.
     * When [expectedEmail] is provided, rejects confirmed mismatched Google accounts so a session
     * is never silently restored under the wrong identity, while preserving active sessions when
     * FirebaseUser.email is temporarily blank or stored on providerData.
     */
    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager = CredentialManager.create(context),
        scope: CoroutineScope,
        expectedEmail: String? = null,
        onAuthSuccess: (FirebaseUser) -> Unit,
        onUnauthenticated: () -> Unit
    ) {
        val normalizedExpected = expectedEmail?.trim()?.lowercase()?.takeIf { it.contains("@") }
        val existing = try {
            Firebase.auth.currentUser
        } catch (_: Throwable) {
            null
        }
        if (existing != null) {
            val existingEmail = resolveFirebaseUserEmail(existing)
            if (normalizedExpected == null ||
                existingEmail == null ||
                existingEmail.equals(normalizedExpected, ignoreCase = true)
            ) {
                onAuthSuccess(existing)
                return
            } else {
                try {
                    Firebase.auth.signOut()
                } catch (_: Throwable) {}
            }
        }

        val clientId = resolveWebClientId(context)
        if (clientId.isBlank()) {
            onUnauthenticated()
            return
        }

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
                val targetContext = context.findActivity() ?: context
                val result = credentialManager.getCredential(targetContext, request)
                val cred = result.credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                    if (normalizedExpected != null &&
                        googleCred.id.isNotBlank() &&
                        !googleCred.id.equals(normalizedExpected, ignoreCase = true)
                    ) {
                        onUnauthenticated()
                        return@launch
                    }
                    val token = googleCred.idToken
                    val authResult = Firebase.auth
                        .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                        .await()
                    val firebaseUser = authResult.user
                    if (firebaseUser != null) {
                        val firebaseEmail = resolveFirebaseUserEmail(firebaseUser)
                        if (normalizedExpected != null &&
                            firebaseEmail != null &&
                            !firebaseEmail.equals(normalizedExpected, ignoreCase = true)
                        ) {
                            try {
                                Firebase.auth.signOut()
                            } catch (_: Throwable) {}
                            onUnauthenticated()
                        } else {
                            onAuthSuccess(firebaseUser)
                        }
                    } else {
                        onUnauthenticated()
                    }
                } else {
                    onUnauthenticated()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: NoCredentialException) {
                onUnauthenticated()
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    private suspend fun requestInteractiveCredentialWithFallback(
        activity: Activity,
        credentialManager: CredentialManager,
        clientId: String
    ): GetCredentialResponse {
        val primaryOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val primaryRequest = GetCredentialRequest.Builder()
            .addCredentialOption(primaryOption)
            .build()
        return try {
            credentialManager.getCredential(activity, primaryRequest)
        } catch (primaryErr: GetCredentialException) {
            val shouldTryFallback = primaryErr is NoCredentialException ||
                primaryErr is GetCredentialProviderConfigurationException ||
                primaryErr is GetCredentialUnsupportedException ||
                primaryErr is GetCredentialUnknownException ||
                primaryErr is GetCredentialInterruptedException
            if (!shouldTryFallback) {
                throw primaryErr
            }
            Log.w(TAG, "Primary Google Sign-In option failed (${primaryErr.javaClass.simpleName}: ${primaryErr.message}); falling back to GetGoogleIdOption")
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (_: Exception) {}
            val fallbackOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(false)
                .build()
            val fallbackRequest = GetCredentialRequest.Builder()
                .addCredentialOption(fallbackOption)
                .build()
            credentialManager.getCredential(activity, fallbackRequest)
        }
    }

    /**
     * Interactive Google Sign-In using GetSignInWithGoogleOption with GetGoogleIdOption fallback.
     * Surfaces signing-certificate / configuration diagnostics instead of silent bounce-backs.
     */
    fun launchGoogleSignIn(
        context: Context,
        credentialManager: CredentialManager = CredentialManager.create(context),
        scope: CoroutineScope,
        onBeforeFirebaseSignIn: () -> Unit = {},
        onSignInAborted: () -> Unit = {},
        onAuthSuccess: (FirebaseUser) -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: () -> Unit = {}
    ) {
        val clientId = resolveWebClientId(context)
        if (clientId.isBlank()) {
            onAuthError("Google Sign-In is not configured yet (missing default_web_client_id).")
            return
        }

        val activity = context.findActivity() ?: run {
            onAuthError("Unable to open Google Sign-In dialog from this screen.")
            return
        }

        scope.launch {
            var transitionStarted = false
            try {
                val result = requestInteractiveCredentialWithFallback(
                    activity = activity,
                    credentialManager = credentialManager,
                    clientId = clientId
                )
                val cred = result.credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    transitionStarted = true
                    onBeforeFirebaseSignIn()
                    val authResult = Firebase.auth
                        .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                        .await()
                    val firebaseUser = authResult.user
                    if (firebaseUser != null) {
                        onAuthSuccess(firebaseUser)
                    } else {
                        onSignInAborted()
                        onAuthError("Google Sign-In completed without a Firebase user.")
                    }
                } else {
                    onAuthError("Unexpected credential type received.")
                }
            } catch (e: GetCredentialCancellationException) {
                if (transitionStarted) onSignInAborted()
                val sha1 = getAppSigningSha1(activity)
                val diagnostic = buildCancellationDiagnosticMessage(e.message, sha1)
                Log.w(TAG, "Google Sign-In flow cancelled (sha1=$sha1): ${e.message}", e)
                if (diagnostic != null) {
                    onAuthError(diagnostic)
                } else {
                    onAuthCancelled()
                }
            } catch (e: NoCredentialException) {
                if (transitionStarted) onSignInAborted()
                Log.w(TAG, "No Google credential available on device: ${e.message}", e)
                onAuthError("No Google account found on this device. Please add a Google account in your phone settings and try again.")
            } catch (e: CancellationException) {
                if (transitionStarted) onSignInAborted()
                throw e
            } catch (e: Exception) {
                if (transitionStarted) onSignInAborted()
                val sha1 = getAppSigningSha1(activity)
                Log.e(TAG, "Google Sign-In failed (sha1=$sha1)", e)
                val diagnostic = if (!sha1.isNullOrBlank() && !isRegisteredSigningSha1(sha1)) {
                    "Google Sign-In failed (${e.localizedMessage ?: "error"}). Check that this APK's SHA-1 ($sha1) is registered in Firebase Console."
                } else {
                    e.localizedMessage ?: "Google Sign-In failed. Please try again."
                }
                onAuthError(diagnostic)
            }
        }
    }

    suspend fun clearCredentialStateOnly(context: Context) {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            }
        }
    }

    suspend fun signOut(context: Context, clearCredentialState: Boolean = false) {
        withContext(NonCancellable) {
            try {
                if (clearCredentialState) {
                    CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                try {
                    Firebase.auth.signOut()
                } catch (_: Exception) {}
            }
        }
    }
}
