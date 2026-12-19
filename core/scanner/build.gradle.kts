import com.android.build.api.dsl.KotlinMultiplatformAndroidHostTestCompilation

plugins {
    alias(libs.plugins.grocy.kmp.compose)
}

kotlin {
    android {
        // The Compose runtime calls android.os.Trace, which throws in host tests otherwise
        compilations.withType<KotlinMultiplatformAndroidHostTestCompilation>().configureEach {
            isReturnDefaultValues = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            // ScannerBehavior and LocalScannerCameraChoice take its CameraLens
            api(projects.core.model)
            implementation(projects.core.design)
            implementation(projects.core.resources)
            implementation(libs.jetbrains.lifecycle.runtime.compose)
        }
        androidMain.dependencies {
            // CameraFrame wraps ImageProxy, which other decoder modules need to read
            api(libs.androidx.camera.core)
            implementation(libs.androidx.camera.camera2)
            implementation(libs.androidx.camera.lifecycle)
            implementation(libs.androidx.camera.compose)
            implementation(libs.androidx.activity.compose)
            implementation(libs.zxing.core)
        }
        wasmJsMain.dependencies {
            npm("zxing-wasm", libs.versions.npm.zxing.wasm.get())
            implementation(libs.kotlinx.browser)
        }
    }
}
