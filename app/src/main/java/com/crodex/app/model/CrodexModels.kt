package com.crodex.app.model

import kotlinx.serialization.Serializable
import java.util.UUID

enum class AuthMode(val label: String) {
    OPENAI_ACCOUNT("Cuenta OpenAI / ChatGPT"),
    API_KEY("OpenAI API Key")
}

enum class ExecutionMode(val label: String, val shortDesc: String) {
    LOCAL("Local", "Ejecuta en el almacenamiento y shell del dispositivo"),
    CLOUD("Nube", "Ejecuta en la nube de OpenAI / Codex Cloud")
}

enum class ApprovalPolicy(val label: String, val description: String) {
    SUGGEST("Suggest", "Pide confirmación antes de editar archivos o ejecutar comandos"),
    AUTO_EDIT("Auto-Edit", "Edita archivos automáticamente; pide confirmación para comandos"),
    FULL_AUTO("Full-Auto", "Modo autónomo completo como codex --full-auto")
}

enum class MessageRole {
    USER, ASSISTANT, TOOL, SYSTEM
}

@Serializable
data class FileDiff(
    val filePath: String,
    val oldContent: String,
    val newContent: String,
    val additions: Int,
    val deletions: Int
)

data class PendingApproval(
    val id: String = UUID.randomUUID().toString(),
    val toolName: String,
    val summary: String,
    val commandOrPath: String,
    val diff: FileDiff? = null,
    val onDecision: (Boolean) -> Unit
)

data class ToolCallLog(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val arguments: String,
    val output: String = "",
    val isRunning: Boolean = true,
    val isError: Boolean = false
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: MessageRole,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val toolCalls: List<ToolCallLog> = emptyList(),
    val diffs: List<FileDiff> = emptyList(),
    val isStreaming: Boolean = false
)

data class CodexThread(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val projectPath: String,
    val executionMode: ExecutionMode,
    val model: String,
    val messages: List<ChatMessage> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isRunning: Boolean = false
)

data class WorkspaceFile(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long = 0L,
    val depth: Int = 0
)

object CodexModels {
    val available = listOf(
        "gpt-4.1",
        "gpt-4.1-mini",
        "gpt-4o",
        "gpt-4o-mini",
        "o4-mini",
        "o3",
        "o3-mini"
    )
}
