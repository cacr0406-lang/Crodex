package com.crodex.app.auth

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.crodex.app.model.ApprovalPolicy
import com.crodex.app.model.AuthMode
import com.crodex.app.model.ExecutionMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AuthState(
    val isAuthenticated: Boolean = false,
    val authMode: AuthMode = AuthMode.API_KEY,
    val apiKey: String = "",
    val accountToken: String = "",
    val accountEmail: String = "",
    val baseUrl: String = "https://api.openai.com/v1",
    val selectedModel: String = "gpt-5-codex",
    val executionMode: ExecutionMode = ExecutionMode.LOCAL,
    val approvalPolicy: ApprovalPolicy = ApprovalPolicy.AUTO_EDIT
)

class AuthManager(context: Context) {

    private val prefs: SharedPreferences = createSecurePrefs(context)

    private val _authState = MutableStateFlow(loadState())
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private fun createSecurePrefs(context: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                "crodex_secure_prefs",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            context.getSharedPreferences("crodex_fallback_prefs", Context.MODE_PRIVATE)
        }
    }

    private fun loadState(): AuthState {
        val modeName = prefs.getString("auth_mode", AuthMode.API_KEY.name) ?: AuthMode.API_KEY.name
        val authMode = runCatching { AuthMode.valueOf(modeName) }.getOrDefault(AuthMode.API_KEY)
        val apiKey = prefs.getString("api_key", "") ?: ""
        val accountToken = prefs.getString("account_token", "") ?: ""
        val accountEmail = prefs.getString("account_email", "") ?: ""
        val baseUrl = prefs.getString("base_url", "https://api.openai.com/v1") ?: "https://api.openai.com/v1"
        val selectedModel = prefs.getString("selected_model", "gpt-5-codex") ?: "gpt-5-codex"
        val execName = prefs.getString("exec_mode", ExecutionMode.LOCAL.name) ?: ExecutionMode.LOCAL.name
        val execMode = runCatching { ExecutionMode.valueOf(execName) }.getOrDefault(ExecutionMode.LOCAL)
        val policyName = prefs.getString("approval_policy", ApprovalPolicy.AUTO_EDIT.name) ?: ApprovalPolicy.AUTO_EDIT.name
        val policy = runCatching { ApprovalPolicy.valueOf(policyName) }.getOrDefault(ApprovalPolicy.AUTO_EDIT)

        val authenticated = when (authMode) {
            AuthMode.API_KEY -> apiKey.isNotBlank()
            AuthMode.OPENAI_ACCOUNT -> accountToken.isNotBlank()
        }

        return AuthState(
            isAuthenticated = authenticated,
            authMode = authMode,
            apiKey = apiKey,
            accountToken = accountToken,
            accountEmail = accountEmail,
            baseUrl = baseUrl,
            selectedModel = selectedModel,
            executionMode = execMode,
            approvalPolicy = policy
        )
    }

    fun signInWithApiKey(apiKey: String, baseUrl: String = "https://api.openai.com/v1") {
        val cleanKey = apiKey.trim()
        val cleanUrl = baseUrl.trim().trimEnd('/').ifBlank { "https://api.openai.com/v1" }
        prefs.edit()
            .putString("auth_mode", AuthMode.API_KEY.name)
            .putString("api_key", cleanKey)
            .putString("base_url", cleanUrl)
            .apply()
        _authState.value = loadState()
    }

    fun signInWithOpenAiAccount(token: String, email: String = "Cuenta OpenAI") {
        prefs.edit()
            .putString("auth_mode", AuthMode.OPENAI_ACCOUNT.name)
            .putString("account_token", token.trim())
            .putString("account_email", email.ifBlank { "Cuenta OpenAI" })
            .apply()
        _authState.value = loadState()
    }

    fun setModel(model: String) {
        prefs.edit().putString("selected_model", model).apply()
        _authState.value = loadState()
    }

    fun setExecutionMode(mode: ExecutionMode) {
        prefs.edit().putString("exec_mode", mode.name).apply()
        _authState.value = loadState()
    }

    fun setApprovalPolicy(policy: ApprovalPolicy) {
        prefs.edit().putString("approval_policy", policy.name).apply()
        _authState.value = loadState()
    }

    fun signOut() {
        prefs.edit()
            .remove("api_key")
            .remove("account_token")
            .remove("account_email")
            .apply()
        _authState.value = loadState()
    }

    fun getActiveBearerToken(): String {
        val state = _authState.value
        return when (state.authMode) {
            AuthMode.API_KEY -> state.apiKey
            AuthMode.OPENAI_ACCOUNT -> state.accountToken
        }
    }
}
