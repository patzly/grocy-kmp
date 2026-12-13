package com.patrickzedler.grocy.apps.shared.widget

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.w3c.dom.Element

class WidgetPreviewTest {

    private val res = File("src/androidMain/res")

    private val widgets = res.resolve("xml").listFiles { file ->
        file.name.startsWith("widget_") && file.name.endsWith("_info.xml")
    }.orEmpty().sortedBy { it.name }

    @Test
    fun everyWidgetHasAPreviewForOldAndNewPickers() {
        assertEquals(4, widgets.size)
        widgets.forEach { widget ->
            val provider = root(widget)

            val image = provider.getAttributeNS(ANDROID, "previewImage")
            val layout = provider.getAttributeNS(ANDROID, "previewLayout")

            assertTrue(image.startsWith("@drawable/"), "${widget.name} has no previewImage")
            assertTrue(layout.startsWith("@layout/"), "${widget.name} has no previewLayout")
            assertTrue(res.resolve("drawable/${image.removePrefix("@drawable/")}.xml").exists())
            assertTrue(res.resolve("layout/${layout.removePrefix("@layout/")}.xml").exists())
        }
    }

    @Test
    fun previewImagesOnlyUseColorsWithANightValue() {
        val day = colorNames(res.resolve("values/colors.xml"))
        val night = colorNames(res.resolve("values-night/colors.xml"))
        widgets.forEach { widget ->
            val image = root(widget).getAttributeNS(ANDROID, "previewImage")
                .removePrefix("@drawable/")

            val used = COLOR.findAll(res.resolve("drawable/$image.xml").readText())
                .map { it.groupValues[1] }.toSet()

            assertTrue(used.isNotEmpty())
            assertTrue(day.containsAll(used), "$image uses a color without value")
            assertTrue(night.containsAll(used), "$image uses a color without night value")
        }
    }

    private fun root(file: File): Element {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        return factory.newDocumentBuilder().parse(file).documentElement
    }

    private fun colorNames(file: File): Set<String> {
        val nodes = root(file).getElementsByTagName("color")
        return (0 until nodes.length).map { (nodes.item(it) as Element).getAttribute("name") }
            .toSet()
    }

    private companion object {
        const val ANDROID = "http://schemas.android.com/apk/res/android"
        val COLOR = Regex("""@color/(\w+)""")
    }
}
