package com.patrickzedler.grocy.core.model

/**
 * How dates are shown: as the app language writes them, or in one of the common numeric formats
 * for those whose device has no regional setting for it (Android has none for the date format).
 */
enum class AppDateFormat {
    /** The app language with the device's region, e.g. "Dec 31, 2026" in American English. */
    SYSTEM,

    /** "31.12.2026" */
    DAY_MONTH_YEAR_DOTS,

    /** "31/12/2026" */
    DAY_MONTH_YEAR_SLASHES,

    /** "12/31/2026" */
    MONTH_DAY_YEAR,

    /** "2026-12-31", like Grocy stores dates. */
    ISO,
}
