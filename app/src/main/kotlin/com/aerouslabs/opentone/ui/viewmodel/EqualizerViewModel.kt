package com.aerouslabs.opentone.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aerouslabs.opentone.core.data.EqualiserStore
import com.aerouslabs.opentone.core.model.EqMath
import com.aerouslabs.opentone.core.model.EqProfile
import com.aerouslabs.opentone.core.model.EqTunings
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class EqualizerUiState(
    val enabled: Boolean = false,
    val activeProfile: EqProfile = EqTunings.Flat,
    val bandGainsDb: List<Float> = List(EqTunings.BandFrequenciesHz.size) { 0f },
    val curveDb: List<Float> = List(96) { 0f },
    val presets: List<EqProfile> = EqTunings.BandPresets + EqTunings.customProfile(List(5) { 0f }),
    val headphones: List<EqProfile> = emptyList(),
    val imported: List<EqProfile> = emptyList(),
    val importMessage: String? = null,
)

@HiltViewModel
class EqualizerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val equaliserStore: EqualiserStore,
) : ViewModel() {

    private val _importMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<EqualizerUiState> = combine(
        equaliserStore.on,
        equaliserStore.chosen,
        equaliserStore.customBands,
        equaliserStore.headphones,
        equaliserStore.imported,
        _importMessage,
    ) { values ->
        val on = values[0] as Boolean
        val chosen = values[1] as EqProfile
        @Suppress("UNCHECKED_CAST")
        val customBands = values[2] as List<Float>
        @Suppress("UNCHECKED_CAST")
        val headphones = values[3] as List<EqProfile>
        @Suppress("UNCHECKED_CAST")
        val imported = values[4] as List<EqProfile>
        val msg = values[5] as String?

        val bands = if (chosen.id == EqTunings.CUSTOM_ID) customBands else EqTunings.bandsFor(chosen)
        val activeFilters = if (on) chosen.filters else emptyList()
        EqualizerUiState(
            enabled = on,
            activeProfile = chosen,
            bandGainsDb = bands,
            curveDb = EqMath.curve(activeFilters, 96).toList(),
            presets = EqTunings.BandPresets + EqTunings.customProfile(customBands),
            headphones = headphones,
            imported = imported,
            importMessage = msg,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EqualizerUiState())

    fun setEnabled(on: Boolean) = equaliserStore.setOn(on)

    fun selectPreset(profile: EqProfile) = equaliserStore.choose(profile.id)

    fun updateBand(index: Int, gainDb: Float) {
        val current = uiState.value.bandGainsDb.toMutableList()
        if (index in current.indices) {
            current[index] = gainDb.coerceIn(-12f, 12f)
            equaliserStore.setCustomBands(current)
        }
    }

    fun importFromUri(uri: Uri) {
        viewModelScope.launch {
            val imported = withContext(Dispatchers.IO) {
                val name = resolveDisplayName(uri)
                val text = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    ?: return@withContext null
                equaliserStore.import(name, text)
            }
            _importMessage.value = if (imported != null) {
                "Imported \"${imported.name}\""
            } else {
                "File is not a supported EQ profile"
            }
        }
    }

    fun removeImported(id: String) = equaliserStore.remove(id)

    fun clearImportMessage() {
        _importMessage.value = null
    }

    private fun resolveDisplayName(uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val raw = c.getString(idx).orEmpty()
                    if (raw.isNotBlank()) return raw.substringBeforeLast('.')
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')?.ifBlank { "Imported" } ?: "Imported"
    }
}
