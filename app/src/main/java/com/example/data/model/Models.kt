package com.example.data.model

enum class LoggerMode { PRO, LEGACY }

enum class ExtractionStatus { SUCCESS, EMPTY_CELL, FILE_TOO_SHORT, READ_ERROR }

enum class OutputFormat { SINGLE_COLUMN_ONLY, DETAILED_WITH_FILENAMES }

/** Whether the phone is ready to read the machine's drive over OTG. */
enum class MachineStatus { NO_FOLDER, IDLE, CHECKING, NOT_MOUNTED, READY, ERROR }

/**
 * The state a machine card starts in. With a saved folder the app is simply idle and waiting for a
 * Sync; it only reports a problem after a Sync has actually failed.
 */
fun initialMachineStatus(hasSavedFolder: Boolean): MachineStatus =
    if (hasSavedFolder) MachineStatus.IDLE else MachineStatus.NO_FOLDER

data class CsvSampleItem(
    val id: String,
    val fileName: String,
    val uriString: String,
    val extractedValue: String,
    val numericValue: Double?,
    val targetCell: String = "B9",
    val rowNumber: Int = 9,
    val columnLetter: String = "B",
    val status: ExtractionStatus = ExtractionStatus.SUCCESS,
    val errorMessage: String? = null,
    val rawPreviewGrid: List<List<String>> = emptyList(),
)

data class BatchSummaryStats(
    val totalFiles: Int = 0,
    val successCount: Int = 0,
    val errorCount: Int = 0,
    val averageValue: Double = 0.0,
    val maxValue: Double = 0.0,
    val minValue: Double = 0.0,
    val totalSum: Double = 0.0,
)

data class TestSubFolder(
    val folderName: String,
    val uriString: String,
    val csvCount: Int,
    val lastModified: Long = 0L,
)

/** A pre-aggregated daily CSV file stored inside the old ADR LOGER's TESTS directory (e.g. 17_12_26.CSV). */
data class LegacyCsvFile(
    val fileName: String,
    val uriString: String,
    val sizeBytes: Long = 0L,
    val lastModified: Long = 0L,
)

data class LegacyPreviewData(
    val fileName: String,
    val uriString: String,
    val rawContent: String,
    val rows: List<List<String>>,
)
