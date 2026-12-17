package com.patrickzedler.grocy.feature.about.impl

import kotlin.test.Test
import kotlin.test.assertEquals

class PrivacyPolicyTest {

    @Test
    fun germanOpensTheGermanPolicy() {
        assertEquals("https://grocy.patrickzedler.com/privacy/de/", privacyPolicyUrl("de-AT"))
    }

    @Test
    fun everyOtherLanguageOpensTheEnglishPolicy() {
        assertEquals("https://grocy.patrickzedler.com/privacy/", privacyPolicyUrl("fr"))
    }
}
