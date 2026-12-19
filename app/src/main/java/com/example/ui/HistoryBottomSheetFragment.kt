package com.example.ui

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.R
import com.example.data.model.LoggerMode
import com.example.databinding.SheetHistoryOneuiBinding
import com.example.ui.adapters.HistoryAdapter
import com.example.ui.adapters.OneUiListDivider
import com.example.viewmodel.CsvAggregatorViewModel
import dev.oneuiproject.oneui.app.SemBottomSheetDialogFragment
import kotlinx.coroutines.launch

/**
 * One UI bottom sheet for the merge history, built from the oneui-design library:
 * SemBottomSheetDialogFragment, the library drag handle, the library title style and the
 * library divider colour. The history itself is a RecyclerView with One UI list dividers, so a
 * Room update rebinds rows instead of re-inflating every row into a LinearLayout.
 *
 * There is no Listener field: the sheet talks to the shared ViewModel, so a recreated sheet
 * (rotation, process death) still loads and deletes instead of silently doing nothing.
 */
class HistoryBottomSheetFragment : SemBottomSheetDialogFragment(R.layout.sheet_history_oneui) {

    private val viewModel: CsvAggregatorViewModel by activityViewModels()

    private val historyAdapter = HistoryAdapter(
        onSelect = { batch ->
            viewModel.setLoggerMode(LoggerMode.PRO)
            viewModel.loadHistoryBatch(batch)
            dismiss()
        },
        onDelete = { batch -> viewModel.deleteHistoryItem(batch.id) },
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = SheetHistoryOneuiBinding.bind(view)

        binding.rvHistory.layoutManager = LinearLayoutManager(requireContext())
        binding.rvHistory.adapter = historyAdapter
        binding.rvHistory.addItemDecoration(OneUiListDivider(requireContext()))

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.historyList.collect { list ->
                    binding.tvHistoryEmpty.isVisible = list.isEmpty()
                    binding.rvHistory.isVisible = list.isNotEmpty()
                    historyAdapter.submitList(list)
                }
            }
        }
    }
}
