package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CsvSampleItem
import com.example.data.model.ExtractionStatus
import com.example.data.model.OutputFormat
import com.example.ui.oneui.OneUiDims
import com.example.ui.oneui.OneUiDivider

/** The extracted values table, in the same card language as the rest of the app. */
@Composable
fun CsvTablePreview(
    items: List<CsvSampleItem>,
    targetCell: String,
    outputFormat: OutputFormat,
    onFormatChanged: (OutputFormat) -> Unit,
    onItemClick: (CsvSampleItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(OneUiDims.CardRadius)).background(cs.surface),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.TableChart, null, tint = cs.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(R.string.table_preview_title), color = cs.onSurface, fontSize = 17.sp,
                fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.clip(RoundedCornerShape(50)).background(cs.primary.copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                Text(
                    stringResource(R.string.samples_total_count, items.size), color = cs.primary,
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                )
            }
        }
        OneUiDivider(20.dp)
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 6.dp)) {
            Text(stringResource(R.string.table_header_index), Modifier.width(30.dp), color = cs.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(stringResource(R.string.table_header_filename), Modifier.weight(1f), color = cs.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(stringResource(R.string.table_header_extracted_value), color = cs.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(38.dp))
        }
        if (items.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.table_empty_state), color = cs.onSurfaceVariant, fontSize = 14.sp)
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
                itemsIndexed(items, key = { _, it -> it.id }) { index, item ->
                    SampleRowItem(index + 1, item) { onItemClick(item) }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun SampleRowItem(index: Int, item: CsvSampleItem, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ok = item.status == ExtractionStatus.SUCCESS
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp).heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$index", Modifier.width(30.dp), color = cs.onSurfaceVariant, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Text(
            item.fileName, Modifier.weight(1f), color = cs.onSurface, fontSize = 15.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Box(
            Modifier.clip(RoundedCornerShape(10.dp))
                .background(if (ok) cs.primary.copy(alpha = 0.14f) else cs.error.copy(alpha = 0.14f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                if (ok) item.extractedValue else "-",
                fontFamily = FontFamily.Monospace, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                color = if (ok) cs.primary else cs.error,
            )
        }
        IconButton(onClick = onClick, modifier = Modifier.size(38.dp)) {
            Icon(Icons.Filled.Visibility, null, tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
    }
}
