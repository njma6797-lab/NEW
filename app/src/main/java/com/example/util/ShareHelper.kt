package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import com.example.data.local.AppLanguage
import com.example.data.model.NewsArticle
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

object ShareHelper {

    fun shareArticleWithWatermarkedImage(
        context: Context,
        article: NewsArticle,
        scope: CoroutineScope,
        onPrepared: () -> Unit = {}
    ) {
        scope.launch {
            val link = article.permanentLink()
            val shareText = buildString {
                appendLine("📰 ${article.title}")
                if (article.summary.isNotBlank()) {
                    appendLine()
                    appendLine(article.summary)
                }
                appendLine()
                appendLine("المصدر: ${article.sourceName}")
                appendLine("اقرأ الخبر كاملًا عبر NEGM NEWS | نجم نيوز:")
                append(link)
            }

            val watermarkedUri = ImageWatermarkProcessor.prepareShareableWatermarkedImage(
                context = context,
                imageUrl = article.imageUrl.ifBlank { article.originalImageUrl },
                articleId = article.id
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                if (watermarkedUri != null) {
                    type = "image/*"
                    putExtra(Intent.EXTRA_STREAM, watermarkedUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } else {
                    type = "text/plain"
                }
                putExtra(Intent.EXTRA_SUBJECT, article.title)
                putExtra(Intent.EXTRA_TEXT, shareText)
            }

            onPrepared()
            val chooser = Intent.createChooser(shareIntent, "مشاركة الخبر عبر NEGM NEWS")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }
    }

    fun buildFacebookPostCaption(
        article: NewsArticle,
        headlineOverride: String = article.title,
        language: AppLanguage = AppLanguage.AR
    ): String {
        val headline = headlineOverride.trim().ifBlank { article.title }
        val cleanCategoryTag = article.categoryName
            .replace(Regex("[^\\p{L}\\p{N}_]+"), "_")
            .trim('_')
            .ifBlank { "عاجل" }
        val summaryLine = article.summary.trim().take(240)
        return if (language == AppLanguage.EN) {
            buildString {
                if (article.breaking) appendLine("🔴 BREAKING | $headline")
                else appendLine("📰 $headline")
                if (summaryLine.isNotBlank()) {
                    appendLine()
                    appendLine(summaryLine)
                }
                appendLine()
                appendLine("🎙️ Coverage: $VERIFIED_JOURNALIST_NAME • ${article.sourceName.ifBlank { "NEGM NEWS" }}")
                appendLine("🔗 Read full story on NEGM NEWS:")
                appendLine(article.permanentLink())
                append("#NEGM_NEWS #BreakingNews #$cleanCategoryTag")
            }
        } else {
            buildString {
                if (article.breaking) appendLine("🔴 عاجل | $headline")
                else appendLine("📰 $headline")
                if (summaryLine.isNotBlank()) {
                    appendLine()
                    appendLine(summaryLine)
                }
                appendLine()
                appendLine("🎙️ تغطية: $VERIFIED_JOURNALIST_NAME • المصدر: ${article.sourceName.ifBlank { "نجم نيوز" }}")
                appendLine("🔗 التفاصيل الكاملة عبر نجم نيوز:")
                appendLine(article.permanentLink())
                append("#نجم_نيوز #NEGM_NEWS #أخبار_عاجلة #$cleanCategoryTag")
            }
        }
    }

    fun sharePosterToFacebook(
        context: Context,
        posterUri: Uri?,
        caption: String
    ): Boolean {
        // Always copy caption to clipboard so Facebook app users can paste immediately if FB strips EXTRA_TEXT
        copyPlainText(context, "NEGM NEWS Facebook Post", caption)

        val fbPackages = listOf("com.facebook.katana", "com.facebook.lite")
        val pm = context.packageManager

        for (pkg in fbPackages) {
            val targeted = Intent(Intent.ACTION_SEND).apply {
                if (posterUri != null) {
                    type = "image/*"
                    putExtra(Intent.EXTRA_STREAM, posterUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } else {
                    type = "text/plain"
                }
                putExtra(Intent.EXTRA_TEXT, caption)
                setPackage(pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val resolved = pm.resolveActivity(targeted, PackageManager.MATCH_DEFAULT_ONLY)
            if (resolved != null) {
                runCatching {
                    context.startActivity(targeted)
                    return true
                }
            }
        }

        // Fallback to system share sheet with image + text preloaded
        val generic = Intent(Intent.ACTION_SEND).apply {
            if (posterUri != null) {
                type = "image/*"
                putExtra(Intent.EXTRA_STREAM, posterUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
            }
            putExtra(Intent.EXTRA_TEXT, caption)
        }
        val chooser = Intent.createChooser(generic, "نشر الخبر والصورة على فيسبوك")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
        return false
    }

    fun copyPlainText(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard?.setPrimaryClip(clip)
    }

    fun copyArticleLink(context: Context, article: NewsArticle) {
        copyPlainText(context, "NEGM NEWS Link", article.permanentLink())
    }
}
