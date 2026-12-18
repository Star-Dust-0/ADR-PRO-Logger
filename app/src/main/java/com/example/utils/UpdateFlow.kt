package com.example.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.concurrent.thread

/** The one place that knows how an APK reaches the system installer. */
interface ApkInstaller {
    fun install(context: Context, apk: File)
}

/** Normal Android install: the system's own install screen opens and the user taps "Install". */
object SystemApkInstaller : ApkInstaller {
    override fun install(context: Context, apk: File) {
        val app = context.applicationContext
        // First time only: "Install unknown apps" for ADR PRO. The user switches it on and comes back.
        if (android.os.Build.VERSION.SDK_INT >= 26 && !app.packageManager.canRequestPackageInstalls()) {
            app.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + app.packageName))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            return
        }
        val uri = FileProvider.getUriForFile(app, app.packageName + ".fileprovider", apk)
        val i = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        app.startActivity(i)
    }
}

/**
 * Downloads the newest APK inside the app (no browser, no WebView), checks its size and sha256
 * against what GitHub lists for the release, keeps it in the app cache and hands it to the
 * installer. One download at a time; the settings page reads and drives this same state.
 */
object UpdateFlow {
    sealed class State {
        object Idle : State()
        class Downloading(val percent: Int, val done: Long, val total: Long) : State()
        class Ready(val version: String) : State()
        object Failed : State()
    }

    private val _state = MutableStateFlow<State>(State.Idle)
    val stateFlow: StateFlow<State> = _state.asStateFlow()
    var state: State
        get() = _state.value
        private set(value) { _state.value = value }

    private val _progressScreen = MutableStateFlow(false)
    val progressScreenFlow: StateFlow<Boolean> = _progressScreen.asStateFlow()
    var progressScreen: Boolean
        get() = _progressScreen.value
        set(value) { _progressScreen.value = value }

    var installer: ApkInstaller = SystemApkInstaller

    @Volatile private var cancelled = false
    @Volatile private var running = false

    private fun dir(c: Context) = File(c.applicationContext.cacheDir, "updates").apply { mkdirs() }
    internal fun fileFor(c: Context, version: String) = File(dir(c), "ADR-PRO-v$version.apk")

    /** On app start: drop files for versions that are already installed, and pick up a finished download. */
    fun init(c: Context) {
        try {
            val cur = UpdateChecker.currentVersion(c)
            dir(c).listFiles()?.forEach { f ->
                val v = Regex("^ADR-PRO-v(.+)\\.apk$").find(f.name)?.groupValues?.get(1)
                if (v == null || !UpdateChecker.newer(v, cur)) f.delete()
            }
            val a = UpdateChecker.asset
            if (a != null && fileFor(c, a.version).exists() && state !is State.Downloading) state = State.Ready(a.version)
        } catch (t: Throwable) {
            android.util.Log.w("UpdateFlow", "init failed", t)
        }
    }

    /** The single button: starts the download, or reopens the installer when the file is ready. */
    fun start(c: Context) {
        val app = c.applicationContext
        val a = UpdateChecker.asset
        val s = state
        if (s is State.Ready && a != null) {
            installer.install(app, fileFor(app, a.version))
            return
        }
        if (a == null || running) {
            if (a == null) state = State.Failed
            return
        }
        val digest = a.sha256
        if (a.size <= 0L || digest == null ||
            !Regex("^[0-9a-fA-F]{64}$").matches(digest) || !UpdateChecker.safeUrl(a.url)) {
            state = State.Failed
            return
        }
        running = true
        cancelled = false
        state = State.Downloading(0, 0, a.size)
        progressScreen = true
        thread(name = "update-download", isDaemon = true) {
            val part = File(dir(app), "ADR-PRO-v${a.version}.apk.part")
            val out = fileFor(app, a.version)
            try {
                val conn = URL(a.url).openConnection() as HttpURLConnection
                current = conn
                conn.connectTimeout = 15000
                conn.readTimeout = 15000
                conn.setRequestProperty("User-Agent", "ADR-PRO")
                conn.instanceFollowRedirects = true
                if (conn.responseCode != 200) throw IllegalStateException("http " + conn.responseCode)
                // Release assets must remain on GitHub-controlled HTTPS hosts after redirects.
                val downloadHost = conn.url.host.lowercase(java.util.Locale.ROOT)
                if (conn.url.protocol != "https" ||
                    !(downloadHost == "github.com" || downloadHost.endsWith(".github.com") ||
                      downloadHost.endsWith(".githubusercontent.com"))) {
                    throw SecurityException("Untrusted update download host")
                }
                val total = if (a.size > 0) a.size else conn.contentLengthLong
                val md = MessageDigest.getInstance("SHA-256")
                var done = 0L
                var lastPct = -1
                conn.inputStream.use { ins ->
                    part.outputStream().use { os ->
                        val buf = ByteArray(32 * 1024)
                        while (true) {
                            if (cancelled) throw InterruptedException("cancelled")
                            val n = ins.read(buf)
                            if (n < 0) break
                            os.write(buf, 0, n)
                            md.update(buf, 0, n)
                            done += n
                            val pct = if (total > 0) ((done * 100) / total).toInt().coerceIn(0, 100) else 0
                            if (pct != lastPct) {
                                lastPct = pct
                                state = State.Downloading(pct, done, total)
                            }
                        }
                    }
                }
                conn.disconnect()
                if (a.size > 0 && done != a.size) throw IllegalStateException("size $done != ${a.size}")
                val sha = md.digest().joinToString("") { "%02x".format(it) }
                if (a.sha256 != null && sha != a.sha256) throw IllegalStateException("sha256 mismatch")
                if (out.exists()) out.delete()
                if (!part.renameTo(out)) throw IllegalStateException("could not store the file")
                state = State.Ready(a.version)
                progressScreen = false
                installer.install(app, out)
            } catch (e: InterruptedException) {
                part.delete()
                state = State.Idle
                progressScreen = false
            } catch (t: Throwable) {
                part.delete()
                progressScreen = false
                if (cancelled) state = State.Idle
                else {
                    android.util.Log.w("UpdateFlow", "download failed", t)
                    state = State.Failed
                }
            } finally {
                current = null
                running = false
            }
        }
    }

    @Volatile private var current: HttpURLConnection? = null

    /** Stops the download at once, even while it waits on a slow connection. */
    fun cancel() {
        cancelled = true
        state = State.Idle
        val k = current
        if (k != null) thread(name = "update-cancel", isDaemon = true) { try { k.disconnect() } catch (_: Throwable) {} }
    }
}
