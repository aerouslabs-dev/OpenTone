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
    val eligibleSongCount: Int,
    val totalMinutes: Long?,
    val activeDays: Int,
    val topArtists: List<WrappedArtistStat>,
    val topSongs: List<WrappedSongStat>,
    val topMoodLabel: String?,
    val topMoodPercent: Int?,
    val habitSlices: List<WrappedHabitStat>,
) {
    /**
     * Wrapped is ONLY visible when the user has played at least [WrappedCalculator.MIN_ELIGIBLE_SONGS]
     * distinct songs for [WrappedCalculator.MIN_LISTEN_MS] (30 seconds) or more each inside [seasonYear].
     */
    val isEligible: Boolean get() = eligibleSongCount >= WrappedCalculator.MIN_ELIGIBLE_SONGS &&
        (topSongs.isNotEmpty() || topArtists.isNotEmpty())

    val hasEnoughData: Boolean get() = isEligible
}

/**
 * Computes OpenTone Wrapped strictly from real on-device [Played] history inside [seasonYear].
 * Eligibility rule: at least 10 distinct songs played for 30 seconds or more each within [seasonYear].
 * Never invents numbers: omits `totalMinutes` if no durations exist, omits `topMoodLabel` if time
 * buckets lack enough signal, and hides Wrapped entirely until [WrappedReport.isEligible] is true.
 */
object WrappedCalculator {
    const val MIN_ELIGIBLE_SONGS: Int = 10
    const val MIN_LISTEN_MS: Long = 30_000L

    /**
     * Checks whether a play counts as "30 seconds or more":
     * - When explicit `playedMs` is present, requires `playedMs >= 30_000L`.
     * - For persisted Room rows written by `PlaybackService` (which logs at `min(30s, duration / 2)`),
     *   a track with `durationMs >= 60_000L` (or unknown duration) is guaranteed to have been listened
     *   to for at least 30s; tracks shorter than 60s are conservatively excluded unless `playedMs >= 30_000L`.
     */
    fun isEligiblePlay(played: Played): Boolean {
        val explicit = played.playedMs
        if (explicit != null) return explicit >= MIN_LISTEN_MS
        val dur = played.track.durationMs ?: return true
        return dur >= MIN_LISTEN_MS * 2L
    }

    fun compute(
        seasonYear: Int,
        history: List<Played>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): WrappedReport {
        val inYear = history.filter { played ->
            Instant.ofEpochMilli(played.at).atZone(zone).year == seasonYear
        }
        val eligiblePlays = inYear.filter(::isEligiblePlay)
        val eligibleSongCount = eligiblePlays.map { it.track.id.value }.distinct().size

        if (eligiblePlays.isEmpty()) {
            return WrappedReport(
                seasonYear = seasonYear,
                totalPlays = 0,
                eligibleSongCount = 0,
                totalMinutes = null,
                activeDays = 0,
                topArtists = emptyList(),
                topSongs = emptyList(),
                topMoodLabel = null,
                topMoodPercent = null,
                habitSlices = emptyList(),
            )
        }

        val totalPlays = eligiblePlays.size
        val durationSumMs = eligiblePlays.mapNotNull { it.playedMs ?: it.track.durationMs }.filter { it > 0L }.sum()
        val totalMinutes = if (durationSumMs >= 60_000L) durationSumMs / 60_000L else null
        val activeDays = eligiblePlays.map { Instant.ofEpochMilli(it.at).atZone(zone).toLocalDate() }.distinct().size

        // Top 5 artists
        val artistCounts = LinkedHashMap<String, Pair<Int, String?>>()
        eligiblePlays.forEach { p ->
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
        val songGroups = eligiblePlays.groupBy { it.track.id.value }
        val topSongs = songGroups.values
            .sortedByDescending { it.size }
            .take(5)
            .map { list -> WrappedSongStat(track = list.first().track, plays = list.size) }

        // Time-of-day buckets derived from real local timestamps
        var morning = 0
        var afternoon = 0
        var night = 0
        eligiblePlays.forEach { p ->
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
            eligibleSongCount = eligibleSongCount,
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
