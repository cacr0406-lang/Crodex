package com.crodex.app.network

import com.crodex.app.auth.AuthState
import com.crodex.app.model.AuthMode
import com.crodex.app.model.ExecutionMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.util.concurrent.TimeUnit

data class ApiToolCall(
    val id: String,
    val name: String,
    val arguments: String
)

data class CodexTurnResult(
    val content: String,
    val toolCalls: List<ApiToolCall>,
    val error: String? = null
)

class OpenAiCodexClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun streamCodexTurn(
        auth: AuthState,
        messagesJson: JSONArray,
        enableLocalTools: Boolean,
        onToken: (String) -> Unit
    ): CodexTurnResult = withContext(Dispatchers.IO) {
        val token = when (auth.authMode) {
            AuthMode.API_KEY -> auth.apiKey
            AuthMode.OPENAI_ACCOUNT -> auth.accountToken
        }

        if (token.isBlank()) {
            return@withContext CodexTurnResult("", emptyList(), "No hay credenciales de OpenAI configuradas.")
        }

        val isSessionToken = auth.authMode == AuthMode.OPENAI_ACCOUNT && !token.startsWith("sk-")
        val endpoint = if (isSessionToken && (auth.executionMode == ExecutionMode.CLOUD || token.startsWith("eyJ"))) {
            // ChatGPT / Codex Cloud backend endpoint
            "https://chatgpt.com/backend-api/codex/responses"
        } else {
            "${auth.baseUrl}/chat/completions"
        }

        val payload = if (endpoint.contains("backend-api/codex")) {
            buildCodexCloudPayload(auth.selectedModel, messagesJson)
        } else {
            buildChatCompletionsPayload(auth.selectedModel, messagesJson, enableLocalTools)
        }

        val request = Request.Builder()
            .url(endpoint)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "text/event-stream")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string()?.take(500) ?: "HTTP ${response.code}"
                    val hint = when (response.code) {
                        401, 403 -> "\n\nConsejo: Verifica tu sesión o inicia sesión con una API Key de OpenAI (sk-...) para acceso directo estable."
                        else -> ""
                    }
                    return@withContext CodexTurnResult(
                        "",
                        emptyList(),
                        "Error ${response.code}: $errBody$hint"
                    )
                }

                val body = response.body ?: return@withContext CodexTurnResult("", emptyList(), "Respuesta vacía del servidor")
                val reader = BufferedReader(body.charStream())
                val textBuilder = StringBuilder()
                val toolCallsMap = linkedMapOf<Int, MutableToolCall>()

                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    val trimmed = line?.trim() ?: continue
                    if (!trimmed.startsWith("data:")) continue
                    val data = trimmed.removePrefix("data:").trim()
                    if (data == "[DONE]") break
                    if (data.isEmpty()) continue

                    runCatching {
                        val json = JSONObject(data)
                        // Handle Chat Completions SSE
                        val choices = json.optJSONArray("choices")
                        if (choices != null && choices.length() > 0) {
                            val delta = choices.getJSONObject(0).optJSONObject("delta")
                            if (delta != null) {
                                val contentChunk = delta.optString("content", "")
                                if (contentChunk.isNotEmpty() && contentChunk != "null") {
                                    textBuilder.append(contentChunk)
                                    onToken(contentChunk)
                                }
                                val tcArray = delta.optJSONArray("tool_calls")
                                if (tcArray != null) {
                                    for (i in 0 until tcArray.length()) {
                                        val tc = tcArray.getJSONObject(i)
                                        val index = tc.optInt("index", i)
                                        val entry = toolCallsMap.getOrPut(index) { MutableToolCall() }
                                        tc.optString("id", "").takeIf { it.isNotEmpty() && it != "null" }?.let { entry.id = it }
                                        val fn = tc.optJSONObject("function")
                                        if (fn != null) {
                                            fn.optString("name", "").takeIf { it.isNotEmpty() && it != "null" }?.let { entry.name = it }
                                            fn.optString("arguments", "").takeIf { it.isNotEmpty() && it != "null" }?.let { entry.args.append(it) }
                                        }
                                    }
                                }
                            }
                        } else if (json.has("delta")) {
                            // Handle Responses / Codex Cloud SSE
                            val deltaStr = json.optString("delta", "")
                            if (deltaStr.isNotEmpty() && deltaStr != "null") {
                                textBuilder.append(deltaStr)
                                onToken(deltaStr)
                            }
                        }
                    }
                }

                val finalTools = toolCallsMap.values
                    .filter { it.name.isNotBlank() }
                    .map { ApiToolCall(it.id.ifBlank { "call_${System.nanoTime()}" }, it.name, it.args.toString()) }

                CodexTurnResult(textBuilder.toString(), finalTools)
            }
        } catch (e: Exception) {
            CodexTurnResult("", emptyList(), "Error de red: ${e.localizedMessage ?: e.javaClass.simpleName}")
        }
    }

    private fun buildChatCompletionsPayload(
        model: String,
        messagesJson: JSONArray,
        enableLocalTools: Boolean
    ): JSONObject {
        return JSONObject().apply {
            put("model", model)
            put("messages", messagesJson)
            put("stream", true)
            if (enableLocalTools) {
                put("tools", buildCodexToolsSchema())
                put("tool_choice", "auto")
            }
        }
    }

    private fun buildCodexCloudPayload(model: String, messagesJson: JSONArray): JSONObject {
        return JSONObject().apply {
            put("model", model)
            put("input", messagesJson)
            put("stream", true)
        }
    }

    private fun buildCodexToolsSchema(): JSONArray {
        return JSONArray().apply {
            put(toolDef(
                name = "list_directory",
                description = "Lista archivos y subdirectorios en el workspace local del proyecto.",
                properties = JSONObject().apply {
                    put("path", JSONObject().apply {
                        put("type", "string")
                        put("description", "Ruta relativa al proyecto (vacío o '.' para raíz)")
                    })
                },
                required = listOf()
            ))
            put(toolDef(
                name = "read_file",
                description = "Lee el contenido completo de un archivo en el proyecto local.",
                properties = JSONObject().apply {
                    put("path", JSONObject().apply {
                        put("type", "string")
                        put("description", "Ruta relativa del archivo a leer")
                    })
                },
                required = listOf("path")
            ))
            put(toolDef(
                name = "write_file",
                description = "Crea o sobrescribe un archivo en el proyecto local y genera su diff.",
                properties = JSONObject().apply {
                    put("path", JSONObject().apply {
                        put("type", "string")
                        put("description", "Ruta relativa del archivo a escribir")
                    })
                    put("content", JSONObject().apply {
                        put("type", "string")
                        put("description", "Contenido completo nuevo del archivo")
                    })
                },
                required = listOf("path", "content")
            ))
            put(toolDef(
                name = "search_code",
                description = "Busca texto o patrones en los archivos del proyecto local.",
                properties = JSONObject().apply {
                    put("query", JSONObject().apply {
                        put("type", "string")
                        put("description", "Texto a buscar")
                    })
                },
                required = listOf("query")
            ))
            put(toolDef(
                name = "run_command",
                description = "Ejecuta un comando de shell en el directorio del proyecto local (ej. ls, cat, python3, sh, git).",
                properties = JSONObject().apply {
                    put("command", JSONObject().apply {
                        put("type", "string")
                        put("description", "Comando shell a ejecutar")
                    })
                },
                required = listOf("command")
            ))
        }
    }

    private fun toolDef(
        name: String,
        description: String,
        properties: JSONObject,
        required: List<String>
    ): JSONObject {
        return JSONObject().apply {
            put("type", "function")
            put("function", JSONObject().apply {
                put("name", name)
                put("description", description)
                put("parameters", JSONObject().apply {
                    put("type", "object")
                    put("properties", properties)
                    put("required", JSONArray(required))
                })
            })
        }
    }

    private class MutableToolCall(
        var id: String = "",
        var name: String = "",
        val args: StringBuilder = StringBuilder()
    )
}
