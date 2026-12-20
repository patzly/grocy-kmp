package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The unlock app is looked up under the name it has on Google Play: the app searched for another
 * one and never found it (issue 19).
 */
class UnlockPackageTest {

    // Gradle runs host tests in the module directory
    private val root = File("../..")

    private val unlockPackage = PackageManagerUnlockChecker.UNLOCK_PACKAGE

    @Test
    fun googlePlayLinkOpensTheAppThatIsLookedFor() {
        val strings = File(
            root,
            "core/resources/src/commonMain/composeResources/values/strings.xml",
        ).readText()

        assertTrue("store/apps/details?id=$unlockPackage<" in strings)
    }

    @Test
    fun playAppMaySeeTheUnlockApp() {
        val manifest = File(root, "apps/android-play/src/main/AndroidManifest.xml").readText()

        assertTrue("<package android:name=\"$unlockPackage\" />" in manifest)
    }
}
