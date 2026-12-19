package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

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
    val lineHeightRatio: Float
) {
    IPHONE_SF(
        arabicName = "خط الآيفون",
        description = "تصميم آيفون iOS ناعم وعصري",
        samplePhrase = "نقاء القراءة بأسلوب آيفون",
        fontFamily = IphoneSfFontFamily,
        opticalScale = 1.00f,
        lineHeightRatio = 1.06f
    ),
    CAIRO(
        arabicName = "خط القاهرة",
        description = "إخباري حديث واضح",
        samplePhrase = "الخبر كما يجب أن يُقرأ",
        fontFamily = CairoFontFamily,
        opticalScale = 1.00f,
        lineHeightRatio = 1.02f
    ),
    RUQAH(
        arabicName = "خط الرقعة",
        description = "رقعة عربي أنيق للعناوين",
        samplePhrase = "نجم نيوز — الرقعة الأصيل",
        fontFamily = RuqahFontFamily,
        opticalScale = 1.14f,
        lineHeightRatio = 1.16f
    ),
    NASKH(
        arabicName = "خط النسخ",
        description = "النسخ الإخباري الأصيل",
        samplePhrase = "تغطية صحفية موثوقة",
        fontFamily = NaskhFontFamily,
        opticalScale = 1.04f,
        lineHeightRatio = 1.10f
    ),
    AMIRI(
        arabicName = "النسخ الأميري",
        description = "تراثي كلاسيكي فاخر",
        samplePhrase = "رصانة الكلمة وأصالة الخط",
        fontFamily = AmiriFontFamily,
        opticalScale = 1.08f,
        lineHeightRatio = 1.15f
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
    ),
    TAJAWAL(
        arabicName = "خط تجوال",
        description = "مرن ومريح للقراءة الطويلة",
        samplePhrase = "سلاسة فائقة في القراءة",
        fontFamily = TajawalFontFamily,
        opticalScale = 1.02f,
        lineHeightRatio = 1.04f
    ),
    ALMARAI(
        arabicName = "خط المراعي",
        description = "نظيف وعالي التباين",
        samplePhrase = "تباين عالٍ ومباشر",
        fontFamily = AlmaraiFontFamily,
        opticalScale = 0.98f,
        lineHeightRatio = 1.02f
    );

    companion object {
        fun fromName(name: String?): ArabicFontOption =
            entries.firstOrNull { it.name == name } ?: CAIRO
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

enum class LineSpacingOption(val label: String, val labelEn: String, val multiplier: Float) {
    COMPACT("مضغوط", "Compact", 0.92f),
    COMFORT("مريح", "Comfort", 1.02f),
    WIDE("واسع", "Wide", 1.15f);

    companion object {
        fun fromName(name: String?): LineSpacingOption =
            entries.firstOrNull { it.name == name } ?: COMFORT
    }
}

fun negmTypography(
    scale: Float = 0.90f,
    fontOption: ArabicFontOption = ArabicFontOption.CAIRO,
    lineSpacing: LineSpacingOption = LineSpacingOption.COMFORT
): Typography {
    val activeFont = fontOption.fontFamily
    val s = scale * fontOption.opticalScale
    val lh = s * fontOption.lineHeightRatio * lineSpacing.multiplier

    return Typography(
        displaySmall = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Bold,
            fontSize = (24f * s).sp,
            lineHeight = (32f * lh).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Bold,
            fontSize = (21f * s).sp,
            lineHeight = (28f * lh).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Bold,
            fontSize = (18f * s).sp,
            lineHeight = (25f * lh).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (16.5f * s).sp,
            lineHeight = (23f * lh).sp
        ),
        titleLarge = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Bold,
            fontSize = (15.5f * s).sp,
            lineHeight = (22f * lh).sp
        ),
        titleMedium = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14f * s).sp,
            lineHeight = (20f * lh).sp
        ),
        titleSmall = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Medium,
            fontSize = (12.5f * s).sp,
            lineHeight = (18f * lh).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Normal,
            fontSize = (14.5f * s).sp,
            lineHeight = (23f * lh).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Normal,
            fontSize = (13f * s).sp,
            lineHeight = (20f * lh).sp
        ),
        bodySmall = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Normal,
            fontSize = (11.5f * s).sp,
            lineHeight = (17f * lh).sp
        ),
        labelLarge = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Bold,
            fontSize = (12f * s).sp,
            lineHeight = (17f * lh).sp
        ),
        labelMedium = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (10.5f * s).sp,
            lineHeight = (15f * lh).sp
        ),
        labelSmall = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Medium,
            fontSize = (9.5f * s).sp,
            lineHeight = (13.5f * lh).sp
        )
    )
}
