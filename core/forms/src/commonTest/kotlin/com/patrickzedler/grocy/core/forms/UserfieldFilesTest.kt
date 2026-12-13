package com.patrickzedler.grocy.core.forms

import com.patrickzedler.grocy.core.model.masterdata.Userfield
import com.patrickzedler.grocy.core.model.masterdata.UserfieldType
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UserfieldFilesTest {

    private val field = Userfield(1, "products", "manual", "Manual", UserfieldType.FILE)

    @Test
    fun valuesWrittenByGrocyAreRead() {
        // btoa("x1.pdf") + "_" + btoa("Warranty.pdf"), as Grocy's web frontend stores it
        val file = decodeUserfieldFile("eDEucGRm_V2FycmFudHkucGRm")

        assertEquals(UserfieldFile("x1.pdf", "Warranty.pdf"), file)
    }

    @Test
    fun valuesAreWrittenLikeGrocy() {
        assertEquals(
            "eDEucGRm_V2FycmFudHkucGRm",
            encodeUserfieldFile(UserfieldFile("x1.pdf", "Warranty.pdf")),
        )
    }

    @Test
    fun otherValuesAreNoFile() {
        assertNull(decodeUserfieldFile(null))
        assertNull(decodeUserfieldFile(""))
        assertNull(decodeUserfieldFile("plain text"))
        assertNull(decodeUserfieldFile("_V2FycmFudHkucGRm"))
    }

    @Test
    fun aChosenFileGetsANewStoredNameWithItsExtension() {
        val file = newUserfieldFile("Warranty card.PDF", Random(1))

        assertTrue(Regex("[a-z0-9]{16}\\.pdf").matches(file.storedName), file.storedName)
        assertEquals("warrantycard.pdf", file.name)
        assertFalse(newUserfieldFile("a.pdf", Random(2)).storedName == file.storedName)
    }

    @Test
    fun anUntouchedFileIsNotSent() {
        val input = UserfieldInput(field, "eDEucGRm_V2FycmFudHkucGRm", filesEditable = true)

        assertFalse(input.isChanged)
        assertEquals("Warranty.pdf", input.file?.name)
    }

    @Test
    fun aChosenFileIsSentAsItsValue() {
        val input = UserfieldInput(field, null, filesEditable = true)

        input.fileChange = UserfieldFileChange.Replace(
            UserfieldFile("x2.pdf", "Bill.pdf"),
            byteArrayOf(1),
        )

        assertTrue(input.isChanged)
        assertEquals("eDIucGRm_QmlsbC5wZGY=", input.value)
    }

    @Test
    fun aDeletedFileEmptiesTheValue() {
        val input = UserfieldInput(field, "eDEucGRm_V2FycmFudHkucGRm", filesEditable = true)

        input.fileChange = UserfieldFileChange.Delete

        assertTrue(input.isChanged)
        assertEquals("", input.value)
        assertNull(input.file)
    }
}
