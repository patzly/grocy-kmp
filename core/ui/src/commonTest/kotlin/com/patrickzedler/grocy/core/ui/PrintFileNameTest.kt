package com.patrickzedler.grocy.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class PrintFileNameTest {

    @Test
    fun aTitleBecomesAPdfFileName() {
        assertEquals("Dishwasher manual.pdf", printFileNameOf("Dishwasher manual"))
    }

    @Test
    fun charactersFileSystemsRefuseBecomeSpaces() {
        assertEquals("Oven 2 3 manual.pdf", printFileNameOf("Oven: 2/3 <manual>"))
    }

    @Test
    fun aPdfKeepsItsEnding() {
        assertEquals("manual.PDF", printFileNameOf("manual.PDF"))
    }

    @Test
    fun anEmptyTitleStillNamesTheFile() {
        assertEquals("Grocy.pdf", printFileNameOf("  "))
    }
}
