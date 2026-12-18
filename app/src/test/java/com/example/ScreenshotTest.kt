package com.example

import com.example.data.model.CsvSampleItem
import com.example.data.model.ExtractionStatus
import com.example.data.model.LegacyCsvFile
import com.example.data.model.OutputFormat
import com.example.data.util.CsvParserUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ScreenshotTest {

    @Test
    fun parseCellReferenceHandlesStandardCells() {
        assertEquals(Pair(8, 1), CsvParserUtil.parseCellReference("B9"))
        assertEquals(Pair(0, 0), CsvParserUtil.parseCellReference("a1"))
        assertEquals(Pair(9, 26), CsvParserUtil.parseCellReference("AA10"))
        assertNull(CsvParserUtil.parseCellReference("invalid"))
    }

    @Test
    fun legacyDailyFilesSortNewestDateFirst() {
        val files = listOf(
            LegacyCsvFile("15_12_26.CSV", "content://1"),
            LegacyCsvFile("17_12_26.CSV", "content://2"),
            LegacyCsvFile("16_12_26.CSV", "content://3"),
        )
        val sorted = files.sortedWith(CsvParserUtil.legacyFileDateComparatorNewestFirst())
        assertEquals(listOf("17_12_26.CSV", "16_12_26.CSV", "15_12_26.CSV"), sorted.map { it.fileName })
    }

    @Test
    fun buildCombinedCsvSingleColumn() {
        val items = listOf(
            CsvSampleItem("1", "Sample_01.csv", "uri://1", "28.45", 28.45, "B9", 9, "B", ExtractionStatus.SUCCESS),
            CsvSampleItem("2", "Sample_02.csv", "uri://2", "Empty", null, "B9", 9, "B", ExtractionStatus.EMPTY_CELL),
        )
        val out = CsvParserUtil.buildCombinedCsvString(items, "B9", OutputFormat.SINGLE_COLUMN_ONLY)
        assertEquals("28.45\n-\n", out)
    }
    @Test
    fun csvParserPreservesQuotedDelimitersAndEscapedQuotes() {
        assertEquals(listOf("Sample, North", "12.5", "He said \"OK\""), CsvParserUtil.parseCsvLine("\"Sample, North\",12.5,\"He said \"\"OK\"\"\""))
    }

    @Test
    fun csvParserSupportsSemicolonDelimitedRows() {
        assertEquals(listOf("A", "B; C", "12.5"), CsvParserUtil.parseCsvLine("A;\"B; C\";12.5"))
    }

    @Test
    fun semicolonCsvSupportsDecimalCommaInSingleValueRows() {
        assertEquals(listOf("12,5", "sample"), CsvParserUtil.parseCsvLine("12,5;sample"))
    }

    @Test
    fun detailedCsvEscapesQuotesAndCommas() {
        val item = CsvSampleItem(
            "1", "Sample,\"North\".csv", "uri://1", "Value,\"High\"", 12.0,
            "B9", 9, "B", ExtractionStatus.SUCCESS,
        )
        val output = CsvParserUtil.buildCombinedCsvString(
            listOf(item), "B9", OutputFormat.DETAILED_WITH_FILENAMES,
        )
        assertTrue(output.contains("\"Sample,\"\"North\"\".csv\",\"Value,\"\"High\"\"\",\"Success\""))
    }

    @Test
    fun parseMultilineQuotedCsvRecords() {
        val file = File.createTempFile("adr-csv-", ".csv")
        try {
            file.writeText("A,\"first line\nsecond, line\",C\nx,y,z\n")
            val item = CsvParserUtil.extractCellFromCsvFile(file, "sample.csv", "file://sample", "B1")
            assertEquals(ExtractionStatus.SUCCESS, item.status)
            assertEquals("first line\nsecond, line", item.extractedValue)
        } finally {
            file.delete()
        }
    }

    @Test
    fun cellReferenceRejectsReferencesOutsideWorksheetBounds() {
        assertEquals(Pair(1_048_575, 16_383), CsvParserUtil.parseCellReference("XFD1048576"))
        assertNull(CsvParserUtil.parseCellReference("XFE1"))
        assertNull(CsvParserUtil.parseCellReference("A1048577"))
    }

}
