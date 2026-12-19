package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.NewsArticle

object ShortcutPinHelper {

    fun isSupported(context: Context): Boolean =
        runCatching { ShortcutManagerCompat.isRequestPinShortcutSupported(context) }
            .getOrDefault(false)

    fun pinSectionShortcut(
        context: Context,
        shortcutId: String,
        shortLabel: String,
        longLabel: String,
        deepLinkUri: String
    ): Boolean {
        return runCatching {
            if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                return@runCatching false
            }
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = Uri.parse(deepLinkUri)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val shortcut = ShortcutInfoCompat.Builder(context, "negm_sec_$shortcutId")
                .setShortLabel(shortLabel.take(22))
                .setLongLabel(longLabel.take(48))
                .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
                .setIntent(launchIntent)
                .build()
            ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
        }.getOrDefault(false)
    }

    fun pinArticleShortcut(context: Context, article: NewsArticle): Boolean {
        val safeId = article.id.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36).ifBlank { "story" }
        val shortTitle = article.title.trim().take(20).ifBlank { "NEGM NEWS" }
        val longTitle = article.title.trim().take(48).ifBlank { "NEGM NEWS" }
        return pinSectionShortcut(
            context = context,
            shortcutId = "story_$safeId",
            shortLabel = shortTitle,
            longLabel = longTitle,
            deepLinkUri = "negmnews://news/${Uri.encode(article.id)}"
        )
    }
}
