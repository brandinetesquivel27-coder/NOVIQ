package com.example.data.auth

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.ui.screens.ActiveStudentAccount
import com.google.android.gms.auth.api.identity.GetSignInIntentRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "Auth"
private const val FIREBASE_CREDENTIAL_TIMEOUT_MS = 8_000L

/**
 * Fallback Web Client ID associated with Noviq's Firebase project.
 * Used when the dynamically generated resources are loaded with alternative package namespaces.
 */
const val DEFAULT_GOOGLE_WEB_CLIENT_ID = "409610288280-busfumka9628mjkmq8qa1cv4v9lp3mfp.apps.googleusercontent.com"

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun resolveGoogleWebClientId(context: Context): String {
    val fromAppR = runCatching {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (resId != 0) context.getString(resId).trim() else ""
    }.getOrNull()?.takeIf { it.isNotBlank() }

    if (fromAppR != null) return fromAppR

    val fromExampleRes = runCatching {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", "com.example")
        if (resId != 0) context.getString(resId).trim() else ""
    }.getOrNull()?.takeIf { it.isNotBlank() }

    if (fromExampleRes != null) return fromExampleRes

    return DEFAULT_GOOGLE_WEB_CLIENT_ID
}

fun FirebaseAuth?.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val firebaseAuth = this@authStateFlow
    if (firebaseAuth == null) {
        trySend(null)
        awaitClose { }
        return@callbackFlow
    }
    trySend(firebaseAuth.currentUser)
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    firebaseAuth.addAuthStateListener(listener)
    awaitClose { firebaseAuth.removeAuthStateListener(listener) }
}

private suspend fun finalizeGoogleSignIn(
    idToken: String,
    email: String,
    displayName: String?,
    photoUrl: String?,
    auth: FirebaseAuth?
): ActiveStudentAccount = withContext(Dispatchers.IO) {
    val safeName = displayName?.takeIf { it.isNotBlank() }
        ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }.ifBlank { "Estudiante" }

    val activeAuth = auth ?: runCatching { Firebase.auth }.getOrNull()
    var resolvedUid = email.ifBlank { "google_user" }
    if (activeAuth != null && idToken.isNotBlank()) {
        val firebaseResult = runCatching {
            withTimeoutOrNull(FIREBASE_CREDENTIAL_TIMEOUT_MS) {
                activeAuth.signInWithCredential(
                    GoogleAuthProvider.getCredential(idToken, null)
                ).await()
            }
        }
        firebaseResult.onSuccess { authResult ->
            val firebaseUid = authResult?.user?.uid ?: activeAuth.currentUser?.uid
            if (!firebaseUid.isNullOrBlank()) {
                resolvedUid = firebaseUid
            }
        }.onFailure { err ->
            Log.w(TAG, "Firebase signInWithCredential notice: ${err.message}, proceeding with Google profile")
            activeAuth.currentUser?.uid?.takeIf { it.isNotBlank() }?.let { resolvedUid = it }
        }
    }

    ActiveStudentAccount(
        uid = resolvedUid,
        displayName = safeName,
        email = email.takeIf { it.isNotBlank() },
        photoUrl = photoUrl
    )
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager?,
    onAuthSuccess: (ActiveStudentAccount) -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    try {
        val auth = runCatching { Firebase.auth }.getOrNull()
        val user = auth?.currentUser
        if (user != null) {
            onAuthSuccess(
                ActiveStudentAccount(
                    uid = user.uid,
                    displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Estudiante",
                    email = user.email,
                    photoUrl = user.photoUrl?.toString()
                )
            )
            return
        }
        if (credentialManager == null) {
            onUnauthenticated()
            return
        }

        val activityOrContext = context.findActivity() ?: context
        val clientId = resolveGoogleWebClientId(context)

        val googleIdOption = try {
            GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(true)
                .build()
        } catch (_: Throwable) {
            onUnauthenticated()
            return
        }

        val request = try {
            GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
        } catch (_: Throwable) {
            onUnauthenticated()
            return
        }

        scope.launch {
            try {
                val result = withTimeoutOrNull(2_800L) {
                    credentialManager.getCredential(activityOrContext, request)
                }
                val cred = result?.credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(cred.data)
                    val studentAccount = finalizeGoogleSignIn(
                        idToken = googleIdTokenCredential.idToken,
                        email = googleIdTokenCredential.id,
                        displayName = googleIdTokenCredential.displayName,
                        photoUrl = googleIdTokenCredential.profilePictureUri?.toString(),
                        auth = auth
                    )
                    withContext(Dispatchers.Main.immediate) {
                        onAuthSuccess(studentAccount)
                    }
                } else {
                    withContext(Dispatchers.Main.immediate) {
                        onUnauthenticated()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                withContext(Dispatchers.Main.immediate) {
                    onUnauthenticated()
                }
            }
        }
    } catch (_: Throwable) {
        onUnauthenticated()
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager?,
    onAuthSuccess: (ActiveStudentAccount) -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
    onLaunchFallbackIntent: ((PendingIntent) -> Unit)? = null
) {
    try {
        val activity = context.findActivity()
        if (activity == null) {
            onAuthError("No se encontró una ventana activa para iniciar sesión. Usa 'Modo invitado'.")
            return
        }
        val clientId = resolveGoogleWebClientId(activity)
        val auth = runCatching { Firebase.auth }.getOrNull()

        scope.launch {
            if (credentialManager != null) {
                // Strategy 1: Standard Material Sign-In With Google via Credential Manager
                val primaryResult = tryCredentialFlow(
                    credentialManager = credentialManager,
                    activity = activity,
                    request = runCatching {
                        GetCredentialRequest.Builder()
                            .addCredentialOption(
                                GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                            )
                            .build()
                    }.getOrNull(),
                    auth = auth
                )

                when (primaryResult) {
                    is CredentialAttemptResult.Success -> {
                        withContext(Dispatchers.Main.immediate) {
                            onAuthSuccess(primaryResult.account)
                        }
                        return@launch
                    }
                    is CredentialAttemptResult.Cancelled -> {
                        if (!looksLikePlayServicesFailure(primaryResult.detail)) {
                            withContext(Dispatchers.Main.immediate) {
                                onAuthCancelled()
                            }
                            return@launch
                        }
                        Log.w(TAG, "Primary Sign-In cancellation looked like Play Services error (${primaryResult.detail}); trying fallback")
                    }
                    is CredentialAttemptResult.Failed -> {
                        Log.w(TAG, "Primary GetSignInWithGoogleOption failed (${primaryResult.reason}); trying GetGoogleIdOption")
                    }
                }

                // Strategy 2: Universal GetGoogleIdOption (works across OEM ROMs / older GMS builds)
                val secondaryResult = tryCredentialFlow(
                    credentialManager = credentialManager,
                    activity = activity,
                    request = runCatching {
                        GetCredentialRequest.Builder()
                            .addCredentialOption(
                                GetGoogleIdOption.Builder()
                                    .setFilterByAuthorizedAccounts(false)
                                    .setServerClientId(clientId)
                                    .setAutoSelectEnabled(false)
                                    .build()
                            )
                            .build()
                    }.getOrNull(),
                    auth = auth
                )

                when (secondaryResult) {
                    is CredentialAttemptResult.Success -> {
                        withContext(Dispatchers.Main.immediate) {
                            onAuthSuccess(secondaryResult.account)
                        }
                        return@launch
                    }
                    is CredentialAttemptResult.Cancelled -> {
                        if (!looksLikePlayServicesFailure(secondaryResult.detail)) {
                            withContext(Dispatchers.Main.immediate) {
                                onAuthCancelled()
                            }
                            return@launch
                        }
                    }
                    is CredentialAttemptResult.Failed -> {
                        Log.w(TAG, "Secondary GetGoogleIdOption failed (${secondaryResult.reason}); trying Identity SignInIntent")
                    }
                }
            }

            // Strategy 3: Google Identity Services Sign-In Intent fallback (legacy Play Services compatibility)
            if (onLaunchFallbackIntent != null) {
                val pendingIntentResult = runCatching {
                    val intentRequest = GetSignInIntentRequest.builder()
                        .setServerClientId(clientId)
                        .build()
                    Identity.getSignInClient(activity).getSignInIntent(intentRequest).await()
                }
                val pendingIntent = pendingIntentResult.getOrNull()
                if (pendingIntent != null) {
                    withContext(Dispatchers.Main.immediate) {
                        onLaunchFallbackIntent(pendingIntent)
                    }
                    return@launch
                } else {
                    Log.w(TAG, "Identity.getSignInIntent fallback unavailable", pendingIntentResult.exceptionOrNull())
                }
            }

            withContext(Dispatchers.Main.immediate) {
                onAuthError(
                    "No se pudo completar la verificación con Google en este dispositivo. " +
                        "Comprueba tu conexión y Google Play Services, o entra con 'Modo invitado'."
                )
            }
        }
    } catch (e: Throwable) {
        onAuthError("Error al iniciar sesión: ${e.localizedMessage ?: "desconocido"}. Usa 'Modo invitado'.")
    }
}

fun handleGoogleSignInActivityResult(
    context: Context,
    resultData: Intent?,
    onAuthSuccess: (ActiveStudentAccount) -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit,
    scope: CoroutineScope
) {
    val activity = context.findActivity() ?: context
    try {
        val credential = Identity.getSignInClient(activity).getSignInCredentialFromIntent(resultData)
        val idToken = credential.googleIdToken.orEmpty()
        val email = credential.id
        if (email.isBlank() && idToken.isBlank()) {
            onAuthCancelled()
            return
        }
        val auth = runCatching { Firebase.auth }.getOrNull()
        scope.launch {
            val studentAccount = finalizeGoogleSignIn(
                idToken = idToken,
                email = email,
                displayName = credential.displayName,
                photoUrl = credential.profilePictureUri?.toString(),
                auth = auth
            )
            withContext(Dispatchers.Main.immediate) {
                onAuthSuccess(studentAccount)
            }
        }
    } catch (e: ApiException) {
        if (e.statusCode == CommonStatusCodes.CANCELED) {
            onAuthCancelled()
        } else {
            Log.w(TAG, "Google Identity Intent ApiException code=${e.statusCode}", e)
            onAuthError(
                "Google Play Services devolvió el código ${e.statusCode} al verificar la cuenta. " +
                    "Puedes reintentar o entrar con 'Modo invitado'."
            )
        }
    } catch (e: Throwable) {
        Log.e(TAG, "Unexpected error handling Google Identity Intent result", e)
        onAuthError("No se pudo leer la cuenta seleccionada. Intenta nuevamente o entra con 'Modo invitado'.")
    }
}

private sealed interface CredentialAttemptResult {
    data class Success(val account: ActiveStudentAccount) : CredentialAttemptResult
    data class Cancelled(val detail: String) : CredentialAttemptResult
    data class Failed(val reason: String) : CredentialAttemptResult
}

private suspend fun tryCredentialFlow(
    credentialManager: CredentialManager,
    activity: Activity,
    request: GetCredentialRequest?,
    auth: FirebaseAuth?
): CredentialAttemptResult {
    if (request == null) return CredentialAttemptResult.Failed("Invalid credential request")
    return try {
        val result = credentialManager.getCredential(activity, request)
        val cred = result.credential
        if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(cred.data)
            val account = finalizeGoogleSignIn(
                idToken = googleIdTokenCredential.idToken,
                email = googleIdTokenCredential.id,
                displayName = googleIdTokenCredential.displayName,
                photoUrl = googleIdTokenCredential.profilePictureUri?.toString(),
                auth = auth
            )
            CredentialAttemptResult.Success(account)
        } else {
            CredentialAttemptResult.Failed("Unexpected credential type: ${cred.type}")
        }
    } catch (e: GetCredentialCancellationException) {
        CredentialAttemptResult.Cancelled(e.errorMessage?.toString().orEmpty().ifBlank { e.message.orEmpty() })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        CredentialAttemptResult.Failed(e.localizedMessage ?: e.javaClass.simpleName)
    }
}

private fun looksLikePlayServicesFailure(detail: String): Boolean {
    val lower = detail.lowercase()
    if (lower.isBlank()) return false
    return lower.contains("16:") ||
        lower.contains("10:") ||
        lower.contains("17:") ||
        lower.contains("8:") ||
        lower.contains("28444") ||
        lower.contains("developer") ||
        lower.contains("caller") ||
        lower.contains("whitelisted") ||
        lower.contains("cannot find") ||
        lower.contains("reauth") ||
        lower.contains("failed") ||
        lower.contains("unavailable") ||
        lower.contains("play services") ||
        lower.contains("sha")
}

fun signOutUser(
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager?.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Throwable) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                runCatching { Firebase.auth.signOut() }
                withContext(Dispatchers.Main.immediate) {
                    onSignOutComplete()
                }
            }
        }
    }
}
