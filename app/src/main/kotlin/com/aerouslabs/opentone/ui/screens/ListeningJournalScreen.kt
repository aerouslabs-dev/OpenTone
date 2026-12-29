package com.aerouslabs.opentone.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aerouslabs.opentone.core.designsystem.glass.LocalReduceMotion
import com.aerouslabs.opentone.core.designsystem.motion.AnimatedCountText
import com.aerouslabs.opentone.core.designsystem.motion.DriftingAmbientBlobs
import com.aerouslabs.opentone.core.designsystem.motion.FlameFlickerIcon
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneEmptyState
import com.aerouslabs.opentone.core.designsystem.motion.staggeredEntrance
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.ui.viewmodel.HeatmapDay
import com.aerouslabs.opentone.ui.viewmodel.JournalTimelineEntry
import com.aerouslabs.opentone.ui.viewmodel.ListeningJournalViewModel
import kotlinx.coroutines.delay
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ListeningJournalScreen(
    onBack: (() -> Unit)? = null,
    onGoDiscover: () -> Unit,
    wrappedYear: Int? = null,
    onOpenWrapped: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ListeningJournalViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalOpenTonePalette.current
    val reduceMotion = LocalReduceMotion.current
    var selectedDay by remember { mutableStateOf<HeatmapDay?>(null) }
    var firstLoadStagger by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(500L)
        firstLoadStagger = false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        DriftingAmbientBlobs(intensity = 0.65f)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
        // Teal rounded-bottom streak hero header
        item(key = "journal_hero") {
            Surface(
                color = palette.headerContainer,
                shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
                shadowElevation = if (palette.isDark) 0.dp else 4.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        if (onBack != null) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .bouncyPress(),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = palette.onHeaderContainer,
                                )
                            }
                        } else {
                            Spacer(Modifier.size(48.dp))
                        }
                        Text(
                            text = "Listening Journal",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.onHeaderContainer,
                        )
                        Spacer(Modifier.size(48.dp))
                    }

                    // Glowing circular flame emblem + giant streak number
                    Surface(
                        shape = CircleShape,
                        color = palette.surface,
                        border = BorderStroke(1.5.dp, palette.onHeaderContainer.copy(alpha = 0.25f)),
                        modifier = Modifier.size(80.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            FlameFlickerIcon(
                                active = state.streakDays > 0,
                                tint = if (palette.isDark) palette.primary else palette.secondary,
                                size = 42.dp,
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AnimatedCountText(
                            target = state.streakDays,
                            style = MaterialTheme.typography.displayMedium.copy(fontSize = 44.sp),
                            color = palette.onHeaderContainer,
                        )
                        Text(
                            text = "Day Streak",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.onHeaderContainer,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = state.profileName?.takeIf { it.isNotBlank() }?.let {
                                "You are doing really great, $it!"
                            } ?: "Keep listening to build your daily rhythm!",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.headerSubtleText,
                            textAlign = TextAlign.Center,
                        )
                    }

                    // Real calendar-aligned 7-day strip (current week from locale's firstDayOfWeek)
                    val weekDays = state.currentWeekDays
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        weekDays.forEach { day ->
                            val active = day.plays > 0
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = day.dayLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.SemiBold,
                                    ),
                                    color = palette.onHeaderContainer,
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = when {
                                        active -> palette.navyPanel
                                        day.isToday -> palette.surface
                                        else -> palette.headerBadgeContainer
                                    },
                                    border = if (day.isToday && !active) {
                                        BorderStroke(1.5.dp, palette.onHeaderContainer)
                                    } else {
                                        null
                                    },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (active) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Active on ${day.date}",
                                                tint = palette.onNavyPanel,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        } else {
                                            Text(
                                                text = day.date.dayOfMonth.toString(),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = if (day.isToday) {
                                                    palette.onSurface
                                                } else if (day.isFuture) {
                                                    palette.onHeaderContainer.copy(alpha = 0.55f)
                                                } else {
                                                    palette.onHeaderContainer
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4-column "Your Stats" card + Top Artist badge
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "Your Stats",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Plays", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceVariant)
                                        AnimatedCountText(target = state.totalPlays, color = palette.onSurface)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Artists", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceVariant)
                                        AnimatedCountText(target = state.uniqueArtists, color = palette.onSurface)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Minutes", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceVariant)
                                        AnimatedCountText(target = state.totalMinutes.toInt(), color = palette.onSurface)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Streak", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceVariant)
                                        AnimatedCountText(target = state.streakDays, suffix = "d", color = palette.onSurface)
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = palette.navyPanel,
                            border = BorderStroke(1.dp, palette.navyPanelBorder),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 12.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = state.topArtistName?.let { "Top: $it" } ?: "Insights Ready",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.onNavyPanel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // GitHub-style Listening Activity Heatmap with smooth cell fade-in
        item(key = "heatmap_card") {
            val activeAccent = if (palette.isDark) palette.primary else palette.secondary
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(20.dp),
                color = palette.surface,
                shadowElevation = if (palette.isDark) 2.dp else 4.dp,
                border = BorderStroke(1.dp, palette.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoGraph,
                                contentDescription = null,
                                tint = activeAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Activity Heatmap",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.onSurface,
                            )
                        }
                        Text(
                            text = "Last 12 weeks",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onSurfaceVariant,
                        )
                    }

                    val scrollState = rememberScrollState(Int.MAX_VALUE)
                    val heatmapLevels = palette.heatmapLevels
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(scrollState),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        state.heatmapWeeks.forEachIndexed { weekIdx, week ->
                            val weekAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
                            LaunchedEffect(reduceMotion) {
                                if (reduceMotion) {
                                    weekAlpha.snapTo(1f)
                                } else {
                                    delay((weekIdx * 24).toLong())
                                    weekAlpha.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
                                }
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.graphicsLayer { alpha = weekAlpha.value },
                            ) {
                                week.forEach { day ->
                                    val cellColor by animateColorAsState(
                                        targetValue = heatmapLevels[day.intensity.coerceIn(0, heatmapLevels.lastIndex)],
                                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                        label = "heat_${day.date}",
                                    )
                                    val isSelected = selectedDay?.date == day.date
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(cellColor)
                                            .then(
                                                if (isSelected) {
                                                    Modifier.border(1.5.dp, palette.onSurface, RoundedCornerShape(5.dp))
                                                } else {
                                                    Modifier
                                                },
                                            )
                                            .bouncyPress(pressedScale = 0.85f, enabled = !day.isFuture) { selectedDay = day },
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AnimatedContent(
                            targetState = selectedDay,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "heatTip",
                            modifier = Modifier.weight(1f),
                        ) { day ->
                            val label = if (day == null) {
                                "Tap any square for daily detail"
                            } else {
                                val fmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
                                "${day.date.format(fmt)} · ${day.plays} plays · ${day.minutes} min"
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Less", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceVariant)
                            palette.heatmapLevels.forEach { lvlColor ->
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(lvlColor),
                                )
                            }
                            Text("More", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (wrappedYear != null) {
            item(key = "journal_wrapped_entry") {
                Surface(
                    onClick = onOpenWrapped,
                    shape = RoundedCornerShape(22.dp),
                    color = palette.darkPanel,
                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .bouncyPress(pressedScale = 0.96f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OpenToneBrandLogo(navyColor = androidx.compose.ui.graphics.Color.White, tealColor = palette.primary, modifier = Modifier.size(32.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("OpenTone Wrapped $wrappedYear", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.onDarkPanel)
                            Text("Tap to view your real listening story", style = MaterialTheme.typography.bodySmall, color = palette.onDarkPanel.copy(alpha = 0.76f))
                        }
                        Text("View", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.primary)
                    }
                }
            }
        }

        item(key = "timeline_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Recent Timeline",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.onBackground,
                )
                if (state.timeline.isNotEmpty()) {
                    Text(
                        text = "${state.uniqueArtists} artists",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onSurfaceVariant,
                    )
                }
            }
        }

        if (state.timeline.isEmpty()) {
            item(key = "empty_timeline") {
                OpenToneEmptyState(
                    title = "Your listening journal is waiting",
                    subtitle = "Play songs past 30 seconds and your activity heatmap and timeline will appear right here.",
                    icon = Icons.Rounded.History,
                    actionLabel = "Discover music",
                    onAction = onGoDiscover,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        } else {
            itemsIndexed(state.timeline, key = { _, item -> item.key }) { index, entry ->
                TimelineRow(
                    entry = entry,
                    isLast = index == state.timeline.lastIndex,
                    onPlay = { viewModel.playFromTimeline(entry) },
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .staggeredEntrance(index, firstLoadStagger),
                )
            }
        }
    }
    }
}

@Composable
private fun TimelineRow(
    entry: JournalTimelineEntry,
    isLast: Boolean,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalOpenTonePalette.current
    val activeAccent = if (palette.isDark) palette.primary else palette.secondary
    val dotColor = palette.primary
    val railColor = palette.outlineVariant

    Row(
        modifier = modifier
            .fillMaxWidth()
            .bouncyPress(pressedScale = 0.96f, onClick = onPlay),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier
                .width(24.dp)
                .padding(top = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(54.dp)
                        .background(railColor.copy(alpha = 0.7f)),
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.outlineVariant),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackArtwork(
                    artwork = entry.track.artwork,
                    contentDescription = entry.track.title,
                    size = 48.dp,
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = entry.track.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = entry.track.artistLine.ifBlank { "Unknown artist" },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = entry.timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onSurfaceVariant,
                        )
                        Surface(
                            shape = CircleShape,
                            color = palette.primaryContainer,
                        ) {
                            Text(
                                text = "Played ${entry.playCount}x",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play",
                    tint = activeAccent,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
