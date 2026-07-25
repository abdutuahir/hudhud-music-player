package com.example.ui.state

import android.app.Application
import android.content.ComponentName
import android.content.Context
import androidx.annotation.OptIn
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.audio.AudioCacheManager
import com.example.audio.AudioEqualizerManager
import com.example.data.local.MusicDatabase
import com.example.data.model.Playlist
import com.example.data.model.Song
import com.example.data.repository.MediaStoreScanner
import com.example.data.repository.MusicRepository
import com.example.service.PlaybackService
import com.example.util.PaletteUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import com.example.widget.MusicAppWidgetProvider
import com.example.data.dlna.DlnaItem
import com.example.data.dlna.DlnaManager
import com.example.data.dlna.DlnaMediaServer
import kotlinx.coroutines.Dispatchers

class MusicViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application
    private val repository: MusicRepository
    private val dlnaManager = DlnaManager(application)
    private var player: ExoPlayer? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    val equalizerManager = AudioEqualizerManager()

    private val prefs = application.getSharedPreferences("music_player_settings", Context.MODE_PRIVATE)
    private val playbackPreferencesManager = com.example.data.local.PlaybackPreferencesManager(application)
    private val songPlayCounts = mutableMapOf<String, Int>()
    private val recentSkips = mutableListOf<String>()

    private val _uiState = MutableStateFlow(MusicUiState())
    val uiState: StateFlow<MusicUiState> = _uiState.asStateFlow()
    val primaryAccentColor: kotlinx.coroutines.flow.Flow<String> = playbackPreferencesManager.primaryAccentColor

    private var positionUpdateJob: Job? = null

    private val widgetActionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                "com.example.action.PLAY_PAUSE" -> togglePlayPause()
                "com.example.action.NEXT" -> skipNext()
                "com.example.action.PREVIOUS" -> skipPrevious()
            }
        }
    }

    init {
        // Load settings from SharedPreferences
        val crossfadeSeconds = prefs.getFloat("crossfade_seconds", 0f)
        val isVolumeNormalized = prefs.getBoolean("volume_normalized", true)
        val streamQuality = prefs.getString("stream_quality", "High (320kbps)") ?: "High (320kbps)"
        val autoPlayHeadphones = prefs.getBoolean("autoplay_headphones", true)
        val gaplessPlayback = prefs.getBoolean("gapless_playback", true)
        val themeMode = prefs.getString("theme_mode", "Dark") ?: "Dark"
        val primaryAccentHex = prefs.getString("primary_accent_hex", "#FA2D48") ?: "#FA2D48"
        val startScreen = prefs.getString("start_screen", "Library") ?: "Library"
        val isCastAutoDiscover = prefs.getBoolean("cast_auto_discover", true)
        val isDlnaAutoSearch = prefs.getBoolean("dlna_auto_search", true)
        val smartShuffleEnabled = prefs.getBoolean("smart_shuffle_enabled", false)
        val shuffleEnabled = prefs.getBoolean("shuffle_enabled", false)
        val repeatModeStr = prefs.getString("repeat_mode", "OFF") ?: "OFF"
        val repeatMode = try { RepeatMode.valueOf(repeatModeStr) } catch (e: Exception) { RepeatMode.OFF }
        val equalizerEnabled = prefs.getBoolean("equalizer_enabled", true)
        val equalizerPreset = prefs.getString("equalizer_preset", "Flat") ?: "Flat"
        val equalizerBass = prefs.getFloat("equalizer_bass", 0f)
        val equalizerMid = prefs.getFloat("equalizer_mid", 0f)
        val equalizerTreble = prefs.getFloat("equalizer_treble", 0f)
        val autoResumeOnStartup = prefs.getBoolean("auto_resume_on_startup", false)
        val isSetupCompleted = prefs.getBoolean("is_setup_completed", false)

        // Load play counts
        prefs.all.forEach { (key, value) ->
            if (key.startsWith("play_count_") && value is Int) {
                val songId = key.removePrefix("play_count_")
                songPlayCounts[songId] = value
            }
        }
        // Load recent skips
        val savedSkips = prefs.getString("recent_skips", "") ?: ""
        if (savedSkips.isNotEmpty()) {
            recentSkips.addAll(savedSkips.split(","))
        }

        _uiState.update {
            it.copy(
                crossfadeSeconds = crossfadeSeconds,
                isVolumeNormalized = isVolumeNormalized,
                streamQuality = streamQuality,
                autoPlayHeadphones = autoPlayHeadphones,
                gaplessPlayback = gaplessPlayback,
                themeMode = themeMode,
                primaryAccentHex = primaryAccentHex,
                startScreen = startScreen,
                isCastAutoDiscover = isCastAutoDiscover,
                isDlnaAutoSearch = isDlnaAutoSearch,
                smartShuffleEnabled = smartShuffleEnabled,
                shuffleEnabled = shuffleEnabled,
                repeatMode = repeatMode,
                isEqualizerEnabled = equalizerEnabled,
                equalizerPreset = equalizerPreset,
                equalizerBass = equalizerBass,
                equalizerMid = equalizerMid,
                equalizerTreble = equalizerTreble,
                autoResumeOnStartup = autoResumeOnStartup,
                isSetupCompleted = isSetupCompleted
            )
        }

        // Observe DataStore flows reactively to ensure immediate UI recomposition on changes
        viewModelScope.launch {
            playbackPreferencesManager.primaryAccentHex.collect { hex ->
                _uiState.update { it.copy(primaryAccentHex = hex) }
            }
        }
        viewModelScope.launch {
            playbackPreferencesManager.themeMode.collect { mode ->
                _uiState.update { it.copy(themeMode = mode) }
            }
        }
        viewModelScope.launch {
            playbackPreferencesManager.isSetupCompleted.collect { completed ->
                _uiState.update { it.copy(isSetupCompleted = completed) }
            }
        }
        viewModelScope.launch {
            playbackPreferencesManager.shuffleEnabled.collect { enabled ->
                _uiState.update { it.copy(shuffleEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            playbackPreferencesManager.smartShuffleEnabled.collect { enabled ->
                _uiState.update { it.copy(smartShuffleEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            playbackPreferencesManager.repeatMode.collect { modeStr ->
                val mode = try { RepeatMode.valueOf(modeStr) } catch (e: Exception) { RepeatMode.OFF }
                _uiState.update { it.copy(repeatMode = mode) }
            }
        }
        viewModelScope.launch {
            playbackPreferencesManager.crossfadeSeconds.collect { seconds ->
                _uiState.update { it.copy(crossfadeSeconds = seconds) }
            }
        }
        viewModelScope.launch {
            playbackPreferencesManager.volumeNormalized.collect { normalized ->
                _uiState.update { it.copy(isVolumeNormalized = normalized) }
            }
        }
        viewModelScope.launch {
            playbackPreferencesManager.streamQuality.collect { quality ->
                _uiState.update { it.copy(streamQuality = quality) }
            }
        }
        viewModelScope.launch {
            playbackPreferencesManager.autoplayHeadphones.collect { enabled ->
                _uiState.update { it.copy(autoPlayHeadphones = enabled) }
            }
        }
        viewModelScope.launch {
            playbackPreferencesManager.gaplessPlayback.collect { enabled ->
                _uiState.update { it.copy(gaplessPlayback = enabled) }
            }
        }
        viewModelScope.launch {
            playbackPreferencesManager.startScreen.collect { screen ->
                _uiState.update { it.copy(startScreen = screen) }
            }
        }
        viewModelScope.launch {
            playbackPreferencesManager.castAutoDiscover.collect { enabled ->
                _uiState.update { it.copy(isCastAutoDiscover = enabled) }
            }
        }
        viewModelScope.launch {
            playbackPreferencesManager.dlnaAutoSearch.collect { enabled ->
                _uiState.update { it.copy(isDlnaAutoSearch = enabled) }
            }
        }
        viewModelScope.launch {
            playbackPreferencesManager.autoResumeOnStartup.collect { enabled ->
                _uiState.update { it.copy(autoResumeOnStartup = enabled) }
            }
        }

        val database = MusicDatabase.getDatabase(application)
        val mediaStoreScanner = MediaStoreScanner(application)
        repository = MusicRepository(application, database.musicDao(), mediaStoreScanner)

        setupPlayer(application)
        loadData()
        scanLocalSongs()
        scanDlnaServers()

        // Setup Widget Action Receiver
        val widgetFilter = IntentFilter().apply {
            addAction("com.example.action.PLAY_PAUSE")
            addAction("com.example.action.NEXT")
            addAction("com.example.action.PREVIOUS")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            application.registerReceiver(widgetActionReceiver, widgetFilter, Context.RECEIVER_EXPORTED)
        } else {
            application.registerReceiver(widgetActionReceiver, widgetFilter)
        }

        // Collect State Flow and Update Home Screen Widget
        viewModelScope.launch {
            uiState.collect {
                updateWidget()
            }
        }
    }

    @OptIn(UnstableApi::class)
    private fun setupPlayer(context: Context) {
        try {
            // Start the background playback service
            val serviceIntent = Intent(context, PlaybackService::class.java)
            try {
                context.startService(serviceIntent)
            } catch (e: Exception) {
                e.printStackTrace()
            }

            val exoPlayer = PlaybackService.getSharedPlayer(context)
            exoPlayer.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _uiState.update { it.copy(isPlaying = isPlaying) }
                    if (isPlaying) {
                        startPositionTicker()
                    } else {
                        stopPositionTicker()
                    }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        onTrackEnded()
                    } else if (playbackState == Player.STATE_READY) {
                        val dur = exoPlayer.duration.takeIf { it > 0 } ?: 0L
                        _uiState.update { it.copy(durationMs = dur) }
                    }
                }
            })

            player = exoPlayer
            try {
                equalizerManager.attachToAudioSession(exoPlayer.audioSessionId)
                equalizerManager.setEnabled(_uiState.value.isEqualizerEnabled)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }

        // Also bind to Media3 Service to support background OS MediaSession
        try {
            val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
            controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
            controllerFuture?.addListener({
                // Service binding established
            }, MoreExecutors.directExecutor())
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    private fun loadData() {
        val rawCloud = repository.cloudSongs
        _uiState.update {
            it.copy(
                cloudSongs = rawCloud,
                allSongs = rawCloud,
                queue = rawCloud,
                currentSong = rawCloud.firstOrNull()
            )
        }

        // Observe Room DB downloaded songs
        viewModelScope.launch {
            repository.downloadedEntities.collect { downloadedEntities ->
                val downloadedMap = downloadedEntities.associateBy { it.id }
                val totalBytes = downloadedEntities.sumOf { it.fileSizeBytes }

                _uiState.update { state ->
                    val updatedCloud = state.cloudSongs.map { song ->
                        val entity = downloadedMap[song.id]
                        if (entity != null) {
                            song.copy(isDownloaded = true, localFilePath = entity.localFilePath)
                        } else {
                            song.copy(isDownloaded = false, localFilePath = null)
                        }
                    }

                    val updatedLocal = state.localSongs
                    val combined = updatedCloud + updatedLocal
                    val downloadedList = updatedCloud.filter { it.isDownloaded }

                    val updatedCurrentSong = state.currentSong?.let { curr ->
                        downloadedMap[curr.id]?.let { downloaded ->
                            curr.copy(isDownloaded = true, localFilePath = downloaded.localFilePath)
                        } ?: curr
                    }

                    state.copy(
                        cloudSongs = updatedCloud,
                        allSongs = combined,
                        downloadedSongs = downloadedList,
                        totalStorageUsedBytes = totalBytes,
                        currentSong = updatedCurrentSong
                    )
                }
            }
        }

        // Observe Room DB favorites
        viewModelScope.launch {
            repository.favoriteSongIds.collect { favs ->
                _uiState.update { it.copy(favoriteSongIds = favs) }
            }
        }

        // Observe Room DB Playlists
        viewModelScope.launch {
            repository.playlists.collect { pls ->
                _uiState.update { it.copy(playlists = pls) }
            }
        }
    }

    fun scanLocalSongs() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningLocal = true) }
            val locals = repository.getLocalSongs()
            
            var restoredQueue: List<Song> = emptyList()
            var restoredIndex = 0
            var restoredSong: Song? = null
            
            _uiState.update { state ->
                val combined = state.cloudSongs + locals
                
                // Restore saved queue if any
                val savedQueueIdsStr = prefs.getString("active_queue_ids", "") ?: ""
                val savedQueueIndex = prefs.getInt("active_queue_index", -1)
                val savedSongId = prefs.getString("last_played_song_id", "") ?: ""
                
                restoredQueue = combined
                restoredIndex = 0
                restoredSong = combined.firstOrNull()
                
                if (savedQueueIdsStr.isNotEmpty()) {
                    val savedIds = savedQueueIdsStr.split(",")
                    val matchedSongs = savedIds.mapNotNull { id ->
                        combined.firstOrNull { it.id == id }
                    }
                    if (matchedSongs.isNotEmpty()) {
                        restoredQueue = matchedSongs
                        restoredIndex = savedQueueIndex.coerceIn(0, matchedSongs.size - 1)
                        restoredSong = matchedSongs.getOrNull(restoredIndex)
                    }
                } else if (savedSongId.isNotEmpty()) {
                    val match = combined.firstOrNull { it.id == savedSongId }
                    if (match != null) {
                        restoredSong = match
                        restoredIndex = combined.indexOf(match).coerceAtLeast(0)
                    }
                }
                
                state.copy(
                    localSongs = locals,
                    allSongs = combined,
                    queue = restoredQueue,
                    queueIndex = restoredIndex,
                    currentSong = restoredSong,
                    isScanningLocal = false
                )
            }
            
            // Now prepare the player with the restored song and position
            val finalSong = restoredSong
            if (finalSong != null) {
                val lastPlayed = repository.getLastPlayedPosition()
                val targetPos = if (lastPlayed != null && lastPlayed.songId == finalSong.id) lastPlayed.positionMs else 0L
                val autoResume = prefs.getBoolean("auto_resume_on_startup", false)
                preparePlayerForSong(finalSong, playImmediately = autoResume, initialPositionMs = targetPos)
            }
        }
    }

    @OptIn(UnstableApi::class)
    private fun preparePlayerForSong(
        song: Song,
        playImmediately: Boolean,
        initialPositionMs: Long? = null
    ) {
        val targetUri = if (song.isDownloaded && !song.localFilePath.isNullOrBlank()) {
            song.localFilePath
        } else {
            song.mediaUri
        }

        val mediaItemBuilder = MediaItem.Builder()
            .setUri(targetUri)
            .setMediaId(song.id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setAlbumTitle(song.album)
                    .build()
            )

        val mediaItem = mediaItemBuilder.build()
        player?.setMediaItem(mediaItem)
        player?.prepare()

        if (initialPositionMs != null && initialPositionMs > 0) {
            player?.seekTo(initialPositionMs)
            _uiState.update { it.copy(currentPositionMs = initialPositionMs) }
        }

        if (playImmediately) {
            player?.play()
        }

        updatePalette(song)
        savePlaybackState()
    }

    private fun savePlaybackState() {
        val state = _uiState.value
        val songId = state.currentSong?.id ?: ""
        val queueIdsStr = state.queue.joinToString(",") { it.id }
        val queueIndex = state.queueIndex
        prefs.edit()
            .putString("last_played_song_id", songId)
            .putString("active_queue_ids", queueIdsStr)
            .putInt("active_queue_index", queueIndex)
            .apply()
        viewModelScope.launch {
            playbackPreferencesManager.setPlaybackState(songId, queueIdsStr, queueIndex)
        }
    }

    private fun updatePalette(song: Song) {
        viewModelScope.launch {
            val colors = PaletteUtils.extractColors(getApplication(), song)
            _uiState.update { it.copy(paletteColors = colors) }
        }
    }

    fun playSong(song: Song, newQueue: List<Song> = _uiState.value.queue) {
        val index = newQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        
        viewModelScope.launch {
            val cachedPos = repository.getPlaybackPosition(song.id) ?: 0L
            _uiState.update {
                it.copy(
                    currentSong = song,
                    queue = newQueue,
                    queueIndex = index,
                    currentPositionMs = cachedPos
                )
            }
            preparePlayerForSong(song, playImmediately = true, initialPositionMs = cachedPos)
        }
    }

    fun togglePlayPause() {
        player?.let {
            if (it.isPlaying) {
                it.pause()
                // Save cached position on pause
                val currSong = _uiState.value.currentSong
                if (currSong != null) {
                    val pos = it.currentPosition.coerceAtLeast(0L)
                    viewModelScope.launch {
                        repository.savePlaybackPosition(currSong.id, pos)
                    }
                }
            } else {
                it.play()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        player?.seekTo(positionMs)
        _uiState.update { it.copy(currentPositionMs = positionMs) }
        val currSong = _uiState.value.currentSong
        if (currSong != null) {
            viewModelScope.launch {
                repository.savePlaybackPosition(currSong.id, positionMs)
            }
        }
    }

    private fun incrementPlayCount(songId: String) {
        val current = songPlayCounts[songId] ?: 0
        songPlayCounts[songId] = current + 1
        prefs.edit().putInt("play_count_$songId", current + 1).apply()
    }

    private fun recordSkip(songId: String) {
        recentSkips.remove(songId)
        recentSkips.add(songId)
        if (recentSkips.size > 10) {
            recentSkips.removeAt(0)
        }
        prefs.edit().putString("recent_skips", recentSkips.joinToString(",")).apply()
    }

    private fun getSmartShuffleNextIndex(): Int {
        val state = _uiState.value
        if (state.queue.size <= 1) return 0
        
        val candidates = (0 until state.queue.size).filter { it != state.queueIndex }
        if (candidates.isEmpty()) return 0

        val scoredCandidates = candidates.map { index ->
            val song = state.queue[index]
            val playCount = songPlayCounts[song.id] ?: 0
            
            val skipIdx = recentSkips.indexOf(song.id)
            val skipPenalty = if (skipIdx != -1) {
                // More recent skips get heavier penalty
                val recency = skipIdx + 1
                recency * 15.0
            } else {
                0.0
            }

            val playCountPenalty = playCount * 4.0
            val randomFactor = (0..100).random().toDouble() / 10.0 // 0.0 to 10.0
            
            val score = -playCountPenalty - skipPenalty + randomFactor
            index to score
        }

        return scoredCandidates.maxByOrNull { it.second }?.first ?: 0
    }

    fun skipNext() {
        playNextTrack(isUserSkip = true)
    }

    private fun playNextTrack(isUserSkip: Boolean) {
        val state = _uiState.value
        if (state.queue.isEmpty()) return

        if (isUserSkip) {
            state.currentSong?.let { recordSkip(it.id) }
        }

        var nextIndex = state.queueIndex + 1
        if (state.smartShuffleEnabled) {
            nextIndex = getSmartShuffleNextIndex()
        } else if (state.shuffleEnabled) {
            nextIndex = (0 until state.queue.size).random()
        } else if (nextIndex >= state.queue.size) {
            nextIndex = if (state.repeatMode == RepeatMode.ALL) 0 else state.queue.size - 1
        }

        val nextSong = state.queue.getOrNull(nextIndex) ?: return
        incrementPlayCount(nextSong.id)

        _uiState.update { it.copy(queueIndex = nextIndex, currentSong = nextSong) }
        preparePlayerForSong(nextSong, playImmediately = state.isPlaying)
    }

    fun skipPrevious() {
        val state = _uiState.value
        if (state.queue.isEmpty()) return

        if (state.currentPositionMs > 3000L) {
            seekTo(0L)
            return
        }

        var prevIndex = state.queueIndex - 1
        if (prevIndex < 0) {
            prevIndex = if (state.repeatMode == RepeatMode.ALL) state.queue.size - 1 else 0
        }

        val prevSong = state.queue.getOrNull(prevIndex) ?: return
        _uiState.update { it.copy(queueIndex = prevIndex, currentSong = prevSong) }
        preparePlayerForSong(prevSong, playImmediately = state.isPlaying)
    }

    private fun onTrackEnded() {
        val state = _uiState.value
        if (state.repeatMode == RepeatMode.ONE) {
            state.currentSong?.let { preparePlayerForSong(it, playImmediately = true) }
        } else {
            playNextTrack(isUserSkip = false)
        }
    }

    fun toggleShuffle() {
        val nextEnabled = !_uiState.value.shuffleEnabled
        _uiState.update { it.copy(shuffleEnabled = nextEnabled) }
        prefs.edit().putBoolean("shuffle_enabled", nextEnabled).apply()
        viewModelScope.launch {
            playbackPreferencesManager.setShuffleEnabled(nextEnabled)
        }
    }

    fun toggleSmartShuffle() {
        val nextEnabled = !_uiState.value.smartShuffleEnabled
        _uiState.update { it.copy(smartShuffleEnabled = nextEnabled) }
        prefs.edit().putBoolean("smart_shuffle_enabled", nextEnabled).apply()
        viewModelScope.launch {
            playbackPreferencesManager.setSmartShuffleEnabled(nextEnabled)
        }
    }

    fun toggleRepeat() {
        val nextMode = when (_uiState.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _uiState.update { it.copy(repeatMode = nextMode) }
        prefs.edit().putString("repeat_mode", nextMode.name).apply()
        viewModelScope.launch {
            playbackPreferencesManager.setRepeatMode(nextMode.name)
        }
    }

    fun toggleFavorite(song: Song) {
        val isFav = _uiState.value.favoriteSongIds.contains(song.id)
        viewModelScope.launch {
            repository.toggleFavorite(song, isFav)
        }
    }

    fun setVolume(vol: Float) {
        player?.volume = vol
        _uiState.update { it.copy(volume = vol) }
    }

    fun showFullPlayer(show: Boolean) {
        _uiState.update { it.copy(isFullPlayerVisible = show) }
    }

    fun toggleLyricsSheet() {
        _uiState.update { it.copy(isLyricsVisible = !it.isLyricsVisible) }
    }

    fun setLibraryFilter(filter: LibraryFilter) {
        _uiState.update { state ->
            val filtered = when (filter) {
                LibraryFilter.ALL -> state.allSongs
                LibraryFilter.LOCAL -> state.localSongs
                LibraryFilter.CLOUD -> state.cloudSongs
                LibraryFilter.DOWNLOADED -> state.downloadedSongs
            }
            state.copy(libraryFilter = filter, queue = filtered)
        }
    }

    fun downloadSong(song: Song) {
        if (song.isDownloaded || _uiState.value.downloadProgressMap.containsKey(song.id)) return
        viewModelScope.launch {
            _uiState.update { state ->
                val newMap = state.downloadProgressMap.toMutableMap()
                newMap[song.id] = 0.01f
                state.copy(downloadProgressMap = newMap)
            }

            repository.downloadSong(song) { progress ->
                _uiState.update { state ->
                    val newMap = state.downloadProgressMap.toMutableMap()
                    newMap[song.id] = progress
                    state.copy(downloadProgressMap = newMap)
                }
            }

            _uiState.update { state ->
                val newMap = state.downloadProgressMap.toMutableMap()
                newMap.remove(song.id)
                state.copy(downloadProgressMap = newMap)
            }
        }
    }

    fun removeDownload(song: Song) {
        viewModelScope.launch {
            repository.deleteDownload(song.id)
        }
    }

    fun clearAllDownloads() {
        viewModelScope.launch {
            repository.clearAllDownloads()
        }
    }

    fun setLibrarySegment(segment: LibrarySegment) {
        _uiState.update { it.copy(librarySegment = segment) }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { state ->
            val results = if (query.isBlank()) {
                emptyList()
            } else {
                state.allSongs.filter {
                    it.title.contains(query, ignoreCase = true) ||
                            it.artist.contains(query, ignoreCase = true) ||
                            it.album.contains(query, ignoreCase = true) ||
                            it.genre.contains(query, ignoreCase = true)
                }
            }
            state.copy(searchQuery = query, searchResults = results)
        }
    }

    fun createPlaylist(title: String, description: String, songIds: List<String>) {
        viewModelScope.launch {
            repository.createPlaylist(title, description, songIds)
        }
    }

    fun deletePlaylist(id: String) {
        viewModelScope.launch {
            repository.deletePlaylist(id)
        }
    }

    fun selectPlaylist(playlist: Playlist?) {
        _uiState.update { it.copy(selectedPlaylist = playlist) }
    }

    fun selectFolder(folderName: String?) {
        _uiState.update { it.copy(selectedFolder = folderName) }
    }

    fun toggleEqualizer(enabled: Boolean) {
        equalizerManager.setEnabled(enabled)
        _uiState.update { it.copy(isEqualizerEnabled = enabled) }
    }

    fun setEqualizerLevels(bass: Float, mid: Float, treble: Float) {
        equalizerManager.setLevels(bass, mid, treble)
        _uiState.update {
            it.copy(
                equalizerBass = bass,
                equalizerMid = mid,
                equalizerTreble = treble,
                equalizerPreset = "Custom"
            )
        }
    }

    fun applyEqualizerPreset(presetName: String) {
        val (bass, mid, treble) = when (presetName) {
            "Bass Booster" -> Triple(8f, 2f, -1f)
            "Vocal Booster" -> Triple(-2f, 7f, 3f)
            "Treble Booster" -> Triple(-1f, 2f, 8f)
            "Electronic" -> Triple(6f, -1f, 6f)
            "Acoustic" -> Triple(4f, 4f, 2f)
            "Rock" -> Triple(6f, 3f, 5f)
            else -> Triple(0f, 0f, 0f) // Flat
        }
        equalizerManager.setLevels(bass, mid, treble)
        _uiState.update {
            it.copy(
                equalizerBass = bass,
                equalizerMid = mid,
                equalizerTreble = treble,
                equalizerPreset = presetName
            )
        }
    }

    fun toggleEqualizerSheet(show: Boolean? = null) {
        _uiState.update { it.copy(showEqualizerSheet = show ?: !it.showEqualizerSheet) }
    }

    // --- Settings Functions ---
    fun setCrossfade(seconds: Float) {
        _uiState.update { it.copy(crossfadeSeconds = seconds) }
        prefs.edit().putFloat("crossfade_seconds", seconds).apply()
        viewModelScope.launch {
            playbackPreferencesManager.setCrossfadeSeconds(seconds)
        }
    }

    fun setVolumeNormalized(normalized: Boolean) {
        _uiState.update { it.copy(isVolumeNormalized = normalized) }
        prefs.edit().putBoolean("volume_normalized", normalized).apply()
        viewModelScope.launch {
            playbackPreferencesManager.setVolumeNormalized(normalized)
        }
    }

    fun setStreamQuality(quality: String) {
        _uiState.update { it.copy(streamQuality = quality) }
        prefs.edit().putString("stream_quality", quality).apply()
        viewModelScope.launch {
            playbackPreferencesManager.setStreamQuality(quality)
        }
    }

    fun setAutoPlayHeadphones(enabled: Boolean) {
        _uiState.update { it.copy(autoPlayHeadphones = enabled) }
        prefs.edit().putBoolean("autoplay_headphones", enabled).apply()
        viewModelScope.launch {
            playbackPreferencesManager.setAutoplayHeadphones(enabled)
        }
    }

    fun setGaplessPlayback(enabled: Boolean) {
        _uiState.update { it.copy(gaplessPlayback = enabled) }
        prefs.edit().putBoolean("gapless_playback", enabled).apply()
        viewModelScope.launch {
            playbackPreferencesManager.setGaplessPlayback(enabled)
        }
    }

    fun setThemeMode(mode: String) {
        _uiState.update { it.copy(themeMode = mode) }
        prefs.edit().putString("theme_mode", mode).apply()
        viewModelScope.launch {
            playbackPreferencesManager.setThemeMode(mode)
        }
    }

    fun setPrimaryAccentHex(hex: String) {
        _uiState.update { it.copy(primaryAccentHex = hex) }
        prefs.edit().putString("primary_accent_hex", hex).apply()
        viewModelScope.launch {
            playbackPreferencesManager.setPrimaryAccentHex(hex)
        }
    }

    fun setStartScreen(screen: String) {
        _uiState.update { it.copy(startScreen = screen) }
        prefs.edit().putString("start_screen", screen).apply()
        viewModelScope.launch {
            playbackPreferencesManager.setStartScreen(screen)
        }
    }

    fun setCastAutoDiscover(enabled: Boolean) {
        _uiState.update { it.copy(isCastAutoDiscover = enabled) }
        prefs.edit().putBoolean("cast_auto_discover", enabled).apply()
        viewModelScope.launch {
            playbackPreferencesManager.setCastAutoDiscover(enabled)
        }
    }

    fun setDlnaAutoSearch(enabled: Boolean) {
        _uiState.update { it.copy(isDlnaAutoSearch = enabled) }
        prefs.edit().putBoolean("dlna_auto_search", enabled).apply()
        viewModelScope.launch {
            playbackPreferencesManager.setDlnaAutoSearch(enabled)
        }
    }

    fun setAutoResumeOnStartup(enabled: Boolean) {
        _uiState.update { it.copy(autoResumeOnStartup = enabled) }
        prefs.edit().putBoolean("auto_resume_on_startup", enabled).apply()
        viewModelScope.launch {
            playbackPreferencesManager.setAutoResumeOnStartup(enabled)
        }
    }

    // --- DLNA Functions ---
    fun scanDlnaServers() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isScanningDlna = true) }
            val servers = dlnaManager.discoverServers()
            _uiState.update { it.copy(dlnaServers = servers, isScanningDlna = false) }
        }
    }

    fun selectDlnaServer(server: DlnaMediaServer) {
        _uiState.update {
            it.copy(
                selectedDlnaServer = server,
                dlnaBreadcrumbs = listOf("0" to server.friendlyName)
            )
        }
        openDlnaFolderById("0")
    }

    fun openDlnaFolder(item: DlnaItem) {
        val currentCrumbs = _uiState.value.dlnaBreadcrumbs.toMutableList()
        currentCrumbs.add(item.id to item.title)
        _uiState.update { it.copy(dlnaBreadcrumbs = currentCrumbs) }
        openDlnaFolderById(item.id)
    }

    fun navigateDlnaBreadcrumb(index: Int) {
        val crumbs = _uiState.value.dlnaBreadcrumbs
        if (index in crumbs.indices) {
            val newCrumbs = crumbs.subList(0, index + 1)
            val targetId = newCrumbs.last().first
            _uiState.update { it.copy(dlnaBreadcrumbs = newCrumbs) }
            openDlnaFolderById(targetId)
        }
    }

    fun resetDlnaSelection() {
        _uiState.update {
            it.copy(
                selectedDlnaServer = null,
                dlnaFolderItems = emptyList(),
                dlnaBreadcrumbs = listOf("0" to "Root")
            )
        }
    }

    private fun openDlnaFolderById(objectId: String) {
        val server = _uiState.value.selectedDlnaServer ?: return
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isScanningDlna = true) }
            val items = dlnaManager.browseFolder(server, objectId)
            _uiState.update { it.copy(dlnaFolderItems = items, isScanningDlna = false) }
        }
    }

    fun playDlnaSong(song: Song) {
        playSong(song, newQueue = listOf(song))
    }

    private fun startPositionTicker() {
        stopPositionTicker()
        positionUpdateJob = viewModelScope.launch {
            var counter = 0
            while (true) {
                player?.let {
                    val pos = it.currentPosition.coerceAtLeast(0L)
                    val dur = it.duration.coerceAtLeast(0L)
                    _uiState.update { state ->
                        state.copy(currentPositionMs = pos, durationMs = dur)
                    }

                    // Save position to Room DB every ~2 seconds (8 * 250ms)
                    counter++
                    if (counter % 8 == 0) {
                        val currSong = _uiState.value.currentSong
                        if (currSong != null && pos > 0) {
                            repository.savePlaybackPosition(currSong.id, pos)
                        }
                    }
                }
                delay(250)
            }
        }
    }

    private fun stopPositionTicker() {
        positionUpdateJob?.cancel()
        positionUpdateJob = null
    }

    private var lastWidgetSongId: String? = null
    private var lastWidgetIsPlaying: Boolean? = null

    private fun updateWidget() {
        val state = _uiState.value
        val song = state.currentSong
        val isPlaying = state.isPlaying

        if (song?.id == lastWidgetSongId && isPlaying == lastWidgetIsPlaying) {
            return
        }
        lastWidgetSongId = song?.id
        lastWidgetIsPlaying = isPlaying

        val intent = Intent(app, MusicAppWidgetProvider::class.java).apply {
            action = "com.example.action.UPDATE_WIDGET"
            putExtra("title", song?.title ?: "Not Playing")
            putExtra("artist", song?.artist ?: "")
            putExtra("isPlaying", isPlaying)
            putExtra("artworkUri", song?.artworkUri)
            putExtra("artworkResId", song?.artworkResId ?: 0)
        }
        app.sendBroadcast(intent)
    }

    fun completeSetup() {
        _uiState.update { it.copy(isSetupCompleted = true) }
        prefs.edit().putBoolean("is_setup_completed", true).apply()
        viewModelScope.launch {
            playbackPreferencesManager.setSetupCompleted(true)
        }
    }

    override fun onCleared() {
        stopPositionTicker()
        try {
            app.unregisterReceiver(widgetActionReceiver)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        equalizerManager.release()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        player?.release()
        player = null
        super.onCleared()
    }
}
