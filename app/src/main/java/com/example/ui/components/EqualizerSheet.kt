package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerSheet(
    isEnabled: Boolean,
    bassLevel: Float,
    midLevel: Float,
    trebleLevel: Float,
    selectedPreset: String,
    onToggleEnable: (Boolean) -> Unit,
    onLevelsChange: (bass: Float, mid: Float, treble: Float) -> Unit,
    onSelectPreset: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val presets = listOf("Flat", "Bass Booster", "Vocal Booster", "Treble Booster", "Electronic", "Rock", "Acoustic")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = AppleMusicDarkSurface,
        scrimColor = Color.Black.copy(alpha = 0.6f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.3f))
            )
        },
        modifier = Modifier.testTag("equalizer_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(AppleMusicRed.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = AppleMusicRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Audio Equalizer",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                        Text(
                            text = "Media3 Hardware Audio Pipeline",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = AppleMusicTextSecondary
                            )
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleEnable(it)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = AppleMusicRed,
                            uncheckedThumbColor = Color.LightGray,
                            uncheckedTrackColor = AppleMusicCardBg
                        ),
                        modifier = Modifier.testTag("equalizer_toggle_switch")
                    )

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_equalizer")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = AppleMusicTextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Frequency Response Visualizer Canvas
            EqualizerVisualizerCanvas(
                isEnabled = isEnabled,
                bass = bassLevel,
                mid = midLevel,
                treble = trebleLevel
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Presets Horizontal Scroll
            Text(
                text = "PRESETS",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = AppleMusicTextSecondary,
                    letterSpacing = 1.2.sp
                ),
                modifier = Modifier.padding(bottom = 8.dp)
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(presets) { preset ->
                    val isSelected = selectedPreset == preset
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSelectPreset(preset)
                        },
                        label = {
                            Text(
                                text = preset,
                                color = if (isSelected) Color.White else AppleMusicTextSecondary,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = AppleMusicCardBg,
                            selectedContainerColor = AppleMusicRed
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = AppleMusicGlassBorder,
                            selectedBorderColor = AppleMusicRed
                        ),
                        shape = RoundedCornerShape(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Slider Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FREQUENCY CONTROLS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = AppleMusicTextSecondary,
                        letterSpacing = 1.2.sp
                    )
                )

                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSelectPreset("Flat")
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset",
                        tint = AppleMusicRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bass Slider
            EqualizerBandSlider(
                title = "Bass",
                freqLabel = "60Hz - 250Hz",
                value = bassLevel,
                enabled = isEnabled,
                onValueChange = { newBass ->
                    onLevelsChange(newBass, midLevel, trebleLevel)
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Mid Slider
            EqualizerBandSlider(
                title = "Mids",
                freqLabel = "500Hz - 3kHz",
                value = midLevel,
                enabled = isEnabled,
                onValueChange = { newMid ->
                    onLevelsChange(bassLevel, newMid, trebleLevel)
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Treble Slider
            EqualizerBandSlider(
                title = "Treble",
                freqLabel = "6kHz - 14kHz",
                value = trebleLevel,
                enabled = isEnabled,
                onValueChange = { newTreble ->
                    onLevelsChange(bassLevel, midLevel, newTreble)
                }
            )
        }
    }
}

@Composable
fun EqualizerBandSlider(
    title: String,
    freqLabel: String,
    value: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val formattedValue = when {
        value > 0f -> "+${(value * 10).roundToInt() / 10.0} dB"
        value < 0f -> "${(value * 10).roundToInt() / 10.0} dB"
        else -> "0.0 dB"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AppleMusicCardBg.copy(alpha = if (enabled) 1f else 0.4f))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (enabled) Color.White else AppleMusicTextSecondary
                    )
                )
                Text(
                    text = freqLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = AppleMusicTextSecondary.copy(alpha = 0.7f)
                    )
                )
            }

            Text(
                text = formattedValue,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) AppleMusicRed else AppleMusicTextSecondary
                )
            )
        }

        Slider(
            value = value,
            onValueChange = { newVal ->
                onValueChange(newVal)
            },
            onValueChangeFinished = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            valueRange = -10f..10f,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = AppleMusicRed,
                activeTrackColor = AppleMusicRed,
                inactiveTrackColor = Color.White.copy(alpha = 0.15f),
                disabledThumbColor = Color.Gray,
                disabledActiveTrackColor = Color.DarkGray
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun EqualizerVisualizerCanvas(
    isEnabled: Boolean,
    bass: Float,
    mid: Float,
    treble: Float
) {
    val textSecondary = AppleMusicTextSecondary
    val cardBg = AppleMusicCardBg
    val accentColor = AppleMusicRed
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .padding(12.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val centerY = height / 2f

            // Background Grid Lines
            val gridColor = Color.White.copy(alpha = 0.08f)
            drawLine(
                color = gridColor,
                start = Offset(0f, centerY),
                end = Offset(width, centerY),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = gridColor,
                start = Offset(width * 0.33f, 0f),
                end = Offset(width * 0.33f, height),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = gridColor,
                start = Offset(width * 0.66f, 0f),
                end = Offset(width * 0.66f, height),
                strokeWidth = 1.dp.toPx()
            )

            if (!isEnabled) {
                // Flat line
                drawLine(
                    color = textSecondary.copy(alpha = 0.4f),
                    start = Offset(0f, centerY),
                    end = Offset(width, centerY),
                    strokeWidth = 3.dp.toPx()
                )
                return@Canvas
            }

            // Calculate control points based on dB levels (-10dB to +10dB mapped to canvas height)
            val maxOffset = height * 0.4f
            val bassY = centerY - (bass / 10f) * maxOffset
            val midY = centerY - (mid / 10f) * maxOffset
            val trebleY = centerY - (treble / 10f) * maxOffset

            val p0 = Offset(0f, bassY)
            val p1 = Offset(width * 0.25f, bassY)
            val p2 = Offset(width * 0.5f, midY)
            val p3 = Offset(width * 0.75f, trebleY)
            val p4 = Offset(width, trebleY)

            val path = Path().apply {
                moveTo(p0.x, p0.y)
                cubicTo(width * 0.15f, bassY, width * 0.35f, midY, p2.x, p2.y)
                cubicTo(width * 0.65f, midY, width * 0.85f, trebleY, p4.x, p4.y)
            }

            val fillPath = Path().apply {
                addPath(path)
                lineTo(width, height)
                lineTo(0f, height)
                close()
            }

            // Fill gradient under response curve
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.35f),
                        accentColor.copy(alpha = 0.0f)
                    )
                )
            )

            // Response curve line
            drawPath(
                path = path,
                color = accentColor,
                style = Stroke(width = 3.dp.toPx())
            )

            // Control points indicator dots
            val dotRadius = 5.dp.toPx()
            drawCircle(color = Color.White, radius = dotRadius, center = Offset(width * 0.2f, bassY))
            drawCircle(color = Color.White, radius = dotRadius, center = Offset(width * 0.5f, midY))
            drawCircle(color = Color.White, radius = dotRadius, center = Offset(width * 0.8f, trebleY))
        }
    }
}
