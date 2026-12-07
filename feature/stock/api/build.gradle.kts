plugins {
    alias(libs.plugins.grocy.kmp.library)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // bookingRoute takes the BookingKind of core:model
            api(projects.core.model)
            api(projects.core.navigation)
        }
        // JVM only: on Wasm these tests would link the Compose runtime of the navigation
        getByName("androidHostTest").dependencies {
            implementation(libs.kotlinx.serialization.json)
        }
    }
}
