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
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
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

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    @SuppressLint("DiscouragedApi")
    private fun resolveWebClientId(context: Context): String {
        return try {
            val direct = context.getString(com.example.R.string.default_web_client_id).trim()
            if (direct.isNotBlank()) return direct
            val resId = context.resources.getIdentifier(
                "default_web_client_id",
                "string",
                context.packageName
            )
            if (resId != 0) context.getString(resId).trim() else ""
        } catch (_: Exception) {
            try {
                val resId = context.resources.getIdentifier(
                    "default_web_client_id",
                    "string",
                    context.packageName
                )
                if (resId != 0) context.getString(resId).trim() else ""
            } catch (_: Exception) {
                ""
            }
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
        onAuthCancelled: () -> Unit = {},
        onAuthCancelledWithReason: (String) -> Unit = {}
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
                val detail = listOfNotNull(
                    e.message?.takeIf { it.isNotBlank() },
                    e.cause?.message?.takeIf { it.isNotBlank() && it != e.message }
                ).joinToString(" | ")
                Log.w(TAG, "Google Sign-In flow cancelled: $detail", e)
                val isTechnicalFailure = detail.contains("28444") ||
                    detail.contains("developer", ignoreCase = true) ||
                    detail.contains("blocked", ignoreCase = true) ||
                    detail.contains("reauth", ignoreCase = true) ||
                    detail.contains("caller", ignoreCase = true) ||
                    detail.contains("internal", ignoreCase = true) ||
                    detail.contains("failed", ignoreCase = true)
                if (isTechnicalFailure) {
                    onAuthError("Google Sign-In error: $detail")
                } else {
                    onAuthCancelled()
                    onAuthCancelledWithReason(detail)
                }
            } catch (e: FirebaseAuthException) {
                if (transitionStarted) onSignInAborted()
                Log.e(TAG, "Firebase Google credential error (${e.errorCode}): ${e.message}", e)
                onAuthError("Google Sign-In failed (${e.errorCode}): ${e.localizedMessage ?: "Please try again."}")
            } catch (e: NoCredentialException) {
                if (transitionStarted) onSignInAborted()
                Log.w(TAG, "No Google credential available on device: ${e.message}", e)
                onAuthError("No Google account found on this device. Please add a Google account in your phone settings and try again.")
            } catch (e: GetCredentialException) {
                if (transitionStarted) onSignInAborted()
                val detail = listOfNotNull(
                    e.javaClass.simpleName,
                    e.type.takeIf { it.isNotBlank() },
                    e.message?.takeIf { it.isNotBlank() }
                ).joinToString(" — ")
                Log.e(TAG, "Google Sign-In CredentialManager error: $detail", e)
                onAuthError(detail)
            } catch (e: CancellationException) {
                if (transitionStarted) onSignInAborted()
                throw e
            } catch (e: Exception) {
                if (transitionStarted) onSignInAborted()
                Log.e(TAG, "Google Sign-In failed", e)
                onAuthError(e.localizedMessage ?: "Google Sign-In failed. Please try again.")
            }
        }
    }

    /**
     * Browser-based Google Sign-In using Firebase's OAuthProvider (Chrome Custom Tabs).
     * Bypasses Android Credential Manager / Samsung One UI popup cancellations completely
     * and surfaces exact Firebase/Google error messages if anything is blocked server-side.
     */
    fun launchGoogleSignInViaBrowser(
        context: Context,
        scope: CoroutineScope,
        onBeforeFirebaseSignIn: () -> Unit = {},
        onSignInAborted: () -> Unit = {},
        onAuthSuccess: (FirebaseUser) -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: () -> Unit = {}
    ) {
        val activity = context.findActivity() ?: run {
            onAuthError("Unable to open browser sign-in from this screen.")
            return
        }

        val provider = OAuthProvider.newBuilder("google.com")
            .setScopes(listOf("email", "profile"))
            .addCustomParameter("prompt", "select_account")
            .build()

        scope.launch {
            var transitionStarted = false
            try {
                val auth = Firebase.auth
                transitionStarted = true
                onBeforeFirebaseSignIn()
                val pendingTask = auth.pendingAuthResult
                val authResult = (pendingTask ?: auth.startActivityForSignInWithProvider(activity, provider)).await()
                val firebaseUser = authResult.user
                if (firebaseUser != null) {
                    onAuthSuccess(firebaseUser)
                } else {
                    onSignInAborted()
                    onAuthError("Browser Google Sign-In completed without a Firebase user.")
                }
            } catch (e: FirebaseAuthException) {
                if (transitionStarted) onSignInAborted()
                val code = e.errorCode
                val msg = e.localizedMessage ?: e.message.orEmpty()
                Log.e(TAG, "Browser Google Sign-In FirebaseAuthException ($code): $msg", e)
                if (code.equals("ERROR_WEB_CONTEXT_CANCELED", ignoreCase = true) ||
                    msg.contains("canceled by the user", ignoreCase = true) ||
                    msg.contains("cancelled by the user", ignoreCase = true)
                ) {
                    onAuthCancelled()
                } else {
                    onAuthError("Google Sign-In error ($code): ${msg.ifBlank { "Please check Firebase Google Sign-In settings." }}")
                }
            } catch (e: CancellationException) {
                if (transitionStarted) onSignInAborted()
                throw e
            } catch (e: Exception) {
                if (transitionStarted) onSignInAborted()
                val msg = e.localizedMessage ?: e.message.orEmpty()
                Log.e(TAG, "Browser Google Sign-In failed: $msg", e)
                if (msg.contains("canceled by the user", ignoreCase = true) ||
                    msg.contains("cancelled by the user", ignoreCase = true)
                ) {
                    onAuthCancelled()
                } else {
                    onAuthError(msg.ifBlank { "Browser Google Sign-In failed. Please try again." })
                }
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
