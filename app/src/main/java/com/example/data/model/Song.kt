package com.example.data.model

import androidx.annotation.DrawableRes

data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val mediaUri: String,
    val artworkUri: String? = null,
    @DrawableRes val artworkResId: Int? = null,
    val isLocal: Boolean = false,
    val lyrics: String? = null,
    val isFavorite: Boolean = false,
    val genre: String = "Pop",
    val trackNumber: Int = 1,
    val isDownloaded: Boolean = false,
    val localFilePath: String? = null,
    val folderName: String = "Main Library",
    val folderPath: String? = null
)
