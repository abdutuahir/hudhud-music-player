package com.example.util

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PaletteColors(
    val dominant: Color = Color(0xFF1C1C1E),
    val vibrant: Color = Color(0xFFFA233B),
    val darkMuted: Color = Color(0xFF0D0D0E),
    val lightMuted: Color = Color(0xFF3A3A3C)
)

object PaletteUtils {

    suspend fun extractColors(context: Context, song: Song?): PaletteColors = withContext(Dispatchers.IO) {
        if (song == null) return@withContext PaletteColors()

        try {
            val loader = ImageLoader(context)
            val data = song.artworkResId ?: song.artworkUri ?: return@withContext PaletteColors()
            
            val request = ImageRequest.Builder(context)
                .data(data)
                .allowHardware(false) // Required for Palette
                .build()

            val result = loader.execute(request)
            if (result is SuccessResult) {
                val bitmap = (result.drawable as? BitmapDrawable)?.bitmap
                if (bitmap != null && !bitmap.isRecycled) {
                    val palette = Palette.from(bitmap).generate()
                    val dominant = palette.getDominantColor(0xFF1C1C1E.toInt())
                    val vibrant = palette.getVibrantColor(0xFFFA233B.toInt())
                    val darkMuted = palette.getDarkMutedColor(0xFF0D0D0E.toInt())
                    val lightMuted = palette.getLightMutedColor(0xFF3A3A3C.toInt())

                    return@withContext PaletteColors(
                        dominant = Color(dominant),
                        vibrant = Color(vibrant),
                        darkMuted = Color(darkMuted),
                        lightMuted = Color(lightMuted)
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        PaletteColors()
    }
}
