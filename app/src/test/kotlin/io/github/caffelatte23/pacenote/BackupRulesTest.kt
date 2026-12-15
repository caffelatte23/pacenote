package io.github.caffelatte23.pacenote

import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class BackupRulesTest {
    @Test
    fun allBackupModesIncludeDatabaseAndWalFiles() {
        val parser = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        val legacy = parser.parse(File("src/main/res/xml/backup_rules.xml"))
        val modern = parser.parse(File("src/main/res/xml/data_extraction_rules.xml"))
        for (section in listOf(
            legacy.documentElement,
            modern.getElementsByTagName("cloud-backup").item(0) as Element,
            modern.getElementsByTagName("device-transfer").item(0) as Element,
        )) {
            val includes = section.getElementsByTagName("include")
            val paths =
                List(includes.length) { index ->
                    val entry = includes.item(index) as Element
                    assertEquals("database", entry.getAttribute("domain"))
                    entry.getAttribute("path")
                }
            assertEquals(section.tagName, setOf("pacenote.db", "pacenote.db-wal", "pacenote.db-shm"), paths.toSet())
        }
    }
}
