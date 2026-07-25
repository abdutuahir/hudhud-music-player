package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun SetupWizardScreen(
    currentThemeMode: String,
    currentAccentHex: String,
    onThemeModeChange: (String) -> Unit,
    onAccentChange: (String) -> Unit,
    onComplete: () -> Unit
) {
    var currentStep by remember { mutableStateOf(1) }
    val totalSteps = 3

    val gradientBg = Brush.verticalGradient(
        colors = if (currentThemeMode == "Light") {
            listOf(Color(0xFFFFFFFF), Color(0xFFF2F2F7))
        } else {
            listOf(Color(0xFF1C1C1E), Color(0xFF0D0D0E))
        }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header: Logo and Title
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 24.dp)
            ) {
                val parsedAccent = try {
                    Color(android.graphics.Color.parseColor(currentAccentHex))
                } catch (e: Exception) {
                    Color(0xFFFA233B)
                }

                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(parsedAccent.copy(alpha = 0.15f))
                        .border(2.dp, parsedAccent, RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = "Logo",
                        tint = parsedAccent,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Hudhud Music",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (currentThemeMode == "Light") Color(0xFF1C1C1E) else Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Your Premium Audio Companion",
                    fontSize = 14.sp,
                    color = if (currentThemeMode == "Light") Color(0xFF8E8E93) else Color(0x99FFFFFF),
                    textAlign = TextAlign.Center
                )
            }

            // Step Content Area with Transition Animation
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        if (targetState > initialState) {
                            slideInHorizontally { width -> width } + fadeIn() with
                                    slideOutHorizontally { width -> -width } + fadeOut()
                        } else {
                            slideInHorizontally { width -> -width } + fadeIn() with
                                    slideOutHorizontally { width -> width } + fadeOut()
                        }.using(SizeTransform(clip = false))
                    }
                ) { step ->
                    when (step) {
                        1 -> WelcomeStep(currentThemeMode)
                        2 -> DesignStep(
                            currentThemeMode = currentThemeMode,
                            currentAccentHex = currentAccentHex,
                            onThemeModeChange = onThemeModeChange,
                            onAccentChange = onAccentChange
                        )
                        3 -> PermissionStep(currentThemeMode, currentAccentHex, onComplete)
                    }
                }
            }

            // Navigation Footer: Step dots and Next/Back buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Back Button or Spacer
                if (currentStep > 1) {
                    TextButton(
                        onClick = { currentStep-- },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = if (currentThemeMode == "Light") Color(0xFF1C1C1E) else Color.White
                        )
                    ) {
                        Text("Back", fontSize = 16.sp)
                    }
                } else {
                    Spacer(modifier = Modifier.width(60.dp))
                }

                // Page Indicator Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val parsedAccent = try {
                        Color(android.graphics.Color.parseColor(currentAccentHex))
                    } catch (e: Exception) {
                        Color(0xFFFA233B)
                    }

                    for (i in 1..totalSteps) {
                        val isSelected = i == currentStep
                        val dotWidth by animateFloatAsState(targetValue = if (isSelected) 20f else 8f)
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(dotWidth.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) parsedAccent else if (currentThemeMode == "Light") Color(0xFFD1D1D6) else Color(0x33FFFFFF)
                                )
                        )
                    }
                }

                // Next Button
                if (currentStep < totalSteps) {
                    val parsedAccent = try {
                        Color(android.graphics.Color.parseColor(currentAccentHex))
                    } catch (e: Exception) {
                        Color(0xFFFA233B)
                    }

                    Button(
                        onClick = { currentStep++ },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = parsedAccent,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Next", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(60.dp))
                }
            }
        }
    }
}

@Composable
fun WelcomeStep(themeMode: String) {
    val isLight = themeMode == "Light"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.MusicNote,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = if (isLight) Color(0xFF1C1C1E) else Color.White
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Welcome aboard!",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = if (isLight) Color(0xFF1C1C1E) else Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Hudhud is a powerful and elegant audio player designed with dual playback architectures, modern Material 3 styling, and high-fidelity customization.",
            fontSize = 15.sp,
            color = if (isLight) Color(0xFF8E8E93) else Color(0xB3FFFFFF),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp),
            lineHeight = 22.sp
        )
    }
}

@Composable
fun DesignStep(
    currentThemeMode: String,
    currentAccentHex: String,
    onThemeModeChange: (String) -> Unit,
    onAccentChange: (String) -> Unit
) {
    val isLight = currentThemeMode == "Light"
    val textColor = if (isLight) Color(0xFF1C1C1E) else Color.White

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Choose Your Vibe",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Theme Options Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val themes = listOf("Dark", "Light", "System")
            themes.forEach { theme ->
                val isSelected = currentThemeMode == theme
                val selectedBg = try {
                    Color(android.graphics.Color.parseColor(currentAccentHex))
                } catch (e: Exception) {
                    Color(0xFFFA233B)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isSelected) selectedBg.copy(alpha = 0.15f) else if (isLight) Color(
                                0xFFE5E5EA
                            ) else Color(0xFF2C2C2E)
                        )
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) selectedBg else if (isLight) Color(0xFFD1D1D6) else Color(
                                0x1AFFFFFF
                            ),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { onThemeModeChange(theme) }
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Brush,
                            contentDescription = null,
                            tint = if (isSelected) selectedBg else if (isLight) Color(0xFF8E8E93) else Color(
                                0x99FFFFFF
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = theme,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isSelected) selectedBg else textColor
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "Select Accent Color",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Visual Color Swatches
        val accentColors = listOf(
            "#FA2D48" to "Apple Red",
            "#00F2FE" to "Electric Cyan",
            "#9B51E0" to "Neon Purple",
            "#2ECC71" to "Emerald Green",
            "#FFB300" to "Sunset Gold",
            "#8B5CF6" to "Deep Violet",
            "#0EA5E9" to "Ocean Blue",
            "#F97316" to "Sunset Orange",
            "#FF2D55" to "Hot Pink",
            "#84CC16" to "Lime Green"
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = PaddingValues(horizontal = 8.dp)
        ) {
            items(accentColors) { (hex, name) ->
                val color = Color(android.graphics.Color.parseColor(hex))
                val isSelected = currentAccentHex.equals(hex, ignoreCase = true)

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (isSelected) 3.dp else 0.dp,
                            color = if (isLight) Color(0xFF1C1C1E) else Color.White,
                            shape = CircleShape
                        )
                        .clickable { onAccentChange(hex) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = if (hex == "#FFB300") Color.Black else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PermissionStep(themeMode: String, accentHex: String, onComplete: () -> Unit) {
    val isLight = themeMode == "Light"
    val textColor = if (isLight) Color(0xFF1C1C1E) else Color.White
    val context = LocalContext.current

    val permissionsToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.POST_NOTIFICATIONS
        )
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { resultMap ->
        // Finish setup regardless of results so the app remains perfectly usable
        onComplete()
    }

    val parsedAccent = try {
        Color(android.graphics.Color.parseColor(accentHex))
    } catch (e: Exception) {
        Color(0xFFFA233B)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Storage,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = parsedAccent
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Required Permissions",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Hudhud needs a couple of system permissions to provide a complete premium listening experience:",
            fontSize = 14.sp,
            color = if (isLight) Color(0xFF8E8E93) else Color(0xB3FFFFFF),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
            lineHeight = 20.sp
        )
        
        Spacer(modifier = Modifier.height(24.dp))

        // Card displaying permission descriptions
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (isLight) Color(0xFFE5E5EA).copy(alpha = 0.5f) else Color(0xFF2C2C2E).copy(alpha = 0.5f))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Permission 1: Storage / Media
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(parsedAccent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = parsedAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Music Library Access",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Text(
                        text = "Used to scan, build, and organize your local offline audio library directly on your device.",
                        fontSize = 12.sp,
                        color = if (isLight) Color(0xFF8E8E93) else Color(0x99FFFFFF),
                        lineHeight = 16.sp
                    )
                }
            }

            // Permission 2: Notifications (API 33+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(parsedAccent.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette, // Notification icon placeholder
                            contentDescription = null,
                            tint = parsedAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Playback Notifications",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                        Text(
                            text = "Used to display rich lockscreen controls and system tray notification controls for media playback.",
                            fontSize = 12.sp,
                            color = if (isLight) Color(0xFF8E8E93) else Color(0x99FFFFFF),
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = {
                val allGranted = permissionsToRequest.all {
                    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                }
                if (allGranted) {
                    onComplete()
                } else {
                    launcher.launch(permissionsToRequest)
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = parsedAccent,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(
                text = "Grant & Finish Setup",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
