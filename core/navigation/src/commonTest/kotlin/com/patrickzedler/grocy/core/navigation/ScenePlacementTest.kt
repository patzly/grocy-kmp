package com.patrickzedler.grocy.core.navigation

import kotlin.test.Test
import kotlin.test.assertEquals

class ScenePlacementTest {

    private val start = mapOf(LIST_PANE_KEY to true, SCENE_KEY to "start")
    private val startDetail = mapOf(DETAIL_PANE_KEY to true, SCENE_KEY to "start")
    private val chores = mapOf(LIST_PANE_KEY to true, SCENE_KEY to "chores")
    private val choreDetail = mapOf(DETAIL_PANE_KEY to true, SCENE_KEY to "chores")
    private val page = emptyMap<String, Any>()
    private val ownScreen = ownScreenMetadata()

    @Test
    fun aDetailOpenedFromItsListStaysAsDeclared() {
        val placements = scenePlacements(listOf(chores, choreDetail))

        assertEquals(listOf(ScenePlacement(), ScenePlacement()), placements)
    }

    @Test
    fun aDetailOpenedFromAnotherDetailOfItsSceneReturnsToIt() {
        val placements = scenePlacements(listOf(chores, choreDetail, choreDetail))

        assertEquals(ScenePlacement(isOnDetail = true), placements.last())
    }

    @Test
    fun aPageWithoutAListOpensBesideTheListItCameFrom() {
        val placements = scenePlacements(listOf(start, page))

        assertEquals(ScenePlacement(joinsScene = "start"), placements.last())
    }

    @Test
    fun aPageOpenedFromADetailLiesOnItAndReturnsToIt() {
        val placements = scenePlacements(listOf(start, startDetail, page))

        assertEquals(ScenePlacement(joinsScene = "start", isOnDetail = true), placements.last())
    }

    @Test
    fun aDetailOfAnotherListOpensInTheCurrentScene() {
        val placements = scenePlacements(listOf(start, startDetail, choreDetail))

        assertEquals(ScenePlacement(joinsScene = "start", isOnDetail = true), placements.last())
    }

    @Test
    fun pagesOnAJoinedPageStayInItsScene() {
        val placements = scenePlacements(listOf(start, page, page))

        assertEquals(ScenePlacement(joinsScene = "start", isOnDetail = true), placements.last())
    }

    @Test
    fun aListStartsASceneOfItsOwn() {
        val placements = scenePlacements(listOf(start, startDetail, chores, page))

        assertEquals(ScenePlacement(), placements[2])
        assertEquals(ScenePlacement(joinsScene = "chores"), placements[3])
    }

    @Test
    fun aScreenOfItsOwnStaysOnItsOwn() {
        val placements = scenePlacements(listOf(start, startDetail, ownScreen))

        assertEquals(ScenePlacement(), placements.last())
    }

    @Test
    fun whatOpensFromAScreenOfItsOwnIsOnItsOwnToo() {
        val placements = scenePlacements(listOf(start, ownScreen, page, choreDetail))

        assertEquals(listOf(ScenePlacement(), ScenePlacement()), placements.takeLast(2))
    }

    @Test
    fun aDetailWithoutItsListStartsItsSceneForWhatFollows() {
        val placements = scenePlacements(listOf(ownScreen, choreDetail, page))

        assertEquals(ScenePlacement(), placements[1])
        assertEquals(ScenePlacement(joinsScene = "chores", isOnDetail = true), placements[2])
    }

    @Test
    fun aDetailBackInItsSceneAfterAJoinedPageStaysAsDeclared() {
        val placements = scenePlacements(listOf(chores, page, choreDetail))

        assertEquals(ScenePlacement(isOnDetail = true), placements.last())
    }
}
