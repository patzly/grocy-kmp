plugins {
    alias(libs.plugins.grocy.kmp.compose)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.model)
            // RefreshErrorEffect takes the RefreshError of core:data
            api(projects.core.data)
            implementation(projects.core.design)
            implementation(projects.core.resources)
            // SessionsViewModel, which the features create
            api(libs.jetbrains.lifecycle.viewmodel.compose)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
        androidMain.dependencies {
            // The photo picker of rememberImagePicker
            implementation(libs.androidx.activity.compose)
            // The proxy of the browser login's WebView, the same as the app's requests take
            implementation(libs.androidx.webkit)
        }
    }
}
