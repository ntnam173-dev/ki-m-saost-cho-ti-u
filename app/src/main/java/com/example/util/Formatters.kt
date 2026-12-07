package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Formatters {
  private val viLocale = Locale("vi", "VN")
  private val vndSymbols =
    DecimalFormatSymbols(viLocale).apply {
      groupingSeparator = '.'
      decimalSeparator = ','
    }
  private val vndFormatter = DecimalFormat("#,###", vndSymbols)

  fun formatVnd(amount: Long): String {
    val absStr = vndFormatter.format(kotlin.math.abs(amount))
    return if (amount < 0) "-$absStr ₫" else "$absStr ₫"
  }

  fun formatCompactVnd(amount: Long): String {
    val abs = kotlin.math.abs(amount)
    val prefix = if (amount < 0) "-" else ""
    return when {
      abs >= 1_000_000_000L -> {
        val v = abs / 1_000_000_000.0
        "$prefix${String.format(viLocale, "%.1f", v).trimEnd('0').trimEnd(',')} tỷ"
      }
      abs >= 1_000_000L -> {
        val v = abs / 1_000_000.0
        "$prefix${String.format(viLocale, "%.1f", v).trimEnd('0').trimEnd(',')} tr"
      }
      abs >= 1_000L -> {
        val v = abs / 1_000L
        "$prefix${v}k"
      }
      else -> "$prefix${abs}₫"
    }
  }

  fun currentMonthKey(): String = monthKeyFromMillis(System.currentTimeMillis())

  fun monthKeyFromMillis(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
    return sdf.format(Date(millis))
  }

  fun formatMonthLabel(monthKey: String): String {
    val parts = monthKey.split("-")
    if (parts.size != 2) return monthKey
    val year = parts[0]
    val month = parts[1].toIntOrNull() ?: return monthKey
    return "Tháng $month, $year"
  }

  fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
    val parts = monthKey.split("-")
    val year = parts.getOrNull(0)?.toIntOrNull() ?: return currentMonthKey()
    val month = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
    val cal =
      Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, deltaMonths)
      }
    return monthKeyFromMillis(cal.timeInMillis)
  }

  fun formatShortDate(millis: Long): String {
    val sdf = SimpleDateFormat("dd/MM/yyyy", viLocale)
    return sdf.format(Date(millis))
  }

  fun formatDayKey(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(Date(millis))
  }

  fun formatDayHeader(millis: Long): String {
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = millis }

    fun isSameDay(a: Calendar, b: Calendar): Boolean =
      a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    if (isSameDay(now, target)) return "Hôm nay"
    val yesterday = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    if (isSameDay(yesterday, target)) return "Hôm qua"

    val sdf = SimpleDateFormat("EEEE, dd/MM", viLocale)
    val raw = sdf.format(Date(millis))
    return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(viLocale) else it.toString() }
  }

  fun formatTimeOnly(millis: Long): String {
    val sdf = SimpleDateFormat("HH:mm", viLocale)
    return sdf.format(Date(millis))
  }
}
