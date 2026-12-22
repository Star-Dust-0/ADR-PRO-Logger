package com.example.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.SystemClock
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.db.AppDatabase
import com.example.data.db.BatchHistoryEntity
import com.example.data.model.BatchSummaryStats
import com.example.data.model.CsvSampleItem
import com.example.data.model.ExtractionStatus
import com.example.data.model.LegacyCsvFile
import com.example.data.model.LegacyPreviewData
import com.example.data.model.LoggerMode
import com.example.data.model.MachineStatus
import com.example.data.model.OutputFormat
import com.example.data.model.TestSubFolder
import com.example.data.model.initialMachineStatus
import com.example.data.util.CsvParserUtil
import com.example.utils.StoragePrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.concurrent.atomic.AtomicInteger
import java.util.Locale

class CsvAggregatorViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        const val PREFS_NAME = "ele_adr_pro_prefs"
        const val KEY_LOGGER_MODE = "logger_mode"
        const val KEY_TARGET_CELL = "target_cell"
        const val KEY_OUTPUT_FORMAT = "output_format"
        const val KEY_PRO_ROOT_URI = "saved_root_test_uri"
        const val KEY_PRO_ROOT_NAME = "saved_root_test_name"
        const val KEY_LEGACY_ROOT_URI = "saved_legacy_root_uri"
        const val KEY_LEGACY_ROOT_NAME = "saved_legacy_root_name"
        const val KEY_SAVE_TREE_URI = "save_tree_uri"
        const val KEY_SAVE_TREE_NAME = "save_tree_name"
    }

    private val db = AppDatabase.getDatabase(application)
    private val batchDao = db.batchDao()
    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // --- Mode selection (ADR LOGER PRO vs ADR LOGER) ---
    private val _loggerMode = MutableStateFlow(readSavedMode())
    val loggerMode: StateFlow<LoggerMode> = _loggerMode.asStateFlow()

    // --- Shared preferences / settings ---
    private val _targetCell = MutableStateFlow(prefs.getString(KEY_TARGET_CELL, "B9") ?: "B9")
    val targetCell: StateFlow<String> = _targetCell.asStateFlow()

    private val _outputFormat = MutableStateFlow(readSavedOutputFormat())
    val outputFormat: StateFlow<OutputFormat> = _outputFormat.asStateFlow()

    private val _saveTreeUriString = MutableStateFlow<String?>(prefs.getString(KEY_SAVE_TREE_URI, null))
    val saveTreeUriString: StateFlow<String?> = _saveTreeUriString.asStateFlow()

    private val _saveLocationName = MutableStateFlow<String?>(prefs.getString(KEY_SAVE_TREE_NAME, null))
    val saveLocationName: StateFlow<String?> = _saveLocationName.asStateFlow()

    // --- ADR LOGER PRO state ---
    private val _folderName = MutableStateFlow("")
    val folderName: StateFlow<String> = _folderName.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    private val _extractedItems = MutableStateFlow<List<CsvSampleItem>>(emptyList())
    val extractedItems: StateFlow<List<CsvSampleItem>> = _extractedItems.asStateFlow()

    private val _summaryStats = MutableStateFlow(BatchSummaryStats())
    val summaryStats: StateFlow<BatchSummaryStats> = _summaryStats.asStateFlow()

    private val _combinedCsvContent = MutableStateFlow("")
    val combinedCsvContent: StateFlow<String> = _combinedCsvContent.asStateFlow()

    private val _rootTestUriString = MutableStateFlow<String?>(prefs.getString(KEY_PRO_ROOT_URI, null))
    val rootTestUriString: StateFlow<String?> = _rootTestUriString.asStateFlow()

    private val _rootFolderName = MutableStateFlow<String?>(prefs.getString(KEY_PRO_ROOT_NAME, null))
    val rootFolderName: StateFlow<String?> = _rootFolderName.asStateFlow()

    private val _subFoldersList = MutableStateFlow<List<TestSubFolder>>(emptyList())
    val subFoldersList: StateFlow<List<TestSubFolder>> = _subFoldersList.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _machineStatus = MutableStateFlow(initialMachineStatus(_rootTestUriString.value != null))
    val machineStatus: StateFlow<MachineStatus> = _machineStatus.asStateFlow()

    // --- ADR LOGER (Legacy) state ---
    private val _legacyRootUriString = MutableStateFlow<String?>(prefs.getString(KEY_LEGACY_ROOT_URI, null))
    val legacyRootUriString: StateFlow<String?> = _legacyRootUriString.asStateFlow()

    private val _legacyRootFolderName = MutableStateFlow<String?>(prefs.getString(KEY_LEGACY_ROOT_NAME, null))
    val legacyRootFolderName: StateFlow<String?> = _legacyRootFolderName.asStateFlow()

    private val _legacyFilesList = MutableStateFlow<List<LegacyCsvFile>>(emptyList())
    val legacyFilesList: StateFlow<List<LegacyCsvFile>> = _legacyFilesList.asStateFlow()

    private val _isLegacySyncing = MutableStateFlow(false)
    val isLegacySyncing: StateFlow<Boolean> = _isLegacySyncing.asStateFlow()

    private val _legacyMachineStatus = MutableStateFlow(initialMachineStatus(_legacyRootUriString.value != null))
    val legacyMachineStatus: StateFlow<MachineStatus> = _legacyMachineStatus.asStateFlow()

    // One-shot events: a dialog or a toast must be delivered once, not replayed after a rotation.
    private val _legacyPreviewEvents = Channel<LegacyPreviewData>(Channel.BUFFERED)
    val legacyPreview = _legacyPreviewEvents.receiveAsFlow()

    @Suppress("unused")
    private val _legacyPreview = object {
        var value: LegacyPreviewData? = null
            set(v) {
                if (v != null) _legacyPreviewEvents.trySend(v)
            }
    }

    // --- History & Toast ---
    private val _historyList = MutableStateFlow<List<BatchHistoryEntity>>(emptyList())
    val historyList: StateFlow<List<BatchHistoryEntity>> = _historyList.asStateFlow()

    private val _toastEvents = Channel<String>(Channel.BUFFERED)
    val toastEvents = _toastEvents.receiveAsFlow()

    @Suppress("unused")
    private val _toastMessage = object {
        var value: String? = null
            set(v) {
                if (v != null) _toastEvents.trySend(v)
            }
    }

    /** Legacy export text waiting for the SAF picker; kept here so a recreated activity still has it. */
    var pendingLegacyExportContent: String? = null

    private var currentLoadedUris: List<Pair<String, Uri>> = emptyList()
    @Volatile private var cancelBatch = false

    // Only the newest scan / merge may publish state: an older one is cancelled instead of racing it.
    private var scanJob: Job? = null
    private var batchJob: Job? = null

    init {
        viewModelScope.launch {
            batchDao.getAllBatches().collectLatest { _historyList.value = it }
        }
        // Nothing on the machine is touched when the app opens: no scan, no listing, no read.
        migrateRootGrantToReadOnly(_rootTestUriString.value)
        migrateRootGrantToReadOnly(_legacyRootUriString.value)
    }

    private fun readSavedMode(): LoggerMode {
        val raw = prefs.getString(KEY_LOGGER_MODE, LoggerMode.PRO.name)
        return try {
            LoggerMode.valueOf(raw ?: LoggerMode.PRO.name)
        } catch (_: Exception) {
            LoggerMode.PRO
        }
    }

    private fun readSavedOutputFormat(): OutputFormat {
        val raw = prefs.getString(KEY_OUTPUT_FORMAT, OutputFormat.SINGLE_COLUMN_ONLY.name)
        return try {
            OutputFormat.valueOf(raw ?: OutputFormat.SINGLE_COLUMN_ONLY.name)
        } catch (_: Exception) {
            OutputFormat.SINGLE_COLUMN_ONLY
        }
    }

    fun setLoggerMode(mode: LoggerMode) {
        if (_loggerMode.value == mode) return
        _loggerMode.value = mode
        prefs.edit().putString(KEY_LOGGER_MODE, mode.name).apply()
    }

    /** Re-syncs settings edited inside SettingsActivity. */
    fun refreshPreferences() {
        val newCell = prefs.getString(KEY_TARGET_CELL, "B9") ?: "B9"
        val cellChanged = newCell != _targetCell.value
        _targetCell.value = newCell

        val newFormat = readSavedOutputFormat()
        val formatChanged = newFormat != _outputFormat.value
        _outputFormat.value = newFormat

        _saveTreeUriString.value = prefs.getString(KEY_SAVE_TREE_URI, null)
        _saveLocationName.value = prefs.getString(KEY_SAVE_TREE_NAME, null)

        val newProUri = prefs.getString(KEY_PRO_ROOT_URI, null)
        if (newProUri != _rootTestUriString.value) {
            _rootTestUriString.value = newProUri
            _rootFolderName.value = prefs.getString(KEY_PRO_ROOT_NAME, null)
            if (newProUri == null) {
                _subFoldersList.value = emptyList()
                _machineStatus.value = MachineStatus.NO_FOLDER
            } else {
                _machineStatus.value = MachineStatus.IDLE
            }
        }

        val newLegacyUri = prefs.getString(KEY_LEGACY_ROOT_URI, null)
        if (newLegacyUri != _legacyRootUriString.value) {
            _legacyRootUriString.value = newLegacyUri
            _legacyRootFolderName.value = prefs.getString(KEY_LEGACY_ROOT_NAME, null)
            if (newLegacyUri == null) {
                _legacyFilesList.value = emptyList()
                _legacyMachineStatus.value = MachineStatus.NO_FOLDER
            } else {
                _legacyMachineStatus.value = MachineStatus.IDLE
            }
        }

        if (cellChanged && currentLoadedUris.isNotEmpty()) {
            processLoadedUris()
        } else if (formatChanged && _extractedItems.value.isNotEmpty()) {
            rebuildCombinedCsv()
        }
    }

    /** Nothing to clear now that a toast is a single event; kept so callers stay unchanged. */
    fun clearToast() = Unit

    // =========================================================================
    // ADR LOGER PRO: Machine TEST folder scanning & merging
    // =========================================================================

    fun saveRootTestUri(uri: Uri) {
        val context = getApplication<Application>()
        takeReadOnlyGrant(context, uri)
        _rootTestUriString.value = uri.toString()
        // DocumentFile.fromTreeUri() is Binder IPC to the drive's provider: never on the main thread.
        viewModelScope.launch(Dispatchers.IO) {
            val name = DocumentFile.fromTreeUri(context, uri)?.name ?: uri.lastPathSegment ?: "TESTS"
            prefs.edit()
                .putString(KEY_PRO_ROOT_URI, uri.toString())
                .putString(KEY_PRO_ROOT_NAME, name)
                .apply()
            _rootFolderName.value = name
            _toastMessage.value = context.getString(R.string.toast_root_saved)
            scanRootTestDirectory()
        }
    }

    fun scanRootTestDirectory() {
        val uriStr = _rootTestUriString.value
        if (uriStr == null) {
            _machineStatus.value = MachineStatus.NO_FOLDER
            _subFoldersList.value = emptyList()
            return
        }
        scanJob?.cancel()
        scanJob = viewModelScope.launch(Dispatchers.IO) {
            _isSyncing.value = true
            _machineStatus.value = MachineStatus.CHECKING
            val context = getApplication<Application>()
            try {
                if (!waitForMachineVolume(context, Uri.parse(uriStr))) {
                    _machineStatus.value = MachineStatus.NOT_MOUNTED
                    _subFoldersList.value = emptyList()
                    return@launch
                }
                val treeUri = Uri.parse(uriStr)
                val rootId = DocumentsContract.getTreeDocumentId(treeUri)
                val scanDirId = resolveTestsSubdirId(context, treeUri)
                _rootFolderName.value = documentName(context, treeUri, rootId) ?: _rootFolderName.value
                prefs.edit().putString(KEY_PRO_ROOT_NAME, _rootFolderName.value).apply()

                val children = queryChildren(context, treeUri, scanDirId)
                if (children.isEmpty() && !canOpenTree(context, treeUri)) {
                    _machineStatus.value = MachineStatus.NOT_MOUNTED
                    _subFoldersList.value = emptyList()
                    return@launch
                }
                val list = ArrayList<TestSubFolder>()
                for (child in children) {
                    if (child.isDirectory) {
                        val count = queryChildren(context, treeUri, child.documentId)
                            .count { !it.isDirectory && isCsvOrTxtName(it.name) }
                        list.add(
                            TestSubFolder(
                                child.name.ifEmpty { "Un-named" },
                                childUri(treeUri, child.documentId).toString(),
                                count,
                                child.lastModified,
                            ),
                        )
                    }
                }
                if (list.isEmpty()) {
                    val count = children.count { !it.isDirectory && isCsvOrTxtName(it.name) }
                    if (count > 0) {
                        list.add(
                            TestSubFolder(
                                documentName(context, treeUri, scanDirId) ?: "TESTS",
                                childUri(treeUri, scanDirId).toString(),
                                count,
                                children.maxOfOrNull { it.lastModified } ?: 0L,
                            ),
                        )
                    }
                }
                _subFoldersList.value = list.sortedWith(CsvParserUtil.dateComparatorNewestFirst())
                _machineStatus.value = MachineStatus.READY
            } catch (_: Exception) {
                _subFoldersList.value = emptyList()
                _machineStatus.value = MachineStatus.ERROR
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun mergeSubFolder(subFolder: TestSubFolder) {
        if (_machineStatus.value != MachineStatus.READY) {
            scanRootTestDirectory()
            _toastMessage.value = getApplication<Application>().getString(R.string.toast_machine_not_ready)
            return
        }
        loadFolderFromUri(Uri.parse(subFolder.uriString))
    }

    // =========================================================================
    // ADR LOGER (Legacy): Direct daily CSV files inside TESTS (no merging!)
    // =========================================================================

    fun saveLegacyRootUri(uri: Uri) {
        val context = getApplication<Application>()
        takeReadOnlyGrant(context, uri)
        _legacyRootUriString.value = uri.toString()
        viewModelScope.launch(Dispatchers.IO) {
            val name = DocumentFile.fromTreeUri(context, uri)?.name ?: uri.lastPathSegment ?: "TESTS"
            prefs.edit()
                .putString(KEY_LEGACY_ROOT_URI, uri.toString())
                .putString(KEY_LEGACY_ROOT_NAME, name)
                .apply()
            _legacyRootFolderName.value = name
            _toastMessage.value = context.getString(R.string.toast_root_saved)
            scanLegacyTestDirectory()
        }
    }

    fun scanLegacyTestDirectory() {
        val uriStr = _legacyRootUriString.value
        if (uriStr == null) {
            _legacyMachineStatus.value = MachineStatus.NO_FOLDER
            _legacyFilesList.value = emptyList()
            return
        }
        scanJob?.cancel()
        scanJob = viewModelScope.launch(Dispatchers.IO) {
            _isLegacySyncing.value = true
            _legacyMachineStatus.value = MachineStatus.CHECKING
            val context = getApplication<Application>()
            try {
                if (!waitForMachineVolume(context, Uri.parse(uriStr))) {
                    _legacyMachineStatus.value = MachineStatus.NOT_MOUNTED
                    _legacyFilesList.value = emptyList()
                    return@launch
                }
                val treeUri = Uri.parse(uriStr)
                val rootId = DocumentsContract.getTreeDocumentId(treeUri)
                val scanDirId = resolveTestsSubdirId(context, treeUri)
                _legacyRootFolderName.value = documentName(context, treeUri, rootId) ?: _legacyRootFolderName.value
                prefs.edit().putString(KEY_LEGACY_ROOT_NAME, _legacyRootFolderName.value).apply()

                val files = queryChildren(context, treeUri, scanDirId)
                    .filter { !it.isDirectory && isCsvOrTxtName(it.name) }
                    .map { child ->
                        LegacyCsvFile(
                            fileName = child.name.ifEmpty { "log.CSV" },
                            uriString = childUri(treeUri, child.documentId).toString(),
                            sizeBytes = child.size,
                            lastModified = child.lastModified,
                        )
                    }
                    .sortedWith(CsvParserUtil.legacyFileDateComparatorNewestFirst())

                _legacyFilesList.value = files
                _legacyMachineStatus.value = MachineStatus.READY
            } catch (_: Exception) {
                _legacyFilesList.value = emptyList()
                _legacyMachineStatus.value = MachineStatus.ERROR
            } finally {
                _isLegacySyncing.value = false
            }
        }
    }

    fun loadDemoLegacyFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            val demoFiles = CsvParserUtil.createDemoLegacyFiles(context)
            _legacyFilesList.value = demoFiles.map { f ->
                LegacyCsvFile(
                    fileName = f.name,
                    uriString = Uri.fromFile(f).toString(),
                    sizeBytes = f.length(),
                    lastModified = f.lastModified(),
                )
            }.sortedWith(CsvParserUtil.legacyFileDateComparatorNewestFirst())
            _legacyMachineStatus.value = MachineStatus.READY
            _legacyRootFolderName.value = "TESTS (Demo)"
            _toastMessage.value = context.getString(R.string.legacy_demo_loaded)
        }
    }

    /** Safely copies a legacy CSV file via app cache and opens a preview. */
    fun previewLegacyFile(file: LegacyCsvFile) {
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            val uri = Uri.parse(file.uriString)
            if (isOnAnyMachine(uri) && isStillChanging(context, uri)) {
                delay(900)
                if (isStillChanging(context, uri)) {
                    _toastMessage.value = context.getString(R.string.error_file_busy)
                    return@launch
                }
            }
            val snapshot = snapshotUriOrLocalFile(context, uri, file.fileName)
            if (snapshot == null) {
                _toastMessage.value = context.getString(R.string.error_copy_failed)
                return@launch
            }
            try {
                val (raw, rows) = CsvParserUtil.readCsvPreview(snapshot)
                _legacyPreview.value = LegacyPreviewData(file.fileName, file.uriString, raw, rows)
            } catch (_: Throwable) {
                _toastMessage.value = context.getString(R.string.error_copy_failed)
            } finally {
                if (snapshot.parentFile?.name == "machine_snapshot") snapshot.delete()
            }
        }
    }

    fun dismissLegacyPreview() {
        _legacyPreview.value = null
    }

    /**
     * Exports a pre-aggregated legacy CSV file directly from logger memory to the phone's Save Location
     * (or Documents/ADR LOG). If public storage is restricted, invokes [onNeedSafCreate] on main thread.
     */
    fun exportLegacyFile(
        context: Context,
        file: LegacyCsvFile,
        onNeedSafCreate: (fileName: String, content: String) -> Unit,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val uri = Uri.parse(file.uriString)
            if (isOnAnyMachine(uri) && isStillChanging(context, uri)) {
                delay(900)
                if (isStillChanging(context, uri)) {
                    _toastMessage.value = context.getString(R.string.error_file_busy)
                    return@launch
                }
            }
            val snapshot = snapshotUriOrLocalFile(context, uri, file.fileName)
            if (snapshot == null) {
                _toastMessage.value = context.getString(R.string.error_copy_failed)
                return@launch
            }
            val content = try {
                snapshot.readText(Charsets.UTF_8)
            } catch (_: Throwable) {
                _toastMessage.value = context.getString(R.string.error_copy_failed)
                return@launch
            } finally {
                if (snapshot.parentFile?.name == "machine_snapshot") snapshot.delete()
            }

            val outName = ensureCsvExtension(file.fileName)
            val chosen = _saveTreeUriString.value
            if (chosen != null && writeToTree(context, Uri.parse(chosen), outName, content)) {
                _toastMessage.value = context.getString(R.string.toast_exported_to, outName, _saveLocationName.value ?: "ADR LOG")
                return@launch
            }
            if (saveToPublicAdrLog(outName, content)) {
                _toastMessage.value = context.getString(R.string.toast_exported_to, outName, "Documents/ADR LOG")
                return@launch
            }
            withContext(Dispatchers.Main) {
                onNeedSafCreate(outName, content)
            }
        }
    }

    /** Shares a legacy CSV file directly using a safe cache copy + FileProvider. */
    fun shareLegacyFile(context: Context, file: LegacyCsvFile) {
        viewModelScope.launch(Dispatchers.IO) {
            val uri = Uri.parse(file.uriString)
            val snapshot = snapshotUriOrLocalFile(context, uri, file.fileName)
            if (snapshot == null) {
                _toastMessage.value = context.getString(R.string.error_copy_failed)
                return@launch
            }
            try {
                val shareFile = File(context.cacheDir, ensureCsvExtension(file.fileName))
                snapshot.copyTo(shareFile, overwrite = true)
                val shareUri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", shareFile)
                withContext(Dispatchers.Main) {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_SUBJECT, file.fileName)
                        putExtra(Intent.EXTRA_STREAM, shareUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, context.getString(R.string.btn_share)))
                }
            } catch (e: Exception) {
                _toastMessage.value = context.getString(R.string.toast_save_error, e.localizedMessage ?: "")
            } finally {
                if (snapshot.parentFile?.name == "machine_snapshot") snapshot.delete()
            }
        }
    }

    fun writeTextToUri(context: Context, destUri: Uri, content: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val output = context.contentResolver.openOutputStream(destUri)
                    ?: throw java.io.IOException(context.getString(R.string.error_open_document))
                output.use { it.write(content.toByteArray(Charsets.UTF_8)) }
                _toastMessage.value = context.getString(R.string.toast_save_success)
            } catch (e: Exception) {
                _toastMessage.value = context.getString(R.string.toast_save_error, e.localizedMessage ?: "")
            }
        }
    }

    private fun ensureCsvExtension(name: String): String =
        if (name.endsWith(".csv", ignoreCase = true)) name else "$name.csv"

    private fun snapshotUriOrLocalFile(context: Context, uri: Uri, fileName: String): File? {
        if (uri.scheme == "file") {
            val f = File(uri.path ?: return null)
            return if (f.exists() && f.isFile) f else null
        }
        return CsvParserUtil.snapshotToCache(context, uri, fileName)
    }

    /** One row of a SAF directory listing, read with a single query instead of per-file Binder calls. */
    private class SafChild(
        val documentId: String,
        val name: String,
        val mimeType: String?,
        val size: Long,
        val lastModified: Long,
    ) {
        val isDirectory: Boolean get() = mimeType == DocumentsContract.Document.MIME_TYPE_DIR
    }

    private fun isCsvOrTxtName(name: String): Boolean =
        name.endsWith(".csv", ignoreCase = true) || name.endsWith(".txt", ignoreCase = true)

    /**
     * Lists one directory with a single ContentResolver query, projecting only the five columns the
     * app needs. This replaces DocumentFile.listFiles(), which costs a Binder round trip per child.
     */
    private fun queryChildren(context: Context, treeUri: Uri, parentDocumentId: String): List<SafChild> {
        if (!DocumentsContract.isTreeUri(treeUri)) return emptyList()
        val out = ArrayList<SafChild>()
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocumentId)
        try {
            context.contentResolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                    DocumentsContract.Document.COLUMN_SIZE,
                    DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                ),
                null, null, null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getString(0)
                    if (id != null) {
                        out.add(
                            SafChild(
                                documentId = id,
                                name = c.getString(1) ?: "",
                                mimeType = c.getString(2),
                                size = c.getLong(3),
                                lastModified = c.getLong(4),
                            ),
                        )
                    }
                }
            }
        } catch (_: Throwable) {
            // Fall through with whatever was read; callers treat an empty list as "nothing there".
        }
        return out
    }

    private fun childUri(treeUri: Uri, documentId: String): Uri =
        DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)

    private fun documentName(context: Context, treeUri: Uri, documentId: String): String? = try {
        context.contentResolver.query(
            DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId),
            arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null, null, null,
        )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    } catch (_: Throwable) {
        null
    }

    /** The TESTS/TEST document id under a picked tree, or the tree itself when it already is TESTS. */
    private fun resolveTestsSubdirId(context: Context, treeUri: Uri): String {
        val rootId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootName = documentName(context, treeUri, rootId)?.uppercase(Locale.ROOT) ?: ""
        if (rootName == "TESTS" || rootName == "TEST") return rootId
        val sub = queryChildren(context, treeUri, rootId).firstOrNull {
            it.isDirectory && (it.name.equals("TESTS", ignoreCase = true) || it.name.equals("TEST", ignoreCase = true))
        }
        return sub?.documentId ?: rootId
    }

    /** If the user picked the drive root instead of TESTS/TEST directly, step into TESTS/TEST automatically. */
    private fun resolveTestsSubdirIfPresent(root: DocumentFile): DocumentFile {
        val rootName = root.name?.uppercase(Locale.ROOT) ?: ""
        if (rootName == "TESTS" || rootName == "TEST") return root
        val sub = root.listFiles().firstOrNull {
            it.isDirectory && (it.name.equals("TESTS", ignoreCase = true) || it.name.equals("TEST", ignoreCase = true))
        }
        return sub ?: root
    }

    // =========================================================================
    // Shared OTG Safety Helpers
    // =========================================================================

    private fun takeReadOnlyGrant(context: Context, uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) {
        }
        try {
            context.contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        } catch (_: Exception) {
        }
    }

    private fun migrateRootGrantToReadOnly(saved: String?) {
        saved ?: return
        val context = getApplication<Application>()
        val uri = Uri.parse(saved)
        try {
            val held = context.contentResolver.persistedUriPermissions.firstOrNull { it.uri == uri }
            if (held != null && held.isWritePermission) {
                context.contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            }
        } catch (_: Exception) {
        }
    }

    private fun volumeIdOf(treeUri: Uri): String? = try {
        DocumentsContract.getTreeDocumentId(treeUri).substringBefore(':').ifEmpty { null }
    } catch (_: Throwable) {
        null
    }

    private suspend fun waitForMachineVolume(context: Context, treeUri: Uri): Boolean {
        val volumeId = volumeIdOf(treeUri)
        val manager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager

        fun mounted(): Boolean {
            val volume = if (manager != null && volumeId != null) {
                manager.storageVolumes.firstOrNull { it.uuid.equals(volumeId, ignoreCase = true) }
            } else {
                null
            }
            val state = volume?.state
            return volume == null || state == Environment.MEDIA_MOUNTED || state == Environment.MEDIA_MOUNTED_READ_ONLY
        }

        // A drive that is already mounted and readable is used at once: no artificial wait.
        if (mounted() && canOpenTree(context, treeUri)) return true

        val deadline = SystemClock.elapsedRealtime() + 5000
        while (SystemClock.elapsedRealtime() < deadline) {
            if (cancelBatch) return false
            delay(250)
            if (mounted() && canOpenTree(context, treeUri)) return true
        }
        return false
    }

    private fun canOpenTree(context: Context, treeUri: Uri): Boolean = try {
        val dir = DocumentFile.fromTreeUri(context, treeUri)
        dir != null && dir.exists() && dir.isDirectory
    } catch (_: Throwable) {
        false
    }

    private fun isOnAnyMachine(uri: Uri): Boolean {
        val machines = listOfNotNull(_rootTestUriString.value, _legacyRootUriString.value)
        return machines.any { saved ->
            val vol = volumeIdOf(Uri.parse(saved)) ?: return@any false
            try {
                DocumentsContract.getDocumentId(uri).startsWith("$vol:")
            } catch (_: Throwable) {
                false
            }
        }
    }

    fun releaseMachine(mode: LoggerMode = _loggerMode.value) {
        cancelBatch = true
        val context = getApplication<Application>()
        val savedUri = if (mode == LoggerMode.PRO) _rootTestUriString.value else _legacyRootUriString.value
        savedUri?.let { saved ->
            val uri = Uri.parse(saved)
            try {
                context.contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
            try {
                context.contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            } catch (_: Exception) {
            }
        }
        if (mode == LoggerMode.PRO) {
            prefs.edit().remove(KEY_PRO_ROOT_URI).remove(KEY_PRO_ROOT_NAME).apply()
            _rootTestUriString.value = null
            _rootFolderName.value = null
            _subFoldersList.value = emptyList()
            _machineStatus.value = MachineStatus.NO_FOLDER
        } else {
            prefs.edit().remove(KEY_LEGACY_ROOT_URI).remove(KEY_LEGACY_ROOT_NAME).apply()
            _legacyRootUriString.value = null
            _legacyRootFolderName.value = null
            _legacyFilesList.value = emptyList()
            _legacyMachineStatus.value = MachineStatus.NO_FOLDER
        }
        _toastMessage.value = context.getString(R.string.toast_access_released)
    }

    // =========================================================================
    // Saving & Settings
    // =========================================================================

    fun setSaveLocation(uri: Uri) {
        val context = getApplication<Application>()
        if (StoragePrefs.isSameVolumeAsMachine(context, uri)) {
            _toastMessage.value = context.getString(R.string.toast_save_location_machine)
            return
        }
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        } catch (_: Exception) {
        }
        viewModelScope.launch(Dispatchers.IO) {
            val name = DocumentFile.fromTreeUri(context, uri)?.name ?: uri.lastPathSegment ?: "Selected folder"
            prefs.edit().putString(KEY_SAVE_TREE_URI, uri.toString()).putString(KEY_SAVE_TREE_NAME, name).apply()
            _saveTreeUriString.value = uri.toString()
            _saveLocationName.value = name
            _toastMessage.value = context.getString(R.string.toast_save_location_set, name)
        }
    }

    fun clearSaveLocation() {
        _saveTreeUriString.value?.let {
            try {
                getApplication<Application>().contentResolver.releasePersistableUriPermission(
                    Uri.parse(it),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            } catch (_: Exception) {
            }
        }
        prefs.edit().remove(KEY_SAVE_TREE_URI).remove(KEY_SAVE_TREE_NAME).apply()
        _saveTreeUriString.value = null
        _saveLocationName.value = null
        _toastMessage.value = getApplication<Application>().getString(R.string.toast_save_location_default)
    }

    private fun writeToTree(context: Context, treeUri: Uri, fileName: String, content: String): Boolean = try {
        val dir = DocumentFile.fromTreeUri(context, treeUri)
        if (dir == null || !dir.exists() || !dir.canWrite()) false else {
            dir.findFile(fileName)?.delete()
            // The provider appends the extension itself from the MIME type, so pass the stem only:
            // otherwise a provider that honours the display name produces Merge_x.csv.csv.
            val baseName = if (fileName.endsWith(".csv", true)) fileName.dropLast(4) else fileName
            val file = dir.createFile("text/csv", baseName)
            if (file == null) {
                false
            } else {
                // A null stream used to be swallowed by ?.use { } and still reported a save.
                val stream = context.contentResolver.openOutputStream(file.uri)
                if (stream == null) {
                    false
                } else {
                    stream.use { it.write(content.toByteArray(Charsets.UTF_8)) }
                    true
                }
            }
        }
    } catch (_: Throwable) {
        false
    }

    /**
     * Default save location: Documents/ADR LOG.
     *
     * From Android 10 on, a raw File write to public Documents fails with EACCES because of Scoped
     * Storage, so the file goes through MediaStore there and only falls back to java.io below 29.
     */
    private fun saveToPublicAdrLog(fileName: String, content: String): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveToPublicAdrLogViaMediaStore(fileName, content)
        } else {
            saveToPublicAdrLogViaFile(Environment.DIRECTORY_DOCUMENTS, fileName, content) ||
                saveToPublicAdrLogViaFile(Environment.DIRECTORY_DOWNLOADS, fileName, content)
        }
    }

    private fun saveToPublicAdrLogViaMediaStore(fileName: String, content: String): Boolean = try {
        val resolver = getApplication<Application>().contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/ADR LOG")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = resolver.insert(collection, values)
        if (uri == null) {
            false
        } else {
            try {
                val stream = resolver.openOutputStream(uri)
                if (stream == null) {
                    resolver.delete(uri, null, null)
                    false
                } else {
                    stream.use { it.write(content.toByteArray(Charsets.UTF_8)) }
                    val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                    resolver.update(uri, done, null, null)
                    true
                }
            } catch (_: Throwable) {
                // Never leave a half-written pending row behind.
                resolver.delete(uri, null, null)
                false
            }
        }
    } catch (_: Throwable) {
        false
    }

    @Suppress("DEPRECATION")
    private fun saveToPublicAdrLogViaFile(
        publicDir: String,
        fileName: String,
        content: String,
    ): Boolean = try {
        val dir = File(Environment.getExternalStoragePublicDirectory(publicDir), "ADR LOG")
        if (!dir.exists()) dir.mkdirs()
        File(dir, fileName).writeText(content, Charsets.UTF_8)
        true
    } catch (_: Exception) {
        false
    }

    suspend fun saveCombinedCsvToSaveLocation(context: Context): Boolean = withContext(Dispatchers.IO) {
        val chosen = _saveTreeUriString.value ?: return@withContext false
        val content = _combinedCsvContent.value
        if (content.isEmpty()) return@withContext false
        val folder = _folderName.value.ifEmpty { "29_07_26" }
        var safe = Regex("[^a-zA-Z0-9_\\-]").replace(folder, "_")
        if (safe.isEmpty()) safe = "LOG"
        val timeStr = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val fileName = "Merge_${safe}_$timeStr.csv"
        if (writeToTree(context, Uri.parse(chosen), fileName, content)) {
            _toastMessage.value = context.getString(R.string.toast_saved_to, _saveLocationName.value ?: fileName)
            true
        } else {
            _toastMessage.value = context.getString(R.string.toast_save_location_unwritable)
            false
        }
    }

    fun setTargetCell(cell: String) {
        val clean = cell.trim().uppercase(Locale.ROOT).ifEmpty { "B9" }
        _targetCell.value = clean
        prefs.edit().putString(KEY_TARGET_CELL, clean).apply()
        if (currentLoadedUris.isNotEmpty()) processLoadedUris()
    }

    fun setOutputFormat(format: OutputFormat) {
        _outputFormat.value = format
        prefs.edit().putString(KEY_OUTPUT_FORMAT, format.name).apply()
        rebuildCombinedCsv()
    }

    // =========================================================================
    // ADR LOGER PRO: Batch loading, extraction, and export
    // =========================================================================

    private fun isCsvOrTxt(f: DocumentFile): Boolean =
        f.isFile && (f.name?.endsWith(".csv", true) == true || f.name?.endsWith(".txt", true) == true)

    fun loadFolderFromUri(treeUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _isProcessing.value = true
            _progress.value = 0.1f
            val context = getApplication<Application>()
            if (!canOpenTree(context, treeUri)) {
                _isProcessing.value = false
                _toastMessage.value = context.getString(R.string.error_folder_unreadable)
                return@launch
            }
            val rootId = DocumentsContract.getTreeDocumentId(treeUri)
            _folderName.value = documentName(context, treeUri, rootId) ?: "Samples_Folder"
            val children = queryChildren(context, treeUri, rootId).filter { !it.isDirectory && isCsvOrTxtName(it.name) }
            if (children.isEmpty()) {
                _isProcessing.value = false
                _extractedItems.value = emptyList()
                _combinedCsvContent.value = ""
                _toastMessage.value = context.getString(R.string.error_no_csv_in_folder)
                return@launch
            }
            val sorted = children.sortedWith { a, b ->
                CsvParserUtil.naturalSortComparator().compare(a.name, b.name)
            }
            currentLoadedUris = sorted.map { it.name.ifEmpty { "sample.csv" } to childUri(treeUri, it.documentId) }
            processLoadedUris()
        }
    }

    fun loadMultipleFilesFromUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            _isProcessing.value = true
            _progress.value = 0.1f
            val context = getApplication<Application>()
            val pairs = uris.map { uri ->
                val name = DocumentFile.fromSingleUri(context, uri)?.name ?: uri.lastPathSegment ?: "sample.csv"
                name to uri
            }.sortedWith { a, b -> CsvParserUtil.naturalSortComparator().compare(a.first, b.first) }
            val defaultFolder = "Selected_Batch_" + SimpleDateFormat("HH_mm", Locale.US).format(Date())
            _folderName.value = defaultFolder
            currentLoadedUris = pairs
            processLoadedUris()
        }
    }

    fun loadDemoFolder() {
        viewModelScope.launch(Dispatchers.IO) {
            _isProcessing.value = true
            _progress.value = 0.1f
            val context = getApplication<Application>()
            _folderName.value = "29_07_26"
            val files = CsvParserUtil.createDemoLabFolder(context, "29_07_26").second
            currentLoadedUris = files.map { it.name to Uri.fromFile(it) }
                .sortedWith { a, b -> CsvParserUtil.naturalSortComparator().compare(a.first, b.first) }
            processLoadedUris()
            _toastMessage.value = context.getString(R.string.toast_demo_folder_generated, "29_07_26")
        }
    }

    fun combineCurrentBatch() {
        if (currentLoadedUris.isEmpty()) {
            _toastMessage.value = getApplication<Application>().getString(R.string.error_select_folder_first)
        } else {
            processLoadedUris()
        }
    }

    private fun processLoadedUris() {
        batchJob?.cancel()
        batchJob = viewModelScope.launch(Dispatchers.IO) {
            _isProcessing.value = true
            cancelBatch = false
            val context = getApplication<Application>()
            val target = _targetCell.value
            val pairs = currentLoadedUris
            val total = pairs.size
            if (total == 0) {
                _isProcessing.value = false
                return@launch
            }
            val results = arrayOfNulls<CsvSampleItem>(total)
            val finished = AtomicInteger(0)
            coroutineScope {
                // Four readers at a time: enough to hide Binder latency, few enough for an OTG drive.
                val gate = Semaphore(4)
                pairs.forEachIndexed { index, pair ->
                    launch {
                        gate.withPermit {
                            ensureActive()
                            if (!cancelBatch) {
                                val item = readOneSample(
                                    context, pair.first, pair.second, target,
                                    isNewest = index == total - 1,
                                )
                                results[index] = item.copy(id = "$index:${pair.second}")
                            }
                            val done = finished.incrementAndGet()
                            if (done == total || done % 5 == 0) {
                                _progress.value = done.toFloat() / total
                            }
                        }
                    }
                }
            }
            if (cancelBatch) {
                _isProcessing.value = false
                return@launch
            }
            _progress.value = 1f
            val items = results.filterNotNull()
            var maxVal = Double.NEGATIVE_INFINITY
            var minVal = Double.POSITIVE_INFINITY
            var validCount = 0
            var numericSum = 0.0
            for (item in items) {
                val num = item.numericValue
                if (item.status == ExtractionStatus.SUCCESS && num != null) {
                    numericSum += num
                    validCount++
                    if (num > maxVal) maxVal = num
                    if (num < minVal) minVal = num
                }
            }
            val avg = if (validCount > 0) numericSum / validCount else 0.0
            val max = if (validCount > 0) maxVal else 0.0
            val min = if (validCount > 0) minVal else 0.0
            _extractedItems.value = items
            val stats = BatchSummaryStats(total, validCount, total - validCount, avg, max, min, numericSum)
            _summaryStats.value = stats
            rebuildCombinedCsv()
            _isProcessing.value = false
            val folder = _folderName.value.ifEmpty { "29_07_26" }
            saveToHistoryDb(folder, items, stats, _combinedCsvContent.value)
            autoSaveToInternalAdrLog(_folderName.value, _combinedCsvContent.value)
        }
    }

    /**
     * Reads one sample straight from its stream: no cache copy, no per-file sleep.
     *
     * Only the newest file of a machine batch gets the short "still being written" check, which is
     * the file the instrument is most likely appending to right now.
     */
    private suspend fun readOneSample(
        context: Context,
        name: String,
        uri: Uri,
        target: String,
        isNewest: Boolean,
    ): CsvSampleItem {
        if (isNewest && isOnAnyMachine(uri) && isStillChanging(context, uri, 120L)) {
            return CsvSampleItem(
                name, name, uri.toString(), "-", null, target, 0, "",
                ExtractionStatus.READ_ERROR, context.getString(R.string.error_file_busy), emptyList(),
            )
        }
        return try {
            if (uri.scheme == "file") {
                val file = File(uri.path ?: "")
                if (!file.exists()) {
                    CsvSampleItem(
                        name, name, uri.toString(), "-", null, target, 0, "",
                        ExtractionStatus.READ_ERROR, context.getString(R.string.error_copy_failed), emptyList(),
                    )
                } else {
                    CsvParserUtil.extractCellFromCsvFile(file, name, uri.toString(), target, context)
                }
            } else {
                val stream = context.contentResolver.openInputStream(uri)
                if (stream == null) {
                    CsvSampleItem(
                        name, name, uri.toString(), "-", null, target, 0, "",
                        ExtractionStatus.READ_ERROR, context.getString(R.string.error_copy_failed), emptyList(),
                    )
                } else {
                    CsvParserUtil.extractCellFromInputStream(stream, name, uri.toString(), target, context)
                }
            }
        } catch (t: Throwable) {
            CsvSampleItem(
                name, name, uri.toString(), "-", null, target, 0, "",
                ExtractionStatus.READ_ERROR, t.localizedMessage ?: context.getString(R.string.error_copy_failed), emptyList(),
            )
        }
    }

    private suspend fun isStillChanging(context: Context, uri: Uri, millis: Long = 300L): Boolean = try {
        val doc = DocumentFile.fromSingleUri(context, uri) ?: return false
        val first = doc.length() to doc.lastModified()
        delay(millis)
        val second = doc.length() to doc.lastModified()
        first != second
    } catch (_: Throwable) {
        false
    }

    private fun autoSaveToInternalAdrLog(folderName: String, csvContent: String) {
        if (csvContent.isBlank()) return
        try {
            var safe = Regex("[^a-zA-Z0-9_\\-]").replace(folderName, "_")
            if (safe.isEmpty()) safe = "LOG"
            val timeStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fileName = "${safe}_$timeStr.csv"
            val chosen = _saveTreeUriString.value
            if (chosen != null && writeToTree(getApplication(), Uri.parse(chosen), fileName, csvContent)) {
                _toastMessage.value = getApplication<Application>().getString(
                    R.string.toast_saved_to, _saveLocationName.value ?: "the chosen folder",
                )
                return
            }
            if (saveToPublicAdrLog(fileName, csvContent)) {
                _toastMessage.value = getApplication<Application>().getString(R.string.toast_saved_to, "Documents/ADR LOG")
            } else {
                _toastMessage.value = getApplication<Application>().getString(R.string.toast_aggregate_success, _extractedItems.value.size)
            }
        } catch (_: Exception) {
            _toastMessage.value = getApplication<Application>().getString(R.string.toast_aggregate_success, _extractedItems.value.size)
        }
    }

    private fun rebuildCombinedCsv() {
        _combinedCsvContent.value =
            CsvParserUtil.buildCombinedCsvString(_extractedItems.value, _targetCell.value, _outputFormat.value)
    }

    private suspend fun saveToHistoryDb(folderName: String, items: List<CsvSampleItem>, stats: BatchSummaryStats, csvOutput: String) {
        // Already running on Dispatchers.IO: no second coroutine.
        // Keep the existing column readable for old history entries while encoding new
        // values as JSON so commas, quotes, and line breaks cannot corrupt the record.
        val valuesJson = org.json.JSONArray().apply {
            items.forEach { put(it.extractedValue) }
        }.toString()
        batchDao.insertBatch(
            BatchHistoryEntity(
                folderName = folderName,
                processedTimestamp = System.currentTimeMillis(),
                sampleCount = stats.totalFiles,
                targetCell = _targetCell.value,
                summaryAverage = stats.averageValue,
                summaryMax = stats.maxValue,
                summaryMin = stats.minValue,
                extractedValuesJson = valuesJson,
                csvOutputText = csvOutput,
            ),
        )
    }

    fun shareCombinedCsv(context: Context) {
        val content = _combinedCsvContent.value
        if (content.isEmpty()) {
            _toastMessage.value = context.getString(R.string.table_empty_state)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val folder = _folderName.value.ifEmpty { "29_07_26" }
                val timeStr = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                // Share files pile up in the cache: anything older than an hour goes first.
                val cutoff = System.currentTimeMillis() - 60L * 60L * 1000L
                context.cacheDir.listFiles()
                    ?.filter { it.isFile && it.name.startsWith("Compression_Merge_") && it.lastModified() < cutoff }
                    ?.forEach { it.delete() }
                val file = File(context.cacheDir, "Compression_Merge_${folder}_$timeStr.csv")
                file.writeText(content, Charsets.UTF_8)
                val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
                withContext(Dispatchers.Main) {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_subject, folder))
                        putExtra(
                            Intent.EXTRA_TEXT,
                            context.getString(
                                R.string.share_body,
                                _targetCell.value,
                                _summaryStats.value.totalFiles,
                                folder,
                            ),
                        )
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, context.getString(R.string.btn_share)))
                }
            } catch (e: Exception) {
                _toastMessage.value = context.getString(R.string.toast_save_error, e.localizedMessage ?: "")
            }
        }
    }

    fun copyToClipboard(context: Context) {
        val content = _combinedCsvContent.value
        if (content.isEmpty()) return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Merged Results", content))
        _toastMessage.value = context.getString(R.string.toast_copy_success)
    }

    fun writeCombinedCsvToUri(context: Context, destUri: Uri) {
        writeTextToUri(context, destUri, _combinedCsvContent.value)
    }

    fun loadHistoryBatch(history: BatchHistoryEntity) {
        _folderName.value = history.folderName
        _targetCell.value = history.targetCell
        _combinedCsvContent.value = history.csvOutputText
        // The batch behind the screen is the saved one now: drop the live file list so a later
        // cell change cannot re-merge files that are no longer on screen.
        currentLoadedUris = emptyList()
        val items = itemsFromSavedBatch(history)
        _extractedItems.value = items
        val success = items.count { it.status == ExtractionStatus.SUCCESS }
        _summaryStats.value = BatchSummaryStats(
            totalFiles = history.sampleCount,
            successCount = success,
            errorCount = (history.sampleCount - success).coerceAtLeast(0),
            averageValue = history.summaryAverage,
            maxValue = history.summaryMax,
            minValue = history.summaryMin,
            totalSum = history.summaryAverage * success,
        )
        _toastMessage.value = getApplication<Application>().getString(R.string.toast_history_loaded, history.folderName)
    }

    /** Rebuilds the sample rows of a saved batch from its stored values, so the list matches the history entry. */
    private fun itemsFromSavedBatch(history: BatchHistoryEntity): List<CsvSampleItem> {
        val values = ArrayList<String>()
        try {
            val arr = org.json.JSONArray(history.extractedValuesJson)
            for (i in 0 until arr.length()) values.add(arr.optString(i, ""))
        } catch (_: Throwable) {
            // Very old rows: fall back to the single-column CSV text, one value per line.
            history.csvOutputText.lineSequence().filter { it.isNotBlank() }.forEach { values.add(it.trim()) }
        }
        return values.mapIndexed { index, value ->
            val ok = value.isNotBlank() && value != "-"
            CsvSampleItem(
                id = "history:$index",
                fileName = "Sample ${index + 1}",
                uriString = "",
                extractedValue = if (ok) value else "-",
                numericValue = if (ok) value.replace(",", ".").toDoubleOrNull() else null,
                targetCell = history.targetCell,
                status = if (ok) ExtractionStatus.SUCCESS else ExtractionStatus.EMPTY_CELL,
            )
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { batchDao.deleteBatch(id) }
    }
}
