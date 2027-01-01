package com.videograbber.app.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class StringResourceParityTest {
    @Test
    fun everyStringResourceExistsInBothLanguages() {
        val resDir = findResDir()
        val zh = resourceKeys(File(resDir, "values/strings.xml"))
        val en = resourceKeys(File(resDir, "values-en/strings.xml"))

        assertTrue("Chinese strings.xml should not be empty", zh.isNotEmpty())
        assertEquals(
            "values-en/strings.xml must define exactly the same string/plural keys as values/strings.xml",
            zh,
            en
        )
    }

    private fun findResDir(): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(6) {
            for (relative in listOf("src/main/res", "app/src/main/res")) {
                val candidate = File(dir, relative)
                if (File(candidate, "values/strings.xml").isFile) {
                    return candidate
                }
            }
            dir = dir.parentFile ?: return@repeat
        }
        error("Could not locate app/src/main/res from ${System.getProperty("user.dir")}")
    }

    private fun resourceKeys(file: File): Set<String> {
        val document = DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(file)
        return buildSet {
            for (tag in listOf("string", "plurals")) {
                val nodes = document.getElementsByTagName(tag)
                for (i in 0 until nodes.length) {
                    val element = nodes.item(i) as Element
                    add(element.getAttribute("name"))
                }
            }
        }
    }
}
