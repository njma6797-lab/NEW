package com.example.util

import com.example.data.local.AppLanguage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateFormatters {
    private val arabicLocale = Locale("ar")
    private val englishLocale = Locale.ENGLISH

    fun formatDateTime(epochMs: Long, language: AppLanguage = AppLanguage.AR): String {
        if (epochMs <= 0L) return if (language == AppLanguage.EN) "Just now" else "الآن"
        val date = Date(epochMs)
        val locale = if (language == AppLanguage.EN) englishLocale else arabicLocale
        val fmt = SimpleDateFormat("d MMMM yyyy • hh:mm a", locale)
        return fmt.format(date)
    }

    fun formatRelative(epochMs: Long, language: AppLanguage = AppLanguage.AR): String {
        if (epochMs <= 0L) return if (language == AppLanguage.EN) "Just now" else "الآن"
        val diffMs = System.currentTimeMillis() - epochMs
        val mins = diffMs / 60_000L
        val hours = diffMs / 3_600_000L
        return if (language == AppLanguage.EN) {
            when {
                mins < 1 -> "Just now"
                mins < 60 -> "${mins}m ago"
                hours < 24 -> "${hours}h ago"
                else -> SimpleDateFormat("MMM d, yyyy", englishLocale).format(Date(epochMs))
            }
        } else {
            when {
                mins < 1 -> "الآن"
                mins < 60 -> "منذ $mins دقيقة"
                hours < 24 -> "منذ $hours ساعة"
                else -> SimpleDateFormat("d MMM yyyy", arabicLocale).format(Date(epochMs))
            }
        }
    }

    fun formatRelativeArabic(epochMs: Long): String = formatRelative(epochMs, AppLanguage.AR)

    fun isToday(epochMs: Long): Boolean {
        if (epochMs <= 0L) return false
        val calNow = Calendar.getInstance()
        val calTarget = Calendar.getInstance().apply { timeInMillis = epochMs }
        return calNow.get(Calendar.YEAR) == calTarget.get(Calendar.YEAR) &&
            calNow.get(Calendar.DAY_OF_YEAR) == calTarget.get(Calendar.DAY_OF_YEAR)
    }
}
