plugins {
    alias(libs.plugins.grocy.android.application)
    alias(libs.plugins.compose.compiler)
    // The routes are kept across process death as serialized keys
    alias(libs.plugins.kotlin.serialization)
}

android {
    defaultConfig {
        minSdk {
            version = release(libs.versions.android.wear.minSdk.get().toInt())
        }
        // Must differ from the phone app, both share one Play Store listing
        versionCode = providers.gradleProperty("grocy.versionCode").get().toInt() + 1_000_000
    }
}

// The watch app is no multiplatform module, the tests run with everyone else's
tasks.register("allTests") {
    group = "verification"
    description = "Runs the watch app's unit tests, like allTests of the multiplatform modules."
    dependsOn("testDebugUnitTest")
}

dependencies {
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.kotlinx.serialization.json)
    implementation(projects.core.data)
    implementation(projects.core.database)
    implementation(projects.core.network)
    implementation(projects.core.resources)
    implementation(projects.core.wear)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.wear.compose.foundation)
    implementation(libs.androidx.wear.compose.material3)
    implementation(libs.androidx.wear.compose.navigation3)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.jetbrains.lifecycle.viewmodel.navigation3)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.androidx.wear.input)
    implementation(libs.androidx.glance.wear)
    implementation(libs.androidx.glance.wear.core)
    implementation(libs.androidx.compose.remote.creation.compose)
    implementation(libs.androidx.compose.remote.core)
    implementation(libs.androidx.wear.compose.remote.material3)
    implementation(libs.androidx.wear.watchface.complications.data.source)
    implementation(libs.jetbrains.lifecycle.runtime.compose)
    implementation(libs.jetbrains.lifecycle.viewmodel.compose)
    implementation(libs.materialkolor)
    implementation(libs.play.services.wearable)
}
