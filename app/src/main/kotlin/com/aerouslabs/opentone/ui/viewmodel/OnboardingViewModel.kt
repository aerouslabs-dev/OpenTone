package com.aerouslabs.opentone.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aerouslabs.opentone.core.data.SourceManager
import com.aerouslabs.opentone.core.model.Album
import com.aerouslabs.opentone.core.model.Artist
import com.aerouslabs.opentone.core.model.ArtistArtProvider
import com.aerouslabs.opentone.core.model.Outcome
import com.aerouslabs.opentone.core.model.Track
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import javax.inject.Inject

enum class ArtistRegion(val label: String) {
    ALL("All"),
    INDIA("India"),
    PAKISTAN("Pakistan"),
    BANGLADESH("Bangladesh"),
}

data class CuratedArtistItem(
    val name: String,
    val region: ArtistRegion,
    val accentHexA: Long,
    val accentHexB: Long,
)

data class OnboardingUiState(
    val artistImages: Map<String, String> = emptyMap(),
    val isSearchingArtist: Boolean = false,
    val customArtists: List<CuratedArtistItem> = emptyList(),
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val artistArt: ArtistArtProvider,
    private val sources: SourceManager,
) : ViewModel() {

    val curatedArtists: List<CuratedArtistItem> = listOf(
        // India
        CuratedArtistItem("Arijit Singh", ArtistRegion.INDIA, 0xFF4F46E5, 0xFF818CF8),
        CuratedArtistItem("A.R. Rahman", ArtistRegion.INDIA, 0xFFD97706, 0xFFFBBF24),
        CuratedArtistItem("Shreya Ghoshal", ArtistRegion.INDIA, 0xFFDB2777, 0xFFF472B6),
        CuratedArtistItem("Pritam", ArtistRegion.INDIA, 0xFF0284C7, 0xFF38BDF8),
        CuratedArtistItem("Diljit Dosanjh", ArtistRegion.INDIA, 0xFFDC2626, 0xFFF97316),
        CuratedArtistItem("Sunidhi Chauhan", ArtistRegion.INDIA, 0xFF9333EA, 0xFFE879F9),
        // Pakistan
        CuratedArtistItem("Atif Aslam", ArtistRegion.PAKISTAN, 0xFF0D9488, 0xFF2DD4BF),
        CuratedArtistItem("Nusrat Fateh Ali Khan", ArtistRegion.PAKISTAN, 0xFFB45309, 0xFFF59E0B),
        CuratedArtistItem("Rahat Fateh Ali Khan", ArtistRegion.PAKISTAN, 0xFF1D4ED8, 0xFF60A5FA),
        CuratedArtistItem("Ali Sethi", ArtistRegion.PAKISTAN, 0xFF7C3AED, 0xFFC084FC),
        CuratedArtistItem("Kaifi Khalil", ArtistRegion.PAKISTAN, 0xFFBE185D, 0xFFFB7185),
        CuratedArtistItem("Hasan Raheem", ArtistRegion.PAKISTAN, 0xFF059669, 0xFF34D399),
        // Bangladesh
        CuratedArtistItem("James", ArtistRegion.BANGLADESH, 0xFF1E293B, 0xFF64748B),
        CuratedArtistItem("Ayub Bachchu", ArtistRegion.BANGLADESH, 0xFF991B1B, 0xFFEF4444),
        CuratedArtistItem("Tahsan", ArtistRegion.BANGLADESH, 0xFF0F766E, 0xFF2DD4BF),
        CuratedArtistItem("Habib Wahid", ArtistRegion.BANGLADESH, 0xFF4338CA, 0xFF6366F1),
        CuratedArtistItem("Minar Rahman", ArtistRegion.BANGLADESH, 0xFF0369A1, 0xFF38BDF8),
        CuratedArtistItem("Arnob", ArtistRegion.BANGLADESH, 0xFF15803D, 0xFF4ADE80),
    )

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        prefetchCuratedImages()
    }

    private fun prefetchCuratedImages() {
        viewModelScope.launch {
            kotlinx.coroutines.delay(300L)
            // Also hydrate dynamic catalog artists alongside curated picks so onboarding isn't a small static list.
            launch(Dispatchers.IO) {
                val feed = withTimeoutOrNull(4_500L) {
                    runCatching { (sources.primary.home() as? Outcome.Ok)?.value }.getOrNull()
                }
                val discovered = feed?.sections.orEmpty()
                    .flatMap { it.items }
                    .flatMap { item ->
                        when (item) {
                            is Track -> item.artists.map { it.name to item.artwork.url(360) }
                            is Album -> item.artists.map { it.name to item.artwork.url(360) }
                            is Artist -> listOf(item.name to item.artwork.url(360))
                            else -> emptyList()
                        }
                    }
                    .filter { (name, _) ->
                        name.isNotBlank() && curatedArtists.none { it.name.equals(name, ignoreCase = true) }
                    }
                    .distinctBy { it.first.lowercase(Locale.ROOT) }
                    .take(12)
                if (discovered.isNotEmpty()) {
                    val dynamicItems = discovered.map { (name, _) ->
                        CuratedArtistItem(name, ArtistRegion.ALL, 0xFF0B1A2E, 0xFF0CA396)
                    }
                    val imgPairs = discovered.mapNotNull { (name, url) ->
                        url?.takeIf { it.isNotBlank() }?.let { name.lowercase(Locale.ROOT) to it }
                    }
                    _uiState.update { state ->
                        state.copy(
                            customArtists = (state.customArtists + dynamicItems).distinctBy { it.name.lowercase(Locale.ROOT) },
                            artistImages = state.artistImages + imgPairs,
                        )
                    }
                }
            }
            curatedArtists.chunked(3).forEach { batch ->
                val found = withContext(Dispatchers.IO) {
                    batch.map { artist ->
                        async {
                            withTimeoutOrNull(4_500L) {
                                val key = artist.name.lowercase(Locale.ROOT)
                                val url = resolveArtistImageUrl(artist.name)
                                if (url != null) key to url else null
                            }
                        }
                    }.awaitAll().filterNotNull()
                }
                if (found.isNotEmpty()) {
                    _uiState.update { state ->
                        state.copy(artistImages = state.artistImages + found)
                    }
                }
            }
        }
    }

    fun addOrSearchArtist(query: String, onAdded: (String) -> Unit) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        val existing = (curatedArtists + _uiState.value.customArtists)
            .firstOrNull { it.name.equals(clean, ignoreCase = true) }
        if (existing != null) {
            onAdded(existing.name)
            return
        }
        val newEntry = CuratedArtistItem(clean, ArtistRegion.ALL, 0xFF2563EB, 0xFF60A5FA)
        _uiState.update { it.copy(customArtists = listOf(newEntry) + it.customArtists, isSearchingArtist = true) }
        onAdded(clean)
        viewModelScope.launch(Dispatchers.IO) {
            val url = resolveArtistImageUrl(clean)
            _uiState.update { state ->
                val nextImages = if (url != null) {
                    state.artistImages + (clean.lowercase(Locale.ROOT) to url)
                } else {
                    state.artistImages
                }
                state.copy(artistImages = nextImages, isSearchingArtist = false)
            }
        }
    }

    private suspend fun resolveArtistImageUrl(name: String): String? {
        val applePortrait = runCatching {
            artistArt.find("onboard:$name", name, emptyList())?.picture?.url(360)
        }.getOrNull()
        if (!applePortrait.isNullOrBlank()) return applePortrait

        val searchItems = runCatching {
            (sources.primary.search("$name artist") as? Outcome.Ok)?.value?.items.orEmpty()
        }.getOrDefault(emptyList())

        val artistMatch = searchItems.filterIsInstance<Artist>()
            .firstOrNull { it.name.contains(name, ignoreCase = true) && !it.artwork.isEmpty }
            ?.artwork?.url(360)
        if (!artistMatch.isNullOrBlank()) return artistMatch

        val trackOrAlbum = searchItems.firstOrNull {
            (it is Track || it is Album) && !it.artwork.isEmpty
        }?.artwork?.url(360)
        if (!trackOrAlbum.isNullOrBlank()) return trackOrAlbum

        return searchItems.firstOrNull { !it.artwork.isEmpty }?.artwork?.url(360)
    }
}
