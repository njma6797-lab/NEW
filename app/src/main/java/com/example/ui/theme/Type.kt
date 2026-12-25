package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// All Arabic families use full-glyph static Regular (400) + Bold (700) TTF files bundled in res/font/
val AlexandriaFontFamily = FontFamily(
    Font(R.font.alexandria, FontWeight.Normal),
    Font(R.font.alexandria, FontWeight.Medium),
    Font(R.font.alexandria_bold, FontWeight.SemiBold),
    Font(R.font.alexandria_bold, FontWeight.Bold),
    Font(R.font.alexandria_bold, FontWeight.ExtraBold)
)

val IbmPlexArabicFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold)
)

val PlayfairDisplayFontFamily = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.Medium),
    Font(R.font.playfair_display_bold, FontWeight.SemiBold),
    Font(R.font.playfair_display_bold, FontWeight.Bold),
    Font(R.font.playfair_display_bold, FontWeight.ExtraBold)
)

val InterFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter_bold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

val CairoFontFamily = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo_bold, FontWeight.SemiBold),
    Font(R.font.cairo_bold, FontWeight.Bold),
    Font(R.font.cairo_bold, FontWeight.ExtraBold)
)

val TajawalFontFamily = FontFamily(
    Font(R.font.tajawal, FontWeight.Normal),
    Font(R.font.tajawal, FontWeight.Medium),
    Font(R.font.tajawal_bold, FontWeight.SemiBold),
    Font(R.font.tajawal_bold, FontWeight.Bold)
)

val ReadexProFontFamily = FontFamily(
    Font(R.font.readex_pro, FontWeight.Normal),
    Font(R.font.readex_pro, FontWeight.Medium),
    Font(R.font.readex_pro_bold, FontWeight.SemiBold),
    Font(R.font.readex_pro_bold, FontWeight.Bold)
)

val ElMessiriFontFamily = FontFamily(
    Font(R.font.el_messiri, FontWeight.Normal),
    Font(R.font.el_messiri, FontWeight.Medium),
    Font(R.font.el_messiri_bold, FontWeight.SemiBold),
    Font(R.font.el_messiri_bold, FontWeight.Bold)
)

val MerriweatherFontFamily = FontFamily(
    Font(R.font.merriweather, FontWeight.Normal),
    Font(R.font.merriweather, FontWeight.Medium),
    Font(R.font.merriweather_bold, FontWeight.SemiBold),
    Font(R.font.merriweather_bold, FontWeight.Bold)
)

val SourceSerifFontFamily = FontFamily(
    Font(R.font.source_serif_4, FontWeight.Normal),
    Font(R.font.source_serif_4, FontWeight.Medium),
    Font(R.font.source_serif_4_bold, FontWeight.SemiBold),
    Font(R.font.source_serif_4_bold, FontWeight.Bold)
)

val RuqahFontFamily = FontFamily(
    Font(R.font.aref_ruqaa, FontWeight.Normal),
    Font(R.font.aref_ruqaa, FontWeight.Medium),
    Font(R.font.aref_ruqaa_bold, FontWeight.SemiBold),
    Font(R.font.aref_ruqaa_bold, FontWeight.Bold)
)

val NaskhFontFamily = FontFamily(
    Font(R.font.noto_naskh_arabic, FontWeight.Normal),
    Font(R.font.noto_naskh_arabic, FontWeight.Medium),
    Font(R.font.noto_naskh_arabic_bold, FontWeight.SemiBold),
    Font(R.font.noto_naskh_arabic_bold, FontWeight.Bold)
)

val AmiriFontFamily = FontFamily(
    Font(R.font.amiri, FontWeight.Normal),
    Font(R.font.amiri, FontWeight.Medium),
    Font(R.font.amiri_bold, FontWeight.SemiBold),
    Font(R.font.amiri_bold, FontWeight.Bold)
)

val ReemKufiFontFamily = FontFamily(
    Font(R.font.reem_kufi, FontWeight.Normal),
    Font(R.font.reem_kufi, FontWeight.Medium),
    Font(R.font.reem_kufi_bold, FontWeight.SemiBold),
    Font(R.font.reem_kufi_bold, FontWeight.Bold)
)

val NotoKufiFontFamily = FontFamily(
    Font(R.font.noto_kufi_arabic, FontWeight.Normal),
    Font(R.font.noto_kufi_arabic, FontWeight.Medium),
    Font(R.font.noto_kufi_arabic_bold, FontWeight.SemiBold),
    Font(R.font.noto_kufi_arabic_bold, FontWeight.Bold)
)

val AlmaraiFontFamily = FontFamily(
    Font(R.font.almarai, FontWeight.Normal),
    Font(R.font.almarai, FontWeight.Medium),
    Font(R.font.almarai_bold, FontWeight.SemiBold),
    Font(R.font.almarai_bold, FontWeight.Bold)
)

val IphoneSfFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Medium),
    Font(R.font.readex_pro_bold, FontWeight.SemiBold),
    Font(R.font.readex_pro_bold, FontWeight.Bold),
    Font(R.font.readex_pro_bold, FontWeight.ExtraBold)
)

enum class ArabicFontOption(
    val arabicName: String,
    val description: String,
    val samplePhrase: String,
    val fontFamily: FontFamily,
    val rawResId: Int,
    val opticalScale: Float,
    val lineHeightRatio: Float,
    val isEnglishFont: Boolean = false
) {
    ALEXANDRIA(
        arabicName = "Alexandria",
        description = "عصري هندسي بارز للعناوين العربية",
        samplePhrase = "الخبر الرئيسي بصوت واضح ومباشر",
        fontFamily = AlexandriaFontFamily,
        rawResId = R.font.alexandria,
        opticalScale = 1.00f,
        lineHeightRatio = 1.00f
    ),
    CAIRO(
        arabicName = "Cairo",
        description = "إخباري حديث واضح",
        samplePhrase = "الخبر كما يجب أن يُقرأ",
        fontFamily = CairoFontFamily,
        rawResId = R.font.cairo,
        opticalScale = 1.00f,
        lineHeightRatio = 1.00f
    ),
    TAJAWAL(
        arabicName = "Tajawal",
        description = "مرن ومريح للقراءة الطويلة",
        samplePhrase = "سلاسة فائقة في القراءة",
        fontFamily = TajawalFontFamily,
        rawResId = R.font.tajawal,
        opticalScale = 1.02f,
        lineHeightRatio = 1.00f
    ),
    ALMARAI(
        arabicName = "Almarai",
        description = "نظيف وعالي التباين",
        samplePhrase = "تباين عالٍ ومباشر",
        fontFamily = AlmaraiFontFamily,
        rawResId = R.font.almarai,
        opticalScale = 0.98f,
        lineHeightRatio = 1.00f
    ),
    IBM_PLEX_ARABIC(
        arabicName = "IBM Plex Sans Arabic",
        description = "مريح لقراءة نصوص الأخبار",
        samplePhrase = "وضوح فائق للقراءة الطويلة اليومية",
        fontFamily = IbmPlexArabicFontFamily,
        rawResId = R.font.ibm_plex_sans_arabic,
        opticalScale = 1.00f,
        lineHeightRatio = 1.02f
    ),
    READEX_PRO(
        arabicName = "Readex Pro",
        description = "مقروئية عالمية عصرية",
        samplePhrase = "تغطية صحفية متكاملة على مدار الساعة",
        fontFamily = ReadexProFontFamily,
        rawResId = R.font.readex_pro,
        opticalScale = 0.98f,
        lineHeightRatio = 1.00f
    ),
    EL_MESSIRI(
        arabicName = "El Messiri",
        description = "طابع صحفي أنيق للعناوين والمقالات",
        samplePhrase = "رأي وتحليل بقلم نخبة الكتّاب",
        fontFamily = ElMessiriFontFamily,
        rawResId = R.font.el_messiri,
        opticalScale = 1.04f,
        lineHeightRatio = 1.04f
    ),
    AMIRI(
        arabicName = "Amiri",
        description = "تراثي كلاسيكي فاخر",
        samplePhrase = "رصانة الكلمة وأصالة الخط",
        fontFamily = AmiriFontFamily,
        rawResId = R.font.amiri,
        opticalScale = 1.06f,
        lineHeightRatio = 1.06f
    ),
    NASKH(
        arabicName = "Noto Naskh Arabic",
        description = "النسخ الإخباري الأصيل",
        samplePhrase = "تغطية صحفية موثوقة",
        fontFamily = NaskhFontFamily,
        rawResId = R.font.noto_naskh_arabic,
        opticalScale = 1.02f,
        lineHeightRatio = 1.04f
    ),
    INTER(
        arabicName = "Inter",
        description = "Clean high-legibility English news body",
        samplePhrase = "Verified journalism, updated every minute.",
        fontFamily = InterFontFamily,
        rawResId = R.font.inter,
        opticalScale = 0.98f,
        lineHeightRatio = 1.00f,
        isEnglishFont = true
    ),
    PLAYFAIR_DISPLAY(
        arabicName = "Playfair Display",
        description = "Authoritative international English headline serif",
        samplePhrase = "Breaking World Dispatches",
        fontFamily = PlayfairDisplayFontFamily,
        rawResId = R.font.playfair_display,
        opticalScale = 1.02f,
        lineHeightRatio = 1.00f,
        isEnglishFont = true
    ),
    MERRIWEATHER(
        arabicName = "Merriweather",
        description = "Traditional newspaper English serif",
        samplePhrase = "Trusted reporting from around the globe.",
        fontFamily = MerriweatherFontFamily,
        rawResId = R.font.merriweather,
        opticalScale = 0.96f,
        lineHeightRatio = 1.04f,
        isEnglishFont = true
    ),
    SOURCE_SERIF(
        arabicName = "Source Serif 4",
        description = "Editorial long-form English serif",
        samplePhrase = "In-depth analysis and investigative features.",
        fontFamily = SourceSerifFontFamily,
        rawResId = R.font.source_serif_4,
        opticalScale = 1.00f,
        lineHeightRatio = 1.02f,
        isEnglishFont = true
    ),
    IPHONE_SF(
        arabicName = "خط الآيفون",
        description = "تصميم iOS ناعم وعصري",
        samplePhrase = "نقاء القراءة بأسلوب آيفون",
        fontFamily = IphoneSfFontFamily,
        rawResId = R.font.ibm_plex_sans_arabic,
        opticalScale = 1.00f,
        lineHeightRatio = 1.02f
    ),
    RUQAH(
        arabicName = "خط الرقعة",
        description = "رقعة عربي أنيق للعناوين",
        samplePhrase = "نجم نيوز — الرقعة الأصيل",
        fontFamily = RuqahFontFamily,
        rawResId = R.font.aref_ruqaa,
        opticalScale = 1.10f,
        lineHeightRatio = 1.08f
    ),
    REEM_KUFI(
        arabicName = "الخط الكوفي",
        description = "كوفي معاصر وبارز",
        samplePhrase = "عنوان بارز وهوية قوية",
        fontFamily = ReemKufiFontFamily,
        rawResId = R.font.reem_kufi,
        opticalScale = 1.04f,
        lineHeightRatio = 1.04f
    ),
    NOTO_KUFI(
        arabicName = "الكوفي الهندسي",
        description = "هندسي متوازن للشاشات",
        samplePhrase = "دقة هندسية ووضوح تام",
        fontFamily = NotoKufiFontFamily,
        rawResId = R.font.noto_kufi_arabic,
        opticalScale = 0.96f,
        lineHeightRatio = 1.02f
    );

    companion object {
        fun fromName(name: String?): ArabicFontOption =
            entries.firstOrNull { it.name == name } ?: IBM_PLEX_ARABIC

        fun fromHeadlineName(name: String?): ArabicFontOption =
            entries.firstOrNull { it.name == name } ?: ALEXANDRIA

        val arabicChoices: List<ArabicFontOption>
            get() = listOf(ALEXANDRIA, CAIRO, TAJAWAL, ALMARAI, IBM_PLEX_ARABIC, READEX_PRO, EL_MESSIRI, AMIRI, NASKH)

        val englishChoices: List<ArabicFontOption>
            get() = listOf(INTER, PLAYFAIR_DISPLAY, MERRIWEATHER, SOURCE_SERIF)
    }
}

enum class FontScaleOption(val label: String, val labelEn: String, val factor: Float) {
    SMALL("صغير", "Small", 0.80f),
    MEDIUM("قياسي", "Standard", 0.90f),
    LARGE("كبير", "Large", 1.02f),
    EXTRA_LARGE("كبير جداً", "XL", 1.14f);

    companion object {
        fun fromName(name: String?): FontScaleOption =
            entries.firstOrNull { it.name == name } ?: MEDIUM
    }
}

enum class FontWeightOption(val label: String, val labelEn: String, val bodyWeight: FontWeight, val headlineWeight: FontWeight) {
    NORMAL("عادي", "Regular", FontWeight.Normal, FontWeight.Bold),
    MEDIUM("متوسط", "Medium", FontWeight.Medium, FontWeight.Bold),
    BOLD("عريض", "Bold", FontWeight.SemiBold, FontWeight.ExtraBold);

    companion object {
        fun fromName(name: String?): FontWeightOption =
            entries.firstOrNull { it.name == name } ?: NORMAL
    }
}

enum class TextAlignOption(val label: String, val labelEn: String) {
    START("يمين / بداية السطر", "Start Aligned"),
    JUSTIFY("ضبط كامل", "Justified");

    companion object {
        fun fromName(name: String?): TextAlignOption =
            entries.firstOrNull { it.name == name } ?: START
    }
}

enum class NumeralStyleOption(val label: String, val labelEn: String) {
    ARABIC_INDIC("أرقام عربية (٠١٢٣)", "Eastern Arabic (٠١٢٣)"),
    WESTERN("أرقام إنجليزية (0123)", "Western (0123)");

    companion object {
        fun fromName(name: String?): NumeralStyleOption =
            entries.firstOrNull { it.name == name } ?: WESTERN
    }
}

fun String.formatNumerals(style: NumeralStyleOption): String {
    if (style == NumeralStyleOption.WESTERN) return this
    val eastern = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return buildString(length) {
        for (ch in this@formatNumerals) {
            if (ch in '0'..'9') append(eastern[ch - '0']) else append(ch)
        }
    }
}

enum class LineSpacingOption(val label: String, val labelEn: String, val multiplier: Float) {
    COMPACT("مضغوط", "Compact", 0.94f),
    COMFORT("مريح", "Comfort", 1.00f),
    WIDE("واسع", "Wide", 1.12f);

    companion object {
        fun fromName(name: String?): LineSpacingOption =
            entries.firstOrNull { it.name == name } ?: COMFORT
    }
}

/**
 * International News Agency Typography Scale (rendered at standard MEDIUM = 0.90f):
 * - Hero headline: 28sp Bold (displaySmall)
 * - Section headers: 22sp Bold (headlineLarge)
 * - News card headlines: 18sp Bold (headlineSmall / titleLarge)
 * - Article body: 17sp, lineHeight 1.7x (28.9sp) (bodyLarge)
 * - Date & Source metadata: 13sp (bodySmall)
 */
fun negmTypography(
    scale: Float = FontScaleOption.MEDIUM.factor,
    headlineScale: Float = scale,
    fontOption: ArabicFontOption = ArabicFontOption.IBM_PLEX_ARABIC,
    headlineFontOption: ArabicFontOption = ArabicFontOption.ALEXANDRIA,
    lineSpacing: LineSpacingOption = LineSpacingOption.COMFORT,
    fontWeightOption: FontWeightOption = FontWeightOption.NORMAL
): Typography {
    val bodyFont = fontOption.fontFamily
    val headFont = headlineFontOption.fontFamily
    // Normalize so FontScaleOption.MEDIUM (0.90f) renders exact agency spec sizes
    val normBody = (scale / FontScaleOption.MEDIUM.factor) * fontOption.opticalScale
    val normHead = (headlineScale / FontScaleOption.MEDIUM.factor) * headlineFontOption.opticalScale
    val lhb = normBody * fontOption.lineHeightRatio * lineSpacing.multiplier
    val lhh = normHead * headlineFontOption.lineHeightRatio * lineSpacing.multiplier

    return Typography(
        displaySmall = TextStyle(
            fontFamily = headFont,
            fontWeight = FontWeight.Bold,
            fontSize = (28f * normHead).sp,
            lineHeight = (36f * lhh).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = headFont,
            fontWeight = FontWeight.Bold,
            fontSize = (22f * normHead).sp,
            lineHeight = (30f * lhh).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = headFont,
            fontWeight = fontWeightOption.headlineWeight,
            fontSize = (20f * normHead).sp,
            lineHeight = (28f * lhh).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = headFont,
            fontWeight = FontWeight.Bold,
            fontSize = (18f * normHead).sp,
            lineHeight = (25f * lhh).sp
        ),
        titleLarge = TextStyle(
            fontFamily = headFont,
            fontWeight = FontWeight.Bold,
            fontSize = (18f * normHead).sp,
            lineHeight = (25f * lhh).sp
        ),
        titleMedium = TextStyle(
            fontFamily = headFont,
            fontWeight = FontWeight.Bold,
            fontSize = (16f * normHead).sp,
            lineHeight = (23f * lhh).sp
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14f * normBody).sp,
            lineHeight = (20f * lhb).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = fontWeightOption.bodyWeight,
            fontSize = (17f * normBody).sp,
            lineHeight = (28.9f * lhb).sp // exact 1.7x line-height
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = fontWeightOption.bodyWeight,
            fontSize = (15f * normBody).sp,
            lineHeight = (24f * lhb).sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = fontWeightOption.bodyWeight,
            fontSize = (13f * normBody).sp,
            lineHeight = (19f * lhb).sp
        ),
        labelLarge = TextStyle(
            fontFamily = headFont,
            fontWeight = FontWeight.Bold,
            fontSize = (14f * normBody).sp,
            lineHeight = (20f * lhb).sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (13f * normBody).sp,
            lineHeight = (18f * lhb).sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Medium,
            fontSize = (12f * normBody).sp,
            lineHeight = (16f * lhb).sp
        )
    )
}
