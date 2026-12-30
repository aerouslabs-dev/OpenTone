package com.aerouslabs.opentone.desktop.state

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import java.time.Month

@Serializable
data class TrackPlayRecord(
    val trackId: String,
    val title: String,
    val artist: String,
    val artworkUrl: String? = null,
    val playCount: Int = 0,
    val totalPlayedMs: Long = 0L,
    val qualified30s: Boolean = false,
    val year: Int = LocalDate.now().year,
)

@Serializable
data class DesktopListeningStats(
    val records: List<TrackPlayRecord> = emptyList(),
    val activeEpochDays: List<Long> = emptyList(),
)

data class WrappedArtistStat(
    val name: String,
    val sharePercent: Double,
    val totalMs: Long,
)

data class WrappedSongStat(
    val trackId: String,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val totalMs: Long,
)

data class WrappedSummary(
    val year: Int,
    val isEligible: Boolean,
    val totalMinutes: Long,
    val listeningStreakDays: Int,
    val totalSongsPlayed: Int,
    val distinctSongs30s: Int,
    val topArtists: List<WrappedArtistStat>,
    val topSongs: List<WrappedSongStat>,
)

class DesktopStatsStore {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    private val statsFile: File by lazy {
        val os = System.getProperty("os.name").orEmpty()
        val base = if (os.contains("Windows", ignoreCase = true)) {
            System.getenv("APPDATA")?.let(::File) ?: File(System.getProperty("user.home"), "AppData/Roaming")
        } else {
            System.getenv("XDG_CONFIG_HOME")?.let(::File) ?: File(System.getProperty("user.home"), ".config")
        }
        val dir = File(base, "OpenTone").apply { mkdirs() }
        File(dir, "desktop-stats.json")
    }

    fun load(): DesktopListeningStats {
        if (!statsFile.isFile) return DesktopListeningStats()
        return runCatching {
            json.decodeFromString<DesktopListeningStats>(statsFile.readText())
        }.getOrDefault(DesktopListeningStats())
    }

    fun save(stats: DesktopListeningStats) {
        runCatching {
            statsFile.parentFile?.mkdirs()
            statsFile.writeText(json.encodeToString(stats))
        }
    }

    companion object {
        fun wrappedYearFor(today: LocalDate = LocalDate.now()): Int? {
            return when {
                today.month == Month.DECEMBER && today.dayOfMonth >= 5 -> today.year
                today.month == Month.JANUARY && today.dayOfMonth <= 10 -> today.year - 1
                else -> null
            }
        }

        fun computeSummary(
            stats: DesktopListeningStats,
            today: LocalDate = LocalDate.now(),
        ): WrappedSummary {
            val windowYear = wrappedYearFor(today)
            val targetYear = windowYear ?: today.year
            val yearRecords = stats.records.filter { it.year == targetYear }
            val distinct30s = yearRecords.count { it.qualified30s }
            val eligible = windowYear != null && distinct30s >= 10
            val totalMs = yearRecords.sumOf { it.totalPlayedMs }.coerceAtLeast(0L)
            val totalMinutes = totalMs / 60_000L

            val artistTotals = yearRecords
                .groupBy { it.artist.ifBlank { "Unknown Artist" } }
                .mapValues { (_, list) -> list.sumOf { it.totalPlayedMs } }
                .entries
                .sortedByDescending { it.value }
                .take(5)
            val denom = totalMs.coerceAtLeast(1L).toDouble()
            val topArtists = artistTotals.map { (name, ms) ->
                WrappedArtistStat(
                    name = name,
                    sharePercent = (ms / denom) * 100.0,
                    totalMs = ms,
                )
            }

            val topSongs = yearRecords
                .sortedByDescending { it.totalPlayedMs }
                .take(5)
                .map {
                    WrappedSongStat(
                        trackId = it.trackId,
                        title = it.title,
                        artist = it.artist,
                        artworkUrl = it.artworkUrl,
                        totalMs = it.totalPlayedMs,
                    )
                }

            val streak = computeLongestStreak(stats.activeEpochDays)

            return WrappedSummary(
                year = targetYear,
                isEligible = eligible,
                totalMinutes = totalMinutes,
                listeningStreakDays = streak,
                totalSongsPlayed = yearRecords.sumOf { it.playCount }.coerceAtLeast(yearRecords.size),
                distinctSongs30s = distinct30s,
                topArtists = topArtists,
                topSongs = topSongs,
            )
        }

        private fun computeLongestStreak(days: List<Long>): Int {
            if (days.isEmpty()) return 0
            val sorted = days.distinct().sorted()
            var best = 1
            var current = 1
            for (i in 1 until sorted.size) {
                if (sorted[i] == sorted[i - 1] + 1L) {
                    current++
                    if (current > best) best = current
                } else {
                    current = 1
                }
            }
            return best
        }
    }
}
