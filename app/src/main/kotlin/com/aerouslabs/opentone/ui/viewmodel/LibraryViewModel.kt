package com.aerouslabs.opentone.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aerouslabs.opentone.core.data.Library
import com.aerouslabs.opentone.core.data.LocalPlaylist
import com.aerouslabs.opentone.core.data.Played
import com.aerouslabs.opentone.core.data.PlaylistSnapshots
import com.aerouslabs.opentone.core.model.Album
import com.aerouslabs.opentone.core.model.Artist
import com.aerouslabs.opentone.core.model.Artwork
import com.aerouslabs.opentone.core.model.MediaId
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.player.Downloads
import com.aerouslabs.opentone.player.PlaybackConnection
import com.aerouslabs.opentone.sources.local.LocalSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LibraryTab(val label: String) {
    PLAYLISTS("Playlists"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    LIKED("Liked"),
    ON_DEVICE("On Device"),
    DOWNLOADS("Offline"),
    HISTORY("History"),
}

data class OfflinePlaylistItem(
    val key: String,
    val kind: DetailKind,
    val rawId: String,
    val title: String,
    val artwork: Artwork,
    val totalCount: Int,
    val downloadedCount: Int,
    val offlineTracks: List<Track>,
)

data class LibraryUiState(
    val selectedTab: LibraryTab = LibraryTab.PLAYLISTS,
    val playlists: List<LocalPlaylist> = emptyList(),
    val likedTracks: List<Track> = emptyList(),
    val localTracks: List<Track> = emptyList(),
    val keptTracks: List<Track> = emptyList(),
    val downloadingTracks: List<Downloads.Entry> = emptyList(),
    val offlinePlaylists: List<OfflinePlaylistItem> = emptyList(),
    val downloadedIds: Set<String> = emptySet(),
    val downloadingIds: Set<String> = emptySet(),
    val savedAlbums: List<Album> = emptyList(),
    val followedArtists: List<Artist> = emptyList(),
    val favoriteArtistNames: Set<String> = emptySet(),
    val history: List<Played> = emptyList(),
    val hasLocalPermission: Boolean = false,
    val playingTrackId: String? = null,
    val isPlaying: Boolean = false,
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val library: Library,
    private val local: LocalSource,
    private val downloads: Downloads,
    private val snapshots: PlaylistSnapshots,
    private val settings: com.aerouslabs.opentone.core.data.Settings,
    private val playback: PlaybackConnection,
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(LibraryTab.PLAYLISTS)
    private val _hasPermission = MutableStateFlow(local.hasPermission())

    init {
        if (local.hasPermission()) local.refresh()
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        _selectedTab,
        library.playlistsWithPreview(),
        library.liked,
        local.songs,
        downloads.entries,
        library.albums,
        library.artists,
        library.history(100),
        playback.state,
        _hasPermission,
        snapshots.all,
        settings.favoriteArtists,
    ) { values ->
        val tab = values[0] as LibraryTab
        @Suppress("UNCHECKED_CAST")
        val playlists = values[1] as List<LocalPlaylist>
        @Suppress("UNCHECKED_CAST")
        val liked = values[2] as List<Track>
        @Suppress("UNCHECKED_CAST")
        val phoneSongs = (values[3] as? List<com.aerouslabs.opentone.core.model.PhoneSong>).orEmpty().map { it.track }
        @Suppress("UNCHECKED_CAST")
        val keptMap = values[4] as Map<MediaId, Downloads.Entry>
        @Suppress("UNCHECKED_CAST")
        val albums = values[5] as List<Album>
        @Suppress("UNCHECKED_CAST")
        val artists = values[6] as List<Artist>
        @Suppress("UNCHECKED_CAST")
        val history = values[7] as List<Played>
        val pb = values[8] as com.aerouslabs.opentone.core.model.PlaybackState
        val perm = values[9] as Boolean
        @Suppress("UNCHECKED_CAST")
        val snaps = values[10] as Map<MediaId, PlaylistSnapshots.Snapshot>
        @Suppress("UNCHECKED_CAST")
        val favArtistNames = values[11] as Set<String>

        val kept = keptMap.values.filter { it.status == Downloads.Status.Kept }.map { it.track }
        val keptIds = kept.map { it.id.value }.toSet()
        val activeDownloads = keptMap.values.filter {
            it.status == Downloads.Status.Keeping || it.status == Downloads.Status.Queued
        }
        val activeIds = activeDownloads.map { it.track.id.value }.toSet()

        val offlinePlaylists = snaps.values
            .filter { snap ->
                snap.keptFrom || snap.tracks.any { t -> t.id.value in keptIds }
            }
            .sortedByDescending { it.keptAt }
            .map { snap ->
                val offlineSongs = snap.tracks.filter { t -> t.id.value in keptIds || t.id.source == "local" }
                OfflinePlaylistItem(
                    key = "snap:${snap.playlist.id.value}",
                    kind = DetailKind.PLAYLIST,
                    rawId = snap.playlist.id.value,
                    title = snap.playlist.title,
                    artwork = snap.playlist.artwork,
                    totalCount = snap.tracks.size,
                    downloadedCount = offlineSongs.size,
                    offlineTracks = offlineSongs,
                )
            }

        LibraryUiState(
            selectedTab = tab,
            playlists = playlists,
            likedTracks = liked,
            localTracks = phoneSongs,
            keptTracks = kept,
            downloadingTracks = activeDownloads,
            offlinePlaylists = offlinePlaylists,
            downloadedIds = keptIds,
            downloadingIds = activeIds,
            savedAlbums = albums,
            followedArtists = artists,
            favoriteArtistNames = favArtistNames,
            history = history,
            hasLocalPermission = perm,
            playingTrackId = pb.current?.id?.value,
            isPlaying = pb.isPlaying,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState(hasLocalPermission = local.hasPermission()))

    fun selectTab(tab: LibraryTab) {
        _selectedTab.value = tab
        if (tab == LibraryTab.ON_DEVICE && local.hasPermission()) {
            local.refresh()
        }
    }

    fun onPermissionResult(granted: Boolean) {
        _hasPermission.value = local.hasPermission() || granted
        if (local.hasPermission()) local.refresh()
    }

    fun createPlaylist(title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            library.createPlaylist(clean)
        }
    }

    fun renamePlaylist(id: Long, title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val existing = uiState.value.playlists.firstOrNull { it.id == id }
            library.editPlaylist(id, clean, existing?.description)
        }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch {
            library.deletePlaylist(id)
        }
    }

    fun playTracks(tracks: List<Track>, index: Int = 0) {
        if (tracks.isEmpty()) return
        val target = tracks.getOrNull(index)
        if (target != null && target.id.value == uiState.value.playingTrackId) {
            playback.toggle()
        } else {
            playback.play(tracks, index)
        }
    }

    fun toggleLike(track: Track) {
        viewModelScope.launch {
            val isLiked = uiState.value.likedTracks.any { it.id == track.id }
            library.setLiked(track, !isLiked)
        }
    }

    fun toggleTrackDownload(track: Track) {
        if (track.id.source == "local") return
        val state = uiState.value
        if (track.id.value in state.downloadedIds || track.id.value in state.downloadingIds) {
            downloads.forget(track.id)
        } else {
            downloads.keep(listOf(track))
        }
    }

    fun playOffline() {
        val state = uiState.value
        val offlineList = (state.keptTracks + state.localTracks).distinctBy { it.id }
        if (offlineList.isNotEmpty()) {
            playback.play(offlineList, 0)
        }
    }

    fun addFavoriteArtist(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        settings.setFavoriteArtists(settings.favoriteArtists.value + clean)
    }

    fun removeFavoriteArtist(name: String) {
        settings.setFavoriteArtists(settings.favoriteArtists.value.filterNot { it.equals(name, ignoreCase = true) }.toSet())
    }

    fun playNext(track: Track) = playback.playNext(listOf(track))

    fun addToQueue(track: Track) = playback.addToQueue(listOf(track))

    fun undoAddToQueue(track: Track) {
        val queue = playback.state.value.queue
        val idx = queue.indexOfLast { it.id == track.id }
        if (idx >= 0) {
            playback.remove(idx)
        }
    }
}
