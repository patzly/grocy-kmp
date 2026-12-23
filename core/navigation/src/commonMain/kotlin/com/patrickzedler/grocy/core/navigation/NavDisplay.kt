package com.patrickzedler.grocy.core.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Transition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LookaheadScope
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import com.patrickzedler.grocy.core.design.component.LocalIsScreenEntering
import com.patrickzedler.grocy.core.design.component.LocalShowsPanes

private const val SMALLER_SCALE = 0.9f
private const val LARGER_SCALE = 1.1f

/**
 * The screens of [navigator]'s back stack, lists and their details side by side where the
 * window is wide enough, shared as [paneLayout] says.
 */
@Composable
fun GrocyNavDisplay(
    navigator: Navigator,
    modifier: Modifier = Modifier,
    paneLayout: PaneLayout = PaneLayout.Default,
    entries: EntryProviderScope<NavKey>.() -> Unit,
) {
    val scaleSpec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    val fadeSpec = MaterialTheme.motionScheme.slowEffectsSpec<Float>()

    // Forward: the new screen grows in, the old one grows out towards the user
    val forwardTransition = remember(fadeSpec, scaleSpec) {
        scaleFadeTransition(
            enterScale = SMALLER_SCALE,
            exitScale = LARGER_SCALE,
            fadeSpec = fadeSpec,
            scaleSpec = scaleSpec,
        )
    }
    // Back: the mirrored movement
    val backwardTransition = remember(fadeSpec, scaleSpec) {
        scaleFadeTransition(
            enterScale = LARGER_SCALE,
            exitScale = SMALLER_SCALE,
            fadeSpec = fadeSpec,
            scaleSpec = scaleSpec,
        )
    }

    // A back the browser animated already (its back gesture preview) must not animate twice
    var skipPopTransition by remember { mutableStateOf(false) }
    BrowserBackIntegration(navigator, onUserAgentTransition = { skipPopTransition = true })
    LaunchedEffect(skipPopTransition) {
        if (skipPopTransition) {
            // The pop starts in the next frame, afterwards transitions animate again
            withFrameNanos {}
            withFrameNanos {}
            skipPopTransition = false
        }
    }

    // Screens without a pane of their own become a single pane where two would fit
    CompositionLocalProvider(LocalShowsPanes provides windowShowsPanes()) {
        NavDisplay(
            backStack = navigator.backStack,
            modifier = modifier,
            onBack = navigator::goBack,
            entryDecorators = listOf(
                // Keeps rememberSaveable state per entry
                rememberSaveableStateHolderNavEntryDecorator(),
                // Scopes each ViewModel to its entry, cleared when the entry leaves the back stack
                rememberViewModelStoreNavEntryDecorator(),
                // Keeps each entry's layout intact while it moves between scenes
                rememberLookaheadNavEntryDecorator(),
                // Fields wait with their focus until the screen stands still
                rememberEnteringNavEntryDecorator(),
            ),
            // Lists and their details side by side where the window is wide enough
            sceneStrategies = listOf(rememberListDetailStrategy(paneLayout)),
            // Both panes on one background, also between them
            sceneDecoratorStrategies = listOf(rememberPaneBackgroundDecorator()),
            // Screens without a list of their own open beside the list they came from
            entryProvider = rememberScenePlacingProvider(
                backStack = navigator.backStack,
                provider = entryProvider { entries() },
            ),
            transitionSpec = { forwardTransition },
            popTransitionSpec = { if (skipPopTransition) NoTransition else backwardTransition },
            predictivePopTransitionSpec = { backwardTransition },
        )
    }
}

/**
 * Gives each entry a lookahead scope of its own. A list moving out of the list-detail scene
 * (the window became narrower) left its items asking a lookahead pass of the scene they had
 * left for their text baselines, which threw and broke the layout.
 */
@Composable
private fun rememberLookaheadNavEntryDecorator(): NavEntryDecorator<NavKey> = remember {
    NavEntryDecorator { entry -> LookaheadScope { entry.Content() } }
}

/** Tells an entry's fields ([LocalIsScreenEntering]) whether its scene is still moving in. */
@Composable
private fun rememberEnteringNavEntryDecorator(): NavEntryDecorator<NavKey> = remember {
    NavEntryDecorator { entry ->
        val transition = LocalNavAnimatedContentScope.current.transition
        val isEntering = remember(transition) { { isEntering(transition) } }
        CompositionLocalProvider(LocalIsScreenEntering provides isEntering) { entry.Content() }
    }
}

/** A transition of a scene that has not arrived yet where it is going: visible. */
internal fun isEntering(transition: Transition<EnterExitState>): Boolean =
    isEntering(transition.currentState, transition.targetState)

internal fun isEntering(current: EnterExitState, target: EnterExitState): Boolean =
    target == EnterExitState.Visible && current != EnterExitState.Visible

private val NoTransition = EnterTransition.None togetherWith ExitTransition.None

private fun scaleFadeTransition(
    enterScale: Float,
    exitScale: Float,
    fadeSpec: FiniteAnimationSpec<Float>,
    scaleSpec: FiniteAnimationSpec<Float>,
): ContentTransform {
    val enter = fadeIn(animationSpec = fadeSpec) +
            scaleIn(initialScale = enterScale, animationSpec = scaleSpec)
    val exit = fadeOut(animationSpec = fadeSpec) +
            scaleOut(targetScale = exitScale, animationSpec = scaleSpec)
    return enter togetherWith exit
}
