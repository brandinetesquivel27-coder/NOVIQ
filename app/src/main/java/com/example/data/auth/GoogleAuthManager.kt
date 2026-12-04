package com.example.data.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.util.Log
import android.webkit.CookieManager
import com.example.ui.screens.ActiveStudentAccount
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.net.URLDecoder
import java.net.URLEncoder

private const val TAG = "Auth"
private const val FIREBASE_CREDENTIAL_TIMEOUT_MS = 18_000L

/**
 * Structured diagnostic information displayed to the user if Google OAuth or
 * Firebase Auth fails at any step, eliminating silent sign-in loops.
 */
data class AuthDiagnosticError(
    val code: String,
    val title: String,
    val message: String,
    val technicalDetail: String
) {
    fun toFormattedDetail(): String = "$code — $message\nDetalle técnico: $technicalDetail"
}

class AuthDiagnosticException(
    val diagnostic: AuthDiagnosticError,
    cause: Throwable? = null
) : IllegalStateException("${diagnostic.code}: ${diagnostic.message}", cause)

data class GoogleOAuthSessionSpec(
    val authorizationUrl: String,
    val redirectUriPrefix: String,
    val expectedState: String,
    val webClientId: String,
    val projectId: String
)

sealed interface GoogleOAuthCallbackResult {
    data object NotCallbackUrl : GoogleOAuthCallbackResult
    data class IdTokenSuccess(val idToken: String) : GoogleOAuthCallbackResult
    data object CancelledByUser : GoogleOAuthCallbackResult
    data class Failed(val diagnostic: AuthDiagnosticError) : GoogleOAuthCallbackResult
}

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

    return ""
}

fun resolveFirebaseProjectId(context: Context): String {
    val fromAppR = runCatching {
        val resId = context.resources.getIdentifier("project_id", "string", context.packageName)
        if (resId != 0) context.getString(resId).trim() else ""
    }.getOrNull()?.takeIf { it.isNotBlank() }
    if (fromAppR != null) return fromAppR

    val fromExampleRes = runCatching {
        val resId = context.resources.getIdentifier("project_id", "string", "com.example")
        if (resId != 0) context.getString(resId).trim() else ""
    }.getOrNull()?.takeIf { it.isNotBlank() }
    if (fromExampleRes != null) return fromExampleRes

    return ""
}

/**
 * Builds a pure Google OAuth 2.0 Web Authorization URL using the Web Client ID (client_type = 3)
 * and Firebase Auth handler redirect URI from google-services.json.
 * This completely avoids Firebase Auth's native `startActivityForSignInWithProvider` and
 * Google Play Services Credential Manager, eliminating `invalid-cert-hash` and `GMS_16` on all devices.
 */
fun buildGoogleOAuthSessionSpec(
    context: Context,
    state: String,
    nonce: String
): Result<GoogleOAuthSessionSpec> {
    val webClientId = resolveGoogleWebClientId(context)
    if (webClientId.isBlank()) {
        return Result.failure(
            AuthDiagnosticException(
                AuthDiagnosticError(
                    code = "MISSING_WEB_CLIENT_ID",
                    title = "Falta configuración OAuth Web",
                    message = "No se encontró el Web Client ID (default_web_client_id) generado desde app/google-services.json.",
                    technicalDetail = "default_web_client_id está vacío en los recursos compilados."
                )
            )
        )
    }

    val projectId = resolveFirebaseProjectId(context)
    if (projectId.isBlank()) {
        return Result.failure(
            AuthDiagnosticException(
                AuthDiagnosticError(
                    code = "MISSING_PROJECT_ID",
                    title = "Falta ID del proyecto Firebase",
                    message = "No se encontró project_id generado desde app/google-services.json.",
                    technicalDetail = "project_id está vacío en los recursos compilados."
                )
            )
        )
    }

    val redirectUri = "https://$projectId.firebaseapp.com/__/auth/handler"
    fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    val authUrl = buildString {
        append("https://accounts.google.com/o/oauth2/v2/auth")
        append("?client_id=").append(enc(webClientId))
        append("&redirect_uri=").append(enc(redirectUri))
        append("&response_type=").append(enc("id_token"))
        append("&scope=").append(enc("openid email profile"))
        append("&nonce=").append(enc(nonce))
        append("&state=").append(enc(state))
        append("&prompt=").append(enc("select_account"))
    }

    return Result.success(
        GoogleOAuthSessionSpec(
            authorizationUrl = authUrl,
            redirectUriPrefix = redirectUri,
            expectedState = state,
            webClientId = webClientId,
            projectId = projectId
        )
    )
}

/**
 * Parses a redirect URL from Google OAuth 2.0 (either fragment `#id_token=...` or query `?error=...`).
 */
fun parseGoogleOAuthCallbackUrl(
    rawUrl: String,
    redirectUriPrefix: String,
    expectedState: String? = null
): GoogleOAuthCallbackResult {
    if (rawUrl.isBlank()) return GoogleOAuthCallbackResult.NotCallbackUrl
    val normalizedPrefix = redirectUriPrefix.trimEnd('/')
    if (!rawUrl.startsWith(normalizedPrefix, ignoreCase = true)) {
        return GoogleOAuthCallbackResult.NotCallbackUrl
    }

    val params = linkedMapOf<String, String>()
    fun collectPairs(segment: String?) {
        if (segment.isNullOrBlank()) return
        segment.split("&").forEach { pair ->
            if (pair.isBlank()) return@forEach
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val k = runCatching { URLDecoder.decode(pair.substring(0, idx), "UTF-8") }.getOrDefault(pair.substring(0, idx))
                val v = runCatching { URLDecoder.decode(pair.substring(idx + 1), "UTF-8") }.getOrDefault(pair.substring(idx + 1))
                params[k] = v
            }
        }
    }

    val uri = runCatching { Uri.parse(rawUrl) }.getOrNull()
    if (uri != null) {
        collectPairs(uri.encodedQuery)
        collectPairs(uri.encodedFragment)
    } else {
        val qStart = rawUrl.indexOf('?')
        val fStart = rawUrl.indexOf('#')
        if (qStart >= 0) {
            val qEnd = if (fStart > qStart) fStart else rawUrl.length
            collectPairs(rawUrl.substring(qStart + 1, qEnd))
        }
        if (fStart >= 0) {
            collectPairs(rawUrl.substring(fStart + 1))
        }
    }

    val oauthError = params["error"]?.trim()
    if (!oauthError.isNullOrEmpty()) {
        val desc = params["error_description"]?.trim().orEmpty()
        if (oauthError.equals("access_denied", ignoreCase = true)) {
            return GoogleOAuthCallbackResult.CancelledByUser
        }
        return GoogleOAuthCallbackResult.Failed(
            AuthDiagnosticError(
                code = "OAUTH_${oauthError.uppercase()}",
                title = "Error en autorización web de Google",
                message = desc.ifBlank { "Google devolvió el error OAuth '$oauthError' durante el inicio de sesión." },
                technicalDetail = "url_error=$oauthError | desc=$desc"
            )
        )
    }

    val returnedState = params["state"]?.trim()
    if (!expectedState.isNullOrBlank() && !returnedState.isNullOrBlank() && returnedState != expectedState) {
        return GoogleOAuthCallbackResult.Failed(
            AuthDiagnosticError(
                code = "OAUTH_STATE_MISMATCH",
                title = "Verificación de estado OAuth inválida",
                message = "La respuesta de Google no coincide con la sesión iniciada. Intenta nuevamente.",
                technicalDetail = "expectedState=$expectedState, returnedState=$returnedState"
            )
        )
    }

    val idToken = params["id_token"]?.trim().orEmpty()
    if (idToken.isBlank()) {
        return GoogleOAuthCallbackResult.Failed(
            AuthDiagnosticError(
                code = "MISSING_ID_TOKEN",
                title = "No se recibió el idToken web",
                message = "Google redirigió correctamente pero no entregó el token de identidad (id_token).",
                technicalDetail = "callback keys=${params.keys.joinToString(",")}"
            )
        )
    }

    return GoogleOAuthCallbackResult.IdTokenSuccess(idToken)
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

private fun buildAuthDiagnostic(
    error: Throwable?,
    fallbackCode: String = "AUTH_UNKNOWN",
    rawContext: String = ""
): AuthDiagnosticError {
    if (error is AuthDiagnosticException) return error.diagnostic

    val detail = listOfNotNull(
        rawContext.takeIf { it.isNotBlank() },
        error?.localizedMessage?.takeIf { it.isNotBlank() },
        error?.message?.takeIf { it.isNotBlank() },
        error?.javaClass?.simpleName
    ).distinct().joinToString(" | ").ifBlank { "Sin detalle adicional del proveedor." }

    return when (error) {
        is FirebaseAuthException -> {
            val code = error.errorCode.ifBlank { "FIREBASE_AUTH_ERROR" }
            val humanMsg = when (code) {
                "ERROR_INVALID_CREDENTIAL", "ERROR_INVALID_IDP_RESPONSE" ->
                    "El token OAuth web de Google fue rechazado o expiró (verifica que el Web Client ID coincida con Firebase)."
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    "El proveedor de Google Sign-In no está habilitado en Firebase Authentication."
                "ERROR_USER_DISABLED" ->
                    "Esta cuenta de Google está deshabilitada en el proyecto Firebase."
                "ERROR_NETWORK_REQUEST_FAILED" ->
                    "Error de red al conectar con los servidores de autenticación de Firebase."
                else ->
                    "Firebase Authentication devolvió el error $code al validar tu cuenta."
            }
            AuthDiagnosticError(
                code = code,
                title = "Error de Firebase Auth ($code)",
                message = humanMsg,
                technicalDetail = detail
            )
        }
        is FirebaseNetworkException -> AuthDiagnosticError(
            code = "NETWORK_ERROR",
            title = "Sin conexión estable",
            message = "No se pudo conectar con Firebase Authentication. Revisa tu conexión Wi-Fi o datos móviles.",
            technicalDetail = detail
        )
        is TimeoutCancellationException -> AuthDiagnosticError(
            code = "AUTH_TIMEOUT",
            title = "Tiempo de espera agotado",
            message = "La verificación con Firebase Auth tardó demasiado tras completar el acceso web. Intenta de nuevo.",
            technicalDetail = detail
        )
        else -> AuthDiagnosticError(
            code = fallbackCode,
            title = "No se pudo completar el inicio de sesión",
            message = "Ocurrió un fallo al autenticar tu cuenta de Google con Firebase ($fallbackCode).",
            technicalDetail = detail
        )
    }
}

private suspend fun finalizeGoogleSignIn(
    idToken: String,
    auth: FirebaseAuth?
): ActiveStudentAccount = withContext(Dispatchers.IO) {
    if (idToken.isBlank()) {
        throw AuthDiagnosticException(
            AuthDiagnosticError(
                code = "MISSING_ID_TOKEN",
                title = "Credencial sin idToken",
                message = "No se recibió un idToken web válido de Google.",
                technicalDetail = "idToken vacío."
            )
        )
    }

    val activeAuth = auth ?: runCatching { Firebase.auth }.getOrNull()
        ?: throw AuthDiagnosticException(
            AuthDiagnosticError(
                code = "FIREBASE_AUTH_UNAVAILABLE",
                title = "Firebase Auth no inicializado",
                message = "No se pudo inicializar Firebase Authentication en este dispositivo.",
                technicalDetail = "Firebase.auth devolvió null."
            )
        )

    val authResult = try {
        withTimeout(FIREBASE_CREDENTIAL_TIMEOUT_MS) {
            activeAuth.signInWithCredential(
                GoogleAuthProvider.getCredential(idToken, null)
            ).await()
        }
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Firebase signInWithCredential timed out", e)
        throw AuthDiagnosticException(buildAuthDiagnostic(e, fallbackCode = "AUTH_TIMEOUT"), e)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Log.e(TAG, "Firebase signInWithCredential failed", e)
        throw AuthDiagnosticException(buildAuthDiagnostic(e, fallbackCode = "FIREBASE_SIGNIN_FAILED"), e)
    }

    val firebaseUser = authResult.user ?: activeAuth.currentUser
        ?: throw AuthDiagnosticException(
            AuthDiagnosticError(
                code = "FIREBASE_USER_NULL",
                title = "Sesión de Firebase no confirmada",
                message = "Firebase validó el token web pero no devolvió un usuario autenticado.",
                technicalDetail = "authResult.user y activeAuth.currentUser son null."
            )
        )

    val resolvedUid = firebaseUser.uid.takeIf { it.isNotBlank() }
        ?: throw AuthDiagnosticException(
            AuthDiagnosticError(
                code = "FIREBASE_UID_EMPTY",
                title = "UID de usuario vacío",
                message = "La cuenta autenticada no tiene un identificador UID válido.",
                technicalDetail = "firebaseUser.uid está en blanco."
            )
        )

    val safeName = firebaseUser.displayName?.takeIf { it.isNotBlank() }
        ?: firebaseUser.email?.substringBefore("@")?.replaceFirstChar { it.uppercase() }?.ifBlank { "Estudiante" }
        ?: "Estudiante"

    ActiveStudentAccount(
        uid = resolvedUid,
        displayName = safeName,
        email = firebaseUser.email?.takeIf { it.isNotBlank() },
        photoUrl = firebaseUser.photoUrl?.toString()
    )
}

fun completeGoogleSignInWithWebIdToken(
    idToken: String,
    onAuthSuccess: (ActiveStudentAccount) -> Unit,
    onAuthError: (AuthDiagnosticError) -> Unit,
    scope: CoroutineScope
) {
    val auth = runCatching { Firebase.auth }.getOrNull()
    scope.launch {
        try {
            val studentAccount = finalizeGoogleSignIn(idToken = idToken, auth = auth)
            withContext(Dispatchers.Main.immediate) {
                onAuthSuccess(studentAccount)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            val diagnostic = buildAuthDiagnostic(e, fallbackCode = "FIREBASE_WEB_CREDENTIAL_ERROR")
            withContext(Dispatchers.Main.immediate) {
                onAuthError(diagnostic)
            }
        }
    }
}

fun attemptAutoSignIn(
    onAuthSuccess: (ActiveStudentAccount) -> Unit,
    onUnauthenticated: () -> Unit
) {
    try {
        val auth = runCatching { Firebase.auth }.getOrNull()
        val user = auth?.currentUser
        if (user != null && user.uid.isNotBlank()) {
            val safeName = user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")?.replaceFirstChar { it.uppercase() }?.ifBlank { "Estudiante" }
                ?: "Estudiante"
            onAuthSuccess(
                ActiveStudentAccount(
                    uid = user.uid,
                    displayName = safeName,
                    email = user.email,
                    photoUrl = user.photoUrl?.toString()
                )
            )
            return
        }
        onUnauthenticated()
    } catch (_: Throwable) {
        onUnauthenticated()
    }
}

fun signOutUser(
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                withContext(Dispatchers.Main.immediate) {
                    runCatching {
                        val cm = CookieManager.getInstance()
                        cm.removeAllCookies(null)
                        cm.flush()
                    }
                }
            } catch (e: Throwable) {
                Log.w(TAG, "Failed to clear WebView cookies: ${e.message}")
            } finally {
                runCatching { Firebase.auth.signOut() }
                withContext(Dispatchers.Main.immediate) {
                    onSignOutComplete()
                }
            }
        }
    }
}
