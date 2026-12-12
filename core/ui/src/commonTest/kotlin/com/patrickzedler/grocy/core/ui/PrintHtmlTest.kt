package com.patrickzedler.grocy.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PrintHtmlTest {

    @Test
    fun markupOfTheDataIsPrintedAsText() {
        assertEquals(
            "&lt;script&gt;alert(&quot;x&quot;)&lt;/script&gt; &amp; Tom&#39;s",
            """<script>alert("x")</script> & Tom's""".escapeHtml(),
        )
    }

    @Test
    fun theTitleOfThePageIsEscaped() {
        val page = printPage(title = "<b>Soup</b>", language = "en", body = "")

        assertTrue("<title>&lt;b&gt;Soup&lt;/b&gt;</title>" in page)
        assertFalse("<b>Soup" in page)
    }

    @Test
    fun hebrewIsPrintedFromRightToLeft() {
        assertTrue("""dir="rtl"""" in printPage("x", "he", ""))
        assertTrue("""dir="rtl"""" in printPage("x", "iw", ""))
        assertTrue("""dir="ltr"""" in printPage("x", "de-AT", ""))
    }

    @Test
    fun onlyAPageThatAsksForItIsLandscape() {
        assertTrue("size: landscape" in printPage("x", "en", "", landscape = true))
        assertFalse("size: landscape" in printPage("x", "en", ""))
    }
}
