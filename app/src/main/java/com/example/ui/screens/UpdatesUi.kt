package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.oneui.OneUiCard
import com.example.ui.oneui.OneUiDivider
import com.example.ui.oneui.OneUiIconBadge
import com.example.ui.oneui.OneUiPill
import com.example.ui.oneui.OneUiRow
import com.example.ui.oneui.OneUiSwitch
import com.example.utils.UpdateChecker
import com.example.utils.UpdateFlow
import java.util.Locale

/** Everything the Updates card needs, so the card can be rendered from plain values. */
data class UpdateUi(
    val current: String = "",
    val auto: Boolean = true,
    val checking: Boolean = false,
    val available: String? = null,
    val upToDate: Boolean = false,
    val failed: Boolean = false,
    val downloadPercent: Int? = null,
    val ready: Boolean = false,
    val downloadFailed: Boolean = false,
    val sizeBytes: Long = 0L,
)

fun readUpdateUi(context: Context): UpdateUi {
    val checker = UpdateChecker.state
    val flow = UpdateFlow.state
    return UpdateUi(
        current = UpdateChecker.currentVersion(context),
        auto = UpdateChecker.auto,
        checking = checker is UpdateChecker.State.Checking,
        available = (checker as? UpdateChecker.State.Available)?.version,
        upToDate = checker is UpdateChecker.State.UpToDate,
        failed = checker is UpdateChecker.State.Failed,
        downloadPercent = (flow as? UpdateFlow.State.Downloading)?.percent,
        ready = flow is UpdateFlow.State.Ready,
        downloadFailed = flow is UpdateFlow.State.Failed,
        sizeBytes = UpdateChecker.asset?.size ?: 0L,
    )
}

private fun mb(b: Long) = String.format(Locale.US, "%.1f", b / 1048576.0)

/** Settings > Updates: automatic switch, the manual check, and the download/install action. */
@Composable
fun UpdatesCard(ui: UpdateUi, onAutoChange: (Boolean) -> Unit, onCheck: () -> Unit, onAction: () -> Unit) {
    val summary = when {
        ui.downloadPercent != null -> stringResource(R.string.update_downloading, ui.downloadPercent)
        ui.ready -> stringResource(R.string.update_ready)
        ui.downloadFailed -> stringResource(R.string.update_failed)
        ui.checking -> stringResource(R.string.update_checking)
        ui.available != null -> stringResource(R.string.update_available, ui.available)
        ui.upToDate -> stringResource(R.string.update_latest)
        ui.failed -> stringResource(R.string.update_failed)
        else -> stringResource(R.string.update_check_desc, ui.current)
    }
    val canAct = ui.available != null || ui.ready || ui.downloadFailed
    OneUiCard {
        OneUiRow(
            title = stringResource(R.string.update_auto),
            summary = stringResource(R.string.update_auto_desc),
            leading = { OneUiIconBadge(Icons.Outlined.Update) },
            trailing = { OneUiSwitch(ui.auto, onAutoChange) },
        )
        OneUiDivider()
        OneUiRow(
            title = if (canAct) stringResource(R.string.update_title_new) else stringResource(R.string.update_check),
            summary = summary,
            leading = { OneUiIconBadge(Icons.Outlined.SystemUpdate) },
            trailing = {
                when {
                    ui.downloadPercent != null -> UpdateRing(ui.downloadPercent, 40.dp, 4.dp, 11)
                    canAct -> OneUiPill(
                        if (ui.ready) stringResource(R.string.update_install) else stringResource(R.string.update_download),
                        onAction,
                    )
                    ui.checking -> Unit
                    else -> OneUiPill(stringResource(R.string.update_check_short), onCheck)
                }
            },
            onClick = { if (!canAct && !ui.checking) onCheck() },
        )
    }
    Text(
        stringResource(R.string.update_privacy),
        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, lineHeight = 18.sp,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

/** A circular progress ring with the percentage in the middle. */
@Composable
fun UpdateRing(percent: Int, size: Dp, stroke: Dp, textSize: Int) {
    val cs = MaterialTheme.colorScheme
    val track = cs.onSurface.copy(alpha = 0.18f)
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val w = stroke.toPx()
            val d = Size(this.size.width - w, this.size.height - w)
            drawArc(track, 0f, 360f, false, Offset(w / 2, w / 2), d, style = Stroke(w))
            drawArc(cs.primary, -90f, 360f * percent / 100f, false, Offset(w / 2, w / 2), d, style = Stroke(w, cap = StrokeCap.Round))
        }
        Text("$percent%", color = cs.onSurface, fontSize = textSize.sp, fontWeight = FontWeight.Bold)
    }
}

/** The full screen shown while the APK downloads: ring, percentage in the middle, and a way to cancel. */
@Composable
fun UpdateProgressOverlay() {
    val st = UpdateFlow.state as? UpdateFlow.State.Downloading
    if (!UpdateFlow.progressScreen || st == null) return
    val cs = MaterialTheme.colorScheme
    Dialog(
        onDismissRequest = { UpdateFlow.progressScreen = false },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        Box(Modifier.fillMaxSize().background(cs.background), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                UpdateRing(st.percent, 200.dp, 16.dp, 48)
                Spacer(Modifier.height(24.dp))
                Text(
                    stringResource(R.string.update_downloading_title, UpdateChecker.asset?.version ?: ""),
                    color = cs.onSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (st.total > 0) stringResource(R.string.update_download_progress, mb(st.done), mb(st.total))
                    else stringResource(R.string.update_checking),
                    color = cs.onSurfaceVariant, fontSize = 15.sp, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(24.dp))
                OneUiPill(stringResource(R.string.btn_cancel)) {
                    UpdateFlow.cancel()
                    UpdateFlow.progressScreen = false
                }
            }
        }
    }
}
