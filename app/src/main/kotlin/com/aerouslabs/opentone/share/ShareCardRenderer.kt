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
 * Pure Android Canvas static share-card renderer (`1080 × 1350`, 4:5 portrait) matching all 7
 * OpenTone 7.1.1 card templates with zero surrounding blueprint/mockup clutter and zero Spotify
 * branding (the Light Plaque encodes a real scannable QR code of the OpenTone song link).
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
        linkUrl: String?,
        positionMs: Long = 0L,
        durationMs: Long = 0L,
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

        val safeTitle = title.ifBlank { "Untitled track" }
        val safeArtist = artist.ifBlank { "OpenTone" }
        val safeMsg = message.ifBlank { ShareCardMessages.presets.first() }
        val hasLink = !linkUrl.isNullOrBlank()
        val cardRadius = w * 0.068f
        val cardPath = Path().apply {
            addRoundRect(RectF(0f, 0f, w, h), cardRadius, cardRadius, Path.Direction.CW)
        }
        c.save()
        c.clipPath(cardPath)

        when (template) {
            ShareCardTemplate.FLOATING_STATUS -> drawFloatingStatus(
                c, w, h, safeTitle, safeArtist, safeMsg, artwork, palette, seedKey, headingType, bodyType, bodyBold, hasLink,
            )
            ShareCardTemplate.TOP_BRAND_OVERLAY -> drawTopBrandOverlay(
                c, w, h, safeTitle, safeArtist, safeMsg, artwork, palette, seedKey, headingType, bodyType, bodyBold, hasLink,
            )
            ShareCardTemplate.CENTERED_POSTER -> drawCenteredPoster(
                c, w, h, safeTitle, safeArtist, safeMsg, artwork, palette, seedKey, headingType, bodyType, bodyBold,
            )
            ShareCardTemplate.MINIMAL_EDITORIAL -> drawMinimalEditorial(
                c, w, h, safeTitle, safeArtist, artwork, palette, headingType, bodyType, bodyBold,
            )
            ShareCardTemplate.LIGHT_PLAQUE_QR -> drawLightPlaqueQr(
                c, w, h, safeTitle, safeArtist, artwork, palette, linkUrl, positionMs, durationMs, headingType, bodyType, bodyBold,
            )
            ShareCardTemplate.DARK_PLAQUE -> drawDarkPlaque(
                c, w, h, safeTitle, safeArtist, artwork, palette, positionMs, durationMs, headingType, bodyType, bodyBold,
            )
            ShareCardTemplate.PILL_WAVE_SPLIT -> drawPillWaveSplit(
                c, w, h, safeTitle, safeArtist, safeMsg, artwork, palette, seedKey, headingType, bodyType, bodyBold, hasLink,
            )
        }
        c.restore()
        return bmp
    }

    /** Template 1: Hero photo w/ centered play, floating white status pill bridging wave crest. */
    private fun drawFloatingStatus(
        c: Canvas, w: Float, h: Float, title: String, artist: String, message: String,
        artwork: Bitmap?, p: ShareCardPalette, seed: String,
        heading: Typeface, body: Typeface, bodyBold: Typeface, hasLink: Boolean,
    ) {
        val heroH = h * 0.53f
        drawHeroArt(c, RectF(0f, 0f, w, heroH), artwork, p)
        drawCornerAccentWaves(c, w, heroH, p)
        drawSoundRings(c, w * 0.78f, heroH * 0.55f, w * 0.30f)
        drawPlayButton(c, w * 0.5f, heroH * 0.45f, w * 0.078f)
        drawShareIconBadge(c, w * 0.90f, h * 0.055f, w * 0.042f, filled = false)

        drawBottomWaveArea(c, w, h, heroH * 0.88f, p)
        drawTopMessagePill(c, w * 0.5f, heroH * 0.93f, message, w * 0.66f, bodyBold, Color.WHITE, p.darkInk, ColorUtils.setAlphaComponent(p.accent, 90))

        drawBrandStack(c, w * 0.20f, h * 0.68f, w * 0.132f, p, heading)
        drawSongText(c, title, artist, w * 0.39f, h * 0.645f, w * 0.54f, bodyBold, body, p, alignCenter = false)
        drawWaveform(c, RectF(w * 0.12f, h * 0.775f, w * 0.88f, h * 0.840f), p.accent, seed, barCount = 32)
        drawCtaPill(c, RectF(w * 0.08f, h * 0.865f, w * 0.92f, h * 0.945f), if (hasLink) "Listen with me on OpenTone" else "Playing on OpenTone", p, bodyBold, playCircle = false)
    }

    /** Template 2: Top-left OpenTone logo over dark scrim, hero play button, inline message. */
    private fun drawTopBrandOverlay(
        c: Canvas, w: Float, h: Float, title: String, artist: String, message: String,
        artwork: Bitmap?, p: ShareCardPalette, seed: String,
        heading: Typeface, body: Typeface, bodyBold: Typeface, hasLink: Boolean,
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

    /** Template 3: Soft cover-tinted poster frame with corner dark/accent waves & square art. */
    private fun drawCenteredPoster(
        c: Canvas, w: Float, h: Float, title: String, artist: String, message: String,
        artwork: Bitmap?, p: ShareCardPalette, seed: String,
        heading: Typeface, body: Typeface, bodyBold: Typeface,
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h, p.accentSoft, ColorUtils.blendARGB(p.accentSoft, Color.WHITE, 0.55f), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w, h, bgPaint)
        drawCornerPosterWaves(c, w, h, p)
        drawTopMessagePill(c, w * 0.5f, h * 0.068f, message, w * 0.60f, bodyBold, Color.argb(235, 255, 255, 255), p.darkInk, ColorUtils.setAlphaComponent(p.accent, 65))
        drawShareIconBadge(c, w * 0.90f, h * 0.068f, w * 0.038f, filled = false, ink = p.darkInk)

        val artSize = w * 0.62f
        val artLeft = (w - artSize) / 2f
        val artTop = h * 0.165f
        val artRect = RectF(artLeft, artTop, artLeft + artSize, artTop + artSize)
        c.drawRoundRect(
            artRect, w * 0.075f, w * 0.075f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.setAlphaComponent(p.accent, 52)
                setShadowLayer(w * 0.035f, 0f, w * 0.015f, ColorUtils.setAlphaComponent(p.accent, 75))
            },
        )
        drawRoundedArtwork(c, artRect, w * 0.075f, artwork, p)
        drawPlayButton(c, artRect.centerX(), artRect.centerY(), w * 0.072f)

        drawSongText(c, title, artist, w * 0.10f, h * 0.675f, w * 0.80f, bodyBold, body, p, alignCenter = true)
        drawWaveform(c, RectF(w * 0.18f, h * 0.768f, w * 0.82f, h * 0.832f), p.accent, seed, barCount = 28)
        drawBrandStack(c, w * 0.5f, h * 0.905f, w * 0.118f, p, heading)
    }

    /** Template 4: Minimal editorial card ("Now Playing on OpenTone") matching reference #4. */
    private fun drawMinimalEditorial(
        c: Canvas, w: Float, h: Float, title: String, artist: String,
        artwork: Bitmap?, p: ShareCardPalette,
        heading: Typeface, body: Typeface, bodyBold: Typeface,
    ) {
        c.drawColor(p.surfaceBg)
        // Top-left square album cover + title/artist beside it
        val artSize = w * 0.23f
        val pad = w * 0.08f
        val artRect = RectF(pad, h * 0.075f, pad + artSize, h * 0.075f + artSize)
        drawRoundedArtwork(c, artRect, w * 0.015f, artwork, p)
        drawSongText(c, title, artist, pad + artSize + w * 0.05f, h * 0.105f, w - (pad * 2f + artSize + w * 0.05f), bodyBold, body, p, alignCenter = false)

        // Bold middle statement
        val bigPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.darkInk
            textSize = w * 0.105f
            typeface = bodyBold
        }
        c.drawText("Now Playing on", pad, h * 0.455f, bigPaint)
        c.drawText("OpenTone", pad, h * 0.555f, bigPaint)

        // Subtle accent rule below headline
        c.drawRoundRect(
            RectF(pad, h * 0.595f, pad + w * 0.18f, h * 0.603f),
            w * 0.004f, w * 0.004f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent },
        )

        // Bottom-left OpenTone crescent mark + wordmark
        drawInlineBrand(c, pad, h * 0.89f, w * 0.11f, p.accent, p.darkInk, heading)
    }

    /** Template 5: Light matte wood plaque with real scannable QR code (zero Spotify branding!). */
    private fun drawLightPlaqueQr(
        c: Canvas, w: Float, h: Float, title: String, artist: String,
        artwork: Bitmap?, p: ShareCardPalette, linkUrl: String?,
        positionMs: Long, durationMs: Long,
        heading: Typeface, body: Typeface, bodyBold: Typeface,
    ) {
        val woodTop = ColorUtils.blendARGB(0xFFF0E1CE.toInt(), p.accent, 0.08f)
        val woodBot = ColorUtils.blendARGB(0xFFE3CFB7.toInt(), p.accent, 0.12f)
        c.drawRect(0f, 0f, w, h, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w, h, woodTop, woodBot, Shader.TileMode.CLAMP)
        })
        // Subtle vertical wood-grain strokes
        val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(14, 110, 82, 52)
            strokeWidth = 2f
        }
        for (i in 0..32) {
            val gx = (w / 32f) * i + sin(i * 1.9).toFloat() * 8f
            c.drawLine(gx, 0f, gx + 12f, h, grainPaint)
        }

        val pad = w * 0.10f
        val artW = w - pad * 2f
        val artH = h * 0.39f
        val artRect = RectF(pad, h * 0.055f, pad + artW, h * 0.055f + artH)
        drawRoundedArtwork(c, artRect, w * 0.036f, artwork, p)

        // Real QR code strip sitting cleanly BELOW artwork (zero overlap with artwork or title!)
        val stripTop = artRect.bottom + h * 0.022f
        val stripH = h * 0.118f
        val stripRect = RectF(pad, stripTop, pad + artW, stripTop + stripH)
        c.drawRoundRect(stripRect, w * 0.030f, w * 0.030f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            setShadowLayer(w * 0.014f, 0f, w * 0.005f, Color.argb(26, 22, 22, 24))
        })
        val qrSize = (stripRect.height() * 0.78f).toInt().coerceAtLeast(84)
        val qrTarget = linkUrl ?: "https://${ShareLinkConfig.GITHUB_PAGES_HOST}/s"
        val qrBmp = QrCodeGenerator.generate(qrTarget, qrSize, p.darkInk, Color.WHITE)
        if (qrBmp != null) {
            val qPad = (stripRect.height() - qrSize) / 2f
            val qDst = RectF(stripRect.left + qPad * 1.3f, stripRect.top + qPad, stripRect.left + qPad * 1.3f + qrSize, stripRect.top + qPad + qrSize)
            c.drawBitmap(qrBmp, null, qDst, Paint(Paint.FILTER_BITMAP_FLAG))
            val scanTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.darkInk
                textSize = w * 0.031f
                typeface = bodyBold
            }
            val subTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.mutedInk
                textSize = w * 0.023f
                typeface = body
            }
            val tx = qDst.right + w * 0.032f
            c.drawText("Scan to listen", tx, stripRect.centerY() - w * 0.006f, scanTp)
            c.drawText(if (linkUrl != null) "Opens in OpenTone" else "OpenTone Music", tx, stripRect.centerY() + w * 0.029f, subTp)
            drawCrescentMark(c, stripRect.right - w * 0.072f, stripRect.centerY(), w * 0.062f, p.darkInk, p.accent)
        } else {
            drawInlineBrand(c, stripRect.left + w * 0.05f, stripRect.centerY(), w * 0.060f, p.accent, p.darkInk, heading)
        }

        // Title, Artist & Heart in their own dedicated row measured from exact font metrics
        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.darkInk
            textSize = w * 0.056f
            typeface = bodyBold
        }
        val artistTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.mutedInk
            textSize = w * 0.036f
            typeface = body
        }
        val metaTop = stripRect.bottom + h * 0.030f
        val textMaxW = artW - w * 0.095f
        val titleBaseline = metaTop - titleTp.ascent()
        val artistBaseline = titleBaseline + titleTp.descent() + h * 0.008f - artistTp.ascent()
        c.drawText(TextUtils.ellipsize(title, titleTp, textMaxW, TextUtils.TruncateAt.END).toString(), pad, titleBaseline, titleTp)
        c.drawText(TextUtils.ellipsize(artist, artistTp, textMaxW, TextUtils.TruncateAt.END).toString(), pad, artistBaseline, artistTp)
        drawHeartIcon(c, pad + artW - w * 0.032f, (metaTop + artistBaseline) * 0.5f, w * 0.028f, p.accent)

        // Progress bar + timestamps cleanly BELOW artist baseline
        val progY = artistBaseline + artistTp.descent() + h * 0.036f
        val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0.05f, 0.95f) else 0.25f
        drawProgressBar(c, pad, pad + artW, progY, progress, p.darkInk, Color.argb(65, 22, 22, 24), thumbColor = p.darkInk)
        val timePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = p.darkInk; textSize = w * 0.027f; typeface = bodyBold }
        val timeBaseline = progY + w * 0.048f
        c.drawText(formatMmSs(positionMs), pad, timeBaseline, timePaint)
        timePaint.textAlign = Paint.Align.RIGHT
        c.drawText(formatMmSs(durationMs), pad + artW, timeBaseline, timePaint)

        // Transport controls row cleanly centered below timestamps
        val transportY = (timeBaseline + h * 0.068f).coerceAtMost(h * 0.915f)
        drawTransportRow(c, w * 0.5f, transportY, w * 0.064f, p.darkInk, p.accent, p.onAccent, isPausedIcon = false)
    }

    /** Template 6: Dark textured wood plaque with top NOW PLAYING + OpenTone logo + glowing bar. */
    private fun drawDarkPlaque(
        c: Canvas, w: Float, h: Float, title: String, artist: String,
        artwork: Bitmap?, p: ShareCardPalette,
        positionMs: Long, durationMs: Long,
        heading: Typeface, body: Typeface, bodyBold: Typeface,
    ) {
        c.drawRect(0f, 0f, w, h, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h, 0xFF1F1E1E.toInt(), 0xFF111113.toInt(), Shader.TileMode.CLAMP)
        })
        // Subtle dark plank grain
        val plankPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(22, 255, 255, 255); strokeWidth = 2f }
        for (i in 1..4) {
            val x = (w / 5f) * i
            c.drawLine(x, 0f, x, h, plankPaint)
        }
        val fineGrain = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(10, 255, 255, 255); strokeWidth = 1.5f }
        for (i in 0..42) {
            val gx = (w / 42f) * i
            c.drawLine(gx, 0f, gx + 4f, h, fineGrain)
        }
        val pad = w * 0.085f
        val npPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(180, 245, 245, 247)
            textSize = w * 0.032f
            typeface = bodyBold
            letterSpacing = 0.08f
        }
        c.drawText("NOW PLAYING", pad, h * 0.075f, npPaint)
        drawInlineBrand(c, w * 0.56f, h * 0.065f, w * 0.062f, p.accent, Color.WHITE, heading)

        val artSize = w - pad * 2f
        val artRect = RectF(pad, h * 0.12f, pad + artSize, h * 0.12f + artSize * 0.80f)
        drawRoundedArtwork(c, artRect, w * 0.042f, artwork, p)

        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = w * 0.064f; typeface = bodyBold }
        val artistTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(190, 230, 230, 236); textSize = w * 0.040f; typeface = body }
        val tTop = artRect.bottom + h * 0.055f
        c.drawText(TextUtils.ellipsize(title, titleTp, artSize, TextUtils.TruncateAt.END).toString(), pad, tTop, titleTp)
        c.drawText(TextUtils.ellipsize(artist, artistTp, artSize, TextUtils.TruncateAt.END).toString(), pad, tTop + w * 0.052f, artistTp)

        val barY = tTop + h * 0.068f
        val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0.08f, 0.92f) else 0.32f
        drawProgressBar(c, pad, pad + artSize, barY, progress, p.accent, Color.argb(75, 255, 255, 255), thumbColor = Color.WHITE, glow = true)
        val timeTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(180, 230, 230, 236); textSize = w * 0.028f; typeface = body }
        c.drawText(formatMmSs(positionMs), pad, barY + w * 0.048f, timeTp)
        timeTp.textAlign = Paint.Align.RIGHT
        c.drawText(formatMmSs(durationMs), pad + artSize, barY + w * 0.048f, timeTp)

        drawTransportRow(c, w * 0.5f, barY + h * 0.088f, w * 0.066f, Color.WHITE, Color.WHITE, 0xFF161618.toInt(), isPausedIcon = true, heartTint = p.accent)

        val foot = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(135, 230, 230, 236)
            textSize = w * 0.026f
            typeface = body
            textAlign = Paint.Align.CENTER
        }
        c.drawText("Stream on OpenTone • Pure Audio", w * 0.5f, h * 0.955f, foot)
    }

    /** Template 7: Top-left white status pill + hero rings + layered wave + logo/title split. */
    private fun drawPillWaveSplit(
        c: Canvas, w: Float, h: Float, title: String, artist: String, message: String,
        artwork: Bitmap?, p: ShareCardPalette, seed: String,
        heading: Typeface, body: Typeface, bodyBold: Typeface, hasLink: Boolean,
    ) {
        val heroH = h * 0.62f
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

    // ---- Shared vector helpers ----

    private fun drawHeroArt(c: Canvas, rect: RectF, artwork: Bitmap?, p: ShareCardPalette) {
        if (artwork != null && !artwork.isRecycled && artwork.width > 0 && artwork.height > 0) {
            c.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { shader = coverShader(artwork, rect) })
        } else {
            c.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, p.accentDeep, p.darkInk, Shader.TileMode.CLAMP)
            })
        }
        c.drawRect(
            rect.left, rect.top + rect.height() * 0.55f, rect.right, rect.bottom,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, rect.top + rect.height() * 0.55f, 0f, rect.bottom, Color.TRANSPARENT, ColorUtils.setAlphaComponent(p.accentDeep, 95), Shader.TileMode.CLAMP)
            },
        )
    }

    private fun drawRoundedArtwork(c: Canvas, rect: RectF, radius: Float, artwork: Bitmap?, p: ShareCardPalette) {
        if (artwork != null && !artwork.isRecycled && artwork.width > 0 && artwork.height > 0) {
            c.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { shader = coverShader(artwork, rect) })
        } else {
            c.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, p.accent, p.darkInk, Shader.TileMode.CLAMP)
            })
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
        val accentWave = Path().apply {
            moveTo(0f, waveTopY + h * 0.035f)
            cubicTo(w * 0.30f, waveTopY + h * 0.09f, w * 0.65f, waveTopY - h * 0.055f, w, waveTopY - h * 0.03f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        c.drawPath(accentWave, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, waveTopY, w, waveTopY + h * 0.14f, p.accent, p.accentDeep, Shader.TileMode.CLAMP)
        })
        val fgWave = Path().apply {
            moveTo(0f, waveTopY + h * 0.085f)
            cubicTo(w * 0.32f, waveTopY + h * 0.015f, w * 0.62f, waveTopY + h * 0.115f, w, waveTopY + h * 0.04f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        c.drawPath(fgWave, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, waveTopY, 0f, h, p.surfaceBg, p.accentSoft, Shader.TileMode.CLAMP)
        })
    }

    private fun drawCornerAccentWaves(c: Canvas, w: Float, heroH: Float, p: ShareCardPalette) {
        val corner = Path().apply {
            moveTo(0f, 0f); lineTo(w * 0.34f, 0f)
            cubicTo(w * 0.25f, heroH * 0.12f, w * 0.10f, heroH * 0.18f, 0f, heroH * 0.24f); close()
        }
        c.drawPath(corner, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ColorUtils.setAlphaComponent(p.accent, 215) })
        val darkCorner = Path().apply {
            moveTo(0f, 0f); lineTo(w * 0.24f, 0f)
            cubicTo(w * 0.16f, heroH * 0.09f, w * 0.07f, heroH * 0.13f, 0f, heroH * 0.16f); close()
        }
        c.drawPath(darkCorner, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ColorUtils.setAlphaComponent(p.darkInk, 225) })
    }

    private fun drawCornerPosterWaves(c: Canvas, w: Float, h: Float, p: ShareCardPalette) {
        val topLeft = Path().apply {
            moveTo(0f, 0f); lineTo(w * 0.32f, 0f)
            cubicTo(w * 0.22f, h * 0.08f, w * 0.09f, h * 0.13f, 0f, h * 0.17f); close()
        }
        c.drawPath(topLeft, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent })
        val botRight = Path().apply {
            moveTo(w, h); lineTo(w * 0.36f, h)
            cubicTo(w * 0.56f, h * 0.90f, w * 0.80f, h * 0.84f, w, h * 0.78f); close()
        }
        c.drawPath(botRight, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent })
        val botDark = Path().apply {
            moveTo(w, h); lineTo(w * 0.56f, h)
            cubicTo(w * 0.68f, h * 0.92f, w * 0.84f, h * 0.88f, w, h * 0.83f); close()
        }
        c.drawPath(botDark, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.darkInk })
    }

    private fun drawSoundRings(c: Canvas, cx: Float, cy: Float, maxR: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; color = Color.argb(65, 255, 255, 255); strokeWidth = maxR * 0.012f
        }
        for (i in 1..3) c.drawCircle(cx, cy, maxR * (0.45f + i * 0.22f), p)
    }

    private fun drawPlayButton(c: Canvas, cx: Float, cy: Float, r: Float) {
        c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; setShadowLayer(r * 0.45f, 0f, r * 0.14f, Color.argb(90, 0, 0, 0))
        })
        val tri = Path().apply {
            moveTo(cx - r * 0.20f, cy - r * 0.30f); lineTo(cx + r * 0.34f, cy); lineTo(cx - r * 0.20f, cy + r * 0.30f); close()
        }
        c.drawPath(tri, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF161618.toInt() })
    }

    private fun drawHeartIcon(c: Canvas, cx: Float, cy: Float, size: Float, color: Int) {
        val path = Path().apply {
            moveTo(cx, cy + size * 0.85f)
            cubicTo(cx - size * 1.3f, cy + size * 0.1f, cx - size * 1.2f, cy - size * 0.9f, cx, cy - size * 0.35f)
            cubicTo(cx + size * 1.2f, cy - size * 0.9f, cx + size * 1.3f, cy + size * 0.1f, cx, cy + size * 0.85f)
            close()
        }
        c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    private fun drawProgressBar(
        c: Canvas, left: Float, right: Float, cy: Float, progress: Float,
        activeColor: Int, trackColor: Int, thumbColor: Int, glow: Boolean = false,
    ) {
        val h = (right - left) * 0.011f
        val fillX = left + (right - left) * progress.coerceIn(0f, 1f)
        c.drawRoundRect(RectF(left, cy - h / 2f, right, cy + h / 2f), h / 2f, h / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = trackColor })
        c.drawRoundRect(RectF(left, cy - h / 2f, fillX, cy + h / 2f), h / 2f, h / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = activeColor
            if (glow) setShadowLayer(h * 2.8f, 0f, 0f, activeColor)
        })
        c.drawCircle(fillX, cy, h * 1.35f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = thumbColor })
    }

    private fun drawTransportRow(
        c: Canvas, cx: Float, cy: Float, playR: Float, iconColor: Int,
        btnColor: Int, btnInk: Int, isPausedIcon: Boolean, heartTint: Int? = null,
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = iconColor }
        c.drawCircle(cx, cy, playR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = btnColor })
        val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = btnInk }
        if (isPausedIcon) {
            val bw = playR * 0.18f
            val bh = playR * 0.56f
            c.drawRoundRect(RectF(cx - bw * 1.4f, cy - bh / 2f, cx - bw * 0.4f, cy + bh / 2f), bw / 2f, bw / 2f, inkPaint)
            c.drawRoundRect(RectF(cx + bw * 0.4f, cy - bh / 2f, cx + bw * 1.4f, cy + bh / 2f), bw / 2f, bw / 2f, inkPaint)
        } else {
            val tri = Path().apply {
                moveTo(cx - playR * 0.20f, cy - playR * 0.30f); lineTo(cx + playR * 0.34f, cy); lineTo(cx - playR * 0.20f, cy + playR * 0.30f); close()
            }
            c.drawPath(tri, inkPaint)
        }

        // Prev / Next triangles
        val off = playR * 2.0f
        val s = playR * 0.28f
        val prev = Path().apply { moveTo(cx - off + s, cy - s); lineTo(cx - off - s * 0.6f, cy); lineTo(cx - off + s, cy + s); close() }
        c.drawPath(prev, p)
        c.drawRect(cx - off - s * 0.9f, cy - s, cx - off - s * 0.6f, cy + s, p)
        val next = Path().apply { moveTo(cx + off - s, cy - s); lineTo(cx + off + s * 0.6f, cy); lineTo(cx + off - s, cy + s); close() }
        c.drawPath(next, p)
        c.drawRect(cx + off + s * 0.6f, cy - s, cx + off + s * 0.9f, cy + s, p)

        // Outer shuffle dot & heart/repeat glyph
        val farOff = playR * 3.8f
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = iconColor; style = Paint.Style.STROKE; strokeWidth = s * 0.24f; strokeCap = Paint.Cap.ROUND }
        c.drawLine(cx - farOff - s * 0.7f, cy - s * 0.45f, cx - farOff + s * 0.7f, cy + s * 0.45f, stroke)
        c.drawLine(cx - farOff - s * 0.7f, cy + s * 0.45f, cx - farOff + s * 0.7f, cy - s * 0.45f, stroke)
        if (heartTint != null) {
            drawHeartIcon(c, cx + farOff, cy, s * 0.8f, heartTint)
        } else {
            c.drawCircle(cx + farOff, cy, s * 0.7f, stroke)
        }
    }

    private fun drawTopMessagePill(
        c: Canvas, cx: Float, cy: Float, text: String, maxWidth: Float,
        typeface: Typeface, bgColor: Int, inkColor: Int, strokeColor: Int,
    ) {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor; textSize = maxWidth * 0.068f; this.typeface = typeface; textAlign = Paint.Align.CENTER
        }
        val ell = TextUtils.ellipsize(text, tp, maxWidth * 0.86f, TextUtils.TruncateAt.END).toString()
        val pillW = (tp.measureText(ell) + maxWidth * 0.16f).coerceIn(maxWidth * 0.42f, maxWidth)
        val pillH = tp.textSize * 2.15f
        val rect = RectF(cx - pillW / 2f, cy - pillH / 2f, cx + pillW / 2f, cy + pillH / 2f)
        c.drawRoundRect(rect, pillH / 2f, pillH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor })
        if (Color.alpha(strokeColor) > 0) {
            c.drawRoundRect(rect, pillH / 2f, pillH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = 2.5f; color = strokeColor
            })
        }
        c.drawText(ell, cx, cy - (tp.ascent() + tp.descent()) / 2f, tp)
    }

    private fun drawShareIconBadge(c: Canvas, cx: Float, cy: Float, r: Float, filled: Boolean, ink: Int = Color.WHITE) {
        if (filled) c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(175, 16, 16, 20) })
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; strokeWidth = r * 0.12f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink }
        c.drawLine(cx - r * 0.30f, cy, cx + r * 0.25f, cy - r * 0.28f, stroke)
        c.drawLine(cx - r * 0.30f, cy, cx + r * 0.25f, cy + r * 0.28f, stroke)
        c.drawCircle(cx - r * 0.30f, cy, r * 0.12f, fill)
        c.drawCircle(cx + r * 0.25f, cy - r * 0.28f, r * 0.12f, fill)
        c.drawCircle(cx + r * 0.25f, cy + r * 0.28f, r * 0.12f, fill)
    }

    private fun drawBrandStack(c: Canvas, cx: Float, cy: Float, markSize: Float, p: ShareCardPalette, heading: Typeface) {
        drawCrescentMark(c, cx, cy - markSize * 0.15f, markSize, p.darkInk, p.accent)
        val word = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.darkInk; textSize = markSize * 0.30f; typeface = heading; textAlign = Paint.Align.CENTER; letterSpacing = 0.06f
        }
        c.drawText("OPENTONE", cx, cy + markSize * 0.62f, word)
    }

    private fun drawInlineBrand(c: Canvas, leftX: Float, cy: Float, markSize: Float, innerColor: Int, textColor: Int, heading: Typeface) {
        drawCrescentMark(c, leftX + markSize * 0.5f, cy, markSize, textColor, innerColor)
        val word = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor; textSize = markSize * 0.54f; typeface = heading; textAlign = Paint.Align.LEFT; letterSpacing = 0.06f
        }
        c.drawText("OPENTONE", leftX + markSize * 1.15f, cy - (word.ascent() + word.descent()) / 2f, word)
    }

    fun drawCrescentMark(c: Canvas, cx: Float, cy: Float, size: Float, outerColor: Int, innerColor: Int) {
        val sx = size / 24f
        val left = cx - size / 2f
        val top = cy - size / 2f
        val outer = Path().apply { addCircle(left + 11.75f * sx, top + 12f * sx, 9.20f * sx, Path.Direction.CW) }
        val outerCut = Path().apply { addCircle(left + 14.40f * sx, top + 12f * sx, 7.35f * sx, Path.Direction.CW) }
        outer.op(outerCut, Path.Op.DIFFERENCE)
        val inner = Path().apply { addCircle(left + 12.85f * sx, top + 12f * sx, 5.55f * sx, Path.Direction.CW) }
        val innerCut = Path().apply { addCircle(left + 10.75f * sx, top + 12f * sx, 4.45f * sx, Path.Direction.CW) }
        inner.op(innerCut, Path.Op.DIFFERENCE)
        c.drawPath(outer, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = outerColor })
        c.drawPath(inner, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = innerColor })
    }

    private fun drawSongText(
        c: Canvas, title: String, artist: String, x: Float, topY: Float, maxW: Float,
        boldType: Typeface, bodyType: Typeface, p: ShareCardPalette, alignCenter: Boolean,
    ) {
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.darkInk; textSize = if (alignCenter) maxW * 0.080f else maxW * 0.110f
            typeface = boldType; textAlign = if (alignCenter) Paint.Align.CENTER else Paint.Align.LEFT
        }
        val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.mutedInk; textSize = titlePaint.textSize * 0.64f; typeface = bodyType; textAlign = titlePaint.textAlign
        }
        val anchorX = if (alignCenter) x + maxW / 2f else x
        c.drawText(TextUtils.ellipsize(title, titlePaint, maxW, TextUtils.TruncateAt.END).toString(), anchorX, topY + titlePaint.textSize, titlePaint)
        c.drawText(TextUtils.ellipsize(artist, artistPaint, maxW, TextUtils.TruncateAt.END).toString(), anchorX, topY + titlePaint.textSize + artistPaint.textSize * 1.45f, artistPaint)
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
            paint.color = ColorUtils.setAlphaComponent(color, ((0.30f + 0.70f * env) * 255).toInt())
            c.drawRoundRect(RectF(rect.left + i * step, rect.centerY() - bh / 2f, rect.left + i * step + barW, rect.centerY() + bh / 2f), barW / 2f, barW / 2f, paint)
        }
    }

    private fun drawCtaPill(c: Canvas, rect: RectF, label: String, p: ShareCardPalette, boldType: Typeface, playCircle: Boolean) {
        val r = rect.height() / 2f
        c.drawRoundRect(rect, r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.darkInk })
        if (playCircle) {
            val cr = rect.height() * 0.34f
            val ccx = rect.left + r * 0.95f
            c.drawCircle(ccx, rect.centerY(), cr, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent })
            val tri = Path().apply {
                moveTo(ccx - cr * 0.24f, rect.centerY() - cr * 0.36f); lineTo(ccx + cr * 0.36f, rect.centerY()); lineTo(ccx - cr * 0.24f, rect.centerY() + cr * 0.36f); close()
            }
            c.drawPath(tri, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.onAccent })
        } else {
            drawWaveform(c, RectF(rect.left + r * 0.55f, rect.centerY() - r * 0.34f, rect.left + r * 1.45f, rect.centerY() + r * 0.34f), p.accent, label, barCount = 7)
        }
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = rect.height() * 0.36f; typeface = boldType; textAlign = Paint.Align.CENTER }
        c.drawText(label, rect.centerX() + r * 0.16f, rect.centerY() - (tp.ascent() + tp.descent()) / 2f, tp)
        val ax = rect.right - r * 0.85f
        val ay = rect.centerY()
        val ch = r * 0.22f
        c.drawPath(Path().apply { moveTo(ax - ch * 0.5f, ay - ch); lineTo(ax + ch * 0.5f, ay); lineTo(ax - ch * 0.5f, ay + ch) }, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = r * 0.08f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        })
    }

    private fun formatMmSs(ms: Long): String {
        val sec = (ms.coerceAtLeast(0L) / 1000L)
        return "%d:%02d".format(sec / 60L, sec % 60L)
    }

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

    fun shareViaSheet(
        context: Context,
        bitmap: Bitmap,
        message: String,
        title: String,
        artist: String,
        linkUrl: String?,
        fileName: String = "opentone_share_card.png",
    ) {
        val folder = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(folder, fileName)
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val bodyText = buildShareText(message, title, artist, linkUrl)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, bodyText)
            clipData = ClipData.newRawUri("OpenTone Share Card", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(send, "Send card: \"$title\"").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
        )
    }

    /** Text-only share intent so Messenger, WhatsApp, Telegram, etc. generate a tappable OG link preview. */
    fun shareLinkOnly(
        context: Context,
        message: String,
        title: String,
        artist: String,
        linkUrl: String,
    ) {
        val bodyText = buildShareText(message, title, artist, linkUrl)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, bodyText)
        }
        context.startActivity(Intent.createChooser(send, "Send link: \"$title\""))
    }

    fun buildShareText(message: String, title: String, artist: String, linkUrl: String?): String = buildString {
        append(message.trim().ifEmpty { ShareCardMessages.presets.first() })
        append("\n$title — $artist")
        if (!linkUrl.isNullOrBlank()) append("\n$linkUrl")
    }
}
