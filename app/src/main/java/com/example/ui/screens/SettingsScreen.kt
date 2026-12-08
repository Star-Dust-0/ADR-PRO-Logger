package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.oneui.OneUiCard
import com.example.ui.oneui.OneUiChevron
import com.example.ui.oneui.OneUiConfirmOverlay
import com.example.ui.oneui.OneUiDivider
import com.example.ui.oneui.OneUiIconBadge
import com.example.ui.oneui.OneUiPill
import com.example.ui.oneui.OneUiRow
import com.example.ui.oneui.OneUiScreen
import com.example.ui.oneui.OneUiSectionLabel
import com.example.ui.oneui.OneUiSwitch

/** Everything the settings page shows, so the page can be rendered from plain values. */
data class SettingsState(
    val targetCell: String = "B9",
    val saveLocationName: String? = null,
    val machineName: String? = null,
    val detailedFormat: Boolean = false,
    val version: String = "",
    val showDisconnect: Boolean = false,
    val update: UpdateUi = UpdateUi(),
)

data class SettingsActions(
    val onBack: () -> Unit = {},
    val onChangeSaveLocation: () -> Unit = {},
    val onUseDefaultSaveLocation: () -> Unit = {},
    val onTargetCell: () -> Unit = {},
    val onDetailedFormat: (Boolean) -> Unit = {},
    val onChangeMachine: () -> Unit = {},
    val onAskDisconnect: () -> Unit = {},
    val onConfirmDisconnect: () -> Unit = {},
    val onCancelDisconnect: () -> Unit = {},
    val onAutoCheck: (Boolean) -> Unit = {},
    val onCheckUpdates: () -> Unit = {},
    val onUpdateAction: () -> Unit = {},
    val onOpenRepo: () -> Unit = {},
)

@Composable
fun SettingsContent(state: SettingsState, actions: SettingsActions, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Box(modifier.fillMaxSize()) {
        OneUiScreen(
            title = stringResource(R.string.settings_title),
            onBack = actions.onBack,
        ) {
            OneUiSectionLabel(stringResource(R.string.settings_section_saving))
            OneUiCard {
                OneUiRow(
                    title = stringResource(R.string.settings_save_location),
                    summary = state.saveLocationName ?: stringResource(R.string.settings_save_default),
                    leading = { OneUiIconBadge(Icons.Filled.Folder) },
                    trailing = { OneUiPill(stringResource(R.string.settings_change), actions.onChangeSaveLocation) },
                    onClick = actions.onChangeSaveLocation,
                )
                if (state.saveLocationName != null) {
                    OneUiDivider()
                    OneUiRow(
                        title = stringResource(R.string.settings_use_default),
                        summary = stringResource(R.string.settings_save_default),
                        modifier = Modifier.padding(start = 54.dp),
                        onClick = actions.onUseDefaultSaveLocation,
                    )
                }
            }
            Text(
                stringResource(R.string.settings_save_location_desc),
                color = cs.onSurfaceVariant, fontSize = 13.sp, lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )

            OneUiSectionLabel(stringResource(R.string.settings_section_merging))
            OneUiCard {
                OneUiRow(
                    title = stringResource(R.string.settings_target_cell),
                    summary = stringResource(R.string.settings_target_cell_desc, state.targetCell),
                    leading = { OneUiIconBadge(Icons.Filled.GridOn) },
                    trailing = { OneUiPill(stringResource(R.string.settings_change), actions.onTargetCell) },
                    onClick = actions.onTargetCell,
                )
                OneUiDivider()
                OneUiRow(
                    title = stringResource(R.string.settings_detailed_format),
                    summary = stringResource(R.string.settings_detailed_format_desc),
                    trailing = { OneUiSwitch(state.detailedFormat, actions.onDetailedFormat) },
                )
            }

            OneUiSectionLabel(stringResource(R.string.settings_section_machine))
            OneUiCard {
                OneUiRow(
                    title = stringResource(R.string.settings_test_folder),
                    summary = state.machineName ?: stringResource(R.string.home_row_machine_off),
                    leading = { OneUiIconBadge(Icons.Filled.Usb) },
                    trailing = { OneUiPill(stringResource(R.string.settings_change), actions.onChangeMachine) },
                    onClick = actions.onChangeMachine,
                )
                if (state.machineName != null) {
                    OneUiDivider()
                    OneUiRow(
                        title = stringResource(R.string.settings_disconnect),
                        summary = stringResource(R.string.settings_disconnect_desc),
                        modifier = Modifier.padding(start = 54.dp),
                        trailing = { OneUiChevron() },
                        onClick = actions.onAskDisconnect,
                    )
                }
            }
            Text(
                stringResource(R.string.settings_machine_readonly),
                color = cs.onSurfaceVariant, fontSize = 13.sp, lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )

            OneUiSectionLabel(stringResource(R.string.settings_section_updates))
            UpdatesCard(
                ui = state.update,
                onAutoChange = actions.onAutoCheck,
                onCheck = actions.onCheckUpdates,
                onAction = actions.onUpdateAction,
            )

            OneUiSectionLabel(stringResource(R.string.settings_section_about))
            OneUiCard {
                OneUiRow(
                    title = stringResource(R.string.settings_version),
                    summary = state.version,
                    leading = { OneUiIconBadge(Icons.Outlined.Info) },
                )
                OneUiDivider()
                OneUiRow(
                    title = stringResource(R.string.settings_repo),
                    summary = "Star-Dust-0/ADR-PRO-Logger",
                    leading = { OneUiIconBadge(Icons.Outlined.Language) },
                    trailing = { OneUiChevron() },
                    onClick = actions.onOpenRepo,
                )
            }
        }
        if (state.showDisconnect) {
            OneUiConfirmOverlay(
                title = stringResource(R.string.disconnect_dialog_title),
                body = stringResource(R.string.disconnect_dialog_body),
                confirmLabel = stringResource(R.string.disconnect_dialog_confirm),
                dismissLabel = stringResource(R.string.btn_cancel),
                onConfirm = actions.onConfirmDisconnect,
                onDismiss = actions.onCancelDisconnect,
            )
        }
    }
}
