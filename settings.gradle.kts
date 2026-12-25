pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    // Kotlin/Wasm adds download repositories for its tooling at project level;
    // they are ignored here and declared explicitly below instead
    repositoriesMode = RepositoriesMode.PREFER_SETTINGS
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()

        // Kotlin/Wasm tooling downloads
        exclusiveContent {
            forRepository {
                ivy("https://nodejs.org/dist") {
                    name = "Node.js"
                    patternLayout {
                        artifact("v[revision]/[artifact](-v[revision]-[classifier]).[ext]")
                    }
                    metadataSources { artifact() }
                }
            }
            filter { includeModule("org.nodejs", "node") }
        }
        exclusiveContent {
            forRepository {
                ivy("https://github.com/yarnpkg/yarn/releases/download") {
                    name = "Yarn"
                    patternLayout { artifact("v[revision]/[artifact](-v[revision]).[ext]") }
                    metadataSources { artifact() }
                }
            }
            filter { includeModule("com.yarnpkg", "yarn") }
        }
        exclusiveContent {
            forRepository {
                ivy("https://github.com/WebAssembly/binaryen/releases/download") {
                    name = "Binaryen"
                    patternLayout {
                        artifact(
                            "version_[revision]/binaryen-version_[revision]-[classifier].[ext]",
                        )
                    }
                    metadataSources { artifact() }
                }
            }
            filter { includeModule("com.github.webassembly", "binaryen") }
        }
    }
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")
enableFeaturePreview("STABLE_CONFIGURATION_CACHE")

rootProject.name = "grocy-kmp"

// Applications
include(":apps:android-foss")
include(":apps:android-play")
include(":apps:shared")
include(":apps:wear")
include(":apps:web")

// Core Modules
include(":core:model")
include(":core:network")
include(":core:data")
include(":core:database")
include(":core:resources")
include(":core:design")
include(":core:navigation")
include(":core:ui")
include(":core:forms")
include(":core:productcard")
include(":core:scanner")
include(":core:scanner-mlkit")
include(":core:update-play")
include(":core:restore-credentials")
include(":core:wear")
include(":core:assistant")
include(":core:testing")

// Feature Modules
include(":feature:about:api")
include(":feature:about:impl")
include(":feature:batteries:api")
include(":feature:batteries:impl")
include(":feature:calendar:api")
include(":feature:calendar:impl")
include(":feature:equipment:api")
include(":feature:equipment:impl")
include(":feature:login:api")
include(":feature:login:impl")
include(":feature:chores:api")
include(":feature:chores:impl")
include(":feature:tasks:api")
include(":feature:tasks:impl")
include(":feature:masterdata:api")
include(":feature:masterdata:impl")
include(":feature:recipes:api")
include(":feature:recipes:impl")
include(":feature:settings:api")
include(":feature:settings:impl")
include(":feature:shoppinglist:api")
include(":feature:shoppinglist:impl")
include(":feature:start:api")
include(":feature:start:impl")
include(":feature:stock:api")
include(":feature:stock:impl")
