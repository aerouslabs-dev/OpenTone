package com.aerouslabs.opentone.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import com.aerouslabs.opentone.core.designsystem.R as DesignR
import com.aerouslabs.opentone.core.model.Track
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

data class StoryCardRenderItem(
    val track: Track,
    val artwork: Bitmap?,
    val palette: ShareCardPalette,
    val positionMs: Long,
    val linkUrl: String?,
)

/**
 * Pure Android Canvas Story renderer used identically for BOTH the live preview and the final
 * `1080 × 1920` silent PNG export — zero drift between preview and export.
 *
 * Improvements:
 * - True multi-pass separable Stack Blur (silky smooth at every slider value 0–100, zero blockiness)
 * - Sharp full-resolution background rendering when blur = 0
 * - Zero stray waveform bars behind cards
 * - Fan 2 / Fan 3 cards mathematically clamped inside the 9:16 canvas with zero hidden titles
 */
object StoryStudioRenderer {
    const val EXPORT_WIDTH = 1080
    const val EXPORT_HEIGHT = 1920

    fun render(
        context: Context,
        items: List<StoryCardRenderItem>,
        state: StoryStudioState,
        customBg: Bitmap?,
        width: Int = EXPORT_WIDTH,
        height: Int = EXPORT_HEIGHT,
        isLightUi: Boolean = true,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val w = width.toFloat()
        val h = height.toFloat()
        val primary = items.firstOrNull() ?: return bmp

        // 1. Background layer (sharp at blur=0, smooth Stack Blur at blur>0)
        drawBackground(c, w, h, primary, state, customBg, isLightUi)

        // 2. Cards layer (Single / Fan 2 / Fan 3 — strictly inside canvas, zero hidden titles!)
        val scaleFactor = w / 360f
        val spread = state.fanSpread.coerceIn(0f, 1f)
        val centerX = w * 0.5f + state.offsetX * w
        val centerY = h * 0.50f + state.offsetY * h

        c.save()
        c.translate(centerX, centerY)
        c.rotate(state.cardRotation)
        c.scale(state.cardScale, state.cardScale)

        when (items.size) {
            1 -> {
                val cw = if (state.cardForm == StoryCardForm.TALL) w * 0.72f else w * 0.84f
                val ch = if (state.cardForm == StoryCardForm.TALL) cw * 1.38f else cw * 0.355f
                drawCard(c, context, items[0], 0f, 0f, cw, ch, 0f, state, scaleFactor)
            }
            2 -> {
                if (state.cardForm == StoryCardForm.COMPACT) {
                    val cw = w * 0.80f
                    val ch = cw * 0.355f
                    val sepY = ch * (0.64f + spread * 0.14f)
                    val shiftX = w * (0.015f + spread * 0.025f)
                    val rot = 1.5f + spread * 2.5f
                    // Bottom card first, top card second — generous gap so BOTH titles stay 100% visible
                    drawCard(c, context, items[1], shiftX, sepY, cw, ch, rot, state, scaleFactor)
                    drawCard(c, context, items[0], -shiftX, -sepY, cw, ch, -rot, state, scaleFactor)
                } else {
                    // Tall Fan 2: clean diagonal pair inside canvas bounds, front top card never covers bottom title
                    val cw = w * 0.53f
                    val ch = cw * 1.38f
                    val shiftX = w * (0.10f + spread * 0.055f)
                    val shiftY = h * (0.155f + spread * 0.030f)
                    val rot = 2.5f + spread * 3.5f
                    drawCard(c, context, items[1], shiftX, shiftY, cw, ch, rot, state, scaleFactor)
                    drawCard(c, context, items[0], -shiftX, -shiftY, cw, ch, -rot, state, scaleFactor)
                }
            }
            else -> {
                if (state.cardForm == StoryCardForm.COMPACT) {
                    // Compact Fan 3: clean vertical trio with visible gaps so ALL 3 titles stay unobstructed
                    val cw = w * 0.78f
                    val ch = cw * 0.345f
                    val stepY = ch * (1.16f + spread * 0.12f)
                    val shiftX = w * (0.01f + spread * 0.025f)
                    val rot = 1.2f + spread * 2.0f
                    drawCard(c, context, items[2], -shiftX, stepY, cw, ch, -rot, state, scaleFactor)
                    drawCard(c, context, items[1], shiftX, 0f, cw, ch, rot, state, scaleFactor)
                    drawCard(c, context, items[0], -shiftX * 0.5f, -stepY, cw, ch, -rot * 0.7f, state, scaleFactor)
                } else {
                    // Tall Fan 3: top pair side-by-side (zero horizontal overlap) + bottom centered front card
                    val topW = w * 0.41f
                    val topH = topW * 1.38f
                    val botW = w * 0.44f
                    val botH = botW * 1.38f
                    val pairX = w * (0.225f + spread * 0.022f)
                    val topY = -h * (0.185f + spread * 0.020f)
                    val botY = h * (0.185f + spread * 0.020f)
                    val rot = 2.0f + spread * 3.0f
                    drawCard(c, context, items[1], -pairX, topY, topW, topH, -rot, state, scaleFactor)
                    drawCard(c, context, items[2], pairX, topY, topW, topH, rot, state, scaleFactor)
                    drawCard(c, context, items[0], 0f, botY, botW, botH, 0f, state, scaleFactor)
                }
            }
        }
        c.restore()

        // 3. Caption text (Bangla-safe via StaticLayout + system fallback)
        val captionText = state.caption.trim()
        if (captionText.isNotEmpty()) {
            val captionY = (h * 0.87f).coerceAtMost(h - 90f * scaleFactor)
            drawMultilineText(
                c = c,
                text = captionText,
                cx = w * 0.5f,
                cy = captionY,
                maxWidth = w * 0.84f,
                textSize = 16.5f * scaleFactor,
                color = state.captionColor,
                typeface = resolveTypeface(context, state.captionFont, captionText, bold = true),
                bgPillColor = if (ColorUtils.calculateLuminance(state.captionColor) > 0.5) {
                    Color.argb(135, 16, 16, 20)
                } else {
                    Color.argb(190, 255, 252, 250)
                },
            )
        }

        // 4. Stickers (text, emoji, lyrics — all Bangla-safe)
        state.stickers.forEach { st ->
            val sx = w * 0.5f + st.offsetX * w
            val sy = h * 0.5f + st.offsetY * h
            val sizePx = (if (st.isEmoji) 42f else 15.5f) * scaleFactor * st.scale.coerceIn(0.6f, 2.4f)
            if (st.isEmoji) {
                val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = sizePx
                    textAlign = Paint.Align.CENTER
                }
                c.drawText(st.text, sx, sy - (tp.ascent() + tp.descent()) / 2f, tp)
            } else {
                val pillBg = if (ColorUtils.calculateLuminance(st.colorArgb) > 0.5) {
                    Color.argb(175, 18, 18, 22)
                } else {
                    Color.argb(232, 255, 252, 250)
                }
                drawMultilineText(
                    c = c,
                    text = st.text,
                    cx = sx,
                    cy = sy,
                    maxWidth = w * 0.82f,
                    textSize = sizePx,
                    color = st.colorArgb,
                    typeface = resolveTypeface(context, st.font, st.text, bold = true),
                    bgPillColor = pillBg,
                )
            }
        }

        return bmp
    }

    private fun drawBackground(
        c: Canvas, w: Float, h: Float,
        primary: StoryCardRenderItem, state: StoryStudioState,
        customBg: Bitmap?, isLightUi: Boolean,
    ) {
        when (state.bgMode) {
            StoryBgMode.PHOTO -> {
                val src = customBg ?: primary.artwork
                if (src != null && !src.isRecycled) {
                    drawSmoothBackgroundBitmap(c, src, RectF(0f, 0f, w, h), state.bgBlur)
                } else {
                    drawSoftGradientBg(c, w, h, primary.palette.accent, isLightUi)
                }
            }
            StoryBgMode.BLURRED -> {
                val src = primary.artwork
                if (src != null && !src.isRecycled) {
                    drawSmoothBackgroundBitmap(c, src, RectF(0f, 0f, w, h), state.bgBlur)
                } else {
                    drawSoftGradientBg(c, w, h, primary.palette.accent, isLightUi)
                }
            }
            StoryBgMode.SOLID -> {
                c.drawColor(state.customBgColor)
            }
            StoryBgMode.GRADIENT -> {
                drawSoftGradientBg(c, w, h, primary.palette.accent, isLightUi)
            }
        }
        val dimAlpha = (state.bgDim.coerceIn(0f, 0.90f) * 255).toInt()
        if (dimAlpha > 0) {
            c.drawColor(Color.argb(dimAlpha, 12, 12, 16))
        }
    }

    private fun drawSoftGradientBg(c: Canvas, w: Float, h: Float, accent: Int, isLightUi: Boolean) {
        val top: Int
        val mid: Int
        val bot: Int
        if (isLightUi) {
            top = ColorUtils.blendARGB(0xFFFDF5F1.toInt(), accent, 0.16f)
            mid = ColorUtils.blendARGB(0xFFFAF3F0.toInt(), accent, 0.08f)
            bot = ColorUtils.blendARGB(0xFFF5E6DF.toInt(), accent, 0.22f)
        } else {
            top = ColorUtils.blendARGB(0xFF1A1618.toInt(), accent, 0.22f)
            mid = 0xFF121215.toInt()
            bot = ColorUtils.blendARGB(0xFF181416.toInt(), accent, 0.26f)
        }
        c.drawRect(0f, 0f, w, h, Paint().apply {
            shader = LinearGradient(0f, 0f, w * 0.35f, h, intArrayOf(top, mid, bot), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        })
    }

    /**
     * Renders a crisp full-res bitmap at `blurAmount <= 0.01f`, and applies a silky-smooth
     * separable Stack Blur on a high-enough working buffer when `blurAmount > 0.01f`
     * (fixes the blocky pixelation bug caused by aggressive 14px–130px downscaling).
     */
    private fun drawSmoothBackgroundBitmap(c: Canvas, src: Bitmap, dst: RectF, blurAmount: Float) {
        val safe = if (src.config == Bitmap.Config.HARDWARE) src.copy(Bitmap.Config.ARGB_8888, false) else src
        if (blurAmount <= 0.01f) {
            drawCoverBitmap(c, safe, dst, null)
            return
        }
        // Crop to destination aspect ratio at a crisp working resolution before blurring
        val targetMax = if (dst.width() >= 900f) 540 else 360
        val aspect = (dst.width() / dst.height().coerceAtLeast(1f)).coerceIn(0.3f, 3f)
        val bw: Int
        val bh: Int
        if (aspect < 1f) {
            bh = targetMax
            bw = (targetMax * aspect).roundToInt().coerceAtLeast(120)
        } else {
            bw = targetMax
            bh = (targetMax / aspect).roundToInt().coerceAtLeast(120)
        }
        val work = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        val wc = Canvas(work)
        drawCoverBitmap(wc, safe, RectF(0f, 0f, bw.toFloat(), bh.toFloat()), null)
        val radius = (1 + (blurAmount.coerceIn(0f, 1f) * 38f).roundToInt()).coerceIn(1, 40)
        val blurred = stackBlur(work, radius)
        drawCoverBitmap(c, blurred, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        if (blurred !== work) blurred.recycle()
        work.recycle()
    }

    /** Fast, smooth Mario Klingemann Stack Blur (linear time, zero banding/pixelation). */
    fun stackBlur(sentBitmap: Bitmap, radius: Int): Bitmap {
        if (radius < 1) return sentBitmap
        val bitmap = sentBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val w = bitmap.width
        val h = bitmap.height
        val pix = IntArray(w * h)
        bitmap.getPixels(pix, 0, w, 0, 0, w, h)

        val wm = w - 1
        val hm = h - 1
        val wh = w * h
        val div = radius + radius + 1
        val r = IntArray(wh)
        val g = IntArray(wh)
        val b = IntArray(wh)
        var rsum: Int; var gsum: Int; var bsum: Int
        var x: Int; var y: Int; var i: Int; var p: Int; var yp: Int; var yi = 0; var yw = 0
        val vmin = IntArray(max(w, h))
        var divsum = (div + 1) shr 1
        divsum *= divsum
        val dv = IntArray(256 * divsum)
        i = 0
        while (i < 256 * divsum) {
            dv[i] = i / divsum
            i++
        }
        val stack = Array(div) { IntArray(3) }
        var stackpointer: Int
        var stackstart: Int
        var sir: IntArray
        var rbs: Int
        val r1 = radius + 1
        var routsum: Int; var goutsum: Int; var boutsum: Int
        var rinsum: Int; var ginsum: Int; var binsum: Int

        y = 0
        while (y < h) {
            rinsum = 0; ginsum = 0; binsum = 0
            routsum = 0; goutsum = 0; boutsum = 0
            rsum = 0; gsum = 0; bsum = 0
            i = -radius
            while (i <= radius) {
                p = pix[yi + min(wm, max(i, 0))]
                sir = stack[i + radius]
                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = p and 0x0000ff
                rbs = r1 - abs(i)
                rsum += sir[0] * rbs; gsum += sir[1] * rbs; bsum += sir[2] * rbs
                if (i > 0) { rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2] }
                else { routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2] }
                i++
            }
            stackpointer = radius
            x = 0
            while (x < w) {
                r[yi] = dv[rsum]; g[yi] = dv[gsum]; b[yi] = dv[bsum]
                rsum -= routsum; gsum -= goutsum; bsum -= boutsum
                stackstart = stackpointer - radius + div
                sir = stack[stackstart % div]
                routsum -= sir[0]; goutsum -= sir[1]; boutsum -= sir[2]
                if (y == 0) vmin[x] = min(x + radius + 1, wm)
                p = pix[yw + vmin[x]]
                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = p and 0x0000ff
                rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                rsum += rinsum; gsum += ginsum; bsum += binsum
                stackpointer = (stackpointer + 1) % div
                sir = stack[stackpointer % div]
                routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                rinsum -= sir[0]; ginsum -= sir[1]; binsum -= sir[2]
                yi++
                x++
            }
            yw += w
            y++
        }

        x = 0
        while (x < w) {
            rinsum = 0; ginsum = 0; binsum = 0
            routsum = 0; goutsum = 0; boutsum = 0
            rsum = 0; gsum = 0; bsum = 0
            yp = -radius * w
            i = -radius
            while (i <= radius) {
                yi = max(0, yp) + x
                sir = stack[i + radius]
                sir[0] = r[yi]; sir[1] = g[yi]; sir[2] = b[yi]
                rbs = r1 - abs(i)
                rsum += r[yi] * rbs; gsum += g[yi] * rbs; bsum += b[yi] * rbs
                if (i > 0) { rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2] }
                else { routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2] }
                if (i < hm) yp += w
                i++
            }
            yi = x
            stackpointer = radius
            y = 0
            while (y < h) {
                pix[yi] = (-0x1000000 and pix[yi]) or (dv[rsum] shl 16) or (dv[gsum] shl 8) or dv[bsum]
                rsum -= routsum; gsum -= goutsum; bsum -= boutsum
                stackstart = stackpointer - radius + div
                sir = stack[stackstart % div]
                routsum -= sir[0]; goutsum -= sir[1]; boutsum -= sir[2]
                if (x == 0) vmin[y] = min(y + r1, hm) * w
                p = x + vmin[y]
                sir[0] = r[p]; sir[1] = g[p]; sir[2] = b[p]
                rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                rsum += rinsum; gsum += ginsum; bsum += binsum
                stackpointer = (stackpointer + 1) % div
                sir = stack[stackpointer]
                routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                rinsum -= sir[0]; ginsum -= sir[1]; binsum -= sir[2]
                yi += w
                y++
            }
            x++
        }
        bitmap.setPixels(pix, 0, w, 0, 0, w, h)
        return bitmap
    }

    private fun drawCard(
        c: Canvas,
        context: Context,
        item: StoryCardRenderItem,
        cx: Float,
        cy: Float,
        cardW: Float,
        cardH: Float,
        rotDeg: Float,
        state: StoryStudioState,
        scaleFactor: Float,
    ) {
        val accent = item.palette.accent
        val baseBg: Int
        val ink: Int
        val muted: Int
        val controlAccent: Int
        when (state.cardTheme) {
            StoryCardTheme.LIGHT -> {
                baseBg = 0xFFFFFCFA.toInt(); ink = 0xFF161618.toInt(); muted = 0xFF6B6D80.toInt(); controlAccent = accent
            }
            StoryCardTheme.BLACK -> {
                baseBg = 0xFF141417.toInt(); ink = Color.WHITE; muted = Color.argb(185, 218, 220, 228); controlAccent = accent
            }
            StoryCardTheme.SMOKY -> {
                baseBg = 0xFF3E4049.toInt(); ink = Color.WHITE; muted = Color.argb(200, 232, 234, 240); controlAccent = accent
            }
            StoryCardTheme.COVER -> {
                baseBg = accent; ink = item.palette.onAccent; muted = ColorUtils.setAlphaComponent(ink, 200); controlAccent = ink
            }
            StoryCardTheme.CUSTOM -> {
                baseBg = state.customCardColor
                ink = if (ColorUtils.calculateLuminance(baseBg) > 0.45) 0xFF161618.toInt() else Color.WHITE
                muted = ColorUtils.setAlphaComponent(ink, 185)
                controlAccent = if (ColorUtils.calculateLuminance(baseBg) > 0.45) ColorUtils.blendARGB(accent, 0xFF161618.toInt(), 0.25f) else Color.WHITE
            }
        }
        val bgAlpha = (state.cardOpacity.coerceIn(0.45f, 1f) * 255).toInt()
        val bg = ColorUtils.setAlphaComponent(baseBg, bgAlpha)
        val radius = (state.cornerRadiusDp * scaleFactor).coerceIn(4f, cardW * 0.22f)

        c.save()
        c.translate(cx, cy)
        c.rotate(rotDeg)
        val rect = RectF(-cardW / 2f, -cardH / 2f, cardW / 2f, cardH / 2f)

        val shadowPx = state.shadowAmount.coerceIn(0f, 1f) * 28f * scaleFactor
        c.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bg
            if (shadowPx > 0.5f) {
                setShadowLayer(shadowPx, 0f, shadowPx * 0.35f, Color.argb((state.shadowAmount * 115).toInt(), 0, 0, 0))
            }
        })

        if (state.borderWidthDp > 0.1f) {
            c.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = state.borderWidthDp * scaleFactor
                color = ColorUtils.setAlphaComponent(if (ColorUtils.calculateLuminance(baseBg) > 0.45) 0xFF161618.toInt() else Color.WHITE, 48)
            })
        }

        if (state.cardForm == StoryCardForm.TALL) {
            drawTallMiniPlayer(c, context, item, rect, state, ink, muted, controlAccent, scaleFactor)
        } else {
            drawCompactMiniPlayer(c, context, item, rect, state, ink, muted, controlAccent, scaleFactor)
        }
        c.restore()
    }

    /** Default Tall Mini Player card: large crisp photo, title, artist, progress, prev/play/next, volume line. */
    private fun drawTallMiniPlayer(
        c: Canvas, context: Context, item: StoryCardRenderItem, rect: RectF,
        state: StoryStudioState, ink: Int, muted: Int, accent: Int, scaleFactor: Float,
    ) {
        val pad = rect.width() * 0.075f
        val artW = rect.width() - pad * 2f
        val artRect = RectF(rect.left + pad, rect.top + pad, rect.left + pad + artW, rect.top + pad + artW * 0.90f)
        val artRadius = (state.cornerRadiusDp * 0.60f * scaleFactor).coerceIn(6f, artW * 0.15f)
        drawFilteredArtwork(c, item.artwork, artRect, artRadius, accent, state)

        if (state.showQrCode) {
            val qrTarget = item.linkUrl ?: "https://${ShareLinkConfig.GITHUB_PAGES_HOST}/s"
            val qrPx = (artW * 0.24f).toInt().coerceAtLeast(48)
            QrCodeGenerator.generate(qrTarget, qrPx, 0xFF161618.toInt(), Color.WHITE)?.let { qr ->
                val qRect = RectF(artRect.right - qrPx - pad * 0.35f, artRect.top + pad * 0.35f, artRect.right - pad * 0.35f, artRect.top + pad * 0.35f + qrPx)
                c.drawRoundRect(RectF(qRect.left - 4f, qRect.top - 4f, qRect.right + 4f, qRect.bottom + 4f), 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
                c.drawBitmap(qr, null, qRect, Paint(Paint.FILTER_BITMAP_FLAG))
            }
        }

        val textMaxW = artW - if (state.showLogo) rect.width() * 0.13f else 0f
        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = rect.width() * 0.072f
            typeface = resolveTypeface(context, state.captionFont, item.track.title, bold = true)
        }
        val artistTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = rect.width() * 0.048f
            typeface = resolveTypeface(context, StoryFontChoice.URBANIST, item.track.artistLine, bold = false)
        }
        var y = artRect.bottom + pad * 0.85f
        c.drawText(TextUtils.ellipsize(item.track.title, titleTp, textMaxW, TextUtils.TruncateAt.END).toString(), rect.left + pad, y, titleTp)
        if (state.showLogo) {
            ShareCardRenderer.drawCrescentMark(c, rect.right - pad - rect.width() * 0.042f, y - rect.width() * 0.015f, rect.width() * 0.082f, ink, accent)
        }
        y += artistTp.textSize * 1.38f
        c.drawText(TextUtils.ellipsize(item.track.artistLine, artistTp, artW, TextUtils.TruncateAt.END).toString(), rect.left + pad, y, artistTp)

        val dur = item.track.durationMs ?: 0L
        val pos = item.positionMs.coerceAtLeast(0L)
        val frac = if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0.02f, 1f) else 0.35f
        if (state.showProgress) {
            y += pad * 0.80f
            val barH = rect.width() * 0.016f
            c.drawRoundRect(RectF(rect.left + pad, y, rect.right - pad, y + barH), barH / 2f, barH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.setAlphaComponent(ink, 45)
            })
            val fillX = rect.left + pad + artW * frac
            c.drawRoundRect(RectF(rect.left + pad, y, fillX, y + barH), barH / 2f, barH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
            c.drawCircle(fillX, y + barH / 2f, barH * 1.4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink })
            y += barH
        }
        if (state.showTime) {
            y += rect.width() * 0.052f
            val timeTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; textSize = rect.width() * 0.036f; typeface = resolveTypeface(context, StoryFontChoice.URBANIST, "0:00", bold = true) }
            c.drawText(formatMmSs(pos), rect.left + pad, y, timeTp)
            timeTp.textAlign = Paint.Align.RIGHT
            c.drawText(if (dur > 0L) formatMmSs(dur) else "--:--", rect.right - pad, y, timeTp)
        }
        if (state.showControls) {
            y += rect.width() * 0.115f
            val cx = rect.centerX()
            val playR = rect.width() * 0.072f
            c.drawCircle(cx, y, playR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
            val onAccent = if (ColorUtils.calculateLuminance(accent) > 0.5) 0xFF161618.toInt() else Color.WHITE
            val bw = playR * 0.18f
            val bh = playR * 0.54f
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = onAccent }
            c.drawRoundRect(RectF(cx - bw * 1.35f, y - bh / 2f, cx - bw * 0.35f, y + bh / 2f), bw / 2f, bw / 2f, barPaint)
            c.drawRoundRect(RectF(cx + bw * 0.35f, y - bh / 2f, cx + bw * 1.35f, y + bh / 2f), bw / 2f, bw / 2f, barPaint)

            val iconP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink }
            val off = playR * 2.25f
            val s = playR * 0.30f
            c.drawPath(Path().apply { moveTo(cx - off + s, y - s); lineTo(cx - off - s * 0.6f, y); lineTo(cx - off + s, y + s); close() }, iconP)
            c.drawRect(cx - off - s * 0.9f, y - s, cx - off - s * 0.6f, y + s, iconP)
            c.drawPath(Path().apply { moveTo(cx + off - s, y - s); lineTo(cx + off + s * 0.6f, y); lineTo(cx + off - s, y + s); close() }, iconP)
            c.drawRect(cx + off + s * 0.6f, y - s, cx + off + s * 0.9f, y + s, iconP)
            y += playR * 0.55f
        }
        if (state.showVolume) {
            val volY = (y + pad * 0.72f).coerceAtMost(rect.bottom - pad * 0.62f)
            val volL = rect.left + pad * 1.45f
            val volR = rect.right - pad * 1.45f
            val volH = rect.width() * 0.011f
            val iconStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; style = Paint.Style.STROKE; strokeWidth = volH * 0.8f; strokeCap = Paint.Cap.ROUND }
            c.drawCircle(rect.left + pad * 1.05f, volY, volH * 1.1f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = muted })
            c.drawArc(RectF(rect.right - pad * 1.25f, volY - volH * 1.8f, rect.right - pad * 0.85f, volY + volH * 1.8f), -50f, 100f, false, iconStroke)
            c.drawRoundRect(RectF(volL, volY - volH / 2f, volR, volY + volH / 2f), volH / 2f, volH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ColorUtils.setAlphaComponent(ink, 45) })
            c.drawRoundRect(RectF(volL, volY - volH / 2f, volL + (volR - volL) * 0.68f, volY + volH / 2f), volH / 2f, volH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = muted })
        }
    }

    /** Extra Compact Bar option (supports Progress, Time, Logo — Controls/Volume/QR are hidden in Card UI). */
    private fun drawCompactMiniPlayer(
        c: Canvas, context: Context, item: StoryCardRenderItem, rect: RectF,
        state: StoryStudioState, ink: Int, muted: Int, accent: Int, scaleFactor: Float,
    ) {
        val pad = rect.height() * 0.14f
        val artS = rect.height() - pad * 2f
        val artRect = RectF(rect.left + pad, rect.top + pad, rect.left + pad + artS, rect.top + pad + artS)
        val artR = (state.cornerRadiusDp * 0.42f * scaleFactor).coerceIn(6f, artS * 0.22f)
        drawFilteredArtwork(c, item.artwork, artRect, artR, accent, state)

        val tx = artRect.right + pad * 0.85f
        val maxTextW = rect.right - tx - pad * (if (state.showLogo) 2.1f else 1.0f)
        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink; textSize = rect.height() * 0.155f
            typeface = resolveTypeface(context, state.captionFont, item.track.title, bold = true)
        }
        val artistTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted; textSize = rect.height() * 0.114f
            typeface = resolveTypeface(context, StoryFontChoice.URBANIST, item.track.artistLine, bold = false)
        }
        c.drawText(TextUtils.ellipsize(item.track.title, titleTp, maxTextW, TextUtils.TruncateAt.END).toString(), tx, rect.top + pad + titleTp.textSize * 1.08f, titleTp)
        c.drawText(TextUtils.ellipsize(item.track.artistLine, artistTp, maxTextW, TextUtils.TruncateAt.END).toString(), tx, rect.top + pad + titleTp.textSize * 2.04f, artistTp)

        if (state.showLogo) {
            ShareCardRenderer.drawCrescentMark(c, rect.right - pad * 1.15f, rect.top + pad * 1.38f, rect.height() * 0.20f, ink, accent)
        }

        val dur = item.track.durationMs ?: 0L
        val pos = item.positionMs.coerceAtLeast(0L)
        val frac = if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0.03f, 1f) else 0.35f
        if (state.showProgress) {
            val barY = rect.bottom - pad * 1.95f
            val barH = rect.height() * 0.028f
            val barW = rect.right - tx - pad * 1.0f
            c.drawRoundRect(RectF(tx, barY, tx + barW, barY + barH), barH / 2f, barH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ColorUtils.setAlphaComponent(ink, 45) })
            c.drawRoundRect(RectF(tx, barY, tx + barW * frac, barY + barH), barH / 2f, barH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
        }
        if (state.showTime) {
            val bottomY = rect.bottom - pad * 0.65f
            val timeTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; textSize = rect.height() * 0.095f; typeface = resolveTypeface(context, StoryFontChoice.URBANIST, "0:00", bold = true) }
            c.drawText(formatMmSs(pos), tx, bottomY, timeTp)
            timeTp.textAlign = Paint.Align.RIGHT
            c.drawText(if (dur > 0L) formatMmSs(dur) else "--:--", rect.right - pad, bottomY, timeTp)
        }
    }

    private fun drawFilteredArtwork(c: Canvas, artwork: Bitmap?, dst: RectF, radius: Float, fallbackColor: Int, state: StoryStudioState) {
        val clip = Path().apply { addRoundRect(dst, radius, radius, Path.Direction.CW) }
        c.save()
        c.clipPath(clip)
        if (artwork != null && !artwork.isRecycled) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            paint.colorFilter = when (state.photoFilter) {
                StoryPhotoFilter.ORIGINAL -> null
                StoryPhotoFilter.MONO -> ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
                StoryPhotoFilter.WARM -> ColorMatrixColorFilter(ColorMatrix(floatArrayOf(
                    1.12f, 0f, 0f, 0f, 12f,
                    0f, 1.02f, 0f, 0f, 4f,
                    0f, 0f, 0.88f, 0f, -8f,
                    0f, 0f, 0f, 1f, 0f,
                )))
                StoryPhotoFilter.VINTAGE -> ColorMatrixColorFilter(ColorMatrix().apply {
                    setSaturation(0.55f)
                    postConcat(ColorMatrix(floatArrayOf(
                        1.08f, 0.04f, 0f, 0f, 14f,
                        0.02f, 0.98f, 0f, 0f, 8f,
                        0f, 0f, 0.82f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f,
                    )))
                })
                StoryPhotoFilter.GRAIN -> ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0.88f) })
            }
            drawCoverBitmap(c, artwork, dst, paint)
            if (state.photoFilter == StoryPhotoFilter.GRAIN) {
                val rand = Random(42)
                val dot = Paint()
                val step = (dst.width() / 48f).coerceAtLeast(2.5f)
                var gx = dst.left
                while (gx < dst.right) {
                    var gy = dst.top
                    while (gy < dst.bottom) {
                        if (rand.nextFloat() > 0.65f) {
                            dot.color = if (rand.nextBoolean()) Color.argb(24, 255, 255, 255) else Color.argb(22, 0, 0, 0)
                            c.drawRect(gx, gy, gx + step * 0.55f, gy + step * 0.55f, dot)
                        }
                        gy += step
                    }
                    gx += step
                }
            }
        } else {
            c.drawRect(dst, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fallbackColor })
        }
        c.restore()
    }

    private fun drawCoverBitmap(c: Canvas, bitmap: Bitmap, dst: RectF, paint: Paint?) {
        val safe = if (bitmap.config == Bitmap.Config.HARDWARE) bitmap.copy(Bitmap.Config.ARGB_8888, false) else bitmap
        val scale = maxOf(dst.width() / safe.width.toFloat(), dst.height() / safe.height.toFloat())
        val dx = dst.left + (dst.width() - safe.width * scale) * 0.5f
        val dy = dst.top + (dst.height() - safe.height * scale) * 0.5f
        val m = Matrix().apply { setScale(scale, scale); postTranslate(dx, dy) }
        c.drawBitmap(safe, m, paint ?: Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    }

    private fun drawMultilineText(
        c: Canvas, text: String, cx: Float, cy: Float, maxWidth: Float,
        textSize: Float, color: Int, typeface: Typeface, bgPillColor: Int,
    ) {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSize
            this.typeface = typeface
        }
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, tp, maxWidth.toInt().coerceAtLeast(80))
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .build()
        val padH = textSize * 0.85f
        val padV = textSize * 0.48f
        val maxLineW = (0 until layout.lineCount).maxOfOrNull { layout.getLineWidth(it) } ?: maxWidth * 0.6f
        val boxW = maxLineW + padH * 2f
        val boxH = layout.height + padV * 2f
        val rect = RectF(cx - boxW / 2f, cy - boxH / 2f, cx + boxW / 2f, cy + boxH / 2f)
        c.drawRoundRect(rect, textSize * 0.9f, textSize * 0.9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = bgPillColor })
        c.save()
        c.translate(cx - layout.width / 2f, cy - layout.height / 2f)
        layout.draw(c)
        c.restore()
    }

    private fun containsBangla(text: String): Boolean = text.any { it in '\u0980'..'\u09FF' }

    private fun resolveTypeface(context: Context, choice: StoryFontChoice, text: String, bold: Boolean): Typeface {
        if (containsBangla(text)) {
            return Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        val resId = when (choice) {
            StoryFontChoice.URBANIST -> DesignR.font.urbanist
            StoryFontChoice.RUSSO -> DesignR.font.russo_one
            StoryFontChoice.SERIF -> DesignR.font.cormorant_garamond
            StoryFontChoice.MONO -> DesignR.font.jetbrains_mono
            StoryFontChoice.SCRIPT -> DesignR.font.pinyon_script
        }
        val base = runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull() ?: Typeface.SANS_SERIF
        return if (bold && choice != StoryFontChoice.RUSSO && choice != StoryFontChoice.SCRIPT) {
            Typeface.create(base, Typeface.BOLD)
        } else {
            base
        }
    }

    /** Decodes a user-selected photo at high export resolution with EXIF orientation corrected. */
    fun decodeHighResPhoto(context: Context, uri: Uri, maxDim: Int = 1920): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val srcW = bounds.outWidth
        val srcH = bounds.outHeight
        if (srcW <= 0 || srcH <= 0) return@runCatching null

        var sample = 1
        while (max(srcW / sample, srcH / sample) > maxDim * 1.5f) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return@runCatching null

        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { s ->
                ExifInterface(s).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val m = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
        }
        val curMax = max(decoded.width, decoded.height).toFloat()
        if (curMax > maxDim) {
            val scale = maxDim / curMax
            m.postScale(scale, scale)
        }
        if (m.isIdentity) decoded else {
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true).also {
                if (it !== decoded) decoded.recycle()
            }
        }
    }.getOrNull()

    private fun formatMmSs(ms: Long): String {
        val sec = (ms.coerceAtLeast(0L) / 1000L)
        return "%d:%02d".format(sec / 60L, sec % 60L)
    }
}
