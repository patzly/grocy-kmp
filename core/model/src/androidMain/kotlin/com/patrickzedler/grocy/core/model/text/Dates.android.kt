package com.patrickzedler.grocy.core.model.text

import android.icu.text.DateIntervalFormat
import android.icu.text.MeasureFormat
import android.icu.text.RelativeDateTimeFormatter
import android.icu.util.Calendar
import android.icu.util.DateInterval
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.icu.util.ULocale
import java.text.DateFormat
import java.text.FieldPosition
import java.util.Date
import java.util.TimeZone
import kotlin.math.abs

// Locale.getDefault() is the app language (AndroidAppLanguageStore sets it); dates follow it with
// the device's region (regionalDateLocale), relative times and durations only need the language

actual fun todayEpochDay(): Long {
    val now = System.currentTimeMillis()
    return Math.floorDiv(now + TimeZone.getDefault().getOffset(now), MILLIS_PER_DAY)
}

actual fun localNowMillis(): Long {
    val now = System.currentTimeMillis()
    return now + TimeZone.getDefault().getOffset(now)
}

actual fun formatLanguageDate(epochDay: Long): String =
    DateFormat.getDateInstance(DateFormat.MEDIUM, regionalDateLocale())
        // The day itself, not its midnight in another time zone
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(utcDate(epochDay))

actual fun formatWeekday(epochDay: Long): String = skeletonFormat("EEEE").format(utcDate(epochDay))

actual fun formatWeekdayShort(epochDay: Long): String =
    skeletonFormat("EEE").format(utcDate(epochDay))

actual fun formatMonthYear(epochDay: Long): String =
    skeletonFormat("yMMMM").format(utcDate(epochDay))

actual fun formatMonthYearShort(epochDay: Long): String =
    skeletonFormat("yMMM").format(utcDate(epochDay))

actual fun formatDayRange(start: Long, end: Long): String {
    val interval = DateInterval(localNoonMillis(start), localNoonMillis(end))
    return DateIntervalFormat.getInstance("MMMd", dateLocale())
        .format(interval, StringBuffer(), FieldPosition(0))
        .toString()
}

actual fun formatDayAndMonth(epochDay: Long): String =
    skeletonFormat("MMMMd").format(utcDate(epochDay))

actual fun formatLanguageDateRange(start: Long, end: Long): String {
    // The format follows the device's time zone, noon keeps every day itself
    val interval = DateInterval(localNoonMillis(start), localNoonMillis(end))
    return DateIntervalFormat.getInstance("yMMMd", dateLocale())
        .format(interval, StringBuffer(), FieldPosition(0))
        .toString()
}

actual fun formatMonthRange(start: Long, end: Long): String {
    val interval = DateInterval(localNoonMillis(start), localNoonMillis(end))
    return DateIntervalFormat.getInstance("yMMM", dateLocale())
        .format(interval, StringBuffer(), FieldPosition(0))
        .toString()
}

actual fun localeFirstDayOfWeek(): Int {
    val locale = regionalDateLocale()
    return preferredFirstDayOfWeek(locale)
        ?: (Calendar.getInstance(ULocale.forLocale(locale)).firstDayOfWeek - Calendar.SUNDAY)
}

// The day itself, not its midnight in another time zone
private fun skeletonFormat(skeleton: String): android.icu.text.DateFormat =
    android.icu.text.DateFormat.getInstanceForSkeleton(skeleton, dateLocale())
        .apply { timeZone = android.icu.util.TimeZone.getTimeZone("UTC") }

private fun dateLocale(): ULocale = ULocale.forLocale(regionalDateLocale())

private fun utcDate(epochDay: Long) = Date(epochDay * MILLIS_PER_DAY)

private fun localNoonMillis(epochDay: Long): Long {
    val noon = epochDay * MILLIS_PER_DAY + MILLIS_PER_DAY / 2
    return noon - TimeZone.getDefault().getOffset(noon)
}

actual fun formatRelativeTime(span: TimeSpan): String {
    val formatter = RelativeDateTimeFormatter.getInstance(ULocale.getDefault())
    val direction = if (span.value < 0) {
        RelativeDateTimeFormatter.Direction.LAST
    } else {
        RelativeDateTimeFormatter.Direction.NEXT
    }
    return when {
        // "today", "yesterday" and "tomorrow" instead of numbers, like Intl's numeric "auto"
        span.unit == TimeSpanUnit.DAY && span.value == 0 -> formatter.format(
            RelativeDateTimeFormatter.Direction.THIS,
            RelativeDateTimeFormatter.AbsoluteUnit.DAY,
        )

        span.unit == TimeSpanUnit.DAY && abs(span.value) == 1 ->
            formatter.format(direction, RelativeDateTimeFormatter.AbsoluteUnit.DAY)

        else -> formatter.format(
            abs(span.value).toDouble(),
            direction,
            when (span.unit) {
                TimeSpanUnit.DAY -> RelativeDateTimeFormatter.RelativeUnit.DAYS
                TimeSpanUnit.MONTH -> RelativeDateTimeFormatter.RelativeUnit.MONTHS
                TimeSpanUnit.YEAR -> RelativeDateTimeFormatter.RelativeUnit.YEARS
            },
        )
    }
}

actual fun formatDuration(span: TimeSpan): String {
    val unit = when (span.unit) {
        TimeSpanUnit.DAY -> MeasureUnit.DAY
        TimeSpanUnit.MONTH -> MeasureUnit.MONTH
        TimeSpanUnit.YEAR -> MeasureUnit.YEAR
    }
    return MeasureFormat.getInstance(ULocale.getDefault(), MeasureFormat.FormatWidth.WIDE)
        .format(Measure(abs(span.value), unit))
}

private const val MILLIS_PER_DAY = 86_400_000L
