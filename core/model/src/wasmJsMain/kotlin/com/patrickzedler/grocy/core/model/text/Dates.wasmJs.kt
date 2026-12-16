@file:OptIn(ExperimentalWasmJsInterop::class)

package com.patrickzedler.grocy.core.model.text

import kotlin.math.abs

// navigator.language is the app language (index.html sets it); Intl knows every language

actual fun todayEpochDay(): Long = localTodayEpochDay().toLong()

actual fun localNowMillis(): Long = localNowInBrowser().toLong()

actual fun formatLanguageDate(epochDay: Long): String =
    formatDateInBrowser(epochDay.toDouble() * MILLIS_PER_DAY)

actual fun formatWeekday(epochDay: Long): String =
    formatWeekdayInBrowser(epochDay.toDouble() * MILLIS_PER_DAY)

actual fun formatWeekdayShort(epochDay: Long): String =
    formatWeekdayShortInBrowser(epochDay.toDouble() * MILLIS_PER_DAY)

actual fun formatMonthYear(epochDay: Long): String =
    formatMonthYearInBrowser(epochDay.toDouble() * MILLIS_PER_DAY)

actual fun formatMonthYearShort(epochDay: Long): String =
    formatMonthYearShortInBrowser(epochDay.toDouble() * MILLIS_PER_DAY)

actual fun formatDayRange(start: Long, end: Long): String =
    formatDayRangeInBrowser(start.toDouble() * MILLIS_PER_DAY, end.toDouble() * MILLIS_PER_DAY)

actual fun formatDayAndMonth(epochDay: Long): String =
    formatDayAndMonthInBrowser(epochDay.toDouble() * MILLIS_PER_DAY)

actual fun formatLanguageDateRange(start: Long, end: Long): String =
    formatDateRangeInBrowser(start.toDouble() * MILLIS_PER_DAY, end.toDouble() * MILLIS_PER_DAY)

actual fun formatMonthRange(start: Long, end: Long): String =
    formatMonthRangeInBrowser(start.toDouble() * MILLIS_PER_DAY, end.toDouble() * MILLIS_PER_DAY)

actual fun localeFirstDayOfWeek(): Int = firstDayOfWeekInBrowser()

actual fun formatRelativeTime(span: TimeSpan): String =
    formatRelativeInBrowser(span.value, span.unit.intlName)

actual fun formatDuration(span: TimeSpan): String =
    formatDurationInBrowser(abs(span.value), span.unit.intlName)

private val TimeSpanUnit.intlName: String
    get() = when (this) {
        TimeSpanUnit.DAY -> "day"
        TimeSpanUnit.MONTH -> "month"
        TimeSpanUnit.YEAR -> "year"
    }

private const val MILLIS_PER_DAY = 86_400_000.0

@JsFun(
    """() => {
        const now = new Date();
        return Math.floor(
            Date.UTC(now.getFullYear(), now.getMonth(), now.getDate()) / 86400000
        );
    }""",
)
private external fun localTodayEpochDay(): Double

@JsFun("() => { const now = new Date(); return now.getTime() - now.getTimezoneOffset() * 60000; }")
private external fun localNowInBrowser(): Double

// The day itself, not its midnight in another time zone
@JsFun(
    """(millis) => new Date(millis).toLocaleDateString(
        globalThis.navigator?.language,
        { timeZone: 'UTC', dateStyle: 'medium' }
    )""",
)
private external fun formatDateInBrowser(millis: Double): String

@JsFun(
    """(millis) => new Date(millis).toLocaleDateString(
        globalThis.navigator?.language,
        { timeZone: 'UTC', weekday: 'long' }
    )""",
)
private external fun formatWeekdayInBrowser(millis: Double): String

@JsFun(
    """(millis) => new Date(millis).toLocaleDateString(
        globalThis.navigator?.language,
        { timeZone: 'UTC', month: 'long', day: 'numeric' }
    )""",
)
private external fun formatDayAndMonthInBrowser(millis: Double): String

@JsFun(
    """(millis) => new Date(millis).toLocaleDateString(
        globalThis.navigator?.language,
        { timeZone: 'UTC', weekday: 'short' }
    )""",
)
private external fun formatWeekdayShortInBrowser(millis: Double): String

@JsFun(
    """(millis) => new Date(millis).toLocaleDateString(
        globalThis.navigator?.language,
        { timeZone: 'UTC', year: 'numeric', month: 'long' }
    )""",
)
private external fun formatMonthYearInBrowser(millis: Double): String

@JsFun(
    """(millis) => new Date(millis).toLocaleDateString(
        globalThis.navigator?.language,
        { timeZone: 'UTC', year: 'numeric', month: 'short' }
    )""",
)
private external fun formatMonthYearShortInBrowser(millis: Double): String

@JsFun(
    """(start, end) => new Intl.DateTimeFormat(
        globalThis.navigator?.language,
        { timeZone: 'UTC', month: 'short', day: 'numeric' }
    ).formatRange(new Date(start), new Date(end))""",
)
private external fun formatDayRangeInBrowser(start: Double, end: Double): String

@JsFun(
    """(start, end) => new Intl.DateTimeFormat(
        globalThis.navigator?.language,
        { timeZone: 'UTC', dateStyle: 'medium' }
    ).formatRange(new Date(start), new Date(end))""",
)
private external fun formatDateRangeInBrowser(start: Double, end: Double): String

@JsFun(
    """(start, end) => new Intl.DateTimeFormat(
        globalThis.navigator?.language,
        { timeZone: 'UTC', year: 'numeric', month: 'short' }
    ).formatRange(new Date(start), new Date(end))""",
)
private external fun formatMonthRangeInBrowser(start: Double, end: Double): String

// Intl counts from Monday (1) to Sunday (7); browsers without week info start on Monday
@JsFun(
    """() => {
        try {
            const locale = new Intl.Locale(globalThis.navigator?.language ?? 'en');
            const info = locale.getWeekInfo ? locale.getWeekInfo() : locale.weekInfo;
            if (info) return info.firstDay % 7;
        } catch (e) {}
        return 1;
    }""",
)
private external fun firstDayOfWeekInBrowser(): Int

// "auto" says "yesterday" instead of "1 day ago"
@JsFun(
    """(value, unit) => new Intl.RelativeTimeFormat(
        globalThis.navigator?.language,
        { numeric: 'auto' }
    ).format(value, unit)""",
)
private external fun formatRelativeInBrowser(value: Int, unit: String): String

@JsFun(
    """(value, unit) => new Intl.NumberFormat(
        globalThis.navigator?.language,
        { style: 'unit', unit: unit, unitDisplay: 'long' }
    ).format(value)""",
)
private external fun formatDurationInBrowser(value: Int, unit: String): String
