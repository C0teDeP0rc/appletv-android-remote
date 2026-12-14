package app.atvremote

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import java.util.Locale

/** The latest App Store release of an app installed on the Apple TV. */
data class StoreRelease(
    val bundleId: String,
    val name: String,
    val trackId: Long,
    val version: String,
    val releasedAtMs: Long,
    val notes: String,
)

data class AppUpdate(val release: StoreRelease, val pending: Boolean)

/**
 * Which store releases the user has not dealt with yet. The Apple TV doesn't say which version of
 * an app is installed, so this compares the App Store's latest version with the one the user last
 * marked as done (or the one first seen, as a baseline). An app never seen before counts as having
 * an update only if its latest version came out recently.
 */
object UpdateRules {
    const val RECENT_MS = 14L * 24 * 3600_000

    fun isPending(seenVersion: String?, release: StoreRelease, nowMs: Long): Boolean =
        if (seenVersion != null) seenVersion != release.version
        else nowMs - release.releasedAtMs < RECENT_MS

    /** Apps that only update with tvOS itself, or that aren't in the App Store. */
    fun isStoreApp(bundleId: String) = !bundleId.startsWith("com.apple.")
}

/**
 * Looks up the latest App Store version of the Apple TV's apps with the public iTunes lookup API
 * and remembers, on the phone, which versions the user has already handled.
 */
class AppUpdates(context: Context) {
    private val prefs = context.getSharedPreferences("app-updates", Context.MODE_PRIVATE)
    private val cache = HashMap<String, Pair<Long, StoreRelease?>>()

    /** Number of installed apps that the App Store lookup did not find in the last check. */
    @Volatile var notFound = 0
        private set

    suspend fun check(apps: List<Pair<String, String>>, force: Boolean = false): List<AppUpdate> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val limit = Semaphore(4)
        val releases = coroutineScope {
            apps.filter { UpdateRules.isStoreApp(it.first) }.map { (bundle, name) ->
                async { limit.withPermit { bundle to release(bundle, name, now, force) } }
            }.awaitAll()
        }
        notFound = releases.count { it.second == null }
        val edit = prefs.edit()
        val result = releases.mapNotNull { (bundle, r) ->
            r ?: return@mapNotNull null
            val seen = prefs.getString(seenKey(bundle), null)
            val pending = UpdateRules.isPending(seen, r, now)
            // Older releases of apps seen for the first time become the baseline for the next check.
            if (seen == null && !pending) edit.putString(seenKey(bundle), r.version)
            AppUpdate(r, pending)
        }
        edit.apply()
        result.sortedWith(compareByDescending<AppUpdate> { it.pending }.thenByDescending { it.release.releasedAtMs })
    }

    fun markDone(release: StoreRelease) { prefs.edit().putString(seenKey(release.bundleId), release.version).apply() }

    fun markAllDone(releases: List<StoreRelease>) {
        val edit = prefs.edit()
        releases.forEach { edit.putString(seenKey(it.bundleId), it.version) }
        edit.apply()
    }

    private fun seenKey(bundle: String) = "seen.$bundle"

    private fun release(bundle: String, name: String, now: Long, force: Boolean): StoreRelease? {
        synchronized(cache) { cache[bundle] }?.let { (at, r) -> if (!force && now - at < CACHE_MS) return r }
        val r = runCatching { lookup(bundle, name) }.getOrElse { return null } // offline: not cached, try again later
        synchronized(cache) { cache[bundle] = now to r }
        return r
    }

    private fun lookup(bundle: String, name: String): StoreRelease? {
        val country = Locale.getDefault().country.takeIf { it.length == 2 } ?: "US"
        val json = JSONObject(String(get("https://itunes.apple.com/lookup?bundleId=${enc(bundle)}&country=${country.lowercase()}")))
        val hit = json.optJSONArray("results")?.takeIf { it.length() > 0 }?.getJSONObject(0) ?: return null
        val version = hit.optString("version").ifEmpty { return null }
        val released = runCatching { Instant.parse(hit.optString("currentVersionReleaseDate")).toEpochMilli() }.getOrDefault(0L)
        return StoreRelease(
            bundleId = bundle,
            name = name,
            trackId = hit.optLong("trackId"),
            version = version,
            releasedAtMs = released,
            notes = hit.optString("releaseNotes").trim(),
        )
    }

    private fun get(url: String): ByteArray {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 5000; c.readTimeout = 8000
        try {
            if (c.responseCode != 200) throw java.io.IOException("HTTP ${c.responseCode}")
            return c.inputStream.use { it.readBytes() }
        } finally { c.disconnect() }
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    companion object {
        private const val CACHE_MS = 6L * 3600_000

        /**
         * Links that may open an app's page in the Apple TV's App Store, tried in order. tvOS has no
         * handler for plain https App Store links; which of these it accepts is not documented.
         */
        fun storeUrls(trackId: Long) = listOf(
            "com.apple.TVAppStore://itunes.apple.com/app/id$trackId",
            "itms-apps://itunes.apple.com/app/id$trackId",
            "https://apps.apple.com/app/id$trackId",
        )
    }
}
