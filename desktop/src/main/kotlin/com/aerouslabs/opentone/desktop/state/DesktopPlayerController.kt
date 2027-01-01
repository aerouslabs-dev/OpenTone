package com.aerouslabs.opentone.desktop.state

import com.aerouslabs.opentone.core.lyrics.BiniLyrics
import com.aerouslabs.opentone.core.lyrics.FileLyricsCache
import com.aerouslabs.opentone.core.lyrics.KuGou
import com.aerouslabs.opentone.core.lyrics.LrcParser
import com.aerouslabs.opentone.core.lyrics.LrcRed
import com.aerouslabs.opentone.core.lyrics.LrclibProvider
import com.aerouslabs.opentone.core.lyrics.Lyrics
import com.aerouslabs.opentone.core.lyrics.LyricsChain
import com.aerouslabs.opentone.core.lyrics.LyricsPlus
import com.aerouslabs.opentone.core.lyrics.LyricsRepository
import com.aerouslabs.opentone.core.lyrics.LyricsRequest
import com.aerouslabs.opentone.core.lyrics.LyricsResult
import com.aerouslabs.opentone.core.lyrics.Unison
import com.aerouslabs.opentone.core.lyrics.UrlConnectionLyricsHttp
import com.aerouslabs.opentone.desktop.ui.EqPresets
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.Request
import java.net.URLEncoder
import com.aerouslabs.opentone.core.model.FeedSection
import com.aerouslabs.opentone.core.model.Outcome
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.desktop.audio.AudioOutputDevice
import com.aerouslabs.opentone.desktop.audio.DesktopAudioEngine
import com.aerouslabs.opentone.desktop.audio.EnginePlaybackState
import com.aerouslabs.opentone.desktop.audio.createDesktopAudioEngine
import com.aerouslabs.opentone.desktop.theme.DesktopAccentColor
import com.aerouslabs.opentone.desktop.theme.DesktopThemeMode
import com.aerouslabs.opentone.desktop.theme.sanitizeDisplayText
import com.aerouslabs.opentone.desktop.ui.OnboardingStage
import com.aerouslabs.opentone.sources.youtube.YouTubeSource
import com.aerouslabs.opentone.sources.youtube.YouTubeStreamResolver
import com.aerouslabs.opentone.ytmusic.YouTubeMusic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.io.Closeable
import java.io.File
import java.time.LocalDate
import java.util.concurrent.TimeUnit

sealed interface DesktopLyricsState {
    data object Idle : DesktopLyricsState
    data object Loading : DesktopLyricsState
    data class Found(val lyrics: Lyrics, val creditName: String = "") : DesktopLyricsState
    data class Unavailable(val message: String) : DesktopLyricsState
}

enum class DesktopScreen(val label: String) {
    HOME("Home"),
    SEARCH("Search"),
    NOW_PLAYING("Now Playing"),
    LIBRARY("Library"),
    QUEUE("Queue"),
    EQUALIZER("Equalizer"),
    WRAPPED("Wrapped"),
    SETTINGS("Settings"),
    ABOUT("About"),
}

data class DesktopUiState(
    val showOnboarding: Boolean = true,
    val onboardingStage: OnboardingStage = OnboardingStage.SPLASH,
    val firstLaunchCompleted: Boolean = false,
    val firstLaunchDate: String = LocalDate.now().toString(),
    val screen: DesktopScreen = DesktopScreen.HOME,
    val themeMode: DesktopThemeMode = DesktopThemeMode.LIGHT,
    val accentColor: DesktopAccentColor = DesktopAccentColor.ORANGE,
    val reduceMotion: Boolean = false,
    val glowEnabled: Boolean = true,
    val localDisplayName: String = "Listener",
    val localAvatarIndex: Int = 0,
    val localAvatarPath: String? = null,
    val defaultVolume: Int = 80,
    val contentRegion: String = "US",
    val audioQuality: String = "High",
    val outputDeviceId: String = "",
    val outputDevices: List<AudioOutputDevice> = listOf(AudioOutputDevice("", "System Default")),
    val crossfadeSeconds: Int = 0,
    val autoplayEnabled: Boolean = true,
    val cacheSizeBytes: Long = 0L,
    val homeLoading: Boolean = false,
    val homeSections: List<FeedSection> = emptyList(),
    val homeError: String? = null,
    val searchQuery: String = "",
    val searchLoading: Boolean = false,
    val searchResults: List<Track> = emptyList(),
    val searchError: String? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val currentTrack: Track? = null,
    val resolvingStream: Boolean = false,
    val playbackError: String? = null,
    val focusSearchTrigger: Int = 0,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = 0,
    val lyricsSyncEnabled: Boolean = true,
    val lyricsState: DesktopLyricsState = DesktopLyricsState.Idle,
    val likedTracks: List<SavedTrackEntry> = emptyList(),
    val playlists: List<DesktopPlaylist> = emptyList(),
    val localFolders: List<String> = emptyList(),
    val localTracks: List<Track> = emptyList(),
    val eqEnabled: Boolean = false,
    val eqPreset: String = "Flat",
    val eqBands: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val downloads: List<DownloadedTrackEntry> = emptyList(),
    val downloadProgress: Map<String, Float> = emptyMap(),
    val updateState: DesktopUpdateState = DesktopUpdateState.Idle,
    val showUpdatePopup: Boolean = false,
    val wrappedSummary: WrappedSummary = DesktopStatsStore.computeSummary(DesktopListeningStats()),
)

class DesktopPlayerController(
    private val engine: DesktopAudioEngine = createDesktopAudioEngine(),
    autoLoadHome: Boolean = true,
    private val prefsStore: DesktopPreferencesStore? = DesktopPreferencesStore(),
    private val statsStore: DesktopStatsStore? = if (prefsStore != null) DesktopStatsStore() else null,
    private val libraryStore: DesktopLibraryStore? = if (prefsStore != null) DesktopLibraryStore() else null,
) : Closeable {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    private val ytMusic = YouTubeMusic()
    private val streamResolver = YouTubeStreamResolver(httpClient)
    private val source = YouTubeSource(ytMusic, streamResolver)
    private val downloadsManager = DesktopDownloadsManager(httpClient, source)
    private val updateChecker = DesktopUpdateChecker(httpClient)
    private val lyricsRepository: LyricsRepository by lazy {
        val http = UrlConnectionLyricsHttp("OpenToneDesktop/1.0 (+https://github.com/aerouslabs-dev/OpenTone)")
        val chain = LyricsChain(
            libraries = {
                listOf(
                    LrclibProvider(http),
                    LrcRed(http),
                    LyricsPlus(http),
                    Unison(http),
                    BiniLyrics(http),
                    KuGou(http),
                )
            },
        )
        val cacheDir = File(System.getProperty("java.io.tmpdir"), "opentone-desktop-lyrics").apply { mkdirs() }
        LyricsRepository(
            provider = chain,
            cache = FileLyricsCache(cacheDir),
            consent = { true },
            missTtlMs = 0L,
        )
    }

    private val _uiState = MutableStateFlow(DesktopUiState())
    val uiState: StateFlow<DesktopUiState> = _uiState.asStateFlow()
    val playbackState: StateFlow<EnginePlaybackState> = engine.state

    private var playJob: Job? = null
    private var searchJob: Job? = null
    private var lyricsJob: Job? = null
    private var listeningStats: DesktopListeningStats = statsStore?.load() ?: DesktopListeningStats()
    private var libraryData: DesktopLibraryData = libraryStore?.load() ?: DesktopLibraryData()
    private var lastTrackedTrackId: String? = null
    private var currentTrackSessionMs: Long = 0L
    private var lastHandledCompletionCount: Long = 0L

    init {
        if (prefsStore != null) {
            val prefs = prefsStore.load()
            val resolvedFirstDate = prefs.firstLaunchDate.ifBlank { LocalDate.now().toString() }
            _uiState.update {
                it.copy(
                    showOnboarding = true,
                    onboardingStage = OnboardingStage.SPLASH,
                    firstLaunchCompleted = prefs.firstLaunchCompleted,
                    firstLaunchDate = resolvedFirstDate,
                    themeMode = prefs.toThemeMode(),
                    accentColor = DesktopAccentColor.entries.firstOrNull { it.name == prefs.accentColor } ?: DesktopAccentColor.ORANGE,
                    reduceMotion = prefs.reduceMotion,
                    glowEnabled = prefs.glowEnabled,
                    localDisplayName = prefs.localDisplayName.ifBlank { "Listener" },
                    localAvatarIndex = prefs.localAvatarId,
                    localAvatarPath = prefs.localAvatarPath,
                    defaultVolume = prefs.defaultVolume.coerceIn(0, 100),
                    contentRegion = prefs.contentRegion.ifBlank { "US" },
                    audioQuality = prefs.audioQuality.ifBlank { "High" },
                    outputDeviceId = prefs.outputDeviceId,
                    crossfadeSeconds = prefs.crossfadeSeconds.coerceIn(0, 10),
                    autoplayEnabled = prefs.autoplayEnabled,
                    likedTracks = libraryData.likedTracks,
                    playlists = libraryData.playlists,
                    localFolders = libraryData.localFolders,
                    eqEnabled = prefs.eqEnabled,
                    eqPreset = prefs.eqPreset,
                    eqBands = if (prefs.eqBands.size == 5) prefs.eqBands else listOf(0f, 0f, 0f, 0f, 0f),
                    downloads = downloadsManager.load(),
                    wrappedSummary = DesktopStatsStore.computeSummary(listeningStats),
                )
            }
            engine.setVolume(prefs.defaultVolume.coerceIn(0, 100))
            engine.setOutputDevice(prefs.outputDeviceId)
            engine.setEqualizer(prefs.eqEnabled, if (prefs.eqBands.size == 5) prefs.eqBands else listOf(0f, 0f, 0f, 0f, 0f))
            if (prefs.firstLaunchDate.isBlank()) {
                persistPrefs()
            }
            refreshCacheSize()
            if (libraryData.localFolders.isNotEmpty()) {
                rescanLocalFolders()
            }
        }
        if (autoLoadHome) {
            loadHome()
            checkForUpdates(silent = true)
        }
        scope.launch {
            var tick = 0
            while (isActive) {
                engine.pollProgress()
                val completedCount = playbackState.value.trackCompletedCount
                if (completedCount > lastHandledCompletionCount) {
                    lastHandledCompletionCount = completedCount
                    onTrackEnded()
                }
                recordListeningTick(400L)
                tick++
                if (tick % 15 == 0) {
                    statsStore?.save(listeningStats)
                }
                delay(400)
            }
        }
    }

    private fun recordListeningTick(deltaMs: Long) {
        val track = _uiState.value.currentTrack ?: return
        if (!playbackState.value.isPlaying) return
        val id = track.id.value
        val today = LocalDate.now()
        val epochDay = today.toEpochDay()
        val year = today.year
        val artist = sanitizeDisplayText(track.artists.joinToString(", ") { it.name }).ifBlank { "Unknown Artist" }
        val isNewPlay = lastTrackedTrackId != id
        if (isNewPlay) {
            lastTrackedTrackId = id
            currentTrackSessionMs = 0L
        }
        currentTrackSessionMs += deltaMs

        val existing = listeningStats.records.indexOfFirst { it.trackId == id && it.year == year }
        val updatedList = listeningStats.records.toMutableList()
        if (existing >= 0) {
            val prev = updatedList[existing]
            updatedList[existing] = prev.copy(
                title = track.title,
                artist = artist,
                artworkUrl = track.artwork.url(240) ?: prev.artworkUrl,
                playCount = if (isNewPlay) prev.playCount + 1 else prev.playCount,
                totalPlayedMs = prev.totalPlayedMs + deltaMs,
                qualified30s = prev.qualified30s || currentTrackSessionMs >= 30_000L,
            )
        } else {
            updatedList.add(
                TrackPlayRecord(
                    trackId = id,
                    title = track.title,
                    artist = artist,
                    artworkUrl = track.artwork.url(240),
                    playCount = 1,
                    totalPlayedMs = deltaMs,
                    qualified30s = currentTrackSessionMs >= 30_000L,
                    year = year,
                ),
            )
        }
        val days = if (epochDay in listeningStats.activeEpochDays) {
            listeningStats.activeEpochDays
        } else {
            listeningStats.activeEpochDays + epochDay
        }
        listeningStats = listeningStats.copy(records = updatedList, activeEpochDays = days)
        _uiState.update { it.copy(wrappedSummary = DesktopStatsStore.computeSummary(listeningStats, today)) }
    }

    internal fun setPreviewData(sections: List<FeedSection>, currentTrack: Track?) {
        val tracks = sections.flatMap { it.items }.filterIsInstance<Track>()
        _uiState.update {
            it.copy(
                homeLoading = false,
                homeSections = sections,
                currentTrack = currentTrack,
                queue = tracks,
                currentIndex = tracks.indexOfFirst { t -> t.id == currentTrack?.id }.coerceAtLeast(0),
            )
        }
    }

    fun navigate(screen: DesktopScreen) {
        _uiState.update { it.copy(screen = screen) }
    }

    fun focusSearch() {
        _uiState.update { it.copy(screen = DesktopScreen.SEARCH, focusSearchTrigger = it.focusSearchTrigger + 1) }
    }

    fun setThemeMode(mode: DesktopThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        persistPrefs()
    }

    fun setReduceMotion(enabled: Boolean) {
        _uiState.update { it.copy(reduceMotion = enabled) }
        persistPrefs()
    }

    fun setGlowEnabled(enabled: Boolean) {
        _uiState.update { it.copy(glowEnabled = enabled) }
        persistPrefs()
    }

    fun advanceSplashToWelcome() {
        _uiState.update {
            if (it.showOnboarding && it.onboardingStage == OnboardingStage.SPLASH) {
                if (!it.firstLaunchCompleted) {
                    it.copy(onboardingStage = OnboardingStage.WELCOME)
                } else {
                    it.copy(showOnboarding = false)
                }
            } else {
                it
            }
        }
    }

    fun replayOnboarding() {
        _uiState.update {
            it.copy(
                showOnboarding = true,
                onboardingStage = OnboardingStage.WELCOME,
            )
        }
    }

    fun logout() {
        _uiState.update {
            it.copy(
                showOnboarding = true,
                onboardingStage = OnboardingStage.WELCOME,
                firstLaunchCompleted = false,
                localDisplayName = "Listener",
                localAvatarIndex = 0,
                localAvatarPath = null,
                screen = DesktopScreen.HOME,
            )
        }
        persistPrefs()
    }

    fun goToProfileSetup() {
        _uiState.update { it.copy(onboardingStage = OnboardingStage.PROFILE_SETUP) }
    }

    fun skipOnboarding() {
        _uiState.update { it.copy(showOnboarding = false, firstLaunchCompleted = true) }
        persistPrefs()
    }

    fun completeOnboarding(name: String, avatarId: Int, avatarPath: String?) {
        val cleanName = name.trim().ifBlank { "Listener" }
        _uiState.update {
            it.copy(
                showOnboarding = false,
                firstLaunchCompleted = true,
                localDisplayName = cleanName,
                localAvatarIndex = avatarId,
                localAvatarPath = avatarPath,
            )
        }
        persistPrefs()
    }

    fun setPreviewOnboarding(show: Boolean, stage: OnboardingStage = OnboardingStage.SPLASH) {
        _uiState.update { it.copy(showOnboarding = show, onboardingStage = stage) }
    }

    internal fun setPreviewWrapped(summary: WrappedSummary) {
        _uiState.update { it.copy(wrappedSummary = summary) }
    }

    internal fun setPreviewLyrics(state: DesktopLyricsState) {
        _uiState.update { it.copy(lyricsState = state) }
    }

    fun updateLocalProfile(name: String, avatarId: Int, avatarPath: String?) {
        val cleanName = name.trim().ifBlank { "Listener" }
        _uiState.update {
            it.copy(
                localDisplayName = cleanName,
                localAvatarIndex = avatarId,
                localAvatarPath = avatarPath,
            )
        }
        persistPrefs()
    }

    fun toggleShuffle() {
        _uiState.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _uiState.update { it.copy(repeatMode = (it.repeatMode + 1) % 3) }
    }

    fun toggleLyricsSync() {
        _uiState.update { it.copy(lyricsSyncEnabled = !it.lyricsSyncEnabled) }
    }

    fun setAccentColor(accent: DesktopAccentColor) {
        _uiState.update { it.copy(accentColor = accent) }
        persistPrefs()
    }

    fun setAudioQuality(quality: String) {
        _uiState.update { it.copy(audioQuality = quality) }
        persistPrefs()
    }

    fun setOutputDevice(deviceId: String) {
        _uiState.update { it.copy(outputDeviceId = deviceId) }
        engine.setOutputDevice(deviceId)
        persistPrefs()
    }

    fun refreshOutputDevices() {
        val list = engine.listOutputDevices()
        _uiState.update { it.copy(outputDevices = list) }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        _uiState.update { it.copy(crossfadeSeconds = seconds.coerceIn(0, 10)) }
        persistPrefs()
    }

    fun setAutoplayEnabled(enabled: Boolean) {
        _uiState.update { it.copy(autoplayEnabled = enabled) }
        persistPrefs()
    }

    fun refreshCacheSize() {
        scope.launch(Dispatchers.IO) {
            val lyricsDir = File(System.getProperty("java.io.tmpdir"), "opentone-desktop-lyrics")
            val nativeDir = File(System.getProperty("java.io.tmpdir"), "opentone-native")
            val size = folderSize(lyricsDir) + folderSize(nativeDir)
            _uiState.update { it.copy(cacheSizeBytes = size) }
        }
    }

    fun clearCache() {
        scope.launch(Dispatchers.IO) {
            val lyricsDir = File(System.getProperty("java.io.tmpdir"), "opentone-desktop-lyrics")
            runCatching { lyricsDir.deleteRecursively() }
            runCatching { lyricsDir.mkdirs() }
            refreshCacheSize()
        }
    }

    private fun folderSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return runCatching {
            dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }

    private fun persistPrefs() {
        val store = prefsStore ?: return
        val st = _uiState.value
        store.save(
            DesktopPreferences(
                firstLaunchCompleted = st.firstLaunchCompleted,
                firstLaunchDate = st.firstLaunchDate,
                localDisplayName = st.localDisplayName,
                localAvatarId = st.localAvatarIndex,
                localAvatarPath = st.localAvatarPath,
                themeMode = st.themeMode.name,
                accentColor = st.accentColor.name,
                reduceMotion = st.reduceMotion,
                glowEnabled = st.glowEnabled,
                defaultVolume = st.defaultVolume,
                contentRegion = st.contentRegion,
                audioQuality = st.audioQuality,
                outputDeviceId = st.outputDeviceId,
                crossfadeSeconds = st.crossfadeSeconds,
                autoplayEnabled = st.autoplayEnabled,
                eqEnabled = st.eqEnabled,
                eqPreset = st.eqPreset,
                eqBands = st.eqBands,
            ),
        )
    }

    fun cycleThemeMode() {
        val next = when (_uiState.value.themeMode) {
            DesktopThemeMode.LIGHT -> DesktopThemeMode.DARK
            DesktopThemeMode.DARK -> DesktopThemeMode.BLACK_GLASS
            DesktopThemeMode.BLACK_GLASS -> DesktopThemeMode.SYSTEM
            DesktopThemeMode.SYSTEM -> DesktopThemeMode.LIGHT
        }
        setThemeMode(next)
    }

    fun loadHome() {
        scope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(homeLoading = true, homeError = null) }
            when (val res = source.home()) {
                is Outcome.Ok -> _uiState.update {
                    it.copy(homeLoading = false, homeSections = res.value.sections, homeError = null)
                }
                is Outcome.Err -> _uiState.update {
                    it.copy(homeLoading = false, homeError = "Could not load Home feed (${res.error}).")
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun submitSearch(query: String = _uiState.value.searchQuery) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        searchJob?.cancel()
        searchJob = scope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(searchLoading = true, searchError = null) }
            when (val res = source.searchSongs(trimmed, null)) {
                is Outcome.Ok -> _uiState.update {
                    it.copy(searchLoading = false, searchResults = res.value.items, searchError = null)
                }
                is Outcome.Err -> _uiState.update {
                    it.copy(searchLoading = false, searchError = "Search failed (${res.error}).")
                }
            }
        }
    }

    fun playTrack(track: Track, queueContext: List<Track> = listOf(track)) {
        val list = if (queueContext.any { it.id == track.id }) queueContext else listOf(track) + queueContext
        val idx = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        _uiState.update {
            it.copy(
                queue = list,
                currentIndex = idx,
                currentTrack = track,
                resolvingStream = true,
                playbackError = null,
            )
        }
        fetchLyricsForTrack(track)
        playJob?.cancel()
        playJob = scope.launch(Dispatchers.IO) {
            if (track.id.value.startsWith("local:")) {
                val file = File(track.id.value.removePrefix("local:"))
                if (!file.isFile) {
                    _uiState.update { it.copy(resolvingStream = false, playbackError = "Local file not found.") }
                } else {
                    _uiState.update { it.copy(resolvingStream = false, playbackError = null) }
                    engine.loadAndPlay(file.toURI().toString(), emptyMap())
                }
                return@launch
            }
            val useEfficient = _uiState.value.audioQuality.equals("Low", ignoreCase = true) ||
                _uiState.value.audioQuality.equals("Medium", ignoreCase = true)
            when (val streamOutcome = source.stream(track.id, efficient = useEfficient)) {
                is Outcome.Ok -> {
                    val stream = streamOutcome.value
                    _uiState.update { it.copy(resolvingStream = false, playbackError = null) }
                    engine.loadAndPlay(stream.url, stream.headers)
                    refreshOutputDevices()
                }
                is Outcome.Err -> {
                    _uiState.update {
                        it.copy(
                            resolvingStream = false,
                            playbackError = "Could not load stream for ${track.title} (${streamOutcome.error}).",
                        )
                    }
                }
            }
        }
    }

    fun retryLyrics() {
        _uiState.value.currentTrack?.let(::fetchLyricsForTrack)
    }

    private fun fetchLyricsForTrack(track: Track) {
        lyricsJob?.cancel()
        val rawArtist = track.artists.firstOrNull()?.name?.trim().orEmpty()
        val cleanedTitle = cleanTrackTitle(track.title)
        val (titleForSearch, artistForSearch) = if (rawArtist.isBlank() && cleanedTitle.contains(" - ")) {
            val parts = cleanedTitle.split(" - ", limit = 2)
            parts[1].trim() to parts[0].trim()
        } else {
            cleanedTitle to rawArtist
        }
        val effectiveDuration = track.durationMs ?: playbackState.value.durationMs.takeIf { it > 0L }
        _uiState.update { it.copy(lyricsState = DesktopLyricsState.Loading) }
        lyricsJob = scope.launch(Dispatchers.IO) {
            val next = if (artistForSearch.isNotBlank()) {
                val req = LyricsRequest(
                    key = track.id.value,
                    title = titleForSearch,
                    artist = artistForSearch,
                    durationMs = effectiveDuration,
                )
                when (val res = lyricsRepository.lyrics(req)) {
                    is LyricsResult.Found -> DesktopLyricsState.Found(res.lyrics, res.provider.name)
                    else -> searchLrclibFallback(titleForSearch, artistForSearch)
                        ?: when (res) {
                            LyricsResult.Offline -> DesktopLyricsState.Unavailable("Offline — connect to fetch lyrics.")
                            is LyricsResult.RateLimited -> DesktopLyricsState.Unavailable("Lyrics provider busy — try again shortly.")
                            else -> DesktopLyricsState.Unavailable("No lyrics found for ${track.title}.")
                        }
                }
            } else {
                searchLrclibFallback(titleForSearch, "")
                    ?: DesktopLyricsState.Unavailable("No lyrics found for ${track.title}.")
            }
            _uiState.update { state ->
                if (state.currentTrack?.id == track.id) state.copy(lyricsState = next) else state
            }
        }
    }

    private fun cleanTrackTitle(raw: String): String =
        raw.replace(Regex("""\s*[\[(](official|lyric|music|audio|video|hd|4k|visualizer|remastered)[^\])]*[\])]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\(feat\.[^)]*\)""", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { raw }

    private fun searchLrclibFallback(title: String, artist: String): DesktopLyricsState.Found? {
        val q = listOf(title, artist).filter { it.isNotBlank() }.joinToString(" ").trim()
        if (q.isEmpty()) return null
        val url = "https://lrclib.net/api/search?q=${URLEncoder.encode(q, "UTF-8")}"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "OpenToneDesktop/1.0 (+https://github.com/aerouslabs-dev/OpenTone)")
            .build()
        return runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                val arr = Json.parseToJsonElement(body).jsonArray
                for (el in arr) {
                    val obj = el.jsonObject
                    val syncedRaw = obj["syncedLyrics"]?.jsonPrimitive?.contentOrNull
                    val synced = LrcParser.synced(syncedRaw)
                    if (synced != null) {
                        return@runCatching DesktopLyricsState.Found(synced, "LRCLIB")
                    }
                }
                for (el in arr) {
                    val obj = el.jsonObject
                    val plainRaw = obj["plainLyrics"]?.jsonPrimitive?.contentOrNull
                    val plain = LrcParser.plain(plainRaw)
                    if (plain != null) {
                        return@runCatching DesktopLyricsState.Found(plain, "LRCLIB")
                    }
                }
                null
            }
        }.getOrNull()
    }

    fun setEqEnabled(enabled: Boolean) {
        _uiState.update { it.copy(eqEnabled = enabled) }
        engine.setEqualizer(enabled, _uiState.value.eqBands)
        persistPrefs()
    }

    fun selectEqPreset(presetName: String) {
        val bands = EqPresets[presetName] ?: listOf(0f, 0f, 0f, 0f, 0f)
        val enable = presetName != "Flat" || _uiState.value.eqEnabled
        _uiState.update { it.copy(eqEnabled = enable, eqPreset = presetName, eqBands = bands) }
        engine.setEqualizer(enable, bands)
        persistPrefs()
    }

    fun setEqBand(index: Int, gainDb: Float) {
        val current = _uiState.value.eqBands.toMutableList()
        if (index !in current.indices) return
        current[index] = gainDb.coerceIn(-12f, 12f)
        _uiState.update { it.copy(eqEnabled = true, eqPreset = "Custom", eqBands = current) }
        engine.setEqualizer(true, current)
        persistPrefs()
    }

    fun downloadTrack(track: Track) {
        val id = track.id.value
        if (id.startsWith("local:") || _uiState.value.downloadProgress.containsKey(id)) return
        _uiState.update { it.copy(downloadProgress = it.downloadProgress + (id to 0.05f)) }
        scope.launch(Dispatchers.IO) {
            val res = downloadsManager.downloadTrack(track) { p ->
                _uiState.update { it.copy(downloadProgress = it.downloadProgress + (id to p)) }
            }
            res.onSuccess { entry ->
                val updated = (_uiState.value.downloads.filterNot { it.trackId == id } + entry)
                downloadsManager.save(updated)
                _uiState.update {
                    it.copy(
                        downloads = updated,
                        downloadProgress = it.downloadProgress - id,
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        downloadProgress = it.downloadProgress - id,
                        playbackError = "Download failed: ${err.message}",
                    )
                }
            }
        }
    }

    fun deleteDownload(trackId: String) {
        val target = _uiState.value.downloads.firstOrNull { it.trackId == trackId }
        if (target != null) {
            runCatching { File(target.filePath).delete() }
        }
        val updated = _uiState.value.downloads.filterNot { it.trackId == trackId }
        downloadsManager.save(updated)
        _uiState.update { it.copy(downloads = updated) }
    }

    private var preMuteVolume: Int = 80
    fun toggleMute() {
        val cur = playbackState.value.volumePercent
        if (cur > 0) {
            preMuteVolume = cur
            setVolume(0)
        } else {
            setVolume(preMuteVolume.coerceAtLeast(25))
        }
    }

    fun checkForUpdates(silent: Boolean = false) {
        if (!silent) {
            _uiState.update { it.copy(updateState = DesktopUpdateState.Checking) }
        }
        scope.launch {
            val result = updateChecker.checkForUpdate()
            if (!silent || result is DesktopUpdateState.Available) {
                _uiState.update { it.copy(updateState = result, showUpdatePopup = result is DesktopUpdateState.Available) }
            }
        }
    }

    fun dismissUpdatePopup() {
        _uiState.update { it.copy(showUpdatePopup = false) }
    }

    fun downloadUpdate(info: DesktopUpdateInfo) {
        _uiState.update { it.copy(updateState = DesktopUpdateState.Downloading(info, 0.05f), showUpdatePopup = true) }
        scope.launch {
            val res = updateChecker.downloadAndVerify(info) { p ->
                _uiState.update { it.copy(updateState = DesktopUpdateState.Downloading(info, p)) }
            }
            res.onSuccess { (file, sha) ->
                _uiState.update {
                    it.copy(updateState = DesktopUpdateState.ReadyToInstall(info, file, sha), showUpdatePopup = true)
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(updateState = DesktopUpdateState.Error(err.message ?: "Update failed"), showUpdatePopup = true)
                }
            }
        }
    }

    fun installDownloadedUpdate(file: File) {
        runCatching {
            if (java.awt.Desktop.isDesktopSupported()) {
                java.awt.Desktop.getDesktop().open(file)
            } else {
                ProcessBuilder(file.absolutePath).start()
            }
        }
    }

    fun toggleLike(track: Track) {
        val id = track.id.value
        val existing = libraryData.likedTracks.any { it.id == id }
        val updated = if (existing) {
            libraryData.likedTracks.filterNot { it.id == id }
        } else {
            listOf(SavedTrackEntry.fromTrack(track)) + libraryData.likedTracks
        }
        libraryData = libraryData.copy(likedTracks = updated)
        libraryStore?.save(libraryData)
        _uiState.update { it.copy(likedTracks = updated) }
    }

    fun createPlaylist(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val updated = libraryData.playlists + DesktopPlaylist(name = clean)
        libraryData = libraryData.copy(playlists = updated)
        libraryStore?.save(libraryData)
        _uiState.update { it.copy(playlists = updated) }
    }

    fun renamePlaylist(playlistId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        val updated = libraryData.playlists.map { pl ->
            if (pl.id == playlistId) pl.copy(name = clean) else pl
        }
        libraryData = libraryData.copy(playlists = updated)
        libraryStore?.save(libraryData)
        _uiState.update { it.copy(playlists = updated) }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        val updated = libraryData.playlists.map { pl ->
            if (pl.id == playlistId) pl.copy(tracks = pl.tracks.filterNot { it.id == trackId }) else pl
        }
        libraryData = libraryData.copy(playlists = updated)
        libraryStore?.save(libraryData)
        _uiState.update { it.copy(playlists = updated) }
    }

    fun removeLocalFolder(path: String) {
        val updated = libraryData.localFolders.filterNot { it == path }
        libraryData = libraryData.copy(localFolders = updated)
        libraryStore?.save(libraryData)
        _uiState.update { it.copy(localFolders = updated) }
        rescanLocalFolders()
    }

    fun deletePlaylist(playlistId: String) {
        val updated = libraryData.playlists.filterNot { it.id == playlistId }
        libraryData = libraryData.copy(playlists = updated)
        libraryStore?.save(libraryData)
        _uiState.update { it.copy(playlists = updated) }
    }

    fun addTrackToPlaylist(playlistId: String, track: Track) {
        val entry = SavedTrackEntry.fromTrack(track)
        val updated = libraryData.playlists.map { pl ->
            if (pl.id == playlistId && pl.tracks.none { it.id == entry.id }) {
                pl.copy(tracks = pl.tracks + entry)
            } else {
                pl
            }
        }
        libraryData = libraryData.copy(playlists = updated)
        libraryStore?.save(libraryData)
        _uiState.update { it.copy(playlists = updated) }
    }

    fun addLocalFolder(path: String) {
        if (path in libraryData.localFolders) return
        val updated = libraryData.localFolders + path
        libraryData = libraryData.copy(localFolders = updated)
        libraryStore?.save(libraryData)
        _uiState.update { it.copy(localFolders = updated) }
        rescanLocalFolders()
    }

    fun rescanLocalFolders() {
        val store = libraryStore ?: return
        val folders = libraryData.localFolders
        scope.launch(Dispatchers.IO) {
            val scanned = store.scanLocalFolders(folders)
            _uiState.update { it.copy(localTracks = scanned) }
        }
    }

    fun shuffleQueue() {
        val st = _uiState.value
        if (st.queue.size <= 1) return
        val current = st.currentTrack
        val rest = st.queue.filter { it.id != current?.id }.shuffled()
        val nextQueue = if (current != null) listOf(current) + rest else rest
        _uiState.update { it.copy(queue = nextQueue, currentIndex = if (current != null) 0 else -1) }
    }

    fun clearQueue() {
        _uiState.update { it.copy(queue = emptyList(), currentIndex = -1) }
    }

    fun moveQueueItem(from: Int, to: Int) {
        val q = _uiState.value.queue.toMutableList()
        if (from !in q.indices || to !in q.indices || from == to) return
        val item = q.removeAt(from)
        q.add(to, item)
        val curId = _uiState.value.currentTrack?.id
        _uiState.update { it.copy(queue = q, currentIndex = q.indexOfFirst { t -> t.id == curId }) }
    }

    fun removeFromQueue(index: Int) {
        val q = _uiState.value.queue.toMutableList()
        if (index !in q.indices) return
        q.removeAt(index)
        val curId = _uiState.value.currentTrack?.id
        _uiState.update { it.copy(queue = q, currentIndex = q.indexOfFirst { t -> t.id == curId }) }
    }

    fun togglePlayPause() {
        val track = _uiState.value.currentTrack ?: return
        val pb = playbackState.value
        if (!pb.engineAvailable) {
            _uiState.update { it.copy(playbackError = pb.errorMessage ?: "Audio engine unavailable.") }
            return
        }
        if (pb.durationMs <= 0L && !pb.isPlaying && !_uiState.value.resolvingStream) {
            playTrack(track, _uiState.value.queue)
        } else {
            engine.setPaused(pb.isPlaying)
        }
    }

    internal fun onTrackEnded() {
        val st = _uiState.value
        val current = st.currentTrack ?: return
        if (st.queue.isEmpty()) return
        if (st.repeatMode == 2) {
            playTrack(current, st.queue)
            return
        }
        if (!st.autoplayEnabled) return
        val nextIdx = resolveNextIndex(st, wrapOnRepeatAll = true)
        if (nextIdx != null) {
            playTrack(st.queue[nextIdx], st.queue)
        }
    }

    private fun resolveNextIndex(st: DesktopUiState, wrapOnRepeatAll: Boolean): Int? {
        if (st.queue.isEmpty()) return null
        if (st.shuffleEnabled && st.queue.size > 1) {
            val candidates = st.queue.indices.filter { it != st.currentIndex }
            return candidates.random()
        }
        val candidate = st.currentIndex + 1
        return when {
            candidate in st.queue.indices -> candidate
            wrapOnRepeatAll && st.repeatMode == 1 -> 0
            else -> null
        }
    }

    fun nextTrack() {
        val st = _uiState.value
        val nextIdx = resolveNextIndex(st, wrapOnRepeatAll = true) ?: return
        playTrack(st.queue[nextIdx], st.queue)
    }

    fun previousTrack() {
        val st = _uiState.value
        if (st.queue.isEmpty()) return
        if (playbackState.value.positionMs > 4_000L) {
            engine.seekToMs(0L)
            return
        }
        val prevIdx = when {
            st.currentIndex - 1 >= 0 -> st.currentIndex - 1
            st.repeatMode == 1 -> st.queue.lastIndex
            else -> 0
        }
        playTrack(st.queue[prevIdx], st.queue)
    }

    fun seekToMs(positionMs: Long) {
        engine.seekToMs(positionMs)
    }

    fun adjustVolume(deltaPercent: Int) {
        engine.setVolume(playbackState.value.volumePercent + deltaPercent)
    }

    fun setVolume(volumePercent: Int) {
        engine.setVolume(volumePercent)
    }

    override fun close() {
        statsStore?.save(listeningStats)
        scope.cancel()
        engine.close()
    }
}
