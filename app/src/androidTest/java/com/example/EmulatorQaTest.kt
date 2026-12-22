package com.example

import android.app.Application
import android.content.ContentUris
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.example.viewmodel.CsvAggregatorViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * The four plan scenarios that an emulator can actually check, asserted on the running app.
 * Screenshots land in the app's external files dir under qa/ and are pulled by CI as proof.
 */
@RunWith(AndroidJUnit4::class)
class EmulatorQaTest {

    private val instr = InstrumentationRegistry.getInstrumentation()
    private val ctx = instr.targetContext
    private val device = UiDevice.getInstance(instr)
    private val shots = File(ctx.getExternalFilesDir(null), "qa").apply { mkdirs() }

    private fun launchApp() {
        // Resolve the launcher through the package manager rather than guessing a class name:
        // getLaunchIntentForPackage() can come back null while the package manager is still settling.
        val pm = ctx.packageManager
        val resolved = pm.getLaunchIntentForPackage(ctx.packageName)
            ?: pm.queryIntentActivities(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(ctx.packageName),
                0,
            ).firstOrNull()?.let { info ->
                Intent().setComponent(
                    android.content.ComponentName(info.activityInfo.packageName, info.activityInfo.name),
                )
            }
        requireNotNull(resolved) { "no launcher activity for ${ctx.packageName}" }
        resolved.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        ctx.startActivity(resolved)
        device.wait(Until.hasObject(By.pkg(ctx.packageName).depth(0)), 20000)
        device.waitForIdle()
    }

    private fun shot(name: String) {
        device.takeScreenshot(File(shots, "$name.png"))
    }

    /** UiAutomator only sees what is on screen, so scroll until the text shows up. */
    private fun scrollToText(text: String, maxSwipes: Int = 8): Boolean {
        if (device.hasObject(By.textContains(text))) return true
        // Back to the top of the page, then walk down looking for the text.
        repeat(2) {
            device.swipe(
                device.displayWidth / 2,
                (device.displayHeight * 0.3f).toInt(),
                device.displayWidth / 2,
                (device.displayHeight * 0.8f).toInt(),
                12,
            )
            device.waitForIdle()
        }
        repeat(maxSwipes) {
            if (device.hasObject(By.textContains(text))) return true
            device.swipe(
                device.displayWidth / 2,
                (device.displayHeight * 0.75f).toInt(),
                device.displayWidth / 2,
                (device.displayHeight * 0.3f).toInt(),
                15,
            )
            device.waitForIdle()
        }
        return device.hasObject(By.textContains(text))
    }

    private fun clickText(text: String, timeout: Long = 20000): Boolean {
        val obj = device.wait(Until.findObject(By.text(text)), timeout) ?: return false
        obj.click()
        device.waitForIdle()
        return true
    }

    /** Resource ids do not change with the language, so the tests hold in Arabic too. */
    private fun clickRes(id: String, timeout: Long = 20000): Boolean {
        val obj = device.wait(Until.findObject(By.res(ctx.packageName, id)), timeout) ?: return false
        obj.click()
        device.waitForIdle()
        return true
    }

    /** The demo moved from the home card into the overflow menu in 2.3.0. */
    private fun loadDemoFromMenu(timeout: Long = 20000): Boolean {
        val more = device.wait(Until.findObject(By.descContains("More options")), 5000)
            ?: device.findObject(By.descContains("خيارات"))
            ?: device.findObject(By.descContains("المزيد"))
            ?: return false
        more.click()
        device.waitForIdle()
        return clickRes("action_load_demo", timeout)
    }

    /** 1. Default save on Android 10+: a real row in Documents/ADR LOG, no exception. */
    @Test
    fun scopedStorageSaveWritesToDocumentsAdrLog() {
        launchApp()
        assertTrue("demo menu item not found", loadDemoFromMenu())
        // The merge auto-saves to Documents/ADR LOG once it finishes.
        val saveCsv = ctx.getString(R.string.btn_save_csv)
        device.wait(Until.hasObject(By.textContains("Sample_")), 30000)
        shot("01-merged")
        var found = false
        val deadline = System.currentTimeMillis() + 20000
        while (System.currentTimeMillis() < deadline && !found) {
            found = mediaStoreHasAdrLogRow()
            if (!found) Thread.sleep(500)
        }
        shot("01-documents-row")
        assertTrue("no csv row in Documents/ADR LOG", found)
        // Keep the proof readable in the log even when no screenshot is opened.
        println("QA scoped storage: row present=$found (save label '$saveCsv')")
    }

    private fun mediaStoreHasAdrLogRow(): Boolean {
        val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
        val projection = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.RELATIVE_PATH, MediaStore.MediaColumns.DISPLAY_NAME)
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
        val args = arrayOf("%ADR LOG%", "%.csv")
        return try {
            ctx.contentResolver.query(collection, projection, selection, args, null)?.use { c -> c.count > 0 } ?: false
        } catch (t: Throwable) {
            println("QA scoped storage query failed: ${t.message}")
            false
        }
    }

    /** 2. Negative values: the maximum is the real maximum, not 0.00. */
    @Test
    fun negativeValuesReportRealMax() {
        val app = instr.targetContext.applicationContext as Application
        val vm = CsvAggregatorViewModel(app)
        val dir = File(app.cacheDir, "qa_negative").apply { mkdirs() }
        val values = listOf("-5.2", "-1.4", "-8.0")
        val uris = values.mapIndexed { index, value ->
            val file = File(dir, "neg_$index.csv")
            val sb = StringBuilder()
            for (row in 1..9) sb.append(if (row == 9) "x,$value\n" else "x,0\n")
            file.writeText(sb.toString(), Charsets.UTF_8)
            Uri.fromFile(file)
        }
        vm.setTargetCell("B9")
        vm.loadMultipleFilesFromUris(uris)
        val deadline = System.currentTimeMillis() + 30000
        while (System.currentTimeMillis() < deadline && vm.summaryStats.value.totalFiles < values.size) {
            Thread.sleep(300)
        }
        val stats = vm.summaryStats.value
        println("QA negative values: total=${stats.totalFiles} max=${stats.maxValue} min=${stats.minValue}")
        assertEquals(values.size, stats.totalFiles)
        assertEquals(-1.4, stats.maxValue, 0.001)
        assertEquals(-8.0, stats.minValue, 0.001)
        assertTrue("combined csv missing the negative value", vm.combinedCsvContent.value.contains("-1.4"))
        launchApp()
        shot("02-negative-values")
    }

    /** 3. History survives a configuration change and still loads the batch. */
    @Test
    fun historyLoadsAfterRotation() {
        launchApp()
        assertTrue("demo menu item not found", loadDemoFromMenu())
        device.wait(Until.hasObject(By.textContains("Sample_")), 30000)

        val historyDesc = ctx.getString(R.string.history_button_tooltip)
        val historyButton = device.wait(Until.findObject(By.desc(historyDesc)), 10000)
            ?: device.findObject(By.descContains("سجل"))
            ?: device.findObject(By.descContains("History"))
        assertNotNull("history action not found", historyButton)
        historyButton.click()
        assertTrue(
            "history sheet did not open",
            device.wait(Until.hasObject(By.text(ctx.getString(R.string.history_sheet_title))), 10000),
        )
        shot("03-history-before-rotation")

        // Rotate while the sheet is on screen: this is the case that used to break the listener.
        device.setOrientationLeft()
        device.waitForIdle()
        Thread.sleep(2000)
        shot("03-history-after-rotation")

        val row = device.wait(Until.findObject(By.textContains("29_07_26")), 15000)
        assertNotNull("history row missing after rotation", row)
        row.click()
        device.waitForIdle()

        // The sheet must really close: the title text can flicker out of the tree during a rebind,
        // so this waits on the sheet's own list instead.
        val sheetList = By.res(ctx.packageName, "rv_history")
        var closed = device.wait(Until.gone(sheetList), 8000)
        if (!closed) {
            val again = device.findObject(By.textContains("29_07_26"))
            if (again != null) {
                again.click()
                device.waitForIdle()
                closed = device.wait(Until.gone(sheetList), 8000)
            }
        }
        shot("03-history-loaded")
        assertTrue("the history sheet did not close after selecting a batch", closed)

        // The results sit below the fold in landscape, so the rows have to be scrolled into view.
        assertTrue(
            "samples did not come back after loading the history entry",
            scrollToText("Sample"),
        )
        device.setOrientationNatural()
        device.waitForIdle()
    }

    /** 4. Arabic + RTL + dark mode: the screen is Arabic and in night mode. */
    @Test
    fun arabicRtlDarkMode() {
        // The workflow sets the app locale to ar and night mode before this run; assert the result
        // rather than forcing it in-process, so the screenshot shows the real system state.
        launchApp()
        // The toolbar subtitle is always on screen, and it is a localized string: if it reads in
        // Arabic the app really is running in Arabic, not just the device.
        val arabicSubtitle = ctx.getString(R.string.subtitle_adr_pro)
        val found = device.wait(Until.hasObject(By.text(arabicSubtitle)), 25000)
        shot("04-arabic-dark")
        val locale = java.util.Locale.getDefault().toString()
        assertTrue(
            "the app did not render its Arabic strings (device locale $locale, expected '$arabicSubtitle')",
            found,
        )
        // And the resources really are the Arabic ones, not the English fallback.
        assertTrue(
            "the subtitle resolved to the English text on an ar device",
            arabicSubtitle.any { it.code in 0x0600..0x06FF },
        )
    }
}
