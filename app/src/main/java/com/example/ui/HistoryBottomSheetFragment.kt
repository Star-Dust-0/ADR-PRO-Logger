package com.example.ui

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.R
import com.example.data.db.BatchHistoryEntity
import com.example.databinding.ItemHistoryCardBinding
import com.example.databinding.SheetHistoryOneuiBinding
import com.example.viewmodel.CsvAggregatorViewModel
import dev.oneuiproject.oneui.app.SemBottomSheetDialogFragment
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * One UI bottom sheet for the merge history, built from the oneui-design library:
 * SemBottomSheetDialogFragment, the library drag handle, the library title style and
 * CardItemView rows with the library divider handling.
 */
class HistoryBottomSheetFragment : SemBottomSheetDialogFragment(R.layout.sheet_history_oneui) {

    interface Listener {
        fun onHistorySelected(batch: BatchHistoryEntity)
        fun onHistoryDeleted(id: Long)
    }

    var listener: Listener? = null

    private val viewModel: CsvAggregatorViewModel by activityViewModels()
    private val fmt = SimpleDateFormat("yyyy/MM/dd - HH:mm", Locale.US)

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
        binding.historyRows.removeAllViews()
        binding.tvHistoryEmpty.isVisible = list.isEmpty()
        binding.historyRows.isVisible = list.isNotEmpty()
        val dangerTint = ColorStateList.valueOf(
            ContextCompat.getColor(requireContext(), R.color.icon_danger),
        )
        list.forEachIndexed { index, item ->
            val row = ItemHistoryCardBinding.inflate(layoutInflater, binding.historyRows, false)
            row.root.title = item.folderName
            row.root.summary = getString(
                R.string.history_item_samples_cell,
                fmt.format(Date(item.processedTimestamp)),
                item.sampleCount,
                item.targetCell,
            )
            row.root.showTopDivider = index != 0
            row.root.setOnClickListener { listener?.onHistorySelected(item) }
            row.root.getEndImageView().apply {
                setImageResource(R.drawable.ic_delete)
                imageTintList = dangerTint
                contentDescription = getString(R.string.btn_delete)
                setOnClickListener { listener?.onHistoryDeleted(item.id) }
            }
            binding.historyRows.addView(row.root)
        }
    }
}
