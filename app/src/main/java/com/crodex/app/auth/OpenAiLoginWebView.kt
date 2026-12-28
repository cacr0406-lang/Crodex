package com.crodex.app.auth

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.crodex.app.ui.theme.CrodexColors
import org.json.JSONObject

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OpenAiOAuthWebViewDialog(
    onSuccess: (token: String, email: String) -> Unit,
    onDismiss: () -> Unit
) {
    var currentUrl by remember { mutableStateOf("https://chatgpt.com/auth/login") }
    var statusText by remember { mutableStateOf("Inicia sesión con tu cuenta de OpenAI / ChatGPT...") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = CrodexColors.Background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CrodexColors.Surface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = CrodexColors.TextPrimary)
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                    Text("Iniciar sesión con OpenAI", style = MaterialTheme.typography.titleMedium)
                    Text(
                        statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1
                    )
                }
                IconButton(onClick = { webViewRef?.reload() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Recargar", tint = CrodexColors.TextSecondary)
                }
            }
            HorizontalDivider(color = CrodexColors.Border)

            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.userAgentString = settings.userAgentString.replace("; wv", "")
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val url = request?.url?.toString() ?: return false
                                currentUrl = url
                                return false
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val loadedUrl = url ?: return
                                currentUrl = loadedUrl
                                if (loadedUrl.startsWith("https://chatgpt.com") &&
                                    !loadedUrl.contains("/auth/login")
                                ) {
                                    statusText = "Verificando sesión de OpenAI..."
                                    // Query ChatGPT session endpoint inside authenticated WebView
                                    view?.evaluateJavascript(
                                        """
                                        (function() {
                                            fetch('/api/auth/session', { credentials: 'include' })
                                                .then(r => r.json())
                                                .then(data => {
                                                    if (data && data.accessToken) {
                                                        window.__crodexSession = JSON.stringify({
                                                            token: data.accessToken,
                                                            email: (data.user && data.user.email) ? data.user.email : 'Cuenta OpenAI'
                                                        });
                                                    }
                                                })
                                                .catch(() => {});
                                        })();
                                        """.trimIndent()
                                    ) {
                                        view.postDelayed({
                                            view.evaluateJavascript("window.__crodexSession || ''") { raw ->
                                                val cleaned = raw?.trim('"')?.replace("\\\"", "\"") ?: ""
                                                if (cleaned.startsWith("{")) {
                                                    runCatching {
                                                        val json = JSONObject(cleaned)
                                                        val token = json.optString("token")
                                                        val email = json.optString("email", "Cuenta OpenAI")
                                                        if (token.isNotBlank()) {
                                                            onSuccess(token, email)
                                                        }
                                                    }
                                                }
                                            }
                                        }, 1200)
                                    }
                                }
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
