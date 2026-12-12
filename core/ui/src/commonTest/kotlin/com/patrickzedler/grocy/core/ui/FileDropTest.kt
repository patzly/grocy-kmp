package com.patrickzedler.grocy.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FileDropTest {

    @Test
    fun anImageOfAnyKindIsTakenWhereImagesAre() {
        assertTrue(acceptsDrop(listOf("image/png"), "image/*"))
    }

    @Test
    fun aPdfIsNotTakenWhereImagesAre() {
        assertFalse(acceptsDrop(listOf("application/pdf"), "image/*"))
    }

    @Test
    fun oneMatchingTypeAmongSeveralIsEnough() {
        assertTrue(acceptsDrop(listOf("text/plain", "application/pdf"), "application/pdf"))
    }

    @Test
    fun starsForBothTakeEverything() {
        assertTrue(acceptsDrop(listOf("application/zip"), "*/*"))
    }

    @Test
    fun caseAndParametersDoNotMatter() {
        assertTrue(acceptsDrop(listOf("Application/JSON; charset=utf-8"), "application/json"))
    }

    @Test
    fun aDragWithoutTypesOrWithBrokenOnesIsNotTaken() {
        assertFalse(acceptsDrop(emptyList(), "image/*"))
        assertFalse(acceptsDrop(listOf("image", "/png", ""), "image/*"))
    }

    @Test
    fun oneDroppedFileIsRead() {
        assertNull(dropRejectionOf(1))
    }

    @Test
    fun severalDroppedFilesAreRefused() {
        assertEquals(DropRejection.TooMany, dropRejectionOf(3))
    }

    @Test
    fun aDropWithoutFilesIsUnreadable() {
        assertEquals(DropRejection.Unreadable, dropRejectionOf(0))
    }

    @Test
    fun aNewDragClearsTheLastRefusal() {
        val state = DropTargetState()
        state.dropped(DropRejection.TooMany)

        state.hover(true)

        assertTrue(state.isHovered)
        assertNull(state.rejection)
    }

    @Test
    fun aRefusedDropEndsTheHoverAndKeepsWhy() {
        val state = DropTargetState()
        state.hover(true)

        state.dropped(DropRejection.Unreadable)

        assertFalse(state.isHovered)
        assertEquals(DropRejection.Unreadable, state.rejection)
    }

    @Test
    fun aDragLeavingKeepsTheLastRefusal() {
        val state = DropTargetState()
        state.dropped(DropRejection.TooMany)

        state.hover(false)

        assertEquals(DropRejection.TooMany, state.rejection)
    }
}
