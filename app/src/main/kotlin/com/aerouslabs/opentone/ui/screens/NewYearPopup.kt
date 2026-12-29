package com.aerouslabs.opentone.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Seasonal **New Year Popup** (1–10 January inclusive, shown once per year), matching the
 * attached white celebration card design with vector fireworks, music note, vinyl disc,
 * real playable `"New Year's Beats YYYY"` playlist, Close, and `"Maybe Later • Explore App"`.
 */
@Composable
fun NewYearPopupDialog(
    year: Int,
    playlistCount: Int,
    onStartCelebration: () -> Unit,
    onDismiss: () -> Unit,
) {
    val coral = Color(0xFFFF6F61)
    val gold = Color(0xFFD9A441)
    val charcoal = Color(0xFF161618)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            shadowElevation = 24.dp,
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .defaultMinSize(48.dp, 48.dp)
                        .bouncyPress(),
                ) {
                    Surface(shape = CircleShape, color = Color(0xFFF2F2F5), modifier = Modifier.size(34.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = charcoal, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OpenToneBrandLogo(navyColor = charcoal, tealColor = coral, modifier = Modifier.size(28.dp))
                        Column {
                            Text("OPENTONE", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp), color = charcoal)
                            Text("MUSIC STREAMING", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, letterSpacing = 1.4.sp), color = Color(0xFF6B6D80))
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Vector fireworks, music note, confetti & vinyl celebration graphic
                    Canvas(modifier = Modifier.fillMaxWidth().height(132.dp)) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        // Left & right fireworks bursts
                        for (i in 0..7) {
                            val ang = i * (Math.PI / 4.0)
                            val r1 = 10.dp.toPx()
                            val r2 = 24.dp.toPx()
                            drawLine(
                                color = gold.copy(alpha = 0.7f),
                                start = Offset(cx - 56.dp.toPx() + (kotlin.math.cos(ang) * r1).toFloat(), cy - 28.dp.toPx() + (kotlin.math.sin(ang) * r1).toFloat()),
                                end = Offset(cx - 56.dp.toPx() + (kotlin.math.cos(ang) * r2).toFloat(), cy - 28.dp.toPx() + (kotlin.math.sin(ang) * r2).toFloat()),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                            drawLine(
                                color = coral.copy(alpha = 0.65f),
                                start = Offset(cx + 58.dp.toPx() + (kotlin.math.cos(ang) * r1).toFloat(), cy - 26.dp.toPx() + (kotlin.math.sin(ang) * r1).toFloat()),
                                end = Offset(cx + 58.dp.toPx() + (kotlin.math.cos(ang) * r2).toFloat(), cy - 26.dp.toPx() + (kotlin.math.sin(ang) * r2).toFloat()),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                        // Center glowing music note
                        drawCircle(color = coral.copy(alpha = 0.14f), radius = 38.dp.toPx(), center = Offset(cx, cy + 4.dp.toPx()))
                        drawCircle(color = coral, radius = 12.dp.toPx(), center = Offset(cx - 10.dp.toPx(), cy + 20.dp.toPx()))
                        drawLine(color = coral, start = Offset(cx + 1.dp.toPx(), cy + 20.dp.toPx()), end = Offset(cx + 1.dp.toPx(), cy - 22.dp.toPx()), strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
                        val flag = Path().apply {
                            moveTo(cx + 1.dp.toPx(), cy - 22.dp.toPx())
                            cubicTo(cx + 22.dp.toPx(), cy - 16.dp.toPx(), cx + 22.dp.toPx(), cy + 2.dp.toPx(), cx + 12.dp.toPx(), cy + 8.dp.toPx())
                        }
                        drawPath(flag, color = gold, style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round))
                        // Bottom-left mini vinyl disc
                        drawCircle(color = charcoal, radius = 18.dp.toPx(), center = Offset(cx - 48.dp.toPx(), cy + 36.dp.toPx()))
                        drawCircle(color = coral, radius = 6.dp.toPx(), center = Offset(cx - 48.dp.toPx(), cy + 36.dp.toPx()))
                        drawCircle(color = Color.White, radius = 2.dp.toPx(), center = Offset(cx - 48.dp.toPx(), cy + 36.dp.toPx()))
                    }

                    Text(
                        text = "HAPPY NEW YEAR!",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = charcoal,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Let's kick off $year with great music!",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = charcoal,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Thank you for being with OPENTONE. Here's to a year full of rhythm, melodies, and pure sound!",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF6B6D80),
                        textAlign = TextAlign.Center,
                    )

                    Spacer(Modifier.height(16.dp))

                    // Real playlist card
                    Surface(
                        onClick = onStartCelebration,
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFFFF3F1),
                        border = BorderStroke(1.dp, coral.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth().bouncyPress(pressedScale = 0.97f),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Your New Year Sound awaits!",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = coral,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(shape = RoundedCornerShape(12.dp), color = charcoal, modifier = Modifier.size(44.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = coral, modifier = Modifier.size(22.dp))
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "New Year's Beats $year",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = charcoal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (playlistCount > 0) "$playlistCount tracks ready to play" else "Curated from your music",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF6B6D80),
                                        maxLines = 1,
                                    )
                                }
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = charcoal)
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Button(
                        onClick = onStartCelebration,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = coral, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 50.dp).bouncyPress(pressedScale = 0.96f),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Start the Celebration", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                    ) {
                        Text("Maybe Later • Explore App", color = Color(0xFF6B6D80), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
