package com.example.data.model

import androidx.annotation.DrawableRes

data class Playlist(
    val id: String,
    val title: String,
    val description: String = "",
    val songIds: List<String> = emptyList(),
    val coverUri: String? = null,
    @DrawableRes val coverResId: Int? = null,
    val songCount: Int = songIds.size
)
