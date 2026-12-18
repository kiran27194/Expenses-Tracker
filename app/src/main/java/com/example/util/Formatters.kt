package com.example.util

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val amountFormat = DecimalFormat("#,##0.00")
    private val compactFormat = DecimalFormat("#,##0")

    fun formatAmount(amount: Double, currencySymbol: String = "₹", includeSign: Boolean = false): String {
        val absVal = abs(amount)
        val formatted = amountFormat.format(absVal)
        return when {
            amount < 0 -> "-$currencySymbol$formatted"
            includeSign && amount > 0 -> "+$currencySymbol$formatted"
            else -> "$currencySymbol$formatted"
        }
    }

    fun formatCompactAmount(amount: Double, currencySymbol: String = "₹"): String {
        val absVal = abs(amount)
        val prefix = if (amount < 0) "-" else ""
        return when {
            absVal >= 1_000_000 -> "$prefix$currencySymbol${DecimalFormat("#,##0.0").format(absVal / 1_000_000)}M"
            absVal >= 1_000 -> "$prefix$currencySymbol${DecimalFormat("#,##0.0").format(absVal / 1_000)}K"
            else -> "$prefix$currencySymbol${compactFormat.format(absVal)}"
        }
    }

    fun yearMonthFromEpoch(epochMs: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        return sdf.format(Date(epochMs))
    }

    fun dayKeyFromEpoch(epochMs: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(epochMs))
    }

    fun startOfDayEpoch(epochMs: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun dayOfMonthFromEpoch(epochMs: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
        return cal.get(Calendar.DAY_OF_MONTH)
    }

    fun daysInYearMonth(yearMonth: String): Int {
        val parts = yearMonth.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun formatDayHeader(epochMs: Long): String {
        val targetDay = dayKeyFromEpoch(epochMs)
        val today = dayKeyFromEpoch(System.currentTimeMillis())
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterday = dayKeyFromEpoch(cal.timeInMillis)
        val fullDate = SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()).format(Date(epochMs))
        return when (targetDay) {
            today -> "Today • $fullDate"
            yesterday -> "Yesterday • $fullDate"
            else -> fullDate
        }
    }

    fun formatShortDate(epochMs: Long): String =
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(epochMs))

    fun formatDateTime(epochMs: Long): String =
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(epochMs))

    fun formatMonthTitle(yearMonth: String): String {
        val parser = SimpleDateFormat("yyyy-MM", Locale.US)
        val formatter = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        return try {
            val date = parser.parse(yearMonth) ?: return yearMonth
            formatter.format(date)
        } catch (_: Exception) {
            yearMonth
        }
    }

    fun shiftYearMonth(yearMonth: String, deltaMonths: Int): String {
        val parts = yearMonth.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return yearMonthFromEpoch(cal.timeInMillis)
    }

    fun formatShortMonthLabel(yearMonth: String): String {
        val parser = SimpleDateFormat("yyyy-MM", Locale.US)
        val formatter = SimpleDateFormat("MMM", Locale.getDefault())
        return try {
            val date = parser.parse(yearMonth) ?: return yearMonth
            formatter.format(date)
        } catch (_: Exception) {
            yearMonth
        }
    }

    fun recentYearMonths(endingYearMonth: String, count: Int): List<String> {
        return (-(count - 1)..0).map { offset ->
            shiftYearMonth(endingYearMonth, offset)
        }
    }
}
