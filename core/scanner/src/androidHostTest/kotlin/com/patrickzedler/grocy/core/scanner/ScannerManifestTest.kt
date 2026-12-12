package com.patrickzedler.grocy.core.scanner

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import org.w3c.dom.Element

class ScannerManifestTest {

    private val android = "http://schemas.android.com/apk/res/android"

    @Test
    fun cameraFeaturesAreOptional() {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val manifest = factory.newDocumentBuilder()
            .parse(File("src/androidMain/AndroidManifest.xml"))
        val features = manifest.getElementsByTagName("uses-feature")

        val required = (0 until features.length).map { features.item(it) as Element }
            .associate {
                it.getAttributeNS(android, "name") to it.getAttributeNS(android, "required")
            }

        assertEquals(
            mapOf(
                "android.hardware.camera" to "false",
                "android.hardware.camera.autofocus" to "false",
                "android.hardware.camera.any" to "false",
            ),
            required,
        )
    }
}
