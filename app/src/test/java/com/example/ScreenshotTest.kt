package com.example

import com.example.data.model.CsvSampleItem
import com.example.data.model.ExtractionStatus
import com.example.data.model.LegacyCsvFile
import com.example.data.model.OutputFormat
import com.example.data.util.CsvParserUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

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
}
