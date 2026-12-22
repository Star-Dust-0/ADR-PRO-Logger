package com.example.data.util

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.data.model.CsvSampleItem
import com.example.data.model.ExtractionStatus
import com.example.data.model.LegacyCsvFile
import com.example.data.model.OutputFormat
import com.example.data.model.TestSubFolder
import java.io.File
import java.io.BufferedReader
import java.io.InputStream
import java.math.BigInteger
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import java.util.regex.Pattern

object CsvParserUtil {

    // Compiled once: these used to be built on every comparison / every cell lookup.
    private val CELL_REF_PATTERN: Pattern = Pattern.compile("^([A-Z]+)([0-9]+)$")
    private val NATURAL_SORT_PATTERN: Pattern = Pattern.compile("(\\d+)|(\\D+)")

    /** Folder and daily-file names carry their date; parsed with java.time, which needs no per-call formatter. */
    private val FOLDER_DATE_FORMATS: List<DateTimeFormatter> = listOf(
        "dd_MM_yy", "dd_MM_yyyy", "dd-MM-yy", "dd-MM-yyyy", "dd.MM.yy", "dd.MM.yyyy",
        "yyyy_MM_dd", "yyyy-MM-dd", "yy_MM_dd", "yy-MM-dd",
    ).map { DateTimeFormatter.ofPattern(it, Locale.US) }

    /** "B9" -> (row 8, col 1); null when the code is not a valid cell reference. */
    fun parseCellReference(cellRef: String): Pair<Int, Int>? {
        val clean = cellRef.trim().uppercase(Locale.ROOT)
        val matcher = CELL_REF_PATTERN.matcher(clean)
        if (!matcher.matches()) return null
        val colStr = matcher.group(1) ?: return null
        val rowStr = matcher.group(2) ?: return null
        val row = (rowStr.toIntOrNull() ?: return null) - 1
        if (row < 0) return null
        var col = 0
        for (ch in colStr) {
            col = col * 26 + (ch - 'A') + 1
            if (col > 16_384) return null // Excel's final column is XFD.
        }
        if (row >= 1_048_576) return null // Excel's final row is 1,048,576.
        return Pair(row, col - 1)
    }

    /**
     * Parses a CSV record with quoted delimiters and escaped quotes.
     * Physical lines are assembled into records by readCsvRecord below.
     */
    /** Parse a physical CSV line; multi-line records are handled by readCsvRecord. */
    fun parseCsvLine(line: String): List<String> = parseCsvRecord(line)

    private fun parseCsvRecord(record: String): List<String> {
        if (record.isEmpty()) return emptyList()
        val delimiter = detectDelimiter(record)
        val cells = ArrayList<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var index = 0
        while (index < record.length) {
            val ch = record[index]
            when {
                ch == '"' && inQuotes && index + 1 < record.length && record[index + 1] == '"' -> {
                    cell.append('"')
                    index++
                }
                ch == '"' && (inQuotes || cell.isBlank()) -> inQuotes = !inQuotes
                ch == delimiter && !inQuotes -> {
                    cells.add(cell.toString().trim())
                    cell.setLength(0)
                }
                else -> cell.append(ch)
            }
            index++
        }
        cells.add(cell.toString().trim())
        return cells
    }

    private fun detectDelimiter(record: String): Char {
        var commas = 0
        var semicolons = 0
        var inQuotes = false
        var fieldHasContent = false
        var index = 0
        while (index < record.length) {
            val ch = record[index]
            when {
                ch == '"' && inQuotes && index + 1 < record.length && record[index + 1] == '"' -> index++
                ch == '"' && (inQuotes || !fieldHasContent) -> inQuotes = !inQuotes
                !inQuotes -> when (ch) {
                    ',' -> { commas++; fieldHasContent = false }
                    ';' -> { semicolons++; fieldHasContent = false }
                    '\n' -> fieldHasContent = false
                    else -> if (!ch.isWhitespace()) fieldHasContent = true
                }
            }
            index++
        }
        return if (semicolons > 0 && semicolons >= commas) ';' else ','
    }

    private fun csvEscape(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""

    /** Assemble physical lines until a quoted field closes. */
    private fun readCsvRecord(reader: BufferedReader): String? {
        val first = reader.readLine() ?: return null
        val record = StringBuilder(first)
        var quoted = false
        var fieldHasContent = false

        fun consume(line: String) {
            var i = 0
            while (i < line.length) {
                val ch = line[i]
                when {
                    ch == '"' && quoted && i + 1 < line.length && line[i + 1] == '"' -> i++
                    ch == '"' && (quoted || !fieldHasContent) -> quoted = !quoted
                    !quoted && (ch == ',' || ch == ';') -> fieldHasContent = false
                    !quoted && !ch.isWhitespace() -> fieldHasContent = true
                }
                i++
            }
        }

        consume(first)
        while (quoted) {
            val next = reader.readLine() ?: break
            record.append('\n').append(next)
            consume(next)
        }
        return record.toString()
    }

    private fun String?.isNullOrBlankCell(): Boolean = this == null || this.isBlank()

    /** Largest file the app will copy from the machine before giving up. */
    private const val MAX_SNAPSHOT_BYTES = 32L * 1024 * 1024

    /**
     * Copies one file into the app cache, so the machine's volume is touched once, briefly, and only
     * for reading. Parsing then happens on the copy and never on the volume itself.
     */
    fun snapshotToCache(context: Context, uri: Uri, fileName: String): File? {
        var out: File? = null
        return try {
            val dir = File(context.cacheDir, "machine_snapshot")
            if (!dir.exists()) dir.mkdirs()
            var safe = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            if (safe.isEmpty()) safe = "sample.csv"
            val target = File(dir, safe)
            out = target
            val input = context.contentResolver.openInputStream(uri) ?: run { target.delete(); return null }
            input.use { ins ->
                target.outputStream().use { os ->
                    val buf = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val n = ins.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > MAX_SNAPSHOT_BYTES) { target.delete(); return null }
                        os.write(buf, 0, n)
                    }
                }
            }
            if (target.length() > 0L) target else { target.delete(); null }
        } catch (_: Throwable) {
            out?.delete()
            null
        }
    }

    /** Reads raw text and parsed preview rows from a local cached CSV file. */
    fun readCsvPreview(file: File, maxRows: Int = 50): Pair<String, List<List<String>>> {
        // One pass over the file: the text and the preview rows come out of the same read.
        val raw = StringBuilder()
        val rows = ArrayList<List<String>>()
        file.bufferedReader(Charsets.UTF_8).use { reader ->
            var record = readCsvRecord(reader)
            while (record != null) {
                if (raw.isNotEmpty()) raw.append('\n')
                raw.append(record)
                if (rows.size < maxRows && record.isNotBlank()) rows.add(parseCsvRecord(record))
                record = readCsvRecord(reader)
            }
        }
        return raw.toString() to rows
    }

    /**
     * Extracts the target cell from a local file.
     *
     * [context] only supplies localized text: without it the item carries the status enum and no
     * message, and the UI shows its own localized label. No user-visible English is produced here.
     */
    fun extractCellFromCsvFile(
        file: File,
        fileName: String,
        uriString: String,
        targetCell: String = "B9",
        context: Context? = null,
    ): CsvSampleItem = try {
        file.bufferedReader(Charsets.UTF_8).use { reader ->
            extractCellFromReader(reader, fileName, uriString, targetCell, context)
        }
    } catch (e: Exception) {
        readErrorItem(fileName, uriString, targetCell, e.localizedMessage ?: context?.getString(R.string.parser_error_read))
    }

    /**
     * Extracts the target cell straight from an open stream, with no copy in the cache in between.
     * The caller owns the stream; this closes it.
     */
    fun extractCellFromInputStream(
        inputStream: InputStream,
        fileName: String,
        uriString: String,
        targetCell: String = "B9",
        context: Context? = null,
    ): CsvSampleItem = try {
        inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
            extractCellFromReader(reader, fileName, uriString, targetCell, context)
        }
    } catch (e: Exception) {
        readErrorItem(fileName, uriString, targetCell, e.localizedMessage ?: context?.getString(R.string.parser_error_read))
    }

    private fun readErrorItem(
        fileName: String,
        uriString: String,
        targetCell: String,
        message: String?,
    ): CsvSampleItem = CsvSampleItem(
        fileName, fileName, uriString, "-", null, targetCell, 0, "",
        ExtractionStatus.READ_ERROR, message, emptyList(),
    )

    /**
     * The single parse loop. It stops as soon as the target row is behind us and the preview is
     * full, so a sample file costs a handful of lines rather than the whole document.
     */
    private fun extractCellFromReader(
        reader: BufferedReader,
        fileName: String,
        uriString: String,
        targetCell: String,
        context: Context?,
    ): CsvSampleItem {
        val ref = parseCellReference(targetCell)
            ?: return CsvSampleItem(
                fileName, fileName, uriString, "-", null, targetCell, 0, "",
                ExtractionStatus.READ_ERROR, context?.getString(R.string.parser_error_invalid_cell), emptyList(),
            )
        val (targetRow, targetCol) = ref
        val preview = ArrayList<List<String>>()
        var rowIndex = 0
        var cellValue: String? = null
        var record = readCsvRecord(reader)
        while (record != null) {
            val cells = parseCsvRecord(record)
            if (preview.size < 20) preview.add(cells)
            if (rowIndex == targetRow && targetCol < cells.size) cellValue = cells[targetCol]
            rowIndex++
            if (rowIndex > targetRow && preview.size >= 20) break
            record = readCsvRecord(reader)
        }
        val letters = targetCell.filter { it.isLetter() }
        return if (rowIndex > targetRow) {
            if (cellValue.isNullOrBlankCell()) {
                CsvSampleItem(
                    fileName, fileName, uriString, "-", null, targetCell,
                    targetRow + 1, letters, ExtractionStatus.EMPTY_CELL,
                    context?.getString(R.string.parser_error_cell_empty, targetCell), preview,
                )
            } else {
                val v = cellValue ?: ""
                CsvSampleItem(
                    fileName, fileName, uriString, v, v.replace(",", ".").toDoubleOrNull(),
                    targetCell, targetRow + 1, letters, ExtractionStatus.SUCCESS, null, preview,
                )
            }
        } else {
            CsvSampleItem(
                fileName, fileName, uriString, "-", null, targetCell,
                targetRow + 1, letters, ExtractionStatus.FILE_TOO_SHORT,
                context?.getString(R.string.parser_error_short_file, rowIndex, targetRow + 1), preview,
            )
        }
    }

    /** Reads a URI straight from its provider, with no cache copy in between. */
    fun extractCellFromCsvUri(
        context: Context,
        uri: Uri,
        fileName: String,
        targetCell: String = "B9",
    ): CsvSampleItem {
        val stream = try {
            context.contentResolver.openInputStream(uri)
        } catch (_: Exception) {
            null
        } ?: return readErrorItem(fileName, uri.toString(), targetCell, context.getString(R.string.parser_error_copy))
        return extractCellFromInputStream(stream, fileName, uri.toString(), targetCell, context)
    }

    fun parseDateFromFolderName(name: String): Date? {
        val clean = name.trim()
        for (formatter in FOLDER_DATE_FORMATS) {
            try {
                val day = LocalDate.parse(clean, formatter)
                return Date.from(day.atStartOfDay(ZoneId.systemDefault()).toInstant())
            } catch (_: Exception) {
            }
        }
        return null
    }

    fun dateComparatorNewestFirst(): Comparator<TestSubFolder> = Comparator { f1, f2 ->
        val d1 = parseDateFromFolderName(f1.folderName)
        val d2 = parseDateFromFolderName(f2.folderName)
        if (d1 != null && d2 != null) {
            val c = d2.compareTo(d1)
            if (c != 0) return@Comparator c
        } else {
            if (d1 != null) return@Comparator -1
            if (d2 != null) return@Comparator 1
        }
        val timeComp = f2.lastModified.compareTo(f1.lastModified)
        if (timeComp != 0 && f1.lastModified > 0 && f2.lastModified > 0) return@Comparator timeComp
        naturalSortComparator().compare(f2.folderName, f1.folderName)
    }

    /** Sorts legacy daily CSV files (e.g. 17_12_26.CSV) newest date first. */
    fun legacyFileDateComparatorNewestFirst(): Comparator<LegacyCsvFile> = Comparator { f1, f2 ->
        val stem1 = f1.fileName.substringBeforeLast('.')
        val stem2 = f2.fileName.substringBeforeLast('.')
        val d1 = parseDateFromFolderName(stem1)
        val d2 = parseDateFromFolderName(stem2)
        if (d1 != null && d2 != null) {
            val c = d2.compareTo(d1)
            if (c != 0) return@Comparator c
        } else {
            if (d1 != null) return@Comparator -1
            if (d2 != null) return@Comparator 1
        }
        val timeComp = f2.lastModified.compareTo(f1.lastModified)
        if (timeComp != 0 && f1.lastModified > 0 && f2.lastModified > 0) return@Comparator timeComp
        naturalSortComparator().compare(f2.fileName, f1.fileName)
    }

    fun naturalSortComparator(): Comparator<String> = Comparator { s1, s2 ->
        val m1 = NATURAL_SORT_PATTERN.matcher(s1)
        val m2 = NATURAL_SORT_PATTERN.matcher(s2)
        while (m1.find() && m2.find()) {
            val g1 = m1.group()
            val g2 = m2.group()
            val result = if (g1[0].isDigit() && g2[0].isDigit()) {
                val n1: BigInteger? = g1.toBigIntegerOrNull()
                val n2: BigInteger? = g2.toBigIntegerOrNull()
                if (n1 == null || n2 == null) g1.compareTo(g2) else n1.compareTo(n2)
            } else {
                g1.compareTo(g2, ignoreCase = true)
            }
            if (result != 0) return@Comparator result
        }
        s1.length.compareTo(s2.length)
    }

    fun buildCombinedCsvString(
        items: List<CsvSampleItem>,
        targetCell: String = "B9",
        format: OutputFormat = OutputFormat.SINGLE_COLUMN_ONLY,
    ): String {
        val sb = StringBuilder()
        when (format) {
            OutputFormat.SINGLE_COLUMN_ONLY -> for (item in items) {
                if (item.status == ExtractionStatus.SUCCESS) sb.append(item.extractedValue).append("\n")
                else sb.append("-").append("\n")
            }
            OutputFormat.DETAILED_WITH_FILENAMES -> {
                sb.append("File Name,Cell Value $targetCell,Status\n")
                for (item in items) {
                    val status = when (item.status) {
                        ExtractionStatus.SUCCESS -> "Success"
                        ExtractionStatus.EMPTY_CELL -> "Empty Cell"
                        ExtractionStatus.FILE_TOO_SHORT -> "Short File"
                        ExtractionStatus.READ_ERROR -> "Read Error"
                    }
                    sb.append(csvEscape(item.fileName)).append(',')
                        .append(csvEscape(item.extractedValue)).append(',')
                        .append(csvEscape(status)).append('\n')
                }
            }
        }
        return sb.toString()
    }

    fun createDemoLabFolder(context: Context, folderName: String = "29_07_26"): Pair<File, List<File>> {
        val demoDir = File(context.cacheDir, folderName)
        if (!demoDir.exists()) demoDir.mkdirs()
        val generated = ArrayList<File>()
        val sampleValues = listOf(28.45, 29.8, 31.1, 27.95, 30.5, 32.15, 28.9, 29.3, 30.8, 31.75)
        for (i in 1..10) {
            val fileName = "Sample_" + String.format(Locale.US, "%02d", i) + ".csv"
            val file = File(demoDir, fileName)
            val b9 = sampleValues[(i - 1) % sampleValues.size]
            val csv = StringBuilder()
            csv.append("Lab Name,Central Concrete & Materials Lab\n")
            csv.append("Test Type,Cube Compression Test (150x150mm)\n")
            csv.append("Folder Date,$folderName\n")
            csv.append("Sample ID,Sample-$i\n")
            csv.append("Curing Days,28 Days\n")
            csv.append("Machine Model,Hydraulic Press 2000kN\n")
            csv.append("Operator,Eng. Lab Tech\n")
            csv.append("Parameter,Value,Unit\n")
            csv.append("Peak Compressive Load,$b9,kN\n")
            csv.append("Compressive Strength," + String.format(Locale.US, "%.2f", b9 / 22.5) + ",MPa\n")
            csv.append("Failure Mode,Normal Columnar\n")
            csv.append("Test Status,PASSED\n")
            file.writeText(csv.toString(), Charsets.UTF_8)
            generated.add(file)
        }
        return Pair(demoDir, generated)
    }

    /** Creates a realistic pre-aggregated daily CSV file for testing legacy ADR LOGER mode. */
    fun createDemoLegacyFiles(context: Context): List<File> {
        val dir = File(context.cacheDir, "legacy_demo_tests")
        if (!dir.exists()) dir.mkdirs()
        val dates = listOf("17_12_26.CSV", "16_12_26.CSV", "15_12_26.CSV")
        val loads = listOf(642.5, 658.0, 671.2, 639.8, 655.4, 668.9)
        return dates.mapIndexed { idx, name ->
            val file = File(dir, name)
            val sb = StringBuilder()
            sb.append("Test No,Date,Time,Sample ID,Peak Load (kN),Strength (MPa)\n")
            loads.forEachIndexed { i, load ->
                val adjusted = load + idx * 4.5
                val mpa = String.format(Locale.US, "%.2f", adjusted / 22.5)
                sb.append("${i + 1},${name.substringBefore('.')},09:${10 + i * 7},CUBE-${i + 1},${String.format(Locale.US, "%.2f", adjusted)},$mpa\n")
            }
            file.writeText(sb.toString(), Charsets.UTF_8)
            file
        }
    }
}
