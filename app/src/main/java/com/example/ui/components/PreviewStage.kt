package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.BitmapLoader
import com.example.engine.FrameRenderer
import com.example.model.VideoProject
import com.example.ui.theme.MonoFontFamily
import kotlin.math.roundToInt

@Composable
fun PreviewStage(
    project: VideoProject,
    bitmapLoader: BitmapLoader,
    playheadMs: Long,
    isPlaying: Boolean,
    onPlayheadChange: (Long) -> Unit,
    onTogglePlay: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalMs = project.totalDurationMs.coerceAtLeast(1000L)

    // Preload current clip bitmaps into LRU cache so frame draw stays 60fps
    val bitmapsById = remember(project.clips) {
        project.clips.associate { clip ->
            clip.id to bitmapLoader.loadBitmap(clip.source, maxDim = 960)
        }
    }

    // Drive smooth continuous preview playback loop
    LaunchedEffect(isPlaying, totalMs) {
        if (!isPlaying) return@LaunchedEffect
        var lastFrameNanos = 0L
        var currentPos = playheadMs
        while (true) {
            val frameNanos = withFrameNanos { it }
            if (lastFrameNanos != 0L) {
                val deltaMs = ((frameNanos - lastFrameNanos) / 1_000_000L).coerceIn(0L, 120L)
                currentPos += deltaMs
                if (currentPos >= totalMs) currentPos %= totalMs
                onPlayheadChange(currentPos)
            } else {
                currentPos = playheadMs
            }
            lastFrameNanos = frameNanos
        }
    }

    val activeFrame = remember(project, playheadMs) {
        project.resolveFrameAt(playheadMs)
    }
    val activeClipLabel = remember(project.clips, activeFrame.currentClipIndex) {
        val idx = activeFrame.currentClipIndex
        val clip = project.clips.getOrNull(idx)
        if (clip != null) "Klip ${idx + 1}/${project.clips.size} • ${clip.motionPreset.shortLabel}" else ""
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Cinema Canvas Viewport
        Box(
            modifier = Modifier
                .weight(1f, fill = true)
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            val aspect = project.aspectRatio.ratio
            val isPortrait = aspect < 1f
            Box(
                modifier = Modifier
                    .then(
                        if (isPortrait) Modifier.fillMaxHeight(0.96f)
                        else Modifier.fillMaxWidth(0.94f)
                    )
                    .aspectRatio(aspect)
                    .shadow(
                        elevation = 18.dp,
                        shape = RoundedCornerShape(18.dp),
                        ambientColor = Color.Black,
                        spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onTogglePlay
                    )
                    .testTag("preview_canvas")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawIntoCanvas { composeCanvas ->
                        FrameRenderer.drawFrame(
                            canvas = composeCanvas.nativeCanvas,
                            width = size.width.roundToInt().coerceAtLeast(1),
                            height = size.height.roundToInt().coerceAtLeast(1),
                            project = project,
                            timeMs = playheadMs,
                            bitmapProvider = { clip -> bitmapsById[clip.id] }
                        )
                    }
                }

                // Subtle top-left live clip indicator pill
                if (activeClipLabel.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isPlaying) MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.primary
                                    )
                            )
                            Text(
                                text = activeClipLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }

                // Center pause indicator overlay when paused
                if (!isPlaying) {
                    Surface(
                        color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.62f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(58.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.action_play),
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
            }
        }

        // Transport bar (Play/Pause, Scrub Slider, Timecode, Restart)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier.testTag("play_pause_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(
                            if (isPlaying) R.string.action_pause else R.string.action_play
                        ),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Text(
                text = formatTimecode(playheadMs),
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Medium,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.width(44.dp)
            )

            Slider(
                value = (playheadMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f),
                onValueChange = { fraction ->
                    onPlayheadChange((fraction * totalMs).toLong())
                },
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("preview_scrub_slider")
            )

            Text(
                text = formatTimecode(totalMs),
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(44.dp)
            )

            IconButton(
                onClick = onRestart,
                modifier = Modifier.testTag("restart_preview_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Replay,
                    contentDescription = "Ulang dari awal",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

fun formatTimecode(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSec = safeMs / 1000L
    val tenths = (safeMs % 1000L) / 100L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(java.util.Locale.US, "%02d:%02d.%d", mins, secs, tenths)
}
