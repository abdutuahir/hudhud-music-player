package com.example.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.action.actionSendBroadcast
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.*
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.R

class MusicGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            GlanceContent(context)
        }
    }

    @Composable
    private fun GlanceContent(context: Context) {
        val prefs = currentState<Preferences>()
        val title = prefs[stringPreferencesKey("title")] ?: "Not Playing"
        val artist = prefs[stringPreferencesKey("artist")] ?: ""
        val isPlaying = prefs[booleanPreferencesKey("isPlaying")] ?: false
        val artworkUri = prefs[stringPreferencesKey("artworkUri")] ?: ""
        val artworkResId = prefs[intPreferencesKey("artworkResId")] ?: 0

        val bitmap = if (artworkUri.isNotEmpty()) {
            loadArtworkBitmap(context, artworkUri)
        } else {
            null
        }

        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(Color(0xFF1C1C1E)))
                .padding(12.dp)
                .clickable(actionStartActivity(Intent(context, MainActivity::class.java))),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.Start
        ) {
            // Artwork Image with fallback
            val artworkProvider = when {
                bitmap != null -> ImageProvider(bitmap)
                artworkResId != 0 -> ImageProvider(artworkResId)
                else -> ImageProvider(R.drawable.hudhud_music_logo_1784935783629)
            }

            Box(
                modifier = GlanceModifier
                    .size(56.dp)
            ) {
                Image(
                    provider = artworkProvider,
                    contentDescription = "Artwork",
                    modifier = GlanceModifier.fillMaxSize()
                )
            }

            Spacer(modifier = GlanceModifier.width(12.dp))

            // Text Info (Title & Artist)
            Column(
                modifier = GlanceModifier.defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    ),
                    maxLines = 1
                )
                if (artist.isNotEmpty()) {
                    Text(
                        text = artist,
                        style = TextStyle(
                            color = ColorProvider(Color(0x99FFFFFF)),
                            fontSize = 13.sp
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = GlanceModifier.width(8.dp))

            // Playback controls Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.End
            ) {
                // Prev button
                Image(
                    provider = ImageProvider(android.R.drawable.ic_media_previous),
                    contentDescription = "Previous",
                    modifier = GlanceModifier
                        .size(36.dp)
                        .clickable(actionSendBroadcast(Intent("com.example.action.PREVIOUS").apply {
                            setPackage(context.packageName)
                        }))
                )

                Spacer(modifier = GlanceModifier.width(8.dp))

                // Play/Pause button
                val playPauseIcon = if (isPlaying) {
                    android.R.drawable.ic_media_pause
                } else {
                    android.R.drawable.ic_media_play
                }
                Image(
                    provider = ImageProvider(playPauseIcon),
                    contentDescription = "Play/Pause",
                    modifier = GlanceModifier
                        .size(44.dp)
                        .clickable(actionSendBroadcast(Intent("com.example.action.PLAY_PAUSE").apply {
                            setPackage(context.packageName)
                        }))
                )

                Spacer(modifier = GlanceModifier.width(8.dp))

                // Next button
                Image(
                    provider = ImageProvider(android.R.drawable.ic_media_next),
                    contentDescription = "Next",
                    modifier = GlanceModifier
                        .size(36.dp)
                        .clickable(actionSendBroadcast(Intent("com.example.action.NEXT").apply {
                            setPackage(context.packageName)
                        }))
                )
            }
        }
    }

    private fun loadArtworkBitmap(context: Context, uriString: String): Bitmap? {
        return try {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "content" || uri.scheme == "android.resource" || uri.scheme == "file") {
                context.contentResolver.openInputStream(uri).use { inputStream ->
                    BitmapFactory.decodeStream(inputStream)
                }
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }
}
