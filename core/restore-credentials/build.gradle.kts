plugins {
    alias(libs.plugins.grocy.kmp.library)
    alias(libs.plugins.kotlin.serialization)
}

// Closed source (Google Play Services), so only the Play app may depend on this module
kotlin {
    sourceSets {
        commonMain.dependencies {
            // LoginBackup takes the CredentialStore
            api(projects.core.data)
            implementation(libs.kotlinx.serialization.json)
        }
        androidMain.dependencies {
            implementation(libs.androidx.credentials)
            implementation(libs.androidx.credentials.play.services.auth)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}
