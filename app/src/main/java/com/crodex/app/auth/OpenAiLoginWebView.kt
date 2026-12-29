package com.crodex.app.auth

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Message
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay

private const val OPENAI_LOGIN_URL = "https://chatgpt.com/auth/login"
private const val OPENAI_API_KEYS_URL = "https://platform.openai.com/api-keys"

/**
 * Normalizes the Android WebView User-Agent so OAuth providers (Google, Apple,
 * Microsoft, OpenAI/Cloudflare) do not reject it with disallowed_useragent.
 */
private fun sanitizeUserAgent(rawUa: String): String {
    return rawUa
        .replace("; wv", "")
        .replace(Regex("Version/\\d+\\.\\d+\\s*"), "")
        .replace(Regex("\\s+"), " ")
        .trim()
}

private class CrodexSessionBridge(
    private val onSession: (token: String, email: String) -> Unit,
    private val onStatus: (String) -> Unit
) {
    @JavascriptInterface
    fun onSessionFound(token: String?, email: String?) {
        val cleanToken = token?.trim().orEmpty()
        if (cleanToken.isNotBlank()) {
            onSession(cleanToken, email?.takeIf { it.isNotBlank() } ?: "Cuenta OpenAI")
        }
    }

    @JavascriptInterface
    fun onSessionMissing(reason: String?) {
        if (!reason.isNullOrBlank()) {
            onStatus(reason)
        }
    }
}

private fun checkChatGptSession(view: WebView?) {
    view ?: return
    CookieManager.getInstance().flush()
    val js = """
        (function() {
            try {
                fetch('/api/auth/session', {
                    method: 'GET',
                    credentials: 'include',
                    headers: { 'Accept': 'application/json' }
                })
                .then(function(r) {
                    if (!r.ok) {
                        window.CrodexAuth.onSessionMissing('Inicia sesión para continuar...');
                        return null;
                    }
                    return r.json();
                })
                .then(function(data) {
                    if (!data) return;
                    var token = data.accessToken || data.access_token || '';
                    var email = (data.user && data.user.email) ? data.user.email : 'Cuenta OpenAI';
                    if (token && token.length > 10) {
                        window.CrodexAuth.onSessionFound(token, email);
                    } else {
                        window.CrodexAuth.onSessionMissing('Completa el inicio de sesión en la página.');
                    }
                })
                .catch(function() {
                    window.CrodexAuth.onSessionMissing('Esperando confirmación de sesión...');
                });
            } catch (e) {
                window.CrodexAuth.onSessionMissing('Abre chatgpt.com para verificar tu sesión.');
            }
        })();
    """.trimIndent()
    view.evaluateJavascript(js, null)
}

@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
fun OpenAiOAuthWebViewDialog(
    onSuccess: (token: String, email: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var currentUrl by remember { mutableStateOf(OPENAI_LOGIN_URL) }
    var statusText by remember { mutableStateOf("Inicia sesión con tu cuenta de OpenAI...") }
    var loadProgress by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    var sessionCaptured by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val colorScheme = MaterialTheme.colorScheme

    val mainHandler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    val deliverSuccess: (String, String) -> Unit = { token, email ->
        mainHandler.post {
            if (!sessionCaptured && token.isNotBlank()) {
                sessionCaptured = true
                statusText = "¡Sesión verificada!"
                onSuccess(token, email)
            }
        }
    }

    // Handle Android Back button inside the WebView before closing dialog
    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onDismiss()
        }
    }

    // Periodically check session once user returns to chatgpt.com (SPA redirects don't always re-fire onPageFinished)
    LaunchedEffect(currentUrl, sessionCaptured) {
        if (sessionCaptured) return@LaunchedEffect
        val host = runCatching { Uri.parse(currentUrl).host.orEmpty() }.getOrDefault("")
        val onChatGptHome = host.endsWith("chatgpt.com") &&
            !currentUrl.contains("/auth/login") &&
            !currentUrl.contains("/auth/logout")
        if (onChatGptHome) {
            repeat(10) {
                if (sessionCaptured) return@LaunchedEffect
                delay(1500)
                checkChatGptSession(webViewRef)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            CookieManager.getInstance().flush()
            webViewRef?.let { wv ->
                wv.stopLoading()
                wv.removeJavascriptInterface("CrodexAuth")
                wv.destroy()
            }
            webViewRef = null
        }
    }

    val openInExternalBrowser: (String) -> Unit = { url ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        color = colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Material 3 Top App Bar
            Surface(
                color = colorScheme.surfaceContainer,
                tonalElevation = 0.dp
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            val wv = webViewRef
                            if (wv != null && wv.canGoBack()) wv.goBack() else onDismiss()
                        }) {
                            Icon(
                                if (canGoBack) Icons.AutoMirrored.Filled.ArrowBack else Icons.Default.Close,
                                contentDescription = if (canGoBack) "Atrás" else "Cerrar",
                                tint = colorScheme.onSurface
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = "Iniciar sesión en OpenAI",
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = {
                                errorMessage = null
                                statusText = "Verificando sesión..."
                                checkChatGptSession(webViewRef)
                            }
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "Verificar sesión",
                                tint = colorScheme.onSurface
                            )
                        }

                        IconButton(
                            onClick = {
                                errorMessage = null
                                webViewRef?.reload()
                            }
                        ) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Recargar",
                                tint = colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(onClick = onDismiss) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Cerrar navegador",
                                tint = colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (loadProgress in 1..99) {
                        LinearProgressIndicator(
                            progress = { loadProgress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                            color = colorScheme.primary,
                            trackColor = colorScheme.surfaceContainerHighest
                        )
                    } else {
                        HorizontalDivider(color = colorScheme.outlineVariant)
                    }
                }
            }

            // Helpful notice + external browser fallback for Google/Cloudflare blocks
            Surface(
                color = colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (errorMessage != null) errorMessage!!
                        else "Si Google o Cloudflare bloquean este visor, abre en navegador o usa una API Key.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (errorMessage != null) colorScheme.error else colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    FilledTonalButton(
                        onClick = { openInExternalBrowser(OPENAI_API_KEYS_URL) },
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(
                            Icons.Default.OpenInBrowser,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Chrome", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            HorizontalDivider(color = colorScheme.outlineVariant)

            // Embedded browser
            AndroidView(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        isFocusable = true
                        isFocusableInTouchMode = true

                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            javaScriptCanOpenWindowsAutomatically = true
                            setSupportMultipleWindows(true)
                            allowContentAccess = true
                            allowFileAccess = false
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            builtInZoomControls = true
                            displayZoomControls = false
                            cacheMode = WebSettings.LOAD_DEFAULT
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            userAgentString = sanitizeUserAgent(userAgentString)
                        }

                        val cookieManager = CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(this, true)

                        addJavascriptInterface(
                            CrodexSessionBridge(
                                onSession = deliverSuccess,
                                onStatus = { msg -> mainHandler.post { statusText = msg } }
                            ),
                            "CrodexAuth"
                        )

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                            }

                            override fun onCreateWindow(
                                view: WebView?,
                                isDialog: Boolean,
                                isUserGesture: Boolean,
                                resultMsg: Message?
                            ): Boolean {
                                // Redirect OAuth popups (Google / Apple / Microsoft / OpenAI) into this same WebView
                                val tempWebView = WebView(ctx).apply {
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            popupView: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            val popupUrl = request?.url?.toString()
                                            if (!popupUrl.isNullOrBlank()) {
                                                view?.loadUrl(popupUrl)
                                            }
                                            popupView?.destroy()
                                            return true
                                        }
                                    }
                                }
                                val transport = resultMsg?.obj as? WebView.WebViewTransport
                                transport?.webView = tempWebView
                                resultMsg?.sendToTarget()
                                return true
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val uri = request?.url ?: return false
                                val scheme = uri.scheme?.lowercase().orEmpty()
                                return when {
                                    scheme == "http" || scheme == "https" -> {
                                        currentUrl = uri.toString()
                                        errorMessage = null
                                        false
                                    }
                                    scheme == "intent" -> {
                                        runCatching {
                                            val intent = Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
                                            val fallback = intent.getStringExtra("browser_fallback_url")
                                            if (!fallback.isNullOrBlank()) {
                                                view?.loadUrl(fallback)
                                            } else if (intent.resolveActivity(ctx.packageManager) != null) {
                                                ctx.startActivity(intent)
                                            }
                                        }
                                        true
                                    }
                                    else -> {
                                        runCatching {
                                            ctx.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                        }
                                        true
                                    }
                                }
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                if (!url.isNullOrBlank()) {
                                    currentUrl = url
                                    canGoBack = view?.canGoBack() == true
                                    errorMessage = null
                                    val host = runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("")
                                    statusText = if (host.isNotBlank()) "Cargando $host..." else "Cargando..."
                                }
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val loadedUrl = url ?: return
                                currentUrl = loadedUrl
                                canGoBack = view?.canGoBack() == true
                                CookieManager.getInstance().flush()

                                val host = runCatching { Uri.parse(loadedUrl).host.orEmpty() }.getOrDefault("")
                                if (host.endsWith("chatgpt.com") &&
                                    !loadedUrl.contains("/auth/login") &&
                                    !loadedUrl.contains("/auth/logout")
                                ) {
                                    statusText = "Verificando sesión de OpenAI..."
                                    view?.postDelayed({ checkChatGptSession(view) }, 600)
                                } else {
                                    statusText = if (host.isNotBlank()) host else "Listo"
                                }
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                super.onReceivedError(view, request, error)
                                if (request?.isForMainFrame == true) {
                                    errorMessage = "Error de conexión: ${error?.description ?: "revisa tu internet"}"
                                    statusText = "No se pudo cargar la página"
                                }
                            }

                            override fun onReceivedSslError(
                                view: WebView?,
                                handler: SslErrorHandler?,
                                error: SslError?
                            ) {
                                errorMessage = "Error de certificado SSL. Usa Chrome o API Key."
                                handler?.cancel()
                            }
                        }

                        loadUrl(currentUrl)
                        webViewRef = this
                    }
                }
            )
        }
    }
}
