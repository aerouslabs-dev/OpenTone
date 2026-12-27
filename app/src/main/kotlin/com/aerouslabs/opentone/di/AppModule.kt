package com.aerouslabs.opentone.di

import android.content.Context
import com.aerouslabs.opentone.AccountPlaylists
import com.aerouslabs.opentone.Container
import com.aerouslabs.opentone.KeepSync
import com.aerouslabs.opentone.LocalLyrics
import com.aerouslabs.opentone.Online
import com.aerouslabs.opentone.OpenToneApp
import com.aerouslabs.opentone.PlaylistSync
import com.aerouslabs.opentone.core.data.Account
import com.aerouslabs.opentone.core.data.DatabaseQueueStore
import com.aerouslabs.opentone.core.data.EqualiserStore
import com.aerouslabs.opentone.core.data.Library
import com.aerouslabs.opentone.core.data.PlaylistSnapshots
import com.aerouslabs.opentone.core.data.Settings
import com.aerouslabs.opentone.core.data.SourceManager
import com.aerouslabs.opentone.core.data.db.OpenToneDatabase
import com.aerouslabs.opentone.core.lyrics.LyricsRepository
import com.aerouslabs.opentone.core.model.AlbumArtProvider
import com.aerouslabs.opentone.core.model.ArtistArtProvider
import com.aerouslabs.opentone.core.model.CanvasProvider
import com.aerouslabs.opentone.player.Downloads
import com.aerouslabs.opentone.player.PlaybackConnection
import com.aerouslabs.opentone.sources.local.LocalSource
import com.aerouslabs.opentone.transfer.Transfer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideContainer(@ApplicationContext context: Context): Container =
        (context.applicationContext as OpenToneApp).container

    @Provides
    @Singleton
    fun provideOkHttp(container: Container): OkHttpClient = container.http

    @Provides
    @Singleton
    fun provideSettings(container: Container): Settings = container.settings

    @Provides
    @Singleton
    fun provideEqualiserStore(container: Container): EqualiserStore = container.equaliser

    @Provides
    @Singleton
    fun provideDatabase(container: Container): OpenToneDatabase = container.database

    @Provides
    @Singleton
    fun provideLibrary(container: Container): Library = container.library

    @Provides
    @Singleton
    fun provideQueueStore(container: Container): DatabaseQueueStore = container.queueStore

    @Provides
    @Singleton
    fun provideAccount(container: Container): Account = container.account

    @Provides
    @Singleton
    fun provideLocalSource(container: Container): LocalSource = container.local

    @Provides
    @Singleton
    fun provideSourceManager(container: Container): SourceManager = container.sources

    @Provides
    @Singleton
    fun providePlaybackConnection(container: Container): PlaybackConnection = container.playback

    @Provides
    @Singleton
    fun provideDownloads(container: Container): Downloads = container.downloads

    @Provides
    @Singleton
    fun provideLyricsRepository(container: Container): LyricsRepository = container.lyrics

    @Provides
    @Singleton
    fun provideLocalLyrics(container: Container): LocalLyrics = container.localLyrics

    @Provides
    @Singleton
    fun provideOnline(container: Container): Online = container.online

    @Provides
    @Singleton
    fun providePlaylistSnapshots(container: Container): PlaylistSnapshots = container.snapshots

    @Provides
    @Singleton
    fun providePlaylistSync(container: Container): PlaylistSync = container.playlistSync

    @Provides
    @Singleton
    fun provideAccountPlaylists(container: Container): AccountPlaylists = container.accountPlaylists

    @Provides
    @Singleton
    fun provideKeepSync(container: Container): KeepSync = container.keepSync

    @Provides
    @Singleton
    fun provideTransfer(container: Container): Transfer = container.transfer

    @Provides
    @Singleton
    fun provideArtistArtProvider(container: Container): ArtistArtProvider = container.artistArt

    @Provides
    @Singleton
    fun provideAlbumArtProvider(container: Container): AlbumArtProvider = container.albumArt

    @Provides
    @Singleton
    fun provideCanvasProvider(container: Container): CanvasProvider = container.canvases
}
