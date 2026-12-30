package com.aerouslabs.opentone.desktop.state

import com.aerouslabs.opentone.core.model.ArtistRef
import com.aerouslabs.opentone.core.model.Artwork
import com.aerouslabs.opentone.core.model.MediaId
import com.aerouslabs.opentone.core.model.Outcome
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.sources.youtube.YouTubeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

@Serializable
data class DownloadedTrackEntry(
    val trackId: String,
    val title: String,
    val artist: String,
    val durationMs: Long? = null,
    val artworkUrl: String? = null,
    val filePath: String,
) {
    fun toTrack(): Track = Track(
        id = MediaId("local:$filePath"),
        title = title,
        artists = if (artist.isBlank()) emptyList() else listOf(ArtistRef(artist)),
        durationMs = durationMs,
        artwork = artworkUrl?.let { Artwork.single(it) } ?: Artwork.None,
    )
}

@Serializable
private data class DownloadsManifest(
    val items: List<DownloadedTrackEntry> = emptyList(),
)

class DesktopDownloadsManager(
    private val http: OkHttpClient,
    private val source: YouTubeSource,
) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    val downloadsDir: File by lazy {
        val home = System.getProperty("user.home")
        val base = File(home, "Music/OpenTone/Downloads")
        base.apply { mkdirs() }
    }

    private val manifestFile: File by lazy { File(downloadsDir, "downloads.json") }

    fun load(): List<DownloadedTrackEntry> {
        if (!manifestFile.isFile) return emptyList()
        return runCatching {
            json.decodeFromString<DownloadsManifest>(manifestFile.readText()).items.filter { File(it.filePath).isFile }
        }.getOrDefault(emptyList())
    }

    fun save(entries: List<DownloadedTrackEntry>) {
        runCatching {
            downloadsDir.mkdirs()
            manifestFile.writeText(json.encodeToString(DownloadsManifest(entries)))
        }
    }

    suspend fun downloadTrack(
        track: Track,
        onProgress: (Float) -> Unit,
    ): Result<DownloadedTrackEntry> = withContext(Dispatchers.IO) {
        val stream = when (val res = source.stream(track.id, efficient = false)) {
            is Outcome.Ok -> res.value
            is Outcome.Err -> return@withContext Result.failure(IllegalStateException("Stream unavailable (${res.error})"))
        }
        val safeName = "${track.artists.firstOrNull()?.name ?: "OpenTone"} - ${track.title}"
            .replace(Regex("""[\\/:*?"<>|]"""), "_")
            .take(96)
        val ext = if (stream.mimeType?.contains("webm", ignoreCase = true) == true) "webm" else "m4a"
        val outFile = File(downloadsDir, "$safeName.$ext")
        val tmpFile = File(downloadsDir, "$safeName.$ext.part")

        val reqBuilder = Request.Builder().url(stream.url)
        stream.headers.forEach { (k, v) -> reqBuilder.header(k, v) }

        val result = runCatching {
            http.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = resp.body ?: error("Empty stream body")
                val total = body.contentLength()
                var readSum = 0L
                body.byteStream().use { input ->
                    tmpFile.outputStream().use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            output.write(buf, 0, n)
                            readSum += n
                            if (total > 0L) {
                                onProgress((readSum.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
            }
            if (outFile.exists()) outFile.delete()
            tmpFile.renameTo(outFile)
            onProgress(1f)
            DownloadedTrackEntry(
                trackId = track.id.value,
                title = track.title,
                artist = track.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" },
                durationMs = track.durationMs,
                artworkUrl = track.artwork.url(240),
                filePath = outFile.absolutePath,
            )
        }
        if (result.isFailure) {
            tmpFile.delete()
        }
        result
    }
}
