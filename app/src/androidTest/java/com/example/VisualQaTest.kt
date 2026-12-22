package com.example

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.example.viewmodel.CsvAggregatorViewModel
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * The v2.3.0 visual pass on a real emulator: the idle Sync card, the tabs and cards at 360dp, the
 * Excel icon in both places, and the toolbar subtitle. The workflow sets the language and the theme
 * and passes a suffix, so one class covers English/Arabic and light/dark.
 */
@RunWith(AndroidJUnit4::class)
class VisualQaTest {

    private val instr = InstrumentationRegistry.getInstrumentation()
    private val ctx = instr.targetContext
    private val device = UiDevice.getInstance(instr)
    private val suffix = InstrumentationRegistry.getArguments().getString("shotSuffix") ?: "run"
    private val shots = File(ctx.getExternalFilesDir(null), "qa").apply { mkdirs() }

    private fun res(id: String) = By.res(ctx.packageName, id)

    private fun shot(name: String) = device.takeScreenshot(File(shots, "$suffix-$name.png"))

    /**
     * The idle card is what a saved TESTS folder looks like before the first Sync. Staging the two
     * preference keys is the only way to reach that state without a USB drive plugged into the runner.
     */
    @Before
    fun stageASavedTestsFolder() {
        ctx.getSharedPreferences(CsvAggregatorViewModel.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(
                CsvAggregatorViewModel.KEY_PRO_ROOT_URI,
                "content://com.android.externalstorage.documents/tree/primary%3ATESTS",
            )
            .putString(CsvAggregatorViewModel.KEY_PRO_ROOT_NAME, "TESTS")
            // A previous run leaves the app on the LEGACY tab; every combo must start the same way.
            .putString(CsvAggregatorViewModel.KEY_LOGGER_MODE, "PRO")
            .apply()
    }

    private fun launchApp() {
        val pm = ctx.packageManager
        val resolved = pm.getLaunchIntentForPackage(ctx.packageName)
            ?: pm.queryIntentActivities(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(ctx.packageName),
                0,
            ).firstOrNull()?.let { info ->
                Intent().setComponent(ComponentName(info.activityInfo.packageName, info.activityInfo.name))
            }
        requireNotNull(resolved) { "no launcher activity for ${ctx.packageName}" }
        resolved.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        ctx.startActivity(resolved)
        device.wait(Until.hasObject(By.pkg(ctx.packageName).depth(0)), 20000)
        device.waitForIdle()
    }

    private fun scrollTo(text: String, maxSwipes: Int = 8): Boolean {
        if (device.hasObject(By.textContains(text))) return true
        repeat(maxSwipes) {
            device.swipe(device.displayWidth / 2, (device.displayHeight * 0.75f).toInt(),
                device.displayWidth / 2, (device.displayHeight * 0.3f).toInt(), 20)
            device.waitForIdle()
            if (device.hasObject(By.textContains(text))) return true
        }
        return false
    }

    private fun scrollToTop(maxSwipes: Int = 8) {
        repeat(maxSwipes) {
            device.swipe(device.displayWidth / 2, (device.displayHeight * 0.3f).toInt(),
                device.displayWidth / 2, (device.displayHeight * 0.8f).toInt(), 10)
        }
        device.waitForIdle()
    }

    /** The overflow entry, found through the action-bar description in either language. */
    private fun clickOverflowItem(label: String): Boolean {
        val more = device.wait(Until.findObject(By.descContains("More options")), 5000)
            ?: device.findObject(By.descContains("خيارات"))
            ?: device.findObject(By.descContains("المزيد"))
            ?: return false
        more.click()
        device.waitForIdle()
        val item = device.wait(Until.findObject(By.text(label)), 8000) ?: return false
        item.click()
        device.waitForIdle()
        return true
    }

    @Test
    fun capturesTheV230Screens() {
        launchApp()

        // 1. Home: toolbar subtitle, the two mode tabs, and the idle card with its Sync button.
        assertTrue("mode tabs are missing", device.wait(Until.hasObject(res("mode_tabs")), 20000))
        assertTrue(
            "the idle card's Sync button is missing",
            device.wait(Until.hasObject(res("btn_sync_memory")), 20000),
        )
        device.waitForIdle()
        shot("01-home-idle")

        // 2. Manual import: the Excel icon must keep its own colours, not a solid tinted square.
        assertTrue("manual import card is not reachable", scrollTo(ctx.getString(R.string.home_row_files)))
        device.waitForIdle()
        shot("02-manual-import")

        // 3. LEGACY rows: every daily CSV row carries the Excel icon.
        scrollToTop()
        val legacyTab = device.wait(Until.findObject(By.text(ctx.getString(R.string.mode_adr_legacy))), 10000)
        assertTrue("the LEGACY tab is missing", legacyTab != null)
        legacyTab.click()
        device.waitForIdle()
        assertTrue(
            "the demo entry is not in the overflow menu",
            clickOverflowItem(ctx.getString(R.string.menu_try_demo)),
        )
        assertTrue("no legacy CSV rows appeared", device.wait(Until.hasObject(By.textContains(".CSV")), 30000))
        device.waitForIdle()
        shot("03-legacy-rows")
    }
}
