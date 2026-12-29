package com.aerouslabs.opentone.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aerouslabs.opentone.core.data.Library
import com.aerouslabs.opentone.core.data.PlaylistSnapshots
import com.aerouslabs.opentone.core.data.SourceManager
import com.aerouslabs.opentone.core.model.Artist
import com.aerouslabs.opentone.core.model.Artwork
import com.aerouslabs.opentone.core.model.MediaId
import com.aerouslabs.opentone.core.model.Outcome
import com.aerouslabs.opentone.core.model.Playlist
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.player.Downloads
import com.aerouslabs.opentone.player.PlaybackConnection
import com.aerouslabs.opentone.ui.common.explain
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

private data class ArtistPageResolution(
    val title: String,
    val subtitle: String,
    val artwork: Artwork,
    val tracks: List<Track>,
)

enum class DetailKind { ALBUM, ARTIST, PLAYLIST, LOCAL_PLAYLIST }

data class DetailUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val kind: DetailKind = DetailKind.PLAYLIST,
    val title: String = "",
    val artistName: String? = null,
    val subtitle: String? = null,
    val description: String? = null,
    val totalDurationMs: Long? = null,
    val isSaved: Boolean = false,
    val artwork: Artwork = Artwork.None,
    val tracks: List<Track> = emptyList(),
    val likedIds: Set<String> = emptySet(),
    val playlists: List<com.aerouslabs.opentone.core.data.LocalPlaylist> = emptyList(),
    val playingTrackId: String? = null,
    val isPlaying: Boolean = false,
    val downloadedIds: Set<String> = emptySet(),
    val downloadingIds: Set<String> = emptySet(),
    val keptCount: Int = 0,
    val downloadableCount: Int = 0,
    val downloadProgress: Float = 0f,
    val isOfflineFallback: Boolean = false,
) {
    val isFullyDownloaded: Boolean get() = downloadableCount > 0 && keptCount >= downloadableCount
    val isDownloadingAny: Boolean get() = downloadingIds.isNotEmpty()
}

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val sources: SourceManager,
    private val library: Library,
    private val downloads: Downloads,
    private val snapshots: PlaylistSnapshots,
    private val playback: PlaybackConnection,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DetailUiState())
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()
    private var loadedAlbum: com.aerouslabs.opentone.core.model.Album? = null
    private var loadedPlaylist: Playlist? = null
    private var lastLoadedKey: Pair<DetailKind, String>? = null
    private var localPlaylistId: Long? = null
    private var localEntryIds: List<Long> = emptyList()

    init {
        viewModelScope.launch {
            combine(
                playback.state,
                downloads.entries,
                library.liked,
                library.playlists,
                library.albums,
            ) { pb, keptMap, likedList, pls, savedAlbums ->
                val likedSet = likedList.map { it.id.value }.toSet()
                val albumSaved = loadedAlbum?.let { a -> savedAlbums.any { it.id == a.id } } ?: false
                Triple(pb to keptMap, likedSet to pls, albumSaved)
            }.collect { (pbDl, likedPls, albumSaved) ->
                val (pb, keptMap) = pbDl
                val (likedSet, pls) = likedPls
                _uiState.update { state ->
                    applyDownloadStats(
                        state.copy(
                            playingTrackId = pb.current?.id?.value,
                            isPlaying = pb.isPlaying,
                            likedIds = likedSet,
                            playlists = pls,
                            isSaved = if (state.kind == DetailKind.ALBUM) albumSaved else state.isSaved,
                        ),
                        keptMap,
                    )
                }
            }
        }
    }

    private fun applyDownloadStats(
        state: DetailUiState,
        keptMap: Map<MediaId, Downloads.Entry>,
    ): DetailUiState {
        val downloadable = state.tracks.filter { it.id.source != "local" }
        val keptIds = HashSet<String>()
        val activeIds = HashSet<String>()
        var progressSum = 0f
        downloadable.forEach { t ->
            val entry = keptMap[t.id]
            when (entry?.status) {
                Downloads.Status.Kept -> {
                    keptIds += t.id.value
                    progressSum += 1f
                }
                Downloads.Status.Keeping,
                Downloads.Status.Queued -> {
                    activeIds += t.id.value
                    progressSum += entry.progress.coerceIn(0f, 1f)
                }
                else -> Unit
            }
        }
        val denom = downloadable.size.coerceAtLeast(1)
        return state.copy(
            downloadedIds = keptIds,
            downloadingIds = activeIds,
            keptCount = keptIds.size,
            downloadableCount = downloadable.size,
            downloadProgress = if (downloadable.isEmpty()) 0f else (progressSum / denom).coerceIn(0f, 1f),
        )
    }

    fun load(kind: DetailKind, rawId: String) {
        val key = kind to rawId
        if (lastLoadedKey == key && !_uiState.value.isLoading && _uiState.value.errorMessage == null) {
            return
        }
        lastLoadedKey = key
        val handler = CoroutineExceptionHandler { _, t ->
            _uiState.update { it.copy(isLoading = false, errorMessage = t.message ?: "Failed to load details") }
        }
        viewModelScope.launch(handler) {
            loadedPlaylist = null
            _uiState.update { it.copy(isLoading = true, errorMessage = null, kind = kind, isOfflineFallback = false) }
            when (kind) {
                DetailKind.LOCAL_PLAYLIST -> {
                    val id = rawId.toLongOrNull()
                    if (id == null) {
                        _uiState.update { it.copy(isLoading = false, errorMessage = "Invalid playlist") }
                        return@launch
                    }
                    localPlaylistId = id
                    combine(library.playlist(id), library.entries(id)) { lp, entries ->
                        lp to entries
                    }.collect { (lp, entries) ->
                        localEntryIds = entries.map { it.entryId }
                        val tracks = entries.map { it.track }
                        _uiState.update {
                            applyDownloadStats(
                                it.copy(
                                    isLoading = false,
                                    title = lp?.title ?: "Playlist",
                                    subtitle = "${tracks.size} songs",
                                    artwork = tracks.firstOrNull()?.artwork ?: Artwork.None,
                                    tracks = tracks,
                                ),
                                downloads.entries.value,
                            )
                        }
                    }
                }
                DetailKind.ALBUM -> {
                    val mediaId = MediaId(rawId)
                    val src = sources.of(mediaId) ?: sources.primary
                    when (val res = src.album(mediaId)) {
                        is Outcome.Ok -> {
                            loadedAlbum = res.value.album
                            val tracks = res.value.tracks
                            val sumMs = tracks.mapNotNull { it.durationMs }.takeIf { it.isNotEmpty() }?.sum()
                            val savedNow = runCatching { library.albums.first().any { it.id == res.value.album.id } }.getOrDefault(false)
                            _uiState.update {
                                applyDownloadStats(
                                    it.copy(
                                        isLoading = false,
                                        title = res.value.album.title,
                                        artistName = res.value.album.artists.joinToString(", ") { a -> a.name }.takeIf { s -> s.isNotBlank() },
                                        subtitle = res.value.details ?: res.value.album.artists.joinToString(", ") { a -> a.name },
                                        description = res.value.description?.trim()?.takeIf { d -> d.isNotBlank() },
                                        totalDurationMs = sumMs,
                                        isSaved = savedNow,
                                        artwork = res.value.album.artwork,
                                        tracks = tracks,
                                    ),
                                    downloads.entries.value,
                                )
                            }
                        }
                        is Outcome.Err -> {
                            val e = res.error.explain()
                            _uiState.update { it.copy(isLoading = false, errorMessage = "${e.title}: ${e.body}") }
                        }
                    }
                }
                DetailKind.PLAYLIST -> {
                    val mediaId = MediaId(rawId)
                    val src = sources.of(mediaId) ?: sources.primary
                    when (val res = src.playlist(mediaId)) {
                        is Outcome.Ok -> {
                            loadedPlaylist = res.value.playlist
                            snapshots.seen(res.value.playlist, res.value.tracks)
                            val tracks = res.value.tracks
                            val sumMs = tracks.mapNotNull { it.durationMs }.takeIf { it.isNotEmpty() }?.sum()
                            _uiState.update {
                                applyDownloadStats(
                                    it.copy(
                                        isLoading = false,
                                        title = res.value.playlist.title,
                                        artistName = res.value.playlist.author?.takeIf { a -> a.isNotBlank() },
                                        subtitle = res.value.details ?: res.value.playlist.author,
                                        description = res.value.description?.trim()?.takeIf { d -> d.isNotBlank() },
                                        totalDurationMs = sumMs,
                                        artwork = res.value.playlist.artwork,
                                        tracks = tracks,
                                    ),
                                    downloads.entries.value,
                                )
                            }
                        }
                        is Outcome.Err -> {
                            val snap = snapshots.all.value[mediaId]
                            if (snap != null) {
                                loadedPlaylist = snap.playlist
                                _uiState.update {
                                    applyDownloadStats(
                                        it.copy(
                                            isLoading = false,
                                            title = snap.playlist.title,
                                            subtitle = "${snap.tracks.size} songs · Saved offline",
                                            artwork = snap.playlist.artwork,
                                            tracks = snap.tracks,
                                            isOfflineFallback = true,
                                        ),
                                        downloads.entries.value,
                                    )
                                }
                            } else {
                                val e = res.error.explain()
                                _uiState.update { it.copy(isLoading = false, errorMessage = "${e.title}: ${e.body}") }
                            }
                        }
                    }
                }
                DetailKind.ARTIST -> {
                    val isNameOnly = rawId.startsWith("name:")
                    val parts = if (isNameOnly) emptyList() else rawId.split("||", limit = 2)
                    val initialId = if (isNameOnly) null else parts.firstOrNull()?.takeIf { it.isNotBlank() }
                    val fallbackName = if (isNameOnly) {
                        rawId.removePrefix("name:").trim()
                    } else {
                        parts.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() } ?: ""
                    }
                    if (fallbackName.isNotBlank()) {
                        _uiState.update { it.copy(title = fallbackName, subtitle = "Loading artist tracks…") }
                    }

                    val directOutcome = initialId?.let { idStr ->
                        withContext(Dispatchers.IO) {
                            withTimeoutOrNull(6_000L) {
                                val mediaId = MediaId(idStr)
                                val src = sources.of(mediaId) ?: sources.primary
                                runCatching { src.artist(mediaId) }.getOrNull()
                            }
                        }
                    }
                    if (directOutcome is Outcome.Ok && directOutcome.value.topTracks.isNotEmpty()) {
                        _uiState.update {
                            applyDownloadStats(
                                it.copy(
                                    isLoading = false,
                                    title = directOutcome.value.artist.name,
                                    subtitle = directOutcome.value.monthlyAudience ?: directOutcome.value.subscribers ?: "${directOutcome.value.topTracks.size} songs",
                                    artwork = directOutcome.value.artist.artwork,
                                    tracks = directOutcome.value.topTracks,
                                ),
                                downloads.entries.value,
                            )
                        }
                        return@launch
                    }

                    // Resolve via artist search + song search + library/history fallback if direct artist lookup was missing or throttled
                    val queryName = (directOutcome as? Outcome.Ok)?.value?.artist?.name
                        ?.takeIf { it.isNotBlank() }
                        ?: fallbackName
                    val resolution = withContext(Dispatchers.IO) {
                        var artistEntity: Artist? = (directOutcome as? Outcome.Ok)?.value?.artist
                        var songs: List<Track> = (directOutcome as? Outcome.Ok)?.value?.topTracks.orEmpty()
                        var sub: String? = (directOutcome as? Outcome.Ok)?.value?.monthlyAudience
                            ?: (directOutcome as? Outcome.Ok)?.value?.subscribers

                        if (queryName.isNotBlank()) {
                            if (artistEntity == null || songs.isEmpty()) {
                                val mixed = withTimeoutOrNull(5_500L) {
                                    runCatching { (sources.primary.search("$queryName artist") as? Outcome.Ok)?.value?.items.orEmpty() }.getOrDefault(emptyList())
                                }.orEmpty()
                                val foundArtist = mixed.filterIsInstance<Artist>()
                                    .firstOrNull { it.name.contains(queryName, ignoreCase = true) }
                                    ?: mixed.filterIsInstance<Artist>().firstOrNull()
                                if (foundArtist != null) {
                                    if (artistEntity == null) artistEntity = foundArtist
                                    val artistPage = withTimeoutOrNull(5_500L) {
                                        val src = sources.of(foundArtist.id) ?: sources.primary
                                        runCatching { (src.artist(foundArtist.id) as? Outcome.Ok)?.value }.getOrNull()
                                    }
                                    if (artistPage != null && artistPage.topTracks.isNotEmpty()) {
                                        artistEntity = artistPage.artist
                                        songs = artistPage.topTracks
                                        sub = artistPage.monthlyAudience ?: artistPage.subscribers
                                    }
                                }
                            }
                            if (songs.isEmpty()) {
                                val searchedSongs = withTimeoutOrNull(5_500L) {
                                    runCatching {
                                        (sources.primary.searchSongs(queryName) as? Outcome.Ok)?.value?.items.orEmpty()
                                    }.getOrDefault(emptyList())
                                }.orEmpty()
                                val exactArtistSongs = searchedSongs.filter { t ->
                                    t.artistLine.contains(queryName, ignoreCase = true) ||
                                        t.title.contains(queryName, ignoreCase = true)
                                }
                                songs = exactArtistSongs.ifEmpty { searchedSongs }
                            }
                        }

                        // Non-empty local/library fallback when catalog search is throttled or offline
                        if (songs.isEmpty() && queryName.isNotBlank()) {
                            val hist = runCatching { library.history(200).first().map { it.track } }.getOrDefault(emptyList())
                            val liked = runCatching { library.liked.first() }.getOrDefault(emptyList())
                            val queue = playback.state.value.queue
                            songs = (hist + liked + queue)
                                .distinctBy { it.id.value }
                                .filter { t ->
                                    t.artistLine.contains(queryName, ignoreCase = true) ||
                                        t.artists.any { a -> a.name.contains(queryName, ignoreCase = true) }
                                }
                        }

                        val titleOut = artistEntity?.name?.takeIf { it.isNotBlank() }
                            ?: queryName.ifBlank { "Artist" }
                        val artOut = artistEntity?.artwork?.takeUnless { it.isEmpty }
                            ?: songs.firstOrNull { !it.artwork.isEmpty }?.artwork
                            ?: Artwork.None
                        val subOut = sub ?: "${songs.size} songs"
                        ArtistPageResolution(titleOut, subOut, artOut, songs)
                    }

                    val tracksOut = resolution.tracks
                    val titleStr = resolution.title
                    val subStr = resolution.subtitle
                    val artObj = resolution.artwork
                    if (tracksOut.isEmpty() && directOutcome is Outcome.Err) {
                        val e = directOutcome.error.explain()
                        _uiState.update { it.copy(isLoading = false, title = titleStr, errorMessage = "${e.title}: ${e.body}") }
                    } else {
                        _uiState.update {
                            applyDownloadStats(
                                it.copy(
                                    isLoading = false,
                                    errorMessage = if (tracksOut.isEmpty()) "No songs available for $titleStr yet." else null,
                                    title = titleStr,
                                    subtitle = subStr,
                                    artwork = artObj,
                                    tracks = tracksOut,
                                ),
                                downloads.entries.value,
                            )
                        }
                    }
                }
            }
        }
    }

    fun playAll(startIndex: Int = 0) {
        val list = _uiState.value.tracks
        if (list.isEmpty()) return
        val target = list.getOrNull(startIndex)
        if (target != null && target.id.value == _uiState.value.playingTrackId) {
            playback.toggle()
        } else {
            playback.play(list, startIndex)
        }
    }

    fun shuffleAll() {
        val list = _uiState.value.tracks
        if (list.isEmpty()) return
        playback.setShuffle(true)
        playback.play(list.shuffled(), 0)
    }

    fun toggleSave() {
        val album = loadedAlbum
        val playlist = loadedPlaylist
        val next = !_uiState.value.isSaved
        viewModelScope.launch {
            when {
                album != null -> {
                    library.save(album, next)
                    _uiState.update { it.copy(isSaved = next) }
                }
                playlist != null -> {
                    library.save(playlist, next)
                    _uiState.update { it.copy(isSaved = next) }
                }
                else -> {
                    val tracks = _uiState.value.tracks
                    tracks.firstOrNull()?.let { first ->
                        library.setLiked(first, next)
                        _uiState.update { it.copy(isSaved = next) }
                    }
                }
            }
        }
    }

    fun toggleLikeTrack(track: Track) {
        val isLiked = track.id.value in _uiState.value.likedIds
        viewModelScope.launch {
            library.setLiked(track, !isLiked)
        }
    }

    fun addAllToPlaylist(playlistId: Long) {
        val tracks = _uiState.value.tracks
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            library.add(playlistId, tracks)
        }
    }

    fun createPlaylistAndAddAll(title: String) {
        val clean = title.trim()
        val tracks = _uiState.value.tracks
        if (clean.isEmpty() || tracks.isEmpty()) return
        viewModelScope.launch {
            val id = library.createPlaylist(clean)
            library.add(id, tracks)
        }
    }

    fun queueAll() {
        val tracks = _uiState.value.tracks
        if (tracks.isNotEmpty()) playback.addToQueue(tracks)
    }

    fun undoAddToQueue(track: Track) {
        val idx = playback.state.value.queue.indexOfLast { it.id == track.id }
        if (idx >= 0) playback.remove(idx)
    }

    fun toggleDownloadPlaylist() {
        val state = _uiState.value
        val downloadable = state.tracks.filter { it.id.source != "local" }
        if (downloadable.isEmpty()) return
        if (state.isFullyDownloaded || state.isDownloadingAny) {
            downloadable.forEach { downloads.forget(it.id) }
        } else {
            downloads.keep(downloadable)
            loadedPlaylist?.let { pl ->
                snapshots.seen(pl, state.tracks)
                snapshots.keptFrom(pl.id)
            }
        }
    }

    fun toggleTrackDownload(track: Track) {
        if (track.id.source == "local") return
        val state = _uiState.value
        if (track.id.value in state.downloadedIds || track.id.value in state.downloadingIds) {
            downloads.forget(track.id)
        } else {
            downloads.keep(listOf(track))
            loadedPlaylist?.let { pl ->
                snapshots.seen(pl, state.tracks)
                snapshots.keptFrom(pl.id)
            }
        }
    }

    fun playNext(track: Track) = playback.playNext(listOf(track))

    fun addToQueue(track: Track) = playback.addToQueue(listOf(track))

    fun removeFromLocalPlaylist(index: Int) {
        val id = localPlaylistId ?: return
        val entryId = localEntryIds.getOrNull(index) ?: return
        viewModelScope.launch {
            library.remove(id, entryId)
        }
    }

    fun shareText(): String {
        val state = _uiState.value
        val preview = state.tracks.take(8).mapIndexed { i, t ->
            "${i + 1}. ${t.title} — ${t.artistLine}"
        }.joinToString("\n")
        return buildString {
            append("${state.title} (${state.tracks.size} tracks)")
            state.subtitle?.takeIf { it.isNotBlank() }?.let { append("\n$it") }
            if (preview.isNotEmpty()) {
                append("\n\n$preview")
                if (state.tracks.size > 8) append("\n… +${state.tracks.size - 8} more")
            }
            append("\n\nShared via OpenTone 7.1.0 (Aerous Labs)")
        }
    }
}
