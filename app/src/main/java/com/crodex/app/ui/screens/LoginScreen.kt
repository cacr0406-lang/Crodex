package com.crodex.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.crodex.app.BuildConfig
import com.crodex.app.R
import com.crodex.app.auth.AuthManager
import com.crodex.app.auth.OpenAiOAuthWebViewDialog
import com.crodex.app.auth.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(authManager: AuthManager) {
    val context = LocalContext.current
    val authState by authManager.authState.collectAsState()
    val colors = MaterialTheme.colorScheme

    var selectedTab by remember { mutableIntStateOf(0) }
    var apiKey by remember { mutableStateOf("") }
    var baseUrl by remember { mutableStateOf("https://api.openai.com/v1") }
    var showApiKey by remember { mutableStateOf(false) }
    var manualToken by remember { mutableStateOf("") }
    var showManualToken by remember { mutableStateOf(false) }
    var inlineError by remember { mutableStateOf<String?>(null) }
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

    val openBrowser: (String) -> Unit = { url ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    val themeIcon = when (authState.themeMode) {
        ThemeMode.DARK -> Icons.Default.DarkMode
        ThemeMode.LIGHT -> Icons.Default.LightMode
        ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding()
    ) {
        // Top-right Material 3 Monochrome Theme Switcher
        AssistChip(
            onClick = { authManager.cycleThemeMode() },
            label = { Text(authState.themeMode.label, style = MaterialTheme.typography.labelLarge) },
            leadingIcon = {
                Icon(
                    imageVector = themeIcon,
                    contentDescription = "Cambiar tema",
                    modifier = Modifier.size(16.dp)
                )
            },
            shape = RoundedCornerShape(20.dp),
            colors = AssistChipDefaults.assistChipColors(
                containerColor = colors.surfaceContainer,
                labelColor = colors.onSurface,
                leadingIconContentColor = colors.onSurface
            ),
            border = BorderStroke(1.dp, colors.outlineVariant),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = colors.surfaceContainerLow,
                border = BorderStroke(1.dp, colors.outlineVariant),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Monochrome Logo Container
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surfaceContainerHighest,
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier.size(60.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_crodex_logo),
                                contentDescription = "Crodex Logo",
                                colorFilter = ColorFilter.tint(colors.onSurface),
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Crodex",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Estilo Codex Desktop · Edición ${BuildConfig.FORM_FACTOR}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // Material 3 Segmented Control
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SegmentedButton(
                            selected = selectedTab == 0,
                            onClick = {
                                selectedTab = 0
                                inlineError = null
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = colors.primary,
                                activeContentColor = colors.onPrimary,
                                inactiveContainerColor = colors.surfaceContainer,
                                inactiveContentColor = colors.onSurfaceVariant,
                                activeBorderColor = colors.primary,
                                inactiveBorderColor = colors.outlineVariant
                            ),
                            icon = {
                                SegmentedButtonDefaults.Icon(active = false) {
                                    Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            },
                            label = { Text("Cuenta", maxLines = 1) }
                        )
                        SegmentedButton(
                            selected = selectedTab == 1,
                            onClick = {
                                selectedTab = 1
                                inlineError = null
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = colors.primary,
                                activeContentColor = colors.onPrimary,
                                inactiveContainerColor = colors.surfaceContainer,
                                inactiveContentColor = colors.onSurfaceVariant,
                                activeBorderColor = colors.primary,
                                inactiveBorderColor = colors.outlineVariant
                            ),
                            icon = {
                                SegmentedButtonDefaults.Icon(active = false) {
                                    Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            },
                            label = { Text("API Key", maxLines = 1) }
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    if (selectedTab == 0) {
                        Text(
                            text = "Inicia sesión en el navegador integrado o pega tu token / auth.json de Codex CLI.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                inlineError = null
                                showWebView = true
                            },
                            shape = RoundedCornerShape(26.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Iniciar sesión en OpenAI", fontWeight = FontWeight.SemiBold)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        FilledTonalButton(
                            onClick = { openBrowser("https://platform.openai.com/api-keys") },
                            shape = RoundedCornerShape(26.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colors.surfaceContainerHigh,
                                contentColor = colors.onSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Abrir OpenAI Platform en Chrome")
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = colors.outlineVariant)
                            Text(
                                text = "  o pega credenciales  ",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = colors.outlineVariant)
                        }
                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedTextField(
                            value = manualToken,
                            onValueChange = {
                                manualToken = it
                                inlineError = null
                            },
                            label = { Text("Token, sk-... o auth.json") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            visualTransformation = if (showManualToken) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showManualToken = !showManualToken }) {
                                    Icon(
                                        if (showManualToken) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Mostrar u ocultar"
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.primary,
                                unfocusedBorderColor = colors.outline,
                                focusedLabelColor = colors.onSurface,
                                cursorColor = colors.primary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (inlineError != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = colors.surfaceContainerHighest,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, colors.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = inlineError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurface,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                inlineError = authManager.signInWithTokenOrAuthJson(manualToken)
                            },
                            enabled = manualToken.isNotBlank(),
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, if (manualToken.isNotBlank()) colors.primary else colors.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text("Conectar con credenciales", color = colors.onSurface)
                        }
                    } else {
                        Text(
                            text = "Método recomendado y más estable. Tu clave se guarda cifrada solo en este dispositivo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = {
                                apiKey = it
                                inlineError = null
                            },
                            label = { Text("OpenAI API Key (sk-...)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showApiKey = !showApiKey }) {
                                    Icon(
                                        if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Mostrar u ocultar clave"
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.primary,
                                unfocusedBorderColor = colors.outline,
                                focusedLabelColor = colors.onSurface,
                                cursorColor = colors.primary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = baseUrl,
                            onValueChange = { baseUrl = it },
                            label = { Text("Base URL (OpenAI o compatible)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.primary,
                                unfocusedBorderColor = colors.outline,
                                focusedLabelColor = colors.onSurface,
                                cursorColor = colors.primary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = { authManager.signInWithApiKey(apiKey, baseUrl) },
                            enabled = apiKey.isNotBlank(),
                            shape = RoundedCornerShape(26.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text("Conectar con API Key", fontWeight = FontWeight.SemiBold)
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        TextButton(
                            onClick = { openBrowser("https://platform.openai.com/api-keys") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Crear API Key en platform.openai.com", color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
