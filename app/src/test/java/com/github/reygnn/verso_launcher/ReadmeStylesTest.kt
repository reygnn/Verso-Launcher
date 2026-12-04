package com.github.reygnn.verso_launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The styles README.md offers to copy into a config file: every "home" line of them, commented
 * out or not, is one that [ConfigText.parse] takes. A source scan: it reads README.md, so it
 * reruns in sourceScanTest when that file alone changes.
 */
class ReadmeStylesTest {

    /** The repo root: unit tests run with the module directory as the working directory. */
    private val root: File = if (File("src/main").isDirectory) File("..") else File(".")

    @Test fun `every home line README offers is one, commented out or not`() {
        val lines = File(root, "README.md").readLines()
            .map { it.trim().removePrefix("#").trim() }
            .filter { it.startsWith("home ") }
        assertTrue("README has no style blocks", lines.size >= 14)
        for (line in lines) assertEquals(line, emptyList<ConfigLine>(), ConfigText.parse(line).badLines)
    }
}
