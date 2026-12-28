package com.aerouslabs.opentone.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aerouslabs.opentone.core.data.Library
import com.aerouslabs.opentone.core.data.Settings
import com.aerouslabs.opentone.core.data.SourceManager
import com.aerouslabs.opentone.core.data.ThemeMode
import com.aerouslabs.opentone.core.lyrics.Lyrics
import com.aerouslabs.opentone.core.lyrics.LyricsRepository
import com.aerouslabs.opentone.core.lyrics.LyricsRequest
import com.aerouslabs.opentone.core.lyrics.LyricsResult
import com.aerouslabs.opentone.core.model.MediaId
import com.aerouslabs.opentone.core.model.Outcome
import com.aerouslabs.opentone.core.model.PlaybackState
import com.aerouslabs.opentone.player.PlaybackConnection
import com.aerouslabs.opentone.share.SharedSongLink
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    private val settings: Settings,
    private val playback: PlaybackConnection,
    private val lyricsRepo: LyricsRepository,
    private val library: Library,
    private val sources: SourceManager,
) : ViewModel() {
    val settingsReady: StateFlow<Boolean> = settings.ready
    val themeMode: StateFlow<ThemeMode> = settings.themeMode
    val onboarded: StateFlow<Boolean> = settings.onboarded
    val onboardingStep: StateFlow<Int> = settings.onboardingStep
    val profileName: StateFlow<String?> = settings.profileName
    val profileAvatarPath: StateFlow<String?> = settings.profileAvatarPath
    val reduceMotion: StateFlow<Boolean> = settings.reduceMotion
    val hapticsEnabled: StateFlow<Boolean> = settings.haptics
    val floatingLyrics: StateFlow<Boolean> = settings.floatingLyrics
    val dynamicArtTheme: StateFlow<Boolean> = settings.dynamicArtTheme
    val incognitoMode: StateFlow<Boolean> = settings.incognitoMode
    val playbackState: StateFlow<PlaybackState> = playback.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), playback.state.value)
    val positionMs: StateFlow<Long> = playback.position

    val isCurrentLiked: StateFlow<Boolean> = playback.state
        .flatMapLatest { pb ->
            val id = pb.current?.id
            if (id == null) flowOf(false) else library.isLiked(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _currentLyrics = MutableStateFlow<Pair<String?, Lyrics?>>(null to null)
    val currentLyrics: StateFlow<Pair<String?, Lyrics?>> = _currentLyrics.asStateFlow()

    init {
        viewModelScope.launch {
            playback.state
                .map { it.current }
                .distinctUntilChanged { a, b -> a?.id == b?.id }
                .collect { track ->
                    if (track == null) {
                        _currentLyrics.value = null to null
                        return@collect
                    }
                    val res = withContext(Dispatchers.IO) {
                        runCatching {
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
                    }
                    val loaded = (res as? LyricsResult.Found)?.lyrics
                    _currentLyrics.value = track.id.value to loaded
                }
        }
    }

    fun setOnboardingStep(step: Int) = settings.setOnboardingStep(step)

    fun completeOnboarding(name: String, genres: Set<String>, artists: Set<String>) {
        if (name.isNotBlank()) settings.setProfileName(name)
        settings.setFavoriteGenres(genres)
        settings.setFavoriteArtists(artists)
        settings.setOnboarded()
    }

    fun togglePlayPause() = playback.toggle()
    fun skipNext() = playback.next()
    fun skipPrevious() = playback.previous()
    fun toggleCurrentLike() {
        val track = playback.state.value.current ?: return
        viewModelScope.launch {
            library.setLiked(track, !isCurrentLiked.value)
        }
    }

    /**
     * Resolves an incoming shared song link (`?v=<songId>&t=<seconds>`) and starts playback
     * immediately, seeking to [SharedSongLink.startSeconds] when provided.
     */
    fun openSharedSong(link: SharedSongLink) {
        viewModelScope.launch(Dispatchers.IO) {
            playback.connect()
            val mediaId = MediaId(link.songId)
            val keyOnly = mediaId.key
            val src = sources.of(mediaId) ?: sources.primary
            val localMatch = runCatching {
                playback.state.value.queue.firstOrNull { it.id.value == link.songId || it.id.key == keyOnly }
                    ?: library.liked.let { null }
            }.getOrNull()
            val resolved = localMatch ?: runCatching {
                val searched = (src.searchSongs(keyOnly) as? Outcome.Ok)?.value?.items.orEmpty()
                searched.firstOrNull { it.id.value == link.songId || it.id.key == keyOnly }
                    ?: searched.firstOrNull()
            }.getOrNull()

            if (resolved != null) {
                playback.play(listOf(resolved), 0)
                val seekSec = link.startSeconds
                if (seekSec != null && seekSec > 0L) {
                    kotlinx.coroutines.delay(900L)
                    playback.seekTo(seekSec * 1_000L)
                }
            }
        }
    }
}
