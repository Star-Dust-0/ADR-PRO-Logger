package com.example.utils

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.provider.DocumentsContract
import com.example.viewmodel.CsvAggregatorViewModel

/**
 * The one place that answers "is this tree on the machine's USB drive?".
 *
 * Both the main screen and Settings must refuse to use the machine's volume as a save location:
 * the drive belongs to the machine, the app only ever reads it.
 */
object StoragePrefs {

    fun volumeIdOf(treeUri: Uri): String? = try {
        DocumentsContract.getTreeDocumentId(treeUri).substringBefore(':').ifEmpty { null }
    } catch (_: Throwable) {
        null
    }

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(CsvAggregatorViewModel.PREFS_NAME, Context.MODE_PRIVATE)

    /** True when [uri] sits on the same volume as the configured ADR LOGER PRO or legacy TESTS folder. */
    fun isSameVolumeAsMachine(context: Context, uri: Uri): Boolean {
        val target = volumeIdOf(uri) ?: return false
        val p = prefs(context)
        val machines = listOfNotNull(
            p.getString(CsvAggregatorViewModel.KEY_PRO_ROOT_URI, null),
            p.getString(CsvAggregatorViewModel.KEY_LEGACY_ROOT_URI, null),
        )
        return machines.any { volumeIdOf(Uri.parse(it)) == target }
    }
}
