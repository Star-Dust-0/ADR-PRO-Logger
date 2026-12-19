package com.example.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.R
import com.example.databinding.ActivityAboutBinding
import com.example.utils.UpdateChecker
import com.example.utils.UpdateFlow
import dev.oneuiproject.oneui.layout.AppInfoLayout
import dev.oneuiproject.oneui.layout.AppInfoLayout.Status
import dev.oneuiproject.oneui.widget.SemToast
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class AboutActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAboutBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAboutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.appInfoLayout.apply {
            addOptionalText(getString(R.string.about_app_desc))
            setMainButtonClickListener {
                when (updateStatus) {
                    Status.UpdateAvailable, Status.UpdateDownloaded -> UpdateFlow.start(this@AboutActivity)
                    is Status.Failed, Status.NoConnection, Status.UnstableConnection -> UpdateChecker.manualCheck(this@AboutActivity)
                    else -> UpdateChecker.manualCheck(this@AboutActivity)
                }
            }
        }

        binding.btnAboutGithub.setOnClickListener {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(UpdateChecker.PAGE)))
            } catch (_: Exception) {
                SemToast.makeText(this, UpdateChecker.PAGE, Toast.LENGTH_SHORT).show()
            }
        }

        observeUpdateState()

        if (UpdateChecker.state is UpdateChecker.State.Idle) {
            UpdateChecker.manualCheck(this)
        }
    }

    private fun observeUpdateState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(UpdateChecker.stateFlow, UpdateFlow.stateFlow) { checker, flow ->
                    checker to flow
                }.collect { (checker, flow) ->
                    val status: AppInfoLayout.Status = when {
                        // AppInfoLayout draws the update button and the progress state itself;
                        // the screen must not carry a second update control.
                        flow is UpdateFlow.State.Downloading -> Status.Loading
                        flow is UpdateFlow.State.Ready -> Status.UpdateDownloaded
                        flow is UpdateFlow.State.Failed -> Status.Failed(getString(R.string.update_failed))
                        checker is UpdateChecker.State.Checking -> Status.Loading
                        checker is UpdateChecker.State.Available -> Status.UpdateAvailable
                        checker is UpdateChecker.State.UpToDate -> Status.NoUpdate
                        checker is UpdateChecker.State.Failed -> Status.Failed(getString(R.string.update_failed))
                        else -> Status.Unset
                    }
                    binding.appInfoLayout.updateStatus = status
                }
            }
        }
    }
}
