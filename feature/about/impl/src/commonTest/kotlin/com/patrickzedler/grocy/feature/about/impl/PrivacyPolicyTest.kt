package com.patrickzedler.grocy.feature.about.impl

import kotlin.test.Test
import kotlin.test.assertEquals

class PrivacyPolicyTest {

    @Test
    fun germanOpensTheGermanPolicy() {
        assertEquals("https://grocy-privacy.patrickzedler.com/de/", privacyPolicyUrl("de-AT"))
    }

    @Test
    fun everyOtherLanguageOpensTheEnglishPolicy() {
        assertEquals("https://grocy-privacy.patrickzedler.com/", privacyPolicyUrl("fr"))
    }
}
