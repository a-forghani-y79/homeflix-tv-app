package ir.azanten.app.util

import java.text.NumberFormat
import java.util.Locale

/**
 * Shared display formatters aligned with app.azanten.ir/src/helpers/formatters.js
 */
object AzFormatters {
    private val FA_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun toFaDigits(value: Any?): String {
        if (value == null) return ""
        val s = value.toString()
        val sb = StringBuilder(s.length)
        for (c in s) {
            if (c in '0'..'9') sb.append(FA_DIGITS[c - '0']) else sb.append(c)
        }
        return sb.toString()
    }

    fun formatDuration(totalMinutes: Long?): String {
        val total = totalMinutes ?: return ""
        if (total <= 0L) return ""
        val hours = total / 60
        val minutes = total % 60
        val parts = mutableListOf<String>()
        if (hours > 0) parts.add("${toFaDigits(hours)} ساعت")
        if (minutes > 0) parts.add("${toFaDigits(minutes)} دقیقه")
        return parts.joinToString(" و ")
    }

    fun formatRating(rating: Double?): String {
        if (rating == null || rating <= 0.0) return ""
        return toFaDigits(String.format(Locale.US, "%.1f", rating))
    }

    fun formatAgeClass(ageClass: String?): String {
        if (ageClass.isNullOrBlank()) return ""
        val raw = ageClass.uppercase(Locale.US)
        if (raw == "ALL" || raw == "GENERAL" || raw == "ALL_AGES") return "همه سنین"
        val digits = Regex("\\d+").find(raw)?.value
        return if (digits != null) "+${toFaDigits(digits)}" else ageClass
    }

    fun formatClock(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0L)
        val hours = s / 3600
        val mins = (s % 3600) / 60
        val secs = s % 60
        return toFaDigits(String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs))
    }

    fun formatCountdownMs(targetEpochMs: Long?, nowMs: Long = System.currentTimeMillis()): Long {
        if (targetEpochMs == null || targetEpochMs <= 0L) return 0L
        // Support both epoch-seconds and epoch-millis
        val targetMs = if (targetEpochMs < 10_000_000_000L) targetEpochMs * 1000L else targetEpochMs
        return ((targetMs - nowMs) / 1000L).coerceAtLeast(0L)
    }

    fun formatPrice(value: Long?): String {
        if (value == null) return "۰"
        val formatted = NumberFormat.getNumberInstance(Locale.US).format(value)
        return toFaDigits(formatted)
    }

    fun formatEpochDate(epochValue: Long?): String {
        if (epochValue == null || epochValue <= 0L) return ""
        val ms = if (epochValue < 10_000_000_000L) epochValue * 1000L else epochValue
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = ms }
        val y = cal.get(java.util.Calendar.YEAR)
        val m = cal.get(java.util.Calendar.MONTH) + 1
        val d = cal.get(java.util.Calendar.DAY_OF_MONTH)
        return toFaDigits(String.format(Locale.US, "%04d/%02d/%02d", y, m, d))
    }

    fun tierLabel(code: String?): String = when (code?.uppercase(Locale.US)) {
        "FREE" -> "رایگان"
        "STANDARD" -> "استاندارد"
        "PREMIUM" -> "پرمیوم"
        "ELITE" -> "ویژه"
        else -> code.orEmpty()
    }

    fun invoiceStatusLabel(status: String?): String = when (status?.uppercase(Locale.US)) {
        "CREATED" -> "ایجاد شده"
        "VERIFYING" -> "در حال تایید"
        "VERIFIED" -> "پرداخت موفق"
        "FAILED" -> "ناموفق"
        "REFUNDED" -> "بازگشت وجه"
        else -> status.orEmpty()
    }
}
