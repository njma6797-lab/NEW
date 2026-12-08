package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateFormatters {
    private val arabicLocale = Locale("ar")

    fun formatDateTime(epochMs: Long): String {
        if (epochMs <= 0L) return "الآن"
        val date = Date(epochMs)
        val fmt = SimpleDateFormat("d MMMM yyyy • hh:mm a", arabicLocale)
        return fmt.format(date)
    }

    fun formatRelativeArabic(epochMs: Long): String {
        if (epochMs <= 0L) return "الآن"
        val diffMs = System.currentTimeMillis() - epochMs
        val mins = diffMs / 60_000L
        val hours = diffMs / 3_600_000L
        return when {
            mins < 1 -> "الآن"
            mins < 60 -> "منذ $mins دقيقة"
            hours < 24 -> "منذ $hours ساعة"
            else -> SimpleDateFormat("d MMM yyyy", arabicLocale).format(Date(epochMs))
        }
    }

    fun isToday(epochMs: Long): Boolean {
        if (epochMs <= 0L) return false
        val calNow = Calendar.getInstance()
        val calTarget = Calendar.getInstance().apply { timeInMillis = epochMs }
        return calNow.get(Calendar.YEAR) == calTarget.get(Calendar.YEAR) &&
            calNow.get(Calendar.DAY_OF_YEAR) == calTarget.get(Calendar.DAY_OF_YEAR)
    }
}
