package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Outbox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AiMotionSuggestion
import com.example.engine.BitmapLoader
import com.example.model.CaptionPosition
import com.example.model.EasingStyle
import com.example.model.FilterPreset
import com.example.model.MotionPreset
import com.example.model.OverlayEffect
import com.example.model.TransitionType
import com.example.model.VideoProject
import com.example.ui.StudioToolTab
import com.example.ui.components.PreviewStage
import com.example.ui.components.StudioToolDeck
import com.example.ui.components.TimelineStrip
import com.example.ui.theme.MonoFontFamily

@Composable
fun StudioScreen(
    project: VideoProject,
    selectedClipIndex: Int,
    activeToolTab: StudioToolTab,
    isPlaying: Boolean,
    playheadMs: Long,
    bitmapLoader: BitmapLoader,
    aiSuggestions: List<AiMotionSuggestion>,
    aiRequiresFirebase: Boolean,
    onCycleAspectRatio: () -> Unit,
    onExportClick: () -> Unit,
    onPlayheadChange: (Long) -> Unit,
    onTogglePlay: () -> Unit,
    onRestart: () -> Unit,
    onSelectClip: (Int) -> Unit,
    onAddPhotos: () -> Unit,
    onMoveClipLeft: () -> Unit,
    onMoveClipRight: () -> Unit,
    onDuplicateClip: () -> Unit,
    onRemoveClip: () -> Unit,
    onSelectToolTab: (StudioToolTab) -> Unit,
    onMotionPresetSelected: (MotionPreset) -> Unit,
    onDurationChange: (Float) -> Unit,
    onMotionStrengthChange: (Float) -> Unit,
    onEasingChange: (EasingStyle) -> Unit,
    onFilterChange: (FilterPreset) -> Unit,
    onOverlayChange: (OverlayEffect) -> Unit,
    onTransitionChange: (TransitionType) -> Unit,
    onTransitionDurationChange: (Float) -> Unit,
    onApplyTransitionToAll: (TransitionType) -> Unit,
    onCaptionChange: (String) -> Unit,
    onCaptionPositionChange: (CaptionPosition) -> Unit,
    onApplyAiSuggestion: (AiMotionSuggestion) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedClip = project.clips.getOrNull(selectedClipIndex)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Studio Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MovieCreation,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Aspect ratio quick toggle pill
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onCycleAspectRatio)
                        .testTag("aspect_ratio_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AspectRatio,
                            contentDescription = stringResource(R.string.cd_aspect_ratio),
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = project.aspectRatio.label,
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Primary Export MP4 CTA
                Button(
                    onClick = onExportClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("export_video_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Outbox,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_export),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Responsive body: vertical stack on phone, side-by-side on wide tablet/foldable
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val isWide = maxWidth >= 700.dp

            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    PreviewStage(
                        project = project,
                        bitmapLoader = bitmapLoader,
                        playheadMs = playheadMs,
                        isPlaying = isPlaying,
                        onPlayheadChange = onPlayheadChange,
                        onTogglePlay = onTogglePlay,
                        onRestart = onRestart,
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                            .padding(vertical = 8.dp)
                    )
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                    ) {
                        TimelineStrip(
                            clips = project.clips,
                            selectedIndex = selectedClipIndex,
                            bitmapLoader = bitmapLoader,
                            onSelectClip = onSelectClip,
                            onAddPhotos = onAddPhotos,
                            onMoveLeft = onMoveClipLeft,
                            onMoveRight = onMoveClipRight,
                            onDuplicate = onDuplicateClip,
                            onRemove = onRemoveClip
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        StudioToolDeck(
                            project = project,
                            selectedClip = selectedClip,
                            activeTab = activeToolTab,
                            bitmapLoader = bitmapLoader,
                            aiSuggestions = aiSuggestions,
                            aiRequiresFirebase = aiRequiresFirebase,
                            onSelectTab = onSelectToolTab,
                            onMotionPresetSelected = onMotionPresetSelected,
                            onDurationChange = onDurationChange,
                            onMotionStrengthChange = onMotionStrengthChange,
                            onEasingChange = onEasingChange,
                            onFilterChange = onFilterChange,
                            onOverlayChange = onOverlayChange,
                            onTransitionChange = onTransitionChange,
                            onTransitionDurationChange = onTransitionDurationChange,
                            onApplyTransitionToAll = onApplyTransitionToAll,
                            onCaptionChange = onCaptionChange,
                            onCaptionPositionChange = onCaptionPositionChange,
                            onApplyAiSuggestion = onApplyAiSuggestion,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    PreviewStage(
                        project = project,
                        bitmapLoader = bitmapLoader,
                        playheadMs = playheadMs,
                        isPlaying = isPlaying,
                        onPlayheadChange = onPlayheadChange,
                        onTogglePlay = onTogglePlay,
                        onRestart = onRestart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.05f)
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    TimelineStrip(
                        clips = project.clips,
                        selectedIndex = selectedClipIndex,
                        bitmapLoader = bitmapLoader,
                        onSelectClip = onSelectClip,
                        onAddPhotos = onAddPhotos,
                        onMoveLeft = onMoveClipLeft,
                        onMoveRight = onMoveClipRight,
                        onDuplicate = onDuplicateClip,
                        onRemove = onRemoveClip
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    StudioToolDeck(
                        project = project,
                        selectedClip = selectedClip,
                        activeTab = activeToolTab,
                        bitmapLoader = bitmapLoader,
                        aiSuggestions = aiSuggestions,
                        aiRequiresFirebase = aiRequiresFirebase,
                        onSelectTab = onSelectToolTab,
                        onMotionPresetSelected = onMotionPresetSelected,
                        onDurationChange = onDurationChange,
                        onMotionStrengthChange = onMotionStrengthChange,
                        onEasingChange = onEasingChange,
                        onFilterChange = onFilterChange,
                        onOverlayChange = onOverlayChange,
                        onTransitionChange = onTransitionChange,
                        onTransitionDurationChange = onTransitionDurationChange,
                        onApplyTransitionToAll = onApplyTransitionToAll,
                        onCaptionChange = onCaptionChange,
                        onCaptionPositionChange = onCaptionPositionChange,
                        onApplyAiSuggestion = onApplyAiSuggestion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.95f)
                    )
                }
            }
        }
    }
}
