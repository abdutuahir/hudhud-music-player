package com.example.ui.state

import com.example.data.dlna.DlnaItem
import com.example.data.dlna.DlnaMediaServer
import com.example.data.model.Playlist
import com.example.data.model.Song
import com.example.util.PaletteColors

enum class RepeatMode {
    OFF, ALL, ONE
}

enum class LibraryFilter {
    ALL, LOCAL, CLOUD, DOWNLOADED
}

enum class LibrarySegment {
    SONGS, ALBUMS, ARTISTS, FOLDERS, PLAYLISTS
}

data class MusicUiState(
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val queue: List<Song> = emptyList(),
    val queueIndex: Int = 0,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val shuffleEnabled: Boolean = false,
    val isFullPlayerVisible: Boolean = false,
    val isLyricsVisible: Boolean = false,
    val paletteColors: PaletteColors = PaletteColors(),
    val libraryFilter: LibraryFilter = LibraryFilter.ALL,
    val librarySegment: LibrarySegment = LibrarySegment.SONGS,
    val searchQuery: String = "",
    val searchResults: List<Song> = emptyList(),
    val allSongs: List<Song> = emptyList(),
    val localSongs: List<Song> = emptyList(),
    val cloudSongs: List<Song> = emptyList(),
    val downloadedSongs: List<Song> = emptyList(),
    val downloadProgressMap: Map<String, Float> = emptyMap(),
    val totalStorageUsedBytes: Long = 0L,
    val playlists: List<Playlist> = emptyList(),
    val favoriteSongIds: Set<String> = emptySet(),
    val volume: Float = 0.8f,
    val selectedPlaylist: Playlist? = null,
    val selectedFolder: String? = null,
    val isScanningLocal: Boolean = false,
    val isEqualizerEnabled: Boolean = true,
    val equalizerBass: Float = 0f,
    val equalizerMid: Float = 0f,
    val equalizerTreble: Float = 0f,
    val equalizerPreset: String = "Flat",
    val showEqualizerSheet: Boolean = false,

    // Settings State
    val crossfadeSeconds: Float = 0f,
    val isVolumeNormalized: Boolean = true,
    val streamQuality: String = "High (320kbps)",
    val autoPlayHeadphones: Boolean = true,
    val gaplessPlayback: Boolean = true,
    val themeMode: String = "Dark",
    val primaryAccentHex: String = "#FA2D48",
    val startScreen: String = "Library",
    val isCastAutoDiscover: Boolean = true,
    val isDlnaAutoSearch: Boolean = true,
    val smartShuffleEnabled: Boolean = false,
    val autoResumeOnStartup: Boolean = false,
    val isDefaultPlayer: Boolean = false,
    val isSetupCompleted: Boolean = false,

    // DLNA State
    val dlnaServers: List<DlnaMediaServer> = emptyList(),
    val selectedDlnaServer: DlnaMediaServer? = null,
    val dlnaFolderItems: List<DlnaItem> = emptyList(),
    val dlnaBreadcrumbs: List<Pair<String, String>> = listOf("0" to "Root"),
    val isScanningDlna: Boolean = false
)
