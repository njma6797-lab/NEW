package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import com.example.data.model.NewsArticle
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

    fun copyArticleLink(context: Context, article: NewsArticle) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = ClipData.newPlainText("NEGM NEWS Link", article.permanentLink())
        clipboard?.setPrimaryClip(clip)
    }
}
