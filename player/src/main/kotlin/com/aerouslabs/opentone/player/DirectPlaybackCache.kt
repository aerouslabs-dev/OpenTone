package com.aerouslabs.opentone.player

import android.content.Context
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Lightweight, non-blocking file cache migrated from Meld (`DirectPlaybackCache`).
 * Stores sequentially completed streams atomically under `cacheDir/meld-playback` with zero
 * startup directory scan (`SimpleCache` ANR eliminated) and LRU eviction by file mtime.
 */
internal object DirectPlaybackCache {
    private const val DIR_NAME = "meld-playback"
    private const val MAX_CACHE_BYTES = 128L * 1024L * 1024L
    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val trimming = AtomicBoolean(false)
    private val activeKeys = ConcurrentHashMap.newKeySet<String>()

    class Capture internal constructor(
        private val cacheKey: String,
        private val finalFile: File,
        private val tempFile: File,
        private val expectedLength: Long,
        private val rootDir: File,
    ) {
        private val out = runCatching { FileOutputStream(tempFile) }.getOrNull()
        private var written = 0L
        private var aborted = (out == null)

        @Synchronized
        fun append(offset: Long, bytes: ByteArray, size: Int) {
            val stream = out
            if (aborted || stream == null) return
            if (offset != written) {
                abort()
                return
            }
            runCatching {
                stream.write(bytes, 0, size)
                written += size
            }.onFailure {
                abort()
            }
        }

        @Synchronized
        fun finishIfComplete() {
            val stream = out
            if (aborted || stream == null) {
                cleanupTemp()
                return
            }
            runCatching { stream.flush(); stream.close() }.onFailure {
                cleanupTemp()
                return
            }
            val complete = (expectedLength <= 0L && written > 0L) || (expectedLength > 0L && written == expectedLength)
            if (!complete) {
                cleanupTemp()
                return
            }
            runCatching {
                if (finalFile.exists()) finalFile.delete()
                if (!tempFile.renameTo(finalFile)) {
                    FileInputStream(tempFile).use { input ->
                        FileOutputStream(finalFile).use { copy -> input.copyTo(copy) }
                    }
                    tempFile.delete()
                }
                finalFile.setLastModified(System.currentTimeMillis())
                scheduleTrim(rootDir)
            }.onFailure {
                cleanupTemp()
            }
            activeKeys.remove(cacheKey)
        }

        @Synchronized
        fun abort() {
            if (aborted) return
            aborted = true
            runCatching { out?.close() }
            cleanupTemp()
        }

        private fun cleanupTemp() {
            runCatching { tempFile.delete() }
            activeKeys.remove(cacheKey)
        }
    }

    fun cacheDir(context: Context): File =
        File(context.applicationContext.cacheDir, DIR_NAME).apply { mkdirs() }

    fun openCachedRandomAccess(context: Context, cacheKey: String?): RandomAccessFile? {
        if (cacheKey.isNullOrBlank()) return null
        val file = finalFile(cacheDir(context), cacheKey)
        if (!file.isFile || file.length() <= 0L) return null
        runCatching { file.setLastModified(System.currentTimeMillis()) }
        return runCatching { RandomAccessFile(file, "r") }.getOrNull()
    }

    fun beginCapture(context: Context, cacheKey: String?, expectedLength: Long): Capture? {
        if (cacheKey.isNullOrBlank()) return null
        val dir = cacheDir(context)
        val final = finalFile(dir, cacheKey)
        if (final.isFile && final.length() > 0L) return null
        if (!activeKeys.add(cacheKey)) return null
        val tmp = File(dir, "${final.name}.${System.nanoTime()}.tmp")
        return Capture(cacheKey, final, tmp, expectedLength, dir)
    }

    fun evict(context: Context, keyContains: String) {
        cleanupScope.launch {
            runCatching {
                val dir = cacheDir(context)
                val exact = finalFile(dir, keyContains)
                if (exact.exists()) exact.delete()
            }
        }
    }

    private fun scheduleTrim(dir: File) {
        if (!trimming.compareAndSet(false, true)) return
        cleanupScope.launch {
            try {
                val files = dir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") } ?: return@launch
                var total = files.sumOf { it.length() }
                if (total <= MAX_CACHE_BYTES) return@launch
                for (victim in files.sortedBy { it.lastModified() }) {
                    if (total <= MAX_CACHE_BYTES * 8 / 10) break
                    val len = victim.length()
                    if (victim.delete()) total -= len
                }
            } finally {
                trimming.set(false)
            }
        }
    }

    private fun finalFile(dir: File, cacheKey: String): File {
        val digest = MessageDigest.getInstance("SHA-1").digest(cacheKey.encodeToByteArray())
        val hex = digest.joinToString("") { "%02x".format(it) }
        return File(dir, "$hex.audio")
    }
}
