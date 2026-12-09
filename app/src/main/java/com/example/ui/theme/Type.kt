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

enum class ArabicFontOption(
    val arabicName: String,
    val description: String,
    val samplePhrase: String,
    val fontFamily: FontFamily,
    val opticalScale: Float,
    val lineHeightRatio: Float
) {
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

enum class FontScaleOption(val label: String, val factor: Float) {
    SMALL("صغير", 0.90f),
    MEDIUM("متوسط", 1.00f),
    LARGE("كبير", 1.15f),
    EXTRA_LARGE("كبير جداً", 1.30f);

    companion object {
        fun fromName(name: String?): FontScaleOption =
            entries.firstOrNull { it.name == name } ?: MEDIUM
    }
}

enum class LineSpacingOption(val label: String, val multiplier: Float) {
    COMPACT("مضغوط", 0.92f),
    COMFORT("مريح", 1.05f),
    WIDE("واسع", 1.20f);

    companion object {
        fun fromName(name: String?): LineSpacingOption =
            entries.firstOrNull { it.name == name } ?: COMFORT
    }
}

fun negmTypography(
    scale: Float = 1.0f,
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
            fontSize = (27f * s).sp,
            lineHeight = (36f * lh).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Bold,
            fontSize = (23f * s).sp,
            lineHeight = (31f * lh).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Bold,
            fontSize = (20f * s).sp,
            lineHeight = (28f * lh).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (18f * s).sp,
            lineHeight = (26f * lh).sp
        ),
        titleLarge = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Bold,
            fontSize = (17f * s).sp,
            lineHeight = (24f * lh).sp
        ),
        titleMedium = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (15f * s).sp,
            lineHeight = (22f * lh).sp
        ),
        titleSmall = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Medium,
            fontSize = (13f * s).sp,
            lineHeight = (19f * lh).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Normal,
            fontSize = (16f * s).sp,
            lineHeight = (26f * lh).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Normal,
            fontSize = (14f * s).sp,
            lineHeight = (22f * lh).sp
        ),
        bodySmall = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Normal,
            fontSize = (12f * s).sp,
            lineHeight = (18f * lh).sp
        ),
        labelLarge = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Bold,
            fontSize = (13f * s).sp,
            lineHeight = (18f * lh).sp
        ),
        labelMedium = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (11f * s).sp,
            lineHeight = (16f * lh).sp
        ),
        labelSmall = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Medium,
            fontSize = (10f * s).sp,
            lineHeight = (14f * lh).sp
        )
    )
}
