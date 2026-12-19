package com.example.ui.components

import android.graphics.ColorMatrix
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowDown
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowUp
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AiMotionSuggestion
import com.example.engine.BitmapLoader
import com.example.model.CaptionPosition
import com.example.model.ClipItem
import com.example.model.EasingStyle
import com.example.model.FilterPreset
import com.example.model.MotionPreset
import com.example.model.OverlayEffect
import com.example.model.TransitionType
import com.example.model.VideoProject
import com.example.ui.StudioToolTab
import com.example.ui.theme.MonoFontFamily
import java.util.Locale

@Composable
fun StudioToolDeck(
    project: VideoProject,
    selectedClip: ClipItem?,
    activeTab: StudioToolTab,
    bitmapLoader: BitmapLoader,
    aiSuggestions: List<AiMotionSuggestion>,
    aiRequiresFirebase: Boolean,
    onSelectTab: (StudioToolTab) -> Unit,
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        // Horizontal tool selector tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            item {
                ToolTabChip(
                    label = stringResource(R.string.tool_motion),
                    icon = Icons.Rounded.OpenWith,
                    selected = activeTab == StudioToolTab.MOTION,
                    onClick = { onSelectTab(StudioToolTab.MOTION) },
                    testTag = "tool_tab_motion"
                )
            }
            item {
                ToolTabChip(
                    label = stringResource(R.string.tool_style),
                    icon = Icons.Rounded.ColorLens,
                    selected = activeTab == StudioToolTab.STYLE,
                    onClick = { onSelectTab(StudioToolTab.STYLE) },
                    testTag = "tool_tab_style"
                )
            }
            item {
                ToolTabChip(
                    label = stringResource(R.string.tool_transition),
                    icon = Icons.Rounded.SwapHoriz,
                    selected = activeTab == StudioToolTab.TRANSITION,
                    onClick = { onSelectTab(StudioToolTab.TRANSITION) },
                    testTag = "tool_tab_transition"
                )
            }
            item {
                ToolTabChip(
                    label = stringResource(R.string.tool_text),
                    icon = Icons.Rounded.TextFields,
                    selected = activeTab == StudioToolTab.TEXT,
                    onClick = { onSelectTab(StudioToolTab.TEXT) },
                    testTag = "tool_tab_text"
                )
            }
            item {
                ToolTabChip(
                    label = stringResource(R.string.tool_ai),
                    icon = Icons.Rounded.AutoAwesome,
                    selected = activeTab == StudioToolTab.AI,
                    accentTeal = true,
                    onClick = { onSelectTab(StudioToolTab.AI) },
                    testTag = "tool_tab_ai"
                )
            }
        }

        // Animated tool panel body
        AnimatedContent(
            targetState = activeTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "tool_deck_body",
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
        ) { tab ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (tab) {
                    StudioToolTab.MOTION -> if (selectedClip != null) {
                        MotionPanel(
                            clip = selectedClip,
                            onMotionPresetSelected = onMotionPresetSelected,
                            onDurationChange = onDurationChange,
                            onMotionStrengthChange = onMotionStrengthChange,
                            onEasingChange = onEasingChange
                        )
                    }

                    StudioToolTab.STYLE -> StylePanel(
                        project = project,
                        selectedClip = selectedClip,
                        bitmapLoader = bitmapLoader,
                        onFilterChange = onFilterChange,
                        onOverlayChange = onOverlayChange
                    )

                    StudioToolTab.TRANSITION -> if (selectedClip != null) {
                        TransitionPanel(
                            clip = selectedClip,
                            transitionDurationSec = project.transitionDurationSec,
                            onTransitionChange = onTransitionChange,
                            onTransitionDurationChange = onTransitionDurationChange,
                            onApplyToAll = onApplyTransitionToAll
                        )
                    }

                    StudioToolTab.TEXT -> if (selectedClip != null) {
                        CaptionPanel(
                            captionText = selectedClip.captionText,
                            position = project.captionPosition,
                            onCaptionChange = onCaptionChange,
                            onPositionChange = onCaptionPositionChange
                        )
                    }

                    StudioToolTab.AI -> AiSuggestionsPanel(
                        requiresFirebase = aiRequiresFirebase,
                        suggestions = aiSuggestions,
                        onApply = onApplyAiSuggestion
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolTabChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    accentTeal: Boolean = false
) {
    val activeColor = if (accentTeal) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val bgColor = if (selected) activeColor.copy(alpha = 0.16f) else Color.Transparent
    val fgColor = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(10.dp),
        border = if (selected) BorderStroke(1.dp, activeColor.copy(alpha = 0.55f)) else null,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = fgColor, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fgColor
            )
        }
    }
}

@Composable
private fun MotionPanel(
    clip: ClipItem,
    onMotionPresetSelected: (MotionPreset) -> Unit,
    onDurationChange: (Float) -> Unit,
    onMotionStrengthChange: (Float) -> Unit,
    onEasingChange: (EasingStyle) -> Unit
) {
    Text(
        text = "Arah Gerakan Kamera",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface
    )

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(MotionPreset.entries) { preset ->
            val selected = clip.motionPreset == preset
            Surface(
                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .width(86.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onMotionPresetSelected(preset) }
                    .testTag("motion_preset_${preset.name.lowercase()}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = motionIcon(preset),
                        contentDescription = preset.label,
                        tint = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = preset.shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    // Duration & Strength sliders side by side
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CompactSlider(
            label = "Durasi",
            valueText = String.format(Locale.US, "%.1fs", clip.durationSec),
            value = clip.durationSec,
            range = 1.5f..8.0f,
            onValueChange = onDurationChange,
            modifier = Modifier.weight(1f)
        )
        CompactSlider(
            label = "Intensitas",
            valueText = "${(clip.motionStrength * 100).toInt()}%",
            value = clip.motionStrength,
            range = 0.2f..1.0f,
            onValueChange = onMotionStrengthChange,
            modifier = Modifier.weight(1f)
        )
    }

    // Easing curve chips
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Ritme:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        EasingStyle.entries.forEach { style ->
            val selected = clip.easing == style
            SelectablePill(
                label = style.label,
                selected = selected,
                onClick = { onEasingChange(style) },
                testTag = "easing_${style.name.lowercase()}"
            )
        }
    }
}

@Composable
private fun StylePanel(
    project: VideoProject,
    selectedClip: ClipItem?,
    bitmapLoader: BitmapLoader,
    onFilterChange: (FilterPreset) -> Unit,
    onOverlayChange: (OverlayEffect) -> Unit
) {
    Text(
        text = "Filter Warna",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface
    )

    val thumb = remember(selectedClip?.source?.key) {
        selectedClip?.let { bitmapLoader.loadBitmap(it.source, maxDim = 180) }
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(FilterPreset.entries) { filter ->
            val selected = project.filter == filter
            val composeFilter = remember(filter) {
                filter.toColorMatrix()?.let { androidMatrix ->
                    ColorFilter.colorMatrix(
                        androidx.compose.ui.graphics.ColorMatrix(androidMatrix.array)
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .width(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onFilterChange(filter) }
                    .testTag("filter_${filter.name.lowercase()}")
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    if (thumb != null) {
                        Image(
                            bitmap = thumb.asImageBitmap(),
                            contentDescription = filter.label,
                            contentScale = ContentScale.Crop,
                            colorFilter = composeFilter,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = filter.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    Text(
        text = "Efek Atmosfer",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface
    )

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(OverlayEffect.entries) { effect ->
            SelectablePill(
                label = effect.label,
                selected = project.overlay == effect,
                accentTeal = true,
                onClick = { onOverlayChange(effect) },
                testTag = "overlay_${effect.name.lowercase()}"
            )
        }
    }
}

@Composable
private fun TransitionPanel(
    clip: ClipItem,
    transitionDurationSec: Float,
    onTransitionChange: (TransitionType) -> Unit,
    onTransitionDurationChange: (Float) -> Unit,
    onApplyToAll: (TransitionType) -> Unit
) {
    Text(
        text = "Transisi Setelah Klip Ini",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface
    )

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(TransitionType.entries) { type ->
            SelectablePill(
                label = type.label,
                selected = clip.transitionOut == type,
                onClick = { onTransitionChange(type) },
                testTag = "transition_${type.name.lowercase()}"
            )
        }
    }

    CompactSlider(
        label = "Durasi Transisi",
        valueText = String.format(Locale.US, "%.2fs", transitionDurationSec),
        value = transitionDurationSec,
        range = 0.25f..1.3f,
        onValueChange = onTransitionDurationChange,
        modifier = Modifier.fillMaxWidth()
    )

    OutlinedButton(
        onClick = { onApplyToAll(clip.transitionOut) },
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("apply_transition_all_button")
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoFixHigh,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Terapkan \"${clip.transitionOut.label}\" ke Semua Klip")
    }
}

@Composable
private fun CaptionPanel(
    captionText: String,
    position: CaptionPosition,
    onCaptionChange: (String) -> Unit,
    onPositionChange: (CaptionPosition) -> Unit
) {
    OutlinedTextField(
        value = captionText,
        onValueChange = { if (it.length <= 72) onCaptionChange(it) },
        label = { Text("Teks keterangan animasi") },
        placeholder = { Text("Contoh: Cerita dari perjalanan pagi") },
        singleLine = true,
        trailingIcon = {
            if (captionText.isNotEmpty()) {
                IconButton(onClick = { onCaptionChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Hapus teks",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedLabelColor = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("caption_input")
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Posisi:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CaptionPosition.entries.forEach { pos ->
            SelectablePill(
                label = pos.label,
                selected = position == pos,
                onClick = { onPositionChange(pos) },
                testTag = "caption_pos_${pos.name.lowercase()}"
            )
        }
    }
}

@Composable
private fun AiSuggestionsPanel(
    requiresFirebase: Boolean,
    suggestions: List<AiMotionSuggestion>,
    onApply: (AiMotionSuggestion) -> Unit
) {
    if (requiresFirebase) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_firebase_notice_banner")
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.ai_firebase_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }

    suggestions.forEach { suggestion ->
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = suggestion.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = suggestion.rationale,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TagMini(suggestion.motionPreset.shortLabel)
                    TagMini(suggestion.filter.label)
                    TagMini(suggestion.overlay.label)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Button(
                    onClick = { onApply(suggestion) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("apply_ai_${suggestion.id}")
                ) {
                    Text(stringResource(R.string.action_apply_suggestion))
                }
            }
        }
    }
}

@Composable
private fun CompactSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueText,
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            ),
            modifier = Modifier.height(48.dp)
        )
    }
}

@Composable
private fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    accentTeal: Boolean = false
) {
    val accent = if (accentTeal) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    Surface(
        color = if (selected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun TagMini(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

private fun motionIcon(preset: MotionPreset): ImageVector = when (preset) {
    MotionPreset.ZOOM_IN -> Icons.Rounded.ZoomIn
    MotionPreset.ZOOM_OUT -> Icons.Rounded.ZoomOut
    MotionPreset.PAN_RIGHT -> Icons.Rounded.KeyboardDoubleArrowRight
    MotionPreset.PAN_LEFT -> Icons.Rounded.KeyboardDoubleArrowLeft
    MotionPreset.TILT_UP -> Icons.Rounded.KeyboardDoubleArrowUp
    MotionPreset.TILT_DOWN -> Icons.Rounded.KeyboardDoubleArrowDown
    MotionPreset.KEN_BURNS -> Icons.Rounded.NorthEast
    MotionPreset.PULSE -> Icons.Rounded.Bolt
}
