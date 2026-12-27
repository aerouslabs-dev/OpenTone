package com.aerouslabs.opentone.ui.common

import com.aerouslabs.opentone.core.data.Played
import com.aerouslabs.opentone.core.model.Track
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Produces a warm, human-friendly "Why this song?" explanation grounded in local listening signals
 * (recent artist/track replays, liked/offline status, or time-of-day mood).
 */
fun explainWhyThisSong(
    track: Track,
    history: List<Played>,
    isLiked: Boolean,
    isDownloaded: Boolean,
    now: Instant = Instant.now(),
    zone: ZoneId = ZoneId.systemDefault(),
): String {
    val weekAgoMs = now.minus(7, ChronoUnit.DAYS).toEpochMilli()
    val recentPlays = history.filter { it.at >= weekAgoMs }
    val primaryArtist = track.artists.firstOrNull()?.name?.trim().orEmpty()

    val trackPlayCount = history.count { it.track.id == track.id }
    val artistRecentCount = if (primaryArtist.isNotEmpty()) {
        recentPlays.count { p ->
            p.track.artists.any { it.name.equals(primaryArtist, ignoreCase = true) }
        }
    } else {
        0
    }
    val artistTotalCount = if (primaryArtist.isNotEmpty()) {
        history.count { p ->
            p.track.artists.any { it.name.equals(primaryArtist, ignoreCase = true) }
        }
    } else {
        0
    }

    val hour = LocalTime.now(zone).hour
    val titleLower = track.title.lowercase()

    return when {
        artistRecentCount >= 2 ->
            "Because you replayed $primaryArtist $artistRecentCount times this week ✨"
        trackPlayCount >= 3 ->
            "One of your most-replayed tracks ($trackPlayCount plays) 🔁"
        artistTotalCount >= 2 ->
            "Inspired by your recent $primaryArtist sessions ✨"
        isLiked ->
            "Saved in your Favorites for quick replay ❤️"
        isDownloaded ->
            "Kept offline on your device for instant listening 🎧"
        hour >= 21 || hour < 5 ->
            "Matches your late-night chill listening vibe 🌙"
        hour in 5..10 ->
            "Fresh morning pick to ease into your day ☀️"
        titleLower.contains("acoustic") || titleLower.contains("unplugged") || titleLower.contains("lo-fi") ->
            "Fits your calm, acoustic mood pick 🎸"
        track.album?.title?.isNotBlank() == true ->
            "Handpicked from ${track.album?.title} for your mix 🎵"
        else ->
            "Fresh pick tailored to your listening flow 🎧"
    }
}
