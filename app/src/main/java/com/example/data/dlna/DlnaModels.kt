package com.example.data.dlna

import com.example.data.model.Song

data class DlnaMediaServer(
    val id: String,
    val friendlyName: String,
    val locationUrl: String,
    val controlUrl: String,
    val baseUrl: String,
    val iconUrl: String? = null,
    val manufacturer: String? = null,
    val modelName: String? = null
)

data class DlnaItem(
    val id: String,
    val parentId: String,
    val title: String,
    val isContainer: Boolean, // True if folder, false if song/track
    val artist: String = "Unknown Artist",
    val album: String = "Unknown Album",
    val durationMs: Long = 0L,
    val streamUrl: String? = null,
    val albumArtUrl: String? = null,
    val childCount: Int = 0
) {
    fun toSong(): Song? {
        val url = streamUrl
        if (isContainer || url.isNullOrEmpty()) return null
        return Song(
            id = "dlna_$id",
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            mediaUri = url,
            artworkUri = albumArtUrl,
            isFavorite = false,
            folderName = "DLNA Server"
        )
    }
}
