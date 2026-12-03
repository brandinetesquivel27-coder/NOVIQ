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
import androidx.credentials.exceptions.GetCredentialException
import com.example.ui.screens.ActiveStudentAccount
import com.google.android.gms.auth.api.identity.GetSignInIntentRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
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
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "Auth"
private const val FIREBASE_CREDENTIAL_TIMEOUT_MS = 15_000L

/**
 * Structured diagnostic information displayed to the user if Google Sign-In or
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
                    "El token de Google fue rechazado o expiró (credencial inválida o Web Client ID no coincidente en Firebase)."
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
            message = "La verificación con Firebase Auth tardó demasiado tras elegir tu cuenta. Intenta de nuevo con mejor conexión.",
            technicalDetail = detail
        )
        is ApiException -> {
            val status = error.statusCode
            val statusName = CommonStatusCodes.getStatusCodeString(status)
            val humanMsg = when (status) {
                10, CommonStatusCodes.DEVELOPER_ERROR ->
                    "Error de configuración SHA-1 / OAuth (código 10: DEVELOPER_ERROR). Verifica que la huella SHA-1 del APK coincida con Firebase."
                7, CommonStatusCodes.NETWORK_ERROR ->
                    "Error de red en Google Play Services (código 7: NETWORK_ERROR). Verifica tu acceso a internet."
                16 ->
                    "Google Play Services no devolvió una credencial válida (código 16). Revisa tu cuenta de Google o actualiza Play Services."
                17, CommonStatusCodes.API_NOT_CONNECTED, CommonStatusCodes.SIGN_IN_REQUIRED ->
                    "Servicios de Google no disponibles o requieren actualización (código $status: $statusName)."
                else ->
                    "Google Sign-In falló con código $status ($statusName)."
            }
            AuthDiagnosticError(
                code = "GMS_$status ($statusName)",
                title = "Error de Google Sign-In ($status)",
                message = humanMsg,
                technicalDetail = detail
            )
        }
        is GetCredentialException -> {
            val shortType = error.type.substringAfterLast('.')
            val lowerDetail = detail.lowercase()
            val inferredCode = when {
                lowerDetail.contains("10:") || lowerDetail.contains("developer") || lowerDetail.contains("sha") || lowerDetail.contains("28444") ->
                    "DEVELOPER_ERROR (10)"
                lowerDetail.contains("network") || lowerDetail.contains("7:") ->
                    "NETWORK_ERROR"
                else -> shortType.ifBlank { fallbackCode }
            }
            val humanMsg = when {
                inferredCode == "DEVELOPER_ERROR (10)" ->
                    "Falta registrar la huella SHA-1 de compilación o el Web Client ID OAuth en Firebase Console (DEVELOPER_ERROR)."
                inferredCode == "NETWORK_ERROR" ->
                    "Error de red al verificar la cuenta de Google en este dispositivo."
                shortType.contains("NoCredential", ignoreCase = true) ->
                    "No hay ninguna cuenta de Google sincronizada o autorizada en este dispositivo."
                shortType.contains("ProviderConfiguration", ignoreCase = true) ->
                    "El proveedor Credential Manager de Google Play Services no está disponible o necesita actualización en este dispositivo."
                else ->
                    "No se pudo completar el selector de cuentas de Google ($inferredCode)."
            }
            AuthDiagnosticError(
                code = inferredCode,
                title = "Error de credencial Google ($inferredCode)",
                message = humanMsg,
                technicalDetail = detail
            )
        }
        else -> {
            val lower = detail.lowercase()
            val code = when {
                lower.contains("10:") || lower.contains("developer_error") || lower.contains("28444") -> "DEVELOPER_ERROR (10)"
                lower.contains("network") -> "NETWORK_ERROR"
                else -> fallbackCode
            }
            AuthDiagnosticError(
                code = code,
                title = "No se pudo completar el inicio de sesión",
                message = "Ocurrió un fallo al autenticar tu cuenta de Google con Firebase ($code).",
                technicalDetail = detail
            )
        }
    }
}

private suspend fun finalizeGoogleSignIn(
    idToken: String,
    email: String,
    displayName: String?,
    photoUrl: String?,
    auth: FirebaseAuth?
): ActiveStudentAccount = withContext(Dispatchers.IO) {
    if (idToken.isBlank()) {
        throw AuthDiagnosticException(
            AuthDiagnosticError(
                code = "MISSING_ID_TOKEN",
                title = "Credencial sin idToken",
                message = "Google no devolvió el token de identidad (idToken). Verifica que el Web Client ID (tipo 3) esté correctamente configurado.",
                technicalDetail = "idToken vacío para la cuenta '$email'."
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

    val safeName = displayName?.takeIf { it.isNotBlank() }
        ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }.ifBlank { "Estudiante" }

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
                message = "Firebase validó la petición pero no devolvió un usuario autenticado.",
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

    ActiveStudentAccount(
        uid = resolvedUid,
        displayName = firebaseUser.displayName?.takeIf { it.isNotBlank() } ?: safeName,
        email = firebaseUser.email?.takeIf { it.isNotBlank() } ?: email.takeIf { it.isNotBlank() },
        photoUrl = firebaseUser.photoUrl?.toString() ?: photoUrl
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
        val clientId = resolveGoogleWebClientId(activityOrContext)
        if (clientId.isBlank()) {
            onUnauthenticated()
            return
        }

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
    onAuthError: (AuthDiagnosticError) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
    onLaunchFallbackIntent: ((PendingIntent, AuthDiagnosticError?) -> Unit)? = null
) {
    try {
        val activity = context.findActivity()
        if (activity == null) {
            onAuthError(
                AuthDiagnosticError(
                    code = "NO_ACTIVE_ACTIVITY",
                    title = "Ventana no disponible",
                    message = "No se encontró una Activity Android activa para mostrar el selector de Google.",
                    technicalDetail = "Context (${context.javaClass.simpleName}) no resuelve a Activity."
                )
            )
            return
        }

        val clientId = resolveGoogleWebClientId(activity)
        if (clientId.isBlank()) {
            onAuthError(
                AuthDiagnosticError(
                    code = "MISSING_WEB_CLIENT_ID",
                    title = "Web Client ID no configurado",
                    message = "Falta R.string.default_web_client_id en los recursos generados de Google Services.",
                    technicalDetail = "Verifica que app/google-services.json contenga el cliente OAuth tipo 3."
                )
            )
            return
        }

        val gmsStatus = runCatching {
            GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(activity)
        }.getOrDefault(ConnectionResult.SUCCESS)

        if (gmsStatus != ConnectionResult.SUCCESS &&
            gmsStatus != ConnectionResult.SERVICE_VERSION_UPDATE_REQUIRED &&
            gmsStatus != ConnectionResult.SERVICE_UPDATING
        ) {
            val gmsLabel = runCatching {
                GoogleApiAvailability.getInstance().getErrorString(gmsStatus)
            }.getOrDefault("CODE_$gmsStatus")
            onAuthError(
                AuthDiagnosticError(
                    code = "PLAY_SERVICES_$gmsStatus",
                    title = "Google Play Services no disponible",
                    message = "Este dispositivo no tiene Google Play Services activo ($gmsLabel). Puedes usar 'Modo invitado'.",
                    technicalDetail = "isGooglePlayServicesAvailable = $gmsStatus ($gmsLabel)"
                )
            )
            return
        }

        val auth = runCatching { Firebase.auth }.getOrNull()
        val activeCredManager = credentialManager ?: runCatching { CredentialManager.create(activity) }.getOrNull()

        scope.launch {
            var latestDiagnostic: AuthDiagnosticError? = null

            if (activeCredManager != null) {
                // Strategy 1: Universal GetGoogleIdOption with filter=false and autoSelect=false (prevents GMS_16 reauth failure)
                val primaryResult = tryCredentialFlow(
                    credentialManager = activeCredManager,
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

                when (primaryResult) {
                    is CredentialAttemptResult.Success -> {
                        withContext(Dispatchers.Main.immediate) {
                            onAuthSuccess(primaryResult.account)
                        }
                        return@launch
                    }
                    is CredentialAttemptResult.FirebaseFailure -> {
                        // Google account was already selected, but Firebase rejected or failed credential sign-in.
                        withContext(Dispatchers.Main.immediate) {
                            onAuthError(primaryResult.diagnostic)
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
                        latestDiagnostic = buildAuthDiagnostic(
                            error = primaryResult.exception,
                            fallbackCode = "GMS_CANCELED_WITH_ERROR",
                            rawContext = primaryResult.detail
                        )
                        Log.w(TAG, "Primary Sign-In cancellation looked like Play Services error (${primaryResult.detail}); trying fallback")
                    }
                    is CredentialAttemptResult.Failed -> {
                        latestDiagnostic = primaryResult.diagnostic
                        Log.w(TAG, "Primary GetGoogleIdOption failed (${primaryResult.diagnostic.code}); trying GetSignInWithGoogleOption")
                    }
                }

                // Strategy 2: Standard GetSignInWithGoogleOption fallback
                val secondaryResult = tryCredentialFlow(
                    credentialManager = activeCredManager,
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

                when (secondaryResult) {
                    is CredentialAttemptResult.Success -> {
                        withContext(Dispatchers.Main.immediate) {
                            onAuthSuccess(secondaryResult.account)
                        }
                        return@launch
                    }
                    is CredentialAttemptResult.FirebaseFailure -> {
                        withContext(Dispatchers.Main.immediate) {
                            onAuthError(secondaryResult.diagnostic)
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
                        latestDiagnostic = buildAuthDiagnostic(
                            error = secondaryResult.exception,
                            fallbackCode = "GMS_CANCELED_WITH_ERROR",
                            rawContext = secondaryResult.detail
                        )
                    }
                    is CredentialAttemptResult.Failed -> {
                        latestDiagnostic = secondaryResult.diagnostic
                        Log.w(TAG, "Secondary GetGoogleIdOption failed (${secondaryResult.diagnostic.code}); trying Identity SignInIntent")
                    }
                }
            }

            // Strategy 3: Google Identity Services Sign-In Intent fallback (native Android container safe, no popups)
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
                        onLaunchFallbackIntent(pendingIntent, latestDiagnostic)
                    }
                    return@launch
                } else {
                    val intentErr = pendingIntentResult.exceptionOrNull()
                    Log.w(TAG, "Identity.getSignInIntent fallback unavailable", intentErr)
                    if (intentErr != null) {
                        latestDiagnostic = buildAuthDiagnostic(
                            error = intentErr,
                            fallbackCode = "IDENTITY_INTENT_UNAVAILABLE",
                            rawContext = latestDiagnostic?.technicalDetail.orEmpty()
                        )
                    }
                }
            }

            withContext(Dispatchers.Main.immediate) {
                onAuthError(
                    latestDiagnostic ?: AuthDiagnosticError(
                        code = "GOOGLE_SIGNIN_UNAVAILABLE",
                        title = "Error al iniciar sesión con Google",
                        message = "No se pudo completar la verificación con Google en este dispositivo.",
                        technicalDetail = "Las 3 estrategias nativas de inicio con Google no devolvieron una credencial válida."
                    )
                )
            }
        }
    } catch (e: Throwable) {
        onAuthError(buildAuthDiagnostic(e, fallbackCode = "GOOGLE_SIGNIN_EXCEPTION"))
    }
}

fun handleGoogleSignInActivityResult(
    context: Context,
    resultCode: Int,
    resultData: Intent?,
    priorAttemptDiagnostic: AuthDiagnosticError?,
    onAuthSuccess: (ActiveStudentAccount) -> Unit,
    onAuthError: (AuthDiagnosticError) -> Unit,
    onAuthCancelled: () -> Unit,
    scope: CoroutineScope
) {
    val activity = context.findActivity() ?: context
    try {
        if (resultData != null) {
            val credential = Identity.getSignInClient(activity).getSignInCredentialFromIntent(resultData)
            val idToken = credential.googleIdToken.orEmpty()
            val email = credential.id
            if (resultCode != Activity.RESULT_OK && email.isBlank() && idToken.isBlank()) {
                if (priorAttemptDiagnostic != null) {
                    onAuthError(priorAttemptDiagnostic)
                } else {
                    onAuthCancelled()
                }
                return
            }
            if (email.isBlank() && idToken.isBlank()) {
                onAuthError(
                    priorAttemptDiagnostic ?: AuthDiagnosticError(
                        code = "EMPTY_GOOGLE_CREDENTIAL",
                        title = "Cuenta sin token",
                        message = "Google devolvió una selección vacía sin token de acceso.",
                        technicalDetail = "resultCode=$resultCode, email y googleIdToken vacíos."
                    )
                )
                return
            }
            val auth = runCatching { Firebase.auth }.getOrNull()
            scope.launch {
                try {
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
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    val diagnostic = buildAuthDiagnostic(e, fallbackCode = "FIREBASE_CREDENTIAL_ERROR")
                    withContext(Dispatchers.Main.immediate) {
                        onAuthError(diagnostic)
                    }
                }
            }
            return
        }

        // resultData == null & non-OK resultCode: check if CredentialManager failed right before this
        if (resultCode != Activity.RESULT_OK) {
            if (priorAttemptDiagnostic != null) {
                onAuthError(priorAttemptDiagnostic)
            } else {
                onAuthCancelled()
            }
            return
        }

        onAuthError(
            AuthDiagnosticError(
                code = "NULL_INTENT_DATA",
                title = "Respuesta vacía de Google",
                message = "Google Play Services confirmó el flujo pero no envió datos de credencial.",
                technicalDetail = "resultCode=RESULT_OK con Intent null."
            )
        )
    } catch (e: ApiException) {
        if (e.statusCode == CommonStatusCodes.CANCELED && priorAttemptDiagnostic == null) {
            onAuthCancelled()
        } else {
            Log.w(TAG, "Google Identity Intent ApiException code=${e.statusCode}", e)
            onAuthError(buildAuthDiagnostic(e, fallbackCode = "GMS_INTENT_${e.statusCode}"))
        }
    } catch (e: Throwable) {
        Log.e(TAG, "Unexpected error handling Google Identity Intent result", e)
        onAuthError(buildAuthDiagnostic(e, fallbackCode = "GOOGLE_INTENT_READ_ERROR"))
    }
}

private sealed interface CredentialAttemptResult {
    data class Success(val account: ActiveStudentAccount) : CredentialAttemptResult
    data class FirebaseFailure(val diagnostic: AuthDiagnosticError) : CredentialAttemptResult
    data class Cancelled(val detail: String, val exception: Throwable?) : CredentialAttemptResult
    data class Failed(val diagnostic: AuthDiagnosticError) : CredentialAttemptResult
}

private suspend fun tryCredentialFlow(
    credentialManager: CredentialManager,
    activity: Activity,
    request: GetCredentialRequest?,
    auth: FirebaseAuth?
): CredentialAttemptResult {
    if (request == null) {
        return CredentialAttemptResult.Failed(
            AuthDiagnosticError(
                code = "INVALID_CREDENTIAL_REQUEST",
                title = "Solicitud inválida",
                message = "No se pudo construir la solicitud de credencial de Google.",
                technicalDetail = "GetCredentialRequest resultó null."
            )
        )
    }
    return try {
        val result = credentialManager.getCredential(activity, request)
        val cred = result.credential
        if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(cred.data)
            try {
                val account = finalizeGoogleSignIn(
                    idToken = googleIdTokenCredential.idToken,
                    email = googleIdTokenCredential.id,
                    displayName = googleIdTokenCredential.displayName,
                    photoUrl = googleIdTokenCredential.profilePictureUri?.toString(),
                    auth = auth
                )
                CredentialAttemptResult.Success(account)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                CredentialAttemptResult.FirebaseFailure(
                    buildAuthDiagnostic(e, fallbackCode = "FIREBASE_CREDENTIAL_ERROR")
                )
            }
        } else {
            CredentialAttemptResult.Failed(
                AuthDiagnosticError(
                    code = "UNEXPECTED_CREDENTIAL_TYPE",
                    title = "Tipo de credencial inesperado",
                    message = "Se recibió una credencial que no corresponde a Google ID Token.",
                    technicalDetail = "cred.type = ${cred.type}"
                )
            )
        }
    } catch (e: GetCredentialCancellationException) {
        val combinedDetail = listOfNotNull(
            e.errorMessage?.toString()?.takeIf { it.isNotBlank() },
            e.message?.takeIf { it.isNotBlank() },
            e.type
        ).joinToString(" | ")
        CredentialAttemptResult.Cancelled(combinedDetail, e)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        CredentialAttemptResult.Failed(buildAuthDiagnostic(e, fallbackCode = "CREDENTIAL_MANAGER_ERROR"))
    }
}

private fun looksLikePlayServicesFailure(detail: String): Boolean {
    val lower = detail.lowercase()
    if (lower.isBlank()) return false
    return lower.contains("16:") ||
        lower.contains("10:") ||
        lower.contains("17:") ||
        lower.contains("8:") ||
        lower.contains("7:") ||
        lower.contains("12500") ||
        lower.contains("12501") ||
        lower.contains("28444") ||
        lower.contains("developer") ||
        lower.contains("caller") ||
        lower.contains("whitelisted") ||
        lower.contains("cannot find") ||
        lower.contains("reauth") ||
        lower.contains("failed") ||
        lower.contains("unavailable") ||
        lower.contains("play services") ||
        lower.contains("network") ||
        lower.contains("sha") ||
        lower.contains("internal") ||
        lower.contains("configuration")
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
