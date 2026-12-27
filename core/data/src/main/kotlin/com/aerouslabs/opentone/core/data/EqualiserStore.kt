package com.aerouslabs.opentone.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aerouslabs.opentone.core.model.EqFilter
import com.aerouslabs.opentone.core.model.EqKind
import com.aerouslabs.opentone.core.model.EqProfile
import com.aerouslabs.opentone.core.model.EqShape
import com.aerouslabs.opentone.core.model.EqText
import com.aerouslabs.opentone.core.model.EqTunings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.equaliserDataStore: DataStore<Preferences> by preferencesDataStore(name = "opentone_equaliser")

/**
 * The equaliser's state persisted via DataStore Preferences: on or off, active profile, custom
 * 5-band gains, imported profiles, and headphone measurements (`assets/eq_headphones.json`).
 */
class EqualiserStore(private val context: Context, private val scope: CoroutineScope) {
    private val dataStore = context.applicationContext.equaliserDataStore

    private val _on = MutableStateFlow(false)
    val on: StateFlow<Boolean> = _on.asStateFlow()

    private val _imported = MutableStateFlow<List<EqProfile>>(emptyList())
    val imported: StateFlow<List<EqProfile>> = _imported.asStateFlow()

    private val _headphones = MutableStateFlow<List<EqProfile>>(emptyList())
    val headphones: StateFlow<List<EqProfile>> = _headphones.asStateFlow()

    private val _customBands = MutableStateFlow(List(EqTunings.BandFrequenciesHz.size) { 0f })
    /** Custom 5-band gains in dB (60 Hz, 230 Hz, 910 Hz, 3.6 kHz, 14 kHz). */
    val customBands: StateFlow<List<Float>> = _customBands.asStateFlow()

    private val _chosenId = MutableStateFlow(EqTunings.Flat.id)

    /** The chosen profile, falling back to Flat if removed. */
    val chosen: StateFlow<EqProfile> = combine(_chosenId, _imported, _headphones, _customBands) { id, mine, phones, custom ->
        if (id == EqTunings.CUSTOM_ID) {
            EqTunings.customProfile(custom)
        } else {
            EqTunings.All.firstOrNull { it.id == id }
                ?: mine.firstOrNull { it.id == id }
                ?: phones.firstOrNull { it.id == id }
                ?: EqTunings.Flat
        }
    }.stateIn(scope, SharingStarted.Eagerly, EqTunings.Flat)

    /** What the music should go through; null when bypassed. */
    val shaping: StateFlow<EqProfile?> = combine(_on, chosen) { on, profile -> profile.takeIf { on && it.shaping } }
        .stateIn(scope, SharingStarted.Eagerly, null)

    init {
        scope.launch(Dispatchers.IO) {
            runCatching { dataStore.data.first() }.getOrNull()?.let { prefs ->
                _on.value = prefs[KEY_ON] ?: false
                _imported.value = readImported(prefs[KEY_IMPORTED])
                _customBands.value = readCustomBands(prefs[KEY_CUSTOM_BANDS])
                _chosenId.value = prefs[KEY_CHOSEN] ?: EqTunings.Flat.id
            }
            _headphones.value = readCatalogue()
        }
    }

    fun setOn(on: Boolean) {
        _on.value = on
        scope.launch(Dispatchers.IO) {
            dataStore.edit { it[KEY_ON] = on }
        }
    }

    /** Selects [id] and enables the equaliser. */
    fun choose(id: String) {
        _chosenId.value = id
        _on.value = true
        scope.launch(Dispatchers.IO) {
            dataStore.edit {
                it[KEY_CHOSEN] = id
                it[KEY_ON] = true
            }
        }
    }

    /** Updates the custom 5-band gains (in dB) and switches the active preset to Custom. */
    fun setCustomBands(gainsDb: List<Float>) {
        val clamped = gainsDb.take(EqTunings.BandFrequenciesHz.size).map { it.coerceIn(-12f, 12f) }
        val padded = List(EqTunings.BandFrequenciesHz.size) { i -> clamped.getOrElse(i) { 0f } }
        _customBands.value = padded
        _chosenId.value = EqTunings.CUSTOM_ID
        _on.value = true
        scope.launch(Dispatchers.IO) {
            val arr = JSONArray().apply { padded.forEach { put(it.toDouble()) } }
            dataStore.edit {
                it[KEY_CUSTOM_BANDS] = arr.toString()
                it[KEY_CHOSEN] = EqTunings.CUSTOM_ID
                it[KEY_ON] = true
            }
        }
    }

    /** Brings in [text] under [name] and chooses it. Null if it isn't a profile. */
    fun import(name: String, text: String): EqProfile? {
        val filters = EqText.parse(text)?.takeIf { it.isNotEmpty() } ?: return null
        val profile = EqProfile("imported:${UUID.randomUUID()}", name.ifBlank { "Imported" }, EqKind.Imported, filters, detail = "${filters.size} filters")
        _imported.value = _imported.value + profile
        writeImported()
        choose(profile.id)
        return profile
    }

    fun remove(id: String) {
        _imported.value = _imported.value.filter { it.id != id }
        writeImported()
    }

    private fun filtersOf(rows: JSONArray): List<EqFilter> = List(rows.length()) { i ->
        val row = rows.getJSONArray(i)
        val shape = when (row.getString(0)) {
            "LSC" -> EqShape.LowShelf
            "HSC" -> EqShape.HighShelf
            "LP" -> EqShape.LowPass
            "HP" -> EqShape.HighPass
            else -> EqShape.Peak
        }
        EqFilter(shape, row.getDouble(1).toFloat(), row.getDouble(2).toFloat(), row.getDouble(3).toFloat())
    }

    private fun readCatalogue(): List<EqProfile> = runCatching {
        val rows = JSONArray(context.assets.open("eq_headphones.json").bufferedReader().use { it.readText() })
        List(rows.length()) { i ->
            val o = rows.getJSONObject(i)
            val brand = o.getString("b")
            val name = o.getString("n")
            EqProfile("phones:$brand $name", name, EqKind.Headphones, filtersOf(o.getJSONArray("f")), group = brand, detail = "Measured by ${o.getString("by")}")
        }
    }.getOrDefault(emptyList())

    private fun readImported(raw: String?): List<EqProfile> = runCatching {
        val rows = JSONArray(raw ?: "[]")
        List(rows.length()) { i ->
            val o = rows.getJSONObject(i)
            val filters = filtersOf(o.getJSONArray("f"))
            EqProfile(o.getString("id"), o.getString("name"), EqKind.Imported, filters, detail = "${filters.size} filters")
        }
    }.getOrDefault(emptyList())

    private fun readCustomBands(raw: String?): List<Float> = runCatching {
        val arr = JSONArray(raw ?: "[]")
        List(EqTunings.BandFrequenciesHz.size) { i ->
            if (i < arr.length()) arr.getDouble(i).toFloat().coerceIn(-12f, 12f) else 0f
        }
    }.getOrElse { List(EqTunings.BandFrequenciesHz.size) { 0f } }

    private fun writeImported() {
        val rows = JSONArray()
        _imported.value.forEach { p ->
            val filters = JSONArray()
            p.filters.forEach { f ->
                val code = when (f.shape) {
                    EqShape.Peak -> "PK"
                    EqShape.LowShelf -> "LSC"
                    EqShape.HighShelf -> "HSC"
                    EqShape.LowPass -> "LP"
                    EqShape.HighPass -> "HP"
                }
                filters.put(JSONArray().put(code).put(f.hz.toDouble()).put(f.gainDb.toDouble()).put(f.q.toDouble()))
            }
            rows.put(JSONObject().put("id", p.id).put("name", p.name).put("f", filters))
        }
        val encoded = rows.toString()
        scope.launch(Dispatchers.IO) {
            dataStore.edit { it[KEY_IMPORTED] = encoded }
        }
    }

    private companion object {
        val KEY_ON = booleanPreferencesKey("on")
        val KEY_CHOSEN = stringPreferencesKey("chosen")
        val KEY_IMPORTED = stringPreferencesKey("imported")
        val KEY_CUSTOM_BANDS = stringPreferencesKey("custom_bands")
    }
}
