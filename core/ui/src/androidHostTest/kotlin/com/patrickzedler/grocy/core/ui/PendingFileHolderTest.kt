package com.patrickzedler.grocy.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame

class PendingFileHolderTest {

    private val file = SavedFile("backup.json", byteArrayOf(1, 2))

    @Test
    fun fileSurvivesUntilTaken() {
        val holder = PendingFileHolder()

        holder.put(file)

        assertSame(file, holder.take())
    }

    @Test
    fun takenFileIsGoneAfterwards() {
        val holder = PendingFileHolder()
        holder.put(file)

        holder.take()

        assertNull(holder.take())
    }

    @Test
    fun aChosenTargetGetsTheFile() {
        val outcome = saveOutcome("content://backup", file)

        assertIs<SaveOutcome.Write<String>>(outcome)
        assertEquals("content://backup" to file, outcome.target to outcome.file)
    }

    @Test
    fun resultWithoutPendingFileFails() {
        val outcome = saveOutcome("content://backup", null)

        assertIs<SaveOutcome.Lost<String>>(outcome)
        assertEquals("content://backup", outcome.target)
    }

    @Test
    fun noTargetIsCancelled() {
        assertEquals(SaveOutcome.Cancelled, saveOutcome<String>(null, file))
    }
}
