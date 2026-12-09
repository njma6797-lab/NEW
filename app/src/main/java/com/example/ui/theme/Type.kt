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
    val fontFamily: FontFamily
) {
    CAIRO("خط القاهرة", "إخباري حديث واضح", CairoFontFamily),
    RUQAH("خط الرقعة", "رقعة عربي أنيق للعناوين", RuqahFontFamily),
    NASKH("خط النسخ", "النسخ الإخباري الأصيل", NaskhFontFamily),
    AMIRI("النسخ الأميري", "تراثي كلاسيكي فاخر", AmiriFontFamily),
    REEM_KUFI("الخط الكوفي", "كوفي معاصر وبارز", ReemKufiFontFamily),
    NOTO_KUFI("الكوفي الهندسي", "هندسي متوازن للشاشات", NotoKufiFontFamily),
    TAJAWAL("خط تجوال", "مرن ومريح للقراءة الطويلة", TajawalFontFamily),
    ALMARAI("خط المراعي", "نظيف وعالي التباين", AlmaraiFontFamily);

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

fun negmTypography(
    scale: Float = 1.0f,
    fontOption: ArabicFontOption = ArabicFontOption.CAIRO
): Typography {
    val activeFont = fontOption.fontFamily
    val bodyFont = if (fontOption == ArabicFontOption.CAIRO) TajawalFontFamily else activeFont
    return Typography(
        displaySmall = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Bold,
            fontSize = (28f * scale).sp,
            lineHeight = (36f * scale).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Bold,
            fontSize = (24f * scale).sp,
            lineHeight = (32f * scale).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Bold,
            fontSize = (20f * scale).sp,
            lineHeight = (28f * scale).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (18f * scale).sp,
            lineHeight = (26f * scale).sp
        ),
        titleLarge = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Bold,
            fontSize = (17f * scale).sp,
            lineHeight = (24f * scale).sp
        ),
        titleMedium = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (15f * scale).sp,
            lineHeight = (22f * scale).sp
        ),
        titleSmall = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Medium,
            fontSize = (13f * scale).sp,
            lineHeight = (19f * scale).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = (16f * scale).sp,
            lineHeight = (26f * scale).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = (14f * scale).sp,
            lineHeight = (22f * scale).sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = (12f * scale).sp,
            lineHeight = (18f * scale).sp
        ),
        labelLarge = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Bold,
            fontSize = (13f * scale).sp,
            lineHeight = (18f * scale).sp
        ),
        labelMedium = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (11f * scale).sp,
            lineHeight = (16f * scale).sp
        ),
        labelSmall = TextStyle(
            fontFamily = activeFont,
            fontWeight = FontWeight.Medium,
            fontSize = (10f * scale).sp,
            lineHeight = (14f * scale).sp
        )
    )
}
