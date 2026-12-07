package com.patrickzedler.grocy.core.model.text

import android.content.res.Resources
import java.util.IllformedLocaleException
import java.util.Locale

/**
 * The locale dates are written in: the app language with the region of the device and its
 * regional preferences (the first day of the week, Android 14+), so English in Germany writes
 * "24 Oct 2026" instead of the US "Oct 24, 2026". The app language's own region wins.
 */
fun regionalDateLocale(): Locale {
    val app = Locale.getDefault()
    val system = systemLocale()
    cache?.let { if (it.app == app && it.system == system) return it.locale }
    return regionalLocale(app, system).also { cache = RegionalLocaleCache(app, system, it) }
}

/** [app] with the region and first day of the week of [system] where it names none itself. */
internal fun regionalLocale(app: Locale, system: Locale): Locale = try {
    val builder = Locale.Builder().setLocale(app)
    if (app.country.isEmpty() && system.country.isNotEmpty()) builder.setRegion(system.country)
    val firstDay = system.getUnicodeLocaleType(FIRST_DAY_KEY)
    if (firstDay != null && app.getUnicodeLocaleType(FIRST_DAY_KEY) == null) {
        builder.setUnicodeLocaleKeyword(FIRST_DAY_KEY, firstDay)
    }
    builder.build()
} catch (_: IllformedLocaleException) {
    // Legacy locales like ja_JP_JP the builder rejects stay as they are
    app
}

/** The first day of the week [locale]'s preferences name, 0 for Sunday; null for none. */
internal fun preferredFirstDayOfWeek(locale: Locale): Int? =
    locale.getUnicodeLocaleType(FIRST_DAY_KEY)
        ?.let { WEEKDAYS.indexOf(it) }
        ?.takeIf { it >= 0 }

// The system's locale also while the app has a language of its own
private fun systemLocale(): Locale = try {
    Resources.getSystem().configuration.locales[0]
} catch (_: RuntimeException) {
    // Host tests run against Android's stubs, without resources
    Locale.getDefault()
}

private class RegionalLocaleCache(val app: Locale, val system: Locale, val locale: Locale)

@Volatile
private var cache: RegionalLocaleCache? = null

// Android 14's regional preference of the first day of the week, a Unicode locale extension
private const val FIRST_DAY_KEY = "fw"

// The values of the "fw" extension from Sunday on
private val WEEKDAYS = listOf("sun", "mon", "tue", "wed", "thu", "fri", "sat")
