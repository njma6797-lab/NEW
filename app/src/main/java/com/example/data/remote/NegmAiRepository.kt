package com.example.data.remote

import android.util.Log
import com.example.data.local.AppLanguage
import com.example.data.model.NewsArticle
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

sealed interface NegmAiUiState {
    data object Idle : NegmAiUiState
    data object Loading : NegmAiUiState
    data class Streaming(val text: String, val modelUsed: String) : NegmAiUiState
    data class Success(val text: String, val modelUsed: String) : NegmAiUiState
    data class Error(val message: String) : NegmAiUiState
}

class NegmAiRepository {

    companion object {
        private const val TAG = "NegmAiRepository"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }

    private fun buildSystemInstruction() = content {
        text(
            """
            You are the NEGM NEWS (نجم نيوز) Editorial Intelligence Desk.
            - Respond clearly, factually, and concisely in the user's language (Arabic by default for Arabic prompts; English for English prompts).
            - When an article context is provided, anchor every point to its verified facts, source attribution, and practical impact for readers.
            - Never invent facts, never claim to be a chatbot, and never add generic disclaimers.
            - Structure analytical answers with clean headings or concise bullet points so readers can scan quickly.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = buildSystemInstruction()
        )

    private val primaryModel: GenerativeModel by lazy {
        // gemini-4-hydrogen supports LOW/MEDIUM/HIGH (MINIMAL returns HTTP 400).
        createModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { phrase -> phrase in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel, String) -> T
    ): Pair<T, String> {
        try {
            val result = withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel, PRIMARY_MODEL) }
            return result to PRIMARY_MODEL
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI model timed out after ${PRIMARY_TIMEOUT_MS}ms; switching to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary AI model transient failure; switching to fallback", e)
        }

        val fallbackResult = withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel, FALLBACK_MODEL) }
        return fallbackResult to FALLBACK_MODEL
    }

    suspend fun streamEditorialAnswer(
        userPrompt: String,
        attachedArticle: NewsArticle? = null,
        headlineDigest: List<NewsArticle> = emptyList(),
        language: AppLanguage = AppLanguage.AR,
        onState: (NegmAiUiState) -> Unit
    ) {
        val cleanPrompt = userPrompt.trim()
        if (cleanPrompt.isBlank()) {
            onState(
                NegmAiUiState.Error(
                    if (language == AppLanguage.EN) "Enter a question or select a quick prompt first."
                    else "اكتب سؤالك أو اختر أحد الأوامر السريعة أولاً."
                )
            )
            return
        }

        onState(NegmAiUiState.Loading)

        val composedPrompt = buildString {
            if (attachedArticle != null) {
                appendLine("=== ATTACHED NEGM NEWS STORY ===")
                appendLine("Title: ${attachedArticle.title}")
                appendLine("Category: ${attachedArticle.categoryName}")
                appendLine("Source: ${attachedArticle.sourceName}")
                if (attachedArticle.summary.isNotBlank()) {
                    appendLine("Summary: ${attachedArticle.summary}")
                }
                if (attachedArticle.content.isNotBlank()) {
                    appendLine("Full Details: ${attachedArticle.content.take(4500)}")
                }
                appendLine("Link: ${attachedArticle.permanentLink()}")
                appendLine("=== END STORY ===")
                appendLine()
            } else if (headlineDigest.isNotEmpty()) {
                appendLine("=== LATEST LIVE HEADLINES ON NEGM NEWS ===")
                headlineDigest.take(8).forEachIndexed { idx, item ->
                    appendLine("${idx + 1}. [${item.categoryName}] ${item.title} (${item.sourceName})")
                }
                appendLine("=== END HEADLINES ===")
                appendLine()
            }
            append("Reader Request: ")
            append(cleanPrompt)
        }

        try {
            val (finalText, usedModel) = runWithFallback { model, modelLabel ->
                val buffer = StringBuilder()
                model.generateContentStream(composedPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onState(NegmAiUiState.Streaming(buffer.toString(), modelLabel))
                    }
                }
                buffer.toString()
            }
            if (finalText.isNotBlank()) {
                onState(NegmAiUiState.Success(finalText.trim(), usedModel))
            } else {
                onState(
                    NegmAiUiState.Error(
                        if (language == AppLanguage.EN) "No response returned. Please retry."
                        else "لم يصل نص من المساعد؛ يُرجى المحاولة مجدداً."
                    )
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI assistant request timed out after fallback", e)
            onState(
                NegmAiUiState.Error(
                    if (language == AppLanguage.EN) "Request timed out. Check connection and try again."
                    else "انتهت مهلة الاتصال بمساعد نجم نيوز. تأكد من الإنترنت وأعد المحاولة."
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI assistant error", e)
            onState(
                NegmAiUiState.Error(
                    e.localizedMessage ?: if (language == AppLanguage.EN) {
                        "Unable to complete AI analysis right now."
                    } else {
                        "تعذّر إتمام التحليل الذكي حالياً."
                    }
                )
            )
        }
    }
}
