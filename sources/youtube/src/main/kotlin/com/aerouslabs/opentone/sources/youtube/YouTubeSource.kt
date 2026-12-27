package com.aerouslabs.opentone.sources.youtube

import com.aerouslabs.opentone.ytmusic.YtResult
import com.aerouslabs.opentone.core.model.AccountEntry
import com.aerouslabs.opentone.core.model.AccountPlaylist
import com.aerouslabs.opentone.core.model.AlbumPage
import com.aerouslabs.opentone.core.model.VideoStream
import com.aerouslabs.opentone.core.model.ArtistPage
import com.aerouslabs.opentone.core.model.Capability
import com.aerouslabs.opentone.core.model.Charts
import com.aerouslabs.opentone.core.model.Destination
import com.aerouslabs.opentone.core.model.Explore
import com.aerouslabs.opentone.core.model.Feed
import com.aerouslabs.opentone.core.model.FeedFilter
import com.aerouslabs.opentone.core.model.FeedSection
import com.aerouslabs.opentone.core.model.Lyrics
import com.aerouslabs.opentone.core.model.MediaEntity
import com.aerouslabs.opentone.core.model.MediaId
import com.aerouslabs.opentone.core.model.MoodGroup
import com.aerouslabs.opentone.core.model.MusicSource
import com.aerouslabs.opentone.core.model.Outcome
import com.aerouslabs.opentone.core.model.Page
import com.aerouslabs.opentone.core.model.PageToken
import com.aerouslabs.opentone.core.model.PlaylistPage
import com.aerouslabs.opentone.core.model.SearchFilter
import com.aerouslabs.opentone.core.model.SearchResults
import com.aerouslabs.opentone.core.model.SourceError
import com.aerouslabs.opentone.core.model.Stream
import com.aerouslabs.opentone.core.model.Suggestions
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.core.model.UpNext
import com.aerouslabs.opentone.ytmusic.Chip
import com.aerouslabs.opentone.ytmusic.WatchTarget
import com.aerouslabs.opentone.ytmusic.YouTubeMusic

/** YouTube Music as a [MusicSource]: its whole catalogue, and its audio through [streams]. */
class YouTubeSource(
    private val yt: YouTubeMusic,
    private val streams: YouTubeStreamResolver,
) : MusicSource {

    override val id = SOURCE
    override val name = "YouTube Music"
    override val capabilities = setOf(
        Capability.HOME, Capability.EXPLORE, Capability.CHARTS, Capability.MOODS, Capability.SEARCH, Capability.ALBUMS,
        Capability.ARTISTS, Capability.PLAYLISTS, Capability.RADIO, Capability.LYRICS, Capability.STREAM,
    )

    override suspend fun home(): Outcome<Feed> = yt.home().toOutcome { it.toFeed() }

    override suspend fun homeMore(token: PageToken): Outcome<Feed> = yt.homeMore(token.toContinuation()).toOutcome { it.toFeed() }

    override suspend fun filter(filter: FeedFilter): Outcome<Feed> =
        yt.home(Chip(filter.title, filter.destination.toYt())).toOutcome { it.toFeed() }

    override suspend fun explore(): Outcome<Explore> = yt.explore().toOutcome { it.toExplore() }

    override suspend fun charts(countryCode: String?): Outcome<Charts> = yt.charts(countryCode).toOutcome { it.toCharts() }

    override suspend fun moods(): Outcome<List<MoodGroup>> = yt.moods().toOutcome { groups -> groups.map { it.toMoodGroup() } }

    override suspend fun browse(destination: Destination): Outcome<Feed> = when (destination.key) {
        // Explore's entries that are pages of their own kind.
        YouTubeMusic.CHARTS -> charts(null).let { r -> if (r is Outcome.Ok) Outcome.Ok(Feed(r.value.sections, title = "Charts")) else r as Outcome.Err }
        // A "See all" that is a playlist (Explore's Trending, say): its songs and videos, as one section.
        else -> if (destination.key.startsWith("VL")) {
            yt.playlist(destination.key).toOutcome { c ->
                val page = c.toPlaylistPage(destination.key.removePrefix("VL"))
                Feed(
                    sections = listOf(com.aerouslabs.opentone.core.model.FeedSection(page.playlist.title, page.tracks, wide = page.tracks.isNotEmpty() && page.tracks.all { it.kind == com.aerouslabs.opentone.core.model.MediaKind.MUSIC_VIDEO || it.kind == com.aerouslabs.opentone.core.model.MediaKind.VIDEO })),
                    title = page.playlist.title,
                )
            }
        } else {
            yt.browse(destination.toYt()).toOutcome { it.toFeed() }
        }
    }


    override suspend fun browseMore(token: PageToken): Outcome<Feed> = yt.browseMore(token.toContinuation()).toOutcome { it.toFeed() }

    /** Albums filed by their music videos are played as their songs, where the songs can be found ([SongVersions]). */
    private val versions = SongVersions(yt)

    override suspend fun album(id: MediaId): Outcome<AlbumPage> {
        val page = yt.album(id.key)
        val album = (page as? YtResult.Success)?.value ?: return page.toOutcome { it.toAlbumPage(id.key) }
        return YtResult.Success(versions.songsOf(album)).toOutcome { it.toAlbumPage(id.key) }
    }

    override suspend fun artist(id: MediaId): Outcome<ArtistPage> = yt.artist(id.key).toOutcome { it.toArtistPage(id.key) }

    override suspend fun account(): Outcome<com.aerouslabs.opentone.core.model.ListenerAccount> =
        yt.account().toOutcome { com.aerouslabs.opentone.core.model.ListenerAccount(it.name, it.handle, it.photo.toArtwork()) }

    override suspend fun accountPlaylists(): Outcome<List<com.aerouslabs.opentone.core.model.Playlist>> {
        val first = yt.library(YouTubeMusic.LIBRARY_PLAYLISTS)
        val page = (first as? com.aerouslabs.opentone.ytmusic.YtResult.Success)?.value ?: return first.toOutcome { emptyList() }
        val all = page.items.toMutableList()
        var next = page.continuation
        // A long library comes a page at a time; twenty pages is far past any real one.
        var pages = 0
        while (next != null && pages++ < 20) {
            val more = (yt.libraryMore(next) as? com.aerouslabs.opentone.ytmusic.YtResult.Success)?.value ?: break
            all += more.items
            next = more.continuation
        }
        return Outcome.Ok(all.map { it.toEntity() }.filterIsInstance<com.aerouslabs.opentone.core.model.Playlist>().distinctBy { it.id })
    }

    override suspend fun playlist(id: MediaId): Outcome<PlaylistPage> = yt.playlist(id.key).toOutcome { it.toPlaylistPage(id.key) }

    // --- The listener's own account, changed ----------------------------------------------------------

    override suspend fun accountPlaylist(id: MediaId): Outcome<AccountPlaylist> =
        yt.playlistWhole(id.key).toOutcome { c ->
            val page = c.toPlaylistPage(id.key.removePrefix("VL"))
            AccountPlaylist(page.playlist, c.tracks.zip(page.tracks) { song, track -> AccountEntry(track, song.setVideoId) }, c.editable)
        }

    override suspend fun createAccountPlaylist(title: String, description: String?, tracks: List<Track>): Outcome<MediaId> =
        yt.createPlaylist(title, description, tracks.videoIds()).toOutcome { id(it) }

    override suspend fun addToAccountPlaylist(id: MediaId, tracks: List<Track>): Outcome<Unit> {
        val ids = tracks.videoIds()
        return if (ids.isEmpty()) Outcome.Ok(Unit) else yt.addToPlaylist(id.key, ids).toOutcome { }
    }

    override suspend fun removeFromAccountPlaylist(id: MediaId, entries: List<AccountEntry>): Outcome<Unit> {
        // Without its own id there, an entry can't be named to the account: none is taken out on a guess.
        val named = entries.filter { it.track.id.source == SOURCE }.map { e -> e.track.id.key to (e.entryId ?: return Outcome.Err(SourceError.NotFound("entry"))) }
        return if (named.isEmpty()) Outcome.Ok(Unit) else yt.removeFromPlaylist(id.key, named).toOutcome { }
    }

    override suspend fun renameAccountPlaylist(id: MediaId, title: String): Outcome<Unit> = yt.renamePlaylist(id.key, title).toOutcome { }

    override suspend fun deleteAccountPlaylist(id: MediaId): Outcome<Unit> = yt.deletePlaylist(id.key).toOutcome { }

    override suspend fun accountLiked(): Outcome<List<Track>> =
        yt.playlistWhole(YouTubeMusic.LIKED_PLAYLIST).toOutcome { c -> c.tracks.map { it.toTrack() } }

    override suspend fun setAccountLiked(track: Track, liked: Boolean): Outcome<Unit> =
        if (track.id.source != SOURCE) Outcome.Err(SourceError.Unsupported) else yt.like(track.id.key, liked).toOutcome { }

    /** The songs of [this] that are YouTube Music's, each once. */
    private fun List<Track>.videoIds(): List<String> = filter { it.id.source == SOURCE }.map { it.id.key }.distinct()

    override suspend fun tracksMore(token: PageToken): Outcome<Page<Track>> =
        yt.tracksMore(token.toContinuation()).toOutcome { p -> Page(p.items.map { it.toTrack() }, p.continuation?.toToken()) }

    override suspend fun search(query: String, filter: SearchFilter?): Outcome<SearchResults> =
        yt.search(query, filter?.let { com.aerouslabs.opentone.ytmusic.SearchFilter(it.label, it.key) }).toOutcome { it.toResults() }

    override suspend fun searchMore(query: String, token: PageToken): Outcome<Page<MediaEntity>> =
        yt.searchMore(query, token.toContinuation()).toOutcome { p -> Page(p.items.map { it.toEntity() }, p.continuation?.toToken()) }

    override suspend fun searchSongs(query: String, token: PageToken?): Outcome<Page<Track>> =
        if (token == null) {
            yt.searchSongs(query).toOutcome { p -> Page(p.items.mapNotNull { it.toEntity() as? Track }, p.continuation?.toToken()) }
        } else {
            yt.searchSongsMore(query, token.toContinuation()).toOutcome { p -> Page(p.items.mapNotNull { it.toEntity() as? Track }, p.continuation?.toToken()) }
        }

    override suspend fun suggestions(input: String): Outcome<Suggestions> = yt.suggestions(input).toOutcome { it.toSuggestions() }

    override suspend fun upNext(track: Track): Outcome<UpNext> {
        if (track.id.source != SOURCE) return Outcome.Err(SourceError.Unsupported)
        val ctx = track.context
        val target = if (ctx?.key != null) WatchTarget(track.id.key, ctx.key, ctx.params) else WatchTarget.radio(track.id.key)
        return yt.upNext(target).toOutcome { it.toUpNext() }
    }

    override suspend fun lyrics(destination: Destination): Outcome<Lyrics?> = yt.lyrics(destination.toYt()).toOutcome { it?.toLyrics() }

    override suspend fun related(destination: Destination): Outcome<List<FeedSection>> =
        yt.related(destination.toYt()).toOutcome { shelves -> shelves.map { it.toSection() } }

    override suspend fun stream(id: MediaId, efficient: Boolean): Outcome<Stream> = streams.resolve(id.key, efficient)

    override suspend fun video(id: MediaId, maxHeight: Int): Outcome<VideoStream> = streams.video(id.key, maxHeight)

    override fun invalidate(id: MediaId) = streams.forget(id.key)
}
