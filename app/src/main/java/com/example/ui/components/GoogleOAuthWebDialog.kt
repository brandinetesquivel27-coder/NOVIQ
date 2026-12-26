package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.auth.AuthDiagnosticError
import com.example.data.auth.GoogleOAuthCallbackResult
import com.example.data.auth.GoogleOAuthSessionSpec
import com.example.data.auth.findActivity
import com.example.data.auth.parseGoogleOAuthCallbackUrl
import java.util.concurrent.atomic.AtomicBoolean

private const val MOBILE_CHROME_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GoogleOAuthWebDialog(
    spec: GoogleOAuthSessionSpec,
    onIdTokenReceived: (String) -> Unit,
    onError: (AuthDiagnosticError) -> Unit,
    onCancelled: () -> Unit
) {
    var loadProgress by remember { mutableIntStateOf(10) }
    var isLoadingPage by remember { mutableStateOf(true) }
    var webErrorMessage by remember { mutableStateOf<String?>(null) }
    var currentHostLabel by remember { mutableStateOf("accounts.google.com") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var webViewEpoch by remember { mutableIntStateOf(0) }
    val hasCompleted = remember(spec) { AtomicBoolean(false) }

    fun handlePossibleCallback(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        when (
            val parsed = parseGoogleOAuthCallbackUrl(
                rawUrl = url,
                redirectUriPrefix = spec.redirectUriPrefix,
                expectedState = spec.expectedState
            )
        ) {
            GoogleOAuthCallbackResult.NotCallbackUrl -> return false
            is GoogleOAuthCallbackResult.IdTokenSuccess -> {
                if (hasCompleted.compareAndSet(false, true)) {
                    onIdTokenReceived(parsed.idToken)
                }
                return true
            }
            GoogleOAuthCallbackResult.CancelledByUser -> {
                if (hasCompleted.compareAndSet(false, true)) {
                    onCancelled()
                }
                return true
            }
            is GoogleOAuthCallbackResult.Failed -> {
                if (hasCompleted.compareAndSet(false, true)) {
                    onError(parsed.diagnostic)
                }
                return true
            }
        }
    }

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack() && webErrorMessage == null) {
            wv.goBack()
        } else if (hasCompleted.compareAndSet(false, true)) {
            onCancelled()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.stopLoading()
                webViewRef?.webViewClient = WebViewClient()
                webViewRef?.webChromeClient = null
                (webViewRef?.parent as? ViewGroup)?.removeView(webViewRef)
                webViewRef?.destroy()
            }
            webViewRef = null
        }
    }

    Dialog(
        onDismissRequest = {
            if (hasCompleted.compareAndSet(false, true)) {
                onCancelled()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        SoftReliefSurface(
            shape = RoundedCornerShape(26.dp),
            containerColor = NoviqSheetDefaults.containerColor(),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 14.dp)
                .testTag("google_oauth_web_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (hasCompleted.compareAndSet(false, true)) {
                                onCancelled()
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("oauth_web_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar inicio de sesión con Google"
                        )
                    }

                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )

                    Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(
                            text = "Iniciar sesión con Google",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$currentHostLabel · OAuth 2.0 Web",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = {
                            webErrorMessage = null
                            isLoadingPage = true
                            val wv = webViewRef
                            if (wv != null) {
                                wv.reload()
                            } else {
                                webViewEpoch++
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("oauth_web_reload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Recargar página de acceso"
                        )
                    }
                }

                if (isLoadingPage) {
                    LinearProgressIndicator(
                        progress = { (loadProgress / 100f).coerceIn(0.05f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                } else {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    key(webViewEpoch) {
                        AndroidView(
                            factory = { ctx ->
                                val targetCtx = ctx.findActivity() ?: ctx
                                WebView(targetCtx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    runCatching {
                                        // Set software layer type to prevent GPU rendernode crashes in containerized emulators
                                        setLayerType(android.view.View.LAYER_TYPE_SOFTWARE, null)
                                    }
                                    settings.apply {
                                        javaScriptEnabled = true
                                        domStorageEnabled = true
                                        useWideViewPort = true
                                        loadWithOverviewMode = true
                                        setSupportZoom(false)
                                        builtInZoomControls = false
                                        displayZoomControls = false
                                        setSupportMultipleWindows(false)
                                        javaScriptCanOpenWindowsAutomatically = false
                                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                        userAgentString = MOBILE_CHROME_USER_AGENT
                                        allowContentAccess = true
                                        allowFileAccess = false
                                        cacheMode = WebSettings.LOAD_DEFAULT
                                    }

                                    val cookieManager = CookieManager.getInstance()
                                    cookieManager.setAcceptCookie(true)
                                    cookieManager.setAcceptThirdPartyCookies(this, true)

                                    webChromeClient = object : WebChromeClient() {
                                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                            loadProgress = newProgress
                                            isLoadingPage = newProgress < 100
                                        }
                                    }

                                    webViewClient = object : WebViewClient() {
                                        override fun onRenderProcessGone(
                                            view: WebView?,
                                            detail: RenderProcessGoneDetail?
                                        ): Boolean {
                                            runCatching {
                                                view?.stopLoading()
                                                (view?.parent as? ViewGroup)?.removeView(view)
                                                view?.destroy()
                                            }
                                            webViewRef = null
                                            isLoadingPage = false
                                            webErrorMessage = "El entorno virtual no dispone de aceleración gráfica GPU (rendernode). Puedes reintentar con motor por software o continuar directamente como invitado."
                                            return true
                                        }

                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            val nextUrl = request?.url?.toString().orEmpty()
                                            if (handlePossibleCallback(nextUrl)) {
                                                return true
                                            }
                                            if (nextUrl.startsWith("http://") || nextUrl.startsWith("https://")) {
                                                return false
                                            }
                                            // Ignore non-http external schemes cleanly inside OAuth dialog
                                            return true
                                        }

                                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                            super.onPageStarted(view, url, favicon)
                                            isLoadingPage = true
                                            webErrorMessage = null
                                            runCatching {
                                                android.net.Uri.parse(url.orEmpty()).host?.takeIf { it.isNotBlank() }
                                            }.getOrNull()?.let { currentHostLabel = it }

                                            if (handlePossibleCallback(url)) {
                                                view?.stopLoading()
                                            }
                                        }

                                        override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                                            super.doUpdateVisitedHistory(view, url, isReload)
                                            handlePossibleCallback(url)
                                        }

                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            super.onPageFinished(view, url)
                                            isLoadingPage = false
                                            if (handlePossibleCallback(url)) return
                                            if (!url.isNullOrBlank() && url.startsWith(spec.redirectUriPrefix, ignoreCase = true)) {
                                                view?.evaluateJavascript("window.location.href") { jsHref ->
                                                    val cleaned = jsHref?.trim()?.trim('"')?.replace("\\u0026", "&")
                                                    handlePossibleCallback(cleaned)
                                                }
                                            }
                                        }

                                        override fun onReceivedError(
                                            view: WebView?,
                                            request: WebResourceRequest?,
                                            error: WebResourceError?
                                        ) {
                                            super.onReceivedError(view, request, error)
                                            if (request?.isForMainFrame == true && !hasCompleted.get()) {
                                                val failingUrl = request.url?.toString().orEmpty()
                                                if (!handlePossibleCallback(failingUrl)) {
                                                    isLoadingPage = false
                                                    webErrorMessage = error?.description?.toString()?.takeIf { it.isNotBlank() }
                                                        ?: "No se pudo conectar con la página de Google."
                                                }
                                            }
                                        }
                                    }

                                    webViewRef = this
                                    loadUrl(spec.authorizationUrl)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    webErrorMessage?.let { errText ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WifiOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Entorno sin aceleración gráfica",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = errText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = {
                                            webErrorMessage = null
                                            isLoadingPage = true
                                            webViewEpoch++
                                        },
                                        modifier = Modifier.testTag("oauth_web_retry_button")
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Reintentar")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (hasCompleted.compareAndSet(false, true)) {
                                                onCancelled()
                                            }
                                        },
                                        modifier = Modifier.testTag("oauth_web_guest_button")
                                    ) {
                                        Text("Modo Invitado")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
