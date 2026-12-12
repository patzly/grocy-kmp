package com.patrickzedler.grocy.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.snapshots.Snapshot
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.modules.SerializersModule

/**
 * The only way to change the back stack, so features never touch it directly.
 */
@Stable
class Navigator internal constructor(
    internal val backStack: NavBackStack<NavKey>,
    /** Writes the back stack into the browser history; null in tests. */
    internal val backStackCodec: BackStackCodec? = null,
) {

    /** The route on top, e.g. the detail shown beside its list. */
    val currentRoute: NavKey
        get() = backStack.last()

    fun navigate(route: Route) {
        backStack.add(route)
    }

    /** Opens [routes] at once, e.g. a list with the detail to show beside it. */
    fun navigateAll(routes: List<Route>) {
        backStack.addAll(routes)
    }

    fun goBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    // Asked before an entry with unsaved changes is replaced or removed from below
    private val leaveGuards = mutableMapOf<NavKey, LeaveGuard>()

    /**
     * Shows [route] as detail of the list on top: replaces the details shown beside the list (a
     * detail and those opened from it), otherwise opens it. Replaced details with unsaved
     * changes are asked first.
     */
    fun openDetail(route: DetailRoute) {
        val current = backStack.last()
        if (current !is DetailRoute) {
            backStack.add(route)
            return
        }
        if (current == route) return
        val replaced = backStack.subList(firstDetailIndex(), backStack.size).toList()
        guarded(replaced, LeaveRequest.OpenDetail(route))
    }

    // The first of the details on top, the one opened beside the list
    private fun firstDetailIndex(): Int = backStack.indexOfLast { it !is DetailRoute } + 1

    /** The route opened on [route], e.g. the detail shown beside a list; null on top. */
    fun routeAfter(route: NavKey): NavKey? {
        val index = backStack.lastIndexOf(route)
        return if (index == -1) null else backStack.getOrNull(index + 1)
    }

    /**
     * Leaves [route] and everything opened on top of it, e.g. a list with its detail beside it;
     * entries with unsaved changes on top are asked first.
     */
    fun goBack(from: Route) {
        val index = backStack.lastIndexOf(from)
        if (index < 1) return
        guarded(backStack.subList(index, backStack.size).toList(), LeaveRequest.GoBackFrom(from))
    }

    // The last of the left entries with a guard decides, the others are below it
    private fun guarded(left: List<NavKey>, request: LeaveRequest) {
        val guard = left.lastOrNull { it in leaveGuards }?.let { leaveGuards[it]?.onLeaveRequest }
        if (guard == null) perform(request) else guard(request)
    }

    /** Does what [request] asked for without asking a guard again, e.g. once the user agreed. */
    internal fun perform(request: LeaveRequest) {
        when (request) {
            is LeaveRequest.OpenDetail -> {
                if (backStack.last() !is DetailRoute) {
                    backStack.add(request.route)
                } else {
                    val first = firstDetailIndex()
                    backStack[first] = request.route
                    backStack.subList(first + 1, backStack.size).clear()
                }
            }
            is LeaveRequest.GoBackFrom -> {
                val start = backStack.lastIndexOf(request.route)
                if (start >= 1) backStack.subList(start, backStack.size).clear()
            }
        }
    }

    internal fun register(route: NavKey, guard: LeaveGuard) {
        leaveGuards[route] = guard
    }

    internal fun unregister(route: NavKey, guard: LeaveGuard) {
        if (leaveGuards[route] === guard) leaveGuards.remove(route)
    }

    // A request as text, so a form keeps where it was asked to go across a configuration change
    internal fun encode(request: LeaveRequest): String? {
        val codec = backStackCodec ?: return null
        return when (request) {
            is LeaveRequest.OpenDetail -> OPEN_DETAIL + codec.encode(listOf(request.route))
            is LeaveRequest.GoBackFrom -> GO_BACK_FROM + codec.encode(listOf(request.route))
        }
    }

    internal fun decodeLeaveRequest(text: String): LeaveRequest? {
        val route = backStackCodec?.decode(text.drop(1))?.singleOrNull()
        return when {
            text.startsWith(OPEN_DETAIL) && route is DetailRoute -> LeaveRequest.OpenDetail(route)
            text.startsWith(GO_BACK_FROM) && route is Route -> LeaveRequest.GoBackFrom(route)
            else -> null
        }
    }

    /**
     * Shows [stack] as back stack, e.g. the one a browser history entry stored, in one change:
     * the entries both have in common stay, so their screens keep their state.
     */
    internal fun restore(stack: List<NavKey>) {
        if (stack.isEmpty() || backStack.toList() == stack) return
        Snapshot.withMutableSnapshot {
            val common = backStack.zip(stack).takeWhile { (shown, wanted) -> shown == wanted }.size
            if (common == 0) {
                // Add first: the back stack must never be empty
                backStack.addAll(stack)
                backStack.subList(0, backStack.size - stack.size).clear()
            } else {
                backStack.subList(common, backStack.size).clear()
                backStack.addAll(stack.drop(common))
            }
        }
    }

    /**
     * Makes [route] the only entry, e.g. after login or logout, so back never crosses that
     * boundary.
     */
    fun replaceAll(route: Route) {
        // Add first: the back stack must never be empty, NavDisplay cannot show nothing
        backStack.add(route)
        backStack.subList(0, backStack.lastIndex).clear()
    }
}

/**
 * [routeSerializers] must register every route under NavKey, because Web has no reflection for
 * state saving.
 *
 * On the web a reload restores the back stack the browser history kept, if it starts with
 * [startRoute]; otherwise, e.g. after a logout in another tab, the app starts on [startRoute].
 */
@Composable
fun rememberNavigator(
    startRoute: Route,
    routeSerializers: SerializersModule,
): Navigator {
    val configuration = remember(routeSerializers) {
        SavedStateConfiguration { serializersModule = routeSerializers }
    }
    val codec = remember(routeSerializers) { BackStackCodec(routeSerializers) }
    val initialBackStack = remember(codec, startRoute) {
        restoredBackStack(codec)?.takeIf { it.first() == startRoute } ?: listOf(startRoute)
    }
    val backStack = rememberNavBackStack(configuration, *initialBackStack.toTypedArray())
    return remember(backStack, codec) { Navigator(backStack, codec) }
}

/** The back stack the browser history kept for the current page, null on Android. */
internal expect fun restoredBackStack(codec: BackStackCodec): List<NavKey>?

/** Where the navigator was asked to go from a route with a [LeaveGuard]. */
sealed interface LeaveRequest {
    /** [Navigator.openDetail] of [route]. */
    data class OpenDetail(val route: DetailRoute) : LeaveRequest

    /** [Navigator.goBack] from [route]. */
    data class GoBackFrom(val route: Route) : LeaveRequest
}

/**
 * Lets the screen of a route ask before the navigator leaves it from elsewhere, e.g. when
 * another item of the list beside it is chosen. While [onLeaveRequest] is set, leaving calls it
 * with the request instead; the screen [perform]s it once the user agrees.
 */
@Stable
class LeaveGuard internal constructor(private val navigator: Navigator) {
    var onLeaveRequest: ((LeaveRequest) -> Unit)? = null

    /** Does what [request] asked for, without asking again. */
    fun perform(request: LeaveRequest) {
        navigator.perform(request)
    }

    /** Saves a pending request with the screen's state, e.g. while the user is asked about it. */
    val requestSaver: Saver<LeaveRequest?, String> = Saver(
        save = { request -> request?.let(navigator::encode) },
        restore = navigator::decodeLeaveRequest,
    )
}

/** A [LeaveGuard] for [route], registered while the route's content is shown. */
@Composable
fun Navigator.rememberLeaveGuard(route: NavKey): LeaveGuard {
    val guard = remember(this, route) { LeaveGuard(this) }
    DisposableEffect(this, route, guard) {
        register(route, guard)
        onDispose { unregister(route, guard) }
    }
    return guard
}

private const val OPEN_DETAIL = "d"
private const val GO_BACK_FROM = "b"
