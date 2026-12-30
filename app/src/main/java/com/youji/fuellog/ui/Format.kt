package com.youji.fuellog.ui

import com.youji.fuellog.domain.EnergyType
import com.youji.fuellog.domain.FuelRecord
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DateParts(
    val day: String,
    val month: String,
    val weekday: String,
    val time: String,
    val full: String,
    val fullYear: String
)

object Format {
    private val locale = Locale.CHINA
    private val weekdays = arrayOf("周日", "周一", "周二", "周三", "周四", "周五", "周六")

    fun number(value: Double?, minDigits: Int = 0, maxDigits: Int = 2): String {
        if (value == null || value.isNaN() || value.isInfinite()) return "--"
        val format = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = minDigits
            maximumFractionDigits = maxDigits
        }
        return format.format(value)
    }

    fun money(value: Double?): String =
        if (value == null) "—" else "¥" + number(value, 2, 2)

    fun decimal(value: Double?, digits: Int = 2): String = number(value, digits, digits)

    fun price(value: Double?): String =
        if (value == null) "--" else "¥" + number(value, 2, 3)

    fun energyAmount(value: Double, type: EnergyType): String =
        number(value, 2, 2) + " " + type.unit

    fun signedPercent(value: Double?): String {
        if (value == null) return ""
        val rounded = Math.round(value * 10.0) / 10.0
        if (rounded == 0.0) return "持平"
        val sign = if (rounded > 0) "+" else ""
        return String.format(locale, "%s%.1f%%", sign, rounded)
    }

    fun dateParts(timestamp: Long): DateParts {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        val weekday = weekdays[cal.get(Calendar.DAY_OF_WEEK) - 1]
        val hour = String.format(locale, "%02d", cal.get(Calendar.HOUR_OF_DAY))
        val minute = String.format(locale, "%02d", cal.get(Calendar.MINUTE))
        val day = String.format(locale, "%02d", dayOfMonth)
        val monthLabel = "${month}月"
        val time = "$hour:$minute"
        val full = "${month}月${dayOfMonth}日 $time"
        val fullYear = "${year}年${month}月${dayOfMonth}日 $weekday $time"
        return DateParts(day, monthLabel, weekday, time, full, fullYear)
    }

    fun monthKey(timestamp: Long): String =
        SimpleDateFormat("yyyy-MM", locale).format(Date(timestamp))

    fun monthTitle(key: String): String {
        val parts = key.split("-")
        if (parts.size != 2) return key
        val month = parts[1].toIntOrNull() ?: return key
        return "${parts[0]}年${month}月"
    }

    fun todayLabel(): String {
        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val weekday = weekdays[cal.get(Calendar.DAY_OF_WEEK) - 1]
        return "${month}月${day}日 $weekday"
    }

    fun recordAmountText(record: FuelRecord): String =
        energyAmount(record.energyAmount, record.energyType)
}
