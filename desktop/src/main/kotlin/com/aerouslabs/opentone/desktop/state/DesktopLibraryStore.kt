package com.aerouslabs.opentone.desktop.state

import com.aerouslabs.opentone.core.model.ArtistRef
import com.aerouslabs.opentone.core.model.Artwork
import com.aerouslabs.opentone.core.model.MediaId
import com.aerouslabs.opentone.core.model.Track
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

@Serializable
data class SavedTrackEntry(
    val id: String,
    val title: String,
    val artist: String,
    val durationMs: Long? = null,
    val artworkUrl: String? = null,
) {
    fun toTrack(): Track = Track(
        id = MediaId(id),
        title = title,
        artists = if (artist.isBlank()) emptyList() else listOf(ArtistRef(artist)),
        durationMs = durationMs,
        artwork = artworkUrl?.let { Artwork.single(it) } ?: Artwork.None,
    )

    companion object {
        fun fromTrack(track: Track): SavedTrackEntry = SavedTrackEntry(
            id = track.id.value,
            title = track.title,
            artist = track.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" },
            durationMs = track.durationMs,
            artworkUrl = track.artwork.url(240),
        )
    }
}

@Serializable
data class DesktopPlaylist(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val tracks: List<SavedTrackEntry> = emptyList(),
)

@Serializable
data class DesktopLibraryData(
    val likedTracks: List<SavedTrackEntry> = emptyList(),
    val playlists: List<DesktopPlaylist> = emptyList(),
    val localFolders: List<String> = emptyList(),
)

class DesktopLibraryStore {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    private val libraryFile: File by lazy {
        val os = System.getProperty("os.name").orEmpty()
        val base = if (os.contains("Windows", ignoreCase = true)) {
            System.getenv("APPDATA")?.let(::File) ?: File(System.getProperty("user.home"), "AppData/Roaming")
        } else {
            System.getenv("XDG_CONFIG_HOME")?.let(::File) ?: File(System.getProperty("user.home"), ".config")
        }
        val dir = File(base, "OpenTone").apply { mkdirs() }
        File(dir, "desktop-library.json")
    }

    fun load(): DesktopLibraryData {
        if (!libraryFile.isFile) return DesktopLibraryData()
        return runCatching {
            json.decodeFromString<DesktopLibraryData>(libraryFile.readText())
        }.getOrDefault(DesktopLibraryData())
    }

    fun save(data: DesktopLibraryData) {
        runCatching {
            libraryFile.parentFile?.mkdirs()
            libraryFile.writeText(json.encodeToString(data))
        }
    }

    fun scanLocalFolders(folders: List<String>): List<Track> {
        val exts = setOf("mp3", "flac", "wav", "ogg", "m4a", "opus", "aac")
        val results = mutableListOf<Track>()
        for (folderPath in folders) {
            val dir = File(folderPath)
            if (!dir.isDirectory) continue
            dir.walkTopDown()
                .maxDepth(4)
                .filter { it.isFile && it.extension.lowercase() in exts }
                .take(500)
                .forEach { file ->
                    val rawName = file.nameWithoutExtension
                    val parts = rawName.split(" - ", limit = 2)
                    val (artist, title) = if (parts.size == 2) {
                        parts[0].trim() to parts[1].trim()
                    } else {
                        (file.parentFile?.name ?: "Local Audio") to rawName
                    }
                    results.add(
                        Track(
                            id = MediaId("local:${file.absolutePath}"),
                            title = title.ifBlank { file.name },
                            artists = listOf(ArtistRef(artist)),
                            artwork = Artwork.None,
                        ),
                    )
                }
        }
        return results.distinctBy { it.id.value }
    }
}
