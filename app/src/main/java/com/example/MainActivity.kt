package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.data.model.CsvSampleItem
import com.example.data.model.LegacyCsvFile
import com.example.data.model.LegacyPreviewData
import com.example.data.model.LoggerMode
import com.example.data.model.MachineStatus
import com.example.databinding.ActivityMainBinding
import com.example.databinding.DialogCsvPreviewBinding
import com.example.ui.HistoryBottomSheetFragment
import com.example.ui.SettingsActivity
import com.example.ui.adapters.LegacyFileAdapter
import com.example.ui.adapters.OneUiListDivider
import com.example.ui.adapters.ProSubFolderAdapter
import com.example.ui.adapters.SampleRowAdapter
import com.example.utils.OpenReadOnlyTree
import com.example.utils.UpdateChecker
import com.example.viewmodel.CsvAggregatorViewModel
import com.google.android.material.tabs.TabLayout
import dev.oneuiproject.oneui.widget.SemToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: CsvAggregatorViewModel by viewModels()

    private lateinit var proSubFolderAdapter: ProSubFolderAdapter
    private lateinit var legacyFileAdapter: LegacyFileAdapter
    private lateinit var sampleRowAdapter: SampleRowAdapter

    private var ignoreTabCallback = false

    private val pickMachineTestsLauncher = registerForActivityResult(OpenReadOnlyTree()) { uri: Uri? ->
        if (uri != null) {
            if (viewModel.loggerMode.value == LoggerMode.PRO) {
                viewModel.saveRootTestUri(uri)
            } else {
                viewModel.saveLegacyRootUri(uri)
            }
        }
    }

    private val pickLocalFolderLauncher = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) viewModel.loadFolderFromUri(uri)
    }

    private val pickCsvFilesLauncher = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        if (uris.isNotEmpty()) viewModel.loadMultipleFilesFromUris(uris)
    }

    private val createProCsvLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        if (uri != null) viewModel.writeCombinedCsvToUri(this, uri)
    }

    private val createLegacyCsvLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        val content = viewModel.pendingLegacyExportContent
        viewModel.pendingLegacyExportContent = null
        if (uri != null && content != null) {
            viewModel.writeTextToUri(this, uri, content)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // init() tidies the cached update APKs; that is disk work, so it does not run on the main thread.
        lifecycleScope.launch(Dispatchers.IO) { UpdateChecker.init(this@MainActivity) }
        UpdateChecker.autoCheck(this)

        setupAdapters()
        setupModeTabs()
        setupClickListeners()
        observeState()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPreferences()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_history -> {
            showHistorySheet()
            true
        }
        R.id.action_settings -> {
            startActivity(Intent(this, SettingsActivity::class.java))
            true
        }
        R.id.action_about -> {
            startActivity(Intent(this, com.example.ui.AboutActivity::class.java))
            true
        }
        R.id.action_change_tests_folder -> {
            pickMachineTestsLauncher.launch(null)
            true
        }
        R.id.action_disconnect_machine -> {
            showDisconnectDialog()
            true
        }
        R.id.action_load_demo -> {
            if (viewModel.loggerMode.value == LoggerMode.PRO) {
                viewModel.loadDemoFolder()
            } else {
                viewModel.loadDemoLegacyFiles()
            }
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        val hasFolder = if (viewModel.loggerMode.value == LoggerMode.PRO) {
            viewModel.rootTestUriString.value != null
        } else {
            viewModel.legacyRootUriString.value != null
        }
        menu.findItem(R.id.action_disconnect_machine)?.isEnabled = hasFolder
        return super.onPrepareOptionsMenu(menu)
    }

    private fun setupAdapters() {
        proSubFolderAdapter = ProSubFolderAdapter { subFolder ->
            viewModel.mergeSubFolder(subFolder)
        }
        legacyFileAdapter = LegacyFileAdapter(
            onExportClick = { file -> exportLegacy(file) },
            onShareClick = { file -> viewModel.shareLegacyFile(this, file) },
            onPreviewClick = { file -> viewModel.previewLegacyFile(file) },
        )
        sampleRowAdapter = SampleRowAdapter { item ->
            showCellInspectorDialog(item)
        }

        binding.rvMemoryItems.layoutManager = LinearLayoutManager(this)
        binding.rvProSamples.layoutManager = LinearLayoutManager(this)
        // One UI list dividers, the same hairline the history sheet uses.
        binding.rvMemoryItems.addItemDecoration(OneUiListDivider(this))
        binding.rvProSamples.addItemDecoration(OneUiListDivider(this))
        binding.rvProSamples.adapter = sampleRowAdapter
    }

    private fun setupModeTabs() {
        val initialTab = if (viewModel.loggerMode.value == LoggerMode.PRO) 0 else 1
        ignoreTabCallback = true
        binding.modeTabs.getTabAt(initialTab)?.select()
        ignoreTabCallback = false

        binding.modeTabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                if (ignoreTabCallback) return
                val mode = if (tab.position == 0) LoggerMode.PRO else LoggerMode.LEGACY
                viewModel.setLoggerMode(mode)
            }

            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
    }

    private fun setupClickListeners() {
        binding.btnSelectTestsRoot.setOnClickListener { pickMachineTestsLauncher.launch(null) }
        binding.btnRefreshMemory.setOnClickListener { rescanCurrentMode() }
        binding.btnSyncMemory.setOnClickListener { rescanCurrentMode() }

        binding.btnProShare.setOnClickListener { viewModel.shareCombinedCsv(this) }
        binding.btnProSave.setOnClickListener {
            // The save writes to SAF, so it runs off the main thread; the picker opens if it could not.
            lifecycleScope.launch {
                if (!viewModel.saveCombinedCsvToSaveLocation(this@MainActivity)) {
                    val folder = viewModel.folderName.value.ifEmpty { "29_07_26" }
                    val t = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                    createProCsvLauncher.launch("Merge_${folder}_$t.csv")
                }
            }
        }

        binding.cardPickFolder.setOnClickListener { pickLocalFolderLauncher.launch(null) }
        binding.cardPickFiles.setOnClickListener {
            pickCsvFilesLauncher.launch(arrayOf("text/*", "text/comma-separated-values", "application/csv", "*/*"))
        }
    }

    private fun rescanCurrentMode() {
        if (viewModel.loggerMode.value == LoggerMode.PRO) {
            viewModel.scanRootTestDirectory()
        } else {
            viewModel.scanLegacyTestDirectory()
        }
    }

    private fun exportLegacy(file: LegacyCsvFile) {
        viewModel.exportLegacyFile(this, file) { fileName, content ->
            viewModel.pendingLegacyExportContent = content
            createLegacyCsvLauncher.launch(fileName)
        }
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // The history sheet switches the mode in the ViewModel; keep the tabs in step.
                launch {
                    viewModel.loggerMode.collect { mode ->
                        val want = if (mode == LoggerMode.PRO) 0 else 1
                        if (binding.modeTabs.selectedTabPosition != want) {
                            ignoreTabCallback = true
                            binding.modeTabs.getTabAt(want)?.select()
                            ignoreTabCallback = false
                            invalidateOptionsMenu()
                        }
                    }
                }

                // One-shot toasts: delivered once, never replayed on a recreated activity.
                launch {
                    viewModel.toastEvents.collect { msg ->
                        SemToast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                    }
                }

                // One-shot legacy CSV preview dialog
                launch {
                    viewModel.legacyPreview.collect { preview -> showLegacyPreviewDialog(preview) }
                }

                // Observe LoggerMode + memory state for both modes
                launch {
                    combine(
                        viewModel.loggerMode,
                        viewModel.rootFolderName,
                        viewModel.machineStatus,
                        viewModel.subFoldersList,
                        viewModel.legacyRootFolderName,
                    ) { mode, proName, proStatus, proFolders, legacyName ->
                        ModeMemoryHeader(mode, proName, proStatus, proFolders, legacyName)
                    }.distinctUntilChanged().combine(
                        combine(viewModel.legacyMachineStatus, viewModel.legacyFilesList) { s, f -> s to f },
                    ) { header, (legacyStatus, legacyFiles) ->
                        renderMemoryCard(
                            mode = header.mode,
                            proName = header.proName,
                            proStatus = header.proStatus,
                            proFolders = header.proFolders,
                            legacyName = header.legacyName,
                            legacyStatus = legacyStatus,
                            legacyFiles = legacyFiles,
                        )
                    }.collect { }
                }

                // Observe PRO batch results
                launch {
                    var wasProcessing = false
                    combine(
                        viewModel.loggerMode,
                        viewModel.folderName,
                        viewModel.targetCell,
                        viewModel.isProcessing,
                        viewModel.progress,
                    ) { mode, folder, cell, processing, progress ->
                        ProBatchMeta(mode, folder, cell, processing, progress)
                    }.distinctUntilChanged().combine(
                        combine(viewModel.extractedItems, viewModel.summaryStats, viewModel.combinedCsvContent) { items, stats, csv ->
                            Triple(items, stats, csv)
                        },
                    ) { meta, (items, stats, csv) ->
                        val showResults = meta.mode == LoggerMode.PRO && (meta.processing || items.isNotEmpty() || csv.isNotEmpty())
                        binding.proResultsContainer.isVisible = showResults
                        if (wasProcessing && !meta.processing && items.isNotEmpty()) {
                            // Bring fresh results into view instead of leaving them below the folder list.
                            binding.mainScroll.post {
                                binding.mainScroll.smoothScrollTo(0, binding.proResultsContainer.top)
                            }
                        }
                        wasProcessing = meta.processing
                        if (showResults) {
                            binding.tvBatchTitle.text = meta.folder.ifEmpty { getString(R.string.home_batch_none) }
                            binding.tvBatchSubtitle.text = getString(R.string.home_batch_summary, items.size, meta.cell)
                            binding.batchProgressBox.isVisible = meta.processing
                            binding.progressBatch.progress = (meta.progress * 100).toInt().coerceIn(0, 100)

                            val hasResults = !meta.processing && (items.isNotEmpty() || csv.isNotEmpty())
                            binding.statsRow.isVisible = !meta.processing && items.isNotEmpty()
                            binding.proActionButtons.isVisible = hasResults
                            binding.rvProSamples.isVisible = !meta.processing && items.isNotEmpty()

                            binding.tvStatSamples.text = stats.totalFiles.toString()
                            binding.tvStatAvg.text = String.format(Locale.US, "%.2f", stats.averageValue)
                            binding.tvStatMax.text = String.format(Locale.US, "%.2f", stats.maxValue)
                            binding.tvStatMin.text = String.format(Locale.US, "%.2f", stats.minValue)
                            sampleRowAdapter.submitList(items)
                        }
                    }.collect { }
                }
            }
        }
    }

    private fun renderMemoryCard(
        mode: LoggerMode,
        proName: String?,
        proStatus: MachineStatus,
        proFolders: List<com.example.data.model.TestSubFolder>,
        legacyName: String?,
        legacyStatus: MachineStatus,
        legacyFiles: List<LegacyCsvFile>,
    ) {
        val isPro = mode == LoggerMode.PRO
        binding.toolbarLayout.setTitle(
            getString(if (isPro) R.string.mode_adr_pro else R.string.mode_adr_legacy),
            getString(if (isPro) R.string.mode_adr_pro else R.string.mode_adr_legacy),
        )
        binding.toolbarLayout.setSubtitle(
            getString(if (isPro) R.string.subtitle_adr_pro else R.string.subtitle_adr_legacy),
        )

        // Manual import is a PRO tool; in LEGACY the section goes away with its cards.
        binding.sectionManualImport.isVisible = isPro
        binding.cardManualImport.isVisible = isPro
        binding.cardPickFolder.isVisible = isPro
        binding.cardPickFiles.isVisible = isPro

        val folderName = if (isPro) proName else legacyName
        val status = if (isPro) proStatus else legacyStatus

        // The header refresh icon belongs beside the folder list only: the status box already carries Sync.
        binding.btnRefreshMemory.isVisible = status == MachineStatus.READY
        // Disconnect in the overflow menu follows the mode and the saved folder, so refresh it here.
        invalidateOptionsMenu()

        binding.sectionMemory.text = getString(
            if (isPro) R.string.section_pro_memory else R.string.section_legacy_memory,
        )

        if (status == MachineStatus.NO_FOLDER && folderName == null) {
            binding.memoryHeaderBar.isVisible = false
            binding.memoryEmptySetup.isVisible = true
            binding.memoryStatusBox.isVisible = false
            binding.tvMemoryEmptyList.isVisible = false
            binding.rvMemoryItems.isVisible = false

            binding.tvSetupTitle.text = getString(if (isPro) R.string.sync_no_root_title else R.string.legacy_no_root_title)
            binding.tvSetupDesc.text = getString(if (isPro) R.string.sync_no_root_desc else R.string.legacy_no_root_desc)
            return
        }

        binding.memoryHeaderBar.isVisible = true
        binding.memoryEmptySetup.isVisible = false
        binding.tvMemoryFolderName.text = folderName ?: "TESTS"
        binding.tvMemorySubtitle.text = when (status) {
            MachineStatus.READY -> getString(R.string.memory_status_ready)
            MachineStatus.IDLE -> getString(R.string.memory_status_idle)
            MachineStatus.CHECKING -> getString(R.string.machine_checking)
            MachineStatus.NOT_MOUNTED -> getString(R.string.machine_waiting_title)
            MachineStatus.ERROR -> getString(R.string.machine_error_title)
            MachineStatus.NO_FOLDER -> getString(R.string.home_row_machine_off)
        }

        if (status != MachineStatus.READY) {
            binding.memoryStatusBox.isVisible = true
            binding.tvMemoryEmptyList.isVisible = false
            binding.rvMemoryItems.isVisible = false

            val checking = status == MachineStatus.CHECKING
            binding.progressMemoryChecking.isVisible = checking
            binding.imgStatusIcon.isVisible = !checking
            binding.btnSyncMemory.isVisible = !checking
            binding.tvStatusTitle.text = when (status) {
                MachineStatus.CHECKING -> getString(R.string.machine_checking)
                MachineStatus.IDLE -> getString(R.string.machine_idle_title)
                MachineStatus.ERROR -> getString(R.string.machine_error_title)
                else -> getString(R.string.machine_waiting_title)
            }
            binding.tvStatusDesc.isVisible = !checking
            binding.tvStatusDesc.text = when (status) {
                MachineStatus.IDLE -> getString(R.string.machine_idle_desc)
                MachineStatus.ERROR -> getString(R.string.machine_error_desc)
                else -> getString(R.string.machine_waiting_desc)
            }
            return
        }

        binding.memoryStatusBox.isVisible = false
        if (isPro) {
            if (proFolders.isEmpty()) {
                binding.tvMemoryEmptyList.isVisible = true
                binding.tvMemoryEmptyList.text = getString(R.string.sync_empty_subfolders)
                binding.rvMemoryItems.isVisible = false
            } else {
                binding.tvMemoryEmptyList.isVisible = false
                binding.rvMemoryItems.isVisible = true
                if (binding.rvMemoryItems.adapter !== proSubFolderAdapter) {
                    binding.rvMemoryItems.adapter = proSubFolderAdapter
                }
                proSubFolderAdapter.submitList(proFolders)
            }
        } else {
            if (legacyFiles.isEmpty()) {
                binding.tvMemoryEmptyList.isVisible = true
                binding.tvMemoryEmptyList.text = getString(R.string.legacy_empty_files)
                binding.rvMemoryItems.isVisible = false
            } else {
                binding.tvMemoryEmptyList.isVisible = false
                binding.rvMemoryItems.isVisible = true
                if (binding.rvMemoryItems.adapter !== legacyFileAdapter) {
                    binding.rvMemoryItems.adapter = legacyFileAdapter
                }
                legacyFileAdapter.submitList(legacyFiles)
            }
        }
    }

    private fun showCellInspectorDialog(item: CsvSampleItem) {
        val dlgBinding = DialogCsvPreviewBinding.inflate(layoutInflater)
        val shownValue = if (item.status == com.example.data.model.ExtractionStatus.SUCCESS) {
            item.extractedValue
        } else {
            getString(statusLabel(item.status))
        }
        dlgBinding.tvPreviewMeta.text = getString(
            R.string.inspector_dialog_extracted,
            item.targetCell,
            shownValue,
        )
        val previewText = buildString {
            item.rawPreviewGrid.forEachIndexed { idx, row ->
                append(String.format(Locale.US, "%2d | %s\n", idx + 1, row.joinToString("  |  ")))
            }
        }.ifBlank { item.errorMessage ?: "-" }
        dlgBinding.tvPreviewContent.text = previewText

        AlertDialog.Builder(this)
            .setTitle(item.fileName)
            .setView(dlgBinding.root)
            .setPositiveButton(R.string.btn_close, null)
            .show()
    }

    private fun statusLabel(status: com.example.data.model.ExtractionStatus): Int = when (status) {
        com.example.data.model.ExtractionStatus.SUCCESS -> R.string.status_success
        com.example.data.model.ExtractionStatus.EMPTY_CELL -> R.string.status_empty_cell
        com.example.data.model.ExtractionStatus.FILE_TOO_SHORT -> R.string.status_short_file
        com.example.data.model.ExtractionStatus.READ_ERROR -> R.string.status_read_error
    }

    private fun showLegacyPreviewDialog(preview: LegacyPreviewData) {
        val dlgBinding = DialogCsvPreviewBinding.inflate(layoutInflater)
        dlgBinding.tvPreviewMeta.text = getString(R.string.legacy_preview_rows, preview.rows.size)
        val text = buildString {
            preview.rows.forEachIndexed { idx, row ->
                append(String.format(Locale.US, "%2d | %s\n", idx + 1, row.joinToString("  |  ")))
            }
        }.ifBlank { preview.rawContent }
        dlgBinding.tvPreviewContent.text = text

        val fileObj = LegacyCsvFile(preview.fileName, preview.uriString)
        AlertDialog.Builder(this)
            .setTitle(preview.fileName)
            .setView(dlgBinding.root)
            .setPositiveButton(R.string.btn_export) { _, _ -> exportLegacy(fileObj) }
            .setNeutralButton(R.string.btn_share) { _, _ -> viewModel.shareLegacyFile(this, fileObj) }
            .setNegativeButton(R.string.btn_close, null)
            .show()
    }

    private fun showHistorySheet() {
        HistoryBottomSheetFragment().show(supportFragmentManager, "history")
    }

    private fun showDisconnectDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.disconnect_dialog_title)
            .setMessage(R.string.disconnect_dialog_body)
            .setPositiveButton(R.string.disconnect_dialog_confirm) { _, _ ->
                viewModel.releaseMachine(viewModel.loggerMode.value)
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    private data class ModeMemoryHeader(
        val mode: LoggerMode,
        val proName: String?,
        val proStatus: MachineStatus,
        val proFolders: List<com.example.data.model.TestSubFolder>,
        val legacyName: String?,
    )

    private data class ProBatchMeta(
        val mode: LoggerMode,
        val folder: String,
        val cell: String,
        val processing: Boolean,
        val progress: Float,
    )
}
