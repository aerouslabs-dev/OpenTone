package com.aerouslabs.opentone.season

import com.aerouslabs.opentone.core.data.Played
import com.aerouslabs.opentone.core.model.Track
import java.time.Instant
import java.time.ZoneId

data class WrappedArtistStat(
    val name: String,
    val plays: Int,
    val sharePercent: Int,
    val artworkUrl: String?,
)

data class WrappedSongStat(
    val track: Track,
    val plays: Int,
)

data class WrappedHabitStat(
    val label: String,
    val percent: Int,
)

data class WrappedReport(
    val seasonYear: Int,
    val totalPlays: Int,
    val totalMinutes: Long?,
    val activeDays: Int,
    val topArtists: List<WrappedArtistStat>,
    val topSongs: List<WrappedSongStat>,
    val topMoodLabel: String?,
    val topMoodPercent: Int?,
    val habitSlices: List<WrappedHabitStat>,
) {
    val hasEnoughData: Boolean get() = totalPlays >= 3 && (topSongs.isNotEmpty() || topArtists.isNotEmpty())
}

/**
 * Computes OpenTone Wrapped strictly from real on-device [Played] history inside [seasonYear].
 * Never invents numbers: omits `totalMinutes` if no durations exist, omits `topMoodLabel` if time
 * buckets lack enough signal, and sets `hasEnoughData = false` when fewer than 3 plays exist.
 */
object WrappedCalculator {
    fun compute(
        seasonYear: Int,
        history: List<Played>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): WrappedReport {
        val inYear = history.filter { played ->
            Instant.ofEpochMilli(played.at).atZone(zone).year == seasonYear
        }
        if (inYear.isEmpty()) {
            return WrappedReport(
                seasonYear = seasonYear,
                totalPlays = 0,
                totalMinutes = null,
                activeDays = 0,
                topArtists = emptyList(),
                topSongs = emptyList(),
                topMoodLabel = null,
                topMoodPercent = null,
                habitSlices = emptyList(),
            )
        }

        val totalPlays = inYear.size
        val durationSumMs = inYear.mapNotNull { it.track.durationMs }.filter { it > 0L }.sum()
        val totalMinutes = if (durationSumMs >= 60_000L) durationSumMs / 60_000L else null
        val activeDays = inYear.map { Instant.ofEpochMilli(it.at).atZone(zone).toLocalDate() }.distinct().size

        // Top 5 artists
        val artistCounts = LinkedHashMap<String, Pair<Int, String?>>()
        inYear.forEach { p ->
            val primaryArtist = p.track.artists.firstOrNull()?.name?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: p.track.artistLine.trim().takeIf { it.isNotBlank() }
                ?: return@forEach
            val art = p.track.artwork.url(240)
            val prev = artistCounts[primaryArtist]
            artistCounts[primaryArtist] = (prev?.first ?: 0) + 1 to (prev?.second ?: art)
        }
        val artistTotal = artistCounts.values.sumOf { it.first }.coerceAtLeast(1)
        val topArtists = artistCounts.entries
            .sortedByDescending { it.value.first }
            .take(5)
            .map { (name, pair) ->
                WrappedArtistStat(
                    name = name,
                    plays = pair.first,
                    sharePercent = ((pair.first * 100f) / artistTotal).toInt().coerceIn(1, 100),
                    artworkUrl = pair.second,
                )
            }

        // Top 5 songs
        val songGroups = inYear.groupBy { it.track.id.value }
        val topSongs = songGroups.values
            .sortedByDescending { it.size }
            .take(5)
            .map { list -> WrappedSongStat(track = list.first().track, plays = list.size) }

        // Time-of-day buckets derived from real local timestamps
        var morning = 0
        var afternoon = 0
        var night = 0
        inYear.forEach { p ->
            val hour = Instant.ofEpochMilli(p.at).atZone(zone).hour
            when (hour) {
                in 5..11 -> morning++
                in 12..17 -> afternoon++
                else -> night++
            }
        }
        val habitSlices = if (totalPlays >= 3) {
            listOf(
                WrappedHabitStat("Morning", ((morning * 100f) / totalPlays).toInt()),
                WrappedHabitStat("Afternoon", ((afternoon * 100f) / totalPlays).toInt()),
                WrappedHabitStat("Night", ((night * 100f) / totalPlays).toInt()),
            ).filter { it.percent > 0 }
        } else {
            emptyList()
        }

        // Listening vibe derived strictly from real dominant listening period (no fake genre tags)
        val topBucket = listOf("Morning" to morning, "Afternoon" to afternoon, "Night" to night)
            .maxByOrNull { it.second }
        val (moodLabel, moodPct) = if (totalPlays >= 5 && topBucket != null && topBucket.second > 0) {
            val pct = ((topBucket.second * 100f) / totalPlays).toInt()
            val label = when (topBucket.first) {
                "Night" -> "Dreamer"
                "Morning" -> "Early Riser"
                else -> "Daydreamer"
            }
            label to pct
        } else {
            null to null
        }

        return WrappedReport(
            seasonYear = seasonYear,
            totalPlays = totalPlays,
            totalMinutes = totalMinutes,
            activeDays = activeDays,
            topArtists = topArtists,
            topSongs = topSongs,
            topMoodLabel = moodLabel,
            topMoodPercent = moodPct,
            habitSlices = habitSlices,
        )
    }
}
