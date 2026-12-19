package com.example.ui.adapters

import android.text.format.Formatter
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.R
import androidx.core.graphics.ColorUtils
import com.example.data.db.BatchHistoryEntity
import com.example.data.model.CsvSampleItem
import com.example.data.model.ExtractionStatus
import com.example.data.model.LegacyCsvFile
import com.example.data.model.TestSubFolder
import com.example.databinding.ItemHistoryRowOneuiBinding
import com.example.databinding.ItemLegacyFileBinding
import com.example.databinding.ItemProSubfolderBinding
import com.example.databinding.ItemSampleRowBinding
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

class ProSubFolderAdapter(
    private val onMergeClick: (TestSubFolder) -> Unit,
) : ListAdapter<TestSubFolder, ProSubFolderAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemProSubfolderBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        val ctx = holder.binding.root.context
        holder.binding.tvFolderName.text = item.folderName
        holder.binding.tvSampleCount.text = ctx.getString(R.string.samples_count, item.csvCount)
        holder.binding.btnMergeFolder.setOnClickListener { onMergeClick(item) }
        holder.binding.root.setOnClickListener { onMergeClick(item) }
    }

    class VH(val binding: ItemProSubfolderBinding) : RecyclerView.ViewHolder(binding.root)

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<TestSubFolder>() {
            override fun areItemsTheSame(a: TestSubFolder, b: TestSubFolder) = a.uriString == b.uriString
            override fun areContentsTheSame(a: TestSubFolder, b: TestSubFolder) = a == b
        }
    }
}

class LegacyFileAdapter(
    private val onExportClick: (LegacyCsvFile) -> Unit,
    private val onShareClick: (LegacyCsvFile) -> Unit,
    private val onPreviewClick: (LegacyCsvFile) -> Unit,
) : ListAdapter<LegacyCsvFile, LegacyFileAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemLegacyFileBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        val ctx = holder.binding.root.context
        holder.binding.tvLegacyFileName.text = item.fileName
        val sizeStr = if (item.sizeBytes > 0) Formatter.formatShortFileSize(ctx, item.sizeBytes) else ""
        holder.binding.tvLegacyFileMeta.text = if (sizeStr.isNotEmpty()) {
            ctx.getString(R.string.legacy_file_meta, sizeStr)
        } else {
            ctx.getString(R.string.legacy_file_tap_preview)
        }
        holder.binding.btnExportLegacy.setOnClickListener { onExportClick(item) }
        holder.binding.btnShareLegacy.setOnClickListener { onShareClick(item) }
        holder.binding.root.setOnClickListener { onPreviewClick(item) }
    }

    class VH(val binding: ItemLegacyFileBinding) : RecyclerView.ViewHolder(binding.root)

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<LegacyCsvFile>() {
            override fun areItemsTheSame(a: LegacyCsvFile, b: LegacyCsvFile) = a.uriString == b.uriString
            override fun areContentsTheSame(a: LegacyCsvFile, b: LegacyCsvFile) = a == b
        }
    }
}

class SampleRowAdapter(
    private val onItemClick: (CsvSampleItem) -> Unit,
) : ListAdapter<CsvSampleItem, SampleRowAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemSampleRowBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        holder.binding.tvSampleIndex.text = (position + 1).toString()
        holder.binding.tvSampleName.text = item.fileName
        val ok = item.status == ExtractionStatus.SUCCESS
        holder.binding.tvSampleValue.text = if (ok) item.extractedValue else "-"
        holder.binding.tvSampleValue.alpha = if (ok) 1f else 0.55f
        // The pill takes 12% of the same primary colour as its text, so it follows dark mode and
        // the One UI colour palette instead of a fixed blue.
        holder.binding.tvSampleValue.background?.mutate()?.let { pill ->
            pill.setTint(ColorUtils.setAlphaComponent(holder.binding.tvSampleValue.currentTextColor, 31))
        }
        holder.binding.root.setOnClickListener { onItemClick(item) }
    }

    class VH(val binding: ItemSampleRowBinding) : RecyclerView.ViewHolder(binding.root)

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<CsvSampleItem>() {
            override fun areItemsTheSame(a: CsvSampleItem, b: CsvSampleItem) = a.id == b.id
            override fun areContentsTheSame(a: CsvSampleItem, b: CsvSampleItem) = a == b
        }
    }
}


/** One UI history rows, backed by a ListAdapter so a Room update does not re-inflate the list. */
class HistoryAdapter(
    private val onSelect: (BatchHistoryEntity) -> Unit,
    private val onDelete: (BatchHistoryEntity) -> Unit,
) : ListAdapter<BatchHistoryEntity, HistoryAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemHistoryRowOneuiBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        val ctx = holder.binding.root.context
        holder.binding.rowTitle.text = item.folderName
        holder.binding.rowSummary.text = ctx.getString(
            R.string.history_item_samples_cell,
            formatTimestamp(item.processedTimestamp),
            item.sampleCount,
            item.targetCell,
        )
        holder.binding.root.setOnClickListener { onSelect(item) }
        holder.binding.rowDelete.setOnClickListener { onDelete(item) }
    }

    class VH(val binding: ItemHistoryRowOneuiBinding) : RecyclerView.ViewHolder(binding.root)

    companion object {
        /** Locale-aware date and time from java.time (minSdk 26), not a hardcoded US pattern. */
        fun formatTimestamp(millis: Long): String =
            DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
                .withLocale(Locale.getDefault())
                .withZone(ZoneId.systemDefault())
                .format(Instant.ofEpochMilli(millis))

        private val DIFF = object : DiffUtil.ItemCallback<BatchHistoryEntity>() {
            override fun areItemsTheSame(a: BatchHistoryEntity, b: BatchHistoryEntity) = a.id == b.id
            override fun areContentsTheSame(a: BatchHistoryEntity, b: BatchHistoryEntity) = a == b
        }
    }
}
