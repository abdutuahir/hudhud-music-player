package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {
    @Query("SELECT * FROM favorite_songs ORDER BY addedTimestamp DESC")
    fun getAllFavoriteSongs(): Flow<List<FavoriteSongEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_songs WHERE id = :id)")
    fun isFavorite(id: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(song: FavoriteSongEntity)

    @Query("DELETE FROM favorite_songs WHERE id = :id")
    suspend fun deleteFavorite(id: String)

    @Query("SELECT * FROM playlists ORDER BY createdTimestamp DESC")
    fun getAllPlaylists(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: String)

    @Query("SELECT * FROM downloaded_songs")
    fun getAllDownloadedSongs(): Flow<List<DownloadedSongEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDownloadedSong(entity: DownloadedSongEntity)

    @Query("DELETE FROM downloaded_songs WHERE id = :id")
    suspend fun deleteDownloadedSong(id: String)

    @Query("DELETE FROM downloaded_songs")
    suspend fun deleteAllDownloadedSongs()

    @Query("SELECT positionMs FROM playback_positions WHERE songId = :songId")
    suspend fun getPlaybackPosition(songId: String): Long?

    @Query("SELECT * FROM playback_positions WHERE songId = :songId")
    suspend fun getPlaybackPositionEntity(songId: String): PlaybackPositionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePlaybackPosition(entity: PlaybackPositionEntity)

    @Query("SELECT * FROM playback_positions ORDER BY lastPlayedTimestamp DESC LIMIT 1")
    suspend fun getLastPlayedPosition(): PlaybackPositionEntity?
}
