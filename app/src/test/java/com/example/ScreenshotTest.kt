package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.data.model.CsvSampleItem
import com.example.data.model.ExtractionStatus
import com.example.data.model.OutputFormat
import com.example.ui.screens.HomeActions
import com.example.ui.screens.HomeContent
import com.example.ui.screens.HomeState
import com.example.ui.screens.SettingsActions
import com.example.ui.screens.SettingsContent
import com.example.ui.screens.SettingsState
import com.example.ui.screens.UpdateUi
import com.example.ui.screens.UpdatesCard
import com.example.data.model.MachineStatus
import com.example.ui.components.MachineWaitingCard
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the real screens to PNG files so a build can be reviewed without a phone.
 * Run: gradle recordRoborazziDebug -Proborazzi.test.record=true
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel7)
class ScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun sampleItems(): List<CsvSampleItem> = (1..6).map { i ->
        CsvSampleItem(
            id = "id$i",
            fileName = "SAMPLE_0$i.csv",
            uriString = "content://sample/$i",
            extractedValue = (1200 + i * 37).toString(),
            numericValue = (1200 + i * 37).toDouble(),
            targetCell = "B9",
        )
    }

    private fun homeState(dark: Boolean) = HomeState(
        folderName = "29_07_26",
        targetCell = "B9",
        sampleCount = 6,
        successCount = 6,
        items = sampleItems(),
        hasContent = true,
        outputFormat = OutputFormat.SINGLE_COLUMN_ONLY,
        machineName = "TEST",
        average = 1329.5,
        max = 1422.0,
        min = 1237.0,
    )

    private fun settingsState(dark: Boolean) = SettingsState(
        targetCell = "B9",
        saveLocationName = "ADR LOG",
        machineName = "TEST",
        detailedFormat = false,
        version = "1.0.1",
        update = UpdateUi(current = "1.0.1", auto = true, upToDate = true),
    )

    private fun shot(name: String, dark: Boolean, content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent {
            MyApplicationTheme(darkTheme = dark) {
                Surface(modifier = Modifier.fillMaxSize(), color = androidx.compose.material3.MaterialTheme.colorScheme.background) {
                    content()
                }
            }
        }
        compose.onRoot().captureRoboImage("build/screenshots/$name.png")
    }

    @Test
    fun homeLight() = shot("home_light", dark = false) { HomeContent(homeState(false), HomeActions()) }

    @Test
    fun homeDark() = shot("home_dark", dark = true) { HomeContent(homeState(true), HomeActions()) }

    @Test
    fun settingsLight() = shot("settings_light", dark = false) { SettingsContent(settingsState(false), SettingsActions()) }

    @Test
    fun settingsDark() = shot("settings_dark", dark = true) { SettingsContent(settingsState(true), SettingsActions()) }

    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h1900dp-xxhdpi")
    fun homeTall() = shot("home_tall_light", dark = false) { HomeContent(homeState(false), HomeActions()) }

    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h1500dp-xxhdpi")
    fun settingsTall() = shot("settings_tall_light", dark = false) { SettingsContent(settingsState(false), SettingsActions()) }

    @Test
    fun updatesAvailable() = shot("updates_available_light", dark = false) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            UpdatesCard(
                UpdateUi(current = "1.0.1", auto = true, available = "1.0.2", sizeBytes = 8_600_000L),
                onAutoChange = {}, onCheck = {}, onAction = {},
            )
        }
    }

    @Test
    fun updatesDownloading() = shot("updates_downloading_dark", dark = true) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            UpdatesCard(
                UpdateUi(current = "1.0.1", auto = true, available = "1.0.2", downloadPercent = 42),
                onAutoChange = {}, onCheck = {}, onAction = {},
            )
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h1900dp-xxhdpi")
    fun homeArabic() = shot("home_tall_ar", dark = false) { HomeContent(homeState(false), HomeActions()) }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h1900dp-xxhdpi")
    fun settingsArabic() = shot("settings_tall_ar", dark = false) { SettingsContent(settingsState(false), SettingsActions()) }

    @Test
    fun disconnectDialog() = shot("disconnect_dialog_light", dark = false) {
        SettingsContent(settingsState(false).copy(showDisconnect = true), SettingsActions())
    }

    @Test
    fun machineWaiting() = shot("machine_waiting_light", dark = false) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            MachineWaitingCard(MachineStatus.NOT_MOUNTED) {}
        }
    }

    @Test
    fun homeEmpty() = shot("home_empty_light", dark = false) { HomeContent(HomeState(targetCell = "B9"), HomeActions()) }
}
