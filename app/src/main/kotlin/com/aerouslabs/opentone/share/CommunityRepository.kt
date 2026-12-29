package com.aerouslabs.opentone.share

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class CommunityAlbum(
    val id: String = "",
    val title: String = "",
    val creator: String = "Community",
    val coverUrl: String? = null,
    val songIds: List<String> = emptyList(),
)

/**
 * Fetches curator-approved community albums from `https://aerouslabs-dev.github.io/community.json`.
 * Never contains any GitHub token: submissions hand a pre-filled approval request to the user's
 * browser/share sheet.
 */
object CommunityRepository {
    @Volatile
    private var cached: List<CommunityAlbum> = emptyList()

    suspend fun fetchApprovedAlbums(
        urlString: String = ShareLinkConfig.COMMUNITY_JSON_URL,
    ): List<CommunityAlbum> = withContext(Dispatchers.IO) {
        val loaded = runCatching {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 5_000
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                val raw = conn.inputStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                parseJson(raw)
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
        if (loaded != null) {
            cached = loaded
            loaded
        } else {
            cached
        }
    }

    /**
     * Pure-Kotlin JSON array parser for `community.json` (works identically on Android and JVM
     * unit tests with zero compiler plugin requirement).
     */
    fun parseJson(raw: String): List<CommunityAlbum> {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) return emptyList()
        val objRegex = Regex("""\{[^{}]*}""")
        val strField = { obj: String, key: String ->
            Regex(""""$key"\s*:\s*"((?:[^"\\]|\\.)*)"""").find(obj)?.groupValues?.get(1)
        }
        val arrField = { obj: String, key: String ->
            val inner = Regex(""""$key"\s*:\s*\[([^\]]*)]""").find(obj)?.groupValues?.get(1).orEmpty()
            Regex(""""((?:[^"\\]|\\.)*)"""").findAll(inner).map { it.groupValues[1] }.toList()
        }
        return objRegex.findAll(trimmed).mapNotNull { match ->
            val obj = match.value
            val title = strField(obj, "title")?.trim().orEmpty()
            val songIds = arrField(obj, "songIds")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .take(ShareLinkConfig.MAX_SHARED_ALBUM_SONGS)
            if (title.isEmpty() || songIds.isEmpty()) return@mapNotNull null
            CommunityAlbum(
                id = strField(obj, "id").orEmpty(),
                title = title,
                creator = strField(obj, "creator")?.takeIf { it.isNotBlank() } ?: "Community",
                coverUrl = strField(obj, "coverUrl")?.takeIf { it.isNotBlank() },
                songIds = songIds,
            )
        }.toList()
    }

    /** Opens a pre-filled GitHub Issue / submission chooser (ZERO token in the app). */
    fun openSubmissionSheet(
        context: Context,
        albumTitle: String,
        albumLink: String,
        trackCount: Int,
    ) {
        val issueTitle = URLEncoder.encode("[Community Album] $albumTitle", StandardCharsets.UTF_8.name())
        val issueBody = URLEncoder.encode(
            "Album name: $albumTitle\n" +
                "Songs: $trackCount online tracks\n" +
                "Share link: $albumLink\n\n" +
                "(Attach a cover image here if you'd like it featured after approval.)",
            StandardCharsets.UTF_8.name(),
        )
        val issueUrl = "https://github.com/aerouslabs-dev/aerouslabs-dev.github.io/issues/new?title=$issueTitle&body=$issueBody"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(issueUrl))
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, "Community Album Submission: $albumTitle")
                .putExtra(Intent.EXTRA_TEXT, "$albumTitle ($trackCount tracks)\n$albumLink")
            context.startActivity(Intent.createChooser(fallback, "Submit to Community"))
        }
    }
}
