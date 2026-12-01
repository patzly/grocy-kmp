package com.patrickzedler.grocy.feature.calendar.api

import androidx.navigation3.runtime.NavKey
import com.patrickzedler.grocy.core.model.calendar.CalendarView
import com.patrickzedler.grocy.core.navigation.DetailRoute
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/**
 * Grocy's "Calendar" in [view] on [day] ("YYYY-MM-DD") if given, e.g. from a widget, else today
 * in the view the user chose last. With [productId] the product's overview opens over it, what a
 * product's event does. Whether it fills the window ([fillsWindow]) is decided when it opens and
 * stays while the user changes the view.
 */
@Serializable
@SerialName("calendar")
data class CalendarRoute(
    val view: CalendarView? = null,
    val day: String? = null,
    val productId: Int? = null,
) : DetailRoute

/**
 * Whether the calendar fills the window on its own like the meal plan, in every view but the
 * list, which opens beside the list it was opened from, e.g. the start screen.
 */
val CalendarRoute.fillsWindow: Boolean
    get() = view != CalendarView.LIST

val calendarRouteSerializers = SerializersModule {
    polymorphic(NavKey::class) {
        subclass(CalendarRoute::class, CalendarRoute.serializer())
    }
}
