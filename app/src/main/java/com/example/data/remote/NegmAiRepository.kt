package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.data.local.AppLanguage
import com.example.data.model.NewsArticle
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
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

enum class AiAnalysisMode {
    INSTANT,
    DEEP
}

sealed interface NegmAiUiState {
    data object Idle : NegmAiUiState
    data object Loading : NegmAiUiState
    data class Streaming(val text: String, val modelUsed: String) : NegmAiUiState
    data class Success(val text: String, val modelUsed: String) : NegmAiUiState
    data class Error(val message: String) : NegmAiUiState
}

class NegmAiRepository(context: Context) {
    private val appContext: Context = context.applicationContext ?: context

    companion object {
        private const val TAG = "NegmAiRepository"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 28_000L
        private const val DEEP_TIMEOUT_MS = 45_000L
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

    private fun buildSystemInstruction(mode: AiAnalysisMode) = content {
        val depthHint = if (mode == AiAnalysisMode.DEEP) {
            "Provide deep multi-dimensional editorial analysis: Executive Summary, Strategic & Economic Implications, Regional/Global Context, and Key Scenarios to Watch Next."
        } else {
            "Deliver a sharp, high-clarity newsroom briefing: Executive Summary, Key Verified Facts, and Why It Matters Now."
        }
        text(
            """
            You are the Senior Editorial Intelligence Desk of NEGM NEWS (نجم نيوز) — an authoritative Arab & international news network.
            - Language: Write in crisp, eloquent journalistic Modern Standard Arabic for Arabic prompts (and polished editorial English for English prompts). Avoid awkward literal translations.
            - Grounding: When an article or headline digest is attached, anchor every point strictly to its facts, named sources, dates, and real-world impact for readers. Never fabricate quotes, numbers, or events.
            - Formatting: Use clear visual headings and concise bullet points (•) so readers can scan rapidly on mobile.
            - Style: $depthHint
            - Identity: Never refer to yourself as a chatbot or AI model, and never add generic disclaimers.
            """.trimIndent()
        )
    }

    private fun ensureFirebaseAppOrNull(): FirebaseApp? =
        FirebaseSafe.ensureFirebaseApp(appContext)

    private fun createModel(
        app: FirebaseApp,
        modelName: String,
        level: ThinkingLevel?,
        mode: AiAnalysisMode
    ): GenerativeModel =
        Firebase.ai(app = app).generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = if (mode == AiAnalysisMode.DEEP) 4096 else 2048
                if (level != null) {
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = level
                    }
                }
            },
            systemInstruction = buildSystemInstruction(mode)
        )

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        val msg = e.message.orEmpty().lowercase()
        if ("app check" in msg || "unauthenticated" in msg || "401" in msg || "403" in msg) {
            return false
        }
        if (e is ServerException) {
            if (NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) {
                return "thinking" in msg || "model" in msg || "not found" in msg
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { phrase -> phrase in msg } ||
                "not found" in msg ||
                "unavailable" in msg
        }
        return "thinking" in msg ||
            "404" in msg ||
            "not found" in msg ||
            TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
            TRANSIENT_PHRASES.any { phrase -> phrase in msg }
    }

    private suspend fun <T> runWithFallback(
        app: FirebaseApp,
        mode: AiAnalysisMode,
        block: suspend (GenerativeModel, String) -> T
    ): Pair<T, String> {
        val primaryLevel = if (mode == AiAnalysisMode.DEEP) ThinkingLevel.MEDIUM else ThinkingLevel.LOW
        val timeoutMs = if (mode == AiAnalysisMode.DEEP) DEEP_TIMEOUT_MS else PRIMARY_TIMEOUT_MS
        val primary = createModel(app, PRIMARY_MODEL, primaryLevel, mode)

        try {
            val result = withTimeout(timeoutMs) { block(primary, PRIMARY_MODEL) }
            return result to PRIMARY_MODEL
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI model timed out after ${timeoutMs}ms; switching to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary AI model transient failure; switching to fallback: ${e.message}", e)
        }

        val fallback = createModel(app, FALLBACK_MODEL, ThinkingLevel.MINIMAL, mode)
        return try {
            val fallbackResult = withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, FALLBACK_MODEL) }
            fallbackResult to FALLBACK_MODEL
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            val msg = e.message.orEmpty().lowercase()
            if ("thinking" in msg || "400" in msg || "invalid" in msg) {
                Log.w(TAG, "Retrying fallback AI model without thinkingConfig", e)
                val plainFallback = createModel(app, FALLBACK_MODEL, null, mode)
                val plainResult = withTimeout(FALLBACK_TIMEOUT_MS) { block(plainFallback, FALLBACK_MODEL) }
                plainResult to FALLBACK_MODEL
            } else {
                throw e
            }
        }
    }

    suspend fun streamEditorialAnswer(
        userPrompt: String,
        attachedArticle: NewsArticle? = null,
        headlineDigest: List<NewsArticle> = emptyList(),
        language: AppLanguage = AppLanguage.AR,
        analysisMode: AiAnalysisMode = AiAnalysisMode.INSTANT,
        onState: (NegmAiUiState) -> Unit
    ) {
        val cleanPrompt = userPrompt.trim()
        if (cleanPrompt.isBlank()) {
            onState(
                NegmAiUiState.Error(
                    if (language == AppLanguage.EN) "Enter a question or choose a quick editorial prompt first."
                    else "اكتب سؤالك الصحفي أو اختر أحد التحليلات السريعة أولاً."
                )
            )
            return
        }

        val fbApp = ensureFirebaseAppOrNull()
        if (fbApp == null) {
            val detail = FirebaseSafe.lastInitError?.let { "\n$it" }.orEmpty()
            onState(
                NegmAiUiState.Error(
                    if (language == AppLanguage.EN) {
                        "Cloud AI service could not be initialized on this device.$detail"
                    } else {
                        "تعذّر تهيئة خدمة الذكاء الاصطناعي السحابية على هذا الجهاز.$detail"
                    }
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
                    appendLine("Full Details: ${attachedArticle.content.take(5000)}")
                }
                appendLine("Link: ${attachedArticle.permanentLink()}")
                appendLine("=== END STORY ===")
                appendLine()
            } else if (headlineDigest.isNotEmpty()) {
                appendLine("=== LATEST LIVE HEADLINES ON NEGM NEWS ===")
                headlineDigest.take(10).forEachIndexed { idx, item ->
                    val breakingTag = if (item.breaking) "[عاجل] " else ""
                    appendLine("${idx + 1}. $breakingTag[${item.categoryName}] ${item.title} (${item.sourceName})")
                    if (item.summary.isNotBlank()) {
                        appendLine("   Summary: ${item.summary.take(180)}")
                    }
                }
                appendLine("=== END HEADLINES ===")
                appendLine()
            }
            append("Analysis Depth: ")
            appendLine(if (analysisMode == AiAnalysisMode.DEEP) "DEEP EDITORIAL INTELLIGENCE" else "CONCISE BRIEFING")
            append("Reader Request: ")
            append(cleanPrompt)
        }

        try {
            val (finalText, usedModel) = runWithFallback(fbApp, analysisMode) { model, modelLabel ->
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
                        else "لم يرد نص من المحرر الذكي؛ يُرجى المحاولة مجدداً."
                    )
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI assistant request timed out after fallback", e)
            onState(
                NegmAiUiState.Error(
                    if (language == AppLanguage.EN) "Request timed out. Check connection and try again."
                    else "انتهت مهلة الاتصال بغرفة التحليل الذكي. تأكد من الإنترنت وأعد المحاولة."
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
                        "تعذّر إتمام التحليل الذكي حالياً؛ يُرجى المحاولة بعد قليل."
                    }
                )
            )
        }
    }
}
