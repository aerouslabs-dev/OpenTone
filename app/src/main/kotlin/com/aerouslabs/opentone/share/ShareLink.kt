package com.aerouslabs.opentone.share

import android.net.Uri
import com.aerouslabs.opentone.core.model.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class SharedSongLink(
    val songId: String,
    val startSeconds: Long? = null,
)

object ShareLink {
    /** Connected GitHub Pages host for verified OpenTone App Links. */
    const val HOST: String = "aerouslabs-dev.github.io"
    const val PATH_PREFIX: String = "/s"
    const val CUSTOM_SCHEME: String = "opentone"

    /**
     * Builds a shareable HTTPS App Link for an online song:
     * `https://aerouslabs-dev.github.io/s/?v=<songId>` (+ optional `&t=<seconds>`).
     *
     * Returns null for local device files (`source == "local"`).
     */
    fun buildUrl(
        track: Track,
        startSeconds: Long? = null,
    ): String? {
        if (track.id.source == "local") return null
        val stableId = track.id.value.trim()
        if (stableId.isEmpty()) return null
        return buildUrlFromId(stableId, startSeconds)
    }

    /** Pure-Kotlin builder useful for unit tests and non-Track callers. */
    fun buildUrlFromId(
        songId: String,
        startSeconds: Long? = null,
    ): String? {
        val clean = songId.trim()
        if (clean.isEmpty()) return null
        val encodedId = URLEncoder.encode(clean, StandardCharsets.UTF_8.name())
        val base = "https://$HOST$PATH_PREFIX/?v=$encodedId"
        return if (startSeconds != null && startSeconds > 0L) {
            "$base&t=$startSeconds"
        } else {
            base
        }
    }

    /** Parses an incoming Android [Uri] (`https://aerouslabs-dev.github.io/s/?v=...` or `opentone://s?v=...`). */
    fun parse(uri: Uri?): SharedSongLink? {
        if (uri == null) return null
        return parseRaw(
            scheme = uri.scheme,
            host = uri.host,
            path = uri.path,
            songId = uri.getQueryParameter("v"),
            startParam = uri.getQueryParameter("t"),
        )
    }

    /** Pure-JVM parser for unit tests and safe validation. */
    fun parseRaw(
        scheme: String?,
        host: String?,
        path: String?,
        songId: String?,
        startParam: String?,
    ): SharedSongLink? {
        val s = scheme?.lowercase() ?: return null
        val h = host?.lowercase() ?: return null
        val p = path.orEmpty()
        val isHttpsLink = s == "https" && h == HOST && (p == PATH_PREFIX || p.startsWith("$PATH_PREFIX/"))
        val isCustomLink = s == CUSTOM_SCHEME && h == "s"
        if (!isHttpsLink && !isCustomLink) return null
        val cleanId = songId?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val sec = startParam?.trim()?.toLongOrNull()?.takeIf { it >= 0L }
        return SharedSongLink(songId = cleanId, startSeconds = sec)
    }
}

/**
 * In-memory handoff for incoming shared song links from [com.aerouslabs.opentone.MainActivity]
 * to [com.aerouslabs.opentone.ui.OpenToneAppShell], ensuring splash skips cleanly and new users
 * finish onboarding before playback starts.
 */
object ShareLinkBus {
    private val _pending = MutableStateFlow<SharedSongLink?>(null)
    val pending: StateFlow<SharedSongLink?> = _pending.asStateFlow()

    fun offer(link: SharedSongLink) {
        _pending.value = link
    }

    fun consume(): SharedSongLink? {
        val current = _pending.value
        _pending.value = null
        return current
    }
}
