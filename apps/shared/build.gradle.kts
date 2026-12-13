plugins {
    alias(libs.plugins.grocy.kmp.compose)
}

kotlin {
    android {
        // Launcher icon, themes and backup rules, shared by both phone apps
        androidResources.enable = true
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.data)
            implementation(projects.core.database)
            implementation(projects.core.design)
            implementation(projects.core.forms)
            implementation(projects.core.navigation)
            implementation(projects.core.network)
            implementation(projects.core.resources)
            implementation(projects.core.ui)
            // PlatformDependencies exposes the barcode decoders of the platform by engine
            api(projects.core.scanner)
            api(projects.core.model)
            // AppGraph hands the Play app's AppFunctions their AssistantActions
            api(projects.core.assistant)
            implementation(projects.feature.batteries.api)
            implementation(projects.feature.batteries.impl)
            implementation(projects.feature.calendar.api)
            implementation(projects.feature.calendar.impl)
            implementation(projects.feature.equipment.api)
            implementation(projects.feature.equipment.impl)
            implementation(projects.feature.chores.api)
            implementation(projects.feature.chores.impl)
            implementation(projects.feature.tasks.api)
            implementation(projects.feature.tasks.impl)
            implementation(projects.feature.login.api)
            implementation(projects.feature.login.impl)
            implementation(projects.feature.masterdata.api)
            implementation(projects.feature.masterdata.impl)
            implementation(projects.feature.recipes.api)
            implementation(projects.feature.recipes.impl)
            implementation(projects.feature.start.api)
            implementation(projects.feature.start.impl)
            implementation(projects.feature.about.api)
            implementation(projects.feature.about.impl)
            implementation(projects.feature.settings.api)
            implementation(projects.feature.settings.impl)
            implementation(projects.feature.shoppinglist.api)
            implementation(projects.feature.shoppinglist.impl)
            implementation(projects.feature.stock.api)
            implementation(projects.feature.stock.impl)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core)
            implementation(libs.androidx.core.splashscreen)
            implementation(libs.androidx.glance.appwidget)
            implementation(libs.androidx.work.runtime)
            // The widgets' background tone of the theme
            implementation(libs.materialkolor)
            // A popup closing during a predictive back gesture crashed older versions
            implementation(libs.androidx.navigationevent.compose)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.serialization.json)
        }
    }
}
