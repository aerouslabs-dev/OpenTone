package com.aerouslabs.opentone.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aerouslabs.opentone.core.data.Settings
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

/**
 * Pure validator for first-launch user display names: trims whitespace and accepts 1..30
 * Unicode code points (allowing Bangla, Latin, and emoji cleanly).
 */
internal fun isValidProfileName(raw: String): Boolean {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return false
    val codePoints = trimmed.codePointCount(0, trimmed.length)
    return codePoints in 1..30
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val artistArt: ArtistArtProvider,
    private val sources: SourceManager,
    private val settings: Settings,
) : ViewModel() {

    val savedStep: StateFlow<Int> = settings.onboardingStep
    val savedName: StateFlow<String?> = settings.profileName
    val savedAvatarPath: StateFlow<String?> = settings.profileAvatarPath
    val savedArtists: StateFlow<Set<String>> = settings.favoriteArtists

    val curatedArtists: List<CuratedArtistItem> = listOf(
        // India
        CuratedArtistItem("Arijit Singh", ArtistRegion.INDIA, 0xFF161618, 0xFFFF6F61),
        CuratedArtistItem("A.R. Rahman", ArtistRegion.INDIA, 0xFF2B2B32, 0xFFFF887D),
        CuratedArtistItem("Shreya Ghoshal", ArtistRegion.INDIA, 0xFF5A1610, 0xFFFF6F61),
        CuratedArtistItem("Pritam", ArtistRegion.INDIA, 0xFF1C1C20, 0xFFFF9A90),
        CuratedArtistItem("Diljit Dosanjh", ArtistRegion.INDIA, 0xFF7D2E28, 0xFFFF6F61),
        CuratedArtistItem("Sunidhi Chauhan", ArtistRegion.INDIA, 0xFF3A1A17, 0xFFFF887D),
        // Pakistan
        CuratedArtistItem("Atif Aslam", ArtistRegion.PAKISTAN, 0xFF161618, 0xFFFF6F61),
        CuratedArtistItem("Nusrat Fateh Ali Khan", ArtistRegion.PAKISTAN, 0xFF451C19, 0xFFFFABA3),
        CuratedArtistItem("Rahat Fateh Ali Khan", ArtistRegion.PAKISTAN, 0xFF232329, 0xFFFF6F61),
        CuratedArtistItem("Ali Sethi", ArtistRegion.PAKISTAN, 0xFF4A201D, 0xFFFF887D),
        CuratedArtistItem("Kaifi Khalil", ArtistRegion.PAKISTAN, 0xFF161618, 0xFFFF7A6E),
        CuratedArtistItem("Hasan Raheem", ArtistRegion.PAKISTAN, 0xFF2E2E36, 0xFFFF6F61),
        // Bangladesh
        CuratedArtistItem("James", ArtistRegion.BANGLADESH, 0xFF161618, 0xFF6B6D80),
        CuratedArtistItem("Ayub Bachchu", ArtistRegion.BANGLADESH, 0xFF772B25, 0xFFFF6F61),
        CuratedArtistItem("Tahsan", ArtistRegion.BANGLADESH, 0xFF1C1C20, 0xFFFF887D),
        CuratedArtistItem("Habib Wahid", ArtistRegion.BANGLADESH, 0xFF2B2B32, 0xFFFF6F61),
        CuratedArtistItem("Minar Rahman", ArtistRegion.BANGLADESH, 0xFF4A201D, 0xFFFFABA3),
        CuratedArtistItem("Arnob", ArtistRegion.BANGLADESH, 0xFF232329, 0xFFFF6F61),
    )

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        prefetchCuratedImages()
    }

    fun persistStep(step: Int) = settings.setOnboardingStep(step)
    fun persistName(name: String) = settings.setProfileName(name.trim())
    fun persistAvatarUri(uri: Uri?) = settings.setProfileAvatarFromUri(uri)
    fun persistAvatarBytes(bytes: ByteArray) = settings.setProfileAvatarFromBytes(bytes)
    fun persistArtists(artists: Set<String>) = settings.setFavoriteArtists(artists)

    private fun prefetchCuratedImages() {
        viewModelScope.launch {
            kotlinx.coroutines.delay(300L)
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
                        CuratedArtistItem(name, ArtistRegion.ALL, 0xFF161618, 0xFFFF6F61)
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
        val newEntry = CuratedArtistItem(clean, ArtistRegion.ALL, 0xFF161618, 0xFFFF6F61)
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
