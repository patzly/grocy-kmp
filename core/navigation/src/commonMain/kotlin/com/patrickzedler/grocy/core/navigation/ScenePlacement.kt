package com.patrickzedler.grocy.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey

// The scene key of a list or detail, Material's own key is internal
internal const val SCENE_KEY = "com.patrickzedler.grocy.scene"

// Marks screens that always fill the window on their own
internal const val OWN_SCREEN_KEY = "com.patrickzedler.grocy.ownScreen"

/**
 * Entry metadata of a screen that always fills the window on its own, also where two panes
 * would fit, e.g. the meal plan's week; what opens from it is a screen of its own as well.
 */
fun ownScreenMetadata(): Map<String, Any> = mapOf(OWN_SCREEN_KEY to true)

/**
 * Where an entry of the back stack lies. [joinsScene] is the scene it joins as detail, beside
 * that scene's list in place of the detail shown there; null keeps what its metadata says.
 * [isOnDetail]: the entry below it is a detail of the same scene, which its back button returns
 * to.
 */
internal data class ScenePlacement(val joinsScene: Any? = null, val isOnDetail: Boolean = false)

/**
 * The [ScenePlacement]s of a back stack whose entries have [metadata], from the bottom: a list
 * starts its scene and its details stay in it. Every other screen opens in the scene it was
 * opened from, as detail beside that scene's list, so back returns to the detail shown there
 * before; a screen of its own ([ownScreenMetadata]) ends the scene. Without a scene below, a
 * screen is on its own.
 */
internal fun scenePlacements(metadata: List<Map<String, Any>>): List<ScenePlacement> {
    // The scene of the entry below and whether that entry is one of its details
    var scene: Any? = null
    var belowIsDetail = false
    return metadata.map { entry ->
        val key = entry[SCENE_KEY]
        when {
            entry[LIST_PANE_KEY] == true -> {
                scene = key
                belowIsDetail = false
                ScenePlacement()
            }
            entry[OWN_SCREEN_KEY] == true -> {
                scene = null
                belowIsDetail = false
                ScenePlacement()
            }
            entry[DETAIL_PANE_KEY] == true && key == scene ->
                ScenePlacement(isOnDetail = belowIsDetail).also { belowIsDetail = true }
            scene != null ->
                ScenePlacement(joinsScene = scene, isOnDetail = belowIsDetail)
                    .also { belowIsDetail = true }
            else -> {
                // A detail without its list starts its scene, without the list's pane
                scene = key
                belowIsDetail = key != null
                ScenePlacement()
            }
        }
    }
}

/**
 * [provider] with every entry of [backStack] placed by [scenePlacements]. Placed entries are
 * kept while they stay the same: an entry equals another only with the same content lambda.
 */
@Composable
internal fun rememberScenePlacingProvider(
    backStack: List<NavKey>,
    provider: (NavKey) -> NavEntry<NavKey>,
): (NavKey) -> NavEntry<NavKey> {
    val placed = remember {
        mutableMapOf<Pair<NavEntry<NavKey>, ScenePlacement>, NavEntry<NavKey>>()
    }
    val keys = backStack.toList()
    val entries = keys.map(provider)
    val placements = scenePlacements(entries.map { it.metadata })
    placed.keys.retainAll { (entry, _) -> entry in entries }
    return { key ->
        val entry = provider(key)
        val placement = placements.getOrNull(keys.lastIndexOf(key)) ?: ScenePlacement()
        if (placement == ScenePlacement()) {
            entry
        } else {
            placed.getOrPut(entry to placement) { entry.placed(key, placement) }
        }
    }
}

private fun NavEntry<NavKey>.placed(key: NavKey, placement: ScenePlacement): NavEntry<NavKey> {
    val original = this
    return NavEntry(
        key = key,
        contentKey = contentKey,
        metadata = placement.joinsScene?.let { metadata + detailPaneMetadata(it) } ?: metadata,
    ) {
        CompositionLocalProvider(LocalIsOnDetail provides placement.isOnDetail) {
            original.Content()
        }
    }
}

// Provided to entries opened from a detail of their scene
private val LocalIsOnDetail = compositionLocalOf { false }

/**
 * Whether a detail beside its list was opened from another detail of the scene, which its back
 * button returns to; one opened from the list has none, the list's back leaves both.
 */
@Composable
fun isOpenedOnDetail(): Boolean = LocalIsOnDetail.current

/**
 * Whether a screen shows a back button: always on its own; beside a list only when opened from
 * another detail ([isOpenedOnDetail]), so two panes can always return to the previous one.
 */
@Composable
fun hasBackButton(): Boolean = !showsDetailBesideList() || isOpenedOnDetail()
