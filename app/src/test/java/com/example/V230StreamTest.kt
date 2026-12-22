package com.example

import com.example.data.model.ExtractionStatus
import com.example.data.model.MachineStatus
import com.example.data.model.initialMachineStatus
import com.example.data.util.CsvParserUtil
import com.example.data.util.resolveTargetDocumentId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.file.Files

/** v2.3.0: the merge reads straight from a stream, and a saved folder starts the card idle. */
class V230StreamTest {

    private fun fromStream(csv: String, cell: String = "B9") = CsvParserUtil.extractCellFromInputStream(
        ByteArrayInputStream(csv.toByteArray(Charsets.UTF_8)),
        "sample.csv",
        "content://sample/1",
        cell,
        null,
    )

    private fun rows(count: Int, lastValue: String): String =
        (1..count).joinToString("\n") { row -> if (row == 9) "x,$lastValue" else "x,$row" }

    @Test
    fun readsTheTargetCellFromAStream() {
        val item = fromStream(rows(12, "1234"))
        assertEquals(ExtractionStatus.SUCCESS, item.status)
        assertEquals("1234", item.extractedValue)
        assertEquals(1234.0, item.numericValue!!, 0.0001)
    }

    @Test
    fun emptyCellIsReportedAsEmpty() {
        val item = fromStream(rows(12, ""))
        assertEquals(ExtractionStatus.EMPTY_CELL, item.status)
        assertNull(item.numericValue)
    }

    @Test
    fun shortFileIsReportedAsShort() {
        val item = fromStream("x,1\nx,2\n")
        assertEquals(ExtractionStatus.FILE_TOO_SHORT, item.status)
    }

    @Test
    fun semicolonDelimitedFilesWork() {
        val csv = (1..12).joinToString("\n") { row -> if (row == 9) "x;42.5" else "x;$row" }
        val item = fromStream(csv)
        assertEquals(ExtractionStatus.SUCCESS, item.status)
        assertEquals(42.5, item.numericValue!!, 0.0001)
    }

    @Test
    fun quotedValuesAreUnquoted() {
        val csv = (1..12).joinToString("\n") { row -> if (row == 9) "x,\"7,5\"" else "x;$row" }
        val item = fromStream(csv, "B9")
        assertEquals(ExtractionStatus.SUCCESS, item.status)
        assertEquals("7,5", item.extractedValue)
    }

    @Test
    fun readingAFileLeavesNoCacheCopyBehind() {
        val dir = Files.createTempDirectory("adr-v230").toFile()
        val file = java.io.File(dir, "sample.csv")
        file.writeText(rows(12, "77"))
        val item = CsvParserUtil.extractCellFromCsvFile(file, "sample.csv", "file://sample.csv", "B9", null)
        assertEquals("77", item.extractedValue)
        assertEquals(listOf("sample.csv"), dir.list()!!.toList())
    }

    @Test
    fun aSavedFolderStartsIdleNotFailing() {
        assertEquals(MachineStatus.IDLE, initialMachineStatus(hasSavedFolder = true))
        assertEquals(MachineStatus.NO_FOLDER, initialMachineStatus(hasSavedFolder = false))
    }

    @Test
    fun aDateSubfolderUsesItsOwnDocumentId() {
        // Merge taps hand over content://.../tree/<TESTS>/document/<20_12_26>: the subfolder id wins.
        val id = resolveTargetDocumentId(
            isDocumentUri = true,
            documentId = { "20_12_26" },
            treeDocumentId = { "TESTS" },
        )
        assertEquals("20_12_26", id)
    }

    @Test
    fun aFolderPickedWithOpenDocumentTreeUsesTheTreeId() {
        val id = resolveTargetDocumentId(
            isDocumentUri = false,
            documentId = { "unused" },
            treeDocumentId = { "TESTS" },
        )
        assertEquals("TESTS", id)
    }

    @Test
    fun naturalSortKeepsSampleOrder() {
        val sorted = listOf("SAMPLE_10.csv", "SAMPLE_2.csv", "SAMPLE_1.csv")
            .sortedWith(CsvParserUtil.naturalSortComparator())
        assertEquals(listOf("SAMPLE_1.csv", "SAMPLE_2.csv", "SAMPLE_10.csv"), sorted)
    }
}
