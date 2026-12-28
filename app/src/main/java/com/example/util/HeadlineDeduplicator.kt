package com.example.util

import com.example.data.model.NewsArticle

/**
 * Multi-signal Arabic + English headline deduplication engine shared across
 * live RSS wire ingestion, Admin Dashboard, public feed, cloud notifications,
 * and Facebook auto-publishing.
 */
object HeadlineDeduplicator {

    enum class Sensitivity(val key: String, val jaccardThreshold: Double, val diceThreshold: Double, val containmentThreshold: Double) {
        STRICT("strict", jaccardThreshold = 0.48, diceThreshold = 0.56, containmentThreshold = 0.68),
        BALANCED("balanced", jaccardThreshold = 0.58, diceThreshold = 0.66, containmentThreshold = 0.78),
        SMART("smart", jaccardThreshold = 0.68, diceThreshold = 0.74, containmentThreshold = 0.85);

        companion object {
            fun fromKey(key: String?): Sensitivity =
                entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: BALANCED
        }
    }

    data class DeduplicationResult(
        val items: List<NewsArticle>,
        val suppressedCount: Int,
        val suppressedIds: List<String>
    )

    private val DIACRITICS_REGEX = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
    private val LEAD_PREFIX_REGEX = Regex("^(?:عاجل|خبر عاجل|فيديو|شاهد|صور|خاص|تحديث|مباشر|بث مباشر|تغطية|تقرير|بالفيديو|بالصور|مؤكد|حصري|breaking|live|watch|video|exclusive|update)\\s*[:\\-|•|]+\\s*", RegexOption.IGNORE_CASE)
    private val NON_ALNUM_REGEX = Regex("[^\\p{L}\\p{N}]+")
    private val MULTI_SPACE_REGEX = Regex("\\s+")

    private val STOP_WORDS = setOf(
        "في", "من", "الي", "علي", "عن", "مع", "هذا", "هذه", "ذلك", "تلك", "التي", "الذي", "الذين",
        "بين", "بعد", "قبل", "حول", "وسط", "خلال", "نحو", "ضد", "تحت", "فوق", "دون", "غير", "كما",
        "ان", "انه", "انها", "كان", "كانت", "قد", "لم", "لن", "لا", "ما", "هل", "كيف", "لماذا",
        "اعلن", "اعلنت", "قال", "قالت", "اكد", "اكدت", "كشف", "كشفت", "يقول", "يعلن", "يؤكد",
        "نجم", "نيوز", "negm", "news",
        "the", "and", "for", "with", "from", "that", "this", "over", "into", "after", "before", "amid", "says", "said"
    )

    fun normalize(title: String?): String {
        if (title.isNullOrBlank()) return ""
        var s = title.trim().lowercase()
        s = DIACRITICS_REGEX.replace(s, "")
        // Unify common Arabic letter variants for stronger duplicate catching
        s = s.replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ٱ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace('ؤ', 'و')
            .replace('ئ', 'ي')
        // Remove editorial lead prefixes twice in case of stacked tags like "عاجل: فيديو:"
        s = LEAD_PREFIX_REGEX.replace(s, "")
        s = LEAD_PREFIX_REGEX.replace(s, "")
        s = NON_ALNUM_REGEX.replace(s, " ")
        s = MULTI_SPACE_REGEX.replace(s, " ").trim()
        return s.take(96)
    }

    fun fingerprint(title: String?): String = normalize(title).take(68)

    fun tokenize(title: String?): Set<String> {
        val norm = normalize(title)
        if (norm.isBlank()) return emptySet()
        return norm.split(" ")
            .map { tok ->
                // Strip leading Arabic "ال" so "الحكومة" and "حكومة" match reliably
                if (tok.length >= 5 && tok.startsWith("ال")) tok.substring(2) else tok
            }
            .filter { it.length >= 3 && it !in STOP_WORDS && !it.all(Char::isDigit) }
            .toSet()
    }

    private fun charTrigrams(text: String): Set<String> {
        val compact = text.replace(" ", "")
        if (compact.length < 3) return emptySet()
        val out = HashSet<String>(compact.length)
        for (i in 0..compact.length - 3) {
            out.add(compact.substring(i, i + 3))
        }
        return out
    }

    fun similarityScore(a: String?, b: String?): Double {
        val na = normalize(a)
        val nb = normalize(b)
        if (na.isBlank() || nb.isBlank()) return 0.0
        if (na == nb) return 1.0

        val minPrefix = minOf(na.length, nb.length, 26)
        if (minPrefix >= 18 && na.substring(0, minPrefix) == nb.substring(0, minPrefix)) {
            return 0.94
        }

        val ta = tokenize(na)
        val tb = tokenize(nb)
        var jaccard = 0.0
        var containment = 0.0
        if (ta.isNotEmpty() && tb.isNotEmpty()) {
            val inter = ta.count { it in tb }
            val union = ta.size + tb.size - inter
            jaccard = if (union > 0) inter.toDouble() / union.toDouble() else 0.0
            val minTokens = minOf(ta.size, tb.size)
            containment = if (minTokens >= 3) inter.toDouble() / minTokens.toDouble() else 0.0
        }

        val ga = charTrigrams(na)
        val gb = charTrigrams(nb)
        val dice = if (ga.isNotEmpty() && gb.isNotEmpty()) {
            val inter = ga.count { it in gb }
            (2.0 * inter.toDouble()) / (ga.size + gb.size).toDouble()
        } else 0.0

        return maxOf(jaccard, dice * 0.92, containment * 0.88)
    }

    fun areTitlesSimilar(
        candidateTitle: String?,
        existingTitle: String?,
        sensitivity: Sensitivity = Sensitivity.BALANCED
    ): Boolean {
        val na = normalize(candidateTitle)
        val nb = normalize(existingTitle)
        if (na.isBlank() || nb.isBlank()) return false
        if (na == nb) return true

        val minPrefix = minOf(na.length, nb.length, 24)
        if (minPrefix >= 18 && na.substring(0, minPrefix) == nb.substring(0, minPrefix)) return true

        val ta = tokenize(na)
        val tb = tokenize(nb)
        if (ta.size >= 3 && tb.size >= 3) {
            val inter = ta.count { it in tb }
            val union = ta.size + tb.size - inter
            val jaccard = if (union > 0) inter.toDouble() / union.toDouble() else 0.0
            if (jaccard >= sensitivity.jaccardThreshold) return true
            val containment = inter.toDouble() / minOf(ta.size, tb.size).toDouble()
            if (inter >= 3 && containment >= sensitivity.containmentThreshold) return true
        }

        val ga = charTrigrams(na)
        val gb = charTrigrams(nb)
        if (ga.size >= 6 && gb.size >= 6) {
            val inter = ga.count { it in gb }
            val dice = (2.0 * inter.toDouble()) / (ga.size + gb.size).toDouble()
            if (dice >= sensitivity.diceThreshold) return true
        }
        return false
    }

    fun isSimilarToAny(
        candidateTitle: String?,
        existingNormalizedOrRaw: Collection<String>,
        sensitivity: Sensitivity = Sensitivity.BALANCED
    ): Boolean {
        if (candidateTitle.isNullOrBlank() || existingNormalizedOrRaw.isEmpty()) return false
        return existingNormalizedOrRaw.any { existing ->
            existing.isNotBlank() && areTitlesSimilar(candidateTitle, existing, sensitivity)
        }
    }

    private fun qualityRank(article: NewsArticle): Long {
        var score = 0L
        if (article.imageUrl.isNotBlank() && !article.imageUrl.contains("fallback", ignoreCase = true)) score += 1000L
        if (article.imageUrl.contains("watermarked", ignoreCase = true) || article.imageUrl.contains("wm_", ignoreCase = true)) score += 200L
        if (article.breaking) score += 600L
        if (article.pinned) score += 450L
        if (article.content.length >= 400) score += 300L
        else if (article.content.length >= 160) score += 150L
        if (article.summary.length >= 60) score += 80L
        if (!article.id.startsWith("wire_")) score += 500L // Prefer owner-authored stories over wire mirrors
        return score
    }

    /**
     * Automatically collapses near-duplicate news articles while preserving the highest-quality,
     * newest, or owner-authored copy of each story.
     */
    fun deduplicateArticles(
        articles: List<NewsArticle>,
        sensitivity: Sensitivity = Sensitivity.BALANCED
    ): DeduplicationResult {
        if (articles.size <= 1) return DeduplicationResult(articles, 0, emptyList())
        val ordered = articles.sortedWith(
            compareByDescending<NewsArticle> { qualityRank(it) }
                .thenByDescending { it.effectivePublishedMs() }
        )
        val kept = mutableListOf<NewsArticle>()
        val keptTitles = mutableListOf<String>()
        val keptIds = HashSet<String>()
        val suppressedIds = mutableListOf<String>()

        for (art in ordered) {
            val isDupId = art.id.isNotBlank() && art.id in keptIds
            val isDupTitle = isSimilarToAny(art.title, keptTitles, sensitivity)
            if (isDupId || isDupTitle) {
                suppressedIds.add(art.id)
            } else {
                kept.add(art)
                if (art.id.isNotBlank()) keptIds.add(art.id)
                val norm = normalize(art.title)
                if (norm.isNotBlank()) keptTitles.add(norm)
            }
        }
        // Re-sort kept articles back to editorial chronological display order
        val displayIndex = articles.withIndex().associate { it.value.id to it.index }
        val finalKept = kept.sortedBy { displayIndex[it.id] ?: Int.MAX_VALUE }
        return DeduplicationResult(
            items = finalKept,
            suppressedCount = suppressedIds.size,
            suppressedIds = suppressedIds
        )
    }
}
