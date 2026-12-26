package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.local.AppLanguage
import com.example.data.model.ArticleStatus
import com.example.data.model.NewsArticle
import com.example.data.model.NewsVideoItem
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ShareHelper {

    fun buildArticleShareText(
        article: NewsArticle,
        isEnglish: Boolean = article.languageCode == "en"
    ): String {
        val link = article.permanentLink()
        val fullDescription = buildFullShareDescription(article, article.title, maxChars = 1600)
        val source = article.sourceName.ifBlank { if (isEnglish) "NEGM NEWS" else "نجم نيوز" }
        return buildString {
            appendLine("📰 ${article.title.trim()}")
            if (fullDescription.isNotBlank() && fullDescription != article.title.trim()) {
                appendLine()
                appendLine(fullDescription)
            }
            appendLine()
            if (isEnglish) {
                appendLine("Source: $source • Verified Journalist: $VERIFIED_JOURNALIST_NAME ✓")
                appendLine("Read the full story on NEGM NEWS:")
            } else {
                appendLine("المصدر: $source • الصحفي الموثق: $VERIFIED_JOURNALIST_NAME ✓")
                appendLine("اقرأ الخبر والتفاصيل كاملة عبر نجم نيوز (NEGM NEWS):")
            }
            append(link)
        }
    }

    fun shareArticleLink(
        context: Context,
        article: NewsArticle,
        isEnglish: Boolean = article.languageCode == "en",
        launchChooser: Boolean = true
    ): Intent {
        val shareText = buildArticleShareText(article, isEnglish)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, article.title)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        if (launchChooser) {
            val chooser = Intent.createChooser(
                shareIntent,
                if (isEnglish) "Share Story via NEGM NEWS" else "مشاركة رابط الخبر والشرح عبر نجم نيوز"
            )
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }
        return shareIntent
    }

    fun buildWhatsAppShareUrl(text: String): String =
        "https://wa.me/?text=${Uri.encode(text)}"

    fun shareArticleToWhatsApp(
        context: Context,
        article: NewsArticle,
        isEnglish: Boolean = article.languageCode == "en",
        launchChooser: Boolean = true
    ): Intent {
        val link = article.permanentLink()
        val prefix = if (article.breaking) (if (isEnglish) "🔴 BREAKING | " else "🔴 عاجل | ") else ""
        val shareText = "$link\n$prefix${article.title.trim()}"
        val pm = context.packageManager
        val whatsAppPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in whatsAppPackages) {
            val targeted = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, article.title)
                putExtra(Intent.EXTRA_TEXT, shareText)
                setPackage(pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (pm.resolveActivity(targeted, PackageManager.MATCH_DEFAULT_ONLY) != null) {
                if (launchChooser) {
                    val launched = runCatching {
                        context.startActivity(targeted)
                        true
                    }.getOrDefault(false)
                    if (launched) return targeted
                } else {
                    return targeted
                }
            }
        }
        val webFallback = Intent(Intent.ACTION_VIEW, Uri.parse(buildWhatsAppShareUrl(shareText))).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (launchChooser) {
            val openedWeb = runCatching {
                context.startActivity(webFallback)
                true
            }.getOrDefault(false)
            if (!openedWeb) {
                val generic = Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    },
                    if (isEnglish) "Share via WhatsApp" else "مشاركة عبر واتساب"
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                runCatching { context.startActivity(generic) }
            }
        }
        return webFallback
    }

    fun openDownloadUrl(context: Context, url: String): Boolean {
        val clean = url.trim()
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun shareArticleWithWatermarkedImage(
        context: Context,
        article: NewsArticle,
        scope: CoroutineScope,
        onPrepared: () -> Unit = {}
    ) {
        scope.launch {
            val shareText = buildArticleShareText(article, article.languageCode == "en")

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

    fun buildSiteShareText(isEnglish: Boolean): String {
        return if (isEnglish) {
            """
            📡 NEGM NEWS | نجم نيوز
            24/7 Live Breaking News, Exclusive Video Reels & Verified Reports

            Follow live Arabic and global coverage, broadcast alerts, and verified journalism anytime:
            https://negmnews.web.app/
            📲 Official Page: https://www.facebook.com/N3gmNews
            """.trimIndent()
        } else {
            """
            📡 NEGM NEWS | نجم نيوز — بوابة الأخبار العربية والعالمية
            تغطية إخبارية حية على مدار 24 ساعة • بث مباشر • ريلز • تقارير موثقة

            تابع أحدث الأخبار العاجلة لحظة بلحظة عبر الموقع الرسمي وتطبيق الأندرويد:
            https://negmnews.web.app/
            📲 صفحة فيسبوك الرسمية: https://www.facebook.com/N3gmNews
            """.trimIndent()
        }
    }

    suspend fun prepareSiteBrandPosterUri(context: Context): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val w = 1200
            val h = 630
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(Color.rgb(8, 12, 20), Color.rgb(16, 26, 48), Color.rgb(10, 12, 16)),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

            val crimsonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(200, 16, 46) }
            val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(198, 147, 58) }
            canvas.drawRect(0f, 0f, w.toFloat(), 14f, crimsonPaint)
            canvas.drawRect(0f, h - 14f, w.toFloat(), h.toFloat(), goldPaint)

            val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.img_negm_official_logo)
            if (logoBitmap != null) {
                val logoSize = 270f
                val logoLeft = w - logoSize - 76f
                val logoTop = (h - logoSize) / 2f
                val logoRect = RectF(logoLeft, logoTop, logoLeft + logoSize, logoTop + logoSize)
                canvas.save()
                val path = Path().apply { addRoundRect(logoRect, 24f, 24f, Path.Direction.CW) }
                canvas.clipPath(path)
                canvas.drawBitmap(logoBitmap, null, logoRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                canvas.restore()

                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 4f
                    color = Color.rgb(198, 147, 58)
                }
                canvas.drawRoundRect(logoRect, 24f, 24f, borderPaint)
                logoBitmap.recycle()
            }

            val badgeRect = RectF(72f, 118f, 368f, 168f)
            canvas.drawRoundRect(badgeRect, 12f, 12f, crimsonPaint)
            val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 24f
                typeface = Typeface.DEFAULT_BOLD
            }
            canvas.drawText("24/7 LIVE BREAKING", 94f, 151f, badgeTextPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 72f
                typeface = Typeface.DEFAULT_BOLD
            }
            canvas.drawText("NEGM NEWS", 72f, 260f, titlePaint)

            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(229, 185, 99)
                textSize = 36f
                typeface = Typeface.DEFAULT_BOLD
            }
            canvas.drawText("نجم نيوز • بوابة الأخبار العربية والعالمية", 72f, 330f, subPaint)

            val descPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(218, 224, 236)
                textSize = 24f
            }
            canvas.drawText("Live TV 24/7  •  Reels  •  Verified Reports", 72f, 392f, descPaint)

            val urlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(96, 165, 250)
                textSize = 25f
                typeface = Typeface.DEFAULT_BOLD
            }
            canvas.drawText("https://negmnews.web.app  •  @N3gmNews", 72f, 456f, urlPaint)

            val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
            val outFile = File(sharedDir, "negm_site_brand_card.jpg")
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            bitmap.recycle()
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }.getOrNull()
    }

    fun shareSiteWithBrandPoster(
        context: Context,
        isEnglish: Boolean,
        scope: CoroutineScope,
        onPrepared: () -> Unit = {}
    ) {
        scope.launch {
            val shareText = buildSiteShareText(isEnglish)
            val posterUri = prepareSiteBrandPosterUri(context)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                if (posterUri != null) {
                    type = "image/*"
                    putExtra(Intent.EXTRA_STREAM, posterUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } else {
                    type = "text/plain"
                }
                putExtra(Intent.EXTRA_SUBJECT, "NEGM NEWS | نجم نيوز")
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            onPrepared()
            val chooser = Intent.createChooser(
                shareIntent,
                if (isEnglish) "Share NEGM NEWS" else "مشاركة موقع وتطبيق نجم نيوز"
            )
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }
    }

    fun buildVideoShareText(
        video: NewsVideoItem,
        isEnglish: Boolean = video.languageCode == "en"
    ): String {
        val fullDescription = video.resolvedDescription(isEnglish)
        val playableUrl = video.watchUrl.ifBlank { "https://www.youtube.com/watch?v=${video.videoId}" }
        return buildString {
            appendLine("🎬 ${video.title}")
            if (fullDescription.isNotBlank() && fullDescription != video.title.trim()) {
                appendLine()
                appendLine(fullDescription)
            }
            appendLine()
            if (isEnglish) {
                appendLine("📺 Source: ${video.channelName} • NEGM NEWS")
                appendLine("▶️ Watch Video:")
            } else {
                appendLine("📺 المصدر: ${video.channelName} • شبكة نجم نيوز")
                appendLine("▶️ شاهد الفيديو كاملًا:")
            }
            append(playableUrl)
        }
    }

    fun shareVideoLink(
        context: Context,
        video: NewsVideoItem,
        isEnglish: Boolean = video.languageCode == "en",
        launchChooser: Boolean = true
    ): Intent {
        val shareText = buildVideoShareText(video, isEnglish)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, video.title)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        if (launchChooser) {
            val chooser = Intent.createChooser(
                sendIntent,
                if (isEnglish) "Share Video via NEGM NEWS" else "مشاركة الفيديو عبر NEGM NEWS"
            )
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }
        return sendIntent
    }

    fun buildFullShareDescription(
        article: NewsArticle,
        headline: String = article.title,
        maxChars: Int = 1800
    ): String {
        val cleanHeadline = headline.trim()
        val cleanSummary = article.summary.trim()
        val cleanedBody = article.content
            .replace("\r\n", "\n")
            .lineSequence()
            .map { it.trim() }
            .filterNot { line ->
                line.isBlank() ||
                    line.startsWith("للاطلاع على التقرير الكامل") ||
                    line.startsWith("To read the full coverage")
            }
            .joinToString("\n\n")
            .trim()

        val combined = when {
            cleanSummary.isNotBlank() && cleanedBody.isNotBlank() -> {
                when {
                    cleanSummary == cleanHeadline -> cleanedBody
                    cleanedBody == cleanHeadline -> cleanSummary
                    cleanedBody == cleanSummary -> cleanSummary
                    cleanedBody.contains(cleanSummary.take(40)) -> cleanedBody
                    cleanSummary.contains(cleanedBody.take(40)) -> cleanSummary
                    else -> "$cleanSummary\n\n$cleanedBody"
                }
            }
            cleanedBody.isNotBlank() && cleanedBody != cleanHeadline -> cleanedBody
            cleanSummary.isNotBlank() && cleanSummary != cleanHeadline -> cleanSummary
            else -> ""
        }.trim()

        if (combined.length <= maxChars) return combined
        val cut = combined.take(maxChars)
        val lastBreak = cut.lastIndexOfAny(charArrayOf('\n', '.', '؟', '!', ' '))
        val safeEnd = if (lastBreak > maxChars * 0.65) cut.substring(0, lastBreak).trimEnd() else cut.trimEnd()
        return "$safeEnd..."
    }

    fun buildFacebookPostCaption(
        article: NewsArticle,
        headlineOverride: String = article.title,
        language: AppLanguage = AppLanguage.AR
    ): String {
        val headline = headlineOverride.trim().ifBlank { article.title }
        val fullDescription = buildFullShareDescription(article, headline, maxChars = 1800)
        val viralHashtags = buildViralHashtags(article, headline, language)
        return if (language == AppLanguage.EN) {
            buildString {
                if (article.breaking) appendLine("🔴 【 BREAKING • NEGM NEWS 】 $headline")
                else appendLine("📰 【 NEGM NEWS • EXCLUSIVE 】 $headline")
                if (fullDescription.isNotBlank() && fullDescription != headline) {
                    appendLine()
                    appendLine(fullDescription)
                }
                appendLine()
                appendLine("🎙️ $VERIFIED_JOURNALIST_NAME • ${article.sourceName.ifBlank { "NEGM NEWS" }}")
                appendLine("📲 Follow Page: facebook.com/N3gmNews")
                appendLine("🔗 Full Story: ${article.permanentLink()}")
                appendLine()
                append(viralHashtags)
            }
        } else {
            buildString {
                if (article.breaking) appendLine("🔴 【 عاجل • نجم نيوز 】 $headline")
                else appendLine("📰 【 نجم نيوز • تغطية خاصة 】 $headline")
                if (fullDescription.isNotBlank() && fullDescription != headline) {
                    appendLine()
                    appendLine(fullDescription)
                }
                appendLine()
                appendLine("🎙️ تغطية: $VERIFIED_JOURNALIST_NAME • المصدر: ${article.sourceName.ifBlank { "نجم نيوز" }}")
                appendLine("📲 تابع صفحتنا الرسمية: facebook.com/N3gmNews")
                appendLine("🔗 التفاصيل الكاملة: ${article.permanentLink()}")
                appendLine()
                append(viralHashtags)
            }
        }
    }

    fun buildViralHashtags(
        article: NewsArticle,
        headline: String = article.title,
        language: AppLanguage = AppLanguage.AR
    ): String {
        val tags = LinkedHashSet<String>()
        val cleanCategoryTag = article.categoryName
            .replace(Regex("[^\\p{L}\\p{N}_]+"), "_")
            .trim('_')
            .ifBlank { if (language == AppLanguage.EN) "BreakingNews" else "عاجل" }

        // 1. Core Brand + High-Velocity Viral Reach Hashtags
        if (language == AppLanguage.EN) {
            tags += listOf(
                "#NEGM_NEWS", "#N3gmNews", "#BreakingNews", "#TrendingNow",
                "#ViralNews", "#WorldNews", "#NewsUpdate", "#Explore", "#LiveNews",
                "#$cleanCategoryTag"
            )
        } else {
            tags += listOf(
                "#نجم_نيوز", "#NEGM_NEWS", "#N3gmNews", "#عاجل", "#خبر_عاجل",
                "#أخبار_اليوم", "#ترند", "#ترند_اليوم", "#اكسبلور", "#الآن",
                "#$cleanCategoryTag"
            )
        }

        // 2. Category-specific viral boosters
        when (article.categoryId.lowercase()) {
            "breaking" -> tags += if (language == AppLanguage.EN)
                listOf("#Breaking", "#Urgent", "#LatestNews", "#LiveUpdates")
            else
                listOf("#عاجل_الآن", "#حدث_الساعة", "#متابعات", "#اخبار_عاجلة")

            "politics" -> tags += if (language == AppLanguage.EN)
                listOf("#Politics", "#MiddleEast", "#Geopolitics", "#GlobalNews")
            else
                listOf("#سياسة", "#الشرق_الأوسط", "#أخبار_العالم", "#قرارات")

            "economy" -> tags += if (language == AppLanguage.EN)
                listOf("#Economy", "#GoldPrice", "#Markets", "#Finance")
            else
                listOf("#اقتصاد", "#سعر_الذهب", "#الدولار", "#أسواق", "#مال_وأعمال")

            "sports" -> tags += if (language == AppLanguage.EN)
                listOf("#Sports", "#Football", "#MatchDay", "#Champions")
            else
                listOf("#رياضة", "#كرة_القدم", "#الدوري", "#مباريات_اليوم", "#الكورة")

            "tech" -> tags += if (language == AppLanguage.EN)
                listOf("#Tech", "#AI", "#Innovation", "#TechNews")
            else
                listOf("#تكنولوجيا", "#الذكاء_الاصطناعي", "#تقنية", "#أخبار_التقنية")

            "local" -> tags += if (language == AppLanguage.EN)
                listOf("#LocalNews", "#Egypt", "#SaudiArabia", "#ArabWorld")
            else
                listOf("#مصر", "#السعودية", "#الإمارات", "#أخبار_محلية")

            "world" -> tags += if (language == AppLanguage.EN)
                listOf("#WorldNews", "#International", "#Global")
            else
                listOf("#أخبار_العالم", "#دولي", "#الشرق_الأوسط")

            "art" -> tags += if (language == AppLanguage.EN)
                listOf("#Entertainment", "#Cinema", "#Trending")
            else
                listOf("#فن", "#نجوم", "#سينما", "#ترند_الفن")

            "accidents" -> tags += if (language == AppLanguage.EN)
                listOf("#Alerts", "#Emergency", "#PublicSafety")
            else
                listOf("#حوادث", "#متابعة_فورية", "#الشارع")

            "food" -> tags += if (language == AppLanguage.EN)
                listOf("#Food", "#Recipes", "#Kitchen", "#Foodie")
            else
                listOf("#أكلتي", "#مطبخ", "#وصفات", "#أكلات")
        }

        // 3. Dynamic entity/keyword viral tags from headline & article tags
        val text = "$headline ${article.summary}".lowercase()
        val entityTagMap = listOf(
            "مصر" to "#مصر",
            "القاهرة" to "#القاهرة",
            "غزة" to "#غزة",
            "فلسطين" to "#فلسطين",
            "السعودية" to "#السعودية",
            "الرياض" to "#الرياض",
            "الإمارات" to "#الإمارات",
            "لبنان" to "#لبنان",
            "سوريا" to "#سوريا",
            "العراق" to "#العراق",
            "الأردن" to "#الأردن",
            "المغرب" to "#المغرب",
            "أمريكا" to "#أمريكا",
            "الذهب" to "#سعر_الذهب",
            "الدولار" to "#سعر_الدولار",
            "الأهلي" to "#الأهلي",
            "الزمالك" to "#الزمالك",
            "صلاح" to "#محمد_صلاح",
            "ذكاء اصطناعي" to "#الذكاء_الاصطناعي",
            "egypt" to "#Egypt",
            "gaza" to "#Gaza",
            "saudi" to "#SaudiArabia",
            "gold" to "#Gold",
            "bitcoin" to "#Bitcoin"
        )
        entityTagMap.forEach { (needle, tag) ->
            if (text.contains(needle)) tags += tag
        }

        article.tags.forEach { raw ->
            val sanitized = raw.replace(Regex("[^\\p{L}\\p{N}_]+"), "_").trim('_')
            if (sanitized.length >= 2) tags += "#$sanitized"
        }

        return tags.take(16).joinToString(" ")
    }

    fun sharePosterToFacebook(
        context: Context,
        posterUri: Uri?,
        caption: String,
        isVideo: Boolean = false
    ): Boolean {
        // Always copy caption to clipboard so Facebook app users can paste immediately if FB strips EXTRA_TEXT
        copyPlainText(context, "NEGM NEWS Facebook Post", caption)

        val fbPackages = listOf("com.facebook.katana", "com.facebook.lite")
        val pm = context.packageManager
        val mimeType = if (isVideo) "video/mp4" else "image/*"

        for (pkg in fbPackages) {
            val targeted = Intent(Intent.ACTION_SEND).apply {
                if (posterUri != null) {
                    type = mimeType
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

        // Fallback to system share sheet with video/image + text preloaded
        val generic = Intent(Intent.ACTION_SEND).apply {
            if (posterUri != null) {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, posterUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
            }
            putExtra(Intent.EXTRA_TEXT, caption)
        }
        val chooser = Intent.createChooser(
            generic,
            if (isVideo) "نشر الفيديو على فيسبوك" else "نشر الخبر والصورة على فيسبوك"
        )
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
        return false
    }

    fun buildTikTokPostCaption(
        article: NewsArticle,
        headlineOverride: String = article.title,
        language: AppLanguage = AppLanguage.AR
    ): String {
        val headline = headlineOverride.trim().ifBlank { article.title }
        val fullDescription = buildFullShareDescription(article, headline, maxChars = 1100)
        val baseTags = buildViralHashtags(article, headline, language)
        val extraTikTokTags = if (language == AppLanguage.EN) {
            "#TikTokNews #FYP #ForYou #Reels #ViralVideo #NewsTok"
        } else {
            "#تيك_توك #ريلز #اكسبلور #fyp #فيديو_إخباري #عاجل_الآن"
        }
        return if (language == AppLanguage.EN) {
            buildString {
                appendLine("🎬 【 NEGM NEWS • REELS / TIKTOK 】 $headline")
                if (fullDescription.isNotBlank() && fullDescription != headline) {
                    appendLine()
                    appendLine(fullDescription)
                }
                appendLine()
                appendLine("🎙️ $VERIFIED_JOURNALIST_NAME • ${article.sourceName.ifBlank { "NEGM NEWS" }}")
                appendLine("🔗 Full Story: ${article.permanentLink()}")
                appendLine()
                append("$extraTikTokTags $baseTags")
            }
        } else {
            buildString {
                appendLine("🎬 【 ريلز نجم نيوز • تيك توك 】 $headline")
                if (fullDescription.isNotBlank() && fullDescription != headline) {
                    appendLine()
                    appendLine(fullDescription)
                }
                appendLine()
                appendLine("🎙️ تغطية: $VERIFIED_JOURNALIST_NAME • ${article.sourceName.ifBlank { "نجم نيوز" }}")
                appendLine("🔗 تفاصيل الخبر: ${article.permanentLink()}")
                appendLine()
                append("$extraTikTokTags $baseTags")
            }
        }
    }

    fun sharePosterToTikTok(
        context: Context,
        posterUri: Uri?,
        caption: String,
        isVideo: Boolean = false
    ): Boolean {
        copyPlainText(context, "NEGM NEWS TikTok Post", caption)

        val tiktokPackages = listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")
        val pm = context.packageManager
        val mimeType = if (isVideo) "video/mp4" else "image/*"

        for (pkg in tiktokPackages) {
            val targeted = Intent(Intent.ACTION_SEND).apply {
                if (posterUri != null) {
                    type = mimeType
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

        val generic = Intent(Intent.ACTION_SEND).apply {
            if (posterUri != null) {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, posterUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
            }
            putExtra(Intent.EXTRA_TEXT, caption)
        }
        val chooser = Intent.createChooser(
            generic,
            if (isVideo) "نشر الفيديو MP4 على تيك توك / ريلز" else "نشر البوستر على تيك توك / ريلز"
        )
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
        return false
    }

    fun shareMediaFileToPlatform(
        context: Context,
        uri: Uri,
        mimeType: String = "video/mp4",
        caption: String = "",
        targetPackage: String? = null
    ): Boolean {
        if (caption.isNotBlank()) {
            copyPlainText(context, "NEGM NEWS Media Caption", caption)
        }
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            if (caption.isNotBlank()) putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            if (!targetPackage.isNullOrBlank()) setPackage(targetPackage)
        }
        if (!targetPackage.isNullOrBlank()) {
            val resolved = context.packageManager.resolveActivity(baseIntent, PackageManager.MATCH_DEFAULT_ONLY)
            if (resolved != null) {
                return runCatching {
                    context.startActivity(baseIntent)
                    true
                }.getOrDefault(false)
            }
        }
        val generic = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            if (caption.isNotBlank()) putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(generic, "مشاركة المقطع عبر NEGM NEWS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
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

    private fun csvEscape(value: String): String {
        val normalized = value.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
        return "\"${normalized.replace("\"", "\"\"")}\""
    }

    fun buildPublishedArticlesCsv(articles: List<NewsArticle>): String {
        val publishedOnly = articles.filter {
            it.status.equals(ArticleStatus.PUBLISHED.wireValue, ignoreCase = true) || it.status.isBlank()
        }
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ENGLISH)
        return buildString {
            append('\uFEFF') // UTF-8 BOM for clean Arabic display in Excel & Google Sheets
            appendLine("id,title,category_id,category_name,source_name,author_name,published_at,breaking,pinned,views_count,status,permanent_link,source_url,summary,content")
            publishedOnly.forEach { art ->
                val pubTime = art.effectivePublishedMs().takeIf { it > 0L }?.let { dateFmt.format(Date(it)) } ?: ""
                append(csvEscape(art.id)).append(',')
                append(csvEscape(art.title)).append(',')
                append(csvEscape(art.categoryId)).append(',')
                append(csvEscape(art.categoryName)).append(',')
                append(csvEscape(art.sourceName)).append(',')
                append(csvEscape(art.verifiedJournalistDisplay())).append(',')
                append(csvEscape(pubTime)).append(',')
                append(art.breaking).append(',')
                append(art.pinned).append(',')
                append(art.viewsCount).append(',')
                append(csvEscape(art.status.ifBlank { ArticleStatus.PUBLISHED.wireValue })).append(',')
                append(csvEscape(art.permanentLink())).append(',')
                append(csvEscape(art.sourceUrl)).append(',')
                append(csvEscape(art.summary)).append(',')
                appendLine(csvEscape(art.content))
            }
        }
    }

    fun exportPublishedArticlesToCsv(
        context: Context,
        articles: List<NewsArticle>,
        launchChooser: Boolean = true
    ): Result<File> = runCatching {
        val publishedCount = articles.count {
            it.status.equals(ArticleStatus.PUBLISHED.wireValue, ignoreCase = true) || it.status.isBlank()
        }
        require(publishedCount > 0) { "لا توجد أخبار منشورة لتصديرها حالياً." }
        val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ENGLISH).format(Date())
        val outFile = File(sharedDir, "negm_published_articles_$stamp.csv")
        outFile.writeText(buildPublishedArticlesCsv(articles), Charsets.UTF_8)

        if (launchChooser) {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "NEGM NEWS Published Articles ($publishedCount)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "حفظ أو مشاركة ملف CSV للأخبار المنشورة")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }
        outFile
    }
}
