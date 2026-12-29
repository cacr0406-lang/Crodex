package com.crodex.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.*
import androidx.compose.ui.unit.dp
import com.crodex.app.BuildConfig
import com.crodex.app.ui.components.*
import com.crodex.app.viewmodel.CrodexViewModel
import kotlinx.coroutines.launch

@Composable
fun WorkspaceScreen(viewModel: CrodexViewModel) {
    val authState by viewModel.authState.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    uiState.pendingApproval?.let { pending ->
        ApprovalDialog(pending)
    }

    val isDesktopLayout = BuildConfig.FORM_FACTOR == "TABLET" || BuildConfig.FORM_FACTOR == "CHROMEBOOK"

    if (isDesktopLayout) {
        TabletChromebookWorkspace(viewModel, authState, uiState)
    } else {
        PhoneWorkspace(viewModel, authState, uiState)
    }
}

@Composable
private fun TabletChromebookWorkspace(
    viewModel: CrodexViewModel,
    authState: com.crodex.app.auth.AuthState,
    uiState: com.crodex.app.viewmodel.CrodexUiState
) {
    val colors = MaterialTheme.colorScheme
    var showSidebar by remember { mutableStateOf(true) }
    var showInspector by remember { mutableStateOf(BuildConfig.FORM_FACTOR == "CHROMEBOOK") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .onPreviewKeyEvent { event ->
                if (BuildConfig.IS_CHROMEOS && event.type == KeyEventType.KeyDown && event.isCtrlPressed) {
                    when (event.key) {
                        Key.N -> { viewModel.createNewThread(); true }
                        Key.B -> { showSidebar = !showSidebar; true }
                        Key.J -> { showInspector = !showInspector; true }
                        else -> false
                    }
                } else false
            }
    ) {
        CodexTopBar(
            authState = authState,
            activeProjectName = uiState.activeProject?.name ?: "mi-proyecto",
            showSidebarToggle = true,
            showInspectorToggle = true,
            onToggleSidebar = { showSidebar = !showSidebar },
            onToggleInspector = { showInspector = !showInspector },
            onExecutionModeChange = { viewModel.authManager.setExecutionMode(it) },
            onModelChange = { viewModel.authManager.setModel(it) },
            onPolicyChange = { viewModel.authManager.setApprovalPolicy(it) },
            onCycleTheme = { viewModel.authManager.cycleThemeMode() },
            onSignOut = { viewModel.authManager.signOut() }
        )
        HorizontalDivider(color = colors.outlineVariant)

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (showSidebar) {
                SidebarPanel(
                    projects = uiState.projects,
                    activeProject = uiState.activeProject,
                    threads = uiState.threads,
                    activeThreadId = uiState.activeThreadId,
                    onSelectProject = { viewModel.selectProject(it) },
                    onCreateProject = { viewModel.createNewProject(it) },
                    onSelectThread = { viewModel.selectThread(it) },
                    onCreateThread = { viewModel.createNewThread() },
                    modifier = Modifier.width(if (BuildConfig.FORM_FACTOR == "CHROMEBOOK") 260.dp else 236.dp)
                )
                VerticalDivider(color = colors.outlineVariant)
            }

            ChatPane(
                thread = uiState.activeThread,
                onSendPrompt = { viewModel.sendPrompt(it) },
                modifier = Modifier.weight(1f)
            )

            if (showInspector) {
                VerticalDivider(color = colors.outlineVariant)
                InspectorPanel(
                    files = uiState.workspaceFiles,
                    selectedFilePath = uiState.selectedFilePath,
                    selectedFileContent = uiState.selectedFileContent,
                    terminalHistory = uiState.terminalHistory,
                    onOpenFile = { viewModel.openFile(it) },
                    onRunCommand = { viewModel.runTerminalCommand(it) },
                    onRefreshFiles = { viewModel.refreshWorkspaceFiles() },
                    modifier = Modifier.width(if (BuildConfig.FORM_FACTOR == "CHROMEBOOK") 360.dp else 320.dp)
                )
            }
        }
    }
}

@Composable
private fun PhoneWorkspace(
    viewModel: CrodexViewModel,
    authState: com.crodex.app.auth.AuthState,
    uiState: com.crodex.app.viewmodel.CrodexUiState
) {
    val colors = MaterialTheme.colorScheme
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var phoneTab by remember { mutableIntStateOf(0) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = colors.surfaceContainerLow,
                drawerContentColor = colors.onSurface,
                modifier = Modifier.width(292.dp)
            ) {
                SidebarPanel(
                    projects = uiState.projects,
                    activeProject = uiState.activeProject,
                    threads = uiState.threads,
                    activeThreadId = uiState.activeThreadId,
                    onSelectProject = {
                        viewModel.selectProject(it)
                        scope.launch { drawerState.close() }
                    },
                    onCreateProject = { viewModel.createNewProject(it) },
                    onSelectThread = {
                        viewModel.selectThread(it)
                        scope.launch { drawerState.close() }
                    },
                    onCreateThread = {
                        viewModel.createNewThread()
                        scope.launch { drawerState.close() }
                    }
                )
            }
        }
    ) {
        Scaffold(
            modifier = Modifier.imePadding(),
            containerColor = colors.background,
            topBar = {
                Column {
                    CodexTopBar(
                        authState = authState,
                        activeProjectName = uiState.activeProject?.name ?: "mi-proyecto",
                        showSidebarToggle = true,
                        showInspectorToggle = false,
                        onToggleSidebar = { scope.launch { drawerState.open() } },
                        onToggleInspector = {},
                        onExecutionModeChange = { viewModel.authManager.setExecutionMode(it) },
                        onModelChange = { viewModel.authManager.setModel(it) },
                        onPolicyChange = { viewModel.authManager.setApprovalPolicy(it) },
                        onCycleTheme = { viewModel.authManager.cycleThemeMode() },
                        onSignOut = { viewModel.authManager.signOut() }
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                }
            },
            bottomBar = {
                Column {
                    HorizontalDivider(color = colors.outlineVariant)
                    NavigationBar(
                        containerColor = colors.surfaceContainerLow,
                        tonalElevation = 0.dp
                    ) {
                        val navColors = NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.onPrimary,
                            selectedTextColor = colors.onSurface,
                            indicatorColor = colors.primary,
                            unselectedIconColor = colors.onSurfaceVariant,
                            unselectedTextColor = colors.onSurfaceVariant
                        )
                        NavigationBarItem(
                            selected = phoneTab == 0,
                            onClick = { phoneTab = 0 },
                            icon = { Icon(Icons.Default.ChatBubbleOutline, contentDescription = "Codex") },
                            label = { Text("Codex") },
                            colors = navColors
                        )
                        NavigationBarItem(
                            selected = phoneTab == 1,
                            onClick = { phoneTab = 1 },
                            icon = { Icon(Icons.Default.FolderOpen, contentDescription = "Archivos") },
                            label = { Text("Archivos") },
                            colors = navColors
                        )
                        NavigationBarItem(
                            selected = phoneTab == 2,
                            onClick = { phoneTab = 2 },
                            icon = { Icon(Icons.Default.Terminal, contentDescription = "Terminal") },
                            label = { Text("Terminal") },
                            colors = navColors
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
            ) {
                when (phoneTab) {
                    0 -> ChatPane(
                        thread = uiState.activeThread,
                        onSendPrompt = { viewModel.sendPrompt(it) }
                    )
                    1 -> InspectorPanel(
                        files = uiState.workspaceFiles,
                        selectedFilePath = uiState.selectedFilePath,
                        selectedFileContent = uiState.selectedFileContent,
                        terminalHistory = uiState.terminalHistory,
                        onOpenFile = { viewModel.openFile(it) },
                        onRunCommand = { viewModel.runTerminalCommand(it) },
                        onRefreshFiles = { viewModel.refreshWorkspaceFiles() },
                        initialTab = 0,
                        modifier = Modifier.fillMaxSize()
                    )
                    else -> InspectorPanel(
                        files = uiState.workspaceFiles,
                        selectedFilePath = uiState.selectedFilePath,
                        selectedFileContent = uiState.selectedFileContent,
                        terminalHistory = uiState.terminalHistory,
                        onOpenFile = { viewModel.openFile(it) },
                        onRunCommand = { viewModel.runTerminalCommand(it) },
                        onRefreshFiles = { viewModel.refreshWorkspaceFiles() },
                        initialTab = 1,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
