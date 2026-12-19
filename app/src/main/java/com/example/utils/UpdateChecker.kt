package com.example.utils

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Looks for a newer ADR PRO release on GitHub. It is built to cost almost nothing:
 *  - nothing runs in the background: no worker, no alarm, no service. A check happens when the app
 *    opens, at most once a day, or when the user taps the button;
 *  - one small HTTPS request with an ETag, so "nothing new" is an empty 304 reply;
 *  - short timeouts, one thread, and it ends right after.
 * Only the version number is compared; nothing about the user or the device is sent.
 */
object UpdateChecker {
    private const val PREFS = "update_prefs"
    private const val K_AUTO = "auto_check"
    private const val K_DAY = "last_check_day"
    private const val K_ETAG = "etag"
    private const val K_LATEST = "latest_version"
    private const val K_URL = "latest_url"
    private const val K_SIZE = "latest_size"
    private const val K_SHA = "latest_sha256"
    private const val API = "https://api.github.com/repos/Star-Dust-0/ADR-PRO-Logger/releases/latest"
    const val PAGE = "https://github.com/Star-Dust-0/ADR-PRO-Logger/releases/latest"

    /** Release assets are named ADR-PRO-v1.0.2.apk (the tag carries the leading "v"). */
    private val ASSET = Regex("^ADR-PRO-v?([0-9]+(?:\\.[0-9]+)*)\\.apk$")

    /** A GitHub asset digest is sha256:<64 lowercase hex>. */
    private val SHA256 = Regex("^[0-9a-f]{64}$")

    /** One scope for the single check at a time; nothing outlives the app process. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    sealed class State {
        object Idle : State()
        object Checking : State()
        object UpToDate : State()
        object Failed : State()
        class Available(val version: String) : State()
    }

    private val _state = MutableStateFlow<State>(State.Idle)
    val stateFlow: StateFlow<State> = _state.asStateFlow()
    var state: State
        get() = _state.value
        private set(value) { _state.value = value }

    private val _auto = MutableStateFlow(true)
    val autoFlow: StateFlow<Boolean> = _auto.asStateFlow()
    var auto: Boolean
        get() = _auto.value
        private set(value) { _auto.value = value }

    /** The newest APK: where to fetch it and what it must look like (size, sha256). */
    class Asset(val version: String, val url: String, val size: Long, val sha256: String?)

    var asset: Asset? = null
        private set

    @Volatile private var inFlight = false

    private fun sp(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun init(c: Context) {
        val p = sp(c)
        auto = p.getBoolean(K_AUTO, true)
        val known = p.getString(K_LATEST, null)
        // With the automatic check off, an old finding is not shown again on its own.
        if (auto && known != null && newer(known, currentVersion(c))) {
            val cached = storedAsset(p, known)
            if (cached != null) {
                asset = cached
                state = State.Available(known)
            } else {
                asset = null
                state = State.Idle
                // Force a fresh response; a stale ETag could otherwise keep returning 304 forever.
                p.edit().remove(K_ETAG).apply()
            }
        }
        UpdateFlow.init(c)
    }

    private fun storedAsset(p: android.content.SharedPreferences, version: String): Asset? {
        val url = p.getString(K_URL, null) ?: return null
        val size = p.getLong(K_SIZE, 0L)
        val sha = p.getString(K_SHA, null)?.lowercase(Locale.ROOT) ?: return null
        if (!safeUrl(url) || size <= 0L || !SHA256.matches(sha)) return null
        return Asset(version, url, size, sha)
    }

    fun setAuto(c: Context, on: Boolean) {
        sp(c).edit().putBoolean(K_AUTO, on).apply()
        auto = on
        if (!on && state is State.Available) state = State.Idle
    }

    fun currentVersion(c: Context): String = try {
        c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: "0"
    } catch (_: Throwable) { "0" }

    private fun today() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    /** Called when the app opens. Does nothing unless switched on and not yet checked today. */
    fun autoCheck(c: Context) {
        if (!auto) return
        if (sp(c).getString(K_DAY, "") == today()) return
        run(c)
    }

    /** The button: always checks, whatever the day. */
    fun manualCheck(c: Context) = run(c)

    private fun run(c: Context) {
        if (inFlight) return
        inFlight = true
        state = State.Checking
        val app = c.applicationContext
        scope.launch {
            var next: State = State.Failed
            var conn: HttpURLConnection? = null
            try {
                val p = sp(app)
                val opened = URL(API).openConnection() as HttpURLConnection
                conn = opened
                opened.connectTimeout = 8000
                opened.readTimeout = 8000
                conn.setRequestProperty("Accept", "application/vnd.github+json")
                conn.setRequestProperty("User-Agent", "ADR-PRO")
                p.getString(K_ETAG, null)?.let { opened.setRequestProperty("If-None-Match", it) }
                val code = opened.responseCode
                if (code == 304) {
                    val known = p.getString(K_LATEST, null)
                    next = if (known != null && newer(known, currentVersion(app))) State.Available(known) else State.UpToDate
                    if (next is State.Available) {
                        asset = storedAsset(p, known!!)
                        if (asset == null) {
                            next = State.Failed
                            p.edit().remove(K_ETAG).apply()
                        }
                    }
                } else if (code == 200) {
                    val body = opened.inputStream.bufferedReader().use { it.readText() }
                    val found = releaseAsset(JSONObject(body))
                    if (found != null) {
                        val latest = found.version
                        p.edit().putString(K_LATEST, latest).putString(K_ETAG, opened.getHeaderField("ETag"))
                            .putString(K_URL, found.url).putLong(K_SIZE, found.size).putString(K_SHA, found.sha256).apply()
                        asset = found
                        next = if (newer(latest, currentVersion(app))) State.Available(latest) else State.UpToDate
                    }
                }
                // The day counts only when GitHub answered, so a failed try is retried at the next open.
                if (next !is State.Failed) p.edit().putString(K_DAY, today()).apply()
            } catch (t: Throwable) {
                android.util.Log.w("UpdateChecker", "check failed", t)
            } finally {
                // A socket must never survive an exception.
                try {
                    conn?.disconnect()
                } catch (_: Throwable) {
                }
            }
            state = next
            inFlight = false
        }
    }

    /** The APK with its direct download link, size and sha256 (GitHub lists it as "sha256:<hex>"). */
    internal fun releaseAsset(release: JSONObject): Asset? {
        val assets = release.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val a = assets.getJSONObject(i)
            val m = ASSET.find(a.optString("name")) ?: continue
            val url = a.optString("browser_download_url")
            if (!safeUrl(url)) continue
            // Never install an update that cannot be verified against GitHub's release digest.
            val sha = a.optString("digest").removePrefix("sha256:").lowercase(Locale.ROOT)
                .takeIf { SHA256.matches(it) } ?: continue
            val size = a.optLong("size", 0L)
            if (size <= 0L) continue
            return Asset(m.groupValues[1], url, size, sha)
        }
        return null
    }

    /** Only GitHub's own https hosts are ever downloaded from. */
    internal fun safeUrl(u: String): Boolean = try {
        val x = URL(u)
        x.protocol == "https" && (x.port == -1 || x.port == 443) &&
            (x.host == "github.com" || x.host.endsWith(".githubusercontent.com") || x.host.endsWith(".github.com"))
    } catch (_: Throwable) { false }

    internal fun newer(candidate: String, current: String): Boolean {
        val a = candidate.split('.').map { it.toIntOrNull() ?: 0 }
        val b = current.split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}
