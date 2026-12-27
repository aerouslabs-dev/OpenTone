package com.aerouslabs.opentone.ui.viewmodel

import app.cash.turbine.test
import com.aerouslabs.opentone.core.model.ArtistRef
import com.aerouslabs.opentone.core.model.MediaId
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.ui.screens.formatDurationMs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals

class OpenToneUiStateTest {
    private fun track(id: String, title: String) = Track(
        id = MediaId(id),
        title = title,
        artists = listOf(ArtistRef("Artist")),
        durationMs = 185_000L,
    )

    @Test
    fun exploreUiStateSwitchesBetweenFeaturedLocalAndSearchTracks() {
        val remote = listOf(track("ytm:1", "Remote Song"))
        val local = listOf(track("local:2", "Local FLAC"))
        val searched = listOf(track("ytm:3", "Searched"))

        val base = ExploreUiState(
            featuredTracks = remote,
            localTracks = local,
            searchTracks = searched,
        )
        assertEquals(remote, base.visibleTracks)
        assertEquals(local, base.copy(selectedFilterId = "local").visibleTracks)
        assertEquals(searched, base.copy(isSearchActive = true, searchQuery = "search").visibleTracks)
    }

    @Test
    fun durationFormattingPadsSecondsCleanly() {
        assertEquals("0:00", formatDurationMs(0L))
        assertEquals("0:05", formatDurationMs(5_400L))
        assertEquals("3:05", formatDurationMs(185_000L))
    }

    @Test
    fun stateFlowEmitsUpdatedPlayingTrackWithTurbine() = runTest {
        val flow = MutableStateFlow(ExploreUiState())
        flow.test {
            assertEquals(null, awaitItem().playingTrackId)
            flow.value = ExploreUiState(playingTrackId = "ytm:abc", isPlaying = true)
            val playing = awaitItem()
            assertEquals("ytm:abc", playing.playingTrackId)
            assertEquals(true, playing.isPlaying)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
