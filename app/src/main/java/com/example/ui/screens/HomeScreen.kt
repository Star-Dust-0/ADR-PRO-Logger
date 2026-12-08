package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.CsvSampleItem
import com.example.data.model.MachineStatus
import com.example.data.model.OutputFormat
import com.example.ui.components.BatchHistorySheet
import com.example.ui.components.CsvCellInspectorDialog
import com.example.ui.components.CsvTablePreview
import com.example.ui.components.SettingsCellDialog
import com.example.ui.components.UsbSyncSheet
import com.example.ui.oneui.OneUiButton
import com.example.ui.oneui.OneUiCard
import com.example.ui.oneui.OneUiChevron
import com.example.ui.oneui.OneUiDivider
import com.example.ui.oneui.OneUiIconBadge
import com.example.ui.oneui.OneUiRow
import com.example.ui.oneui.OneUiScreen
import com.example.ui.oneui.OneUiSectionLabel
import com.example.utils.OpenReadOnlyTree
import com.example.utils.UpdateChecker
import com.example.utils.UpdateFlow
import com.example.viewmodel.CsvAggregatorViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Everything the home page shows, so the page can be rendered from plain values. */
data class HomeState(
    val folderName: String = "",
    val targetCell: String = "B9",
    val sampleCount: Int = 0,
    val successCount: Int = 0,
    val isProcessing: Boolean = false,
    val progress: Float = 0f,
    val items: List<CsvSampleItem> = emptyList(),
    val hasContent: Boolean = false,
    val outputFormat: OutputFormat = OutputFormat.SINGLE_COLUMN_ONLY,
    val machineName: String? = null,
    val average: Double = 0.0,
    val max: Double = 0.0,
    val min: Double = 0.0,
)

data class HomeActions(
    val onOpenSync: () -> Unit = {},
    val onPickFiles: () -> Unit = {},
    val onPickFolder: () -> Unit = {},
    val onLoadDemo: () -> Unit = {},
    val onAggregate: () -> Unit = {},
    val onShare: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onOpenHistory: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    val onItemClick: (CsvSampleItem) -> Unit = {},
)

private fun num(v: Double) = String.format(Locale.US, "%.2f", v)

@Composable
fun HomeContent(state: HomeState, actions: HomeActions, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    OneUiScreen(
        title = stringResource(R.string.app_name),
        subtitle = stringResource(R.string.app_header_subtitle),
        modifier = modifier,
        actions = {
            IconButton(onClick = actions.onOpenHistory) {
                Icon(Icons.Filled.History, stringResource(R.string.history_button_tooltip), tint = cs.onBackground)
            }
            IconButton(onClick = actions.onOpenSettings) {
                Icon(Icons.Outlined.Settings, stringResource(R.string.settings_button_tooltip), tint = cs.onBackground)
            }
        },
    ) {
        OneUiSectionLabel(stringResource(R.string.home_section_source))
        OneUiCard {
            OneUiRow(
                title = stringResource(R.string.home_row_machine),
                summary = state.machineName?.let { stringResource(R.string.home_row_machine_on, it) }
                    ?: stringResource(R.string.home_row_machine_off),
                leading = { OneUiIconBadge(Icons.Filled.Usb) },
                trailing = { OneUiChevron() },
                onClick = actions.onOpenSync,
            )
            OneUiDivider()
            OneUiRow(
                title = stringResource(R.string.home_row_files),
                summary = stringResource(R.string.home_row_files_desc),
                leading = { OneUiIconBadge(Icons.Filled.TableChart) },
                trailing = { OneUiChevron() },
                onClick = actions.onPickFiles,
            )
            OneUiDivider()
            OneUiRow(
                title = stringResource(R.string.home_row_folder),
                summary = stringResource(R.string.home_row_folder_desc),
                leading = { OneUiIconBadge(Icons.Filled.Folder) },
                trailing = { OneUiChevron() },
                onClick = actions.onPickFolder,
            )
            OneUiDivider()
            OneUiRow(
                title = stringResource(R.string.demo_card_title),
                summary = stringResource(R.string.demo_card_desc),
                leading = { OneUiIconBadge(Icons.Filled.PlayArrow) },
                trailing = { OneUiChevron() },
                onClick = actions.onLoadDemo,
            )
        }

        OneUiSectionLabel(stringResource(R.string.home_section_batch))
        OneUiCard {
            OneUiRow(
                title = state.folderName.ifEmpty { stringResource(R.string.home_batch_none) },
                summary = if (state.sampleCount > 0) {
                    stringResource(R.string.home_batch_summary, state.sampleCount, state.targetCell)
                } else null,
                leading = { OneUiIconBadge(Icons.Filled.GridOn) },
            )
            if (state.isProcessing) {
                Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 16.dp)) {
                    Text(
                        stringResource(R.string.home_processing),
                        color = cs.onSurfaceVariant, fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
                }
            }
            if (state.sampleCount > 0 && !state.isProcessing) {
                OneUiDivider(20.dp)
                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
                    StatCell(stringResource(R.string.home_stats_samples), state.sampleCount.toString(), Modifier.weight(1f))
                    StatCell(stringResource(R.string.home_stats_avg), num(state.average), Modifier.weight(1f))
                    StatCell(stringResource(R.string.home_stats_max), num(state.max), Modifier.weight(1f))
                    StatCell(stringResource(R.string.home_stats_min), num(state.min), Modifier.weight(1f))
                }
                OneUiDivider(20.dp)
                OneUiButton(
                    stringResource(R.string.btn_aggregate_now), actions.onAggregate,
                    Modifier.fillMaxWidth().padding(18.dp), enabled = !state.isProcessing, icon = Icons.Filled.PlayArrow,
                )
            }
        }

        OneUiSectionLabel(stringResource(R.string.home_section_export))
        OneUiCard {
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Text(
                    stringResource(R.string.export_card_title), color = cs.onSurface, fontSize = 17.sp, fontWeight = FontWeight.Medium,
                )
                Text(
                    stringResource(R.string.export_card_desc), color = cs.onSurfaceVariant, fontSize = 14.sp, lineHeight = 19.sp,
                    modifier = Modifier.padding(top = 2.dp, bottom = 14.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OneUiButton(
                        stringResource(R.string.btn_share), actions.onShare, Modifier.weight(1f),
                        enabled = state.hasContent, icon = Icons.Filled.Share,
                    )
                    OneUiButton(
                        stringResource(R.string.btn_save_csv), actions.onSave, Modifier.weight(1f),
                        filled = false, enabled = state.hasContent, icon = Icons.Filled.Download,
                    )
                }
            }
        }

        OneUiSectionLabel(stringResource(R.string.home_section_results))
        if (state.items.isEmpty()) {
            OneUiCard {
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 140.dp).padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(R.string.home_empty), color = cs.onSurfaceVariant, fontSize = 15.sp,
                        lineHeight = 21.sp, textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            CsvTablePreview(
                items = state.items,
                targetCell = state.targetCell,
                outputFormat = state.outputFormat,
                onFormatChanged = { },
                onItemClick = actions.onItemClick,
            )
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

private enum class Screen { Home, Settings }

@Composable
fun MainHomeScreen(viewModel: CsvAggregatorViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val folderName by viewModel.folderName.collectAsStateWithLifecycle()
    val targetCell by viewModel.targetCell.collectAsStateWithLifecycle()
    val outputFormat by viewModel.outputFormat.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val items by viewModel.extractedItems.collectAsStateWithLifecycle()
    val combined by viewModel.combinedCsvContent.collectAsStateWithLifecycle()
    val selected by viewModel.selectedItemForPreview.collectAsStateWithLifecycle()
    val history by viewModel.historyList.collectAsStateWithLifecycle()
    val toast by viewModel.toastMessage.collectAsStateWithLifecycle()
    val rootUri by viewModel.rootTestUriString.collectAsStateWithLifecycle()
    val rootName by viewModel.rootFolderName.collectAsStateWithLifecycle()
    val subFolders by viewModel.subFoldersList.collectAsStateWithLifecycle()
    val showSync by viewModel.showSyncSheet.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val machineStatus by viewModel.machineStatus.collectAsStateWithLifecycle()
    val stats by viewModel.summaryStats.collectAsStateWithLifecycle()
    val saveName by viewModel.saveLocationName.collectAsStateWithLifecycle()
    var screen by remember { mutableStateOf(Screen.Home) }
    var showSettingsCell by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showDisconnect by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(toast) {
        toast?.let {
            snackbar.showSnackbar(it)
            viewModel.clearToast()
        }
    }

    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) viewModel.loadFolderFromUri(uri)
    }
    val filesLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        if (uris.isNotEmpty()) viewModel.loadMultipleFilesFromUris(uris)
    }
    val createLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        if (uri != null) viewModel.writeCombinedCsvToUri(context, uri)
    }
    val saveLocationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) viewModel.setSaveLocation(uri)
    }
    val machineLauncher = rememberLauncherForActivityResult(OpenReadOnlyTree()) { uri: Uri? ->
        if (uri != null) {
            viewModel.saveRootTestUri(uri)
            viewModel.scanRootTestDirectory()
        }
    }

    val homeActions = HomeActions(
        onOpenSync = { viewModel.openSyncSheet() },
        onPickFiles = { filesLauncher.launch(arrayOf("text/*", "text/comma-separated-values", "application/csv", "*/*")) },
        onPickFolder = { folderLauncher.launch(null) },
        onLoadDemo = { viewModel.loadDemoFolder() },
        onAggregate = { viewModel.combineCurrentBatch() },
        onShare = { viewModel.shareCombinedCsv(context) },
        onSave = {
            if (!viewModel.saveCombinedCsvToSaveLocation(context)) {
                val folder = folderName.ifEmpty { "29_07_26" }
                val t = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                createLauncher.launch("Merge_${folder}_$t.csv")
            }
        },
        onOpenHistory = { showHistory = true },
        onOpenSettings = { screen = Screen.Settings },
        onItemClick = { viewModel.selectItemForPreview(it) },
    )

    val homeState = HomeState(
        folderName = folderName,
        targetCell = targetCell,
        sampleCount = items.size,
        successCount = stats.successCount,
        isProcessing = isProcessing,
        progress = progress,
        items = items,
        hasContent = combined.isNotEmpty(),
        outputFormat = outputFormat,
        machineName = rootName,
        average = stats.averageValue,
        max = stats.maxValue,
        min = stats.minValue,
    )

    val settingsActions = SettingsActions(
        onBack = { screen = Screen.Home },
        onChangeSaveLocation = { saveLocationLauncher.launch(null) },
        onUseDefaultSaveLocation = { viewModel.clearSaveLocation() },
        onTargetCell = { showSettingsCell = true },
        onDetailedFormat = { on ->
            viewModel.setOutputFormat(if (on) OutputFormat.DETAILED_WITH_FILENAMES else OutputFormat.SINGLE_COLUMN_ONLY)
        },
        onChangeMachine = { machineLauncher.launch(null) },
        onAskDisconnect = { showDisconnect = true },
        onConfirmDisconnect = {
            showDisconnect = false
            viewModel.releaseMachine()
        },
        onCancelDisconnect = { showDisconnect = false },
        onAutoCheck = { UpdateChecker.setAuto(context, it) },
        onCheckUpdates = { UpdateChecker.manualCheck(context) },
        onUpdateAction = { UpdateFlow.start(context) },
        onOpenRepo = {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(UpdateChecker.PAGE)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {
            }
        },
    )

    BackHandler(enabled = screen == Screen.Settings) { screen = Screen.Home }

    Box(modifier.fillMaxSize()) {
        when (screen) {
            Screen.Home -> HomeContent(homeState, homeActions)
            Screen.Settings -> SettingsContent(
                state = SettingsState(
                    targetCell = targetCell,
                    saveLocationName = saveName,
                    machineName = rootName,
                    detailedFormat = outputFormat == OutputFormat.DETAILED_WITH_FILENAMES,
                    version = UpdateChecker.currentVersion(context),
                    showDisconnect = showDisconnect,
                    update = readUpdateUi(context),
                ),
                actions = settingsActions,
            )
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }

    selected?.let { CsvCellInspectorDialog(it) { viewModel.selectItemForPreview(null) } }
    if (showSettingsCell) {
        SettingsCellDialog(targetCell, { viewModel.setTargetCell(it); showSettingsCell = false }, { showSettingsCell = false })
    }
    if (showHistory) {
        BatchHistorySheet(
            historyList = history,
            onSelectBatch = { viewModel.loadHistoryBatch(it); showHistory = false },
            onDeleteBatch = { viewModel.deleteHistoryItem(it) },
            onDismiss = { showHistory = false },
        )
    }
    if (showSync) {
        UsbSyncSheet(
            rootUriString = rootUri,
            subFolders = subFolders,
            isSyncing = isSyncing,
            status = machineStatus,
            onDismiss = { viewModel.dismissSyncSheet() },
            onSelectRootUri = { viewModel.saveRootTestUri(it); viewModel.scanRootTestDirectory() },
            onRescan = { viewModel.scanRootTestDirectory() },
            onRetry = { viewModel.scanRootTestDirectory() },
            onMergeSubFolder = { viewModel.mergeSubFolder(it) },
            onUnmountStorage = { viewModel.releaseMachine() },
        )
    }
}
