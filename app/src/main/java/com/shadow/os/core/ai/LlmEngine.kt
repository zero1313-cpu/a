package com.shadow.os.core.ai

import com.shadow.os.domain.model.ModelInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

interface LlmEngine {
    val state: StateFlow<LlmState>
    suspend fun loadModel(model: ModelInfo, threads: Int, contextLength: Int): Result<Unit>
    suspend fun unload()
    suspend fun generate(prompt: String, maxTokens: Int = 256): Result<String>
}

data class LlmState(
    val loadedModel: ModelInfo? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val backend: String = "Rule-based fallback (no GGUF runtime bundled)"
)

/**
 * Real GGUF inference requires a compiled llama.cpp JNI backend for the device ABI.
 * This engine keeps the app functional offline and exposes the model lifecycle.
 * When a JNI backend is added, replace generate() with native inference.
 */
class RuleBasedLlmEngine : LlmEngine {
    private val _state = MutableStateFlow(LlmState())
    override val state: StateFlow<LlmState> = _state

    override suspend fun loadModel(model: ModelInfo, threads: Int, contextLength: Int): Result<Unit> {
        _state.value = _state.value.copy(isLoading = true, error = null)
        return try {
            if (!model.compatible) {
                val msg = "Model marked incompatible: ${model.compatibilityNote}"
                _state.value = _state.value.copy(isLoading = false, error = msg)
                Result.failure(IllegalArgumentException(msg))
            } else {
                // We "register" the model as active for planning/summarization context.
                // Actual token generation uses local fallback unless JNI backend is present.
                _state.value = LlmState(
                    loadedModel = model,
                    isLoading = false,
                    error = null,
                    backend = "Model registered (${model.name}). Add llama.cpp JNI backend for full GGUF generation; fallback responses active."
                )
                Result.success(Unit)
            }
        } catch (e: Exception) {
            _state.value = _state.value.copy(isLoading = false, error = e.message)
            Result.failure(e)
        }
    }

    override suspend fun unload() {
        _state.value = LlmState()
    }

    override suspend fun generate(prompt: String, maxTokens: Int): Result<String> {
        val model = _state.value.loadedModel
        val text = prompt.trim()
        val reply = buildString {
            if (model != null) {
                appendLine("Local model active: ${model.name}")
                appendLine("Note: This build uses a controlled offline fallback responder. Connect a llama.cpp JNI backend for full GGUF token generation.")
                appendLine()
            }
            appendLine(summarizePrompt(text))
        }.trim()
        return Result.success(reply)
    }

    private fun summarizePrompt(prompt: String): String {
        val lower = prompt.lowercase()
        return when {
            lower.contains("summarize") -> "Summary (local): " + prompt.substringAfter("summarize", prompt).trim().take(500).ifBlank { "No text provided to summarize." }
            lower.contains("hello") || lower.contains("hi") || lower.contains("namaste") -> "Namaste! Main SHADOW OS hoon. Main offline commands, reminders, notes, files, aur automations me aapki madad kar sakta hoon."
            lower.contains("who are you") || lower.contains("tum kaun") -> "I am SHADOW OS, your offline personal assistant. I run locally on your device and use a controlled tool system for actions."
            lower.contains("help") || lower.contains("madad") -> "I can help with: reminders, notes/memory, app launching, file search, device status, automations, and local chat. Try: 'Remind me tomorrow 7 AM to study', 'Find file physics', 'Open settings'."
            else -> "I understood your request locally. For full generative answers, import a compatible GGUF model in Model Manager. Meanwhile I can execute supported actions via commands."
        }
    }
}
