plugins {
    alias(libs.plugins.grocy.kmp.library)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.model)
            // HttpClient is part of the public API (GrocyApi constructor)
            api(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }
        wasmJsMain.dependencies {
            implementation(libs.ktor.client.js)
            // The fetch types of the Js engine's request hook
            implementation(libs.kotlinx.browser)
        }
        commonTest.dependencies {
            implementation(libs.ktor.client.mock)
        }
        getByName("androidHostTest").dependencies {
            // Certificates for a real TLS server
            implementation(libs.okhttp.tls)
            // Android's TLS library, for the key exchange Java's does not know
            implementation(libs.conscrypt.openjdk)
        }
    }
}
