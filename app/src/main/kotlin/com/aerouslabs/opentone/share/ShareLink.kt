package com.aerouslabs.opentone.share

import android.net.Uri
import com.aerouslabs.opentone.core.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Base64

/**
 * Single centralized place for both share-link hosts:
 * - [primaryWorkerBaseUrl]: optional Cloudflare Worker with per-song OG preview (checked with a 2s
 *   timeout before sharing; empty until you deploy/provide your Worker URL).
 * - [backupGitHubPagesBaseUrl]: live verified GitHub Pages host (`aerouslabs-dev.github.io`).
 */
object ShareLinkConfig {
    const val GITHUB_PAGES_HOST: String = "aerouslabs-dev.github.io"
    const val GITHUB_PAGES_BASE_URL: String = "https://$GITHUB_PAGES_HOST"
    const val COMMUNITY_JSON_URL: String = "$GITHUB_PAGES_BASE_URL/community.json"

    // Leave blank when only GitHub Pages is active; plug in your Worker origin (no trailing slash)
    // to enable primary Worker health-check with automatic fallback to GitHub Pages.
    @Volatile
    var primaryWorkerBaseUrl: String = ""

    const val WORKER_TIMEOUT_MS: Int = 2_000
    const val HEALTH_CACHE_TTL_MS: Long = 5 * 60 * 1_000L // 5 minutes
    const val MAX_SHARED_ALBUM_SONGS: Int = 25
}

data class SharedSongLink(
    val songId: String,
    val startSeconds: Long? = null,
)

data class SharedAlbumLink(
    val title: String,
    val songIds: List<String>,
)

sealed class IncomingLink {
    data class Song(val link: SharedSongLink) : IncomingLink()
    data class Album(val album: SharedAlbumLink) : IncomingLink()
}

/** Injectable probe result so unit tests can simulate Worker healthy, timeout, 500, or error 1027. */
fun interface WorkerHealthProbe {
    suspend fun isHealthy(workerBaseUrl: String): Boolean
}

object ShareLink {
    const val HOST: String = ShareLinkConfig.GITHUB_PAGES_HOST
    const val PATH_PREFIX: String = "/s"
    const val CUSTOM_SCHEME: String = "opentone"

    @Volatile
    private var cachedWorkerHealthy: Boolean? = null

    @Volatile
    private var cachedAtMs: Long = 0L

    private val defaultProbe = WorkerHealthProbe { workerBaseUrl ->
        withContext(Dispatchers.IO) {
            runCatching {
                val url = URL("$workerBaseUrl/s?health=1")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = ShareLinkConfig.WORKER_TIMEOUT_MS
                    readTimeout = ShareLinkConfig.WORKER_TIMEOUT_MS
                    instanceFollowRedirects = false
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) return@runCatching false
                    val body = conn.inputStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    // Cloudflare Workers daily-limit error code 1027 fallback guard
                    !body.contains("error code: 1027", ignoreCase = true) && !body.contains("\"1027\"")
                } finally {
                    conn.disconnect()
                }
            }.getOrDefault(false)
        }
    }

    /** Clears the cached Worker health result (used by tests or manual retry). */
    fun resetHealthCache() {
        cachedWorkerHealthy = null
        cachedAtMs = 0L
    }

    /**
     * Resolves the active base URL with a cached 2-second check on the primary Cloudflare Worker,
     * falling back transparently to GitHub Pages whenever the Worker is unset, slow, offline, or
     * returns an error such as Cloudflare `1027` (daily limit).
     */
    suspend fun resolveActiveBaseUrl(
        probe: WorkerHealthProbe = defaultProbe,
        nowMs: Long = System.currentTimeMillis(),
    ): String {
        val worker = ShareLinkConfig.primaryWorkerBaseUrl.trim().trimEnd('/')
        if (worker.isEmpty()) return ShareLinkConfig.GITHUB_PAGES_BASE_URL

        val cached = cachedWorkerHealthy
        if (cached != null && (nowMs - cachedAtMs) in 0L until ShareLinkConfig.HEALTH_CACHE_TTL_MS) {
            return if (cached) worker else ShareLinkConfig.GITHUB_PAGES_BASE_URL
        }

        val ok = runCatching { probe.isHealthy(worker) }.getOrDefault(false)
        cachedWorkerHealthy = ok
        cachedAtMs = nowMs
        return if (ok) worker else ShareLinkConfig.GITHUB_PAGES_BASE_URL
    }

    /**
     * Builds a shareable HTTPS App Link for an online song:
     * `<baseUrl>/s?v=<songId>` (+ optional `&t=<seconds>`).
     *
     * Returns null for local device files (`source == "local"`).
     */
    fun buildUrl(
        track: Track,
        startSeconds: Long? = null,
        baseUrl: String = ShareLinkConfig.GITHUB_PAGES_BASE_URL,
    ): String? {
        if (track.id.source == "local") return null
        val stableId = track.id.value.trim()
        if (stableId.isEmpty()) return null
        return buildUrlFromId(stableId, startSeconds, baseUrl)
    }

    /** Pure-Kotlin builder useful for unit tests and non-Track callers. */
    fun buildUrlFromId(
        songId: String,
        startSeconds: Long? = null,
        baseUrl: String = ShareLinkConfig.GITHUB_PAGES_BASE_URL,
    ): String? {
        val clean = songId.trim()
        if (clean.isEmpty()) return null
        val origin = baseUrl.trim().trimEnd('/').ifEmpty { ShareLinkConfig.GITHUB_PAGES_BASE_URL }
        val encodedId = URLEncoder.encode(clean, StandardCharsets.UTF_8.name())
        val base = "$origin$PATH_PREFIX/?v=$encodedId"
        return if (startSeconds != null && startSeconds > 0L) {
            "$base&t=$startSeconds"
        } else {
            base
        }
    }

    /**
     * Builds a compact share link for a user-created album containing the album name and online
     * song IDs only (capped at [ShareLinkConfig.MAX_SHARED_ALBUM_SONGS]). Local covers stay local.
     */
    fun buildAlbumUrl(
        title: String,
        tracks: List<Track>,
        baseUrl: String = ShareLinkConfig.GITHUB_PAGES_BASE_URL,
    ): String? {
        val onlineIds = tracks
            .filter { it.id.source != "local" && it.id.value.isNotBlank() }
            .map { it.id.value.trim() }
            .distinct()
            .take(ShareLinkConfig.MAX_SHARED_ALBUM_SONGS)
        if (onlineIds.isEmpty()) return null
        return buildAlbumUrlFromIds(title, onlineIds, baseUrl)
    }

    fun buildAlbumUrlFromIds(
        title: String,
        songIds: List<String>,
        baseUrl: String = ShareLinkConfig.GITHUB_PAGES_BASE_URL,
    ): String? {
        val cleanIds = songIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(ShareLinkConfig.MAX_SHARED_ALBUM_SONGS)
        if (cleanIds.isEmpty()) return null
        val cleanTitle = title.trim().ifEmpty { "My Album" }.take(60)
        val payload = (listOf(cleanTitle) + cleanIds).joinToString("\n")
        val encoded = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(payload.toByteArray(StandardCharsets.UTF_8))
        val origin = baseUrl.trim().trimEnd('/').ifEmpty { ShareLinkConfig.GITHUB_PAGES_BASE_URL }
        return "$origin$PATH_PREFIX/?album=$encoded"
    }

    /** Parses an incoming Android [Uri] from either configured host or `opentone://s`. */
    fun parse(uri: Uri?): SharedSongLink? = (parseIncoming(uri) as? IncomingLink.Song)?.link

    fun parseIncoming(uri: Uri?): IncomingLink? {
        if (uri == null) return null
        return parseIncomingRaw(
            scheme = uri.scheme,
            host = uri.host,
            path = uri.path,
            songId = uri.getQueryParameter("v"),
            startParam = uri.getQueryParameter("t"),
            albumParam = uri.getQueryParameter("album"),
        )
    }

    /** Pure-JVM parser for unit tests and safe validation. */
    fun parseRaw(
        scheme: String?,
        host: String?,
        path: String?,
        songId: String?,
        startParam: String?,
    ): SharedSongLink? = (parseIncomingRaw(scheme, host, path, songId, startParam, null) as? IncomingLink.Song)?.link

    fun parseIncomingRaw(
        scheme: String?,
        host: String?,
        path: String?,
        songId: String?,
        startParam: String?,
        albumParam: String?,
    ): IncomingLink? {
        val s = scheme?.lowercase() ?: return null
        val h = host?.lowercase() ?: return null
        val p = path.orEmpty()
        val allowedHosts = buildSet {
            add(ShareLinkConfig.GITHUB_PAGES_HOST.lowercase())
            val workerHost = runCatching { URL(ShareLinkConfig.primaryWorkerBaseUrl).host?.lowercase() }.getOrNull()
            if (!workerHost.isNullOrBlank()) add(workerHost)
        }
        val isHttpsLink = s == "https" && h in allowedHosts && (p == PATH_PREFIX || p.startsWith("$PATH_PREFIX/"))
        val isCustomLink = s == CUSTOM_SCHEME && h == "s"
        if (!isHttpsLink && !isCustomLink) return null

        val cleanAlbum = albumParam?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanAlbum != null) {
            val decoded = runCatching {
                val safe = URLDecoder.decode(cleanAlbum, StandardCharsets.UTF_8.name())
                String(Base64.getUrlDecoder().decode(safe), StandardCharsets.UTF_8)
            }.getOrNull() ?: return null
            val lines = decoded.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.size >= 2) {
                val title = lines.first().take(60)
                val ids = lines.drop(1).distinct().take(ShareLinkConfig.MAX_SHARED_ALBUM_SONGS)
                return IncomingLink.Album(SharedAlbumLink(title, ids))
            }
        }

        val cleanId = songId?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val sec = startParam?.trim()?.toLongOrNull()?.takeIf { it >= 0L }
        return IncomingLink.Song(SharedSongLink(songId = cleanId, startSeconds = sec))
    }
}

/**
 * In-memory handoff for incoming shared song & album links from [com.aerouslabs.opentone.MainActivity]
 * to [com.aerouslabs.opentone.ui.OpenToneAppShell], ensuring splash skips cleanly and new users
 * finish onboarding before playback or album import starts.
 */
object ShareLinkBus {
    private val _pending = MutableStateFlow<SharedSongLink?>(null)
    val pending: StateFlow<SharedSongLink?> = _pending.asStateFlow()

    private val _pendingAlbum = MutableStateFlow<SharedAlbumLink?>(null)
    val pendingAlbum: StateFlow<SharedAlbumLink?> = _pendingAlbum.asStateFlow()

    fun offer(link: SharedSongLink) {
        _pending.value = link
    }

    fun offerAlbum(album: SharedAlbumLink) {
        _pendingAlbum.value = album
    }

    fun consume(): SharedSongLink? {
        val current = _pending.value
        _pending.value = null
        return current
    }

    fun consumeAlbum(): SharedAlbumLink? {
        val current = _pendingAlbum.value
        _pendingAlbum.value = null
        return current
    }
}
