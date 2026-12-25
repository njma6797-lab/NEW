package com.example.data.local

import android.content.Context
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ReadingHistoryEntry(
    val articleId: String,
    val title: String,
    val categoryName: String,
    val imageUrl: String,
    val timestampMs: Long
)

data class UserTipSubmission(
    val id: String,
    val title: String,
    val details: String,
    val location: String,
    val contact: String,
    val status: String = "pending",
    val createdAtMs: Long = System.currentTimeMillis()
)

data class AuditLogEntry(
    val id: String,
    val actor: String,
    val action: String,
    val targetTitle: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class CrashLogEntry(
    val message: String,
    val screen: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class DeviceSessionInfo(
    val deviceId: String,
    val model: String,
    val osVersion: String,
    val lastActiveMs: Long
)

data class InAppInboxMessage(
    val id: String,
    val title: String,
    val body: String,
    val categoryId: String,
    val newsId: String,
    val read: Boolean,
    val timestampMs: Long
)

data class ArticleDraft(
    val title: String = "",
    val summary: String = "",
    val content: String = "",
    val categoryId: String = "world",
    val sourceName: String = "نجم نيوز",
    val sourceUrl: String = "",
    val titleEn: String = "",
    val summaryEn: String = "",
    val contentEn: String = "",
    val savedAtMs: Long = 0L
)

/**
 * Local JSON-backed store for reader personalization, reading history, highlights, notes,
 * reactions, polls, quiz scores, muted keywords, bookmark folders, search analytics,
 * audit logs, drafts, and PII-free crash diagnostics — preserves existing Room DB untouched.
 */
class NegmLocalExtrasStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("negm_extras_v1", Context.MODE_PRIVATE)

    // --- Reading History (#84) ---
    fun recordRead(articleId: String, title: String, categoryName: String, imageUrl: String) {
        if (articleId.isBlank() || title.isBlank()) return
        val list = getReadingHistory().filterNot { it.articleId == articleId }.toMutableList()
        list.add(0, ReadingHistoryEntry(articleId, title, categoryName, imageUrl, System.currentTimeMillis()))
        val arr = JSONArray()
        list.take(60).forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.articleId); put("title", e.title); put("cat", e.categoryName)
                put("img", e.imageUrl); put("ts", e.timestampMs)
            })
        }
        prefs.edit().putString("reading_history", arr.toString()).apply()
    }

    fun getReadingHistory(): List<ReadingHistoryEntry> = runCatching {
        val arr = JSONArray(prefs.getString("reading_history", "[]") ?: "[]")
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(ReadingHistoryEntry(o.optString("id"), o.optString("title"), o.optString("cat"), o.optString("img"), o.optLong("ts")))
            }
        }
    }.getOrDefault(emptyList())

    fun clearReadingHistory() {
        prefs.edit().remove("reading_history").apply()
    }

    // --- Search History & Top Keywords (#127, #145) ---
    fun recordSearch(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        val list = getSearchHistory().filterNot { it.equals(clean, ignoreCase = true) }.toMutableList()
        list.add(0, clean)
        prefs.edit().putString("search_history", JSONArray(list.take(25)).toString()).apply()
        val freqObj = runCatching { JSONObject(prefs.getString("search_freq", "{}") ?: "{}") }.getOrDefault(JSONObject())
        val key = clean.lowercase()
        freqObj.put(key, freqObj.optInt(key, 0) + 1)
        prefs.edit().putString("search_freq", freqObj.toString()).apply()
    }

    fun getSearchHistory(): List<String> = runCatching {
        val arr = JSONArray(prefs.getString("search_history", "[]") ?: "[]")
        List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
    }.getOrDefault(emptyList())

    fun clearSearchHistory() {
        prefs.edit().remove("search_history").apply()
    }

    fun getTopSearchKeywords(limit: Int = 12): List<Pair<String, Int>> = runCatching {
        val obj = JSONObject(prefs.getString("search_freq", "{}") ?: "{}")
        buildList {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                add(k to obj.optInt(k, 0))
            }
        }.sortedByDescending { it.second }.take(limit)
    }.getOrDefault(emptyList())

    // --- Highlights & Private Notes (#67, #68) ---
    fun addHighlight(articleId: String, excerpt: String) {
        val clean = excerpt.trim()
        if (articleId.isBlank() || clean.isBlank()) return
        val current = getHighlights(articleId).toMutableList()
        if (current.none { it == clean }) current.add(0, clean)
        prefs.edit().putString("hl_$articleId", JSONArray(current.take(20)).toString()).apply()
    }

    fun getHighlights(articleId: String): List<String> = runCatching {
        val arr = JSONArray(prefs.getString("hl_$articleId", "[]") ?: "[]")
        List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
    }.getOrDefault(emptyList())

    fun removeHighlight(articleId: String, excerpt: String) {
        val filtered = getHighlights(articleId).filterNot { it == excerpt }
        prefs.edit().putString("hl_$articleId", JSONArray(filtered).toString()).apply()
    }

    fun saveNote(articleId: String, note: String) {
        if (articleId.isBlank()) return
        prefs.edit().putString("note_$articleId", note.trim()).apply()
    }

    fun getNote(articleId: String): String = prefs.getString("note_$articleId", "") ?: ""

    // --- Article Reactions (#93) ---
    fun getReactions(articleId: String): Map<String, Int> = runCatching {
        val obj = JSONObject(prefs.getString("react_$articleId", "{}") ?: "{}")
        mapOf(
            "like" to obj.optInt("like", 0),
            "important" to obj.optInt("important", 0),
            "agree" to obj.optInt("agree", 0),
            "surprising" to obj.optInt("surprising", 0)
        )
    }.getOrDefault(mapOf("like" to 0, "important" to 0, "agree" to 0, "surprising" to 0))

    fun getUserReaction(articleId: String): String = prefs.getString("react_me_$articleId", "") ?: ""

    fun toggleReaction(articleId: String, key: String): Map<String, Int> {
        val map = getReactions(articleId).toMutableMap()
        val prev = getUserReaction(articleId)
        if (prev == key) {
            map[key] = ((map[key] ?: 1) - 1).coerceAtLeast(0)
            prefs.edit().remove("react_me_$articleId").apply()
        } else {
            if (prev.isNotBlank()) map[prev] = ((map[prev] ?: 1) - 1).coerceAtLeast(0)
            map[key] = (map[key] ?: 0) + 1
            prefs.edit().putString("react_me_$articleId", key).apply()
        }
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString("react_$articleId", obj.toString()).apply()
        return map
    }

    // --- Custom Bookmark Folders & Read Later (#82, #83) ---
    fun getBookmarkFolders(): List<String> = runCatching {
        val arr = JSONArray(prefs.getString("bm_folders", """["المفضلة","اقرأ لاحقًا","اقتصاد","تحليلات"]""") ?: "[]")
        List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }.distinct()
    }.getOrDefault(listOf("المفضلة", "اقرأ لاحقًا"))

    fun addBookmarkFolder(name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        val list = (getBookmarkFolders() + clean).distinct()
        prefs.edit().putString("bm_folders", JSONArray(list).toString()).apply()
    }

    fun getReadLaterIds(): Set<String> = prefs.getStringSet("read_later_ids", emptySet())?.toSet() ?: emptySet()

    fun toggleReadLater(articleId: String): Boolean {
        val next = getReadLaterIds().toMutableSet()
        val added = if (articleId in next) { next.remove(articleId); false } else { next.add(articleId); true }
        prefs.edit().putStringSet("read_later_ids", next).apply()
        return added
    }

    // --- Blocked Users (#92) ---
    fun getBlockedUsers(): Set<String> = prefs.getStringSet("blocked_users", emptySet())?.toSet() ?: emptySet()

    fun toggleBlockedUser(userKey: String) {
        val clean = userKey.trim()
        if (clean.isBlank()) return
        val next = getBlockedUsers().toMutableSet()
        if (!next.add(clean)) next.remove(clean)
        prefs.edit().putStringSet("blocked_users", next).apply()
    }

    // --- Poll / Topic Vote / Weekly Quiz (#94, #95, #97) ---
    fun getPollVote(pollId: String): String = prefs.getString("poll_$pollId", "") ?: ""
    fun castPollVote(pollId: String, option: String) {
        prefs.edit().putString("poll_$pollId", option).apply()
    }

    fun getQuizBestScore(): Int = prefs.getInt("quiz_best_score", 0)
    fun recordQuizScore(score: Int) {
        if (score > getQuizBestScore()) prefs.edit().putInt("quiz_best_score", score).apply()
    }

    // --- User News Tips ("ابعت خبرك") (#96) ---
    fun submitUserTip(title: String, details: String, location: String, contact: String) {
        val list = getUserTips().toMutableList()
        list.add(0, UserTipSubmission("tip_${System.currentTimeMillis()}", title.trim(), details.trim(), location.trim(), contact.trim()))
        val arr = JSONArray()
        list.take(30).forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id); put("title", t.title); put("details", t.details)
                put("loc", t.location); put("contact", t.contact); put("status", t.status); put("ts", t.createdAtMs)
            })
        }
        prefs.edit().putString("user_tips", arr.toString()).apply()
    }

    fun getUserTips(): List<UserTipSubmission> = runCatching {
        val arr = JSONArray(prefs.getString("user_tips", "[]") ?: "[]")
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(UserTipSubmission(o.optString("id"), o.optString("title"), o.optString("details"), o.optString("loc"), o.optString("contact"), o.optString("status", "pending"), o.optLong("ts")))
            }
        }
    }.getOrDefault(emptyList())

    // --- Daily Notification Cap (#104) & In-App Inbox (#105) ---
    fun canSendNotificationToday(maxPerDay: Int): Boolean {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val savedDay = prefs.getString("notif_day", "")
        val count = if (savedDay == today) prefs.getInt("notif_count", 0) else 0
        return count < maxPerDay.coerceAtLeast(1)
    }

    fun recordNotificationSent(title: String, body: String, categoryId: String, newsId: String) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val savedDay = prefs.getString("notif_day", "")
        val count = if (savedDay == today) prefs.getInt("notif_count", 0) + 1 else 1
        prefs.edit().putString("notif_day", today).putInt("notif_count", count).apply()

        val inbox = getInbox().toMutableList()
        inbox.add(0, InAppInboxMessage("in_${System.currentTimeMillis()}", title, body, categoryId, newsId, false, System.currentTimeMillis()))
        saveInbox(inbox.take(50))
    }

    fun getInbox(): List<InAppInboxMessage> = runCatching {
        val arr = JSONArray(prefs.getString("notif_inbox", "[]") ?: "[]")
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(InAppInboxMessage(o.optString("id"), o.optString("title"), o.optString("body"), o.optString("cat"), o.optString("nid"), o.optBoolean("read"), o.optLong("ts")))
            }
        }
    }.getOrDefault(emptyList())

    fun markAllInboxRead() {
        saveInbox(getInbox().map { it.copy(read = true) })
    }

    fun clearInbox() {
        prefs.edit().remove("notif_inbox").apply()
    }

    private fun saveInbox(list: List<InAppInboxMessage>) {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id); put("title", m.title); put("body", m.body)
                put("cat", m.categoryId); put("nid", m.newsId); put("read", m.read); put("ts", m.timestampMs)
            })
        }
        prefs.edit().putString("notif_inbox", arr.toString()).apply()
    }

    // --- Editorial Audit Log (#138) ---
    fun recordAudit(actor: String, action: String, targetTitle: String) {
        val list = getAuditLog().toMutableList()
        list.add(0, AuditLogEntry("au_${System.currentTimeMillis()}", actor, action, targetTitle))
        val arr = JSONArray()
        list.take(100).forEach { a ->
            arr.put(JSONObject().apply {
                put("id", a.id); put("actor", a.actor); put("action", a.action); put("target", a.targetTitle); put("ts", a.timestampMs)
            })
        }
        prefs.edit().putString("audit_log", arr.toString()).apply()
    }

    fun getAuditLog(): List<AuditLogEntry> = runCatching {
        val arr = JSONArray(prefs.getString("audit_log", "[]") ?: "[]")
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(AuditLogEntry(o.optString("id"), o.optString("actor"), o.optString("action"), o.optString("target"), o.optLong("ts")))
            }
        }
    }.getOrDefault(emptyList())

    // --- Autosave Draft (#134) ---
    fun saveDraft(draft: ArticleDraft) {
        val o = JSONObject().apply {
            put("title", draft.title); put("summary", draft.summary); put("content", draft.content)
            put("cat", draft.categoryId); put("src", draft.sourceName); put("url", draft.sourceUrl)
            put("titleEn", draft.titleEn); put("summaryEn", draft.summaryEn); put("contentEn", draft.contentEn)
            put("ts", System.currentTimeMillis())
        }
        prefs.edit().putString("editor_draft", o.toString()).apply()
    }

    fun loadDraft(): ArticleDraft? = runCatching {
        val raw = prefs.getString("editor_draft", null) ?: return null
        val o = JSONObject(raw)
        ArticleDraft(
            o.optString("title"), o.optString("summary"), o.optString("content"),
            o.optString("cat", "world"), o.optString("src", "نجم نيوز"), o.optString("url"),
            o.optString("titleEn"), o.optString("summaryEn"), o.optString("contentEn"),
            o.optLong("ts")
        )
    }.getOrNull()

    fun clearDraft() {
        prefs.edit().remove("editor_draft").apply()
    }

    // --- PII-Free Crash/Error Log (#149) ---
    fun logError(screen: String, error: Throwable) {
        val list = getCrashLogs().toMutableList()
        val safeMsg = (error.javaClass.simpleName + ": " + (error.message ?: "unknown")).take(200)
            .replace(Regex("[\\w.%+-]+@[\\w.-]+\\.[A-Za-z]{2,}"), "[redacted]")
        list.add(0, CrashLogEntry(safeMsg, screen, System.currentTimeMillis()))
        val arr = JSONArray()
        list.take(30).forEach { c ->
            arr.put(JSONObject().apply { put("msg", c.message); put("scr", c.screen); put("ts", c.timestampMs) })
        }
        prefs.edit().putString("crash_logs", arr.toString()).apply()
    }

    fun getCrashLogs(): List<CrashLogEntry> = runCatching {
        val arr = JSONArray(prefs.getString("crash_logs", "[]") ?: "[]")
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(CrashLogEntry(o.optString("msg"), o.optString("scr"), o.optLong("ts")))
            }
        }
    }.getOrDefault(emptyList())

    fun clearCrashLogs() {
        prefs.edit().remove("crash_logs").apply()
    }

    // --- Device Sessions (#121) ---
    fun registerCurrentDevice(): List<DeviceSessionInfo> {
        val id = prefs.getString("this_device_id", null) ?: "dev_${System.currentTimeMillis()}".also {
            prefs.edit().putString("this_device_id", it).apply()
        }
        val list = getDevices().filterNot { it.deviceId == id }.toMutableList()
        val model = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android Device" }
        list.add(0, DeviceSessionInfo(id, model, "Android ${Build.VERSION.RELEASE}", System.currentTimeMillis()))
        saveDevices(list.take(10))
        return list.take(10)
    }

    fun getDevices(): List<DeviceSessionInfo> = runCatching {
        val arr = JSONArray(prefs.getString("devices_list", "[]") ?: "[]")
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(DeviceSessionInfo(o.optString("id"), o.optString("model"), o.optString("os"), o.optLong("ts")))
            }
        }
    }.getOrDefault(emptyList())

    fun revokeDevice(deviceId: String) {
        saveDevices(getDevices().filterNot { it.deviceId == deviceId })
    }

    private fun saveDevices(list: List<DeviceSessionInfo>) {
        val arr = JSONArray()
        list.forEach { d ->
            arr.put(JSONObject().apply { put("id", d.deviceId); put("model", d.model); put("os", d.osVersion); put("ts", d.lastActiveMs) })
        }
        prefs.edit().putString("devices_list", arr.toString()).apply()
    }

    // --- Clear Personalization (#100) ---
    fun clearPersonalization() {
        prefs.edit()
            .remove("reading_history")
            .remove("search_history")
            .remove("search_freq")
            .remove("read_later_ids")
            .remove("notif_inbox")
            .apply()
    }

    // --- Export My Data (#122) ---
    fun exportAllAsJson(): String = JSONObject().apply {
        put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date()))
        put("readingHistoryCount", getReadingHistory().size)
        put("searchHistory", JSONArray(getSearchHistory()))
        put("readLaterIds", JSONArray(getReadLaterIds().toList()))
        put("bookmarkFolders", JSONArray(getBookmarkFolders()))
        put("blockedUsers", JSONArray(getBlockedUsers().toList()))
        put("quizBestScore", getQuizBestScore())
        put("devicesCount", getDevices().size)
    }.toString(2)
}
