package com.aerouslabs.opentone.share

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class StoryCardForm(val label: String) {
    TALL("Tall"),
    COMPACT("Compact"),
}

enum class StoryLayoutMode(val label: String, val maxCards: Int) {
    SINGLE("Single", 1),
    FAN_TWO("Fan 2", 2),
    FAN_THREE("Fan 3", 3),
}

enum class StoryCardTheme(val label: String) {
    LIGHT("Light"),
    BLACK("Black"),
    SMOKY("Smoky"),
    COVER("Cover"),
    CUSTOM("Custom"),
}

enum class StoryBgMode(val label: String) {
    GRADIENT("Gradient"),
    BLURRED("Blurred"),
    SOLID("Solid"),
    PHOTO("Photo"),
}

enum class StoryPhotoFilter(val label: String) {
    ORIGINAL("Normal"),
    MONO("Mono"),
    WARM("Warm"),
    VINTAGE("Vintage"),
    GRAIN("Grain"),
}

enum class StoryFontChoice(val label: String) {
    URBANIST("Urbanist"),
    RUSSO("Russo One"),
    SERIF("Serif"),
    MONO("Mono"),
    SCRIPT("Script"),
}

enum class StoryTab(val label: String) {
    LAYOUT("Layout"),
    CARD("Card"),
    PHOTO("Photo"),
    BACKGROUND("Background"),
    TEXT("Text"),
}

enum class StoryCropAspect(val label: String, val ratio: Float?) {
    FREE("Free", null),
    ORIGINAL("Original", -1f),
    SQUARE("1:1", 1f),
    THREE_FOUR("3:4", 3f / 4f),
    NINE_SIXTEEN("9:16", 9f / 16f),
}

data class StorySticker(
    val id: Long,
    val text: String,
    val isEmoji: Boolean,
    val colorArgb: Int,
    val font: StoryFontChoice = StoryFontChoice.URBANIST,
    val offsetX: Float = 0f,
    val offsetY: Float = -0.34f,
    val scale: Float = 1f,
)

/**
 * Immutable snapshot of every Story Studio setting (used for Cancel/Apply, Undo/Redo,
 * Saved Presets, and exact Preview-to-Export parity).
 */
data class StoryStudioState(
    val cardForm: StoryCardForm = StoryCardForm.TALL,
    val layoutMode: StoryLayoutMode = StoryLayoutMode.SINGLE,
    val cardTheme: StoryCardTheme = StoryCardTheme.LIGHT,
    val customCardColor: Int = 0xFFFF6F61.toInt(),
    val bgMode: StoryBgMode = StoryBgMode.GRADIENT,
    val customBgColor: Int = 0xFFFCE9E3.toInt(),
    val bgDim: Float = 0.20f,
    val bgBlur: Float = 0.45f,
    val fanSpread: Float = 0.45f,
    // Card transform & styling
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val cardScale: Float = 1f,
    val cardRotation: Float = 0f,
    val cornerRadiusDp: Float = 24f,
    val cardOpacity: Float = 0.98f,
    val shadowAmount: Float = 0.40f,
    val borderWidthDp: Float = 1f,
    // Photo filter (cropping is handled interactively via the dedicated StoryCropDialog!)
    val photoFilter: StoryPhotoFilter = StoryPhotoFilter.ORIGINAL,
    // Visibility toggles (Compact card hides Controls, Volume, and QR Code since it doesn't show them)
    val showProgress: Boolean = true,
    val showTime: Boolean = true,
    val showControls: Boolean = true,
    val showVolume: Boolean = true,
    val showLogo: Boolean = true,
    val showQrCode: Boolean = false,
    // Caption & text styling
    val caption: String = "",
    val captionFont: StoryFontChoice = StoryFontChoice.URBANIST,
    val captionColor: Int = 0xFF161618.toInt(),
    val stickers: List<StorySticker> = emptyList(),
)

data class StorySavedPreset(
    val name: String,
    val state: StoryStudioState,
)

object StoryPresetStore {
    private const val PREFS_NAME = "opentone_story_presets"
    private const val KEY_LIST = "presets_json"

    fun load(context: Context): List<StorySavedPreset> = runCatching {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_LIST, null)
            ?: return@runCatching emptyList()
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("name").trim().ifEmpty { continue }
                add(StorySavedPreset(name = name, state = decodeState(o.optJSONObject("state") ?: JSONObject())))
            }
        }
    }.getOrDefault(emptyList())

    fun save(context: Context, name: String, state: StoryStudioState): List<StorySavedPreset> {
        val cleanName = name.trim().ifEmpty { "My Style" }.take(24)
        val existing = load(context).filterNot { it.name.equals(cleanName, ignoreCase = true) }
        val updated = (listOf(StorySavedPreset(cleanName, state)) + existing).take(8)
        persist(context, updated)
        return updated
    }

    fun delete(context: Context, name: String): List<StorySavedPreset> {
        val updated = load(context).filterNot { it.name.equals(name, ignoreCase = true) }
        persist(context, updated)
        return updated
    }

    private fun persist(context: Context, presets: List<StorySavedPreset>) {
        val arr = JSONArray()
        presets.forEach { preset ->
            arr.put(JSONObject().apply {
                put("name", preset.name)
                put("state", encodeState(preset.state))
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_LIST, arr.toString()).apply()
    }

    private fun encodeState(s: StoryStudioState): JSONObject = JSONObject().apply {
        put("cardForm", s.cardForm.name)
        put("layoutMode", s.layoutMode.name)
        put("cardTheme", s.cardTheme.name)
        put("customCardColor", s.customCardColor)
        put("bgMode", s.bgMode.name)
        put("customBgColor", s.customBgColor)
        put("bgDim", s.bgDim.toDouble())
        put("bgBlur", s.bgBlur.toDouble())
        put("fanSpread", s.fanSpread.toDouble())
        put("cornerRadiusDp", s.cornerRadiusDp.toDouble())
        put("cardOpacity", s.cardOpacity.toDouble())
        put("shadowAmount", s.shadowAmount.toDouble())
        put("borderWidthDp", s.borderWidthDp.toDouble())
        put("photoFilter", s.photoFilter.name)
        put("showProgress", s.showProgress)
        put("showTime", s.showTime)
        put("showControls", s.showControls)
        put("showVolume", s.showVolume)
        put("showLogo", s.showLogo)
        put("showQrCode", s.showQrCode)
        put("captionFont", s.captionFont.name)
        put("captionColor", s.captionColor)
    }

    private fun decodeState(o: JSONObject): StoryStudioState = StoryStudioState(
        cardForm = runCatching { StoryCardForm.valueOf(o.optString("cardForm")) }.getOrDefault(StoryCardForm.TALL),
        layoutMode = runCatching { StoryLayoutMode.valueOf(o.optString("layoutMode")) }.getOrDefault(StoryLayoutMode.SINGLE),
        cardTheme = runCatching { StoryCardTheme.valueOf(o.optString("cardTheme")) }.getOrDefault(StoryCardTheme.LIGHT),
        customCardColor = o.optInt("customCardColor", 0xFFFF6F61.toInt()),
        bgMode = runCatching { StoryBgMode.valueOf(o.optString("bgMode")) }.getOrDefault(StoryBgMode.GRADIENT),
        customBgColor = o.optInt("customBgColor", 0xFFFCE9E3.toInt()),
        bgDim = o.optDouble("bgDim", 0.20).toFloat().coerceIn(0f, 1f),
        bgBlur = o.optDouble("bgBlur", 0.45).toFloat().coerceIn(0f, 1f),
        fanSpread = o.optDouble("fanSpread", 0.45).toFloat().coerceIn(0f, 1f),
        cornerRadiusDp = o.optDouble("cornerRadiusDp", 24.0).toFloat().coerceIn(4f, 44f),
        cardOpacity = o.optDouble("cardOpacity", 0.98).toFloat().coerceIn(0.45f, 1f),
        shadowAmount = o.optDouble("shadowAmount", 0.40).toFloat().coerceIn(0f, 1f),
        borderWidthDp = o.optDouble("borderWidthDp", 1.0).toFloat().coerceIn(0f, 6f),
        photoFilter = runCatching { StoryPhotoFilter.valueOf(o.optString("photoFilter")) }.getOrDefault(StoryPhotoFilter.ORIGINAL),
        showProgress = o.optBoolean("showProgress", true),
        showTime = o.optBoolean("showTime", true),
        showControls = o.optBoolean("showControls", true),
        showVolume = o.optBoolean("showVolume", true),
        showLogo = o.optBoolean("showLogo", true),
        showQrCode = o.optBoolean("showQrCode", false),
        captionFont = runCatching { StoryFontChoice.valueOf(o.optString("captionFont")) }.getOrDefault(StoryFontChoice.URBANIST),
        captionColor = o.optInt("captionColor", 0xFF161618.toInt()),
    )
}
