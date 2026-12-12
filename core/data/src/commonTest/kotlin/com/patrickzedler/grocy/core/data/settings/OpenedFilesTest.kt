package com.patrickzedler.grocy.core.data.settings

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class OpenedFilesTest {

    @Test
    fun aFileIsTakenOnlyOnce() {
        val files = OpenedFiles()
        val id = files.put(byteArrayOf(1, 2))

        assertContentEquals(byteArrayOf(1, 2), files.take(id))
        assertNull(files.take(id))
    }

    @Test
    fun everyFileHasItsOwnNumber() {
        val files = OpenedFiles()

        val first = files.put(byteArrayOf(1))
        val second = files.put(byteArrayOf(2))

        assertNotEquals(first, second)
        assertContentEquals(byteArrayOf(2), files.take(second))
        assertContentEquals(byteArrayOf(1), files.take(first))
    }

    @Test
    fun anUnknownNumberTakesNothing() {
        assertNull(OpenedFiles().take(7))
    }
}
