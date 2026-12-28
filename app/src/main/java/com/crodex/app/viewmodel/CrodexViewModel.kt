package com.crodex.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.crodex.app.agent.LocalWorkspaceEngine
import com.crodex.app.auth.AuthManager
import com.crodex.app.auth.AuthState
import com.crodex.app.model.*
import com.crodex.app.network.OpenAiCodexClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class TerminalEntry(
    val command: String,
    val output: String
)

data class CrodexUiState(
    val threads: List<CodexThread> = emptyList(),
    val activeThreadId: String = "",
    val projects: List<File> = emptyList(),
    val activeProject: File? = null,
    val workspaceFiles: List<WorkspaceFile> = emptyList(),
    val selectedFilePath: String? = null,
    val selectedFileContent: String = "",
    val terminalHistory: List<TerminalEntry> = emptyList(),
    val pendingApproval: PendingApproval? = null,
    val statusMessage: String? = null
) {
    val activeThread: CodexThread?
        get() = threads.firstOrNull { it.id == activeThreadId } ?: threads.firstOrNull()
}

class CrodexViewModel(application: Application) : AndroidViewModel(application) {

    val authManager = AuthManager(application)
    val authState: StateFlow<AuthState> = authManager.authState

    private val workspaceEngine = LocalWorkspaceEngine(application)
    private val apiClient = OpenAiCodexClient()

    private val _uiState = MutableStateFlow(CrodexUiState())
    val uiState: StateFlow<CrodexUiState> = _uiState.asStateFlow()

    init {
        val projects = workspaceEngine.listProjects()
        val defaultProj = projects.firstOrNull() ?: workspaceEngine.ensureDefaultProject()
        val initialThread = CodexThread(
            title = "Sesión principal",
            projectPath = defaultProj.absolutePath,
            executionMode = authState.value.executionMode,
            model = authState.value.selectedModel,
            messages = listOf(
                ChatMessage(
                    role = MessageRole.SYSTEM,
                    content = "Crodex listo. Escribe una instrucción de código, refactorización o comando para empezar."
                )
            )
        )
        _uiState.value = CrodexUiState(
            threads = listOf(initialThread),
            activeThreadId = initialThread.id,
            projects = projects,
            activeProject = defaultProj,
            workspaceFiles = workspaceEngine.listTree(defaultProj)
        )
    }

    fun refreshWorkspaceFiles() {
        val proj = _uiState.value.activeProject ?: return
        _uiState.update {
            it.copy(
                projects = workspaceEngine.listProjects(),
                workspaceFiles = workspaceEngine.listTree(proj)
            )
        }
    }

    fun selectProject(project: File) {
        _uiState.update {
            it.copy(
                activeProject = project,
                workspaceFiles = workspaceEngine.listTree(project),
                selectedFilePath = null,
                selectedFileContent = ""
            )
        }
    }

    fun createNewProject(name: String) {
        val created = workspaceEngine.createProject(name)
        selectProject(created)
        refreshWorkspaceFiles()
    }

    fun openFile(relativePath: String) {
        val proj = _uiState.value.activeProject ?: return
        val content = workspaceEngine.readFile(proj, relativePath)
        _uiState.update {
            it.copy(
                selectedFilePath = relativePath,
                selectedFileContent = content
            )
        }
    }

    fun createNewThread(title: String = "Nuevo hilo") {
        val proj = _uiState.value.activeProject ?: workspaceEngine.ensureDefaultProject()
        val auth = authState.value
        val newThread = CodexThread(
            title = title,
            projectPath = proj.absolutePath,
            executionMode = auth.executionMode,
            model = auth.selectedModel
        )
        _uiState.update {
            it.copy(
                threads = listOf(newThread) + it.threads,
                activeThreadId = newThread.id
            )
        }
    }

    fun selectThread(threadId: String) {
        _uiState.update { it.copy(activeThreadId = threadId) }
    }

    fun runTerminalCommand(command: String) {
        val proj = _uiState.value.activeProject ?: return
        if (command.isBlank()) return
        viewModelScope.launch {
            val out = workspaceEngine.runShellCommand(proj, command)
            _uiState.update {
                it.copy(terminalHistory = it.terminalHistory + TerminalEntry(command, out))
            }
            refreshWorkspaceFiles()
        }
    }

    fun sendPrompt(prompt: String) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return
        val currentThread = _uiState.value.activeThread ?: return
        if (currentThread.isRunning) return

        val auth = authState.value
        val projectDir = File(currentThread.projectPath).takeIf { it.exists() }
            ?: workspaceEngine.ensureDefaultProject()

        val userMsg = ChatMessage(role = MessageRole.USER, content = cleanPrompt)
        val assistantMsgId = java.util.UUID.randomUUID().toString()

        updateThread(currentThread.id) { t ->
            val updatedTitle = if (t.messages.none { it.role == MessageRole.USER }) {
                cleanPrompt.take(32)
            } else t.title
            t.copy(
                title = updatedTitle,
                isRunning = true,
                executionMode = auth.executionMode,
                model = auth.selectedModel,
                messages = t.messages + userMsg + ChatMessage(
                    id = assistantMsgId,
                    role = MessageRole.ASSISTANT,
                    content = "",
                    isStreaming = true
                )
            )
        }

        viewModelScope.launch(Dispatchers.IO) {
            val apiMessages = buildConversationJson(currentThread.id, projectDir, auth.executionMode)
            var currentAssistantId = assistantMsgId
            val isLocal = auth.executionMode == ExecutionMode.LOCAL

            // Agentic loop (up to 8 tool rounds per user prompt)
            for (step in 0 until 8) {
                val streamBuffer = StringBuilder()
                val result = apiClient.streamCodexTurn(
                    auth = auth,
                    messagesJson = apiMessages,
                    enableLocalTools = isLocal,
                    onToken = { chunk ->
                        streamBuffer.append(chunk)
                        updateMessage(currentThread.id, currentAssistantId) { msg ->
                            msg.copy(content = streamBuffer.toString(), isStreaming = true)
                        }
                    }
                )

                if (result.error != null) {
                    updateMessage(currentThread.id, currentAssistantId) { msg ->
                        msg.copy(
                            content = if (streamBuffer.isEmpty()) "⚠️ ${result.error}" else "${streamBuffer}\n\n⚠️ ${result.error}",
                            isStreaming = false
                        )
                    }
                    break
                }

                updateMessage(currentThread.id, currentAssistantId) { msg ->
                    msg.copy(
                        content = result.content,
                        isStreaming = false
                    )
                }

                if (result.toolCalls.isEmpty() || !isLocal) {
                    break
                }

                // Append assistant tool_calls message to apiMessages
                val assistantJson = JSONObject().apply {
                    put("role", "assistant")
                    put("content", result.content.ifEmpty { JSONObject.NULL })
                    put("tool_calls", JSONArray().apply {
                        result.toolCalls.forEach { tc ->
                            put(JSONObject().apply {
                                put("id", tc.id)
                                put("type", "function")
                                put("function", JSONObject().apply {
                                    put("name", tc.name)
                                    put("arguments", tc.arguments)
                                })
                            })
                        }
                    })
                }
                apiMessages.put(assistantJson)

                val toolLogs = mutableListOf<ToolCallLog>()
                val collectedDiffs = mutableListOf<FileDiff>()

                for (tc in result.toolCalls) {
                    val log = ToolCallLog(id = tc.id, name = tc.name, arguments = tc.arguments, isRunning = true)
                    toolLogs.add(log)
                    updateMessage(currentThread.id, currentAssistantId) { msg ->
                        msg.copy(toolCalls = toolLogs.toList())
                    }

                    val (toolOutput, diff) = executeToolWithPolicy(
                        projectDir = projectDir,
                        toolName = tc.name,
                        argumentsJson = tc.arguments,
                        policy = auth.approvalPolicy
                    )
                    if (diff != null) {
                        collectedDiffs.add(diff)
                    }

                    val idx = toolLogs.indexOfFirst { it.id == tc.id }
                    if (idx >= 0) {
                        toolLogs[idx] = log.copy(
                            output = toolOutput,
                            isRunning = false,
                            isError = toolOutput.startsWith("Error") || toolOutput.startsWith("Rechazado")
                        )
                    }
                    updateMessage(currentThread.id, currentAssistantId) { msg ->
                        msg.copy(
                            toolCalls = toolLogs.toList(),
                            diffs = collectedDiffs.toList()
                        )
                    }

                    apiMessages.put(JSONObject().apply {
                        put("role", "tool")
                        put("tool_call_id", tc.id)
                        put("content", toolOutput)
                    })
                }

                refreshWorkspaceFiles()

                // Prepare next assistant message bubble for follow-up turn
                val nextId = java.util.UUID.randomUUID().toString()
                currentAssistantId = nextId
                updateThread(currentThread.id) { t ->
                    t.copy(
                        messages = t.messages + ChatMessage(
                            id = nextId,
                            role = MessageRole.ASSISTANT,
                            content = "",
                            isStreaming = true
                        )
                    )
                }
            }

            updateThread(currentThread.id) { t ->
                t.copy(isRunning = false, updatedAt = System.currentTimeMillis())
            }
        }
    }

    private suspend fun executeToolWithPolicy(
        projectDir: File,
        toolName: String,
        argumentsJson: String,
        policy: ApprovalPolicy
    ): Pair<String, FileDiff?> {
        val args = runCatching { JSONObject(argumentsJson) }.getOrDefault(JSONObject())
        return when (toolName) {
            "list_directory" -> {
                workspaceEngine.listDirectory(projectDir, args.optString("path", ".")) to null
            }
            "read_file" -> {
                workspaceEngine.readFile(projectDir, args.optString("path", "")) to null
            }
            "search_code" -> {
                workspaceEngine.searchCode(projectDir, args.optString("query", "")) to null
            }
            "write_file" -> {
                val path = args.optString("path", "")
                val content = args.optString("content", "")
                val oldContent = workspaceEngine.readFile(projectDir, path).let {
                    if (it.startsWith("Error:")) "" else it
                }
                val previewDiff = workspaceEngine.computeDiff(path, oldContent, content)
                val approved = if (policy == ApprovalPolicy.SUGGEST) {
                    requestApproval(
                        toolName = "write_file",
                        summary = "Escribir archivo $path (+${previewDiff.additions} -${previewDiff.deletions})",
                        commandOrPath = path,
                        diff = previewDiff
                    )
                } else true

                if (!approved) {
                    "Rechazado por el usuario: escritura en '$path'." to null
                } else {
                    workspaceEngine.writeFileWithDiff(projectDir, path, content)
                }
            }
            "run_command" -> {
                val cmd = args.optString("command", "")
                val approved = if (policy != ApprovalPolicy.FULL_AUTO) {
                    requestApproval(
                        toolName = "run_command",
                        summary = "Ejecutar comando en shell local",
                        commandOrPath = cmd,
                        diff = null
                    )
                } else true

                if (!approved) {
                    "Rechazado por el usuario: '$cmd'." to null
                } else {
                    workspaceEngine.runShellCommand(projectDir, cmd) to null
                }
            }
            else -> "Error: Herramienta desconocida '$toolName'" to null
        }
    }

    private suspend fun requestApproval(
        toolName: String,
        summary: String,
        commandOrPath: String,
        diff: FileDiff?
    ): Boolean {
        val deferred = CompletableDeferred<Boolean>()
        _uiState.update {
            it.copy(
                pendingApproval = PendingApproval(
                    toolName = toolName,
                    summary = summary,
                    commandOrPath = commandOrPath,
                    diff = diff,
                    onDecision = { allowed ->
                        _uiState.update { s -> s.copy(pendingApproval = null) }
                        deferred.complete(allowed)
                    }
                )
            )
        }
        return deferred.await()
    }

    private fun buildConversationJson(
        threadId: String,
        projectDir: File,
        mode: ExecutionMode
    ): JSONArray {
        val thread = _uiState.value.threads.firstOrNull { it.id == threadId }
        val systemPrompt = if (mode == ExecutionMode.LOCAL) {
            """
            Eres Crodex, un agente de ingeniería de software basado en OpenAI Codex corriendo en modo LOCAL en el dispositivo del usuario.
            Directorio del proyecto actual: ${projectDir.absolutePath}
            Puedes usar las herramientas list_directory, read_file, write_file, search_code y run_command para inspeccionar, editar código y ejecutar comandos reales.
            Responde de forma clara, concisa y técnica en el idioma del usuario.
            """.trimIndent()
        } else {
            """
            Eres Crodex, un agente de ingeniería de software basado en OpenAI Codex corriendo en modo NUBE.
            Ayuda al usuario con arquitectura, generación de código, parches, revisión de diffs y depuración.
            Responde de forma clara, concisa y técnica en el idioma del usuario.
            """.trimIndent()
        }

        return JSONArray().apply {
            put(JSONObject().apply {
                put("role", "system")
                put("content", systemPrompt)
            })
            thread?.messages?.forEach { msg ->
                if (msg.role == MessageRole.USER || msg.role == MessageRole.ASSISTANT) {
                    if (msg.content.isNotBlank()) {
                        put(JSONObject().apply {
                            put("role", if (msg.role == MessageRole.USER) "user" else "assistant")
                            put("content", msg.content)
                        })
                    }
                }
            }
        }
    }

    private fun updateThread(threadId: String, transform: (CodexThread) -> CodexThread) {
        _uiState.update { state ->
            state.copy(threads = state.threads.map { if (it.id == threadId) transform(it) else it })
        }
    }

    private fun updateMessage(threadId: String, messageId: String, transform: (ChatMessage) -> ChatMessage) {
        updateThread(threadId) { thread ->
            thread.copy(messages = thread.messages.map { if (it.id == messageId) transform(it) else it })
        }
    }
}
