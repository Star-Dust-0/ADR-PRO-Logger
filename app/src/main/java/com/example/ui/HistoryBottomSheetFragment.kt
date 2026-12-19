package com.example.ui

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.R
import com.example.data.db.BatchHistoryEntity
import com.example.databinding.ItemHistoryRowOneuiBinding
import com.example.databinding.SheetHistoryOneuiBinding
import com.example.viewmodel.CsvAggregatorViewModel
import dev.oneuiproject.oneui.app.SemBottomSheetDialogFragment
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * One UI bottom sheet for the merge history, built from the oneui-design library:
 * SemBottomSheetDialogFragment, the library drag handle, the library title style and
 * the library divider colour. The history itself is a plain One UI list - rows split by
 * thin dividers, no cards - and the list scrolls inside the sheet.
 */
class HistoryBottomSheetFragment : SemBottomSheetDialogFragment(R.layout.sheet_history_oneui) {

    // No Listener field: the sheet talks to the shared ViewModel, so a recreated sheet (rotation,
    // process death) still loads and deletes instead of silently doing nothing.
    private val viewModel: CsvAggregatorViewModel by activityViewModels()
    /** Locale-aware date and time, formatted with java.time (minSdk 26). */
    private fun formatTimestamp(millis: Long): String =
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(Locale.getDefault())
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(millis))

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = SheetHistoryOneuiBinding.bind(view)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.historyList.collect { list -> render(binding, list) }
            }
        }
    }

    private fun render(binding: SheetHistoryOneuiBinding, list: List<BatchHistoryEntity>) {
        binding.historyList.removeAllViews()
        binding.tvHistoryEmpty.isVisible = list.isEmpty()
        binding.historyScroll.isVisible = list.isNotEmpty()
        list.forEachIndexed { index, item ->
            val row = ItemHistoryRowOneuiBinding.inflate(layoutInflater, binding.historyList, false)
            row.rowTitle.text = item.folderName
            row.rowSummary.text = getString(
                R.string.history_item_samples_cell,
                formatTimestamp(item.processedTimestamp),
                item.sampleCount,
                item.targetCell,
            )
            row.root.setOnClickListener { onHistorySelected(item) }
            row.rowDelete.setOnClickListener { viewModel.deleteHistoryItem(item.id) }
            binding.historyList.addView(row.root)
            if (index != list.lastIndex) {
                binding.historyList.addView(buildDivider())
            }
        }
    }

    private fun onHistorySelected(batch: BatchHistoryEntity) {
        viewModel.setLoggerMode(com.example.data.model.LoggerMode.PRO)
        viewModel.loadHistoryBatch(batch)
        dismiss()
    }

    /** One UI list divider: one hairline, inset to the row text. */
    private fun buildDivider(): View {
        val density = resources.displayMetrics.density
        val inset = (22 * density).toInt()
        return View(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (density).toInt().coerceAtLeast(1),
            ).apply {
                marginStart = inset
                marginEnd = inset
            }
            setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.history_divider))
        }
    }
}
