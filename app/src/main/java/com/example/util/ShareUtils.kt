package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.Song
import java.io.File

object ShareUtils {

    fun shareSong(context: Context, song: Song) {
        try {
            val audioUri = parseOrGetUri(context, song)
            if (audioUri == null) {
                Toast.makeText(context, "Cannot share track: Invalid file or stream link", Toast.LENGTH_SHORT).show()
                return
            }

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "audio/*"
                putExtra(Intent.EXTRA_STREAM, audioUri)
                putExtra(Intent.EXTRA_SUBJECT, "${song.title} - ${song.artist}")
                putExtra(Intent.EXTRA_TEXT, "Listening to \"${song.title}\" by ${song.artist}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "Share Track via")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error sharing track: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareSongs(context: Context, songs: List<Song>, title: String = "Playlist Tracks") {
        try {
            if (songs.isEmpty()) {
                Toast.makeText(context, "No tracks selected to share", Toast.LENGTH_SHORT).show()
                return
            }

            val uris = ArrayList<Uri>()
            songs.forEach { song ->
                parseOrGetUri(context, song)?.let { uris.add(it) }
            }

            if (uris.isEmpty()) {
                Toast.makeText(context, "No shareable audio files found", Toast.LENGTH_SHORT).show()
                return
            }

            val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "audio/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, "Sharing ${uris.size} tracks from Aura Music")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "Share $title via")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error sharing tracks: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun parseOrGetUri(context: Context, song: Song): Uri? {
        val path = song.mediaUri
        return when {
            path.startsWith("content://") -> Uri.parse(path)
            path.startsWith("file://") -> {
                val file = File(Uri.parse(path).path ?: path)
                if (file.exists()) {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                } else null
            }
            path.startsWith("/") -> {
                val file = File(path)
                if (file.exists()) {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                } else null
            }
            path.startsWith("http://") || path.startsWith("https://") -> Uri.parse(path)
            else -> null
        }
    }
}
