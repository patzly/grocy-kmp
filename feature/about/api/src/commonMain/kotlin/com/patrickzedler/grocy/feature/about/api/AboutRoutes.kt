package com.patrickzedler.grocy.feature.about.api

import androidx.navigation3.runtime.NavKey
import com.patrickzedler.grocy.core.navigation.DetailRoute
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

@Serializable
@SerialName("about")
data object AboutRoute : DetailRoute

val aboutRouteSerializers = SerializersModule {
    polymorphic(NavKey::class) {
        subclass(AboutRoute::class, AboutRoute.serializer())
    }
}
