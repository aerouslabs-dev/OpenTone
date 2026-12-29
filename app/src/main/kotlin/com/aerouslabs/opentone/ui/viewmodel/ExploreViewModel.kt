package com.aerouslabs.opentone.ui.viewmodel

import kotlinx.coroutines.sync.withLock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aerouslabs.opentone.core.data.Library
import com.aerouslabs.opentone.core.data.LocalPlaylist
import com.aerouslabs.opentone.core.data.Played
import com.aerouslabs.opentone.core.data.PlaylistSnapshots
import com.aerouslabs.opentone.core.data.Settings
import com.aerouslabs.opentone.core.data.SourceManager
import com.aerouslabs.opentone.core.model.Album
import com.aerouslabs.opentone.core.model.Artist
import com.aerouslabs.opentone.core.model.ArtistArtProvider
import com.aerouslabs.opentone.core.model.FeedFilter
import com.aerouslabs.opentone.core.model.FeedSection
import com.aerouslabs.opentone.core.model.MediaEntity
import com.aerouslabs.opentone.core.model.MediaKind
import com.aerouslabs.opentone.core.model.Outcome
import com.aerouslabs.opentone.core.model.PlaybackStatus
import com.aerouslabs.opentone.core.model.Playlist
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.player.Downloads
import com.aerouslabs.opentone.player.PlaybackConnection
import com.aerouslabs.opentone.sources.local.LocalSource
import com.aerouslabs.opentone.ui.common.explain
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

enum class ExploreFilterKind { ALL, ON_DEVICE, REMOTE }

data class ExploreFilterChip(
    val id: String,
    val label: String,
    val kind: ExploreFilterKind,
    val remoteFilter: FeedFilter? = null,
)

data class ExploreUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
    val isSearching: Boolean = false,
    val filterChips: List<ExploreFilterChip> = listOf(
        ExploreFilterChip("all", "All", ExploreFilterKind.ALL),
        ExploreFilterChip("local", "On Device", ExploreFilterKind.ON_DEVICE),
    ),
    val selectedFilterId: String = "all",
    val featuredTracks: List<Track> = emptyList(),
    val localTracks: List<Track> = emptyList(),
    val newAlbums: List<MediaEntity> = emptyList(),
    val featuredBanner: MediaEntity? = null,
    val popularPlaylists: List<Playlist> = emptyList(),
    val monthlyRankings: List<MediaEntity> = emptyList(),
    val searchTracks: List<Track> = emptyList(),
    val searchCollections: List<MediaEntity> = emptyList(),
    val playingTrackId: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val likedIds: Set<String> = emptySet(),
    val downloadedIds: Set<String> = emptySet(),
    val downloadingIds: Set<String> = emptySet(),
    val recentHistory: List<Played> = emptyList(),
    val profileName: String? = null,
    val profileAvatarPath: String? = null,
    val favoriteArtists: Set<String> = emptySet(),
    val artistImages: Map<String, String> = emptyMap(),
    val favoriteGenres: Set<String> = emptySet(),
    val hasLocalPermission: Boolean = false,
    val reduceMotion: Boolean = false,
    val incognitoMode: Boolean = false,
    val playlists: List<LocalPlaylist> = emptyList(),
) {
    val visibleTracks: List<Track>
        get() = when {
            isSearchActive && searchQuery.isNotBlank() -> searchTracks
            selectedFilterId == "local" -> localTracks
            featuredTracks.isNotEmpty() -> featuredTracks
            else -> localTracks
        }
}

@HiltViewModel
class ExploreViewModel @Inject constructor(
    private val sources: SourceManager,
    private val local: LocalSource,
    private val library: Library,
    private val downloads: Downloads,
    private val snapshots: PlaylistSnapshots,
    private val playback: PlaybackConnection,
    private val settings: Settings,
    private val artistArt: ArtistArtProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ExploreUiState(hasLocalPermission = local.hasPermission()),
    )
    val uiState: StateFlow<ExploreUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var lastActionMs = 0L
    private val safeHandler = CoroutineExceptionHandler { _, throwable ->
        _uiState.update { it.copy(isLoading = false, isSearching = false, errorMessage = throwable.message ?: "Connection interrupted") }
    }

    init {
        if (local.hasPermission()) {
            local.refresh()
        }
        viewModelScope.launch {
            combine(
                playback.state,
                local.songs.map { list -> list.orEmpty().map { it.track } },
                library.likedIds,
                settings.reduceMotion,
                downloads.entries,
                library.history(120),
                settings.profileName,
                settings.favoriteArtists,
                settings.favoriteGenres,
                settings.incognitoMode,
                library.playlists,
                settings.profileAvatarPath,
            ) { values ->
                val pb = values[0] as com.aerouslabs.opentone.core.model.PlaybackState
                @Suppress("UNCHECKED_CAST")
                val localList = values[1] as List<Track>
                @Suppress("UNCHECKED_CAST")
                val liked = values[2] as Set<String>
                val reduce = values[3] as Boolean
                @Suppress("UNCHECKED_CAST")
                val keptMap = values[4] as Map<com.aerouslabs.opentone.core.model.MediaId, Downloads.Entry>
                @Suppress("UNCHECKED_CAST")
                val history = values[5] as List<Played>
                val name = values[6] as String?
                @Suppress("UNCHECKED_CAST")
                val favArtists = values[7] as Set<String>
                @Suppress("UNCHECKED_CAST")
                val favGenres = values[8] as Set<String>
                val incognito = values[9] as Boolean
                @Suppress("UNCHECKED_CAST")
                val playlists = values[10] as List<LocalPlaylist>
                val avatarPath = values[11] as String?
                val dlIds = keptMap.values.filter { it.status == Downloads.Status.Kept }.map { it.track.id.value }.toSet()
                val activeDlIds = keptMap.values.filter {
                    it.status == Downloads.Status.Keeping || it.status == Downloads.Status.Queued
                }.map { it.track.id.value }.toSet()
                _uiState.update { state ->
                    state.copy(
                        localTracks = localList,
                        playingTrackId = pb.current?.id?.value,
                        isPlaying = pb.isPlaying,
                        isBuffering = pb.status == PlaybackStatus.LOADING || pb.status == PlaybackStatus.BUFFERING || pb.status == PlaybackStatus.SEEKING,
                        likedIds = liked,
                        downloadedIds = dlIds,
                        downloadingIds = activeDlIds,
                        recentHistory = history,
                        profileName = name,
                        profileAvatarPath = avatarPath,
                        favoriteArtists = favArtists,
                        favoriteGenres = favGenres,
                        hasLocalPermission = local.hasPermission(),
                        reduceMotion = reduce,
                        incognitoMode = incognito,
                        playlists = playlists,
                    )
                }
            }.flowOn(Dispatchers.Default)
                .catch { /* Keep previous UI state if a background flow transiently errors */ }
                .collect {}
        }
        viewModelScope.launch(Dispatchers.IO) {
            settings.favoriteArtists.collect { names ->
                if (names.isEmpty()) return@collect
                val missing = names.take(12).filter { it.trim().lowercase() !in _uiState.value.artistImages }
                if (missing.isEmpty()) return@collect
                val resolved = coroutineScope {
                    missing.map { name ->
                        async {
                            val key = name.trim().lowercase()
                            val portrait = runCatching {
                                kotlinx.coroutines.withTimeoutOrNull(4_500L) {
                                    artistArt.find("home:$key", name, emptyList())?.picture?.url(360)
                                        ?: (sources.primary.search("$name artist") as? Outcome.Ok)
                                            ?.value?.items?.filterIsInstance<Artist>()
                                            ?.firstOrNull { !it.artwork.isEmpty }
                                            ?.artwork?.url(360)
                                }
                            }.getOrNull()
                            if (!portrait.isNullOrBlank()) key to portrait else null
                        }
                    }.awaitAll().filterNotNull().toMap()
                }
                if (resolved.isNotEmpty()) {
                    _uiState.update { it.copy(artistImages = it.artistImages + resolved) }
                }
            }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch(safeHandler) {
            _uiState.update { it.copy(isLoading = it.featuredTracks.isEmpty(), errorMessage = null) }
            if (local.hasPermission()) {
                launch(Dispatchers.IO) { runCatching { local.refresh() } }
            }
            var homeOutcome: Outcome<com.aerouslabs.opentone.core.model.Feed>? = null
            var exploreOutcome: Outcome<com.aerouslabs.opentone.core.model.Explore>? = null
            var chartsOutcome: Outcome<com.aerouslabs.opentone.core.model.Charts>? = null
            var popOutcome: Outcome<com.aerouslabs.opentone.core.model.Page<Track>>? = null
            val emitMutex = kotlinx.coroutines.sync.Mutex()

            suspend fun publishIncremental(finalPass: Boolean) {
                val homeFeed = (homeOutcome as? Outcome.Ok)?.value
                val exploreFeed = (exploreOutcome as? Outcome.Ok)?.value
                val chartsFeed = (chartsOutcome as? Outcome.Ok)?.value
                val popPage = (popOutcome as? Outcome.Ok)?.value

                val computed = withContext(Dispatchers.Default) {
                    val allSections = buildList {
                        chartsFeed?.sections?.let(::addAll)
                        homeFeed?.sections?.let(::addAll)
                        exploreFeed?.sections?.let(::addAll)
                    }

                    val favArtists = settings.favoriteArtists.value
                    val favGenres = settings.favoriteGenres.value
                    val popTracks = popPage?.items.orEmpty()
                        .filterIsInstance<Track>()
                        .filter { isPopularMusicTrack(it) }
                    val rawTracks = (popTracks + extractTracks(allSections))
                        .distinctBy { it.id }
                        .take(40)

                    val ranked = rawTracks.sortedByDescending { t ->
                        val artScore = if (!t.artwork.isEmpty) 10 else 0
                        val playsScore = if (!t.plays.isNullOrBlank()) 4 else 0
                        val artistBoost = if (t.artists.any { a -> favArtists.any { f -> a.name.contains(f, ignoreCase = true) } }) 6 else 0
                        val text = "${t.title} ${t.album?.title.orEmpty()}".lowercase()
                        val genreBoost = if (favGenres.any { g -> g.lowercase() in text }) 2 else 0
                        artScore + playsScore + artistBoost + genreBoost
                    }
                    // Interleave by primary artist & album cover so consecutive Popular Today tiles show varied art
                    val tracks = diversifyTracks(ranked)
                    val playlists = extractPlaylists(allSections)
                    val rankings = extractRankings(allSections)
                    val albums = extractNewAlbums(allSections, playlists, rankings)
                    val banner = extractFeaturedBanner(allSections, albums, tracks)
                    val remoteFilters = homeFeed?.filters.orEmpty().take(6).map { f ->
                        ExploreFilterChip(
                            id = "remote:${f.destination.key}:${f.title}",
                            label = f.title,
                            kind = ExploreFilterKind.REMOTE,
                            remoteFilter = f,
                        )
                    }
                    Triple(tracks, Triple(playlists, rankings, albums), Triple(banner, remoteFilters, allSections.isEmpty()))
                }

                if (finalPass && computed.third.third && homeOutcome is Outcome.Err && computed.first.isEmpty()) {
                    val explained = (homeOutcome as Outcome.Err).error.explain()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "${explained.title}: ${explained.body}",
                        )
                    }
                    return
                }

                val hasContent = computed.first.isNotEmpty() || computed.second.third.isNotEmpty() || computed.second.first.isNotEmpty()
                if (!finalPass && !hasContent) return

                _uiState.update { state ->
                    val existingTracks = state.featuredTracks
                    val nextTracks = if (existingTracks.isEmpty()) {
                        computed.first
                    } else if (finalPass) {
                        val existingIds = existingTracks.mapTo(HashSet(existingTracks.size)) { it.id }
                        existingTracks + computed.first.filter { it.id !in existingIds }
                    } else {
                        existingTracks
                    }
                    state.copy(
                        isLoading = !finalPass && nextTracks.isEmpty() && state.newAlbums.isEmpty() && state.popularPlaylists.isEmpty(),
                        errorMessage = null,
                        filterChips = if (state.filterChips.size > 2 && !finalPass) {
                            state.filterChips
                        } else {
                            listOf(
                                ExploreFilterChip("all", "All", ExploreFilterKind.ALL),
                                ExploreFilterChip("local", "On Device", ExploreFilterKind.ON_DEVICE),
                            ) + computed.third.second
                        },
                        featuredTracks = nextTracks,
                        popularPlaylists = state.popularPlaylists.ifEmpty { computed.second.first },
                        monthlyRankings = state.monthlyRankings.ifEmpty { computed.second.second },
                        newAlbums = state.newAlbums.ifEmpty { computed.second.third },
                        featuredBanner = state.featuredBanner ?: computed.third.first,
                    )
                }
            }

            coroutineScope {
                launch(Dispatchers.IO) {
                    homeOutcome = kotlinx.coroutines.withTimeoutOrNull(6_000L) {
                        runCatching { sources.primary.home() }.getOrNull()
                    }
                    emitMutex.withLock { publishIncremental(finalPass = false) }
                }
                launch(Dispatchers.IO) {
                    popOutcome = kotlinx.coroutines.withTimeoutOrNull(5_500L) {
                        runCatching { sources.primary.searchSongs("Top Global Hits Pop Music") }.getOrNull()
                    }
                    emitMutex.withLock { publishIncremental(finalPass = false) }
                }
                launch(Dispatchers.IO) {
                    chartsOutcome = kotlinx.coroutines.withTimeoutOrNull(6_000L) {
                        runCatching { sources.primary.charts(null) }.getOrNull()
                    }
                }
                launch(Dispatchers.IO) {
                    exploreOutcome = kotlinx.coroutines.withTimeoutOrNull(6_000L) {
                        runCatching { sources.primary.explore() }.getOrNull()
                    }
                }
            }
            emitMutex.withLock { publishIncremental(finalPass = true) }
        }
    }

    fun selectFilter(chipId: String) {
        val chip = _uiState.value.filterChips.firstOrNull { it.id == chipId } ?: return
        _uiState.update { it.copy(selectedFilterId = chipId) }
        when (chip.kind) {
            ExploreFilterKind.ALL -> refresh()
            ExploreFilterKind.ON_DEVICE -> {
                if (local.hasPermission()) local.refresh()
            }
            ExploreFilterKind.REMOTE -> {
                val remote = chip.remoteFilter ?: return
                viewModelScope.launch(safeHandler) {
                    _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                    when (val res = sources.primary.filter(remote)) {
                        is Outcome.Ok -> {
                            val sections = res.value.sections
                            val nextTracks = extractTracks(sections)
                            val nextPlaylists = extractPlaylists(sections).ifEmpty { _uiState.value.popularPlaylists }
                            val nextAlbums = extractNewAlbums(sections, nextPlaylists, _uiState.value.monthlyRankings)
                            val nextBanner = extractFeaturedBanner(sections, nextAlbums, nextTracks)
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    featuredTracks = nextTracks,
                                    newAlbums = nextAlbums.ifEmpty { it.newAlbums },
                                    featuredBanner = nextBanner ?: it.featuredBanner,
                                    popularPlaylists = nextPlaylists,
                                )
                            }
                        }
                        is Outcome.Err -> {
                            val explained = res.error.explain()
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    errorMessage = "${explained.title}: ${explained.body}",
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun setSearchActive(active: Boolean) {
        _uiState.update {
            it.copy(
                isSearchActive = active,
                searchQuery = if (active) it.searchQuery else "",
                searchTracks = if (active) it.searchTracks else emptyList(),
                searchCollections = if (active) it.searchCollections else emptyList(),
            )
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(isSearching = false, searchTracks = emptyList(), searchCollections = emptyList()) }
            return
        }
        // Instant local/featured filter while remote search runs
        val instantMatches = (_uiState.value.featuredTracks + _uiState.value.localTracks)
            .distinctBy { it.id }
            .filter { t ->
                t.title.contains(trimmed, ignoreCase = true) ||
                    t.artistLine.contains(trimmed, ignoreCase = true) ||
                    (t.album?.title?.contains(trimmed, ignoreCase = true) == true)
            }
        _uiState.update { it.copy(searchTracks = instantMatches, isSearching = true) }
        searchJob = viewModelScope.launch(safeHandler) {
            delay(300)
            val localMatches = (local.search(trimmed) as? Outcome.Ok)?.value?.items.orEmpty()
                .filterIsInstance<Track>()
            val remoteMixed = (sources.primary.search(trimmed) as? Outcome.Ok)?.value?.items.orEmpty()
            val remoteSongs = (sources.primary.searchSongs(trimmed) as? Outcome.Ok)?.value?.items.orEmpty()
            val mergedTracks = (instantMatches + localMatches + remoteSongs + remoteMixed.filterIsInstance<Track>())
                .distinctBy { it.id }
            val collections = remoteMixed.filter { it is Playlist || it is Album || it is Artist }
            _uiState.update {
                it.copy(
                    isSearching = false,
                    searchTracks = mergedTracks,
                    searchCollections = collections,
                )
            }
        }
    }

    fun onTrackPlayClick(track: Track, list: List<Track>) {
        val now = System.currentTimeMillis()
        if (now - lastActionMs < 200L) return
        lastActionMs = now

        val queueList = list.ifEmpty { listOf(track) }
        if (!settings.incognitoMode.value) {
            viewModelScope.launch { library.remember(queueList) }
        }
        val pb = playback.state.value
        val currentId = pb.current?.id?.value
        if (currentId == track.id.value) {
            when (pb.status) {
                PlaybackStatus.ERROR,
                PlaybackStatus.IDLE,
                PlaybackStatus.LOADING,
                PlaybackStatus.BUFFERING -> {
                    val idx = queueList.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                    playback.play(queueList, idx)
                }
                else -> playback.toggle()
            }
        } else {
            val idx = queueList.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
            playback.play(queueList, idx)
        }
    }

    fun playNext(track: Track) = playback.playNext(listOf(track))

    fun addToQueue(track: Track) = playback.addToQueue(listOf(track))

    fun toggleLike(track: Track) {
        viewModelScope.launch {
            val liked = track.id.value in _uiState.value.likedIds
            library.setLiked(track, !liked)
        }
    }

    fun toggleDownload(track: Track) {
        if (track.id.source == "local") return
        val state = _uiState.value
        if (track.id.value in state.downloadedIds || track.id.value in state.downloadingIds) {
            downloads.forget(track.id)
        } else {
            downloads.keep(listOf(track))
        }
    }

    fun downloadCollectionOffline(entity: MediaEntity) {
        viewModelScope.launch {
            when (entity) {
                is Playlist -> {
                    val page = (sources.of(entity.id) ?: sources.primary).playlist(entity.id)
                    if (page is Outcome.Ok) {
                        val tracks = page.value.tracks.filter { it.id.source != "local" }
                        if (tracks.isNotEmpty()) {
                            snapshots.seen(page.value.playlist, page.value.tracks)
                            snapshots.keptFrom(page.value.playlist.id)
                            downloads.keep(tracks)
                        }
                    }
                }
                is Album -> {
                    val page = (sources.of(entity.id) ?: sources.primary).album(entity.id)
                    if (page is Outcome.Ok) {
                        val tracks = page.value.tracks.filter { it.id.source != "local" }
                        if (tracks.isNotEmpty()) downloads.keep(tracks)
                    }
                }
                else -> Unit
            }
        }
    }

    fun toggleIncognito() = settings.setIncognitoMode(!settings.incognitoMode.value)

    fun playCollection(kind: DetailKind, id: String, shuffle: Boolean = false) {
        if (id.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val mediaId = com.aerouslabs.opentone.core.model.MediaId(id)
            val src = sources.of(mediaId) ?: sources.primary
            val tracks = when (kind) {
                DetailKind.ALBUM -> (src.album(mediaId) as? Outcome.Ok)?.value?.tracks.orEmpty()
                DetailKind.PLAYLIST -> (src.playlist(mediaId) as? Outcome.Ok)?.value?.tracks
                    ?: snapshots.all.value[mediaId]?.tracks.orEmpty()
                else -> emptyList()
            }
            if (tracks.isNotEmpty()) {
                val ordered = if (shuffle) tracks.shuffled() else tracks
                withContext(Dispatchers.Main) {
                    playback.play(ordered, 0)
                }
            }
        }
    }

    fun queueCollection(kind: DetailKind, id: String) {
        if (id.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val mediaId = com.aerouslabs.opentone.core.model.MediaId(id)
            val src = sources.of(mediaId) ?: sources.primary
            val tracks = when (kind) {
                DetailKind.ALBUM -> (src.album(mediaId) as? Outcome.Ok)?.value?.tracks.orEmpty()
                DetailKind.PLAYLIST -> (src.playlist(mediaId) as? Outcome.Ok)?.value?.tracks
                    ?: snapshots.all.value[mediaId]?.tracks.orEmpty()
                else -> emptyList()
            }
            if (tracks.isNotEmpty()) {
                withContext(Dispatchers.Main) {
                    playback.addToQueue(tracks)
                }
            }
        }
    }

    fun toggleSaveAlbum(album: Album, currentlySaved: Boolean) {
        viewModelScope.launch {
            library.save(album, !currentlySaved)
        }
    }

    fun toggleSavePlaylist(playlist: Playlist, currentlySaved: Boolean) {
        viewModelScope.launch {
            library.save(playlist, !currentlySaved)
        }
    }

    private fun diversifyTracks(tracks: List<Track>): List<Track> {
        if (tracks.size <= 2) return tracks
        val buckets = LinkedHashMap<String, ArrayDeque<Track>>()
        for (t in tracks) {
            val key = t.album?.title?.takeIf { it.isNotBlank() }?.lowercase()
                ?: t.artists.firstOrNull()?.name?.takeIf { it.isNotBlank() }?.lowercase()
                ?: t.id.value
            buckets.getOrPut(key) { ArrayDeque() }.addLast(t)
        }
        val out = ArrayList<Track>(tracks.size)
        while (out.size < tracks.size) {
            var added = false
            for (q in buckets.values) {
                if (q.isNotEmpty()) {
                    out.add(q.removeFirst())
                    added = true
                }
            }
            if (!added) break
        }
        return out
    }

    fun addTrackToPlaylist(playlistId: Long, track: Track) {
        viewModelScope.launch {
            library.add(playlistId, listOf(track))
        }
    }

    fun createPlaylistAndAdd(title: String, track: Track) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val id = library.createPlaylist(clean)
            library.add(id, listOf(track))
        }
    }

    fun onLocalPermissionResult(granted: Boolean) {
        if (granted) local.refresh()
        _uiState.update { it.copy(hasLocalPermission = local.hasPermission()) }
    }

    private fun extractTracks(sections: List<FeedSection>): List<Track> =
        sections.flatMap { it.items }
            .filterIsInstance<Track>()
            .filter { isPopularMusicTrack(it) }
            .distinctBy { it.id }
            .take(40)

    private fun extractPlaylists(sections: List<FeedSection>): List<Playlist> =
        sections.flatMap { it.items }
            .filterIsInstance<Playlist>()
            .filter { isMusicText("${it.title} ${it.author.orEmpty()}") }
            .distinctBy { it.id }
            .take(20)

    private fun isPopularMusicTrack(t: Track): Boolean {
        if (t.kind == MediaKind.EPISODE) return false
        val dur = t.durationMs ?: 0L
        if (dur > 14 * 60_000L) return false
        return isMusicText("${t.title} ${t.artistLine} ${t.album?.title.orEmpty()} ${t.subtitle.orEmpty()}")
    }

    private fun isMusicText(text: String): Boolean = !DISCOVER_NON_MUSIC_REGEX.containsMatchIn(text)

    private fun isVideoChartText(text: String): Boolean = VIDEO_CHART_REGEX.containsMatchIn(text)

    private companion object {
        val DISCOVER_NON_MUSIC_REGEX = Regex(
            """\b(?:surah|sura|quran|qur'an|koran|tilawat|tajweed|recitation|nasheed|naat|hamd|dua|duaa|azan|azhan|adhan|khutbah|khutba|bayan|lecture|sermon|tafsir|hadith|podcast|audiobook|audio\s*book|interview|episode|full\s*album|1\s*hour|2\s*hours|10\s*hours|documentary|news\s*bulletin)\b""",
            RegexOption.IGNORE_CASE,
        )
        val VIDEO_CHART_REGEX = Regex(
            """\b(?:music\s*videos?|global\s*top\s*music\s*videos?|top\s*music\s*videos?|video\s*charts?|trending\s*videos?|official\s*videos?|shorts)\b""",
            RegexOption.IGNORE_CASE,
        )
    }

    private fun extractRankings(sections: List<FeedSection>): List<MediaEntity> =
        sections
            .filter {
                !isVideoChartText(it.title) &&
                    (it.title.contains("chart", ignoreCase = true) || it.title.contains("rank", ignoreCase = true) || it.title.contains("top", ignoreCase = true) || it.title.contains("album", ignoreCase = true))
            }
            .flatMap { it.items }
            .filter { (it is Playlist || it is Album || it is Artist) && !isVideoChartText(it.title) && isMusicText(it.title) }
            .ifEmpty {
                sections.flatMap { it.items }.filter { (it is Album || it is Artist) && !isVideoChartText(it.title) && isMusicText(it.title) }
            }
            .distinctBy { "${it::class.simpleName}:${it.title}" }
            .take(15)

    private fun extractNewAlbums(
        sections: List<FeedSection>,
        fallbackPlaylists: List<Playlist>,
        fallbackRankings: List<MediaEntity>,
    ): List<MediaEntity> {
        val priorityAlbums = sections
            .filter {
                !isVideoChartText(it.title) && (
                    it.title.contains("album", ignoreCase = true) ||
                        it.title.contains("new", ignoreCase = true) ||
                        it.title.contains("release", ignoreCase = true)
                    )
            }
            .flatMap { it.items }
            .filterIsInstance<Album>()
            .filter { !isVideoChartText(it.title) && isMusicText(it.title) }
        val allAlbums = sections
            .filter { !isVideoChartText(it.title) }
            .flatMap { it.items }
            .filterIsInstance<Album>()
            .filter { !isVideoChartText(it.title) && isMusicText(it.title) }
        val combined = buildList {
            addAll(priorityAlbums)
            addAll(allAlbums)
            if (size < 6) {
                addAll(fallbackPlaylists.filter { !isVideoChartText("${it.title} ${it.author.orEmpty()}") })
                addAll(fallbackRankings.filter { (it is Album || it is Playlist) && !isVideoChartText(it.title) })
            }
        }
        return combined
            .distinctBy { "${it::class.simpleName}:${it.title}" }
            .take(20)
    }

    private fun extractFeaturedBanner(
        sections: List<FeedSection>,
        albums: List<MediaEntity>,
        tracks: List<Track>,
    ): MediaEntity? {
        val preferredCollection = sections
            .flatMap { it.items }
            .firstOrNull { (it is Album || it is Playlist) && !it.artwork.isEmpty }
        return preferredCollection
            ?: albums.firstOrNull { !it.artwork.isEmpty }
            ?: tracks.firstOrNull { !it.artwork.isEmpty }
            ?: albums.firstOrNull()
            ?: tracks.firstOrNull()
    }
}
