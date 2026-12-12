package com.patrickzedler.grocy.apps.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class HandoffTest {

    private val page = ShownPage("grocy://recipe?id=5", "https://grocy.example.com")

    @Test
    fun theServerLeavesTheDeviceOnlyAsItsHash() {
        val extras = Handoff.extrasOf(page)!!

        assertEquals("grocy://recipe?id=5", extras[Handoff.LINK])
        assertFalse(extras.values.any { "example.com" in it })
    }

    @Test
    fun theServersIdStaysTheSameAcrossVersions() {
        // A fixed literal, so devices of different app versions recognize each other
        assertEquals(
            "ae904f92465ceeb13cf1867533f2ca8674c21f11e4a986c2d2d4d04b9fd1dc61",
            Handoff.serverIdOf("https://grocy.example.com"),
        )
        assertEquals(
            Handoff.serverIdOf("https://grocy.example.com"),
            Handoff.serverIdOf(" HTTPS://Grocy.Example.com/ "),
        )
    }

    @Test
    fun theSameServerOpensThePage() {
        val extras = Handoff.extrasOf(page)!!

        val link = Handoff.linkToOpen(
            link = extras[Handoff.LINK],
            serverId = extras[Handoff.SERVER],
            ownServerUrl = "https://grocy.example.com/",
        )

        assertEquals("grocy://recipe?id=5", link)
    }

    @Test
    fun anotherServerOpensNothing() {
        val extras = Handoff.extrasOf(page)!!

        val link = Handoff.linkToOpen(
            link = extras[Handoff.LINK],
            serverId = extras[Handoff.SERVER],
            ownServerUrl = "https://other.example.com",
        )

        assertNull(link)
    }

    @Test
    fun aLoggedOutDeviceOpensNothing() {
        assertNull(Handoff.linkToOpen("grocy://tasks", "abc", ownServerUrl = null))
    }

    @Test
    fun aPageWithoutLinkHandsNothingOver() {
        assertNull(Handoff.extrasOf(null))
    }
}
