plugins {
    alias(libs.plugins.grocy.kmp.compose)
}

kotlin {
    android {
        // The KMP Android library plugin skips assets by default, Compose Resources live there
        androidResources.enable = true
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.compose.components.resources)
        }
    }
}

compose.resources {
    // Res is used by every feature module, not only inside this one
    publicResClass = true
    packageOfResClass = "com.patrickzedler.grocy.core.resources"
}

// Transifex writes Hebrew only as values-iw, the old code Android reports; browsers ask for "he",
// and Compose Resources match qualifiers exactly, so the build adds the copy
val composeResourcesWithHebrew = tasks.register<Sync>("composeResourcesWithHebrew") {
    description = "Copies the Compose Resources, resolving Android's escapes, and adds values-he " +
        "from values-iw."
    from("src/commonMain/composeResources")
    from("src/commonMain/composeResources/values-iw") { into("values-he") }
    // Transifex writes strings in Android's format (\' \" \@ \?), Compose Resources shows the
    // backslash; escaped backslashes stay for Compose
    // Patterns match the path below each "from", which has no directory for the Hebrew copy
    val unescaped = listOf("values*/strings.xml", "strings.xml")
    // Gradle does not notice changed filters itself and would keep the old files
    inputs.property("unescaped", unescaped)
    filesMatching(unescaped) {
        filter { line ->
            line.replace(Regex("""(?<!\\)((?:\\\\)*)\\(['"@?])"""), "\$1\$2")
        }
    }
    into(layout.buildDirectory.dir("generated/composeResourcesWithHebrew/commonMain"))
}

compose.resources {
    customDirectory(
        sourceSetName = "commonMain",
        directoryProvider = layout.dir(composeResourcesWithHebrew.map { it.destinationDir }),
    )
}
