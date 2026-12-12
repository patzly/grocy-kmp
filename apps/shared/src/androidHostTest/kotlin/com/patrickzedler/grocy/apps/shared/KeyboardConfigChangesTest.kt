package com.patrickzedler.grocy.apps.shared

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import org.w3c.dom.Element

class KeyboardConfigChangesTest {

    private val android = "http://schemas.android.com/apk/res/android"

    @Test
    fun everyActivityKeepsRunningWhenAKeyboardIsPluggedIn() {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val manifest = factory.newDocumentBuilder()
            .parse(File("src/androidMain/AndroidManifest.xml"))
        val activities = manifest.getElementsByTagName("activity")

        val configChanges = (0 until activities.length).map { activities.item(it) as Element }
            .associate {
                it.getAttributeNS(android, "name").substringAfterLast('.') to
                    it.getAttributeNS(android, "configChanges")
            }

        assertEquals(
            mapOf(
                "MainActivity" to "keyboard|keyboardHidden|navigation",
                "ShoppingListWidgetConfigureActivity" to "keyboard|keyboardHidden|navigation",
            ),
            configChanges,
        )
    }
}
