package com.aerouslabs.opentone.share

import android.graphics.Bitmap
import androidx.palette.graphics.Palette
import kotlin.math.abs
import kotlin.math.pow

/**
 * Exact 7 distinct share card designs from the OpenTone 7.1.1 attached sheets:
 * 1. [FLOATING_STATUS]  — hero photo + floating status pill bridging wave + logo/title + CTA
 * 2. [TOP_BRAND_OVERLAY] — top-left OpenTone wordmark over dark scrim + centered play + wave + CTA
 * 3. [CENTERED_POSTER]   — soft cover-tinted poster with corner waves + framed square art + bottom mark
 * 4. [MINIMAL_EDITORIAL] — clean warm editorial card: top-left mini art/meta + bold "Now Playing on OpenTone"
 * 5. [LIGHT_PLAQUE_QR]   — light wood/matte plaque with photo, real scannable QR code & player controls (NO Spotify)
 * 6. [DARK_PLAQUE]       — dark matte wood plaque with top NOW PLAYING + logo + glowing progress + controls
 * 7. [PILL_WAVE_SPLIT]   — top-left status pill + hero rings + layered wave + logo/title split + CTA
 */
enum class ShareCardTemplate(val displayName: String, val shortHint: String) {
    FLOATING_STATUS("Floating Wave", "Bridging pill & wave"),
    TOP_BRAND_OVERLAY("Top Overlay", "Top logo & hero play"),
    CENTERED_POSTER("Poster Frame", "Tinted framed art"),
    MINIMAL_EDITORIAL("Editorial", "Minimal clean type"),
    LIGHT_PLAQUE_QR("Light Plaque", "Real QR & controls"),
    DARK_PLAQUE("Dark Plaque", "Dark wood & glow"),
    PILL_WAVE_SPLIT("Pill Wave", "Top pill & rings"),
}

/**
 * Deduplicated share message options extracted from all attached card mockups (zero duplicates),
 * plus free-form custom text entry inside the Share sheet.
 */
object ShareCardMessages {
    val presets: List<String> = listOf(
        "Listen with me 🎧",
        "I'm listening to...",
        "Currently vibing to...",
        "Now playing...",
        "On repeat... 🔁",
        "My current favorite... ❤️",
        "This one hits different...",
        "A little music break... 🎵",
        "This is my jam!",
        "Good vibes only ✨",
        "Music heals ❤️",
        "A little music, a little moment.",
        "A little music, a little me.",
        "Music = Happiness ❤️",
        "Just Press Play ▶️",
        "Music is my mood.",
        "Just playing...",
        "Feel the vibe 🎵",
        "Music is better together.",
        "Just vibing...",
        "Let's vibe together ✨",
        "Feel the music...",
        "Let's groove together!",
    )
}

/** Cover-art-driven color palette derived with AndroidX [Palette], defaulting to OpenTone coral. */
data class ShareCardPalette(
    val accent: Int,
    val accentDeep: Int,
    val accentSoft: Int,
    val surfaceBg: Int,
    val darkInk: Int,
    val mutedInk: Int,
    val onAccent: Int,
    val onDark: Int,
) {
    companion object {
        private const val CORAL_FALLBACK = 0xFFFF6F61.toInt()
        private const val CHARCOAL = 0xFF161618.toInt()
        private const val WARM_WHITE = 0xFFFBF9F8.toInt()
        private const val MUTED_INK = 0xFF6B6D80.toInt()

        fun defaultCoral(): ShareCardPalette = fromAccent(CORAL_FALLBACK)

        fun fromBitmap(bitmap: Bitmap?): ShareCardPalette {
            if (bitmap == null || bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
                return defaultCoral()
            }
            val safe = if (bitmap.config == Bitmap.Config.HARDWARE) {
                bitmap.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                bitmap
            }
            val palette = runCatching {
                Palette.from(safe)
                    .maximumColorCount(16)
                    .generate()
            }.getOrNull()
            val chosen = palette?.let { p ->
                p.vibrantSwatch?.rgb
                    ?: p.lightVibrantSwatch?.rgb?.let { darkenIfTooLight(it) }
                    ?: p.dominantSwatch?.rgb
                    ?: p.mutedSwatch?.rgb
            } ?: CORAL_FALLBACK
            return fromAccent(normalizeAccent(chosen))
        }

        fun fromAccent(rawAccent: Int): ShareCardPalette {
            val accent = normalizeAccent(rawAccent)
            val deep = shiftLightness(accent, -0.18f)
            val soft = blendRgb(0xFFFFFFFF.toInt(), accent, 0.14f)
            val surface = blendRgb(WARM_WHITE, accent, 0.045f)
            val onAccent = if (contrastRatio(0xFFFFFFFF.toInt(), accent) >= 3.2) {
                0xFFFFFFFF.toInt()
            } else {
                CHARCOAL
            }
            return ShareCardPalette(
                accent = accent,
                accentDeep = deep,
                accentSoft = soft,
                surfaceBg = surface,
                darkInk = CHARCOAL,
                mutedInk = MUTED_INK,
                onAccent = onAccent,
                onDark = 0xFFFFFFFF.toInt(),
            )
        }

        private fun normalizeAccent(color: Int): Int {
            if (color == CORAL_FALLBACK) return CORAL_FALLBACK
            val hsl = rgbToHsl(color)
            if (hsl[1] < 0.12f) return CORAL_FALLBACK
            hsl[1] = hsl[1].coerceIn(0.45f, 0.90f)
            hsl[2] = hsl[2].coerceIn(0.36f, 0.62f)
            return hslToRgb(hsl)
        }

        private fun darkenIfTooLight(color: Int): Int {
            val hsl = rgbToHsl(color)
            if (hsl[2] > 0.68f) hsl[2] = 0.56f
            return hslToRgb(hsl)
        }

        private fun shiftLightness(color: Int, delta: Float): Int {
            val hsl = rgbToHsl(color)
            hsl[2] = (hsl[2] + delta).coerceIn(0.18f, 0.85f)
            return hslToRgb(hsl)
        }

        private fun blendRgb(c1: Int, c2: Int, ratio: Float): Int {
            val inv = 1f - ratio
            val r = (((c1 shr 16) and 0xFF) * inv + ((c2 shr 16) and 0xFF) * ratio).toInt().coerceIn(0, 255)
            val g = (((c1 shr 8) and 0xFF) * inv + ((c2 shr 8) and 0xFF) * ratio).toInt().coerceIn(0, 255)
            val b = ((c1 and 0xFF) * inv + (c2 and 0xFF) * ratio).toInt().coerceIn(0, 255)
            return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }

        private fun relativeLuminance(color: Int): Double {
            fun ch(v: Int): Double {
                val s = v / 255.0
                return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
            }
            return 0.2126 * ch((color shr 16) and 0xFF) +
                0.7152 * ch((color shr 8) and 0xFF) +
                0.0722 * ch(color and 0xFF)
        }

        private fun contrastRatio(fg: Int, bg: Int): Double {
            val l1 = relativeLuminance(fg)
            val l2 = relativeLuminance(bg)
            return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
        }

        private fun rgbToHsl(color: Int): FloatArray {
            val r = ((color shr 16) and 0xFF) / 255f
            val g = ((color shr 8) and 0xFF) / 255f
            val b = (color and 0xFF) / 255f
            val max = maxOf(r, g, b)
            val min = minOf(r, g, b)
            val d = max - min
            val l = (max + min) / 2f
            if (d == 0f) return floatArrayOf(0f, 0f, l)
            val s = if (l > 0.5f) d / (2f - max - min) else d / (max + min)
            val h = when (max) {
                r -> ((g - b) / d + (if (g < b) 6f else 0f)) * 60f
                g -> ((b - r) / d + 2f) * 60f
                else -> ((r - g) / d + 4f) * 60f
            }
            return floatArrayOf(h, s, l)
        }

        private fun hslToRgb(hsl: FloatArray): Int {
            val h = ((hsl[0] % 360f) + 360f) % 360f
            val s = hsl[1].coerceIn(0f, 1f)
            val l = hsl[2].coerceIn(0f, 1f)
            val c = (1f - abs(2f * l - 1f)) * s
            val x = c * (1f - abs((h / 60f) % 2f - 1f))
            val m = l - c / 2f
            val (r1, g1, b1) = when {
                h < 60f -> Triple(c, x, 0f)
                h < 120f -> Triple(x, c, 0f)
                h < 180f -> Triple(0f, c, x)
                h < 240f -> Triple(0f, x, c)
                h < 300f -> Triple(x, 0f, c)
                else -> Triple(c, 0f, x)
            }
            val r = ((r1 + m) * 255f).toInt().coerceIn(0, 255)
            val g = ((g1 + m) * 255f).toInt().coerceIn(0, 255)
            val b = ((b1 + m) * 255f).toInt().coerceIn(0, 255)
            return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
}
