package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AppleMusicTextSecondary

data class LyricLine(
    val timestampMs: Long,
    val text: String
)

@Composable
fun LyricsSheet(
    lyricsText: String?,
    currentPositionMs: Long,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val lines = remember(lyricsText) {
        parseLyrics(lyricsText)
    }

    if (lines.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No synced lyrics available for this track",
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = AppleMusicTextSecondary,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier.padding(24.dp)
            )
        }
        return
    }

    // Determine current line index based on currentPositionMs
    var activeIndex = 0
    for (i in lines.indices) {
        if (currentPositionMs >= lines[i].timestampMs) {
            activeIndex = i
        } else {
            break
        }
    }

    val listState = rememberLazyListState()

    LaunchedEffect(activeIndex) {
        if (lines.isNotEmpty()) {
            listState.animateScrollToItem(
                index = activeIndex.coerceIn(0, lines.size - 1),
                scrollOffset = -150
            )
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .testTag("lyrics_sheet"),
        contentPadding = PaddingValues(vertical = 120.dp, horizontal = 24.dp)
    ) {
        itemsIndexed(lines) { index, line ->
            val isActive = index == activeIndex
            val scale by animateFloatAsState(
                targetValue = if (isActive) 1.08f else 1.0f,
                animationSpec = spring(),
                label = "lyric_scale"
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp)
                    .clickable { onSeekTo(line.timestampMs) }
            ) {
                Text(
                    text = line.text,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = if (isActive) 26.sp else 20.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        color = if (isActive) Color.White else Color.White.copy(alpha = 0.4f),
                        lineHeight = 34.sp
                    ),
                    modifier = Modifier.scale(scale)
                )
            }
        }
    }
}

private fun parseLyrics(lyricsText: String?): List<LyricLine> {
    if (lyricsText.isNullOrBlank()) return emptyList()

    val lines = mutableListOf<LyricLine>()
    val timeRegex = Regex("\\[(\\d{2}):(\\d{2})(?:\\.(\\d{2,3}))?\\](.*)")

    lyricsText.lines().forEach { lineStr ->
        val trimmed = lineStr.trim()
        val match = timeRegex.find(trimmed)
        if (match != null) {
            val minutes = match.groupValues[1].toLongOrNull() ?: 0L
            val seconds = match.groupValues[2].toLongOrNull() ?: 0L
            val text = match.groupValues[4].trim()

            val timestampMs = (minutes * 60 + seconds) * 1000L
            if (text.isNotBlank()) {
                lines.add(LyricLine(timestampMs, text))
            }
        } else if (trimmed.isNotBlank()) {
            // Fallback for non-timestamped text lines
            val calculatedTimeMs = lines.size * 5000L
            lines.add(LyricLine(calculatedTimeMs, trimmed))
        }
    }

    return lines.sortedBy { it.timestampMs }
}
