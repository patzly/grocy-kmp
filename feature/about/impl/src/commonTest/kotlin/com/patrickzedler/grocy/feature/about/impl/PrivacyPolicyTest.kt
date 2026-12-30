package com.patrickzedler.grocy.feature.about.impl

import kotlin.test.Test
import kotlin.test.assertEquals

class PrivacyPolicyTest {

    @Test
    fun germanOpensTheGermanPolicy() {
        assertEquals(
            "https://patrickzedler.com/grocy-kmp/privacy/de/",
            privacyPolicyUrl("de-AT"),
        )
    }

    @Test
    fun everyOtherLanguageOpensTheEnglishPolicy() {
        assertEquals("https://patrickzedler.com/grocy-kmp/privacy/", privacyPolicyUrl("fr"))
    }
}
