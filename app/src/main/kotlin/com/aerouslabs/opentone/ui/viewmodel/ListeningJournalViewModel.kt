package com.aerouslabs.opentone.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aerouslabs.opentone.core.data.Library
import com.aerouslabs.opentone.core.data.Played
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.player.PlaybackConnection
import com.aerouslabs.opentone.ui.profile.profileStats
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

data class HeatmapDay(
    val date: LocalDate,
    val plays: Int,
    val minutes: Int,
    val intensity: Int,
)

data class JournalTimelineEntry(
    val key: String,
    val track: Track,
    val playedAtMs: Long,
    val playCount: Int,
    val timeLabel: String,
)

data class ListeningJournalUiState(
    val profileName: String? = null,
    val totalPlays: Int = 0,
    val totalMinutes: Long = 0L,
    val uniqueArtists: Int = 0,
    val streakDays: Int = 0,
    val heatmapWeeks: List<List<HeatmapDay>> = emptyList(),
    val timeline: List<JournalTimelineEntry> = emptyList(),
    val topArtistName: String? = null,
)

@HiltViewModel
class ListeningJournalViewModel @Inject constructor(
    private val library: Library,
    private val settings: com.aerouslabs.opentone.core.data.Settings,
    private val playback: PlaybackConnection,
) : ViewModel() {

    val uiState: StateFlow<ListeningJournalUiState> = kotlinx.coroutines.flow.combine(
        library.history(500),
        settings.profileName,
    ) { history, name -> buildJournalState(history, name) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListeningJournalUiState())

    fun playFromTimeline(entry: JournalTimelineEntry) {
        val tracks = uiState.value.timeline.map { it.track }.distinctBy { it.id }
        val index = tracks.indexOfFirst { it.id == entry.track.id }.coerceAtLeast(0)
        playback.play(tracks.ifEmpty { listOf(entry.track) }, index)
    }

    private fun buildJournalState(history: List<Played>, profileName: String?): ListeningJournalUiState {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val stats = profileStats(history, Instant.now(), zone)

        val playsByDay = HashMap<LocalDate, Int>()
        val minsByDay = HashMap<LocalDate, Int>()
        val countByTrackId = HashMap<String, Int>()

        for (played in history) {
            val day = Instant.ofEpochMilli(played.at).atZone(zone).toLocalDate()
            playsByDay[day] = (playsByDay[day] ?: 0) + 1
            val mins = ((played.track.durationMs ?: 180_000L) / 60_000L).toInt().coerceAtLeast(1)
            minsByDay[day] = (minsByDay[day] ?: 0) + mins
            countByTrackId[played.track.id.value] = (countByTrackId[played.track.id.value] ?: 0) + 1
        }

        // Build 12 weeks (84 days) ending on today's week Sunday/Saturday column alignment
        val weeksCount = 12
        val totalDays = weeksCount * 7
        val startDate = today.minusDays((totalDays - 1).toLong())
        val maxDailyPlays = (playsByDay.values.maxOrNull() ?: 1).coerceAtLeast(1)

        val allDays = (0 until totalDays).map { offset ->
            val date = startDate.plusDays(offset.toLong())
            val count = playsByDay[date] ?: 0
            val mins = minsByDay[date] ?: 0
            val intensity = when {
                count <= 0 -> 0
                count == 1 -> 1
                count <= (maxDailyPlays * 0.45f) -> 2
                count <= (maxDailyPlays * 0.75f) -> 3
                else -> 4
            }
            HeatmapDay(date = date, plays = count, minutes = mins, intensity = intensity)
        }
        val weeks = allDays.chunked(7)

        val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
        val dateTimeFormatter = DateTimeFormatter.ofPattern("MMM d • h:mm a", Locale.getDefault())

        val timeline = history.take(60).mapIndexed { index, played ->
            val zdt = Instant.ofEpochMilli(played.at).atZone(zone)
            val date = zdt.toLocalDate()
            val label = when (date) {
                today -> "Today • ${zdt.format(timeFormatter)}"
                today.minusDays(1) -> "Yesterday • ${zdt.format(timeFormatter)}"
                else -> zdt.format(dateTimeFormatter)
            }
            JournalTimelineEntry(
                key = "${played.at}_${played.track.id.value}_$index",
                track = played.track,
                playedAtMs = played.at,
                playCount = countByTrackId[played.track.id.value] ?: 1,
                timeLabel = label,
            )
        }

        return ListeningJournalUiState(
            profileName = profileName,
            totalPlays = stats.plays,
            totalMinutes = stats.minutes,
            uniqueArtists = stats.artistCount,
            streakDays = stats.streak,
            heatmapWeeks = weeks,
            timeline = timeline,
            topArtistName = stats.artists.firstOrNull()?.name,
        )
    }
}
