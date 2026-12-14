package com.example.util

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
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

    /**
     * Interactive Google Sign-In using a single GetSignInWithGoogleOption request.
     * Catches GetCredentialCancellationException separately to reset loading state cleanly.
     */
    fun launchGoogleSignIn(
        context: Context,
        credentialManager: CredentialManager = CredentialManager.create(context),
        scope: CoroutineScope,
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

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            try {
                val result = credentialManager.getCredential(activity, request)
                val cred = result.credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val authResult = Firebase.auth
                        .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                        .await()
                    val firebaseUser = authResult.user
                    if (firebaseUser != null) {
                        onAuthSuccess(firebaseUser)
                    } else {
                        onAuthError("Google Sign-In completed without a Firebase user.")
                    }
                } else {
                    onAuthError("Unexpected credential type received.")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                onAuthCancelled()
            } catch (e: NoCredentialException) {
                Log.w(TAG, "No Google credential available on device: ${e.message}", e)
                onAuthError("No Google account found on this device. Please add a Google account in your phone settings and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                onAuthError(e.localizedMessage ?: "Google Sign-In failed. Please try again.")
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
