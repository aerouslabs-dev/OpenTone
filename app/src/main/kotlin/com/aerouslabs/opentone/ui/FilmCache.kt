package com.aerouslabs.opentone.ui

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import java.io.File

/**
 * Where artists' films are kept once they've been fetched, so a page opened again starts its film
 * at once. Built on Dispatchers.IO so SimpleCache's directory scan never runs on the main thread.
 */
@OptIn(UnstableApi::class)
object FilmCache {
    private const val MaxBytes = 400L * 1024 * 1024
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile private var cache: SimpleCache? = null
    @Volatile private var deferred: Deferred<SimpleCache>? = null

    fun ifReady(): SimpleCache? = cache

    suspend fun ofAsync(context: Context): SimpleCache = cache ?: deferred(context.applicationContext).await()

    private fun deferred(app: Context): Deferred<SimpleCache> = deferred ?: synchronized(this) {
        deferred ?: ioScope.async {
            cache ?: runCatching {
                SimpleCache(
                    File(app.cacheDir, "films"),
                    LeastRecentlyUsedCacheEvictor(MaxBytes),
                    StandaloneDatabaseProvider(app),
                )
            }.getOrElse {
                val fallback = File(app.cacheDir, "films-recovered-${System.currentTimeMillis()}").apply { mkdirs() }
                SimpleCache(fallback, LeastRecentlyUsedCacheEvictor(MaxBytes), StandaloneDatabaseProvider(app))
            }.also { cache = it }
        }.also { deferred = it }
    }

    fun of(context: Context): SimpleCache = cache ?: runBlocking(Dispatchers.IO) {
        ofAsync(context)
    }
}
