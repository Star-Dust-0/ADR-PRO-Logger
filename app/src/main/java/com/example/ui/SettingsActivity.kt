package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.R
import com.example.data.model.OutputFormat
import com.example.databinding.ActivitySettingsBinding
import com.example.databinding.DialogTargetCellBinding
import com.example.utils.OpenReadOnlyTree
import com.example.utils.StoragePrefs
import com.example.utils.UpdateChecker
import com.example.utils.UpdateFlow
import com.example.viewmodel.CsvAggregatorViewModel
import dev.oneuiproject.oneui.widget.SemToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.util.Locale

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private val prefs by lazy { getSharedPreferences(CsvAggregatorViewModel.PREFS_NAME, Context.MODE_PRIVATE) }

    private val saveLocationLauncher = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            // The machine's USB drive is read-only for this app, so it can never be a save location.
            if (StoragePrefs.isSameVolumeAsMachine(this, uri)) {
                SemToast.makeText(this, getString(R.string.save_location_same_volume_error), Toast.LENGTH_SHORT).show()
                return@registerForActivityResult
            }
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            } catch (_: Exception) {
            }
            // Resolving the folder name is Binder IPC to the provider: keep it off the main thread.
            lifecycleScope.launch(Dispatchers.IO) {
                val name = DocumentFile.fromTreeUri(this@SettingsActivity, uri)?.name
                    ?: uri.lastPathSegment ?: "Selected folder"
                prefs.edit()
                    .putString(CsvAggregatorViewModel.KEY_SAVE_TREE_URI, uri.toString())
                    .putString(CsvAggregatorViewModel.KEY_SAVE_TREE_NAME, name)
                    .apply()
                withContext(Dispatchers.Main) {
                    SemToast.makeText(this@SettingsActivity, getString(R.string.toast_save_location_set, name), Toast.LENGTH_SHORT).show()
                    bindPreferences()
                }
            }
        }
    }

    private val proMachineLauncher = registerForActivityResult(OpenReadOnlyTree()) { uri: Uri? ->
        if (uri != null) saveMachineUri(uri, CsvAggregatorViewModel.KEY_PRO_ROOT_URI, CsvAggregatorViewModel.KEY_PRO_ROOT_NAME)
    }

    private val legacyMachineLauncher = registerForActivityResult(OpenReadOnlyTree()) { uri: Uri? ->
        if (uri != null) saveMachineUri(uri, CsvAggregatorViewModel.KEY_LEGACY_ROOT_URI, CsvAggregatorViewModel.KEY_LEGACY_ROOT_NAME)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbarLayout.setTitle(getString(R.string.settings_title), getString(R.string.settings_title))
        binding.toolbarLayout.showNavigationButtonAsBack = true
        binding.toolbarLayout.setNavigationButtonOnClickListener { finish() }

        bindPreferences()
        setupListeners()
        observeUpdates()
    }

    private fun saveMachineUri(uri: Uri, uriKey: String, nameKey: String) {
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        } catch (_: Exception) {
        }
        lifecycleScope.launch(Dispatchers.IO) {
            val name = DocumentFile.fromTreeUri(this@SettingsActivity, uri)?.name
                ?: uri.lastPathSegment ?: "TESTS"
            prefs.edit().putString(uriKey, uri.toString()).putString(nameKey, name).apply()
            withContext(Dispatchers.Main) {
                SemToast.makeText(this@SettingsActivity, getString(R.string.toast_root_saved), Toast.LENGTH_SHORT).show()
                bindPreferences()
            }
        }
    }

    private fun bindPreferences() {
        val saveName = prefs.getString(CsvAggregatorViewModel.KEY_SAVE_TREE_NAME, null)
        binding.cardSaveLocation.summary = saveName ?: getString(R.string.settings_save_default)
        binding.cardSaveDefault.isVisible = saveName != null

        val cell = prefs.getString(CsvAggregatorViewModel.KEY_TARGET_CELL, "B9") ?: "B9"
        binding.cardTargetCell.summary = getString(R.string.settings_target_cell_desc, cell)

        val detailed = prefs.getString(CsvAggregatorViewModel.KEY_OUTPUT_FORMAT, OutputFormat.SINGLE_COLUMN_ONLY.name) ==
            OutputFormat.DETAILED_WITH_FILENAMES.name
        binding.switchDetailedFormat.isChecked = detailed

        val proName = prefs.getString(CsvAggregatorViewModel.KEY_PRO_ROOT_NAME, null)
        val legacyName = prefs.getString(CsvAggregatorViewModel.KEY_LEGACY_ROOT_NAME, null)
        binding.cardProMachine.summary = proName ?: getString(R.string.home_row_machine_off)
        binding.cardLegacyMachine.summary = legacyName ?: getString(R.string.home_row_machine_off)
        binding.cardDisconnect.isVisible = proName != null || legacyName != null

        binding.cardVersion.summary = UpdateChecker.currentVersion(this)
    }

    private fun setupListeners() {
        binding.cardSaveLocation.setOnClickListener { saveLocationLauncher.launch(null) }
        binding.cardSaveDefault.setOnClickListener {
            prefs.getString(CsvAggregatorViewModel.KEY_SAVE_TREE_URI, null)?.let {
                try {
                    contentResolver.releasePersistableUriPermission(
                        Uri.parse(it),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                    )
                } catch (_: Exception) {
                }
            }
            prefs.edit()
                .remove(CsvAggregatorViewModel.KEY_SAVE_TREE_URI)
                .remove(CsvAggregatorViewModel.KEY_SAVE_TREE_NAME)
                .apply()
            SemToast.makeText(this, getString(R.string.toast_save_location_default), Toast.LENGTH_SHORT).show()
            bindPreferences()
        }

        binding.cardTargetCell.setOnClickListener { showTargetCellDialog() }
        binding.switchDetailedFormat.onCheckedChangedListener = { _, checked ->
            val format = if (checked) OutputFormat.DETAILED_WITH_FILENAMES else OutputFormat.SINGLE_COLUMN_ONLY
            prefs.edit().putString(CsvAggregatorViewModel.KEY_OUTPUT_FORMAT, format.name).apply()
        }

        binding.cardProMachine.setOnClickListener { proMachineLauncher.launch(null) }
        binding.cardLegacyMachine.setOnClickListener { legacyMachineLauncher.launch(null) }
        binding.cardDisconnect.setOnClickListener { showDisconnectDialog() }

        binding.switchAutoUpdate.onCheckedChangedListener = { _, checked ->
            UpdateChecker.setAuto(this, checked)
        }
        binding.cardCheckUpdates.setOnClickListener {
            val checker = UpdateChecker.state
            val flow = UpdateFlow.state
            if (checker is UpdateChecker.State.Available || flow is UpdateFlow.State.Ready || flow is UpdateFlow.State.Failed) {
                UpdateFlow.start(this)
            } else if (checker !is UpdateChecker.State.Checking) {
                UpdateChecker.manualCheck(this)
            }
        }

        binding.cardVersion.setOnClickListener {
            startActivity(Intent(this, AboutActivity::class.java))
        }

        binding.cardRepo.setOnClickListener {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(UpdateChecker.PAGE)))
            } catch (_: Exception) {
            }
        }
    }

    private fun observeUpdates() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(UpdateChecker.stateFlow, UpdateChecker.autoFlow, UpdateFlow.stateFlow) { checker, auto, flow ->
                    binding.switchAutoUpdate.isChecked = auto
                    val canAct = checker is UpdateChecker.State.Available || flow is UpdateFlow.State.Ready || flow is UpdateFlow.State.Failed
                    binding.cardCheckUpdates.title = getString(if (canAct) R.string.update_title_new else R.string.update_check)
                    binding.cardCheckUpdates.summary = when {
                        flow is UpdateFlow.State.Downloading -> getString(R.string.update_downloading, flow.percent)
                        flow is UpdateFlow.State.Ready -> getString(R.string.update_ready)
                        flow is UpdateFlow.State.Failed -> getString(R.string.update_failed)
                        checker is UpdateChecker.State.Checking -> getString(R.string.update_checking)
                        checker is UpdateChecker.State.Available -> getString(R.string.update_available, checker.version)
                        checker is UpdateChecker.State.UpToDate -> getString(R.string.update_latest)
                        checker is UpdateChecker.State.Failed -> getString(R.string.update_failed)
                        else -> getString(R.string.update_check_desc, UpdateChecker.currentVersion(this@SettingsActivity))
                    }
                }.collect { }
            }
        }
    }

    private fun showTargetCellDialog() {
        val dlgBinding = DialogTargetCellBinding.inflate(layoutInflater)
        val current = prefs.getString(CsvAggregatorViewModel.KEY_TARGET_CELL, "B9") ?: "B9"
        dlgBinding.etTargetCell.setText(current)
        dlgBinding.etTargetCell.setSelection(current.length)

        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.dialog_settings_title)
            .setView(dlgBinding.root)
            .setPositiveButton(R.string.btn_save, null)
            .setNegativeButton(R.string.btn_cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val clean = dlgBinding.etTargetCell.text?.toString()
                    ?.trim()?.uppercase(Locale.ROOT).orEmpty().ifEmpty { "B9" }
                if (com.example.data.util.CsvParserUtil.parseCellReference(clean) == null) {
                    // The error belongs to the TextInputLayout, so it renders inline without clipping.
                    dlgBinding.tilTargetCell.error = getString(R.string.error_invalid_cell_ref)
                    return@setOnClickListener
                }
                dlgBinding.tilTargetCell.error = null
                prefs.edit().putString(CsvAggregatorViewModel.KEY_TARGET_CELL, clean).apply()
                SemToast.makeText(
                    this,
                    getString(R.string.toast_settings_updated, clean),
                    Toast.LENGTH_SHORT,
                ).show()
                bindPreferences()
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun showDisconnectDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.disconnect_dialog_title)
            .setMessage(R.string.disconnect_dialog_body)
            .setPositiveButton(R.string.disconnect_dialog_confirm) { _, _ ->
                listOf(CsvAggregatorViewModel.KEY_PRO_ROOT_URI, CsvAggregatorViewModel.KEY_LEGACY_ROOT_URI).forEach { key ->
                    prefs.getString(key, null)?.let { saved ->
                        val uri = Uri.parse(saved)
                        try {
                            contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                        } catch (_: Exception) {
                        }
                    }
                }
                prefs.edit()
                    .remove(CsvAggregatorViewModel.KEY_PRO_ROOT_URI)
                    .remove(CsvAggregatorViewModel.KEY_PRO_ROOT_NAME)
                    .remove(CsvAggregatorViewModel.KEY_LEGACY_ROOT_URI)
                    .remove(CsvAggregatorViewModel.KEY_LEGACY_ROOT_NAME)
                    .apply()
                SemToast.makeText(this, getString(R.string.toast_access_released), Toast.LENGTH_SHORT).show()
                bindPreferences()
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }
}
