package com.patrickzedler.grocy.core.navigation

import androidx.compose.runtime.saveable.SaverScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

class NavigatorTest {

    private val backStack = NavBackStack<NavKey>(First)
    private val navigator = Navigator(backStack)

    @Test
    fun navigateAddsRouteOnTop() {
        navigator.navigate(Second)

        assertEquals(listOf(First, Second), backStack.toList())
    }

    @Test
    fun navigateAllAddsTheRoutesOnTopInTheirOrder() {
        navigator.navigateAll(listOf(Second, Third))

        assertEquals(listOf(First, Second, Third), backStack.toList())
    }

    @Test
    fun goBackRemovesTopRoute() {
        navigator.navigate(Second)
        navigator.navigate(Third)

        navigator.goBack()

        assertEquals(listOf(First, Second), backStack.toList())
    }

    @Test
    fun restoreKeepsTheCommonStartAndShowsTheRest() {
        navigator.navigate(Second)
        navigator.navigate(Third)

        navigator.restore(listOf(First, Third))

        assertEquals(listOf(First, Third), backStack.toList())
    }

    @Test
    fun restoreReplacesABackStackWithAnotherStart() {
        navigator.navigate(Second)

        navigator.restore(listOf(Third, Second))

        assertEquals(listOf(Third, Second), backStack.toList())
    }

    @Test
    fun restoreOfAnEmptyBackStackChangesNothing() {
        navigator.restore(emptyList())

        assertEquals(listOf(First), backStack.toList())
    }

    @Test
    fun goBackKeepsTheLastRoute() {
        navigator.goBack()

        assertEquals(listOf(First), backStack.toList())
    }

    @Test
    fun replaceAllLeavesOnlyTheNewRoute() {
        navigator.navigate(Second)

        navigator.replaceAll(Third)

        assertEquals(listOf(Third), backStack.toList())
    }

    @Test
    fun replaceAllWithCurrentRouteKeepsOneEntry() {
        navigator.replaceAll(First)

        assertEquals(listOf(First), backStack.toList())
    }

    @Test
    fun openDetailFromTheListAddsIt() {
        navigator.navigate(Second)

        navigator.openDetail(Detail(1))

        assertEquals(listOf(First, Second, Detail(1)), backStack.toList())
    }

    @Test
    fun openDetailReplacesTheDetailBesideTheList() {
        navigator.navigate(Second)
        navigator.openDetail(Detail(1))

        navigator.openDetail(Detail(2))

        assertEquals(listOf(First, Second, Detail(2)), backStack.toList())
    }

    @Test
    fun openDetailOfAListOpenedFromADetailAddsIt() {
        // The start screen with the master data beside it, then the products
        navigator.openDetail(Detail(1))
        navigator.navigate(Second)

        navigator.openDetail(Detail(2))

        assertEquals(listOf(First, Detail(1), Second, Detail(2)), backStack.toList())
    }

    @Test
    fun openDetailAsksADetailWithUnsavedChangesFirst() {
        navigator.navigate(Second)
        navigator.openDetail(Detail(1))
        var pendingLeave: LeaveRequest? = null
        val guard = LeaveGuard(navigator).apply { onLeaveRequest = { pendingLeave = it } }
        navigator.register(Detail(1), guard)

        navigator.openDetail(Detail(2))

        assertEquals(listOf(First, Second, Detail(1)), backStack.toList())
        pendingLeave?.let(guard::perform)
        assertEquals(listOf(First, Second, Detail(2)), backStack.toList())
    }

    @Test
    fun openDetailReplacesADetailAndTheOneOpenedFromIt() {
        navigator.navigate(Second)
        navigator.openDetail(Detail(1))
        navigator.navigate(Detail(3))

        navigator.openDetail(Detail(2))

        assertEquals(listOf(First, Second, Detail(2)), backStack.toList())
    }

    @Test
    fun openDetailAsksADetailBelowTheTopWithUnsavedChanges() {
        navigator.navigate(Second)
        navigator.openDetail(Detail(1))
        navigator.navigate(Detail(3))
        var pendingLeave: LeaveRequest? = null
        val guard = LeaveGuard(navigator).apply { onLeaveRequest = { pendingLeave = it } }
        navigator.register(Detail(1), guard)

        navigator.openDetail(Detail(2))

        assertEquals(listOf(First, Second, Detail(1), Detail(3)), backStack.toList())
        pendingLeave?.let(guard::perform)
        assertEquals(listOf(First, Second, Detail(2)), backStack.toList())
    }

    @Test
    fun goBackFromAListAlsoLeavesItsDetail() {
        navigator.navigate(Second)
        navigator.openDetail(Detail(1))

        navigator.goBack(from = Second)

        assertEquals(listOf(First), backStack.toList())
    }

    @Test
    fun goBackFromAListAsksItsDetailWithUnsavedChanges() {
        navigator.navigate(Second)
        navigator.openDetail(Detail(1))
        var asked = false
        val guard = LeaveGuard(navigator).apply { onLeaveRequest = { asked = true } }
        navigator.register(Detail(1), guard)

        navigator.goBack(from = Second)

        assertTrue(asked)
        assertEquals(listOf(First, Second, Detail(1)), backStack.toList())
    }

    @Test
    fun unregisteredGuardsAreNotAsked() {
        navigator.navigate(Second)
        navigator.openDetail(Detail(1))
        val guard = LeaveGuard(navigator).apply { onLeaveRequest = { error("asked") } }
        navigator.register(Detail(1), guard)

        navigator.unregister(Detail(1), guard)
        navigator.openDetail(Detail(2))

        assertEquals(listOf(First, Second, Detail(2)), backStack.toList())
    }

    @Test
    fun routeAfterIsTheRouteOpenedOnIt() {
        navigator.openDetail(Detail(1))
        navigator.navigate(Detail(2))

        assertEquals(Detail(1), navigator.routeAfter(First))
        assertNull(navigator.routeAfter(Detail(2)))
    }

    @Test
    fun guardedOpenDetailHandsOverRequest() {
        navigator.navigate(Second)
        navigator.openDetail(Detail(1))
        var request: LeaveRequest? = null
        val guard = LeaveGuard(navigator).apply { onLeaveRequest = { request = it } }
        navigator.register(Detail(1), guard)

        navigator.openDetail(Detail(2))

        assertEquals(LeaveRequest.OpenDetail(Detail(2)), request)
    }

    @Test
    fun guardedGoBackHandsOverRequest() {
        navigator.navigate(Second)
        navigator.openDetail(Detail(1))
        var request: LeaveRequest? = null
        val guard = LeaveGuard(navigator).apply { onLeaveRequest = { request = it } }
        navigator.register(Detail(1), guard)

        navigator.goBack(from = Second)

        assertEquals(LeaveRequest.GoBackFrom(Second), request)
    }

    @Test
    fun performedOpenDetailReplacesDetailWithoutAsking() {
        navigator.navigate(Second)
        navigator.openDetail(Detail(1))
        val guard = LeaveGuard(navigator).apply { onLeaveRequest = { error("asked") } }
        navigator.register(Detail(1), guard)

        guard.perform(LeaveRequest.OpenDetail(Detail(2)))

        assertEquals(listOf(First, Second, Detail(2)), backStack.toList())
    }

    @Test
    fun performedGoBackFromRemovesEntriesAbove() {
        navigator.navigate(Second)
        navigator.openDetail(Detail(1))
        navigator.navigate(Detail(3))
        val guard = LeaveGuard(navigator).apply { onLeaveRequest = { error("asked") } }
        navigator.register(Detail(1), guard)

        guard.perform(LeaveRequest.GoBackFrom(Second))

        assertEquals(listOf(First), backStack.toList())
    }

    @Test
    fun leaveRequestSurvivesCodecRoundTrip() {
        val saving = Navigator(backStack, BackStackCodec(routeSerializers))
        val saver = LeaveGuard(saving).requestSaver
        val requests = listOf(LeaveRequest.OpenDetail(Detail(2)), LeaveRequest.GoBackFrom(Second))

        val restored = requests.map { request ->
            saver.restore(with(saver) { SaverScope { true }.save(request) }!!)
        }

        assertEquals(requests, restored)
    }

    @Test
    fun noRequestIsSavedAsNothing() {
        val saver = LeaveGuard(Navigator(backStack, BackStackCodec(routeSerializers))).requestSaver

        assertNull(with(saver) { SaverScope { true }.save(null) })
    }

    private val routeSerializers = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(Detail::class, Detail.serializer())
            subclass(First::class, First.serializer())
            subclass(Second::class, Second.serializer())
        }
    }

    @Serializable
    private data class Detail(val id: Int) : DetailRoute

    @Serializable
    private data object First : Route

    @Serializable
    private data object Second : Route

    @Serializable
    private data object Third : Route
}
