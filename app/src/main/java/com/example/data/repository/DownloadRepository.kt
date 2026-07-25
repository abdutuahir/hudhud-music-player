package com.example.data.repository

import android.content.Context
import com.example.data.local.DownloadedSongEntity
import com.example.data.local.MusicDao
import com.example.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

class DownloadRepository(
    private val context: Context,
    private val musicDao: MusicDao
) {
    val downloadedSongsFlow: Flow<List<DownloadedSongEntity>> = musicDao.getAllDownloadedSongs()

    private val downloadsDir: File
        get() {
            val dir = File(context.getExternalFilesDir(null), "offline_music")
            if (!dir.exists()) {
                dir.mkdirs()
            }
            return dir
        }

    suspend fun downloadSong(
        song: Song,
        onProgress: (Float) -> Unit
    ): DownloadedSongEntity? = withContext(Dispatchers.IO) {
        val fileName = "song_${song.id.replace(Regex("[^a-zA-Z0-9_]"), "_")}.mp3"
        val outputFile = File(downloadsDir, fileName)

        try {
            val url = URL(song.mediaUri)
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.requestMethod = "GET"
            connection.connect()

            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext null
            }

            val fileLength = connection.contentLengthLong
            val inputStream = connection.inputStream
            val outputStream = FileOutputStream(outputFile)

            val buffer = ByteArray(8192)
            var totalBytesRead = 0L
            var bytesRead: Int

            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                outputStream.write(buffer, 0, bytesRead)
                totalBytesRead += bytesRead
                if (fileLength > 0) {
                    val progress = (totalBytesRead.toFloat() / fileLength.toFloat()).coerceIn(0f, 1f)
                    onProgress(progress)
                }
            }

            outputStream.flush()
            outputStream.close()
            inputStream.close()
            connection.disconnect()

            val entity = DownloadedSongEntity(
                id = song.id,
                localFilePath = outputFile.absolutePath,
                fileSizeBytes = outputFile.length(),
                downloadedTimestamp = System.currentTimeMillis()
            )

            musicDao.insertDownloadedSong(entity)
            entity
        } catch (e: Exception) {
            e.printStackTrace()
            if (outputFile.exists()) {
                outputFile.delete()
            }
            null
        }
    }

    suspend fun deleteDownload(songId: String) = withContext(Dispatchers.IO) {
        try {
            val fileName = "song_${songId.replace(Regex("[^a-zA-Z0-9_]"), "_")}.mp3"
            val file = File(downloadsDir, fileName)
            if (file.exists()) {
                file.delete()
            }
            musicDao.deleteDownloadedSong(songId)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun clearAllDownloads() = withContext(Dispatchers.IO) {
        try {
            if (downloadsDir.exists()) {
                downloadsDir.listFiles()?.forEach { it.delete() }
            }
            musicDao.deleteAllDownloadedSongs()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
