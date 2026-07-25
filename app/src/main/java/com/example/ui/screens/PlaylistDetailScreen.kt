package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Playlist
import com.example.data.model.Song
import com.example.ui.state.MusicUiState
import com.example.ui.theme.*

@Composable
fun PlaylistDetailScreen(
    playlist: Playlist,
    state: MusicUiState,
    onBack: () -> Unit,
    onSongSelect: (Song, List<Song>) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val playlistSongs = state.allSongs.filter { playlist.songIds.contains(it.id) }.ifEmpty { state.allSongs }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppleMusicDarkBg)
            .padding(horizontal = 16.dp)
            .testTag("playlist_detail_screen")
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

            IconButton(
                onClick = {
                    onDeletePlaylist(playlist.id)
                    onBack()
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Playlist",
                    tint = AppleMusicRed
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Playlist Header Art & Meta
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val artworkModel = playlist.coverResId ?: playlist.coverUri ?: R.drawable.img_album_neon_vibes
            AsyncImage(
                model = artworkModel,
                contentDescription = playlist.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(160.dp)
                    .clip(RoundedCornerShape(16.dp))
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = playlist.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = AppleMusicTextPrimary
                )
            )

            Text(
                text = playlist.description.ifBlank { "Updated recently • ${playlistSongs.size} Songs" },
                style = MaterialTheme.typography.bodyMedium.copy(color = AppleMusicTextSecondary)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons (Play & Shuffle)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        playlistSongs.firstOrNull()?.let { onSongSelect(it, playlistSongs) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppleMusicRed),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Play", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        val shuffled = playlistSongs.shuffled()
                        shuffled.firstOrNull()?.let { onSongSelect(it, shuffled) }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(imageVector = Icons.Default.Shuffle, contentDescription = null, tint = AppleMusicRed)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Shuffle", color = AppleMusicRed, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Playlist Songs List
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(playlistSongs) { song ->
                SongRowItem(
                    song = song,
                    isPlaying = state.currentSong?.id == song.id && state.isPlaying,
                    onClick = { onSongSelect(song, playlistSongs) }
                )
            }
        }
    }
}
