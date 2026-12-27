package com.aerouslabs.opentone.player

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import com.aerouslabs.opentone.core.model.MediaId
import com.aerouslabs.opentone.core.model.Outcome
import com.aerouslabs.opentone.core.model.StreamPurpose
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Debug builds only: how fast a song's stream comes via [MeldRangeDataSource] bounded ranges vs a single request.
 * Nothing is kept: the bytes are read and let go.
 */
@UnstableApi
object StreamSpeedCheck {
    suspend fun measure(context: Context, id: MediaId, bytes: Long = 3L * 1024 * 1024): List<String> = withContext(Dispatchers.IO) {
        val env = context.applicationContext as PlaybackEnvironment
        val stream = when (val r = env.stream(id, StreamPurpose.KEEP)) {
            is Outcome.Ok -> r.value
            is Outcome.Err -> return@withContext listOf("FAIL couldn't resolve the stream: ${r.error}")
        }
        fun plain() = DefaultDataSource.Factory(context, AudioStore.http(env)).createDataSource()
        fun meldSource() = MeldRangeDataSource.Factory(context, env, StreamPurpose.LISTEN, captureToCache = false).createDataSource()
        val spec = DataSpec.Builder().setUri(stream.url).setHttpRequestHeaders(stream.headers).build()
        val meldSpec = DataSpec.Builder().setUri(android.net.Uri.parse("opentone://track/${id.value}")).build()
        val out = mutableListOf("stream: ${stream.contentLength ?: "?"} bytes, ${android.net.Uri.parse(stream.url).host}")
        read(meldSource(), meldSpec, 64L * 1024, 10_000)
        val (plainGot, plainMs) = read(plain(), spec, bytes, 15_000)
        out += "one long request: ${plainGot / 1024} kB in $plainMs ms = ${if (plainMs > 0) plainGot * 1000 / 1024 / plainMs else 0} kB/s"
        val (meldGot, meldMs) = read(meldSource(), meldSpec, bytes, 15_000)
        out += "meld range stream: ${meldGot / 1024} kB in $meldMs ms = ${if (meldMs > 0) meldGot * 1000 / 1024 / meldMs else 0} kB/s"
        out
    }

    /** Reads up to [bytes] of [spec] or for [limitMs], whichever comes first: how much, and how long it took. */
    private fun read(source: DataSource, spec: DataSpec, bytes: Long, limitMs: Long): Pair<Long, Long> {
        val buffer = ByteArray(64 * 1024)
        val start = System.nanoTime()
        var got = 0L
        try {
            source.open(spec)
            while (got < bytes && (System.nanoTime() - start) / 1_000_000 < limitMs) {
                val n = source.read(buffer, 0, buffer.size)
                if (n < 0) break
                got += n
            }
        } finally {
            source.close()
        }
        return got to (System.nanoTime() - start) / 1_000_000
    }
}
