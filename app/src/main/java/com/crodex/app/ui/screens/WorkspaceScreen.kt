package com.crodex.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.*
import androidx.compose.ui.unit.dp
import com.crodex.app.BuildConfig
import com.crodex.app.ui.components.*
import com.crodex.app.ui.theme.CrodexColors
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
    var showSidebar by remember { mutableStateOf(true) }
    var showInspector by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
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
            onSignOut = { viewModel.authManager.signOut() }
        )
        HorizontalDivider(color = CrodexColors.Border)

        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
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
                    modifier = Modifier.width(240.dp)
                )
                VerticalDivider(color = CrodexColors.Border)
            }

            ChatPane(
                thread = uiState.activeThread,
                onSendPrompt = { viewModel.sendPrompt(it) },
                modifier = Modifier.weight(1f)
            )

            if (showInspector) {
                VerticalDivider(color = CrodexColors.Border)
                InspectorPanel(
                    files = uiState.workspaceFiles,
                    selectedFilePath = uiState.selectedFilePath,
                    selectedFileContent = uiState.selectedFileContent,
                    terminalHistory = uiState.terminalHistory,
                    onOpenFile = { viewModel.openFile(it) },
                    onRunCommand = { viewModel.runTerminalCommand(it) },
                    onRefreshFiles = { viewModel.refreshWorkspaceFiles() },
                    modifier = Modifier.width(340.dp)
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
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var phoneTab by remember { mutableIntStateOf(0) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = CrodexColors.Surface,
                modifier = Modifier.width(280.dp)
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
            containerColor = CrodexColors.Background,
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
                        onSignOut = { viewModel.authManager.signOut() }
                    )
                    HorizontalDivider(color = CrodexColors.Border)
                }
            },
            bottomBar = {
                NavigationBar(containerColor = CrodexColors.Surface) {
                    NavigationBarItem(
                        selected = phoneTab == 0,
                        onClick = { phoneTab = 0 },
                        icon = { Icon(Icons.Default.Chat, contentDescription = "Agente") },
                        label = { Text("Agente") }
                    )
                    NavigationBarItem(
                        selected = phoneTab == 1,
                        onClick = { phoneTab = 1 },
                        icon = { Icon(Icons.Default.Folder, contentDescription = "Archivos") },
                        label = { Text("Workspace") }
                    )
                    NavigationBarItem(
                        selected = phoneTab == 2,
                        onClick = { phoneTab = 2 },
                        icon = { Icon(Icons.Default.Terminal, contentDescription = "Terminal") },
                        label = { Text("Terminal") }
                    )
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                when (phoneTab) {
                    0 -> ChatPane(
                        thread = uiState.activeThread,
                        onSendPrompt = { viewModel.sendPrompt(it) }
                    )
                    else -> InspectorPanel(
                        files = uiState.workspaceFiles,
                        selectedFilePath = uiState.selectedFilePath,
                        selectedFileContent = uiState.selectedFileContent,
                        terminalHistory = uiState.terminalHistory,
                        onOpenFile = { viewModel.openFile(it) },
                        onRunCommand = { viewModel.runTerminalCommand(it) },
                        onRefreshFiles = { viewModel.refreshWorkspaceFiles() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
