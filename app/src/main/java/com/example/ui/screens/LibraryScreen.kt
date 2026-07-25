package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import com.example.ui.animation.musicSharedElement
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Playlist
import com.example.data.model.Song
import com.example.ui.components.GlassmorphicCard
import com.example.ui.state.LibraryFilter
import com.example.ui.state.LibrarySegment
import com.example.ui.state.MusicUiState
import com.example.ui.theme.*

import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

import androidx.compose.material.icons.filled.GraphicEq
import com.example.ui.components.CastRouteButton
import com.example.util.ShareUtils
import androidx.compose.ui.platform.LocalContext

@Composable
fun LibraryScreen(
    state: MusicUiState,
    onSongSelect: (Song, List<Song>) -> Unit,
    onSetFilter: (LibraryFilter) -> Unit,
    onSetSegment: (LibrarySegment) -> Unit,
    onScanLocal: () -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onDownloadSong: (Song) -> Unit = {},
    onRemoveDownload: (Song) -> Unit = {},
    onClearAllDownloads: () -> Unit = {},
    onOpenEqualizer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppleMusicDarkBg)
            .padding(horizontal = 16.dp)
            .testTag("library_screen")
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Title Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Library",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    color = AppleMusicTextPrimary
                )
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                CastRouteButton(tint = AppleMusicRed)

                // Equalizer Button
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onOpenEqualizer()
                    },
                    modifier = Modifier.testTag("library_equalizer_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = "Audio Equalizer",
                        tint = if (state.isEqualizerEnabled) AppleMusicRed else AppleMusicTextSecondary
                    )
                }

                // Scan Local Button
                IconButton(
                    onClick = onScanLocal,
                    modifier = Modifier.testTag("scan_local_button")
                ) {
                    if (state.isScanningLocal) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = AppleMusicRed,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Scan On-Device Music",
                            tint = AppleMusicRed
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Storage Toggle (All, On Device, Cloud, Downloaded)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.libraryFilter == LibraryFilter.ALL,
                onClick = { onSetFilter(LibraryFilter.ALL) },
                label = { Text("All") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AppleMusicRed,
                    selectedLabelColor = Color.White,
                    containerColor = AppleMusicCardBg,
                    labelColor = AppleMusicTextSecondary
                ),
                modifier = Modifier.testTag("filter_all")
            )

            FilterChip(
                selected = state.libraryFilter == LibraryFilter.LOCAL,
                onClick = { onSetFilter(LibraryFilter.LOCAL) },
                label = { Text("On Device (${state.localSongs.size})") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.SdCard,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AppleMusicRed,
                    selectedLabelColor = Color.White,
                    containerColor = AppleMusicCardBg,
                    labelColor = AppleMusicTextSecondary
                ),
                modifier = Modifier.testTag("filter_on_device")
            )

            FilterChip(
                selected = state.libraryFilter == LibraryFilter.CLOUD,
                onClick = { onSetFilter(LibraryFilter.CLOUD) },
                label = { Text("Cloud (${state.cloudSongs.size})") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.CloudDownload,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AppleMusicRed,
                    selectedLabelColor = Color.White,
                    containerColor = AppleMusicCardBg,
                    labelColor = AppleMusicTextSecondary
                ),
                modifier = Modifier.testTag("filter_cloud")
            )

            FilterChip(
                selected = state.libraryFilter == LibraryFilter.DOWNLOADED,
                onClick = { onSetFilter(LibraryFilter.DOWNLOADED) },
                label = { Text("Offline (${state.downloadedSongs.size})") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.DownloadDone,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AppleMusicRed,
                    selectedLabelColor = Color.White,
                    containerColor = AppleMusicCardBg,
                    labelColor = AppleMusicTextSecondary
                ),
                modifier = Modifier.testTag("filter_downloaded")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Offline Storage Info Banner if Offline tab or downloaded songs exist
        if (state.libraryFilter == LibraryFilter.DOWNLOADED || state.downloadedSongs.isNotEmpty()) {
            GlassmorphicCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                backgroundColor = AppleMusicRed.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Offline Music Storage",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                        val sizeMb = state.totalStorageUsedBytes / (1024f * 1024f)
                        Text(
                            text = "${state.downloadedSongs.size} tracks downloaded • ${String.format("%.1f", sizeMb)} MB used",
                            style = MaterialTheme.typography.bodySmall.copy(color = AppleMusicTextSecondary)
                        )
                    }

                    if (state.downloadedSongs.isNotEmpty()) {
                        TextButton(
                            onClick = onClearAllDownloads,
                            colors = ButtonDefaults.textButtonColors(contentColor = AppleMusicRed)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear All",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Segment Tabs (Songs, Albums, Artists, Playlists)
        val segments = LibrarySegment.values()
        ScrollableTabRow(
            selectedTabIndex = state.librarySegment.ordinal,
            containerColor = Color.Transparent,
            contentColor = AppleMusicRed,
            edgePadding = 0.dp,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[state.librarySegment.ordinal]),
                    color = AppleMusicRed,
                    height = 3.dp
                )
            }
        ) {
            segments.forEach { seg ->
                val isSelected = state.librarySegment == seg
                Tab(
                    selected = isSelected,
                    onClick = { onSetSegment(seg) },
                    text = {
                        Text(
                            text = seg.name.lowercase().replaceFirstChar { it.uppercase() },
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) AppleMusicRed else AppleMusicTextSecondary
                        )
                    },
                    modifier = Modifier.testTag("segment_${seg.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Active Segment Content
        val songsList = when (state.libraryFilter) {
            LibraryFilter.ALL -> state.allSongs
            LibraryFilter.LOCAL -> state.localSongs
            LibraryFilter.CLOUD -> state.cloudSongs
            LibraryFilter.DOWNLOADED -> state.downloadedSongs
        }

        when (state.librarySegment) {
            LibrarySegment.SONGS -> {
                if (songsList.isEmpty()) {
                    EmptyLibraryState(onScanLocal)
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(songsList, key = { it.id }) { song ->
                            val downloadProgress = state.downloadProgressMap[song.id]
                            SongRowItem(
                                song = song,
                                isPlaying = state.currentSong?.id == song.id && state.isPlaying,
                                downloadProgress = downloadProgress,
                                onClick = { onSongSelect(song, songsList) },
                                onDownload = { onDownloadSong(song) },
                                onRemoveDownload = { onRemoveDownload(song) }
                            )
                        }
                    }
                }
            }

            LibrarySegment.ALBUMS -> {
                val albumGroups = songsList.groupBy { it.album }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 120.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(albumGroups.keys.toList()) { albumName ->
                        val albumSongs = albumGroups[albumName] ?: emptyList()
                        val sampleSong = albumSongs.firstOrNull()
                        AlbumCardItem(
                            title = albumName,
                            artist = sampleSong?.artist ?: "Various Artists",
                            songCount = albumSongs.size,
                            artworkResId = sampleSong?.artworkResId,
                            artworkUri = sampleSong?.artworkUri,
                            onClick = {
                                sampleSong?.let { onSongSelect(it, albumSongs) }
                            }
                        )
                    }
                }
            }

            LibrarySegment.ARTISTS -> {
                val artistGroups = songsList.groupBy { it.artist }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(artistGroups.keys.toList()) { artistName ->
                        val artistSongs = artistGroups[artistName] ?: emptyList()
                        ArtistRowItem(
                            artistName = artistName,
                            songCount = artistSongs.size,
                            onClick = {
                                artistSongs.firstOrNull()?.let { onSongSelect(it, artistSongs) }
                            }
                        )
                    }
                }
            }

            LibrarySegment.PLAYLISTS -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Create Playlist Button
                    Button(
                        onClick = { showCreatePlaylistDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = AppleMusicRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .testTag("create_playlist_button")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Create New Playlist", color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.playlists) { playlist ->
                            PlaylistRowItem(
                                playlist = playlist,
                                onClick = { onSelectPlaylist(playlist) }
                            )
                        }
                    }
                }
            }

            LibrarySegment.FOLDERS -> {
                val folderGroups = songsList.groupBy { it.folderName }
                if (selectedFolder != null && folderGroups.containsKey(selectedFolder)) {
                    val folderSongs = folderGroups[selectedFolder] ?: emptyList()
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        selectedFolder = null
                                    }
                                    .padding(end = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to Folders",
                                    tint = AppleMusicRed,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Folders", color = AppleMusicRed, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    folderSongs.firstOrNull()?.let { onSongSelect(it, folderSongs) }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AppleMusicRed),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Play Folder")
                            }
                        }

                        Text(
                            text = selectedFolder!!,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            ),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 120.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(folderSongs, key = { it.id }) { song ->
                                val downloadProgress = state.downloadProgressMap[song.id]
                                SongRowItem(
                                    song = song,
                                    isPlaying = state.currentSong?.id == song.id && state.isPlaying,
                                    downloadProgress = downloadProgress,
                                    onClick = { onSongSelect(song, folderSongs) },
                                    onDownload = { onDownloadSong(song) },
                                    onRemoveDownload = { onRemoveDownload(song) }
                                )
                            }
                        }
                    }
                } else {
                    if (folderGroups.isEmpty()) {
                        EmptyLibraryState(onScanLocal)
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 120.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(folderGroups.keys.toList()) { folderName ->
                                val folderSongs = folderGroups[folderName] ?: emptyList()
                                FolderRowItem(
                                    folderName = folderName,
                                    songCount = folderSongs.size,
                                    onClick = { selectedFolder = folderName }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylistDialog = false },
            onCreate = { title, desc ->
                onCreatePlaylist(title, desc)
                showCreatePlaylistDialog = false
            }
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SongRowItem(
    song: Song,
    isPlaying: Boolean,
    downloadProgress: Float? = null,
    onClick: () -> Unit,
    onDownload: () -> Unit = {},
    onRemoveDownload: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    GlassmorphicCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .testTag("song_item_${song.id}"),
        backgroundColor = if (isPlaying) AppleMusicRed.copy(alpha = 0.2f) else AppleMusicCardBg
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val artworkModel = song.artworkResId ?: song.artworkUri ?: R.drawable.img_album_neon_vibes
            AsyncImage(
                model = artworkModel,
                contentDescription = song.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .musicSharedElement(key = "artwork_${song.id}")
                    .clip(RoundedCornerShape(8.dp))
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .musicSharedElement(key = "title_artist_${song.id}")
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = if (isPlaying) AppleMusicRed else Color.White
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${song.artist} • ${song.album}",
                    style = MaterialTheme.typography.bodySmall.copy(color = AppleMusicTextSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (song.isLocal) {
                Icon(
                    imageVector = Icons.Default.SdCard,
                    contentDescription = "On Device",
                    tint = AppleMusicTextSecondary,
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .size(16.dp)
                )
            } else if (song.isDownloaded) {
                IconButton(onClick = onRemoveDownload) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Downloaded - Tap to remove",
                        tint = AppleMusicRed,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else if (downloadProgress != null) {
                CircularProgressIndicator(
                    progress = { downloadProgress },
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .size(20.dp),
                    color = AppleMusicRed,
                    strokeWidth = 2.dp,
                    trackColor = Color.White.copy(alpha = 0.2f)
                )
            } else {
                IconButton(onClick = onDownload) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = "Download for Offline",
                        tint = AppleMusicTextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            val context = LocalContext.current
            IconButton(onClick = { ShareUtils.shareSong(context, song) }) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Share Track",
                    tint = AppleMusicTextSecondary
                )
            }
        }
    }
}

@Composable
fun AlbumCardItem(
    title: String,
    artist: String,
    songCount: Int,
    artworkResId: Int?,
    artworkUri: String?,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .background(AppleMusicCardBg)
            .padding(8.dp)
    ) {
        val artworkModel = artworkResId ?: artworkUri ?: R.drawable.img_album_neon_vibes
        AsyncImage(
            model = artworkModel,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(8.dp))
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Bold,
                color = Color.White
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = "$artist • $songCount songs",
            style = MaterialTheme.typography.bodySmall.copy(color = AppleMusicTextSecondary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ArtistRowItem(
    artistName: String,
    songCount: Int,
    onClick: () -> Unit
) {
    GlassmorphicCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(AppleMusicRed.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = Color.White
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = artistName,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
                Text(
                    text = "$songCount Songs",
                    style = MaterialTheme.typography.bodySmall.copy(color = AppleMusicTextSecondary)
                )
            }
        }
    }
}

@Composable
fun PlaylistRowItem(
    playlist: Playlist,
    onClick: () -> Unit
) {
    GlassmorphicCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val artworkModel = playlist.coverResId ?: playlist.coverUri ?: R.drawable.img_album_neon_vibes
            AsyncImage(
                model = artworkModel,
                contentDescription = playlist.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp))
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
                Text(
                    text = playlist.description.ifBlank { "${playlist.songIds.size} songs" },
                    style = MaterialTheme.typography.bodySmall.copy(color = AppleMusicTextSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun EmptyLibraryState(onScan: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = AppleMusicRed,
                modifier = Modifier.size(64.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "No Music Found",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Scan your device storage for audio files or check Cloud Storage.",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = AppleMusicTextSecondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onScan,
                colors = ButtonDefaults.buttonColors(containerColor = AppleMusicRed)
            ) {
                Text("Scan On-Device Music")
            }
        }
    }
}

@Composable
fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Playlist", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Playlist Title") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppleMusicRed,
                        unfocusedBorderColor = AppleMusicTextSecondary,
                        focusedLabelColor = AppleMusicRed,
                        unfocusedLabelColor = AppleMusicTextSecondary,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description (Optional)") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppleMusicRed,
                        unfocusedBorderColor = AppleMusicTextSecondary,
                        focusedLabelColor = AppleMusicRed,
                        unfocusedLabelColor = AppleMusicTextSecondary,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank()) onCreate(title, desc) },
                colors = ButtonDefaults.buttonColors(containerColor = AppleMusicRed)
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = AppleMusicTextSecondary)
            }
        },
        containerColor = AppleMusicCardBg
    )
}

@Composable
fun FolderRowItem(
    folderName: String,
    songCount: Int,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    GlassmorphicCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .testTag("folder_item_$folderName")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppleMusicRed.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = null,
                    tint = AppleMusicRed,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folderName,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$songCount ${if (songCount == 1) "track" else "tracks"}",
                    style = MaterialTheme.typography.bodySmall.copy(color = AppleMusicTextSecondary)
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                contentDescription = null,
                tint = AppleMusicTextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
