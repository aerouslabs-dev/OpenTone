package com.aerouslabs.opentone

import com.aerouslabs.opentone.sources.canvas.CommunityCanvas
import com.aerouslabs.opentone.sources.canvas.CanvasHttp
import com.aerouslabs.opentone.sources.canvas.CanvasChain
import com.aerouslabs.opentone.core.model.CanvasProvider
import com.aerouslabs.opentone.ui.player.isVideo
import com.aerouslabs.opentone.output.LosslessOutput
import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import com.aerouslabs.opentone.core.data.DatabaseQueueStore
import com.aerouslabs.opentone.core.data.Library
import com.aerouslabs.opentone.core.data.Settings
import com.aerouslabs.opentone.core.data.SourceManager
import com.aerouslabs.opentone.core.data.db.OpenToneDatabase
import com.aerouslabs.opentone.core.model.MediaId
import com.aerouslabs.opentone.core.model.Outcome
import com.aerouslabs.opentone.core.model.PlayRecorder
import com.aerouslabs.opentone.core.model.QueueStore
import com.aerouslabs.opentone.core.model.Stream
import com.aerouslabs.opentone.core.model.StreamPurpose
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.player.PlaybackConnection
import com.aerouslabs.opentone.core.data.EqualiserStore
import com.aerouslabs.opentone.core.model.EqProfile
import com.aerouslabs.opentone.core.data.PlaylistSnapshots
import com.aerouslabs.opentone.player.PlaybackEnvironment
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import com.aerouslabs.opentone.sources.youtube.YouTubeSource
import com.aerouslabs.opentone.sources.youtube.YouTubeStreamResolver
import com.aerouslabs.opentone.ui.common.Catalog
import com.aerouslabs.opentone.ytmusic.YouTubeMusic
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath
import java.util.Locale
import java.util.concurrent.TimeUnit
import com.aerouslabs.opentone.core.lyrics.FileLyricsCache
import com.aerouslabs.opentone.core.lyrics.LrclibProvider
import com.aerouslabs.opentone.core.lyrics.LyricsHttp
import com.aerouslabs.opentone.core.lyrics.LyricsRepository
import com.aerouslabs.opentone.core.lyrics.LyricsChain
import com.aerouslabs.opentone.core.lyrics.LyricsRequest
import com.aerouslabs.opentone.core.lyrics.LyricsResult
import com.aerouslabs.opentone.core.lyrics.LrcWriter
import com.aerouslabs.opentone.core.lyrics.LyricsProvider
import com.aerouslabs.opentone.core.lyrics.LrcRed
import com.aerouslabs.opentone.core.lyrics.BiniLyrics
import com.aerouslabs.opentone.core.lyrics.BetterLyrics
import com.aerouslabs.opentone.core.lyrics.LyricsPlus
import com.aerouslabs.opentone.core.lyrics.Unison
import com.aerouslabs.opentone.core.lyrics.KuGou
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import com.aerouslabs.opentone.player.Downloads
import com.aerouslabs.opentone.sources.local.LocalSource
import com.aerouslabs.opentone.core.data.Account
import com.aerouslabs.opentone.ytmusic.WebSession
import com.aerouslabs.opentone.sources.addon.AddonSource
import com.aerouslabs.opentone.core.model.AlbumArtProvider
import com.aerouslabs.opentone.core.model.ArtistArtProvider
import com.aerouslabs.opentone.sources.apple.AppleArt
import com.aerouslabs.opentone.sources.apple.ArtHttp
import kotlinx.coroutines.launch
import com.aerouslabs.opentone.transfer.Transfer
import dagger.hilt.android.HiltAndroidApp

/** Everything the app is made of, built once. Screens reach it through `LocalContainer`. */
class Container(app: Application) {
    private val appExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        android.util.Log.e("OpenTone", "Recovered background coroutine error", throwable)
    }
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + appExceptionHandler)
    val http: OkHttpClient by lazy(LazyThreadSafetyMode.PUBLICATION) {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
    val settings = Settings(app)
    val equaliser: EqualiserStore by lazy(LazyThreadSafetyMode.PUBLICATION) { EqualiserStore(app, scope) }
    val database: OpenToneDatabase by lazy(LazyThreadSafetyMode.PUBLICATION) { OpenToneDatabase.open(app) }
    val library: Library by lazy(LazyThreadSafetyMode.PUBLICATION) { Library(database) }
    val queueStore: DatabaseQueueStore by lazy(LazyThreadSafetyMode.PUBLICATION) { DatabaseQueueStore(database) }

    /** The listener's YouTube Music session, if they've signed in (sealed with the Keystore). */
    val account: Account by lazy(LazyThreadSafetyMode.PUBLICATION) { Account(app) }

    private val language = { Locale.getDefault().language.ifBlank { "en" } }
    private val region = { Locale.getDefault().country.takeIf { it.length == 2 } ?: "US" }
    val youtube: YouTubeSource by lazy(LazyThreadSafetyMode.PUBLICATION) {
        YouTubeSource(
            YouTubeMusic(language = language, region = region, session = { account.cookies.value?.let(WebSession::parse) }),
            YouTubeStreamResolver(http, region),
        )
    }
    // Kept songs written out to the Music folder are OpenTone's own: listed under Kept, not twice.
    val local: LocalSource by lazy(LazyThreadSafetyMode.PUBLICATION) { LocalSource(app) { uri -> downloads.files.isKept(uri) } }
    val sources: SourceManager by lazy(LazyThreadSafetyMode.PUBLICATION) { SourceManager(listOf(youtube, local), primaryId = youtube.id) }
    val catalog: Catalog by lazy(LazyThreadSafetyMode.PUBLICATION) { Catalog() }

    /** What each catalogue playlist holds, as last seen, for its kept songs to be found offline. */
    val snapshots: PlaylistSnapshots by lazy(LazyThreadSafetyMode.PUBLICATION) { PlaylistSnapshots(app) }

    /** Whether the phone can reach the internet now. */
    val online: Online by lazy(LazyThreadSafetyMode.PUBLICATION) { Online(app) }
    val accountPlaylists by lazy(LazyThreadSafetyMode.PUBLICATION) { AccountPlaylists(app, scope, account, sources, library, online, linked = { playlistSync.linkedRemotes() }) }

    /** Playlists and Liked songs kept in step with the listener's YouTube Music account, each while its sync key is on. */
    val playlistSync by lazy(LazyThreadSafetyMode.PUBLICATION) { PlaylistSync(app, scope, account, sources, library, online) }
    val playback: PlaybackConnection by lazy(LazyThreadSafetyMode.PUBLICATION) { PlaybackConnection(app, scope) }

    /**
     * Songs kept on the phone to play offline, each a file in the listener's Music folder with its
     * words and cover in its tags (the words only when timed lyrics are on, the cover as the source has it).
     */
    val downloads: Downloads by lazy(LazyThreadSafetyMode.PUBLICATION) {
        Downloads(
            app,
            scope,
            lyricsOf = { t ->
                // A video is kept without words, as it plays without them.
                if (t.isVideo) null else {
                    val answer = lyrics.lyrics(LyricsRequest(t.id.toString(), t.title, t.artistLine, t.album?.title, t.durationMs))
                    (answer as? LyricsResult.Found)?.lyrics?.let(LrcWriter::write)
                }
            },
            coverOf = { t ->
                // Asked once, a moment's blip would leave the file without its cover for good: the full size
                // twice more after a pause, then a smaller one.
                val tries = listOfNotNull(t.artwork.url(1200), t.artwork.url(1200), t.artwork.url(1200), t.artwork.url(600))
                withContext(Dispatchers.IO) {
                    var cover: ByteArray? = null
                    for ((i, url) in tries.withIndex()) {
                        if (i > 0) kotlinx.coroutines.delay(1_500L * i)
                        cover = runCatching { http.newCall(Request.Builder().url(url).header("User-Agent", UserAgent).build()).await().use { r -> if (r.isSuccessful) r.body?.bytes()?.takeIf { it.isNotEmpty() && it.size < 4 * 1024 * 1024 } else null } }.getOrNull()
                        if (cover != null) break
                    }
                    cover
                }
            },
        )
    }

    /** Lyrics already on the phone: a song's .lrc, the words in its file, a kept song's own. */
    val localLyrics: LocalLyrics by lazy(LazyThreadSafetyMode.PUBLICATION) { LocalLyrics(app, local, settings) { id -> downloads.keptFile(id) } }

    /** Kept playlists and albums go on being kept: what's added to them later comes down on Wi-Fi. */
    val keepSync: KeepSync by lazy(LazyThreadSafetyMode.PUBLICATION) { KeepSync(app, scope, sources, library, downloads, settings) }

    /** Playlists in and out: files, public playlists' links, OpenTone's own file (core:transfer). */
    val transfer by lazy(LazyThreadSafetyMode.PUBLICATION) { Transfer(app, scope, library, sources, local, http, online) { BuildConfig.VERSION_NAME } }

    /** Whether a lossless-capable output is connected, for addons that ask for one (BitChord's test). */
    val losslessOutput = LosslessOutput

    /** Connects [address] as one of the listener's sources: the addon, or why not. */
    suspend fun connectAddon(address: String) =
        AddonSource.connect(address, http, { settings.addonChoices(address) }, { losslessOutput.capable })

    private val reconnecting = kotlinx.coroutines.sync.Mutex()

    /**
     * Every saved source not yet connected, asked again. At launch the phone may not be online yet, or
     * an addon's server may be waking: one that doesn't answer then is asked when the connection comes
     * back and every two minutes after, never left out for the rest of the session.
     */
    fun reconnectAddons() {
        scope.launch(Dispatchers.IO) {
            if (!reconnecting.tryLock()) return@launch
            try {
                settings.addons.value.filter { sources.of(AddonSource.idFor(it)) == null }.forEach { address ->
                    (connectAddon(address) as? Outcome.Ok)?.value?.let(sources::register)
                }
            } finally {
                reconnecting.unlock()
            }
        }
    }

    private fun startAddonsWatcher() {
        reconnectAddons()
        scope.launch(Dispatchers.IO) { online.now.collect { up -> if (up) reconnectAddons() } }
        scope.launch(Dispatchers.IO) {
            while (true) {
                kotlinx.coroutines.delay(120_000)
                if (online.now.value && settings.addons.value.any { sources.of(AddonSource.idFor(it)) == null }) reconnectAddons()
            }
        }
    }

    internal fun warmBackground() {
        startAddonsWatcher()
    }

    private val appleArt: AppleArt by lazy(LazyThreadSafetyMode.PUBLICATION) {
        AppleArt(
            ArtHttp { url ->
                withContext(Dispatchers.IO) {
                    http.newCall(Request.Builder().url(url).header("User-Agent", UserAgent).build()).execute().use {
                        if (it.isSuccessful) it.body?.string() else null
                    }
                }
            },
            File(app.cacheDir, "artist-art"),
        )
    }

    /** An artist's portrait, lettering and film, kept on the phone; asked only with the listener's consent (the page checks). */
    val artistArt: ArtistArtProvider get() = appleArt

    /** An album's film and the lettering of who made it, on the same terms. */
    val albumArt: AlbumArtProvider get() = appleArt

    /**
     * A song's moving cover: Apple Music's motion artwork (asked only with the listener's consent), then
     * the community's index of looping covers (fetched whole and matched on the phone: nothing is sent).
     */
    val canvases: CanvasProvider by lazy(LazyThreadSafetyMode.PUBLICATION) {
        CanvasChain(
            appleCached = appleArt::cachedSongFilm,
            apple = appleArt::findSongFilm,
            community = CommunityCanvas(
                CanvasHttp { url ->
                    try {
                        withContext(Dispatchers.IO) {
                            http.newCall(Request.Builder().url(url).header("User-Agent", UserAgent).build()).execute().use {
                                if (it.isSuccessful) it.body?.string() else null
                            }
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                },
            ),
        )
    }

    /** Lyrics libraries are asked quickly: words that come after the second chorus are no use to anyone. */
    private val lyricsHttp: LyricsHttp by lazy(LazyThreadSafetyMode.PUBLICATION) {
        object : LyricsHttp {
            private val client by lazy(LazyThreadSafetyMode.PUBLICATION) {
                http.newBuilder().callTimeout(6, TimeUnit.SECONDS).connectTimeout(4, TimeUnit.SECONDS).build()
            }
            override suspend fun get(url: String): Pair<Int, String> = reply(url).let { it.code to it.body }
            override suspend fun reply(url: String): LyricsHttp.Reply {
                val request = Request.Builder().url(url).header("User-Agent", UserAgent).header("Accept", "application/json, text/xml, */*").build()
                // Lyrics are asked from the screen: the answer is read on the I/O threads, not the main one.
                return withContext(Dispatchers.IO) {
                    client.newCall(request).await().use { r ->
                        LyricsHttp.Reply(r.code, r.body?.string().orEmpty(), r.header("Retry-After")?.toLongOrNull())
                    }
                }
            }
        }
    }

    private val lrclib by lazy(LazyThreadSafetyMode.PUBLICATION) { LrclibProvider(lyricsHttp) }

    /**
     * The lyrics libraries, as BitChord and LastWave ask them: those that time words first (Apple's
     * timings through lrc.red, BiniLyrics and BetterLyrics, then LyricsPlus and Unison), then those
     * that time lines (LRCLIB, KuGou). All are asked at once and the best answer kept.
     */
    private val libraries: List<LyricsProvider> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        listOf(
            LrcRed(lyricsHttp),
            BiniLyrics(lyricsHttp),
            BetterLyrics(lyricsHttp),
            LyricsPlus(lyricsHttp),
            Unison(lyricsHttp),
            lrclib,
            KuGou(lyricsHttp),
        )
    }

    /**
     * Timed lyrics from the libraries above (PODIUM's lyrics layer, BitChord's sources), cached on the
     * phone, asked only with the listener's consent and only of the libraries they leave on.
     */
    val lyrics by lazy(LazyThreadSafetyMode.PUBLICATION) {
        LyricsRepository(
            provider = LyricsChain({ libraries.filter { it.id !in settings.lyricsSourcesOff.value } }),
            cache = FileLyricsCache(File(app.cacheDir, "lyrics")),
            consent = { settings.timedLyrics.value },
        )
    }

    /** Every library, in the order it's preferred, for Settings. */
    val lyricsLibraries: List<LyricsProvider> get() = libraries
}

@HiltAndroidApp
class OpenToneApp : Application(), PlaybackEnvironment, SingletonImageLoader.Factory {
    val container: Container by lazy { Container(this) }

    override fun onCreate() {
        super.onCreate()
        CrashNote.keep(this)
        // Pre-warm Coil disk cache and stagger secondary background managers off cold start.
        CoroutineScope(SupervisorJob() + Dispatchers.IO + kotlinx.coroutines.CoroutineExceptionHandler { _, t ->
            android.util.Log.e("OpenTone", "Background startup error", t)
        }).launch {
            kotlinx.coroutines.delay(250L)
            runCatching { coil3.SingletonImageLoader.get(this@OpenToneApp) }
            kotlinx.coroutines.delay(1_600L)
            val c = container
            runCatching { c.warmBackground() }
            runCatching { c.downloads.start() }
            kotlinx.coroutines.delay(350L)
            runCatching { LosslessOutput.init(this@OpenToneApp) }
            kotlinx.coroutines.delay(450L)
            keepCoversOffline()
            runCatching { c.keepSync.start() }
            kotlinx.coroutines.delay(500L)
            runCatching { c.playlistSync.start() }
            runCatching { c.accountPlaylists.start() }
            runCatching {
                com.aerouslabs.opentone.player.cast.CastController.ensureStarted(this@OpenToneApp)
                com.aerouslabs.opentone.cast.CastStage(this@OpenToneApp, c).start(c.scope)
            }
        }
    }

    /**
     * A kept song plays without a connection, so its cover must show without one too: each kept song's
     * cover, at every size the catalogue gives, is fetched into the image cache once as it's kept.
     */
    private fun keepCoversOffline() {
        val fetched = HashSet<String>()
        container.scope.launch(Dispatchers.IO) {
            runCatching {
                val loader = coil3.SingletonImageLoader.get(this@OpenToneApp)
                container.downloads.entries.collect { entries ->
                    runCatching {
                        entries.values.filter { it.status == com.aerouslabs.opentone.player.Downloads.Status.Kept }
                            .flatMap { e -> e.track.artwork.sizes.map { it.url } }
                            .filter { it.startsWith("http") && fetched.add(it) }
                            .forEach { url ->
                                loader.enqueue(
                                    coil3.request.ImageRequest.Builder(this@OpenToneApp).data(url)
                                        .memoryCachePolicy(coil3.request.CachePolicy.DISABLED).build(),
                                )
                            }
                    }
                }
            }
        }
    }

    // --- The engine's needs ---

    override suspend fun stream(id: MediaId, purpose: StreamPurpose, track: Track?): Outcome<Stream> =
        container.sources.stream(id, container.settings.efficient.value, purpose, track)
    override fun invalidate(id: MediaId) = container.sources.invalidate(id)
    override fun keptFile(id: MediaId): android.net.Uri? = container.downloads.keptFile(id)
    override fun knownTrack(id: MediaId): Track? = container.downloads.entries.value[id]?.track?.takeIf { it.title.isNotBlank() }
    override val queueStore: QueueStore get() = container.queueStore
    override val recorder: PlayRecorder get() = container.library
    override val http: OkHttpClient get() = container.http
    private val richBassProfile = EqProfile(
        id = "opentone:rich_bass",
        name = "Rich Bass",
        kind = com.aerouslabs.opentone.core.model.EqKind.Tuning,
        filters = listOf(
            com.aerouslabs.opentone.core.model.EqFilter(com.aerouslabs.opentone.core.model.EqShape.LowShelf, 95f, 3.8f, 0.72f),
            com.aerouslabs.opentone.core.model.EqFilter(com.aerouslabs.opentone.core.model.EqShape.Peak, 55f, 2.2f, 1.0f),
        ),
        detail = "Clean warm low-end boost",
    )

    override val equaliser: StateFlow<EqProfile?> by lazy {
        combine(container.equaliser.shaping, container.settings.richBass) { custom, bass ->
            custom ?: if (bass) richBassProfile else null
        }.stateIn(CoroutineScope(SupervisorJob() + Dispatchers.IO), SharingStarted.Lazily, null)
    }
    override val crossfadeSeconds: StateFlow<Int> get() = container.settings.crossfade
    override val automix: StateFlow<Boolean> get() = container.settings.automix
    override val replayGain: StateFlow<Int> get() = container.settings.replayGain
    override val bitPerfect: StateFlow<Boolean> get() = container.settings.bitPerfect
    override val incognito: StateFlow<Boolean> get() = container.settings.incognitoMode
    override val lockscreenLyrics: StateFlow<Boolean> get() = container.settings.lockscreenLyrics
    override suspend fun timedLyricsForLockscreen(track: Track): List<Pair<Long, String>> {
        val res = container.lyrics.lyrics(
            LyricsRequest(track.id.toString(), track.title, track.artistLine, track.album?.title, track.durationMs),
        )
        val synced = (res as? LyricsResult.Found)?.lyrics as? com.aerouslabs.opentone.core.lyrics.Lyrics.Synced
        return synced?.lines?.map { it.startMs to it.text }.orEmpty()
    }
    override fun preferredArtists(): Set<String> =
        container.settings.favoriteArtists.value +
            container.library.likedNow().orEmpty().flatMap { it.artists }.map { it.name }
    override fun preferredGenres(): Set<String> = container.settings.favoriteGenres.value
    override suspend fun suggestionsAfter(track: Track): List<Track> {
        val source = container.sources.of(track.id) ?: return emptyList()
        val next = (source.upNext(track.copy(context = null)) as? Outcome.Ok)?.value?.tracks.orEmpty()
            .filter { it.id != track.id }
        if (next.size >= 4) return next
        val artistHint = track.artists.firstOrNull()?.name ?: container.settings.favoriteArtists.value.firstOrNull().orEmpty()
        val genreHint = container.settings.favoriteGenres.value.firstOrNull().orEmpty()
        val query = "$artistHint $genreHint song".trim()
        val extra = if (query.isNotEmpty()) {
            (source.searchSongs(query) as? Outcome.Ok)?.value?.items.orEmpty().filter { it.id != track.id }
        } else {
            emptyList()
        }
        return (next + extra).distinctBy { it.id }
    }
    override val lateCopies: kotlinx.coroutines.flow.Flow<MediaId> get() = container.sources.lateCopies
    override fun lateCopy(id: MediaId): Stream? = container.sources.lateCopy(id)
    override fun hearingCopy(id: MediaId, hearing: Boolean) = if (hearing) container.sources.hearing(id) else container.sources.notHearing(id)
    override fun adoptCopy(id: MediaId): Boolean = container.sources.adopt(id)
    override fun dropLateCopy(id: MediaId) = container.sources.dropLate(id)

    override fun widgetsChanged() = com.aerouslabs.opentone.widget.MediaWidget.refresh(this)

    override fun sessionActivity(): PendingIntent? = PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    // --- Artwork ---

    private val imageHttp: OkHttpClient by lazy {
        val dispatcher = okhttp3.Dispatcher().apply {
            maxRequests = 48
            maxRequestsPerHost = 12
        }
        OkHttpClient.Builder()
            .dispatcher(dispatcher)
            .connectTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(12, java.util.concurrent.TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        .components {
            add(OkHttpNetworkFetcherFactory(callFactory = { imageHttp }))
            add(AudioArtFetcher.Factory(context))
        }
        .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.25).build() }
        .diskCache {
            val dir = cacheDir.resolve("artwork")
            runCatching {
                DiskCache.Builder().directory(dir.toOkioPath()).maxSizeBytes(128L * 1024 * 1024).build()
            }.getOrElse {
                runCatching { dir.deleteRecursively() }
                DiskCache.Builder().directory(dir.apply { mkdirs() }.toOkioPath()).maxSizeBytes(64L * 1024 * 1024).build()
            }
        }
        .crossfade(240)
        .build()
}
