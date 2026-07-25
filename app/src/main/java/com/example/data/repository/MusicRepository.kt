package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.local.FavoriteSongEntity
import com.example.data.local.MusicDao
import com.example.data.local.PlaybackPositionEntity
import com.example.data.local.PlaylistEntity
import com.example.data.model.Playlist
import com.example.data.model.Song
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MusicRepository(
    private val context: Context,
    private val musicDao: MusicDao,
    private val mediaStoreScanner: MediaStoreScanner
) {
    val downloadRepository = DownloadRepository(context, musicDao)

    val downloadedEntities = downloadRepository.downloadedSongsFlow

    val cloudSongs: List<Song> = listOf(
        Song(
            id = "cloud_1",
            title = "Starry Horizon (Spatial Audio)",
            artist = "Lunar Echoes",
            album = "Neon Waves",
            durationMs = 372000,
            mediaUri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
            artworkResId = R.drawable.img_album_neon_vibes,
            isLocal = false,
            genre = "Electronic",
            folderName = "Synthwave & Electronic",
            lyrics = """
                [00:04] Floating through the endless space
                [00:12] Searching for a familiar place
                [00:20] Neon stars and synthwave glow
                [00:28] Rhythms soft and rhythms slow
                [00:36] Electric light in spatial sound
                [00:44] Gravity turns upside down
                [00:52] Lost inside this atmospheric beam
                [01:02] Living inside a digital dream
                [01:15] Synthesizer floating high
                [01:25] Painting colors in the night sky
            """.trimIndent()
        ),
        Song(
            id = "cloud_2",
            title = "Midnight Rain & City Lights",
            artist = "Chillhop Cafe",
            album = "Urban Nightscapes",
            durationMs = 423000,
            mediaUri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
            artworkResId = R.drawable.img_album_midnight_city,
            isLocal = false,
            genre = "Lo-Fi",
            folderName = "Lo-Fi Cafe",
            lyrics = """
                [00:05] Raindrops falling on the glass
                [00:14] Watching midnight shadows pass
                [00:22] A warm cup of coffee in my hand
                [00:30] Soft jazz chords across the land
                [00:40] City lights reflection bright
                [00:50] Everything feels calm tonight
                [00:60] Smooth basslines take control
                [01:10] Soothing comfort for the soul
            """.trimIndent()
        ),
        Song(
            id = "cloud_3",
            title = "Acoustic Sunset Breeze",
            artist = "Velvet Harmony",
            album = "Unplugged Sessions",
            durationMs = 344000,
            mediaUri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
            artworkResId = R.drawable.img_browse_hero,
            isLocal = false,
            genre = "Acoustic",
            folderName = "Acoustic & Unplugged",
            lyrics = """
                [00:06] Golden light across the shore
                [00:15] Who could ever ask for more
                [00:24] Guitars strumming soft and sweet
                [00:32] Waves softly washing at our feet
                [00:42] Sunset glowing crimson red
                [00:52] Peace inside my heart instead
            """.trimIndent()
        ),
        Song(
            id = "cloud_4",
            title = "Cybernetic Pulse (Lossless)",
            artist = "Synthwave Pulse",
            album = "Neon Waves",
            durationMs = 302000,
            mediaUri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3",
            artworkResId = R.drawable.img_album_neon_vibes,
            isLocal = false,
            genre = "Electronic",
            folderName = "Synthwave & Electronic",
            lyrics = "[00:05] Cybernetic signals streaming through\n[00:20] High bitrate audio made for you"
        ),
        Song(
            id = "cloud_5",
            title = "Lofi Espresso",
            artist = "Chillhop Cafe",
            album = "Urban Nightscapes",
            durationMs = 289000,
            mediaUri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-8.mp3",
            artworkResId = R.drawable.img_album_midnight_city,
            isLocal = false,
            genre = "Lo-Fi",
            folderName = "Lo-Fi Cafe"
        ),
        Song(
            id = "cloud_6",
            title = "Spatial Symphony No. 9",
            artist = "Spatial Orchestra",
            album = "Dolby Experience",
            durationMs = 410000,
            mediaUri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-9.mp3",
            artworkResId = R.drawable.img_browse_hero,
            isLocal = false,
            genre = "Classical"
        )
    )

    suspend fun getLocalSongs(): List<Song> {
        return mediaStoreScanner.scanLocalAudioFiles()
    }

    val favoriteSongIds: Flow<Set<String>> = musicDao.getAllFavoriteSongs().map { list ->
        list.map { it.id }.toSet()
    }

    suspend fun toggleFavorite(song: Song, isFav: Boolean) {
        if (isFav) {
            musicDao.deleteFavorite(song.id)
        } else {
            musicDao.insertFavorite(
                FavoriteSongEntity(
                    id = song.id,
                    title = song.title,
                    artist = song.artist,
                    album = song.album,
                    durationMs = song.durationMs,
                    mediaUri = song.mediaUri,
                    artworkUri = song.artworkUri,
                    artworkResId = song.artworkResId,
                    isLocal = song.isLocal,
                    lyrics = song.lyrics,
                    genre = song.genre
                )
            )
        }
    }

    val playlists: Flow<List<Playlist>> = musicDao.getAllPlaylists().map { entities ->
        if (entities.isEmpty()) {
            val defaultList = listOf(
                Playlist(
                    id = "pl_spatial",
                    title = "Spatial Audio Highlights",
                    description = "Immersive 3D audio experience with dynamic head tracking feel",
                    songIds = listOf("cloud_1", "cloud_4", "cloud_6"),
                    coverResId = R.drawable.img_browse_hero
                ),
                Playlist(
                    id = "pl_chill",
                    title = "Night Drive & Lofi",
                    description = "Smooth ambient tunes for late night focus and relaxed mood",
                    songIds = listOf("cloud_2", "cloud_5"),
                    coverResId = R.drawable.img_album_midnight_city
                )
            )
            defaultList
        } else {
            entities.map {
                Playlist(
                    id = it.id,
                    title = it.title,
                    description = it.description,
                    songIds = if (it.songIdsJson.isBlank()) emptyList() else it.songIdsJson.split(","),
                    coverUri = it.coverUri,
                    coverResId = it.coverResId
                )
            }
        }
    }

    suspend fun createPlaylist(title: String, description: String, songIds: List<String>) {
        val entity = PlaylistEntity(
            id = "pl_${System.currentTimeMillis()}",
            title = title,
            description = description,
            songIdsJson = songIds.joinToString(","),
            coverUri = null,
            coverResId = R.drawable.img_album_neon_vibes
        )
        musicDao.insertPlaylist(entity)
    }

    suspend fun deletePlaylist(id: String) {
        musicDao.deletePlaylist(id)
    }

    suspend fun downloadSong(song: Song, onProgress: (Float) -> Unit) {
        downloadRepository.downloadSong(song, onProgress)
    }

    suspend fun deleteDownload(songId: String) {
        downloadRepository.deleteDownload(songId)
    }

    suspend fun clearAllDownloads() {
        downloadRepository.clearAllDownloads()
    }

    suspend fun getPlaybackPosition(songId: String): Long? {
        return musicDao.getPlaybackPosition(songId)
    }

    suspend fun savePlaybackPosition(songId: String, positionMs: Long) {
        if (positionMs >= 0) {
            musicDao.savePlaybackPosition(
                PlaybackPositionEntity(
                    songId = songId,
                    positionMs = positionMs,
                    lastPlayedTimestamp = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun getLastPlayedPosition(): PlaybackPositionEntity? {
        return musicDao.getLastPlayedPosition()
    }
}
