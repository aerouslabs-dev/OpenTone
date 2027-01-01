package com.aerouslabs.opentone.desktop.state

import com.aerouslabs.opentone.desktop.theme.DesktopThemeMode
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class DesktopPreferences(
    val firstLaunchCompleted: Boolean = false,
    val firstLaunchDate: String = "",
    val localDisplayName: String = "",
    val localAvatarId: Int = 0,
    val localAvatarPath: String? = null,
    val themeMode: String = DesktopThemeMode.LIGHT.name,
    val accentColor: String = "ORANGE",
    val reduceMotion: Boolean = false,
    val glowEnabled: Boolean = true,
    val defaultVolume: Int = 85,
    val contentRegion: String = "US",
    val audioQuality: String = "High",
    val outputDeviceId: String = "",
    val crossfadeSeconds: Int = 0,
    val autoplayEnabled: Boolean = true,
    val eqEnabled: Boolean = false,
    val eqPreset: String = "Flat",
    val eqBands: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
) {
    fun toThemeMode(): DesktopThemeMode =
        DesktopThemeMode.entries.firstOrNull { it.name == themeMode } ?: DesktopThemeMode.LIGHT
}

class DesktopPreferencesStore {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    private val configDir: File by lazy {
        val os = System.getProperty("os.name").orEmpty()
        val base = if (os.contains("Windows", ignoreCase = true)) {
            System.getenv("APPDATA")?.let(::File) ?: File(System.getProperty("user.home"), "AppData/Roaming")
        } else {
            System.getenv("XDG_CONFIG_HOME")?.let(::File) ?: File(System.getProperty("user.home"), ".config")
        }
        File(base, "OpenTone").apply { mkdirs() }
    }

    private val prefsFile: File by lazy { File(configDir, "desktop-prefs.json") }

    fun load(): DesktopPreferences {
        if (!prefsFile.isFile) return DesktopPreferences()
        return runCatching {
            json.decodeFromString<DesktopPreferences>(prefsFile.readText())
        }.getOrDefault(DesktopPreferences())
    }

    fun save(prefs: DesktopPreferences) {
        runCatching {
            configDir.mkdirs()
            prefsFile.writeText(json.encodeToString(prefs))
        }
    }
}
