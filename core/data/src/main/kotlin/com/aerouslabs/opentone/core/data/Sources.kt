package com.aerouslabs.opentone.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import com.aerouslabs.opentone.core.model.MediaId
import com.aerouslabs.opentone.core.model.MusicSource
import com.aerouslabs.opentone.core.model.Outcome
import com.aerouslabs.opentone.core.model.SourceError
import com.aerouslabs.opentone.core.model.Stream
import com.aerouslabs.opentone.core.model.StreamPurpose
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.core.model.CopySource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The sources OpenTone knows, routed by id: `ytm:…` goes to YouTube Music, `local:…` to the phone.
 * [primary] fills Home, Explore and search. Screens never hold a source themselves.
 *
 * For listening, the listener's own sources ([CopySource]: the addons they added) are asked first for
 * an exact copy of a song from another source (architecture.md §4, PODIUM's preferred sources): all of
 * them together within [COPY_BUDGET_MS], in the listener's order; the first copy found plays in the
 * song's place, and stays chosen for as long as the song plays, so its every read is the same file.
 * When none has it, the song's own source plays it as ever. When they're slow, the song begins from its
 * own source and the search goes on: a copy that turns up is offered to the player ([lateCopies]), which
 * carries the song over to it mid-song (PODIUM's D-92), and is the song's copy from its next play. A
 * song kept on the phone is always its own source's audio.
 */
class SourceManager(sources: List<MusicSource>, primaryId: String, private val now: () -> Long = System::currentTimeMillis) {
    private val byId = java.util.concurrent.ConcurrentHashMap(sources.associateBy { it.id })
    val primary: MusicSource = byId.getValue(primaryId)
    private val _all = MutableStateFlow(sources)

    /** Every source, the listener's added ones included, as they come and go. */
    val added: StateFlow<List<MusicSource>> = _all.asStateFlow()
    val all: List<MusicSource> get() = _all.value

    /** The copy each song is playing from, by the song's id, once one has been chosen. */
    private val copies = java.util.concurrent.ConcurrentHashMap<MediaId, Stream>()

    /** Songs none of the listener's sources had, and when they may be asked again. */
    private val misses = java.util.concurrent.ConcurrentHashMap<MediaId, Long>()

    /**
     * Copies that turned up after their song had begun from its own source. Kept apart from [copies]:
     * the song is still reading its own source's file, and every read of a play must be the same file.
     */
    private val late = java.util.concurrent.ConcurrentHashMap<MediaId, Stream>()

    /** Searches still going on past the budget, so a song asked for twice is searched for once. */
    private val searching = java.util.concurrent.ConcurrentHashMap<MediaId, Deferred<Stream?>>()
    private val background = CoroutineScope(SupervisorJob() + Dispatchers.IO + kotlinx.coroutines.CoroutineExceptionHandler { _, _ -> })
    private val _lateCopies = MutableSharedFlow<MediaId>(extraBufferCapacity = 16)

    /** A song's id, each time a copy of it turns up after the song had already begun from its own source. */
    val lateCopies: SharedFlow<MediaId> = _lateCopies.asSharedFlow()

    private val _served = MutableStateFlow<Map<MediaId, String>>(emptyMap())

    /** Which of the listener's own sources a song is playing from, when it isn't the song's own source. */
    val served: StateFlow<Map<MediaId, String>> = _served.asStateFlow()

    /** A source the listener added (by its address) joins the others. */
    fun register(source: MusicSource) {
        byId[source.id] = source
        _all.value = _all.value.filter { it.id != source.id } + source
        // Something new to ask: what no one had may be there now.
        misses.clear()
    }

    fun unregister(id: String) {
        byId.remove(id)
        _all.value = _all.value.filter { it.id != id }
    }

    fun of(id: MediaId): MusicSource? = byId[id.source]
    fun of(sourceId: String): MusicSource? = byId[sourceId]

    /**
     * The audio for [id]. For [StreamPurpose.LISTEN] with the whole [track] known, an exact copy from
     * the listener's own sources is looked for first (not on the data saver); without the track, the
     * copy already chosen for it, if any. Keeping is always the song's own source.
     */
    suspend fun stream(id: MediaId, efficient: Boolean, purpose: StreamPurpose = StreamPurpose.LISTEN, track: Track? = null): Outcome<Stream> {
        val own = of(id) ?: return Outcome.Err(SourceError.NotFound("source"))
        if (purpose == StreamPurpose.LISTEN && own !is CopySource) {
            copies[id]?.let { chosen ->
                // Read again mid-song, it's the same copy; asked afresh for a new play, an expired one is let go.
                if (track == null || (chosen.expiresAtMs ?: Long.MAX_VALUE) > now() + 60_000) return Outcome.Ok(chosen)
                forgetCopy(id)
            }
            if (track != null && !efficient) copyOf(track)?.let { return Outcome.Ok(it) }
        }
        return own.stream(id, efficient)
    }

    private suspend fun copyOf(track: Track): Stream? {
        val askable = all.filterIsInstance<CopySource>().filter { it.ready }
        if (askable.isEmpty()) return null
        // One that turned up too late for an earlier play is this play's from its start.
        late.remove(track.id)?.let { found ->
            if ((found.expiresAtMs ?: Long.MAX_VALUE) > now() + 60_000) {
                choose(track.id, found)
                return found
            }
        }
        misses[track.id]?.let { until -> if (now() < until) return null else misses.remove(track.id) }
        val search = searching.computeIfAbsent(track.id) { background.async { find(track, askable) } }
        val found = withTimeoutOrNull(COPY_BUDGET_MS) { search.await() }
        if (found != null) {
            searching.remove(track.id)
            choose(track.id, found)
            return found
        }
        if (search.isCompleted) {
            // Only "none of them has it" is remembered.
            searching.remove(track.id)
            misses[track.id] = now() + MISS_MS
            return null
        }
        // Still being asked: the song begins from its own source, and a copy that turns up is offered
        // to the player to go over to.
        background.launch {
            val copy = runCatching { search.await() }.getOrNull()
            searching.remove(track.id)
            if (copy == null) {
                misses[track.id] = now() + MISS_MS
            } else {
                late[track.id] = copy
                _lateCopies.emit(track.id)
            }
        }
        return null
    }

    /** The listener's sources in their order, until one has the very recording. */
    private suspend fun find(track: Track, askable: List<CopySource>): Stream? {
        for (source in askable) {
            val copy = runCatching { source.exactCopy(track) }.getOrNull()
            if (copy != null) return copy.copy(servedBy = copy.servedBy ?: source.name)
        }
        return null
    }

    private fun choose(id: MediaId, copy: Stream) {
        copies[id] = copy
        _served.value = _served.value + (id to copy.servedBy.orEmpty())
    }

    /** The copy that turned up late for [id], if one did and it still plays, to carry the song over to. */
    fun lateCopy(id: MediaId): Stream? = late[id]?.takeIf { (it.expiresAtMs ?: Long.MAX_VALUE) > now() + 60_000 }

    /** [id] is heard from its late copy now (carried over to it): Now Playing names where it came from. */
    fun hearing(id: MediaId) {
        late[id]?.let { _served.value = _served.value + (id to it.servedBy.orEmpty()) }
    }

    /** [id] is heard from its own source again, unless its copy has been chosen for it. */
    fun notHearing(id: MediaId) {
        if (!copies.containsKey(id)) _served.value = _served.value - id
    }

    /** The player goes over to [id]'s late copy for good: from now on, read again, it's the copy. */
    fun adopt(id: MediaId): Boolean {
        val copy = late.remove(id) ?: return false
        choose(id, copy)
        return true
    }

    /** A late copy that wouldn't play isn't offered again for a while. */
    fun dropLate(id: MediaId) {
        if (late.remove(id) != null) misses[id] = now() + REFUSED_MS
        notHearing(id)
    }

    private fun forgetCopy(id: MediaId) {
        copies.remove(id)
        _served.value = _served.value - id
    }

    /**
     * Forget a stream the player was refused. A copy that was refused isn't asked for again for a
     * while: the song's own source plays it.
     */
    fun invalidate(id: MediaId) {
        if (copies.containsKey(id)) {
            forgetCopy(id)
            misses[id] = now() + REFUSED_MS
            return
        }
        of(id)?.invalidate(id)
    }

    companion object {
        /** All of the listener's sources together may take this long before the song's own source plays it. */
        const val COPY_BUDGET_MS = 5_000L

        /** A song none of them had is looked for again after this. */
        const val MISS_MS = 30 * 60_000L

        /** A copy that stopped being served isn't asked for again for this long. */
        const val REFUSED_MS = 10 * 60_000L
    }
}

enum class ThemeMode { LIGHT, DARK, BLACK_GLASS, SYSTEM }

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "opentone_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/** The listener's choices, kept on the phone via DataStore Preferences. */
class Settings(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore = appContext.settingsDataStore
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + kotlinx.coroutines.CoroutineExceptionHandler { _, _ -> })
    private val touched = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()
    private val askedSet = java.util.Collections.synchronizedSet(HashSet<String>())

    private val _songOrders = MutableStateFlow<Map<String, String>>(emptyMap())
    val songOrders: StateFlow<Map<String, String>> = _songOrders.asStateFlow()
    fun setSongOrder(playlist: String, order: String?) {
        touched += SONG_ORDERS.name
        val next = if (order == null) _songOrders.value - playlist else _songOrders.value + (playlist to order)
        _songOrders.value = next
        val encoded = next.map { (k, v) -> "$k=$v" }.toSet()
        scope.launch { dataStore.edit { it[SONG_ORDERS] = encoded } }
    }

    private fun flag(default: Boolean) = MutableStateFlow(default)

    private val _themeMode = MutableStateFlow(ThemeMode.LIGHT)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()
    fun setThemeMode(mode: ThemeMode) {
        touched += THEME_MODE.name
        _themeMode.value = mode
        scope.launch { dataStore.edit { it[THEME_MODE] = mode.name } }
    }

    private val _onboarded = flag(false)
    val onboarded: StateFlow<Boolean> = _onboarded.asStateFlow()

    private val _onboardingStep = MutableStateFlow(0)
    val onboardingStep: StateFlow<Int> = _onboardingStep.asStateFlow()

    private val _haptics = flag(true)
    val haptics: StateFlow<Boolean> = _haptics.asStateFlow()

    private val _reduceMotion = flag(false)
    val reduceMotion: StateFlow<Boolean> = _reduceMotion.asStateFlow()

    /** Lower-bitrate streams, for metered networks. */
    private val _efficient = flag(false)
    val efficient: StateFlow<Boolean> = _efficient.asStateFlow()

    private val _timedLyrics = flag(true)
    val timedLyrics: StateFlow<Boolean> = _timedLyrics.asStateFlow()

    private val _lyricsSourcesOff = MutableStateFlow<Set<String>>(emptySet())
    val lyricsSourcesOff: StateFlow<Set<String>> = _lyricsSourcesOff.asStateFlow()

    fun setLyricsSource(id: String, on: Boolean) {
        touched += LYRICS_SOURCES_OFF.name
        val next = if (on) _lyricsSourcesOff.value - id else _lyricsSourcesOff.value + id
        _lyricsSourcesOff.value = next
        scope.launch { dataStore.edit { it[LYRICS_SOURCES_OFF] = next } }
    }

    private val _lyricsFolders = MutableStateFlow<List<String>>(emptyList())
    val lyricsFolders: StateFlow<List<String>> = _lyricsFolders.asStateFlow()

    fun addLyricsFolder(tree: String) = setLyricsFolders(_lyricsFolders.value + tree)
    fun removeLyricsFolder(tree: String) = setLyricsFolders(_lyricsFolders.value - tree)
    private fun setLyricsFolders(list: List<String>) {
        touched += LYRICS_FOLDERS.name
        val distinct = list.distinct().sorted()
        _lyricsFolders.value = distinct
        val asSet = distinct.toSet()
        scope.launch { dataStore.edit { it[LYRICS_FOLDERS] = asSet } }
    }

    private val _romanise = flag(true)
    val romanise: StateFlow<Boolean> = _romanise.asStateFlow()
    fun setRomanise(on: Boolean) = set(ROMANISE, on, _romanise)

    private val _latinFirst = flag(false)
    val latinFirst: StateFlow<Boolean> = _latinFirst.asStateFlow()
    fun setLatinFirst(on: Boolean) = set(LATIN_FIRST, on, _latinFirst)

    private val _artistArt = flag(true)
    val artistArt: StateFlow<Boolean> = _artistArt.asStateFlow()

    private val _addons = MutableStateFlow<List<String>>(emptyList())
    val addons: StateFlow<List<String>> = _addons.asStateFlow()

    fun addAddon(address: String) = setAddons(_addons.value + address.trim())
    fun removeAddon(address: String) {
        setAddons(_addons.value - address)
        setAddonChoices(_addonChoices.value - address)
    }

    private val _addonChoices = MutableStateFlow<Map<String, Map<String, String>>>(emptyMap())
    val addonChoices: StateFlow<Map<String, Map<String, String>>> = _addonChoices.asStateFlow()

    fun addonChoices(address: String): Map<String, String> = _addonChoices.value[address].orEmpty()

    fun setAddonChoice(address: String, key: String, value: String) =
        setAddonChoices(_addonChoices.value + (address to (addonChoices(address) + (key to value))))

    private fun setAddonChoices(all: Map<String, Map<String, String>>) {
        touched += ADDON_CHOICES.name
        val json = org.json.JSONObject()
        all.forEach { (address, values) -> json.put(address, org.json.JSONObject(values)) }
        _addonChoices.value = all
        val encoded = json.toString()
        scope.launch { dataStore.edit { it[ADDON_CHOICES] = encoded } }
    }

    private fun readChoices(raw: String?): Map<String, Map<String, String>> = runCatching {
        val json = org.json.JSONObject(raw ?: return emptyMap())
        json.keys().asSequence().associateWith { address ->
            val values = json.getJSONObject(address)
            values.keys().asSequence().associateWith { values.getString(it) }
        }
    }.getOrDefault(emptyMap())

    private fun setAddons(list: List<String>) {
        touched += ADDONS.name
        val distinct = list.distinct().sorted()
        _addons.value = distinct
        val asSet = distinct.toSet()
        scope.launch { dataStore.edit { it[ADDONS] = asSet } }
    }

    private val _simpleGlass = flag(true)
    val simpleGlass: StateFlow<Boolean> = _simpleGlass.asStateFlow()

    private val _artwork = MutableStateFlow(0)
    val artwork: StateFlow<Int> = _artwork.asStateFlow()

    private val _lyricsStyle = MutableStateFlow(0)
    val lyricsStyle: StateFlow<Int> = _lyricsStyle.asStateFlow()

    private val _keptCollections = MutableStateFlow<Set<String>>(emptySet())
    val keptCollections: StateFlow<Set<String>> = _keptCollections.asStateFlow()

    private val _profileName = MutableStateFlow<String?>(null)
    val profileName: StateFlow<String?> = _profileName.asStateFlow()

    private val _profileAvatarPath = MutableStateFlow<String?>(null)
    val profileAvatarPath: StateFlow<String?> = _profileAvatarPath.asStateFlow()

    private val _favoriteGenres = MutableStateFlow<Set<String>>(emptySet())
    val favoriteGenres: StateFlow<Set<String>> = _favoriteGenres.asStateFlow()

    private val _favoriteArtists = MutableStateFlow<Set<String>>(emptySet())
    val favoriteArtists: StateFlow<Set<String>> = _favoriteArtists.asStateFlow()

    private val _wrappedPopupYear = MutableStateFlow(0)
    val wrappedPopupYear: StateFlow<Int> = _wrappedPopupYear.asStateFlow()
    fun markWrappedPopupShown(seasonYear: Int) {
        touched += WRAPPED_POPUP_YEAR.name
        _wrappedPopupYear.value = seasonYear
        scope.launch { dataStore.edit { it[WRAPPED_POPUP_YEAR] = seasonYear } }
    }

    private val _newYearPopupYear = MutableStateFlow(0)
    val newYearPopupYear: StateFlow<Int> = _newYearPopupYear.asStateFlow()
    fun markNewYearPopupShown(year: Int) {
        touched += NEW_YEAR_POPUP_YEAR.name
        _newYearPopupYear.value = year
        scope.launch { dataStore.edit { it[NEW_YEAR_POPUP_YEAR] = year } }
    }

    private val _richBass = flag(true)
    val richBass: StateFlow<Boolean> = _richBass.asStateFlow()
    fun setRichBass(on: Boolean) = set(RICH_BASS, on, _richBass)

    private val _coverWords = flag(true)
    val coverWords: StateFlow<Boolean> = _coverWords.asStateFlow()
    fun setCoverWords(on: Boolean) = set(COVER_WORDS, on, _coverWords)

    private val _coverLight = flag(true)
    val coverLight: StateFlow<Boolean> = _coverLight.asStateFlow()
    fun setCoverLight(on: Boolean) = set(COVER_LIGHT, on, _coverLight)

    private val _songVideo = flag(true)
    val songVideo: StateFlow<Boolean> = _songVideo.asStateFlow()

    private val _castLyrics = flag(false)
    val castLyrics: StateFlow<Boolean> = _castLyrics.asStateFlow()
    fun setCastLyrics(on: Boolean) = set(CAST_LYRICS, on, _castLyrics)

    private val _musicVideo = flag(false)
    val musicVideo: StateFlow<Boolean> = _musicVideo.asStateFlow()
    fun setMusicVideo(on: Boolean) = set(MUSIC_VIDEO, on, _musicVideo)

    private val _fullScreen = flag(false)
    val fullScreen: StateFlow<Boolean> = _fullScreen.asStateFlow()
    fun setFullScreen(on: Boolean) = set(FULL_SCREEN, on, _fullScreen)

    private val _crossfade = MutableStateFlow(0)
    val crossfade: StateFlow<Int> = _crossfade.asStateFlow()
    fun setCrossfade(seconds: Int) {
        touched += CROSSFADE.name
        _crossfade.value = seconds
        scope.launch { dataStore.edit { it[CROSSFADE] = seconds } }
    }

    private val _automix = flag(false)
    val automix: StateFlow<Boolean> = _automix.asStateFlow()
    fun setAutomix(on: Boolean) = set(AUTOMIX, on, _automix)

    private val _replayGain = MutableStateFlow(0)
    val replayGain: StateFlow<Int> = _replayGain.asStateFlow()
    fun setReplayGain(mode: Int) {
        touched += REPLAY_GAIN.name
        _replayGain.value = mode
        scope.launch { dataStore.edit { it[REPLAY_GAIN] = mode } }
    }

    private val _bitPerfect = flag(false)
    val bitPerfect: StateFlow<Boolean> = _bitPerfect.asStateFlow()
    fun setBitPerfect(on: Boolean) = set(BIT_PERFECT, on, _bitPerfect)

    private val _incognitoMode = flag(false)
    val incognitoMode: StateFlow<Boolean> = _incognitoMode.asStateFlow()
    fun setIncognitoMode(on: Boolean) = set(INCOGNITO_MODE, on, _incognitoMode)

    private val _dynamicArtTheme = flag(true)
    val dynamicArtTheme: StateFlow<Boolean> = _dynamicArtTheme.asStateFlow()
    fun setDynamicArtTheme(on: Boolean) = set(DYNAMIC_ART_THEME, on, _dynamicArtTheme)

    private val _floatingLyrics = flag(false)
    val floatingLyrics: StateFlow<Boolean> = _floatingLyrics.asStateFlow()
    fun setFloatingLyrics(on: Boolean) = set(FLOATING_LYRICS, on, _floatingLyrics)

    private val _lockscreenLyrics = flag(true)
    val lockscreenLyrics: StateFlow<Boolean> = _lockscreenLyrics.asStateFlow()
    fun setLockscreenLyrics(on: Boolean) = set(LOCKSCREEN_LYRICS, on, _lockscreenLyrics)

    private val _visualizerMode = MutableStateFlow(0)
    val visualizerMode: StateFlow<Int> = _visualizerMode.asStateFlow()
    fun setVisualizerMode(mode: Int) {
        touched += VISUALIZER_MODE.name
        _visualizerMode.value = mode
        scope.launch { dataStore.edit { it[VISUALIZER_MODE] = mode } }
    }

    private val _chartsCountry = MutableStateFlow<String?>(null)
    val chartsCountry: StateFlow<String?> = _chartsCountry.asStateFlow()

    @Volatile private var cardSilver: Boolean = true

    init {
        scope.launch {
            val prefs = withTimeoutOrNull(350L) {
                runCatching { dataStore.data.first() }.getOrElse { emptyPreferences() }
            } ?: emptyPreferences()
            applyInitial(prefs)
            _ready.value = true
        }
    }

    private fun applyInitial(prefs: Preferences) {
        prefs[ASKED_PERMISSIONS]?.let { askedSet.addAll(it) }
        if (SONG_ORDERS.name !in touched) {
            _songOrders.value = (prefs[SONG_ORDERS] ?: emptySet())
                .mapNotNull { e -> e.substringBeforeLast('=', "").takeIf { it.isNotEmpty() }?.let { it to e.substringAfterLast('=') } }
                .toMap()
        }
        if (THEME_MODE.name !in touched) {
            _themeMode.value = runCatching { ThemeMode.valueOf(prefs[THEME_MODE] ?: ThemeMode.LIGHT.name) }.getOrDefault(ThemeMode.LIGHT)
        }
        fun applyBool(key: Preferences.Key<Boolean>, flow: MutableStateFlow<Boolean>, def: Boolean) {
            if (key.name !in touched) flow.value = prefs[key] ?: def
        }
        val persistedOnboarded = prefs[ONBOARDED]
        val persistedStep = prefs[ONBOARDING_STEP]
        val hasExistingProfile =
            !prefs[PROFILE_NAME].isNullOrBlank() ||
                !prefs[PROFILE_AVATAR_PATH].isNullOrBlank() ||
                !prefs[FAVORITE_ARTISTS].isNullOrEmpty() ||
                !prefs[FAVORITE_GENRES].isNullOrEmpty()
        // Existing users upgrading from an older version who already have a profile must not re-enter onboarding,
        // whereas users mid-onboarding (persistedStep != null) resume where they stopped.
        val resolvedOnboarded = when {
            persistedOnboarded == true -> true
            persistedStep != null -> false
            hasExistingProfile -> true
            else -> false
        }
        if (ONBOARDED.name !in touched) _onboarded.value = resolvedOnboarded
        if (ONBOARDING_STEP.name !in touched) _onboardingStep.value = (persistedStep ?: 0).coerceAtLeast(0)
        applyBool(HAPTICS, _haptics, true)
        applyBool(REDUCE_MOTION, _reduceMotion, false)
        applyBool(EFFICIENT, _efficient, false)
        applyBool(TIMED_LYRICS, _timedLyrics, true)
        applyBool(ROMANISE, _romanise, true)
        applyBool(LATIN_FIRST, _latinFirst, false)
        applyBool(ARTIST_ART, _artistArt, true)
        applyBool(SIMPLE_GLASS, _simpleGlass, true)
        applyBool(RICH_BASS, _richBass, true)
        applyBool(COVER_WORDS, _coverWords, true)
        applyBool(COVER_LIGHT, _coverLight, true)
        applyBool(SONG_VIDEO, _songVideo, true)
        applyBool(CAST_LYRICS, _castLyrics, false)
        applyBool(MUSIC_VIDEO, _musicVideo, false)
        applyBool(FULL_SCREEN, _fullScreen, false)
        applyBool(AUTOMIX, _automix, false)
        applyBool(BIT_PERFECT, _bitPerfect, false)
        applyBool(INCOGNITO_MODE, _incognitoMode, false)
        applyBool(DYNAMIC_ART_THEME, _dynamicArtTheme, true)
        applyBool(FLOATING_LYRICS, _floatingLyrics, false)
        applyBool(LOCKSCREEN_LYRICS, _lockscreenLyrics, true)

        if (LYRICS_SOURCES_OFF.name !in touched) _lyricsSourcesOff.value = (prefs[LYRICS_SOURCES_OFF] ?: emptySet()).toSet()
        if (LYRICS_FOLDERS.name !in touched) _lyricsFolders.value = (prefs[LYRICS_FOLDERS] ?: emptySet()).toList().sorted()
        if (ADDONS.name !in touched) _addons.value = (prefs[ADDONS] ?: emptySet()).toList().sorted()
        if (ADDON_CHOICES.name !in touched) _addonChoices.value = readChoices(prefs[ADDON_CHOICES])
        if (ARTWORK_CYCLE.name !in touched) _artwork.value = prefs[ARTWORK_CYCLE] ?: (prefs[ARTWORK] ?: 0).let { if (it <= 1) 0 else it }
        if (LYRICS_STYLE.name !in touched) _lyricsStyle.value = prefs[LYRICS_STYLE] ?: 0
        if (KEPT_COLLECTIONS.name !in touched) _keptCollections.value = (prefs[KEPT_COLLECTIONS] ?: emptySet()).toSet()
        if (PROFILE_NAME.name !in touched) _profileName.value = prefs[PROFILE_NAME]
        if (PROFILE_AVATAR_PATH.name !in touched) {
            val savedPath = prefs[PROFILE_AVATAR_PATH]
            _profileAvatarPath.value = savedPath?.takeIf { java.io.File(it).isFile }
        }
        if (FAVORITE_GENRES.name !in touched) _favoriteGenres.value = (prefs[FAVORITE_GENRES] ?: emptySet()).toSet()
        if (FAVORITE_ARTISTS.name !in touched) _favoriteArtists.value = (prefs[FAVORITE_ARTISTS] ?: emptySet()).toSet()
        if (WRAPPED_POPUP_YEAR.name !in touched) _wrappedPopupYear.value = prefs[WRAPPED_POPUP_YEAR] ?: 0
        if (NEW_YEAR_POPUP_YEAR.name !in touched) _newYearPopupYear.value = prefs[NEW_YEAR_POPUP_YEAR] ?: 0
        if (CROSSFADE.name !in touched) _crossfade.value = prefs[CROSSFADE] ?: 0
        if (REPLAY_GAIN.name !in touched) _replayGain.value = prefs[REPLAY_GAIN] ?: 0
        if (VISUALIZER_MODE.name !in touched) _visualizerMode.value = prefs[VISUALIZER_MODE] ?: 0
        if (CHARTS_COUNTRY.name !in touched) _chartsCountry.value = prefs[CHARTS_COUNTRY]
        if (CARD_SILVER.name !in touched) cardSilver = prefs[CARD_SILVER] ?: true
    }

    /** Permissions the listener has already answered: never asked again. */
    fun asked(permission: String): Boolean = permission in askedSet
    fun markAsked(permission: String) {
        if (askedSet.add(permission)) {
            val snapshot = askedSet.toSet()
            scope.launch { dataStore.edit { it[ASKED_PERMISSIONS] = snapshot } }
        }
    }

    fun setOnboarded() {
        touched += ONBOARDED.name
        touched += ONBOARDING_STEP.name
        _onboarded.value = true
        _onboardingStep.value = 0
        scope.launch {
            dataStore.edit {
                it[ONBOARDED] = true
                it.remove(ONBOARDING_STEP)
            }
        }
    }

    fun setOnboardingStep(step: Int) {
        val clamped = step.coerceAtLeast(0)
        touched += ONBOARDING_STEP.name
        _onboardingStep.value = clamped
        scope.launch { dataStore.edit { it[ONBOARDING_STEP] = clamped } }
    }
    fun setHaptics(on: Boolean) = set(HAPTICS, on, _haptics)
    fun setReduceMotion(on: Boolean) = set(REDUCE_MOTION, on, _reduceMotion)
    fun setEfficient(on: Boolean) = set(EFFICIENT, on, _efficient)
    fun setSimpleGlass(on: Boolean) = set(SIMPLE_GLASS, on, _simpleGlass)
    fun setTimedLyrics(on: Boolean) = set(TIMED_LYRICS, on, _timedLyrics)
    fun setArtistArt(on: Boolean) = set(ARTIST_ART, on, _artistArt)
    fun setArtwork(index: Int) {
        touched += ARTWORK_CYCLE.name
        _artwork.value = index
        scope.launch { dataStore.edit { it[ARTWORK_CYCLE] = index } }
    }
    fun setLyricsStyle(index: Int) {
        touched += LYRICS_STYLE.name
        _lyricsStyle.value = index
        scope.launch { dataStore.edit { it[LYRICS_STYLE] = index } }
    }
    fun setCollectionKept(key: String, on: Boolean) {
        touched += KEPT_COLLECTIONS.name
        val next = if (on) _keptCollections.value + key else _keptCollections.value - key
        _keptCollections.value = next
        scope.launch { dataStore.edit { it[KEPT_COLLECTIONS] = next } }
    }
    fun setProfileName(name: String) {
        touched += PROFILE_NAME.name
        val trimmed = name.trim().ifEmpty { null }
        _profileName.value = trimmed
        scope.launch {
            dataStore.edit { if (trimmed == null) it.remove(PROFILE_NAME) else it[PROFILE_NAME] = trimmed }
        }
    }

    /** Copies the picked image URI into app-private storage so the user's DP persists across reboots without storage permissions. */
    fun setProfileAvatarFromUri(uri: android.net.Uri?) {
        touched += PROFILE_AVATAR_PATH.name
        if (uri == null) {
            _profileAvatarPath.value = null
            scope.launch {
                val dir = java.io.File(appContext.filesDir, "profile_avatars")
                dir.listFiles()?.forEach { runCatching { it.delete() } }
                dataStore.edit { it.remove(PROFILE_AVATAR_PATH) }
            }
            return
        }
        scope.launch {
            val dir = java.io.File(appContext.filesDir, "profile_avatars").apply { mkdirs() }
            val saved = runCatching {
                val dest = java.io.File(dir, "avatar_${System.currentTimeMillis()}.jpg")
                val tmp = java.io.File(dir, "avatar_tmp")
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    tmp.outputStream().use { out -> input.copyTo(out) }
                } ?: return@runCatching null
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeFile(tmp.absolutePath, bounds)
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                var sample = 1
                while (maxDim / sample > 512) sample *= 2
                val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = android.graphics.BitmapFactory.decodeFile(tmp.absolutePath, opts)
                if (bmp != null) {
                    dest.outputStream().use { out ->
                        bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, out)
                    }
                    bmp.recycle()
                    tmp.delete()
                } else {
                    if (!tmp.renameTo(dest)) {
                        tmp.copyTo(dest, overwrite = true)
                        tmp.delete()
                    }
                }
                dir.listFiles()?.filter { it.name != dest.name }?.forEach { runCatching { it.delete() } }
                dest.absolutePath
            }.getOrNull()
            if (saved != null) {
                _profileAvatarPath.value = saved
                dataStore.edit { it[PROFILE_AVATAR_PATH] = saved }
            }
        }
    }

    /** Copies raw image bytes (e.g. a bundled preset avatar) into app-private storage. */
    fun setProfileAvatarFromBytes(bytes: ByteArray) {
        touched += PROFILE_AVATAR_PATH.name
        scope.launch {
            val dir = java.io.File(appContext.filesDir, "profile_avatars").apply { mkdirs() }
            val dest = java.io.File(dir, "avatar_${System.currentTimeMillis()}.png")
            val ok = runCatching {
                dest.writeBytes(bytes)
                dir.listFiles()?.filter { it.name != dest.name }?.forEach { runCatching { it.delete() } }
                true
            }.getOrDefault(false)
            if (ok) {
                _profileAvatarPath.value = dest.absolutePath
                dataStore.edit { it[PROFILE_AVATAR_PATH] = dest.absolutePath }
            }
        }
    }

    fun resetProfile() {
        setProfileName("")
        setProfileAvatarFromUri(null)
    }
    fun setFavoriteGenres(genres: Set<String>) {
        touched += FAVORITE_GENRES.name
        val clean = genres.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        _favoriteGenres.value = clean
        scope.launch { dataStore.edit { it[FAVORITE_GENRES] = clean } }
    }
    fun setFavoriteArtists(artists: Set<String>) {
        touched += FAVORITE_ARTISTS.name
        val clean = artists.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        _favoriteArtists.value = clean
        scope.launch { dataStore.edit { it[FAVORITE_ARTISTS] = clean } }
    }
    fun setSongVideo(on: Boolean) = set(SONG_VIDEO, on, _songVideo)

    /** Whether the next card is silver: each takes the other finish from the one before. */
    fun nextCardSilver(): Boolean {
        touched += CARD_SILVER.name
        cardSilver = !cardSilver
        val next = cardSilver
        scope.launch { dataStore.edit { it[CARD_SILVER] = next } }
        return next
    }

    fun setChartsCountry(code: String?) {
        touched += CHARTS_COUNTRY.name
        _chartsCountry.value = code
        scope.launch {
            dataStore.edit { if (code == null) it.remove(CHARTS_COUNTRY) else it[CHARTS_COUNTRY] = code }
        }
    }

    private fun set(key: Preferences.Key<Boolean>, value: Boolean, state: MutableStateFlow<Boolean>) {
        touched += key.name
        state.value = value
        scope.launch { dataStore.edit { it[key] = value } }
    }

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val ONBOARDING_STEP = intPreferencesKey("onboarding_step")
        val HAPTICS = booleanPreferencesKey("haptics")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val EFFICIENT = booleanPreferencesKey("efficient")
        val SIMPLE_GLASS = booleanPreferencesKey("simple_glass")
        val TIMED_LYRICS = booleanPreferencesKey("timed_lyrics")
        val ARTIST_ART = booleanPreferencesKey("artist_art")
        val ADDONS = stringSetPreferencesKey("addons")
        val ADDON_CHOICES = stringPreferencesKey("addon_choices")
        val LYRICS_SOURCES_OFF = stringSetPreferencesKey("lyrics_sources_off")
        val ROMANISE = booleanPreferencesKey("romanise")
        val LATIN_FIRST = booleanPreferencesKey("latin_first")
        val LYRICS_FOLDERS = stringSetPreferencesKey("lyrics_folders")
        val ARTWORK = intPreferencesKey("artwork_treatment")
        val ARTWORK_CYCLE = intPreferencesKey("artwork_cycle")
        val LYRICS_STYLE = intPreferencesKey("lyrics_style")
        val SONG_VIDEO = booleanPreferencesKey("song_video")
        val COVER_WORDS = booleanPreferencesKey("cover_words")
        val COVER_LIGHT = booleanPreferencesKey("cover_light")
        val CAST_LYRICS = booleanPreferencesKey("cast_lyrics")
        val MUSIC_VIDEO = booleanPreferencesKey("music_video")
        val CARD_SILVER = booleanPreferencesKey("card_silver")
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_AVATAR_PATH = stringPreferencesKey("profile_avatar_path")
        val FAVORITE_GENRES = stringSetPreferencesKey("favorite_genres")
        val FAVORITE_ARTISTS = stringSetPreferencesKey("favorite_artists")
        val WRAPPED_POPUP_YEAR = intPreferencesKey("wrapped_popup_year")
        val NEW_YEAR_POPUP_YEAR = intPreferencesKey("new_year_popup_year")
        val RICH_BASS = booleanPreferencesKey("rich_bass")
        val KEPT_COLLECTIONS = stringSetPreferencesKey("kept_collections")
        val CHARTS_COUNTRY = stringPreferencesKey("charts_country")
        val CROSSFADE = intPreferencesKey("crossfade")
        val AUTOMIX = booleanPreferencesKey("automix")
        val REPLAY_GAIN = intPreferencesKey("replay_gain")
        val BIT_PERFECT = booleanPreferencesKey("bit_perfect")
        val SONG_ORDERS = stringSetPreferencesKey("song_orders")
        val FULL_SCREEN = booleanPreferencesKey("full_screen")
        val ASKED_PERMISSIONS = stringSetPreferencesKey("asked_permissions")
        val INCOGNITO_MODE = booleanPreferencesKey("incognito_mode")
        val DYNAMIC_ART_THEME = booleanPreferencesKey("dynamic_art_theme")
        val FLOATING_LYRICS = booleanPreferencesKey("floating_lyrics")
        val LOCKSCREEN_LYRICS = booleanPreferencesKey("lockscreen_lyrics")
        val VISUALIZER_MODE = intPreferencesKey("visualizer_mode")
    }
}
