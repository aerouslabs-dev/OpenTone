package com.aerouslabs.opentone.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import com.aerouslabs.opentone.core.designsystem.motion.DriftingAmbientBlobs
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneSpringSwitch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.core.model.EqTunings
import com.aerouslabs.opentone.ui.viewmodel.EqualizerViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EqualizerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EqualizerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalOpenTonePalette.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showHeadphones by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importFromUri(uri)
    }

    LaunchedEffect(state.importMessage) {
        val msg = state.importMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearImportMessage()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .bouncyPress(),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Text(
                        text = "Equalizer",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 12.dp),
                    ) {
                        Text(
                            text = if (state.enabled) "ON" else "OFF",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (state.enabled) palette.primary else palette.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(8.dp))
                        OpenToneSpringSwitch(
                            checked = state.enabled,
                            onCheckedChange = viewModel::setEnabled,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            DriftingAmbientBlobs(intensity = 0.5f)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
            // Live frequency-response curve preview
            item(key = "curve_preview") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = if (palette.isDark) 2.dp else 0.dp,
                    shadowElevation = if (palette.isDark) 0.dp else 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = state.activeProfile.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (state.enabled) "Float-PCM Biquad DSP" else "Bypassed",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        LiveEqCurveChart(
                            curveDb = state.curveDb,
                            enabled = state.enabled,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(136.dp),
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("20 Hz", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("1 kHz", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("20 kHz", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // 5 vertical band sliders (60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz)
            item(key = "band_sliders") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = if (palette.isDark) 2.dp else 0.dp,
                    shadowElevation = if (palette.isDark) 0.dp else 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        EqTunings.BandLabels.forEachIndexed { idx, freqLabel ->
                            val gain = state.bandGainsDb.getOrElse(idx) { 0f }
                            VerticalBandSlider(
                                label = freqLabel,
                                valueDb = gain,
                                enabled = true,
                                onValueChange = { nextDb -> viewModel.updateBand(idx, nextDb) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Preset chips (full text, no truncation)
            item(key = "preset_chips") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Presets",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.presets.forEach { preset ->
                            val selected = state.activeProfile.id == preset.id
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectPreset(preset) },
                                label = {
                                    Text(
                                        text = preset.name,
                                        softWrap = false,
                                        maxLines = 1,
                                    )
                                },
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                            )
                        }
                    }
                }
            }

            // Import AutoEq / APO / Wavelet profile + measured headphone corrections
            item(key = "advanced_eq_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("text/plain", "*/*")) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.FileOpen, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import AutoEq", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = { showHeadphones = !showHeadphones },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Headphones, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (showHeadphones) "Hide Headphones" else "Headphones (${state.headphones.size})",
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            if (state.imported.isNotEmpty()) {
                item(key = "imported_header") {
                    Text(
                        text = "Imported Profiles",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
                items(state.imported, key = { "imp:${it.id}" }) { prof ->
                    val selected = state.activeProfile.id == prof.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.selectPreset(prof) },
                        shape = MaterialTheme.shapes.medium,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prof.name, style = MaterialTheme.typography.titleSmall)
                                prof.detail?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            IconButton(onClick = { viewModel.removeImported(prof.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, "Remove profile")
                            }
                        }
                    }
                }
            }

            if (showHeadphones && state.headphones.isNotEmpty()) {
                item(key = "hp_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Measured Headphone Targets",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        TextButton(onClick = { showHeadphones = false }) { Text("Close") }
                    }
                }
                items(state.headphones, key = { "hp:${it.id}" }) { hp ->
                    val selected = state.activeProfile.id == hp.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.selectPreset(hp) },
                        shape = MaterialTheme.shapes.medium,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${hp.group.orEmpty()} ${hp.name}".trim(), style = MaterialTheme.typography.titleSmall)
                                hp.detail?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (selected) {
                                Icon(Icons.Rounded.Check, "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun LiveEqCurveChart(
    curveDb: List<Float>,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val lineColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val zeroLineColor = MaterialTheme.colorScheme.outline

    val target = remember(curveDb, enabled) {
        if (enabled) curveDb else List(curveDb.size) { 0f }
    }
    var fromCurve by remember { mutableStateOf(target) }
    var toCurve by remember { mutableStateOf(target) }
    val blend = remember { Animatable(1f) }

    LaunchedEffect(target) {
        fromCurve = List(target.size) { i ->
            val a = fromCurve.getOrElse(i) { 0f }
            val b = toCurve.getOrElse(i) { 0f }
            a + (b - a) * blend.value
        }
        toCurve = target
        blend.snapTo(0f)
        blend.animateTo(1f, tween(durationMillis = 220))
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val rangeDb = 14f
        val midY = h / 2f

        // Grid lines (+12, +6, 0, -6, -12)
        listOf(-12f, -6f, 0f, 6f, 12f).forEach { db ->
            val y = midY - (db / rangeDb) * (h * 0.45f)
            drawLine(
                color = if (db == 0f) zeroLineColor else gridColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = if (db == 0f) 1.5.dp.toPx() else 1.dp.toPx(),
            )
        }

        val count = toCurve.size
        if (count < 2) return@Canvas
        val t = blend.value
        val path = Path()
        val fillPath = Path()
        for (i in 0 until count) {
            val a = fromCurve.getOrElse(i) { 0f }
            val b = toCurve[i]
            val db = a + (b - a) * t
            val x = (i.toFloat() / (count - 1)) * w
            val y = (midY - (db / rangeDb) * (h * 0.45f)).coerceIn(4f, h - 4f)
            if (i == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, midY)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(w, midY)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                0f to lineColor.copy(alpha = 0.24f),
                1f to lineColor.copy(alpha = 0.02f),
            ),
        )
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
private fun VerticalBandSlider(
    label: String,
    valueDb: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val minDb = -12f
    val maxDb = 12f
    val fraction = ((valueDb - minDb) / (maxDb - minDb)).coerceIn(0f, 1f)
    val smoothFraction by animateFloatAsState(targetValue = fraction, label = "band$label")
    val trackBg = MaterialTheme.colorScheme.surfaceVariant
    val fillColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val thumbFill = MaterialTheme.colorScheme.surface
    val formatted = if (valueDb >= 0f) "+%.1f".format(valueDb) else "%.1f".format(valueDb)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = formatted,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )

        Box(
            modifier = Modifier
                .width(42.dp)
                .height(176.dp)
                .pointerInput(Unit) {
                    fun yToDb(y: Float): Float {
                        val f = (1f - (y / size.height.toFloat())).coerceIn(0f, 1f)
                        val raw = minDb + f * (maxDb - minDb)
                        // Snap cleanly in 0.5 dB increments for crisp tactile steps
                        return (kotlin.math.round(raw * 2f) / 2f).coerceIn(minDb, maxDb)
                    }
                    detectTapGestures { offset -> onValueChange(yToDb(offset.y)) }
                }
                .pointerInput(Unit) {
                    fun yToDb(y: Float): Float {
                        val f = (1f - (y / size.height.toFloat())).coerceIn(0f, 1f)
                        val raw = minDb + f * (maxDb - minDb)
                        return (kotlin.math.round(raw * 2f) / 2f).coerceIn(minDb, maxDb)
                    }
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        onValueChange(yToDb(change.position.y))
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackW = 8.dp.toPx()
                val cx = size.width / 2f
                val padV = 10.dp.toPx()
                val usableH = size.height - padV * 2
                val corner = CornerRadius(trackW / 2f, trackW / 2f)

                // Inactive background track
                drawRoundRect(
                    color = trackBg,
                    topLeft = Offset(cx - trackW / 2f, padV),
                    size = Size(trackW, usableH),
                    cornerRadius = corner,
                )

                // Active violet fill from bottom up to thumb (matching image_edd176.jpg)
                val thumbY = padV + (1f - smoothFraction) * usableH
                val activeH = (padV + usableH) - thumbY
                if (activeH > 0f) {
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(cx - trackW / 2f, thumbY),
                        size = Size(trackW, activeH),
                        cornerRadius = corner,
                    )
                }

                // Crisp thumb indicator
                val thumbR = 9.dp.toPx()
                drawCircle(
                    color = fillColor,
                    radius = thumbR,
                    center = Offset(cx, thumbY),
                )
                drawCircle(
                    color = thumbFill,
                    radius = thumbR - 2.5.dp.toPx(),
                    center = Offset(cx, thumbY),
                )
            }
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
