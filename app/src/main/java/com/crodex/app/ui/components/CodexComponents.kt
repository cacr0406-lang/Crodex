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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.crodex.app.model.*
import com.crodex.app.ui.theme.CrodexColors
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
    onSignOut: () -> Unit
) {
    var modelMenuOpen by remember { mutableStateOf(false) }
    var policyMenuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CrodexColors.Surface)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showSidebarToggle) {
            IconButton(onClick = onToggleSidebar, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Menu, contentDescription = "Sidebar", tint = CrodexColors.TextSecondary)
            }
        }

        Image(
            painter = painterResource(id = R.drawable.ic_crodex_logo),
            contentDescription = "Crodex",
            modifier = Modifier.size(26.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Crodex",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    color = CrodexColors.SurfaceElevated,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = BuildConfig.FORM_FACTOR,
                        style = MaterialTheme.typography.labelMedium,
                        color = CrodexColors.Primary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = activeProjectName,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Local / Cloud Toggle
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(CrodexColors.SurfaceVariant)
                .padding(2.dp)
        ) {
            ExecutionMode.entries.forEach { mode ->
                val selected = authState.executionMode == mode
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) CrodexColors.Primary else Color.Transparent)
                        .clickable { onExecutionModeChange(mode) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = mode.label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) Color.White else CrodexColors.TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Model selector
        Box {
            OutlinedButton(
                onClick = { modelMenuOpen = true },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Text(authState.selectedModel, fontSize = 11.sp, maxLines = 1)
                Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            DropdownMenu(expanded = modelMenuOpen, onDismissRequest = { modelMenuOpen = false }) {
                CodexModels.available.forEach { model ->
                    DropdownMenuItem(
                        text = { Text(model) },
                        onClick = {
                            onModelChange(model)
                            modelMenuOpen = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        // Policy selector
        Box {
            IconButton(onClick = { policyMenuOpen = true }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Shield, contentDescription = "Política", tint = CrodexColors.Secondary, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(expanded = policyMenuOpen, onDismissRequest = { policyMenuOpen = false }) {
                ApprovalPolicy.entries.forEach { policy ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(policy.label, fontWeight = FontWeight.SemiBold)
                                Text(policy.description, fontSize = 11.sp, color = CrodexColors.TextSecondary)
                            }
                        },
                        onClick = {
                            onPolicyChange(policy)
                            policyMenuOpen = false
                        }
                    )
                }
            }
        }

        if (showInspectorToggle) {
            IconButton(onClick = onToggleInspector, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Terminal, contentDescription = "Inspector", tint = CrodexColors.TextSecondary, modifier = Modifier.size(18.dp))
            }
        }

        IconButton(onClick = onSignOut, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Default.Logout, contentDescription = "Cerrar sesión", tint = CrodexColors.TextMuted, modifier = Modifier.size(18.dp))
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
    var showNewProjDialog by remember { mutableStateOf(false) }
    var newProjName by remember { mutableStateOf("") }

    if (showNewProjDialog) {
        AlertDialog(
            onDismissRequest = { showNewProjDialog = false },
            title = { Text("Nuevo proyecto local") },
            text = {
                OutlinedTextField(
                    value = newProjName,
                    onValueChange = { newProjName = it },
                    label = { Text("Nombre del proyecto") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (newProjName.isNotBlank()) onCreateProject(newProjName)
                    newProjName = ""
                    showNewProjDialog = false
                }) { Text("Crear") }
            },
            dismissButton = {
                TextButton(onClick = { showNewProjDialog = false }) { Text("Cancelar") }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(CrodexColors.Surface)
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("PROYECTOS", style = MaterialTheme.typography.labelMedium)
            IconButton(onClick = { showNewProjDialog = true }, modifier = Modifier.size(26.dp)) {
                Icon(Icons.Default.CreateNewFolder, contentDescription = "Nuevo proyecto", tint = CrodexColors.TextSecondary, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        projects.forEach { proj ->
            val selected = proj.absolutePath == activeProject?.absolutePath
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selected) CrodexColors.SurfaceElevated else Color.Transparent)
                    .clickable { onSelectProject(proj) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Folder,
                    contentDescription = null,
                    tint = if (selected) CrodexColors.Primary else CrodexColors.TextMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    proj.name,
                    fontSize = 13.sp,
                    color = if (selected) CrodexColors.TextPrimary else CrodexColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = CrodexColors.Border)
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("HILOS / AGENTES", style = MaterialTheme.typography.labelMedium)
            IconButton(onClick = onCreateThread, modifier = Modifier.size(26.dp)) {
                Icon(Icons.Default.AddComment, contentDescription = "Nuevo hilo", tint = CrodexColors.Primary, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(modifier = Modifier.height(4.dp))

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(threads, key = { it.id }) { thread ->
                val selected = thread.id == activeThreadId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) CrodexColors.SurfaceElevated else Color.Transparent)
                        .clickable { onSelectThread(thread.id) }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (thread.executionMode == ExecutionMode.CLOUD) Icons.Default.Cloud else Icons.Default.Code,
                        contentDescription = null,
                        tint = if (selected) CrodexColors.Secondary else CrodexColors.TextMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = thread.title,
                        fontSize = 13.sp,
                        color = if (selected) CrodexColors.TextPrimary else CrodexColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (thread.isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.5.dp,
                            color = CrodexColors.Primary
                        )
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
            .background(CrodexColors.Background)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                ChatMessageCard(msg)
            }
        }

        HorizontalDivider(color = CrodexColors.Border)

        // Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CrodexColors.Surface)
                .padding(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = {
                    Text(
                        if (BuildConfig.IS_CHROMEOS) "Escribe una tarea para Crodex... (Ctrl+Enter para enviar)"
                        else "Escribe una tarea de código para Crodex...",
                        fontSize = 13.sp,
                        color = CrodexColors.TextMuted
                    )
                },
                maxLines = 6,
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
            Spacer(modifier = Modifier.width(8.dp))
            FilledIconButton(
                onClick = {
                    if (inputText.isNotBlank()) {
                        onSendPrompt(inputText)
                        inputText = ""
                    }
                },
                enabled = inputText.isNotBlank() && thread?.isRunning != true,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = CrodexColors.Primary),
                modifier = Modifier.size(48.dp)
            ) {
                if (thread?.isRunning == true) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun ChatMessageCard(msg: ChatMessage) {
    val isUser = msg.role == MessageRole.USER
    val isSystem = msg.role == MessageRole.SYSTEM

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = when {
            isUser -> CrodexColors.SurfaceElevated
            isSystem -> CrodexColors.SurfaceVariant
            else -> CrodexColors.Surface
        },
        border = BorderStroke(1.dp, if (isUser) CrodexColors.PrimaryDim else CrodexColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = when (msg.role) {
                        MessageRole.USER -> "Tú"
                        MessageRole.ASSISTANT -> "Crodex"
                        MessageRole.SYSTEM -> "Sistema"
                        MessageRole.TOOL -> "Herramienta"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isUser) CrodexColors.Secondary else CrodexColors.Primary,
                    fontWeight = FontWeight.Bold
                )
                if (msg.isStreaming) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("escribiendo...", fontSize = 11.sp, color = CrodexColors.TextMuted)
                }
            }
            if (msg.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = msg.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = CrodexColors.TextPrimary
                )
            }
            msg.toolCalls.forEach { tc ->
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CrodexColors.Background,
                    border = BorderStroke(1.dp, CrodexColors.Border)
                ) {
                    Column(modifier = Modifier.padding(8.dp).fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Build,
                                contentDescription = null,
                                tint = if (tc.isError) CrodexColors.Error else CrodexColors.Secondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${tc.name} ${if (tc.isRunning) "(ejecutando...)" else ""}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = CrodexColors.Secondary
                            )
                        }
                        if (tc.output.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = tc.output.take(400),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = CrodexColors.TextSecondary,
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
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = CrodexColors.Background,
        border = BorderStroke(1.dp, CrodexColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = diff.filePath,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = CrodexColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "+${diff.additions}  -${diff.deletions}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = CrodexColors.DiffAddText
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            val previewLines = diff.newContent.lines().take(12)
            previewLines.forEach { line ->
                Text(
                    text = "+ $line",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = CrodexColors.DiffAddText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CrodexColors.DiffAddBg)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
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
    modifier: Modifier = Modifier
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var cmdInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(CrodexColors.Surface)
    ) {
        TabRow(
            selectedTabIndex = tabIndex,
            containerColor = CrodexColors.SurfaceVariant,
            contentColor = CrodexColors.TextPrimary
        ) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Archivos", fontSize = 12.sp) })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Terminal", fontSize = 12.sp) })
        }

        if (tabIndex == 0) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("EXPLORADOR", style = MaterialTheme.typography.labelMedium)
                IconButton(onClick = onRefreshFiles, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Refresh, contentDescription = "Actualizar", tint = CrodexColors.TextSecondary, modifier = Modifier.size(16.dp))
                }
            }
            LazyColumn(modifier = Modifier.weight(0.45f).padding(horizontal = 6.dp)) {
                items(files) { file ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (file.path == selectedFilePath) CrodexColors.SurfaceElevated else Color.Transparent)
                            .clickable(enabled = !file.isDirectory) { onOpenFile(file.path) }
                            .padding(start = (8 + file.depth * 12).dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (file.isDirectory) Icons.Default.Folder else Icons.Default.Description,
                            contentDescription = null,
                            tint = if (file.isDirectory) CrodexColors.Secondary else CrodexColors.TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(file.name, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            HorizontalDivider(color = CrodexColors.Border)
            Box(
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxWidth()
                    .background(CrodexColors.Background)
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(10.dp)
            ) {
                Text(
                    text = if (selectedFilePath != null) selectedFileContent else "Selecciona un archivo para ver su contenido.",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = if (selectedFilePath != null) CrodexColors.TextPrimary else CrodexColors.TextMuted
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(CrodexColors.Background)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(terminalHistory) { entry ->
                    Column {
                        Text(
                            text = "$ ${entry.command}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = CrodexColors.Primary
                        )
                        Text(
                            text = entry.output,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = CrodexColors.TextSecondary
                        )
                    }
                }
            }
            HorizontalDivider(color = CrodexColors.Border)
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = cmdInput,
                    onValueChange = { cmdInput = it },
                    placeholder = { Text("sh comando...", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(onClick = {
                    if (cmdInput.isNotBlank()) {
                        onRunCommand(cmdInput)
                        cmdInput = ""
                    }
                }) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Ejecutar", tint = CrodexColors.Primary)
                }
            }
        }
    }
}

@Composable
fun ApprovalDialog(pending: PendingApproval) {
    AlertDialog(
        onDismissRequest = { pending.onDecision(false) },
        title = { Text("Confirmar acción de Crodex") },
        text = {
            Column {
                Text(pending.summary, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = CrodexColors.Background,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = pending.commandOrPath,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = CrodexColors.Secondary,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                pending.diff?.let { diff ->
                    Spacer(modifier = Modifier.height(8.dp))
                    DiffCard(diff)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { pending.onDecision(true) },
                colors = ButtonDefaults.buttonColors(containerColor = CrodexColors.Primary)
            ) {
                Text("Aprobar")
            }
        },
        dismissButton = {
            TextButton(onClick = { pending.onDecision(false) }) {
                Text("Rechazar", color = CrodexColors.Error)
            }
        }
    )
}
