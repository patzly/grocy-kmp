package com.patrickzedler.grocy.apps.shared

import android.content.Intent
import android.nfc.NfcAdapter
import android.os.Build
import com.patrickzedler.grocy.core.data.settings.SettingsBackup
import com.patrickzedler.grocy.core.model.notifications.NotificationKind
import com.patrickzedler.grocy.feature.recipes.api.RecipeFormRoute
import com.patrickzedler.grocy.feature.recipes.api.RecipeRoute
import com.patrickzedler.grocy.feature.settings.api.SettingsRoute
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.w3c.dom.Element

class AppWindowsTest {

    @Test
    fun newWindowStartsAnotherTaskBesideTheCurrentOne() {
        val flags = newWindowIntentFlags()

        assertEquals(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
                Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT,
            flags,
        )
    }

    @Test
    fun newWindowsAreOfferedWhereTheDeviceShowsWindows() {
        val s = Build.VERSION_CODES.S

        assertTrue(offersNewWindows(s, isInMultiWindowMode = true, isPc = false, 400))
        assertTrue(offersNewWindows(s, isInMultiWindowMode = false, isPc = true, 400))
        assertTrue(offersNewWindows(s, isInMultiWindowMode = false, isPc = false, 600))
        assertFalse(offersNewWindows(s, isInMultiWindowMode = false, isPc = false, 411))
    }

    @Test
    fun newWindowsNeedAndroid12() {
        val offered = offersNewWindows(
            Build.VERSION_CODES.R,
            isInMultiWindowMode = true,
            isPc = true,
            smallestScreenWidthDp = 800,
        )

        assertFalse(offered)
    }

    @Test
    fun linkOfAViewIntentOpensItsPage() {
        val requests = WindowRequests()

        requests.open(action = Intent.ACTION_VIEW, dataString = "grocy://recipe?id=4")

        assertEquals(RecipeRoute(4), requests.openedRoute.value)
    }

    @Test
    fun linkOfAnNfcTagOpensItsPage() {
        val requests = WindowRequests()

        requests.open(
            action = NfcAdapter.ACTION_NDEF_DISCOVERED,
            dataString = "grocy://recipe?id=4",
        )

        assertEquals(RecipeRoute(4), requests.openedRoute.value)
    }

    @Test
    fun dataOfOtherActionsOpensNothing() {
        val requests = WindowRequests()

        requests.open(action = Intent.ACTION_MAIN, dataString = "grocy://recipe?id=4")

        assertNull(requests.openedRoute.value)
    }

    @Test
    fun appInfoOpensTheSettings() {
        val requests = WindowRequests()

        requests.open(action = Intent.ACTION_APPLICATION_PREFERENCES)

        assertEquals(SettingsRoute, requests.openedRoute.value)
    }

    @Test
    fun sharedRecipePageBecomesANewRecipe() {
        val requests = WindowRequests()

        requests.open(action = Intent.ACTION_SEND, sharedText = "https://example.com/soup")

        assertEquals(
            RecipeFormRoute(importUrl = "https://example.com/soup"),
            requests.openedRoute.value,
        )
    }

    @Test
    fun notificationShowsItsFeature() {
        val requests = WindowRequests()
        val kind = NotificationKind.entries.first()

        requests.open(action = Intent.ACTION_MAIN, notification = kind)

        assertEquals(kind, requests.openedNotification.value)
    }

    @Test
    fun aViewedContentUriIsAnOpenedFile() {
        assertTrue(opensFile(Intent.ACTION_VIEW, "content"))
    }

    @Test
    fun linksAndOtherActionsAreNoOpenedFile() {
        assertFalse(opensFile(Intent.ACTION_VIEW, "grocy"))
        assertFalse(opensFile(Intent.ACTION_VIEW, "file"))
        assertFalse(opensFile(Intent.ACTION_SEND, "content"))
        assertFalse(opensFile(Intent.ACTION_VIEW, null))
    }

    @Test
    fun backupsOpenByTheirTypeAndExtension() {
        val types = elementsOf("src/androidMain/AndroidManifest.xml", "data")
            .map { it.getAttributeNS(ANDROID, "mimeType") }
        val patterns = elementsOf("src/androidMain/AndroidManifest.xml", "data")
            .map { it.getAttributeNS(ANDROID, "pathPattern") }

        assertTrue(SettingsBackup.MIME_TYPE in types)
        assertTrue(patterns.any { it.endsWith(".${SettingsBackup.EXTENSION}") })
    }

    @Test
    fun launchModeAllowsWindowsOnlyWhereAndroidKnowsIt() {
        val activity = elementsOf("src/androidMain/AndroidManifest.xml", "activity")
            .single { it.getAttributeNS(ANDROID, "name").endsWith(".MainActivity") }
        val property = activity.getElementsByTagName("property").item(0) as Element

        assertEquals("@integer/main_launch_mode", activity.getAttributeNS(ANDROID, "launchMode"))
        // ActivityInfo.LAUNCH_SINGLE_TASK and LAUNCH_SINGLE_INSTANCE_PER_TASK
        assertEquals("2", launchModeIn("values"))
        assertEquals("4", launchModeIn("values-v31"))
        assertEquals(
            "android.window.PROPERTY_SUPPORTS_MULTI_INSTANCE_SYSTEM_UI",
            property.getAttributeNS(ANDROID, "name"),
        )
        assertEquals("true", property.getAttributeNS(ANDROID, "value"))
    }

    private fun WindowRequests.open(
        action: String?,
        dataString: String? = null,
        sharedText: String? = null,
        notification: NotificationKind? = null,
    ) = openPageOf(
        action = action,
        dataString = dataString,
        categories = null,
        widgetLink = null,
        sharedText = sharedText,
        notification = notification,
    )

    private fun launchModeIn(directory: String): String =
        elementsOf("src/androidMain/res/$directory/launch_mode.xml", "integer")
            .single { it.getAttribute("name") == "main_launch_mode" }
            .textContent.trim()

    private fun elementsOf(path: String, tag: String): List<Element> {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val nodes = factory.newDocumentBuilder().parse(File(path)).getElementsByTagName(tag)
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    private companion object {
        const val ANDROID = "http://schemas.android.com/apk/res/android"
    }
}
