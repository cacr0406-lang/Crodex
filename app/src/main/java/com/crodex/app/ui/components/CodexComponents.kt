package com.crodex.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.key.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crodex.app.BuildConfig
import com.crodex.app.R
import com.crodex.app.auth.AuthState
import com.crodex.app.auth.ThemeMode
import com.crodex.app.model.*
import com.crodex.app.viewmodel.TerminalEntry
import java.io.File

@Composable
fun CodexTopBar(
    authState: AuthState,
    activeProjectName: String,
    showSidebarToggle: Boolean,
    showInspectorToggle: Boolean,
    onToggleSidebar: () -> Unit,
    onToggleInspector: () -> Unit,
    onExecutionModeChange: (ExecutionMode) -> Unit,
    onModelChange: (String) -> Unit,
    onPolicyChange: (ApprovalPolicy) -> Unit,
    onCycleTheme: () -> Unit,
    onSignOut: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isPhone = BuildConfig.FORM_FACTOR == "PHONE"
    var modelMenuOpen by remember { mutableStateOf(false) }
    var policyMenuOpen by remember { mutableStateOf(false) }
    var overflowOpen by remember { mutableStateOf(false) }

    val themeIcon = when (authState.themeMode) {
        ThemeMode.DARK -> Icons.Default.DarkMode
        ThemeMode.LIGHT -> Icons.Default.LightMode
        ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceContainerLow)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showSidebarToggle) {
            IconButton(onClick = onToggleSidebar, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Default.Menu, contentDescription = "Barra lateral", tint = colors.onSurface)
            }
        }

        if (!isPhone) {
            Image(
                painter = painterResource(id = R.drawable.ic_crodex_logo),
                contentDescription = "Crodex",
                colorFilter = ColorFilter.tint(colors.onSurface),
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Crodex",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    maxLines = 1
                )
                if (!isPhone) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = colors.surfaceContainerHighest,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, colors.outlineVariant)
                    ) {
                        Text(
                            text = BuildConfig.FORM_FACTOR,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = activeProjectName,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Execution mode pill switcher (inline on Tablet/Chromebook, inside menu on Phone)
        if (!isPhone) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surfaceContainerHigh)
                    .padding(3.dp)
            ) {
                ExecutionMode.entries.forEach { mode ->
                    val selected = authState.executionMode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) colors.primary else Color.Transparent)
                            .clickable { onExecutionModeChange(mode) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) colors.onPrimary else colors.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        // Model selector chip
        Box {
            Surface(
                onClick = { modelMenuOpen = true },
                shape = RoundedCornerShape(20.dp),
                color = colors.surfaceContainerHigh,
                border = BorderStroke(1.dp, colors.outlineVariant)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp)
                ) {
                    Text(
                        text = authState.selectedModel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = if (isPhone) 100.dp else 150.dp)
                    )
                    Icon(
                        Icons.Default.ArrowDropDown,
                        contentDescription = "Cambiar modelo",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            DropdownMenu(
                expanded = modelMenuOpen,
                onDismissRequest = { modelMenuOpen = false },
                containerColor = colors.surfaceContainerHigh
            ) {
                CodexModels.available.forEach { model ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                model,
                                fontWeight = if (model == authState.selectedModel) FontWeight.Bold else FontWeight.Normal,
                                color = colors.onSurface
                            )
                        },
                        leadingIcon = if (model == authState.selectedModel) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        onClick = {
                            onModelChange(model)
                            modelMenuOpen = false
                        }
                    )
                }
            }
        }

        // Theme toggle (Black / White / System)
        IconButton(onClick = onCycleTheme, modifier = Modifier.size(36.dp)) {
            Icon(
                themeIcon,
                contentDescription = "Tema: ${authState.themeMode.label}",
                tint = colors.onSurface,
                modifier = Modifier.size(19.dp)
            )
        }

        if (!isPhone) {
            // Policy selector
            Box {
                IconButton(onClick = { policyMenuOpen = true }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Default.Shield,
                        contentDescription = "Política de aprobación",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
                DropdownMenu(
                    expanded = policyMenuOpen,
                    onDismissRequest = { policyMenuOpen = false },
                    containerColor = colors.surfaceContainerHigh
                ) {
                    ApprovalPolicy.entries.forEach { policy ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        policy.label,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface
                                    )
                                    Text(
                                        policy.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            },
                            leadingIcon = if (policy == authState.approvalPolicy) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            onClick = {
                                onPolicyChange(policy)
                                policyMenuOpen = false
                            }
                        )
                    }
                }
            }

            if (showInspectorToggle) {
                IconButton(onClick = onToggleInspector, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Default.ViewSidebar,
                        contentDescription = "Panel lateral derecho",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            IconButton(onClick = onSignOut, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Cerrar sesión",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
        } else {
            // Compact overflow menu on Phone so top bar never crowds
            Box {
                IconButton(onClick = { overflowOpen = true }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Opciones", tint = colors.onSurface)
                }
                DropdownMenu(
                    expanded = overflowOpen,
                    onDismissRequest = { overflowOpen = false },
                    containerColor = colors.surfaceContainerHigh
                ) {
                    ExecutionMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = { Text("Modo: ${mode.label}", color = colors.onSurface) },
                            leadingIcon = if (authState.executionMode == mode) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            onClick = {
                                onExecutionModeChange(mode)
                                overflowOpen = false
                            }
                        )
                    }
                    HorizontalDivider(color = colors.outlineVariant)
                    ApprovalPolicy.entries.forEach { policy ->
                        DropdownMenuItem(
                            text = { Text("Permiso: ${policy.label}", color = colors.onSurface) },
                            leadingIcon = if (authState.approvalPolicy == policy) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            onClick = {
                                onPolicyChange(policy)
                                overflowOpen = false
                            }
                        )
                    }
                    HorizontalDivider(color = colors.outlineVariant)
                    DropdownMenuItem(
                        text = { Text("Cerrar sesión", color = colors.onSurface) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            overflowOpen = false
                            onSignOut()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SidebarPanel(
    projects: List<File>,
    activeProject: File?,
    threads: List<CodexThread>,
    activeThreadId: String,
    onSelectProject: (File) -> Unit,
    onCreateProject: (String) -> Unit,
    onSelectThread: (String) -> Unit,
    onCreateThread: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    var showNewProjDialog by remember { mutableStateOf(false) }
    var newProjName by remember { mutableStateOf("") }

    if (showNewProjDialog) {
        AlertDialog(
            onDismissRequest = { showNewProjDialog = false },
            containerColor = colors.surfaceContainerHigh,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Nuevo proyecto local", color = colors.onSurface) },
            text = {
                OutlinedTextField(
                    value = newProjName,
                    onValueChange = { newProjName = it },
                    label = { Text("Nombre del proyecto") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newProjName.isNotBlank()) onCreateProject(newProjName)
                        newProjName = ""
                        showNewProjDialog = false
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    )
                ) { Text("Crear") }
            },
            dismissButton = {
                TextButton(onClick = { showNewProjDialog = false }) {
                    Text("Cancelar", color = colors.onSurfaceVariant)
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(colors.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        // Primary Material 3 New Task Button
        FilledTonalButton(
            onClick = onCreateThread,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Nueva tarea", fontWeight = FontWeight.SemiBold)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "PROYECTOS",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
            IconButton(onClick = { showNewProjDialog = true }, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Default.CreateNewFolder,
                    contentDescription = "Nuevo proyecto",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        projects.forEach { proj ->
            val selected = proj.absolutePath == activeProject?.absolutePath
            Surface(
                onClick = { onSelectProject(proj) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) colors.surfaceContainerHighest else Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 1.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (selected) Icons.Default.Folder else Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = if (selected) colors.onSurface else colors.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        proj.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = colors.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            "HILOS RECIENTES",
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(threads, key = { it.id }) { thread ->
                val selected = thread.id == activeThreadId
                Surface(
                    onClick = { onSelectThread(thread.id) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) colors.surfaceContainerHighest else Color.Transparent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (thread.executionMode == ExecutionMode.CLOUD) Icons.Default.CloudQueue else Icons.Default.Code,
                            contentDescription = null,
                            tint = if (selected) colors.onSurface else colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = thread.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (thread.isRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(13.dp),
                                strokeWidth = 1.6.dp,
                                color = colors.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatPane(
    thread: CodexThread?,
    onSendPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val messages = thread?.messages ?: emptyList()

    LaunchedEffect(messages.size, messages.lastOrNull()?.content?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                ChatMessageCard(msg)
            }
        }

        // Material 3 Floating Pill Composer
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.background)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = colors.surfaceContainer,
                border = BorderStroke(1.dp, colors.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    TextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                if (BuildConfig.IS_CHROMEOS) "Escribe una tarea... (Ctrl+Enter)"
                                else "Pregunta o pide código a Crodex...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        maxLines = 6,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = colors.onSurface,
                            unfocusedTextColor = colors.onSurface,
                            cursorColor = colors.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .onPreviewKeyEvent { event ->
                                if (event.type == KeyEventType.KeyDown &&
                                    event.key == Key.Enter &&
                                    event.isCtrlPressed
                                ) {
                                    if (inputText.isNotBlank() && thread?.isRunning != true) {
                                        onSendPrompt(inputText)
                                        inputText = ""
                                    }
                                    true
                                } else false
                            }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    FilledIconButton(
                        onClick = {
                            if (inputText.isNotBlank()) {
                                onSendPrompt(inputText)
                                inputText = ""
                            }
                        },
                        enabled = inputText.isNotBlank() && thread?.isRunning != true,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary,
                            disabledContainerColor = colors.surfaceContainerHighest,
                            disabledContentColor = colors.onSurfaceVariant
                        ),
                        modifier = Modifier
                            .padding(bottom = 4.dp)
                            .size(42.dp)
                    ) {
                        if (thread?.isRunning == true) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colors.onPrimary
                            )
                        } else {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Enviar",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatMessageCard(msg: ChatMessage) {
    val colors = MaterialTheme.colorScheme
    val isUser = msg.role == MessageRole.USER
    val isSystem = msg.role == MessageRole.SYSTEM

    if (isUser) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Surface(
                shape = RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp),
                color = colors.primary,
                modifier = Modifier.widthIn(max = 520.dp)
            ) {
                Text(
                    text = msg.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                )
            }
        }
        return
    }

    if (isSystem) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.surfaceContainerLow,
            border = BorderStroke(1.dp, colors.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_crodex_logo),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colors.onSurface),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = msg.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }
        return
    }

    // Assistant turn: clean Material 3 open editorial layout
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.surfaceContainerHigh,
            border = BorderStroke(1.dp, colors.outlineVariant),
            modifier = Modifier.size(30.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(id = R.drawable.ic_crodex_logo),
                    contentDescription = "Crodex",
                    colorFilter = ColorFilter.tint(colors.onSurface),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Crodex",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                if (msg.isStreaming) {
                    Spacer(modifier = Modifier.width(8.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.size(11.dp),
                        strokeWidth = 1.5.dp,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            if (msg.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = msg.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurface
                )
            }
            msg.toolCalls.forEach { tc ->
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceContainer,
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (tc.isError) Icons.Default.ErrorOutline else Icons.Default.Terminal,
                                contentDescription = null,
                                tint = colors.onSurface,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${tc.name}${if (tc.isRunning) " · ejecutando..." else ""}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.onSurface
                            )
                        }
                        if (tc.output.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = tc.output.take(450),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = colors.onSurfaceVariant,
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            msg.diffs.forEach { diff ->
                Spacer(modifier = Modifier.height(8.dp))
                DiffCard(diff)
            }
        }
    }
}

@Composable
fun DiffCard(diff: FileDiff) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceContainer,
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = diff.filePath,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = colors.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceContainerHighest
                ) {
                    Text(
                        text = "+${diff.additions} / -${diff.deletions}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = colors.onSurface,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            diff.newContent.lines().take(12).forEach { line ->
                Text(
                    text = "+ $line",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = colors.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceContainerHigh)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun InspectorPanel(
    files: List<WorkspaceFile>,
    selectedFilePath: String?,
    selectedFileContent: String,
    terminalHistory: List<TerminalEntry>,
    onOpenFile: (String) -> Unit,
    onRunCommand: (String) -> Unit,
    onRefreshFiles: () -> Unit,
    initialTab: Int = 0,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    var tabIndex by remember(initialTab) { mutableIntStateOf(initialTab) }
    var cmdInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(colors.surfaceContainerLow)
    ) {
        TabRow(
            selectedTabIndex = tabIndex,
            containerColor = colors.surfaceContainerLow,
            contentColor = colors.onSurface,
            divider = { HorizontalDivider(color = colors.outlineVariant) }
        ) {
            Tab(
                selected = tabIndex == 0,
                onClick = { tabIndex = 0 },
                text = { Text("Archivos", style = MaterialTheme.typography.labelLarge) }
            )
            Tab(
                selected = tabIndex == 1,
                onClick = { tabIndex = 1 },
                text = { Text("Terminal", style = MaterialTheme.typography.labelLarge) }
            )
        }

        if (tabIndex == 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "EXPLORADOR",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(onClick = onRefreshFiles, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "Actualizar",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            LazyColumn(
                modifier = Modifier
                    .weight(0.45f)
                    .padding(horizontal = 8.dp)
            ) {
                items(files) { file ->
                    val selected = file.path == selectedFilePath
                    Surface(
                        onClick = { if (!file.isDirectory) onOpenFile(file.path) },
                        enabled = !file.isDirectory,
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) colors.surfaceContainerHighest else Color.Transparent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                start = (10 + file.depth * 12).dp,
                                end = 10.dp,
                                top = 7.dp,
                                bottom = 7.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (file.isDirectory) Icons.Default.Folder else Icons.Default.Description,
                                contentDescription = null,
                                tint = if (selected || file.isDirectory) colors.onSurface else colors.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                file.name,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = colors.outlineVariant)
            Box(
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxWidth()
                    .background(colors.background)
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                Text(
                    text = if (selectedFilePath != null) selectedFileContent
                    else "Selecciona un archivo para ver su contenido.",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    color = if (selectedFilePath != null) colors.onSurface else colors.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(colors.background)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(terminalHistory) { entry ->
                    Column {
                        Text(
                            text = "$ ${entry.command}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface
                        )
                        Text(
                            text = entry.output,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = cmdInput,
                    onValueChange = { cmdInput = it },
                    placeholder = { Text("sh comando...", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilledIconButton(
                    onClick = {
                        if (cmdInput.isNotBlank()) {
                            onRunCommand(cmdInput)
                            cmdInput = ""
                        }
                    },
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Ejecutar")
                }
            }
        }
    }
}

@Composable
fun ApprovalDialog(pending: PendingApproval) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = { pending.onDecision(false) },
        containerColor = colors.surfaceContainerHigh,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Confirmar acción de Crodex", color = colors.onSurface) },
        text = {
            Column {
                Text(pending.summary, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = colors.background,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = pending.commandOrPath,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = colors.onSurface,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                pending.diff?.let { diff ->
                    Spacer(modifier = Modifier.height(10.dp))
                    DiffCard(diff)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { pending.onDecision(true) },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                Text("Aprobar")
            }
        },
        dismissButton = {
            TextButton(onClick = { pending.onDecision(false) }) {
                Text("Rechazar", color = colors.onSurfaceVariant)
            }
        }
    )
}
