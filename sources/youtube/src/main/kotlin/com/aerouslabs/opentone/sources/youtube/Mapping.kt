package com.aerouslabs.opentone.sources.youtube

import com.aerouslabs.opentone.core.model.AlbumPage
import com.aerouslabs.opentone.core.model.AlbumRef
import com.aerouslabs.opentone.core.model.ArtistRef
import com.aerouslabs.opentone.core.model.Artwork
import com.aerouslabs.opentone.core.model.ArtworkSize
import com.aerouslabs.opentone.core.model.Charts
import com.aerouslabs.opentone.core.model.Destination
import com.aerouslabs.opentone.core.model.Explore
import com.aerouslabs.opentone.core.model.Feed
import com.aerouslabs.opentone.core.model.FeedFilter
import com.aerouslabs.opentone.core.model.FeedSection
import com.aerouslabs.opentone.core.model.Lyrics
import com.aerouslabs.opentone.core.model.MediaEntity
import com.aerouslabs.opentone.core.model.MediaId
import com.aerouslabs.opentone.core.model.MediaKind
import com.aerouslabs.opentone.core.model.Outcome
import com.aerouslabs.opentone.core.model.PageToken
import com.aerouslabs.opentone.core.model.PlayContext
import com.aerouslabs.opentone.core.model.PlaylistPage
import com.aerouslabs.opentone.core.model.SearchFilter
import com.aerouslabs.opentone.core.model.SearchResults
import com.aerouslabs.opentone.core.model.SectionStyle
import com.aerouslabs.opentone.core.model.SourceError
import com.aerouslabs.opentone.core.model.Suggestions
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.core.model.UpNext
import com.aerouslabs.opentone.ytmusic.Album
import com.aerouslabs.opentone.ytmusic.Artist
import com.aerouslabs.opentone.ytmusic.ArtistPage
import com.aerouslabs.opentone.ytmusic.BrowsePage
import com.aerouslabs.opentone.ytmusic.ChartsPage
import com.aerouslabs.opentone.ytmusic.Collection
import com.aerouslabs.opentone.ytmusic.Continuation
import com.aerouslabs.opentone.ytmusic.Country
import com.aerouslabs.opentone.ytmusic.ExplorePage
import com.aerouslabs.opentone.ytmusic.HomePage
import com.aerouslabs.opentone.ytmusic.Item
import com.aerouslabs.opentone.ytmusic.Link
import com.aerouslabs.opentone.ytmusic.MoodGroup
import com.aerouslabs.opentone.ytmusic.Playlist
import com.aerouslabs.opentone.ytmusic.Podcast
import com.aerouslabs.opentone.ytmusic.Ref
import com.aerouslabs.opentone.ytmusic.Shelf
import com.aerouslabs.opentone.ytmusic.ShelfStyle
import com.aerouslabs.opentone.ytmusic.Song
import com.aerouslabs.opentone.ytmusic.Thumbnail
import com.aerouslabs.opentone.ytmusic.WatchTarget
import com.aerouslabs.opentone.ytmusic.YtError
import com.aerouslabs.opentone.ytmusic.YtResult
import com.aerouslabs.opentone.ytmusic.urlFor
import com.aerouslabs.opentone.ytmusic.MediaKind as YtKind

/*
 * YouTube Music's answers as OpenTone's model. Ids are `ytm:` plus the service's own key: a video id
 * for tracks, a browse id for albums (MPRE…), artists (UC…) and shows, a playlist id (no VL) for
 * playlists. Only this module reads those keys.
 */

internal const val SOURCE = "ytm"

internal fun id(key: String) = MediaId.of(SOURCE, key)

internal fun <T, R> YtResult<T>.toOutcome(transform: (T) -> R): Outcome<R> = when (this) {
    is YtResult.Success -> Outcome.Ok(transform(value))
    is YtResult.Failure -> Outcome.Err(error.toSourceError())
}

internal fun YtError.toSourceError(): SourceError = when (this) {
    YtError.Offline -> SourceError.Offline
    YtError.Network -> SourceError.Network
    is YtError.Server -> SourceError.Server(code)
    is YtError.RateLimited -> SourceError.RateLimited(retryAfterMs)
    YtError.AuthRequired -> SourceError.AuthRequired
    YtError.AuthExpired -> SourceError.AuthExpired
    is YtError.NotFound -> SourceError.NotFound(what)
}

// Continuations travel as page tokens: "b:" when the token goes in the body, "q:" in the query.
internal fun Continuation.toToken() = PageToken((if (inBody) "b:" else "q:") + token)

internal fun PageToken.toContinuation() = Continuation(value.substring(2), inBody = value.startsWith("b:"))

internal fun Destination.toYt() = com.aerouslabs.opentone.ytmusic.Destination(key, params)

internal fun com.aerouslabs.opentone.ytmusic.Destination.toDestination() = Destination(SOURCE, browseId, params)

/**
 * The service's images, plus the sizes its image hosts make on request (album and artist art), so
 * screens can ask for exactly what they draw.
 */
internal fun List<Thumbnail>.toArtwork(): Artwork {
    if (isEmpty()) return Artwork.None
    val given = map { ArtworkSize(it.url, it.width, it.height) }
    val largest = last()
    val host = largest.url.substringAfter("://").substringBefore('/')
    val resizable = host.endsWith("googleusercontent.com") || host.endsWith("ggpht.com")
    if (!resizable) return Artwork(given)
    val made = RESIZED.mapNotNull { px ->
        val url = urlFor(px) ?: return@mapNotNull null
        val height = if (largest.width > 0 && largest.height > 0) px * largest.height / largest.width else px
        ArtworkSize(url, px, height)
    }
    return Artwork((given + made).distinctBy { it.width }.sortedBy { it.width })
}

private val RESIZED = listOf(226, 544, 1080, 1440)

internal fun Ref.toArtistRef() = ArtistRef(name, browseId?.let { id(it) })

internal fun Song.toTrack(): Track = Track(
    id = id(videoId),
    title = title,
    artists = artists.map { it.toArtistRef() },
    album = album?.let { AlbumRef(it.name, it.browseId?.let { b -> id(b) }) },
    durationMs = durationMs,
    artwork = thumbnails.toArtwork(),
    kind = when (kind) {
        YtKind.SONG -> MediaKind.SONG
        YtKind.MUSIC_VIDEO -> MediaKind.MUSIC_VIDEO
        YtKind.VIDEO -> MediaKind.VIDEO
        YtKind.EPISODE -> MediaKind.EPISODE
    },
    explicit = explicit,
    trackNumber = trackNumber,
    year = year,
    plays = plays,
    available = playable,
    context = if (playlistId != null || playParams != null) PlayContext(playlistId, playParams) else null,
    subtitle = subtitle,
)

internal fun Album.toAlbum() = com.aerouslabs.opentone.core.model.Album(
    id = id(browseId),
    title = title,
    artists = artists.map { it.toArtistRef() },
    year = year,
    artwork = thumbnails.toArtwork(),
    type = type,
    explicit = explicit,
    subtitle = subtitle,
)

internal fun Artist.toArtist() = com.aerouslabs.opentone.core.model.Artist(id(browseId), title, thumbnails.toArtwork(), subtitle)

internal fun Playlist.toPlaylist() =
    com.aerouslabs.opentone.core.model.Playlist(id(playlistId), title, author, trackCount, thumbnails.toArtwork(), subtitle)

internal fun Podcast.toPodcast() = com.aerouslabs.opentone.core.model.Podcast(id(browseId), title, author, thumbnails.toArtwork(), subtitle)

internal fun Link.toLink() = com.aerouslabs.opentone.core.model.Link(title, destination.toDestination(), color, icon)

internal fun Item.toEntity(): MediaEntity = when (this) {
    is Song -> toTrack()
    is Album -> toAlbum()
    is Artist -> toArtist()
    is Playlist -> toPlaylist()
    is Podcast -> toPodcast()
    is Link -> toLink()
}

internal fun Shelf.toSection() = FeedSection(
    title = title,
    items = items.map { it.toEntity() },
    strapline = strapline,
    style = when (style) {
        ShelfStyle.CAROUSEL -> SectionStyle.CAROUSEL
        ShelfStyle.ROWS -> SectionStyle.ROWS
        ShelfStyle.LIST -> SectionStyle.LIST
        ShelfStyle.GRID -> SectionStyle.GRID
    },
    wide = wide,
    more = more?.toDestination(),
)

internal fun HomePage.toFeed() = Feed(
    sections = shelves.map { it.toSection() },
    filters = chips.map { FeedFilter(it.title, it.destination.toDestination()) },
    backdrop = background.toArtwork(),
    next = continuation?.toToken(),
)

internal fun BrowsePage.toFeed() = Feed(sections = shelves.map { it.toSection() }, title = title, next = continuation?.toToken())

internal fun ExplorePage.toExplore() = Explore(links.map { it.toLink() }, shelves.map { it.toSection() })

internal fun Country.toCountry() = com.aerouslabs.opentone.core.model.Country(code, name)

internal fun ChartsPage.toCharts() = Charts(country?.toCountry(), countries.map { it.toCountry() }, shelves.map { it.toSection() })

internal fun MoodGroup.toMoodGroup() = com.aerouslabs.opentone.core.model.MoodGroup(title, moods.map { it.toLink() })

internal fun Collection.toAlbumPage(browseId: String) = AlbumPage(
    album = com.aerouslabs.opentone.core.model.Album(
        id = id(browseId),
        title = title,
        artists = artists.map { it.toArtistRef() },
        year = year,
        artwork = thumbnails.toArtwork(),
        subtitle = subtitle,
    ),
    // Album rows rarely carry their own art or album: they're the album's.
    tracks = tracks.map { song ->
        val t = song.toTrack()
        t.copy(
            artwork = if (t.artwork.isEmpty) thumbnails.toArtwork() else t.artwork,
            album = t.album ?: AlbumRef(title, id(browseId)),
            artists = t.artists.ifEmpty { artists.map { it.toArtistRef() } },
            context = t.context ?: playlistId?.let { PlayContext(it, null) },
        )
    },
    details = secondSubtitle,
    description = description,
    next = continuation?.toToken(),
)

internal fun Collection.toPlaylistPage(playlistId: String) = PlaylistPage(
    playlist = com.aerouslabs.opentone.core.model.Playlist(
        id = id(playlistId),
        title = title,
        author = artists.firstOrNull()?.name,
        trackCount = trackCount,
        artwork = thumbnails.toArtwork(),
        subtitle = subtitle,
    ),
    tracks = tracks.map { song -> song.toTrack().let { it.copy(context = it.context ?: PlayContext(playlistId, null)) } },
    details = secondSubtitle,
    description = description,
    next = continuation?.toToken(),
    editable = editable,
)

internal fun ArtistPage.toArtistPage(browseId: String) = com.aerouslabs.opentone.core.model.ArtistPage(
    artist = com.aerouslabs.opentone.core.model.Artist(id(browseId), name, thumbnails.toArtwork(), monthlyAudience),
    description = description,
    subscribers = subscribers,
    monthlyAudience = monthlyAudience,
    sections = shelves.map { it.toSection() },
    topTracks = songs.map { it.toTrack() },
    radio = radio?.toContext(),
    shuffle = shuffle?.toContext(),
)

internal fun WatchTarget.toContext() = PlayContext(playlistId, params)

internal fun com.aerouslabs.opentone.ytmusic.SearchPage.toResults() = SearchResults(
    items = items.map { it.toEntity() },
    filters = filters.map { SearchFilter(it.label, it.params) },
    next = continuation?.toToken(),
)

internal fun com.aerouslabs.opentone.ytmusic.Suggestions.toSuggestions() = Suggestions(queries, items.map { it.toEntity() })

internal fun com.aerouslabs.opentone.ytmusic.UpNext.toUpNext() = UpNext(
    tracks = songs.map { it.toTrack() },
    next = continuation?.toToken(),
    lyrics = lyrics?.toDestination(),
    related = related?.toDestination(),
)

internal fun com.aerouslabs.opentone.ytmusic.Lyrics.toLyrics() = Lyrics(text, source)
