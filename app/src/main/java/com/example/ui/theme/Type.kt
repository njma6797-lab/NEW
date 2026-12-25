package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val AlexandriaFontFamily = FontFamily(
    Font(R.font.alexandria, FontWeight.Normal),
    Font(R.font.alexandria, FontWeight.Medium),
    Font(R.font.alexandria, FontWeight.SemiBold),
    Font(R.font.alexandria, FontWeight.Bold),
    Font(R.font.alexandria, FontWeight.ExtraBold)
)

val IbmPlexArabicFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Bold)
)

val PlayfairDisplayFontFamily = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.Medium),
    Font(R.font.playfair_display, FontWeight.SemiBold),
    Font(R.font.playfair_display, FontWeight.Bold),
    Font(R.font.playfair_display, FontWeight.ExtraBold)
)

val InterFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val CairoFontFamily = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo, FontWeight.SemiBold),
    Font(R.font.cairo, FontWeight.Bold),
    Font(R.font.cairo, FontWeight.ExtraBold)
)

val TajawalFontFamily = FontFamily(
    Font(R.font.tajawal, FontWeight.Normal),
    Font(R.font.tajawal, FontWeight.Medium),
    Font(R.font.tajawal, FontWeight.SemiBold),
    Font(R.font.tajawal, FontWeight.Bold)
)

val ReadexProFontFamily = FontFamily(
    Font(R.font.readex_pro, FontWeight.Normal),
    Font(R.font.readex_pro, FontWeight.Medium),
    Font(R.font.readex_pro, FontWeight.SemiBold),
    Font(R.font.readex_pro, FontWeight.Bold)
)

val ElMessiriFontFamily = FontFamily(
    Font(R.font.el_messiri, FontWeight.Normal),
    Font(R.font.el_messiri, FontWeight.Medium),
    Font(R.font.el_messiri, FontWeight.SemiBold),
    Font(R.font.el_messiri, FontWeight.Bold)
)

val MerriweatherFontFamily = FontFamily(
    Font(R.font.merriweather, FontWeight.Normal),
    Font(R.font.merriweather, FontWeight.Medium),
    Font(R.font.merriweather, FontWeight.SemiBold),
    Font(R.font.merriweather, FontWeight.Bold)
)

val SourceSerifFontFamily = FontFamily(
    Font(R.font.source_serif_4, FontWeight.Normal),
    Font(R.font.source_serif_4, FontWeight.Medium),
    Font(R.font.source_serif_4, FontWeight.SemiBold),
    Font(R.font.source_serif_4, FontWeight.Bold)
)

val RuqahFontFamily = FontFamily(
    Font(R.font.aref_ruqaa, FontWeight.Normal),
    Font(R.font.aref_ruqaa, FontWeight.Medium),
    Font(R.font.aref_ruqaa, FontWeight.SemiBold),
    Font(R.font.aref_ruqaa, FontWeight.Bold)
)

val NaskhFontFamily = FontFamily(
    Font(R.font.noto_naskh_arabic, FontWeight.Normal),
    Font(R.font.noto_naskh_arabic, FontWeight.Medium),
    Font(R.font.noto_naskh_arabic, FontWeight.SemiBold),
    Font(R.font.noto_naskh_arabic, FontWeight.Bold)
)

val AmiriFontFamily = FontFamily(
    Font(R.font.amiri, FontWeight.Normal),
    Font(R.font.amiri, FontWeight.Medium),
    Font(R.font.amiri, FontWeight.SemiBold),
    Font(R.font.amiri, FontWeight.Bold)
)

val ReemKufiFontFamily = FontFamily(
    Font(R.font.reem_kufi, FontWeight.Normal),
    Font(R.font.reem_kufi, FontWeight.Medium),
    Font(R.font.reem_kufi, FontWeight.SemiBold),
    Font(R.font.reem_kufi, FontWeight.Bold)
)

val NotoKufiFontFamily = FontFamily(
    Font(R.font.noto_kufi_arabic, FontWeight.Normal),
    Font(R.font.noto_kufi_arabic, FontWeight.Medium),
    Font(R.font.noto_kufi_arabic, FontWeight.SemiBold),
    Font(R.font.noto_kufi_arabic, FontWeight.Bold)
)

val AlmaraiFontFamily = FontFamily(
    Font(R.font.almarai, FontWeight.Normal),
    Font(R.font.almarai, FontWeight.Medium),
    Font(R.font.almarai, FontWeight.SemiBold),
    Font(R.font.almarai, FontWeight.Bold)
)

val IphoneSfFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Medium),
    Font(R.font.readex_pro, FontWeight.SemiBold),
    Font(R.font.readex_pro, FontWeight.Bold),
    Font(R.font.readex_pro, FontWeight.ExtraBold)
)

enum class ArabicFontOption(
    val arabicName: String,
    val description: String,
    val samplePhrase: String,
    val fontFamily: FontFamily,
    val opticalScale: Float,
    val lineHeightRatio: Float,
    val isEnglishFont: Boolean = false
) {
    ALEXANDRIA(
        arabicName = "Alexandria (افتراضي العناوين)",
        description = "عصري هندسي بارز للعناوين العربية",
        samplePhrase = "الخبر الرئيسي بصوت واضح ومباشر",
        fontFamily = AlexandriaFontFamily,
        opticalScale = 1.00f,
        lineHeightRatio = 1.04f
    ),
    IBM_PLEX_ARABIC(
        arabicName = "IBM Plex Sans Arabic",
        description = "الافتراضي المريح لقراءة نصوص الأخبار",
        samplePhrase = "وضوح فائق للقراءة الطويلة اليومية",
        fontFamily = IbmPlexArabicFontFamily,
        opticalScale = 1.00f,
        lineHeightRatio = 1.08f
    ),
    CAIRO(
        arabicName = "Cairo (القاهرة)",
        description = "إخباري حديث واضح",
        samplePhrase = "الخبر كما يجب أن يُقرأ",
        fontFamily = CairoFontFamily,
        opticalScale = 1.00f,
        lineHeightRatio = 1.04f
    ),
    TAJAWAL(
        arabicName = "Tajawal (تجوال)",
        description = "مرن ومريح للقراءة الطويلة",
        samplePhrase = "سلاسة فائقة في القراءة",
        fontFamily = TajawalFontFamily,
        opticalScale = 1.02f,
        lineHeightRatio = 1.05f
    ),
    ALMARAI(
        arabicName = "Almarai (المراعي)",
        description = "نظيف وعالي التباين",
        samplePhrase = "تباين عالٍ ومباشر",
        fontFamily = AlmaraiFontFamily,
        opticalScale = 0.98f,
        lineHeightRatio = 1.03f
    ),
    READEX_PRO(
        arabicName = "Readex Pro",
        description = "مقروئية عالمية عصرية",
        samplePhrase = "تغطية صحفية متكاملة على مدار الساعة",
        fontFamily = ReadexProFontFamily,
        opticalScale = 0.98f,
        lineHeightRatio = 1.05f
    ),
    EL_MESSIRI(
        arabicName = "El Messiri (المسيري)",
        description = "طابع صحفي أنيق للعناوين والمقالات",
        samplePhrase = "رأي وتحليل بقلم نخبة الكتّاب",
        fontFamily = ElMessiriFontFamily,
        opticalScale = 1.04f,
        lineHeightRatio = 1.10f
    ),
    AMIRI(
        arabicName = "Amiri (الأميري)",
        description = "تراثي كلاسيكي فاخر",
        samplePhrase = "رصانة الكلمة وأصالة الخط",
        fontFamily = AmiriFontFamily,
        opticalScale = 1.08f,
        lineHeightRatio = 1.15f
    ),
    NASKH(
        arabicName = "Noto Naskh Arabic",
        description = "النسخ الإخباري الأصيل",
        samplePhrase = "تغطية صحفية موثوقة",
        fontFamily = NaskhFontFamily,
        opticalScale = 1.04f,
        lineHeightRatio = 1.10f
    ),
    PLAYFAIR_DISPLAY(
        arabicName = "Playfair Display (EN Headlines)",
        description = "Classic authoritative English headline serif",
        samplePhrase = "Breaking World Dispatches",
        fontFamily = PlayfairDisplayFontFamily,
        opticalScale = 1.02f,
        lineHeightRatio = 1.06f,
        isEnglishFont = true
    ),
    INTER(
        arabicName = "Inter (EN Body)",
        description = "Clean high-legibility English news body",
        samplePhrase = "Verified journalism, updated every minute.",
        fontFamily = InterFontFamily,
        opticalScale = 0.98f,
        lineHeightRatio = 1.08f,
        isEnglishFont = true
    ),
    MERRIWEATHER(
        arabicName = "Merriweather (EN Serif)",
        description = "Traditional newspaper English serif",
        samplePhrase = "Trusted reporting from around the globe.",
        fontFamily = MerriweatherFontFamily,
        opticalScale = 0.96f,
        lineHeightRatio = 1.12f,
        isEnglishFont = true
    ),
    SOURCE_SERIF(
        arabicName = "Source Serif 4 (EN Serif)",
        description = "Editorial long-form English serif",
        samplePhrase = "In-depth analysis and investigative features.",
        fontFamily = SourceSerifFontFamily,
        opticalScale = 1.00f,
        lineHeightRatio = 1.10f,
        isEnglishFont = true
    ),
    IPHONE_SF(
        arabicName = "خط الآيفون",
        description = "تصميم iOS ناعم وعصري",
        samplePhrase = "نقاء القراءة بأسلوب آيفون",
        fontFamily = IphoneSfFontFamily,
        opticalScale = 1.00f,
        lineHeightRatio = 1.06f
    ),
    RUQAH(
        arabicName = "خط الرقعة",
        description = "رقعة عربي أنيق للعناوين",
        samplePhrase = "نجم نيوز — الرقعة الأصيل",
        fontFamily = RuqahFontFamily,
        opticalScale = 1.14f,
        lineHeightRatio = 1.16f
    ),
    REEM_KUFI(
        arabicName = "الخط الكوفي",
        description = "كوفي معاصر وبارز",
        samplePhrase = "عنوان بارز وهوية قوية",
        fontFamily = ReemKufiFontFamily,
        opticalScale = 1.08f,
        lineHeightRatio = 1.10f
    ),
    NOTO_KUFI(
        arabicName = "الكوفي الهندسي",
        description = "هندسي متوازن للشاشات",
        samplePhrase = "دقة هندسية ووضوح تام",
        fontFamily = NotoKufiFontFamily,
        opticalScale = 0.96f,
        lineHeightRatio = 1.06f
    );

    companion object {
        fun fromName(name: String?): ArabicFontOption =
            entries.firstOrNull { it.name == name } ?: IBM_PLEX_ARABIC

        fun fromHeadlineName(name: String?): ArabicFontOption =
            entries.firstOrNull { it.name == name } ?: ALEXANDRIA

        val arabicChoices: List<ArabicFontOption>
            get() = listOf(ALEXANDRIA, IBM_PLEX_ARABIC, CAIRO, TAJAWAL, ALMARAI, READEX_PRO, EL_MESSIRI, AMIRI, NASKH)

        val englishChoices: List<ArabicFontOption>
            get() = listOf(PLAYFAIR_DISPLAY, INTER, MERRIWEATHER, SOURCE_SERIF)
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
    NORMAL("عادي", "Regular", FontWeight.Normal, FontWeight.SemiBold),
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
    COMFORT("مريح", "Comfort", 1.06f),
    WIDE("واسع", "Wide", 1.20f);

    companion object {
        fun fromName(name: String?): LineSpacingOption =
            entries.firstOrNull { it.name == name } ?: COMFORT
    }
}

fun negmTypography(
    scale: Float = 0.94f,
    headlineScale: Float = scale,
    fontOption: ArabicFontOption = ArabicFontOption.IBM_PLEX_ARABIC,
    headlineFontOption: ArabicFontOption = ArabicFontOption.ALEXANDRIA,
    lineSpacing: LineSpacingOption = LineSpacingOption.COMFORT,
    fontWeightOption: FontWeightOption = FontWeightOption.NORMAL
): Typography {
    val bodyFont = fontOption.fontFamily
    val headFont = headlineFontOption.fontFamily
    val sb = scale * fontOption.opticalScale
    val sh = headlineScale * headlineFontOption.opticalScale
    val lhb = sb * fontOption.lineHeightRatio * lineSpacing.multiplier
    val lhh = sh * headlineFontOption.lineHeightRatio * lineSpacing.multiplier

    return Typography(
        displaySmall = TextStyle(
            fontFamily = headFont,
            fontWeight = fontWeightOption.headlineWeight,
            fontSize = (24f * sh).sp,
            lineHeight = (32f * lhh).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = headFont,
            fontWeight = fontWeightOption.headlineWeight,
            fontSize = (21f * sh).sp,
            lineHeight = (28f * lhh).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = headFont,
            fontWeight = fontWeightOption.headlineWeight,
            fontSize = (18.5f * sh).sp,
            lineHeight = (26f * lhh).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = headFont,
            fontWeight = fontWeightOption.headlineWeight,
            fontSize = (16.5f * sh).sp,
            lineHeight = (23f * lhh).sp
        ),
        titleLarge = TextStyle(
            fontFamily = headFont,
            fontWeight = fontWeightOption.headlineWeight,
            fontSize = (15.5f * sh).sp,
            lineHeight = (22f * lhh).sp
        ),
        titleMedium = TextStyle(
            fontFamily = headFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14f * sh).sp,
            lineHeight = (20f * lhh).sp
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Medium,
            fontSize = (12.5f * sb).sp,
            lineHeight = (18f * lhb).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = fontWeightOption.bodyWeight,
            fontSize = (15f * sb).sp,
            lineHeight = (24f * lhb).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = fontWeightOption.bodyWeight,
            fontSize = (13.5f * sb).sp,
            lineHeight = (21f * lhb).sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = fontWeightOption.bodyWeight,
            fontSize = (12f * sb).sp,
            lineHeight = (18f * lhb).sp
        ),
        labelLarge = TextStyle(
            fontFamily = headFont,
            fontWeight = FontWeight.Bold,
            fontSize = (12f * sb).sp,
            lineHeight = (17f * lhb).sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (10.5f * sb).sp,
            lineHeight = (15f * lhb).sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Medium,
            fontSize = (10f * sb).sp,
            lineHeight = (14f * lhb).sp
        )
    )
}
