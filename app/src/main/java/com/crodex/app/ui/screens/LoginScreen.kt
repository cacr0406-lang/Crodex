package com.crodex.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.crodex.app.BuildConfig
import com.crodex.app.R
import com.crodex.app.auth.AuthManager
import com.crodex.app.auth.OpenAiOAuthWebViewDialog
import com.crodex.app.ui.theme.CrodexColors

@Composable
fun LoginScreen(authManager: AuthManager) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var apiKey by remember { mutableStateOf("") }
    var baseUrl by remember { mutableStateOf("https://api.openai.com/v1") }
    var manualToken by remember { mutableStateOf("") }
    var showWebView by remember { mutableStateOf(false) }

    if (showWebView) {
        OpenAiOAuthWebViewDialog(
            onSuccess = { token, email ->
                showWebView = false
                authManager.signInWithOpenAiAccount(token, email)
            },
            onDismiss = { showWebView = false }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CrodexColors.Background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = CrodexColors.Surface,
            border = BorderStroke(1.dp, CrodexColors.Border)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_crodex_logo),
                    contentDescription = "Crodex Logo",
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Crodex",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Codex Desktop para Android • Edición ${BuildConfig.FORM_FACTOR}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrodexColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(20.dp))

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = CrodexColors.SurfaceVariant,
                    contentColor = CrodexColors.TextPrimary
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Cuenta OpenAI") },
                        icon = { Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("API Key") },
                        icon = { Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (selectedTab == 0) {
                    Text(
                        text = "Conecta tu cuenta de OpenAI / ChatGPT para usar Crodex en modo Local o en la Nube.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { showWebView = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CrodexColors.Primary)
                    ) {
                        Text("Iniciar sesión con OpenAI", fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = CrodexColors.Border)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "O pega un token de sesión OAuth manualmente:",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = manualToken,
                        onValueChange = { manualToken = it },
                        label = { Text("Token de sesión / OAuth") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            if (manualToken.isNotBlank()) {
                                authManager.signInWithOpenAiAccount(manualToken, "Cuenta OpenAI")
                            }
                        },
                        enabled = manualToken.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Conectar con Token")
                    }
                } else {
                    Text(
                        text = "Usa tu clave de API de OpenAI (sk-...) para ejecutar Crodex directamente contra la API.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("OpenAI API Key (sk-...)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("Base URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { authManager.signInWithApiKey(apiKey, baseUrl) },
                        enabled = apiKey.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CrodexColors.Primary)
                    ) {
                        Text("Conectar con API Key", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
