package com.patrickzedler.grocy.feature.about.impl

private const val PRIVACY_POLICY_URL = "https://patrickzedler.com/grocy-kmp/privacy/"

/** The privacy policy in German for German [languageTag]s, otherwise in English. */
internal fun privacyPolicyUrl(languageTag: String): String =
    if (languageTag.substringBefore('-').equals("de", ignoreCase = true)) {
        "${PRIVACY_POLICY_URL}de/"
    } else {
        PRIVACY_POLICY_URL
    }
