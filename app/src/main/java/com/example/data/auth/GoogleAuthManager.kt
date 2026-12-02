package com.example.data.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.ui.screens.ActiveStudentAccount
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
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "Auth"

/**
 * Fallback Web Client ID associated with Noviq's Firebase project.
 * Used when the dynamically generated resources are loaded with alternative package namespaces.
 */
const val DEFAULT_GOOGLE_WEB_CLIENT_ID = "409610288280-busfumka9628mjkmq8qa1cv4v9lp3mfp.apps.googleusercontent.com"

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

    val fromPkgRes = runCatching {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (resId != 0) context.getString(resId).trim() else ""
    }.getOrNull()?.takeIf { it.isNotBlank() }

    if (fromPkgRes != null) return fromPkgRes

    return DEFAULT_GOOGLE_WEB_CLIENT_ID
}

fun FirebaseAuth?.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val firebaseAuth = this@authStateFlow
    if (firebaseAuth == null) {
        trySend(null)
        awaitClose { }
        return@callbackFlow
    }
    // Emit current user immediately on subscription
    trySend(firebaseAuth.currentUser)
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    firebaseAuth.addAuthStateListener(listener)
    awaitClose { firebaseAuth.removeAuthStateListener(listener) }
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
                val result = credentialManager.getCredential(context, request)
                val cred = result.credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(cred.data)
                    val token = googleIdTokenCredential.idToken
                    val email = googleIdTokenCredential.id
                    val displayName = googleIdTokenCredential.displayName?.takeIf { it.isNotBlank() }
                        ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }
                    val photoUrl = googleIdTokenCredential.profilePictureUri?.toString()

                    val studentAccount = ActiveStudentAccount(
                        uid = email,
                        displayName = displayName,
                        email = email,
                        photoUrl = photoUrl
                    )

                    val activeAuth = auth ?: runCatching { Firebase.auth }.getOrNull()
                    if (activeAuth != null) {
                        runCatching {
                            activeAuth.signInWithCredential(
                                GoogleAuthProvider.getCredential(token, null)
                            ).await()
                        }.onFailure { err ->
                            Log.w(TAG, "Silent Firebase signInWithCredential failed: ${err.message}")
                        }
                    }
                    onAuthSuccess(studentAccount)
                } else {
                    onUnauthenticated()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                onUnauthenticated()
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
    onAuthCancelled: () -> Unit = {}
) {
    try {
        if (credentialManager == null) {
            onAuthError("Los servicios de Google no están disponibles en este dispositivo. Usa 'Continuar como invitado'.")
            return
        }
        val clientId = resolveGoogleWebClientId(context)

        val activity = context as? Activity
        if (activity == null) {
            onAuthError("No se encontró una actividad válida para iniciar sesión.")
            return
        }

        val signInOption = try {
            GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        } catch (e: Throwable) {
            onAuthError("Google Sign-In no disponible en este dispositivo (${e.localizedMessage ?: "error"}). Usa 'Continuar como invitado'.")
            return
        }

        val request = try {
            GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()
        } catch (e: Throwable) {
            onAuthError("Error al solicitar credenciales. Usa 'Continuar como invitado'.")
            return
        }

        val auth = runCatching { Firebase.auth }.getOrNull()

        scope.launch {
            try {
                val result = credentialManager.getCredential(activity, request)
                val cred = result.credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(cred.data)
                    val token = googleIdTokenCredential.idToken
                    val email = googleIdTokenCredential.id
                    val displayName = googleIdTokenCredential.displayName?.takeIf { it.isNotBlank() }
                        ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }
                    val photoUrl = googleIdTokenCredential.profilePictureUri?.toString()

                    val studentAccount = ActiveStudentAccount(
                        uid = email,
                        displayName = displayName,
                        email = email,
                        photoUrl = photoUrl
                    )

                    if (auth != null) {
                        runCatching {
                            auth.signInWithCredential(
                                GoogleAuthProvider.getCredential(token, null)
                            ).await()
                        }.onFailure { err ->
                            Log.w(TAG, "Firebase signInWithCredential notice: ${err.message}, proceeding with Google Account")
                        }
                    }

                    onAuthSuccess(studentAccount)
                } else {
                    onAuthError("Tipo de credencial inesperado. Intenta 'Continuar como invitado'.")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
                onAuthCancelled()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(TAG, "Google Sign-In failed", e)
                onAuthError(e.localizedMessage ?: "No se pudo completar el inicio de sesión con Google. Usa 'Continuar como invitado'.")
            }
        }
    } catch (e: Throwable) {
        onAuthError("Error al iniciar sesión: ${e.localizedMessage ?: "desconocido"}. Usa 'Continuar como invitado'.")
    }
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
                onSignOutComplete()
            }
        }
    }
}
