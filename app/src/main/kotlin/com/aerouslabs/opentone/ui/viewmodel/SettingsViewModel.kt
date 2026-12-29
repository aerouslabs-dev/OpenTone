package com.aerouslabs.opentone.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aerouslabs.opentone.core.data.Account
import com.aerouslabs.opentone.core.data.EqualiserStore
import com.aerouslabs.opentone.core.data.Library
import com.aerouslabs.opentone.core.data.Settings
import com.aerouslabs.opentone.core.data.ThemeMode
import com.aerouslabs.opentone.transfer.Transfer
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val profileName: String? = null,
    val profileAvatarPath: String? = null,
    val favoriteGenres: Set<String> = emptySet(),
    val favoriteArtists: Set<String> = emptySet(),
    val richBass: Boolean = true,
    val crossfadeSeconds: Int = 0,
    val automix: Boolean = false,
    val replayGainMode: Int = 0,
    val bitPerfect: Boolean = false,
    val efficientStreaming: Boolean = false,
    val timedLyrics: Boolean = true,
    val lockscreenLyrics: Boolean = true,
    val floatingLyrics: Boolean = false,
    val dynamicArtTheme: Boolean = true,
    val incognitoMode: Boolean = false,
    val reduceMotion: Boolean = false,
    val haptics: Boolean = true,
    val eqActiveName: String = "Flat",
    val isSignedIn: Boolean = false,
    val statusNote: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: Settings,
    private val equaliser: EqualiserStore,
    private val account: Account,
    private val library: Library,
    private val transfer: Transfer,
) : ViewModel() {

    private val _statusNote = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        settings.themeMode,
        settings.profileName,
        settings.favoriteGenres,
        settings.favoriteArtists,
        settings.richBass,
        settings.crossfade,
        settings.automix,
        settings.replayGain,
        settings.bitPerfect,
        settings.efficient,
        settings.timedLyrics,
        settings.haptics,
        equaliser.on,
        equaliser.chosen,
        account.cookies,
        _statusNote,
        settings.lockscreenLyrics,
        settings.floatingLyrics,
        settings.dynamicArtTheme,
        settings.incognitoMode,
        settings.profileAvatarPath,
        settings.reduceMotion,
    ) { values ->
        val eqOn = values[12] as Boolean
        val eqProfile = values[13] as com.aerouslabs.opentone.core.model.EqProfile
        @Suppress("UNCHECKED_CAST")
        val favGenres = values[2] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val favArtists = values[3] as Set<String>
        SettingsUiState(
            themeMode = values[0] as ThemeMode,
            profileName = values[1] as String?,
            profileAvatarPath = values[20] as String?,
            favoriteGenres = favGenres,
            favoriteArtists = favArtists,
            richBass = values[4] as Boolean,
            crossfadeSeconds = values[5] as Int,
            automix = values[6] as Boolean,
            replayGainMode = values[7] as Int,
            bitPerfect = values[8] as Boolean,
            efficientStreaming = values[9] as Boolean,
            timedLyrics = values[10] as Boolean,
            lockscreenLyrics = values[16] as Boolean,
            floatingLyrics = values[17] as Boolean,
            dynamicArtTheme = values[18] as Boolean,
            incognitoMode = values[19] as Boolean,
            reduceMotion = values[21] as Boolean,
            haptics = values[11] as Boolean,
            eqActiveName = if (eqOn) eqProfile.name else if (values[4] as Boolean) "Rich Bass" else "Flat",
            isSignedIn = values[14] != null,
            statusNote = values[15] as String?,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setThemeMode(mode: ThemeMode) = settings.setThemeMode(mode)
    fun setProfileName(name: String) = settings.setProfileName(name)
    fun setProfileAvatar(uri: Uri?) = settings.setProfileAvatarFromUri(uri)
    fun setRichBass(on: Boolean) = settings.setRichBass(on)
    fun setCrossfade(seconds: Int) = settings.setCrossfade(seconds)
    fun setAutomix(on: Boolean) = settings.setAutomix(on)
    fun setReplayGain(mode: Int) = settings.setReplayGain(mode)
    fun setBitPerfect(on: Boolean) = settings.setBitPerfect(on)
    fun setEfficient(on: Boolean) = settings.setEfficient(on)
    fun setTimedLyrics(on: Boolean) = settings.setTimedLyrics(on)
    fun setLockscreenLyrics(on: Boolean) = settings.setLockscreenLyrics(on)
    fun setFloatingLyrics(on: Boolean) = settings.setFloatingLyrics(on)
    fun setDynamicArtTheme(on: Boolean) = settings.setDynamicArtTheme(on)
    fun setIncognitoMode(on: Boolean) = settings.setIncognitoMode(on)
    fun setReduceMotion(on: Boolean) = settings.setReduceMotion(on)
    fun setHaptics(on: Boolean) = settings.setHaptics(on)
    fun signOut() = account.signOut()

    fun clearHistory() {
        viewModelScope.launch {
            library.clearHistory()
            _statusNote.value = "Listening history cleared"
        }
    }

    fun clearSearches() {
        viewModelScope.launch {
            library.clearSearches()
            _statusNote.value = "Search history cleared"
        }
    }

    fun exportAll(uri: Uri) {
        viewModelScope.launch {
            val count = transfer.exportAll(uri)
            _statusNote.value = when (count) {
                null -> "Could not write backup file"
                1 -> "Exported 1 playlist and liked songs"
                else -> "Exported $count playlists and liked songs"
            }
        }
    }

    fun suggestedBackupName(): String = transfer.allFileName()
    fun clearNote() {
        _statusNote.value = null
    }
}
