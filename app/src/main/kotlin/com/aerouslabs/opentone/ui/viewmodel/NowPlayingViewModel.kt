package com.aerouslabs.opentone.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aerouslabs.opentone.core.data.Library
import com.aerouslabs.opentone.core.data.Played
import com.aerouslabs.opentone.core.data.Settings
import com.aerouslabs.opentone.core.lyrics.LyricsRepository
import com.aerouslabs.opentone.core.lyrics.LyricsRequest
import com.aerouslabs.opentone.core.lyrics.LyricsResult
import com.aerouslabs.opentone.core.lyrics.Lyrics
import com.aerouslabs.opentone.core.model.PlaybackState
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.player.Downloads
import com.aerouslabs.opentone.player.PlaybackConnection
import com.aerouslabs.opentone.player.SleepTimer
import com.aerouslabs.opentone.ui.common.explainWhyThisSong
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NowPlayingUiState(
    val playback: PlaybackState = PlaybackState(),
    val positionMs: Long = 0L,
    val isLiked: Boolean = false,
    val isKept: Boolean = false,
    val isDownloading: Boolean = false,
    val sourceLabel: String = "OpenTone",
    val whyThisSong: String = "",
    val lyrics: Lyrics? = null,
    val lyricsLoading: Boolean = false,
    val showLyricsSheet: Boolean = false,
    val sleepRemainingMs: Long? = null,
    val sleepAfterTrack: Boolean = false,
    val dynamicArtTheme: Boolean = true,
    val floatingLyrics: Boolean = false,
    val visualizerMode: Int = 0,
    val playlists: List<com.aerouslabs.opentone.core.data.LocalPlaylist> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NowPlayingViewModel @Inject constructor(
    private val playback: PlaybackConnection,
    private val library: Library,
    private val downloads: Downloads,
    private val lyricsRepo: LyricsRepository,
    private val settings: Settings,
) : ViewModel() {

    private val _lyricsState = MutableStateFlow<Triple<String?, Lyrics?, Boolean>>(Triple(null, null, false))
    private val _showLyricsSheet = MutableStateFlow(false)

    private val currentLikedFlow = playback.state.flatMapLatest { pb ->
        val id = pb.current?.id
        if (id == null) flowOf(false) else library.isLiked(id)
    }

    private val sleepTicker = combine(SleepTimer.deadline, SleepTimer.afterTrack) { deadline, after ->
        deadline to after
    }.flatMapLatest { (deadline, after) ->
        if (deadline == null && !after) {
            flowOf<Pair<Long?, Boolean>>(null to false)
        } else if (after) {
            flowOf<Pair<Long?, Boolean>>(null to true)
        } else {
            flow {
                while (true) {
                    val rem = SleepTimer.remainingMs()
                    emit(rem to false)
                    if (rem == null || rem <= 0L) break
                    delay(1_000L)
                }
            }
        }
    }

    init {
        viewModelScope.launch {
            playback.state
                .map { it.current }
                .distinctUntilChanged { a, b -> a?.id == b?.id }
                .collect { track ->
                    if (track != null && _lyricsState.value.first != track.id.value) {
                        loadLyrics(track)
                    }
                }
        }
    }

    val uiState: StateFlow<NowPlayingUiState> = combine(
        playback.state,
        playback.position,
        currentLikedFlow,
        downloads.entries,
        _lyricsState,
        _showLyricsSheet,
        library.playlists,
        library.history(200),
        sleepTicker,
        settings.dynamicArtTheme,
        settings.floatingLyrics,
        settings.visualizerMode,
    ) { values ->
        val pb = values[0] as PlaybackState
        val pos = values[1] as Long
        val liked = values[2] as Boolean
        @Suppress("UNCHECKED_CAST")
        val keptMap = values[3] as Map<com.aerouslabs.opentone.core.model.MediaId, Downloads.Entry>
        @Suppress("UNCHECKED_CAST")
        val lyr = values[4] as Triple<String?, Lyrics?, Boolean>
        val showLyrics = values[5] as Boolean
        @Suppress("UNCHECKED_CAST")
        val playlists = values[6] as List<com.aerouslabs.opentone.core.data.LocalPlaylist>
        @Suppress("UNCHECKED_CAST")
        val history = values[7] as List<Played>
        @Suppress("UNCHECKED_CAST")
        val sleep = values[8] as Pair<Long?, Boolean>
        val dynTheme = values[9] as Boolean
        val floatingLyr = values[10] as Boolean
        val vizMode = values[11] as Int

        val track = pb.current
        val dlStatus = track?.let { keptMap[it.id]?.status }
        val kept = dlStatus == Downloads.Status.Kept
        val downloading = dlStatus == Downloads.Status.Keeping || dlStatus == Downloads.Status.Queued
        val sourceLabel = when (track?.id?.source) {
            "local" -> "On This Phone"
            "ytm" -> if (kept) "Kept Offline" else "YouTube Music"
            null -> "OpenTone"
            else -> track.id.source.replaceFirstChar { it.uppercase() }
        }
        val why = if (track != null) {
            explainWhyThisSong(track = track, history = history, isLiked = liked, isDownloaded = kept)
        } else {
            ""
        }
        NowPlayingUiState(
            playback = pb,
            positionMs = pos,
            isLiked = liked,
            isKept = kept,
            isDownloading = downloading,
            sourceLabel = sourceLabel,
            whyThisSong = why,
            lyrics = if (lyr.first == track?.id?.value) lyr.second else null,
            lyricsLoading = lyr.third,
            showLyricsSheet = showLyrics,
            sleepRemainingMs = sleep.first,
            sleepAfterTrack = sleep.second,
            dynamicArtTheme = dynTheme,
            floatingLyrics = floatingLyr,
            visualizerMode = vizMode,
            playlists = playlists,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NowPlayingUiState())

    private var lastTransportMs = 0L

    private inline fun debounced(crossinline block: () -> Unit) {
        val now = System.currentTimeMillis()
        if (now - lastTransportMs < 220L) return
        lastTransportMs = now
        block()
    }

    fun togglePlayPause() = debounced { playback.toggle() }

    fun next() = debounced { playback.next() }

    fun previous() = debounced { playback.previous() }

    fun seekTo(positionMs: Long) {
        val duration = uiState.value.playback.durationMs.coerceAtLeast(0L)
        playback.seekTo(positionMs.coerceIn(0L, duration))
    }

    fun toggleShuffle() {
        playback.setShuffle(!uiState.value.playback.shuffle)
    }

    fun cycleRepeat() {
        playback.cycleRepeat()
    }

    fun toggleLike() {
        val track = uiState.value.playback.current ?: return
        val currentlyLiked = uiState.value.isLiked
        viewModelScope.launch {
            library.setLiked(track, !currentlyLiked)
        }
    }

    fun toggleKeepOffline() {
        val track = uiState.value.playback.current ?: return
        if (track.id.source == "local") return
        if (uiState.value.isKept || uiState.value.isDownloading) {
            downloads.forget(track.id)
        } else {
            downloads.keep(listOf(track))
        }
    }

    fun addToPlaylist(playlistId: Long) {
        val track = uiState.value.playback.current ?: return
        viewModelScope.launch {
            library.add(playlistId, listOf(track))
        }
    }

    fun createPlaylistAndAdd(title: String) {
        val clean = title.trim()
        val track = uiState.value.playback.current ?: return
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val id = library.createPlaylist(clean)
            library.add(id, listOf(track))
        }
    }

    fun toggleVisualizerMode() {
        val next = if (settings.visualizerMode.value == 0) 1 else 0
        settings.setVisualizerMode(next)
    }

    fun toggleFloatingLyrics() {
        settings.setFloatingLyrics(!settings.floatingLyrics.value)
    }

    fun openLyrics() {
        _showLyricsSheet.value = true
        val track = uiState.value.playback.current ?: return
        if (_lyricsState.value.first == track.id.value && _lyricsState.value.second != null) return
        loadLyrics(track)
    }

    fun closeLyrics() {
        _showLyricsSheet.value = false
    }

    fun startSleepTimer(minutes: Int) = SleepTimer.start(minutes)

    fun startSleepAfterTrack() = SleepTimer.startAfterTrack()

    fun cancelSleepTimer() = SleepTimer.cancel()

    private fun loadLyrics(track: Track) {
        viewModelScope.launch {
            _lyricsState.value = Triple(track.id.value, null, true)
            val result = runCatching {
                lyricsRepo.lyrics(
                    LyricsRequest(
                        key = track.id.value,
                        title = track.title,
                        artist = track.artistLine,
                        album = track.album?.title,
                        durationMs = track.durationMs,
                    ),
                )
            }.getOrNull()
            val loaded = (result as? LyricsResult.Found)?.lyrics
            _lyricsState.update { Triple(track.id.value, loaded, false) }
        }
    }
}

