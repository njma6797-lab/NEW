package com.example.util

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Automated editorial helpers powered by Firebase AI Logic when available,
 * with clean deterministic extractive fallback for offline reading.
 * All outputs MUST be clearly labeled in UI ("ترجمة آلية" / "ملخص آلي").
 */
object NegmAiHelper {

    data class TranslationResult(
        val title: String,
        val summary: String,
        val content: String,
        val isMachineTranslated: Boolean = true,
        val usedCloudAi: Boolean = false
    )

    suspend fun summarizeIn3Points(title: String, summary: String, content: String, isEn: Boolean): Pair<List<String>, Boolean> =
        withContext(Dispatchers.IO) {
            val prompt = if (isEn) {
                "Summarize the following news article in EXACTLY 3 concise bullet points in English. Output only the 3 bullets, one per line, no intro.\n\nTitle: $title\nSummary: $summary\nContent: ${content.take(2500)}"
            } else {
                "لخّص الخبر التالي في 3 نقاط قصيرة ودقيقة بالعربية الفصحى فقط، كل نقطة في سطر، بدون مقدمة أو رموز زائدة.\n\nالعنوان: $title\nالملخص: $summary\nالمحتوى: ${content.take(2500)}"
            }
            val aiAttempt = runCatching {
                val model = Firebase.ai.generativeModel("gemini-2.5-flash")
                val resp = model.generateContent(prompt).text.orEmpty()
                resp.lines()
                    .map { it.trim().trimStart('•', '-', '*', '1', '2', '3', '.', ')', ' ') }
                    .filter { it.length > 10 }
                    .take(3)
            }.getOrNull()

            if (!aiAttempt.isNullOrEmpty()) {
                return@withContext aiAttempt to true
            }
            // Deterministic extractive fallback when offline / AI Logic unreachable
            val sentences = ("$summary. $content")
                .replace("\n", ". ")
                .split(Regex("[.!؟?]+"))
                .map { it.trim() }
                .filter { it.length >= 25 }
                .distinct()
            val bullets = if (sentences.size >= 3) {
                sentences.take(3)
            } else {
                buildList {
                    if (title.isNotBlank()) add(title.trim())
                    if (summary.isNotBlank() && summary.trim() != title.trim()) add(summary.trim())
                    sentences.forEach { if (size < 3 && it !in this) add(it) }
                }.take(3)
            }
            bullets to false
        }

    suspend fun translateArticle(
        title: String,
        summary: String,
        content: String,
        targetLang: String
    ): TranslationResult? = withContext(Dispatchers.IO) {
        val targetLabel = if (targetLang == "en") "English" else "Modern Standard Arabic"
        val prompt = """
            Translate the following news article accurately into $targetLabel.
            Preserve facts, numbers, and names. Format strictly as:
            TITLE: <translated title>
            SUMMARY: <translated summary>
            CONTENT: <translated full content>

            Title: $title
            Summary: $summary
            Content: ${content.take(3500)}
        """.trimIndent()
        runCatching {
            val model = Firebase.ai.generativeModel("gemini-2.5-flash")
            val text = model.generateContent(prompt).text.orEmpty()
            val t = text.substringAfter("TITLE:", "").substringBefore("SUMMARY:").trim()
            val s = text.substringAfter("SUMMARY:", "").substringBefore("CONTENT:").trim()
            val c = text.substringAfter("CONTENT:", "").trim()
            if (t.isBlank() && c.isBlank()) null
            else TranslationResult(
                title = t.ifBlank { title },
                summary = s.ifBlank { summary },
                content = c.ifBlank { content },
                isMachineTranslated = true,
                usedCloudAi = true
            )
        }.getOrNull()
    }
}
