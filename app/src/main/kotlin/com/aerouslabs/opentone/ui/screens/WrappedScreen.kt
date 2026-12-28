package com.aerouslabs.opentone.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.aerouslabs.opentone.core.designsystem.R as DesignR
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.season.WrappedReport
import com.aerouslabs.opentone.share.ShareCardRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Full-screen animated **OpenTone Wrapped** story experience matching the attached dark charcoal
 * and coral wave design. Uses strictly real on-device history from [report] — any stat without
 * enough data is omitted honestly, never fabricated.
 */
@Composable
fun WrappedStoryOverlay(
    report: WrappedReport,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val palette = LocalOpenTonePalette.current
    val scope = rememberCoroutineScope()
    val coral = Color(0xFFFF6F61)
    val darkBg = Color(0xFF0E0E10)

    val pages = remember(report) {
        buildList {
            add("hero")
            if (report.topArtists.isNotEmpty()) add("artists")
            if (report.topMoodLabel != null && report.topMoodPercent != null) add("mood")
            if (report.habitSlices.isNotEmpty()) add("habits")
            if (report.topSongs.isNotEmpty()) add("songs")
            add("summary")
        }
    }
    var pageIdx by remember { mutableIntStateOf(0) }
    val currentPageKey = pages.getOrElse(pageIdx) { "hero" }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF1A1212), darkBg, Color(0xFF1E1311))),
            ),
    ) {
        // Subtle coral corner waves
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(coral.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.20f),
                    radius = size.width * 0.65f,
                ),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(coral.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.88f),
                    radius = size.width * 0.55f,
                ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            // Story progress pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                pages.forEachIndexed { idx, _ ->
                    val fill by animateFloatAsState(
                        targetValue = if (idx <= pageIdx) 1f else 0f,
                        animationSpec = tween(260),
                        label = "wrapProg_$idx",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fill)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(coral),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Header: OpenTone logo + Close + Share page
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OpenToneBrandLogo(navyColor = Color.White, tealColor = coral, modifier = Modifier.size(28.dp))
                    Text("OPENTONE", style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp), color = Color.White)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = {
                            scope.launch {
                                val bmp = withContext(Dispatchers.Default) {
                                    renderWrappedShareCard(context, report, currentPageKey)
                                }
                                withContext(Dispatchers.IO) {
                                    ShareCardRenderer.shareViaSheet(
                                        context = context,
                                        bitmap = bmp,
                                        message = "My OpenTone Wrapped ${report.seasonYear}",
                                        title = "Wrapped ${report.seasonYear}",
                                        artist = "${report.totalPlays} plays on OpenTone",
                                        linkUrl = null,
                                        fileName = "opentone_wrapped_${report.seasonYear}.png",
                                    )
                                }
                            }
                        },
                        modifier = Modifier.defaultMinSize(48.dp, 48.dp).bouncyPress(),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share Wrapped", tint = Color.White)
                    }
                    IconButton(onClick = onClose, modifier = Modifier.defaultMinSize(48.dp, 48.dp).bouncyPress()) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (!report.hasEnoughData) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Wrapped ${report.seasonYear}", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text(
                            text = "Keep listening to unlock your real Wrapped stats. (Incognito plays are never counted.)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = onClose,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = coral, contentColor = Color.White),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) { Text("Back to music") }
                    }
                }
                return@Column
            }

            // Story body (tap left/right to navigate)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clickable {
                        pageIdx = (pageIdx + 1) % pages.size
                    },
            ) {
                AnimatedContent(
                    targetState = currentPageKey,
                    transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                    label = "wrappedPage",
                ) { page ->
                    when (page) {
                        "hero" -> WrappedHeroPage(report, coral)
                        "artists" -> WrappedTopArtistsPage(report, coral)
                        "mood" -> WrappedMoodPage(report, coral)
                        "habits" -> WrappedHabitsPage(report, coral)
                        "songs" -> WrappedTopSongsPage(report, coral)
                        else -> WrappedSummaryPage(report, coral)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    onClick = { if (pageIdx > 0) pageIdx-- },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = if (pageIdx > 0) 0.14f else 0.05f),
                    modifier = Modifier.defaultMinSize(minWidth = 84.dp, minHeight = 44.dp).bouncyPress(),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text("Back", color = Color.White.copy(alpha = if (pageIdx > 0) 1f else 0.4f), style = MaterialTheme.typography.labelLarge)
                    }
                }
                Surface(
                    onClick = { if (pageIdx < pages.lastIndex) pageIdx++ else onClose() },
                    shape = CircleShape,
                    color = coral,
                    modifier = Modifier.defaultMinSize(minWidth = 110.dp, minHeight = 44.dp).bouncyPress(),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 20.dp)) {
                        Text(if (pageIdx < pages.lastIndex) "Next" else "Done", color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
private fun WrappedHeroPage(report: WrappedReport, coral: Color) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Column(modifier = Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Your", style = MaterialTheme.typography.displayMedium.copy(fontSize = 44.sp), color = Color.White)
            Text("Wrapped", style = MaterialTheme.typography.displayMedium.copy(fontSize = 48.sp), color = coral)
            Text("${report.seasonYear}", style = MaterialTheme.typography.displayMedium.copy(fontSize = 44.sp), color = Color.White.copy(alpha = 0.92f))
            Spacer(Modifier.height(6.dp))
            Text("A year of music, memories and moods.", style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.78f))
        }

        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFFFBF9F8),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (report.totalMinutes != null) "Total Listening Time" else "Total Plays",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF6B6D80),
                        )
                        Text(
                            text = if (report.totalMinutes != null) "${report.totalMinutes}" else "${report.totalPlays}",
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF161618),
                        )
                        Text(if (report.totalMinutes != null) "minutes" else "songs played", style = MaterialTheme.typography.bodySmall, color = Color(0xFF6B6D80))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Active Days", style = MaterialTheme.typography.labelMedium, color = Color(0xFF6B6D80))
                        Text("${report.activeDays}", style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold), color = coral)
                        Text("days in ${report.seasonYear}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF6B6D80))
                    }
                }
                report.topArtists.firstOrNull()?.let { top ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ArtistPortraitAvatar(name = top.name, imageUrl = top.artworkUrl, size = 40.dp)
                        Column {
                            Text("Top Artist", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6B6D80))
                            Text(top.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFF161618), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WrappedTopArtistsPage(report: WrappedReport, coral: Color) {
    Column(modifier = Modifier.fillMaxSize().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Your Top Artists", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        report.topArtists.forEachIndexed { idx, artist ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, if (idx == 0) coral.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.10f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("${idx + 1}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = coral, modifier = Modifier.width(20.dp))
                    ArtistPortraitAvatar(name = artist.name, imageUrl = artist.artworkUrl, size = 46.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(artist.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${artist.sharePercent}% of listening · ${artist.plays} plays", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.72f))
                    }
                }
            }
        }
    }
}

@Composable
private fun WrappedMoodPage(report: WrappedReport, coral: Color) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.Start) {
        Text("Your Music Vibe", style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.76f))
        Spacer(Modifier.height(10.dp))
        Text(report.topMoodLabel.orEmpty(), style = MaterialTheme.typography.displayMedium.copy(fontSize = 48.sp), color = Color.White)
        Spacer(Modifier.height(8.dp))
        Text(
            text = "You spent ${report.topMoodPercent}% of your listening in this time window.",
            style = MaterialTheme.typography.titleMedium,
            color = coral,
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = "Calculated strictly from your real local playback timestamps.",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.62f),
        )
    }
}

@Composable
private fun WrappedHabitsPage(report: WrappedReport, coral: Color) {
    val sliceColors = listOf(Color(0xFFFFB29B), coral, Color(0xFF45464E))
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Your Listening Habits", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Spacer(Modifier.height(28.dp))
        Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                var startAngle = -90f
                val stroke = 28.dp.toPx()
                report.habitSlices.forEachIndexed { idx, slice ->
                    val sweep = (slice.percent / 100f) * 360f
                    drawArc(
                        color = sliceColors[idx % sliceColors.size],
                        startAngle = startAngle,
                        sweepAngle = sweep.coerceAtLeast(4f),
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt),
                        topLeft = Offset(stroke / 2f, stroke / 2f),
                        size = Size(size.width - stroke, size.height - stroke),
                    )
                    startAngle += sweep
                }
            }
            Icon(Icons.Rounded.Headphones, contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp))
        }
        Spacer(Modifier.height(24.dp))
        report.habitSlices.forEachIndexed { idx, slice ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(sliceColors[idx % sliceColors.size]))
                    Text(slice.label, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                }
                Text("${slice.percent}%", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = coral)
            }
        }
        Spacer(Modifier.height(22.dp))
        Surface(shape = RoundedCornerShape(16.dp), color = Color.White.copy(alpha = 0.08f)) {
            Text(
                text = "You listened across ${report.activeDays} days in ${report.seasonYear}",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun WrappedTopSongsPage(report: WrappedReport, coral: Color) {
    Column(modifier = Modifier.fillMaxSize().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Your Top 5 Songs", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        report.topSongs.forEachIndexed { idx, entry ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, if (idx == 0) coral.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.10f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("${idx + 1}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = coral, modifier = Modifier.width(20.dp))
                    TrackArtwork(artwork = entry.track.artwork, contentDescription = entry.track.title, size = 46.dp, shape = RoundedCornerShape(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.track.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${entry.track.artistLine} · ${entry.plays}x", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun WrappedSummaryPage(report: WrappedReport, coral: Color) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        OpenToneBrandLogo(navyColor = Color.White, tealColor = coral, modifier = Modifier.size(68.dp))
        Spacer(Modifier.height(14.dp))
        Text("Thanks for listening in ${report.seasonYear}", style = MaterialTheme.typography.headlineSmall, color = Color.White, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text(
            text = buildString {
                append("${report.totalPlays} plays")
                report.totalMinutes?.let { append(" · $it min") }
                append(" · ${report.activeDays} active days")
            },
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = coral,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text("Tap the share button above to save or send this summary.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.68f), textAlign = TextAlign.Center)
    }
}

private fun renderWrappedShareCard(context: Context, report: WrappedReport, pageKey: String): Bitmap {
    val w = 1080
    val h = 1350
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val coral = 0xFFFF6F61.toInt()
    val heading = runCatching { ResourcesCompat.getFont(context, DesignR.font.russo_one) }.getOrNull() ?: Typeface.DEFAULT_BOLD
    val body = runCatching { ResourcesCompat.getFont(context, DesignR.font.urbanist) }.getOrNull() ?: Typeface.SANS_SERIF

    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply {
        shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), 0xFF1D1313.toInt(), 0xFF0E0E10.toInt(), Shader.TileMode.CLAMP)
    })
    ShareCardRenderer.drawCrescentMark(c, 120f, 110f, 76f, AndroidColor.WHITE, coral)
    c.drawText("OPENTONE WRAPPED ${report.seasonYear}", 180f, 122f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE; textSize = 36f; typeface = heading
    })

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = coral; textSize = 68f; typeface = heading }
    val rowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.WHITE; textSize = 44f; typeface = body }
    var y = 300f
    when (pageKey) {
        "artists" -> {
            c.drawText("Top Artists", 90f, y, titlePaint); y += 110f
            report.topArtists.forEachIndexed { i, a ->
                c.drawText(TextUtils.ellipsize("${i + 1}. ${a.name} (${a.sharePercent}%)", rowPaint, 900f, TextUtils.TruncateAt.END).toString(), 90f, y, rowPaint)
                y += 96f
            }
        }
        "songs" -> {
            c.drawText("Top Songs", 90f, y, titlePaint); y += 110f
            report.topSongs.forEachIndexed { i, s ->
                c.drawText(TextUtils.ellipsize("${i + 1}. ${s.track.title} — ${s.plays}x", rowPaint, 900f, TextUtils.TruncateAt.END).toString(), 90f, y, rowPaint)
                y += 96f
            }
        }
        else -> {
            c.drawText("Your ${report.seasonYear}", 90f, y, titlePaint); y += 120f
            report.totalMinutes?.let { c.drawText("$it minutes listened", 90f, y, rowPaint); y += 84f }
            c.drawText("${report.totalPlays} plays · ${report.activeDays} active days", 90f, y, rowPaint); y += 84f
            report.topArtists.firstOrNull()?.let { c.drawText("Top artist: ${it.name}", 90f, y, rowPaint); y += 84f }
            report.topSongs.firstOrNull()?.let {
                c.drawText(TextUtils.ellipsize("Top song: ${it.track.title}", rowPaint, 900f, TextUtils.TruncateAt.END).toString(), 90f, y, rowPaint)
            }
        }
    }
    return bmp
}
