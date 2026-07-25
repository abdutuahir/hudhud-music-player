package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_songs")
data class FavoriteSongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val mediaUri: String,
    val artworkUri: String?,
    val artworkResId: Int?,
    val isLocal: Boolean,
    val lyrics: String?,
    val genre: String,
    val addedTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val songIdsJson: String, // Comma separated IDs
    val coverUri: String?,
    val coverResId: Int?,
    val createdTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "downloaded_songs")
data class DownloadedSongEntity(
    @PrimaryKey val id: String,
    val localFilePath: String,
    val fileSizeBytes: Long,
    val downloadedTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "playback_positions")
data class PlaybackPositionEntity(
    @PrimaryKey val songId: String,
    val positionMs: Long,
    val lastPlayedTimestamp: Long = System.currentTimeMillis()
)
