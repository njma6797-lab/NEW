package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

/**
 * Generates real PNG share cards with the NEGM NEWS masthead logo (#FFFFFF/#111111/#B3121F)
 * for quotes (#69) and full article previews with photo (#70).
 */
object NegmCardImageGenerator {

    private val client = OkHttpClient()

    suspend fun shareQuoteCard(
        context: Context,
        quote: String,
        sourceLine: String,
        articleTitle: String
    ): Boolean = withContext(Dispatchers.IO) {
        val file = runCatching {
            val w = 1080
            val h = 1080
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(Color.parseColor("#111111"))

            // Top crimson accent bar
            val redPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#B3121F") }
            canvas.drawRect(0f, 0f, w.toFloat(), 20f, redPaint)

            // Masthead badge
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#B3121F") }
            canvas.drawRect(72f, 92f, 420f, 174f, badgePaint)
            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 42f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("نجم نيوز | NEGM", 94f, 148f, brandPaint)

            // Opening quotation mark
            val quoteMarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B3121F")
                textSize = 180f
                typeface = Typeface.SERIF
            }
            canvas.drawText("“", 72f, 340f, quoteMarkPaint)

            // Quote body
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 48f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val layout = StaticLayout.Builder.obtain(
                quote.take(360), 0, quote.take(360).length, bodyPaint, w - 160
            ).setAlignment(Layout.Alignment.ALIGN_CENTER).setLineSpacing(12f, 1.25f).build()
            canvas.save()
            canvas.translate(80f, 360f)
            layout.draw(canvas)
            canvas.restore()

            // Divider & source footer
            val rulePaint = Paint().apply { color = Color.parseColor("#333333"); strokeWidth = 2f }
            canvas.drawLine(80f, h - 220f, w - 80f, h - 220f, rulePaint)

            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CCCCCC")
                textSize = 30f
            }
            canvas.drawText(sourceLine.take(64), 80f, h - 155f, metaPaint)
            val titleMetaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#888888")
                textSize = 24f
            }
            canvas.drawText(articleTitle.take(72), 80f, h - 105f, titleMetaPaint)

            saveBitmap(context, bmp, "negm_quote_${System.currentTimeMillis()}.png")
        }.getOrNull() ?: return@withContext false

        shareImageFile(context, file, quote)
        true
    }

    suspend fun shareArticleCard(
        context: Context,
        title: String,
        categoryName: String,
        sourceName: String,
        imageUrl: String,
        articleLink: String
    ): Boolean = withContext(Dispatchers.IO) {
        val heroBmp = if (imageUrl.startsWith("http")) {
            runCatching {
                val req = Request.Builder().url(imageUrl).build()
                client.newCall(req).execute().use { r ->
                    if (r.isSuccessful) r.body?.bytes()?.let { BitmapFactory.decodeByteArray(it, 0, it.size) } else null
                }
            }.getOrNull()
        } else null

        val file = runCatching {
            val w = 1080
            val h = 1350
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(Color.WHITE)

            // Masthead bar
            val darkPaint = Paint().apply { color = Color.parseColor("#111111") }
            val redPaint = Paint().apply { color = Color.parseColor("#B3121F") }
            canvas.drawRect(0f, 0f, w.toFloat(), 110f, darkPaint)
            canvas.drawRect(0f, 110f, w.toFloat(), 120f, redPaint)

            val mastPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 46f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("نجم نيوز • NEGM NEWS", 60f, 72f, mastPaint)

            // Article image
            val imgRect = RectF(0f, 120f, w.toFloat(), 740f)
            if (heroBmp != null) {
                val src = Rect(0, 0, heroBmp.width, heroBmp.height)
                canvas.drawBitmap(heroBmp, src, imgRect, Paint(Paint.FILTER_BITMAP_FLAG))
            } else {
                canvas.drawRect(imgRect, Paint().apply { color = Color.parseColor("#EEEEEE") })
            }

            // Category tag
            val catPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#B3121F") }
            canvas.drawRect(60f, 785f, 340f, 845f, catPaint)
            val catTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 28f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(categoryName.take(18), 84f, 825f, catTextPaint)

            // Headline
            val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111111")
                textSize = 52f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val layout = StaticLayout.Builder.obtain(
                title.take(180), 0, title.take(180).length, headPaint, w - 120
            ).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(10f, 1.18f).build()
            canvas.save()
            canvas.translate(60f, 880f)
            layout.draw(canvas)
            canvas.restore()

            // Footer
            canvas.drawLine(60f, h - 120f, w - 60f, h - 120f, Paint().apply { color = Color.parseColor("#E5E5E5"); strokeWidth = 2f })
            val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#555555")
                textSize = 28f
            }
            canvas.drawText("$sourceName  •  negmnews.duckdns.org", 60f, h - 65f, footPaint)

            saveBitmap(context, bmp, "negm_card_${System.currentTimeMillis()}.png")
        }.getOrNull() ?: return@withContext false

        shareImageFile(context, file, "$title\n$articleLink")
        true
    }

    private fun saveBitmap(context: Context, bmp: Bitmap, name: String): File {
        val dir = File(context.cacheDir, "share_cards").apply { mkdirs() }
        val file = File(dir, name)
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 92, it) }
        bmp.recycle()
        return file
    }

    private fun shareImageFile(context: Context, file: File, text: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة عبر نجم نيوز").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
