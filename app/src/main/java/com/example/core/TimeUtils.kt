package com.example.core

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

/**
 * Strictly formats timestamps in Pakistan Standard Time (PKT, UTC+5).
 */
object TimeUtils {
    val PKT_ZONE: TimeZone = TimeZone.getTimeZone("Asia/Karachi")
    val UTC_ZONE: TimeZone = TimeZone.getTimeZone("UTC")

    fun formatPktTime(epochMillis: Long): String {
        val sdf = SimpleDateFormat("HH:mm 'PKT'", Locale.US).apply { timeZone = PKT_ZONE }
        return sdf.format(Date(epochMillis))
    }

    fun formatPktShortTime(epochMillis: Long): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = PKT_ZONE }
        return sdf.format(Date(epochMillis))
    }

    fun formatPktDateTime(epochMillis: Long): String {
        val sdf = SimpleDateFormat("dd MMM, HH:mm 'PKT'", Locale.US).apply { timeZone = PKT_ZONE }
        return sdf.format(Date(epochMillis))
    }

    fun formatUtcRunLabel(epochSeconds: Long?): String {
        if (epochSeconds == null || epochSeconds <= 0L) return "Unknown"
        val sdf = SimpleDateFormat("dd MMM HH'Z'", Locale.US).apply { timeZone = UTC_ZONE }
        return sdf.format(Date(epochSeconds * 1000L))
    }

    fun formatIsoToPktHour(isoTime: String): String {
        // Open-Meteo returns "yyyy-MM-dd'T'HH:mm" when timezone=Asia/Karachi
        return if (isoTime.length >= 16) isoTime.substring(11, 16) else isoTime
    }

    fun formatIsoDateShort(isoDate: String): String {
        return try {
            val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = PKT_ZONE }
            val outFmt = SimpleDateFormat("EEE, dd MMM", Locale.US).apply { timeZone = PKT_ZONE }
            val parsed = inFmt.parse(isoDate.take(10)) ?: return isoDate
            outFmt.format(parsed)
        } catch (_: Exception) {
            isoDate
        }
    }

    fun formatIsoDayName(isoDate: String): String {
        return try {
            val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = PKT_ZONE }
            val outFmt = SimpleDateFormat("EEE", Locale.US).apply { timeZone = PKT_ZONE }
            val parsed = inFmt.parse(isoDate.take(10)) ?: return isoDate
            val todayStr = inFmt.format(Date())
            if (isoDate.take(10) == todayStr) "Today" else outFmt.format(parsed)
        } catch (_: Exception) {
            isoDate
        }
    }

    fun parseUtcIsoMillis(isoUtc: String): Long? {
        val cleaned = isoUtc.trim()
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm'Z'",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm:ssX"
        )
        for (p in patterns) {
            try {
                val fmt = SimpleDateFormat(p, Locale.US).apply { timeZone = UTC_ZONE }
                val date = fmt.parse(cleaned)
                if (date != null) return date.time
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return null
    }

    fun formatRelativeAge(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffMin = abs(nowMillis - epochMillis) / 60_000L
        return when {
            diffMin < 1L -> "Just now"
            diffMin < 60L -> "${diffMin}m ago"
            diffMin < 1440L -> "${diffMin / 60L}h ${diffMin % 60L}m ago"
            else -> "${diffMin / 1440L}d ago"
        }
    }

    fun currentPktHourIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH':00'", Locale.US).apply { timeZone = PKT_ZONE }
        return sdf.format(Date())
    }
}
