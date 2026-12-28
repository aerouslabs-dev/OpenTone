package com.aerouslabs.opentone.share

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.provider.MediaStore
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import com.aerouslabs.opentone.core.designsystem.R as DesignR
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.sin

/**
 * Pure Android Canvas static share-card renderer (`1080 × 1350`, 4:5 portrait) so the live preview
 * inside [com.aerouslabs.opentone.ui.screens.ShareCardSheet] is 100% pixel-identical to the PNG
 * exported to WhatsApp, Instagram, Facebook, or the Gallery.
 */
object ShareCardRenderer {
    const val EXPORT_WIDTH = 1080
    const val EXPORT_HEIGHT = 1350

    fun render(
        context: Context,
        template: ShareCardTemplate,
        title: String,
        artist: String,
        message: String,
        artwork: Bitmap?,
        palette: ShareCardPalette,
        seedKey: String,
        hasLink: Boolean,
        width: Int = EXPORT_WIDTH,
        height: Int = EXPORT_HEIGHT,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val w = width.toFloat()
        val h = height.toFloat()
        val headingType = runCatching { ResourcesCompat.getFont(context, DesignR.font.russo_one) }.getOrNull()
            ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val bodyType = runCatching { ResourcesCompat.getFont(context, DesignR.font.urbanist) }.getOrNull()
            ?: Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        val bodyBold = Typeface.create(bodyType, Typeface.BOLD)
        val bodySemi = Typeface.create(bodyType, Typeface.BOLD)

        val safeTitle = title.ifBlank { "Untitled track" }
        val safeArtist = artist.ifBlank { "OpenTone" }
        val safeMsg = message.ifBlank { ShareCardMessages.presets.first() }
        val cardRadius = w * 0.068f
        val cardPath = Path().apply {
            addRoundRect(RectF(0f, 0f, w, h), cardRadius, cardRadius, Path.Direction.CW)
        }
        c.save()
        c.clipPath(cardPath)

        when (template) {
            ShareCardTemplate.WAVE_SPLIT -> drawWaveSplit(
                c, w, h, safeTitle, safeArtist, safeMsg, artwork, palette, seedKey, headingType, bodyType, bodyBold, hasLink,
            )
            ShareCardTemplate.PLAY_HERO_WAVE -> drawPlayHeroWave(
                c, w, h, safeTitle, safeArtist, safeMsg, artwork, palette, seedKey, headingType, bodyType, bodyBold, hasLink,
            )
            ShareCardTemplate.FLOATING_STATUS -> drawFloatingStatus(
                c, w, h, safeTitle, safeArtist, safeMsg, artwork, palette, seedKey, headingType, bodyType, bodyBold, hasLink,
            )
            ShareCardTemplate.CENTERED_POSTER -> drawCenteredPoster(
                c, w, h, safeTitle, safeArtist, safeMsg, artwork, palette, seedKey, headingType, bodyType, bodyBold,
            )
            ShareCardTemplate.DROPDOWN_PILL_WAVE -> drawDropdownPillWave(
                c, w, h, safeTitle, safeArtist, safeMsg, artwork, palette, seedKey, headingType, bodyType, bodySemi, hasLink,
            )
            ShareCardTemplate.DUAL_ARTWORK_VIBE -> drawDualArtworkVibe(
                c, w, h, safeTitle, safeArtist, safeMsg, artwork, palette, seedKey, headingType, bodyType, bodyBold, hasLink,
            )
            ShareCardTemplate.TOP_BRAND_OVERLAY -> drawTopBrandOverlay(
                c, w, h, safeTitle, safeArtist, safeMsg, artwork, palette, seedKey, headingType, bodyType, bodyBold, hasLink,
            )
        }
        c.restore()
        return bmp
    }

    private fun drawWaveSplit(
        c: Canvas,
        w: Float,
        h: Float,
        title: String,
        artist: String,
        message: String,
        artwork: Bitmap?,
        p: ShareCardPalette,
        seed: String,
        heading: Typeface,
        body: Typeface,
        bodyBold: Typeface,
        hasLink: Boolean,
    ) {
        val heroH = h * 0.62f
        drawHeroArt(c, RectF(0f, 0f, w, heroH), artwork, p)
        drawCornerAccentWaves(c, w, heroH, p, topLeft = true)
        drawSoundRings(c, w * 0.85f, heroH * 0.56f, w * 0.28f)
        drawTopMessagePill(c, w * 0.5f, h * 0.055f, message, w * 0.64f, bodyBold, Color.argb(115, 18, 18, 22), Color.WHITE, Color.argb(110, 255, 255, 255))
        drawShareIconBadge(c, w * 0.90f, h * 0.055f, w * 0.042f, filled = false)

        drawBottomWaveArea(c, w, h, heroH * 0.90f, p)
        // Left: OpenTone mark + wordmark; Right: Title + Artist + waveform
        drawBrandStack(c, w * 0.20f, h * 0.72f, w * 0.135f, p, heading)
        val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ColorUtils.setAlphaComponent(p.darkInk, 34); strokeWidth = w * 0.0028f }
        c.drawLine(w * 0.36f, h * 0.66f, w * 0.36f, h * 0.81f, divider)

        drawSongText(c, title, artist, w * 0.40f, h * 0.68f, w * 0.54f, bodyBold, body, p, alignCenter = false)
        drawWaveform(c, RectF(w * 0.40f, h * 0.775f, w * 0.91f, h * 0.835f), p.accent, seed, barCount = 26)
        drawCtaPill(c, RectF(w * 0.08f, h * 0.865f, w * 0.92f, h * 0.945f), if (hasLink) "Listen on OpenTone" else "Playing on OpenTone", p, bodyBold, playCircle = true)
    }

    private fun drawPlayHeroWave(
        c: Canvas,
        w: Float,
        h: Float,
        title: String,
        artist: String,
        message: String,
        artwork: Bitmap?,
        p: ShareCardPalette,
        seed: String,
        heading: Typeface,
        body: Typeface,
        bodyBold: Typeface,
        hasLink: Boolean,
    ) {
        val heroH = h * 0.60f
        drawHeroArt(c, RectF(0f, 0f, w, heroH), artwork, p)
        drawCornerAccentWaves(c, w, heroH, p, topLeft = true)
        drawPlayButton(c, w * 0.5f, heroH * 0.46f, w * 0.075f)
        drawTopMessagePill(c, w * 0.33f, h * 0.055f, message, w * 0.56f, bodyBold, Color.argb(145, 16, 16, 20), Color.WHITE, Color.argb(120, 255, 255, 255))
        drawShareIconBadge(c, w * 0.90f, h * 0.055f, w * 0.042f, filled = false)

        drawBottomWaveArea(c, w, h, heroH * 0.87f, p)
        drawBrandStack(c, w * 0.21f, h * 0.695f, w * 0.135f, p, heading)
        drawSongText(c, title, artist, w * 0.40f, h * 0.665f, w * 0.53f, bodyBold, body, p, alignCenter = false)
        drawWaveform(c, RectF(w * 0.18f, h * 0.775f, w * 0.82f, h * 0.840f), p.accent, seed, barCount = 30)
        drawCtaPill(c, RectF(w * 0.08f, h * 0.865f, w * 0.92f, h * 0.945f), if (hasLink) "Listen with me on OpenTone" else "Playing on OpenTone", p, bodyBold, playCircle = false)
    }

    private fun drawFloatingStatus(
        c: Canvas,
        w: Float,
        h: Float,
        title: String,
        artist: String,
        message: String,
        artwork: Bitmap?,
        p: ShareCardPalette,
        seed: String,
        heading: Typeface,
        body: Typeface,
        bodyBold: Typeface,
        hasLink: Boolean,
    ) {
        val heroH = h * 0.53f
        drawHeroArt(c, RectF(0f, 0f, w, heroH), artwork, p)
        drawCornerAccentWaves(c, w, heroH, p, topLeft = true)
        drawSoundRings(c, w * 0.78f, heroH * 0.55f, w * 0.30f)
        drawPlayButton(c, w * 0.5f, heroH * 0.45f, w * 0.078f)
        drawShareIconBadge(c, w * 0.90f, h * 0.055f, w * 0.042f, filled = false)

        drawBottomWaveArea(c, w, h, heroH * 0.88f, p)
        // Floating pill bridging the wave crest
        drawTopMessagePill(c, w * 0.5f, heroH * 0.93f, message, w * 0.66f, bodyBold, Color.WHITE, p.darkInk, ColorUtils.setAlphaComponent(p.accent, 90))

        drawSongText(c, title, artist, w * 0.39f, h * 0.645f, w * 0.54f, bodyBold, body, p, alignCenter = false)
        drawBrandStack(c, w * 0.20f, h * 0.68f, w * 0.132f, p, heading)
        drawWaveform(c, RectF(w * 0.12f, h * 0.775f, w * 0.88f, h * 0.840f), p.accent, seed, barCount = 32)
        drawCtaPill(c, RectF(w * 0.08f, h * 0.865f, w * 0.92f, h * 0.945f), if (hasLink) "Listen with me on OpenTone" else "Playing on OpenTone", p, bodyBold, playCircle = false)
    }

    private fun drawCenteredPoster(
        c: Canvas,
        w: Float,
        h: Float,
        title: String,
        artist: String,
        message: String,
        artwork: Bitmap?,
        p: ShareCardPalette,
        seed: String,
        heading: Typeface,
        body: Typeface,
        bodyBold: Typeface,
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h, p.accentSoft, ColorUtils.blendARGB(p.accentSoft, Color.WHITE, 0.55f), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w, h, bgPaint)
        // Diagonal dark + accent corner waves
        drawCornerPosterWaves(c, w, h, p)
        drawTopMessagePill(c, w * 0.5f, h * 0.068f, message, w * 0.60f, bodyBold, Color.argb(235, 255, 255, 255), p.darkInk, ColorUtils.setAlphaComponent(p.accent, 65))
        drawShareIconBadge(c, w * 0.90f, h * 0.068f, w * 0.038f, filled = false, ink = p.darkInk)

        val artSize = w * 0.62f
        val artLeft = (w - artSize) / 2f
        val artTop = h * 0.165f
        val artRect = RectF(artLeft, artTop, artLeft + artSize, artTop + artSize)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(p.accent, 52)
            setShadowLayer(w * 0.035f, 0f, w * 0.015f, ColorUtils.setAlphaComponent(p.accent, 75))
        }
        c.drawRoundRect(artRect, w * 0.075f, w * 0.075f, shadowPaint)
        drawRoundedArtwork(c, artRect, w * 0.075f, artwork, p)
        drawPlayButton(c, artRect.centerX(), artRect.centerY(), w * 0.072f)

        drawSongText(c, title, artist, w * 0.10f, h * 0.675f, w * 0.80f, bodyBold, body, p, alignCenter = true)
        drawWaveform(c, RectF(w * 0.18f, h * 0.768f, w * 0.82f, h * 0.832f), p.accent, seed, barCount = 28)
        drawBrandStack(c, w * 0.5f, h * 0.905f, w * 0.118f, p, heading)
    }

    private fun drawDropdownPillWave(
        c: Canvas,
        w: Float,
        h: Float,
        title: String,
        artist: String,
        message: String,
        artwork: Bitmap?,
        p: ShareCardPalette,
        seed: String,
        heading: Typeface,
        body: Typeface,
        bodyBold: Typeface,
        hasLink: Boolean,
    ) {
        val heroH = h * 0.63f
        drawHeroArt(c, RectF(0f, 0f, w, heroH), artwork, p)
        drawSoundRings(c, w * 0.82f, heroH * 0.45f, w * 0.34f)
        drawTopMessagePill(c, w * 0.31f, h * 0.055f, message, w * 0.52f, bodyBold, Color.argb(232, 255, 255, 255), p.darkInk, Color.TRANSPARENT)
        drawShareIconBadge(c, w * 0.90f, h * 0.055f, w * 0.042f, filled = false)

        drawBottomWaveArea(c, w, h, heroH * 0.89f, p)
        drawBrandStack(c, w * 0.20f, h * 0.725f, w * 0.135f, p, heading)
        drawSongText(c, title, artist, w * 0.40f, h * 0.682f, w * 0.53f, bodyBold, body, p, alignCenter = false)
        drawWaveform(c, RectF(w * 0.40f, h * 0.778f, w * 0.91f, h * 0.838f), p.accent, seed, barCount = 26)
        drawCtaPill(c, RectF(w * 0.08f, h * 0.865f, w * 0.92f, h * 0.945f), if (hasLink) "Listen on OpenTone" else "Playing on OpenTone", p, bodyBold, playCircle = false)
    }

    private fun drawDualArtworkVibe(
        c: Canvas,
        w: Float,
        h: Float,
        title: String,
        artist: String,
        message: String,
        artwork: Bitmap?,
        p: ShareCardPalette,
        seed: String,
        heading: Typeface,
        body: Typeface,
        bodyBold: Typeface,
        hasLink: Boolean,
    ) {
        val heroH = h * 0.50f
        drawHeroArt(c, RectF(0f, 0f, w, heroH), artwork, p)
        // Dark top gradient scrim for legible white wordmark
        c.drawRect(
            0f, 0f, w, h * 0.16f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, 0f, 0f, h * 0.16f, Color.argb(150, 0, 0, 0), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            },
        )
        drawInlineBrand(c, w * 0.08f, h * 0.062f, w * 0.068f, p.accent, Color.WHITE, heading)
        drawShareIconBadge(c, w * 0.90f, h * 0.062f, w * 0.042f, filled = true)
        drawPlayButton(c, w * 0.5f, heroH * 0.50f, w * 0.072f)

        drawBottomWaveArea(c, w, h, heroH * 0.87f, p)
        // Centered message line
        val msgPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.accentDeep
            textSize = w * 0.042f
            typeface = bodyBold
            textAlign = Paint.Align.CENTER
        }
        val ellMsg = TextUtils.ellipsize(message, msgPaint, w * 0.84f, TextUtils.TruncateAt.END).toString()
        c.drawText(ellMsg, w * 0.5f, h * 0.595f, msgPaint)

        // Side-by-side mini square artwork + title/artist
        val miniSize = w * 0.24f
        val miniRect = RectF(w * 0.09f, h * 0.63f, w * 0.09f + miniSize, h * 0.63f + miniSize)
        drawRoundedArtwork(c, miniRect, w * 0.042f, artwork, p)
        drawSongText(c, title, artist, w * 0.37f, h * 0.665f, w * 0.55f, bodyBold, body, p, alignCenter = false)
        drawWaveform(c, RectF(w * 0.12f, h * 0.778f, w * 0.88f, h * 0.842f), p.accent, seed, barCount = 30)
        drawCtaPill(c, RectF(w * 0.08f, h * 0.865f, w * 0.92f, h * 0.945f), if (hasLink) "Listen on OpenTone" else "Playing on OpenTone", p, bodyBold, playCircle = true)
    }

    private fun drawTopBrandOverlay(
        c: Canvas,
        w: Float,
        h: Float,
        title: String,
        artist: String,
        message: String,
        artwork: Bitmap?,
        p: ShareCardPalette,
        seed: String,
        heading: Typeface,
        body: Typeface,
        bodyBold: Typeface,
        hasLink: Boolean,
    ) {
        val heroH = h * 0.54f
        drawHeroArt(c, RectF(0f, 0f, w, heroH), artwork, p)
        c.drawRect(
            0f, 0f, w, h * 0.16f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, 0f, 0f, h * 0.16f, Color.argb(165, 0, 0, 0), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            },
        )
        drawInlineBrand(c, w * 0.08f, h * 0.062f, w * 0.068f, p.accent, Color.WHITE, heading)
        drawShareIconBadge(c, w * 0.90f, h * 0.062f, w * 0.042f, filled = false)
        drawPlayButton(c, w * 0.5f, heroH * 0.48f, w * 0.075f)

        drawBottomWaveArea(c, w, h, heroH * 0.88f, p)
        val msgPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.accentDeep
            textSize = w * 0.040f
            typeface = bodyBold
            textAlign = Paint.Align.CENTER
        }
        val ellMsg = TextUtils.ellipsize(message, msgPaint, w * 0.82f, TextUtils.TruncateAt.END).toString()
        c.drawText(ellMsg, w * 0.5f, h * 0.61f, msgPaint)

        drawBrandStack(c, w * 0.21f, h * 0.71f, w * 0.132f, p, heading)
        drawSongText(c, title, artist, w * 0.40f, h * 0.675f, w * 0.53f, bodyBold, body, p, alignCenter = false)
        drawWaveform(c, RectF(w * 0.18f, h * 0.782f, w * 0.82f, h * 0.844f), p.accent, seed, barCount = 30)
        drawCtaPill(c, RectF(w * 0.08f, h * 0.865f, w * 0.92f, h * 0.945f), if (hasLink) "Listen with me on OpenTone" else "Playing on OpenTone", p, bodyBold, playCircle = false)
    }

    // ---- Shared vector drawing helpers ----

    private fun drawHeroArt(c: Canvas, rect: RectF, artwork: Bitmap?, p: ShareCardPalette) {
        if (artwork != null && !artwork.isRecycled && artwork.width > 0 && artwork.height > 0) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            paint.shader = coverShader(artwork, rect)
            c.drawRect(rect, paint)
        } else {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, p.accentDeep, p.darkInk, Shader.TileMode.CLAMP)
            }
            c.drawRect(rect, paint)
        }
        // Subtle bottom warm tint scrim blending into the wave
        c.drawRect(
            rect.left, rect.top + rect.height() * 0.55f, rect.right, rect.bottom,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, rect.top + rect.height() * 0.55f,
                    0f, rect.bottom,
                    Color.TRANSPARENT,
                    ColorUtils.setAlphaComponent(p.accentDeep, 95),
                    Shader.TileMode.CLAMP,
                )
            },
        )
    }

    private fun drawRoundedArtwork(c: Canvas, rect: RectF, radius: Float, artwork: Bitmap?, p: ShareCardPalette) {
        if (artwork != null && !artwork.isRecycled && artwork.width > 0 && artwork.height > 0) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            paint.shader = coverShader(artwork, rect)
            c.drawRoundRect(rect, radius, radius, paint)
        } else {
            c.drawRoundRect(
                rect, radius, radius,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, p.accent, p.darkInk, Shader.TileMode.CLAMP)
                },
            )
        }
    }

    private fun coverShader(bitmap: Bitmap, dst: RectF): BitmapShader {
        val safe = if (bitmap.config == Bitmap.Config.HARDWARE) bitmap.copy(Bitmap.Config.ARGB_8888, false) else bitmap
        val shader = BitmapShader(safe, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val scale = maxOf(dst.width() / safe.width.toFloat(), dst.height() / safe.height.toFloat())
        val dx = dst.left + (dst.width() - safe.width * scale) * 0.5f
        val dy = dst.top + (dst.height() - safe.height * scale) * 0.5f
        shader.setLocalMatrix(Matrix().apply { setScale(scale, scale); postTranslate(dx, dy) })
        return shader
    }

    private fun drawBottomWaveArea(c: Canvas, w: Float, h: Float, waveTopY: Float, p: ShareCardPalette) {
        // Vibrant accent ribbon sweeping behind the white wave
        val accentWave = Path().apply {
            moveTo(0f, waveTopY + h * 0.035f)
            cubicTo(w * 0.30f, waveTopY + h * 0.09f, w * 0.65f, waveTopY - h * 0.055f, w, waveTopY - h * 0.03f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        c.drawPath(
            accentWave,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, waveTopY, w, waveTopY + h * 0.14f, p.accent, p.accentDeep, Shader.TileMode.CLAMP)
            },
        )
        // Soft creamy foreground wave
        val fgWave = Path().apply {
            moveTo(0f, waveTopY + h * 0.085f)
            cubicTo(w * 0.32f, waveTopY + h * 0.015f, w * 0.62f, waveTopY + h * 0.115f, w, waveTopY + h * 0.04f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        c.drawPath(
            fgWave,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, waveTopY, 0f, h, p.surfaceBg, p.accentSoft, Shader.TileMode.CLAMP)
            },
        )
    }

    private fun drawCornerAccentWaves(c: Canvas, w: Float, heroH: Float, p: ShareCardPalette, topLeft: Boolean) {
        if (!topLeft) return
        val corner = Path().apply {
            moveTo(0f, 0f)
            lineTo(w * 0.34f, 0f)
            cubicTo(w * 0.25f, heroH * 0.12f, w * 0.10f, heroH * 0.18f, 0f, heroH * 0.24f)
            close()
        }
        c.drawPath(corner, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ColorUtils.setAlphaComponent(p.accent, 215) })
        val darkCorner = Path().apply {
            moveTo(0f, 0f)
            lineTo(w * 0.24f, 0f)
            cubicTo(w * 0.16f, heroH * 0.09f, w * 0.07f, heroH * 0.13f, 0f, heroH * 0.16f)
            close()
        }
        c.drawPath(darkCorner, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ColorUtils.setAlphaComponent(p.darkInk, 225) })
    }

    private fun drawCornerPosterWaves(c: Canvas, w: Float, h: Float, p: ShareCardPalette) {
        val topLeft = Path().apply {
            moveTo(0f, 0f)
            lineTo(w * 0.32f, 0f)
            cubicTo(w * 0.22f, h * 0.08f, w * 0.09f, h * 0.13f, 0f, h * 0.17f)
            close()
        }
        c.drawPath(topLeft, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent })
        val botRight = Path().apply {
            moveTo(w, h)
            lineTo(w * 0.36f, h)
            cubicTo(w * 0.56f, h * 0.90f, w * 0.80f, h * 0.84f, w, h * 0.78f)
            close()
        }
        c.drawPath(botRight, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent })
        val botDark = Path().apply {
            moveTo(w, h)
            lineTo(w * 0.56f, h)
            cubicTo(w * 0.68f, h * 0.92f, w * 0.84f, h * 0.88f, w, h * 0.83f)
            close()
        }
        c.drawPath(botDark, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.darkInk })
    }

    private fun drawSoundRings(c: Canvas, cx: Float, cy: Float, maxR: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(65, 255, 255, 255)
            strokeWidth = maxR * 0.012f
        }
        for (i in 1..3) {
            c.drawCircle(cx, cy, maxR * (0.45f + i * 0.22f), p)
        }
    }

    private fun drawPlayButton(c: Canvas, cx: Float, cy: Float, r: Float) {
        c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            setShadowLayer(r * 0.45f, 0f, r * 0.14f, Color.argb(90, 0, 0, 0))
        })
        val tri = Path().apply {
            moveTo(cx - r * 0.20f, cy - r * 0.30f)
            lineTo(cx + r * 0.34f, cy)
            lineTo(cx - r * 0.20f, cy + r * 0.30f)
            close()
        }
        c.drawPath(tri, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF161618.toInt() })
    }

    private fun drawTopMessagePill(
        c: Canvas,
        cx: Float,
        cy: Float,
        text: String,
        maxWidth: Float,
        typeface: Typeface,
        bgColor: Int,
        inkColor: Int,
        strokeColor: Int,
    ) {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = maxWidth * 0.068f
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
        }
        val ell = TextUtils.ellipsize(text, tp, maxWidth * 0.86f, TextUtils.TruncateAt.END).toString()
        val textW = tp.measureText(ell)
        val pillW = (textW + maxWidth * 0.16f).coerceIn(maxWidth * 0.42f, maxWidth)
        val pillH = tp.textSize * 2.15f
        val rect = RectF(cx - pillW / 2f, cy - pillH / 2f, cx + pillW / 2f, cy + pillH / 2f)
        c.drawRoundRect(rect, pillH / 2f, pillH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor })
        if (Color.alpha(strokeColor) > 0) {
            c.drawRoundRect(rect, pillH / 2f, pillH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
                color = strokeColor
            })
        }
        val baseline = cy - (tp.ascent() + tp.descent()) / 2f
        c.drawText(ell, cx, baseline, tp)
    }

    private fun drawShareIconBadge(c: Canvas, cx: Float, cy: Float, r: Float, filled: Boolean, ink: Int = Color.WHITE) {
        if (filled) {
            c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(175, 16, 16, 20) })
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            strokeWidth = r * 0.12f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink }
        val p1 = Pair(cx - r * 0.30f, cy)
        val p2 = Pair(cx + r * 0.25f, cy - r * 0.28f)
        val p3 = Pair(cx + r * 0.25f, cy + r * 0.28f)
        c.drawLine(p1.first, p1.second, p2.first, p2.second, stroke)
        c.drawLine(p1.first, p1.second, p3.first, p3.second, stroke)
        c.drawCircle(p1.first, p1.second, r * 0.12f, fill)
        c.drawCircle(p2.first, p2.second, r * 0.12f, fill)
        c.drawCircle(p3.first, p3.second, r * 0.12f, fill)
    }

    private fun drawBrandStack(c: Canvas, cx: Float, cy: Float, markSize: Float, p: ShareCardPalette, heading: Typeface) {
        drawCrescentMark(c, cx, cy - markSize * 0.15f, markSize, p.darkInk, p.accent)
        val word = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.darkInk
            textSize = markSize * 0.30f
            typeface = heading
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.06f
        }
        c.drawText("OPENTONE", cx, cy + markSize * 0.62f, word)
    }

    private fun drawInlineBrand(c: Canvas, leftX: Float, cy: Float, markSize: Float, innerColor: Int, textColor: Int, heading: Typeface) {
        drawCrescentMark(c, leftX + markSize * 0.5f, cy, markSize, textColor, innerColor)
        val word = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = markSize * 0.54f
            typeface = heading
            textAlign = Paint.Align.LEFT
            letterSpacing = 0.06f
        }
        val base = cy - (word.ascent() + word.descent()) / 2f
        c.drawText("OPENTONE", leftX + markSize * 1.15f, base, word)
    }

    private fun drawCrescentMark(c: Canvas, cx: Float, cy: Float, size: Float, outerColor: Int, innerColor: Int) {
        val sx = size / 24f
        val left = cx - size / 2f
        val top = cy - size / 2f
        val outer = Path().apply {
            addCircle(left + 11.75f * sx, top + 12f * sx, 9.20f * sx, Path.Direction.CW)
        }
        val outerCut = Path().apply {
            addCircle(left + 14.40f * sx, top + 12f * sx, 7.35f * sx, Path.Direction.CW)
        }
        outer.op(outerCut, Path.Op.DIFFERENCE)

        val inner = Path().apply {
            addCircle(left + 12.85f * sx, top + 12f * sx, 5.55f * sx, Path.Direction.CW)
        }
        val innerCut = Path().apply {
            addCircle(left + 10.75f * sx, top + 12f * sx, 4.45f * sx, Path.Direction.CW)
        }
        inner.op(innerCut, Path.Op.DIFFERENCE)

        c.drawPath(outer, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = outerColor })
        c.drawPath(inner, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = innerColor })
    }

    private fun drawSongText(
        c: Canvas,
        title: String,
        artist: String,
        x: Float,
        topY: Float,
        maxW: Float,
        boldType: Typeface,
        bodyType: Typeface,
        p: ShareCardPalette,
        alignCenter: Boolean,
    ) {
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.darkInk
            textSize = if (alignCenter) maxW * 0.080f else maxW * 0.110f
            typeface = boldType
            textAlign = if (alignCenter) Paint.Align.CENTER else Paint.Align.LEFT
        }
        val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.mutedInk
            textSize = titlePaint.textSize * 0.64f
            typeface = bodyType
            textAlign = titlePaint.textAlign
        }
        val anchorX = if (alignCenter) x + maxW / 2f else x
        val tText = TextUtils.ellipsize(title, titlePaint, maxW, TextUtils.TruncateAt.END).toString()
        val aText = TextUtils.ellipsize(artist, artistPaint, maxW, TextUtils.TruncateAt.END).toString()
        c.drawText(tText, anchorX, topY + titlePaint.textSize, titlePaint)
        c.drawText(aText, anchorX, topY + titlePaint.textSize + artistPaint.textSize * 1.45f, artistPaint)
    }

    private fun drawWaveform(c: Canvas, rect: RectF, color: Int, seed: String, barCount: Int) {
        val hVal = seed.hashCode()
        val barW = rect.width() / (barCount * 1.75f)
        val step = (rect.width() - barW) / (barCount - 1).coerceAtLeast(1)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until barCount) {
            val norm = abs(i - (barCount - 1) / 2f) / ((barCount - 1) / 2f)
            val wave = 0.55f + 0.45f * abs(sin(((hVal and 0xFF) + i * 1.37f).toDouble()).toFloat())
            val env = (1f - norm * 0.72f).coerceIn(0.18f, 1f)
            val bh = (rect.height() * wave * env).coerceAtLeast(barW * 1.4f)
            val bx = rect.left + i * step
            val by = rect.centerY() - bh / 2f
            paint.color = ColorUtils.setAlphaComponent(color, ((0.30f + 0.70f * env) * 255).toInt())
            c.drawRoundRect(RectF(bx, by, bx + barW, by + bh), barW / 2f, barW / 2f, paint)
        }
    }

    private fun drawCtaPill(
        c: Canvas,
        rect: RectF,
        label: String,
        p: ShareCardPalette,
        boldType: Typeface,
        playCircle: Boolean,
    ) {
        val r = rect.height() / 2f
        c.drawRoundRect(rect, r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.darkInk })
        if (playCircle) {
            val cr = rect.height() * 0.34f
            val ccx = rect.left + r * 0.95f
            c.drawCircle(ccx, rect.centerY(), cr, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent })
            val tri = Path().apply {
                moveTo(ccx - cr * 0.24f, rect.centerY() - cr * 0.36f)
                lineTo(ccx + cr * 0.36f, rect.centerY())
                lineTo(ccx - cr * 0.24f, rect.centerY() + cr * 0.36f)
                close()
            }
            c.drawPath(tri, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.onAccent })
        } else {
            val miniWave = RectF(rect.left + r * 0.55f, rect.centerY() - r * 0.34f, rect.left + r * 1.45f, rect.centerY() + r * 0.34f)
            drawWaveform(c, miniWave, p.accent, label, barCount = 7)
        }
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = rect.height() * 0.36f
            typeface = boldType
            textAlign = Paint.Align.CENTER
        }
        val base = rect.centerY() - (tp.ascent() + tp.descent()) / 2f
        c.drawText(label, rect.centerX() + r * 0.16f, base, tp)

        // Trailing chevron
        val ax = rect.right - r * 0.85f
        val ay = rect.centerY()
        val ch = r * 0.22f
        val chPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = r * 0.08f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val path = Path().apply {
            moveTo(ax - ch * 0.5f, ay - ch)
            lineTo(ax + ch * 0.5f, ay)
            lineTo(ax - ch * 0.5f, ay + ch)
        }
        c.drawPath(path, chPaint)
    }

    /** Saves the rendered PNG card to `Pictures/OpenTone` (no storage permission on Android 10+). */
    fun saveToGallery(context: Context, bitmap: Bitmap, title: String): Boolean = runCatching {
        val cleanName = title.replace(Regex("""[^a-zA-Z0-9_-]"""), "_").take(32).ifEmpty { "track" }
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "OpenTone_${cleanName}_${LocalDate.now()}_${System.currentTimeMillis() % 10000}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/OpenTone")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        true
    }.getOrDefault(false)

    /** Writes static PNG to cache & hands image + text link to the native Android share sheet. */
    fun shareViaSheet(
        context: Context,
        bitmap: Bitmap,
        message: String,
        title: String,
        artist: String,
        linkUrl: String?,
    ) {
        val folder = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(folder, "opentone_share_card.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

        val bodyText = buildString {
            append(message)
            append("\n$title — $artist")
            if (!linkUrl.isNullOrBlank()) {
                append("\n$linkUrl")
            }
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, bodyText)
            clipData = ClipData.newRawUri("OpenTone Share Card", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(send, "Share \"$title\"")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
        )
    }
}
