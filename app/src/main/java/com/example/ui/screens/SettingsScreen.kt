package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioCacheManager
import com.example.ui.components.GlassmorphicCard
import com.example.ui.theme.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    crossfadeSeconds: Float,
    isVolumeNormalized: Boolean,
    streamQuality: String,
    autoPlayHeadphones: Boolean,
    gaplessPlayback: Boolean,
    themeMode: String,
    primaryAccentHex: String,
    startScreen: String,
    isCastAutoDiscover: Boolean,
    isDlnaAutoSearch: Boolean,
    smartShuffleEnabled: Boolean,
    autoResumeOnStartup: Boolean,
    onCrossfadeChange: (Float) -> Unit,
    onVolumeNormalizationChange: (Boolean) -> Unit,
    onStreamQualityChange: (String) -> Unit,
    onAutoPlayHeadphonesChange: (Boolean) -> Unit,
    onGaplessChange: (Boolean) -> Unit,
    onThemeModeChange: (String) -> Unit,
    onPrimaryAccentChange: (String) -> Unit,
    onStartScreenChange: (String) -> Unit,
    onCastAutoDiscoverChange: (Boolean) -> Unit,
    onDlnaAutoSearchChange: (Boolean) -> Unit,
    onSmartShuffleChange: (Boolean) -> Unit,
    onAutoResumeOnStartupChange: (Boolean) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenDlnaBrowser: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var cacheSizeBytes by remember { mutableLongStateOf(AudioCacheManager.getCacheSizeBytes(context)) }

    val accentColors = listOf(
        Pair("Apple Red", "#FA2D48"),
        Pair("Electric Cyan", "#00F2FE"),
        Pair("Neon Purple", "#9B51E0"),
        Pair("Emerald Green", "#2ECC71"),
        Pair("Sunset Gold", "#FFB300"),
        Pair("Deep Violet", "#8B5CF6"),
        Pair("Ocean Blue", "#0EA5E9"),
        Pair("Sunset Orange", "#F97316"),
        Pair("Hot Pink", "#FF2D55"),
        Pair("Lime Green", "#84CC16")
    )

    val qualities = listOf("Low (96kbps)", "Medium (160kbps)", "High (320kbps)", "Lossless (FLAC)")
    val startScreens = listOf("Library", "Browse", "Search")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings & Preferences",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = AppleMusicTextPrimary
                        )
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = AppleMusicTextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppleMusicDarkBg)
            )
        },
        containerColor = AppleMusicDarkBg,
        modifier = modifier.testTag("settings_screen")
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Audio Settings
            item {
                SettingsSectionHeader(title = "AUDIO SETTINGS", icon = Icons.Default.Tune)
                GlassmorphicCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = AppleMusicCardBg
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        // Equalizer Shortcut
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onOpenEqualizer()
                                }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.GraphicEq, contentDescription = null, tint = AppleMusicRed)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("Audio Equalizer", color = AppleMusicTextPrimary, fontWeight = FontWeight.SemiBold)
                            }
                            Text("Configure", color = AppleMusicRed, fontSize = 13.sp)
                        }

                        HorizontalDivider(color = AppleMusicTextPrimary.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp))

                        // Crossfade Duration Slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Crossfade Duration", color = AppleMusicTextPrimary, fontSize = 14.sp)
                                Text("${crossfadeSeconds.roundToInt()}s", color = AppleMusicRed, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Slider(
                                value = crossfadeSeconds,
                                onValueChange = onCrossfadeChange,
                                valueRange = 0f..12f,
                                steps = 11,
                                colors = SliderDefaults.colors(
                                    thumbColor = AppleMusicRed,
                                    activeTrackColor = AppleMusicRed
                                )
                            )
                        }

                        HorizontalDivider(color = AppleMusicTextPrimary.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp))

                        // Volume Normalization Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Volume Normalization", color = AppleMusicTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("Maintain consistent loudness across tracks", color = AppleMusicTextSecondary, fontSize = 12.sp)
                            }
                            Switch(
                                checked = isVolumeNormalized,
                                onCheckedChange = onVolumeNormalizationChange,
                                colors = SwitchDefaults.colors(checkedTrackColor = AppleMusicRed)
                            )
                        }
                    }
                }
            }

            // Section 2: Playback & Streaming
            item {
                SettingsSectionHeader(title = "PLAYBACK & STREAMING", icon = Icons.Default.Headphones)
                GlassmorphicCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = AppleMusicCardBg
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Streaming Quality", color = AppleMusicTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(qualities) { q ->
                                val isSelected = streamQuality == q
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onStreamQualityChange(q) },
                                    label = { Text(q, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AppleMusicRed,
                                        containerColor = AppleMusicTextPrimary.copy(alpha = 0.05f)
                                    )
                                )
                            }
                        }

                        HorizontalDivider(color = AppleMusicTextPrimary.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Auto-Play on Headphones Connected", color = AppleMusicTextPrimary, fontSize = 14.sp)
                            Switch(
                                checked = autoPlayHeadphones,
                                onCheckedChange = onAutoPlayHeadphonesChange,
                                colors = SwitchDefaults.colors(checkedTrackColor = AppleMusicRed)
                            )
                        }

                        HorizontalDivider(color = AppleMusicTextPrimary.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Gapless Playback", color = AppleMusicTextPrimary, fontSize = 14.sp)
                            Switch(
                                checked = gaplessPlayback,
                                onCheckedChange = onGaplessChange,
                                colors = SwitchDefaults.colors(checkedTrackColor = AppleMusicRed)
                            )
                        }

                        HorizontalDivider(color = AppleMusicTextPrimary.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Smart Shuffle Mode", color = AppleMusicTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("Algorithmically prioritizes less-played tracks over recently skipped ones", color = AppleMusicTextSecondary, fontSize = 12.sp)
                            }
                            Switch(
                                checked = smartShuffleEnabled,
                                onCheckedChange = onSmartShuffleChange,
                                colors = SwitchDefaults.colors(checkedTrackColor = AppleMusicRed)
                            )
                        }

                        HorizontalDivider(color = AppleMusicTextPrimary.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Resume Playback on Startup", color = AppleMusicTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("Automatically resume playback of your last played track on app startup", color = AppleMusicTextSecondary, fontSize = 12.sp)
                            }
                            Switch(
                                checked = autoResumeOnStartup,
                                onCheckedChange = onAutoResumeOnStartupChange,
                                colors = SwitchDefaults.colors(checkedTrackColor = AppleMusicRed)
                            )
                        }
                    }
                }
            }

            // Section 3: Storage & Cache
            item {
                SettingsSectionHeader(title = "STORAGE & CACHE", icon = Icons.Default.Storage)
                GlassmorphicCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = AppleMusicCardBg
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Audio Stream Cache", color = AppleMusicTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                val formattedMb = String.format("%.1f MB / 250 MB", cacheSizeBytes / (1024f * 1024f))
                                Text(formattedMb, color = AppleMusicTextSecondary, fontSize = 12.sp)
                            }

                            Button(
                                onClick = {
                                    val success = AudioCacheManager.clearCache(context)
                                    if (success) {
                                        cacheSizeBytes = AudioCacheManager.getCacheSizeBytes(context)
                                        Toast.makeText(context, "Audio cache cleared successfully", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AppleMusicRed.copy(alpha = 0.2f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(imageVector = Icons.Default.CleaningServices, contentDescription = null, tint = AppleMusicRed, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Clear Cache", color = AppleMusicRed, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Section 4: Appearance & Personalization
            item {
                SettingsSectionHeader(title = "APPEARANCE & PERSONALIZATION", icon = Icons.Default.Palette)
                GlassmorphicCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = AppleMusicCardBg
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Primary Accent Color", color = AppleMusicTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(accentColors) { (name, hex) ->
                                val parsedColor = try { Color(android.graphics.Color.parseColor(hex)) } catch (e: Exception) { AppleMusicRed }
                                val isSelected = primaryAccentHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(parsedColor)
                                        .border(
                                            width = if (isSelected) 3.dp else 0.dp,
                                            color = if (isSelected) AppleMusicTextPrimary else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { onPrimaryAccentChange(hex) }
                                )
                            }
                        }

                        HorizontalDivider(color = AppleMusicTextPrimary.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 12.dp))

                        Text("Theme Mode", color = AppleMusicTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(8.dp))
                        val themes = listOf("Dark", "Light", "System")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(themes) { theme ->
                                val isSelected = themeMode == theme
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onThemeModeChange(theme) },
                                    label = { Text(theme, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AppleMusicRed,
                                        containerColor = AppleMusicTextPrimary.copy(alpha = 0.05f)
                                    )
                                )
                            }
                        }

                        HorizontalDivider(color = AppleMusicTextPrimary.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 12.dp))

                        Text("Start Screen", color = AppleMusicTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(startScreens) { screen ->
                                val isSelected = startScreen == screen
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onStartScreenChange(screen) },
                                    label = { Text(screen, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AppleMusicRed,
                                        containerColor = AppleMusicTextPrimary.copy(alpha = 0.05f)
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Section 5: Network & Sharing
            item {
                SettingsSectionHeader(title = "NETWORK & SHARING (DLNA / CAST)", icon = Icons.Default.Router)
                GlassmorphicCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = AppleMusicCardBg
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenDlnaBrowser() },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("UPnP / DLNA Media Server Browser", color = AppleMusicTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("Scan & stream from local Wi-Fi media servers", color = AppleMusicTextSecondary, fontSize = 12.sp)
                            }
                            Text("Open", color = AppleMusicRed, fontSize = 13.sp)
                        }

                        HorizontalDivider(color = AppleMusicTextPrimary.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Auto-Discover Cast Devices", color = AppleMusicTextPrimary, fontSize = 14.sp)
                            Switch(
                                checked = isCastAutoDiscover,
                                onCheckedChange = onCastAutoDiscoverChange,
                                colors = SwitchDefaults.colors(checkedTrackColor = AppleMusicRed)
                            )
                        }
                    }
                }
            }

            // Section 6: System Integration
            item {
                SettingsSectionHeader(title = "SYSTEM INTEGRATION", icon = Icons.Default.Tune)
                GlassmorphicCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = AppleMusicCardBg
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Default Music Player", color = AppleMusicTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("Set Hudhud Music Player as your default Android audio player", color = AppleMusicTextSecondary, fontSize = 12.sp)
                            }
                            Button(
                                onClick = {
                                    try {
                                        val intent = android.content.Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        try {
                                            val intent = android.content.Intent(android.provider.Settings.ACTION_SETTINGS)
                                            context.startActivity(intent)
                                        } catch (ex: Exception) {
                                            Toast.makeText(context, "Could not open settings", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AppleMusicRed),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Configure", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun SettingsSectionHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 6.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = AppleMusicRed, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                color = AppleMusicTextSecondary,
                letterSpacing = 1.2.sp
            )
        )
    }
}
