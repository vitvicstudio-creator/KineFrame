package com.example.model

import android.graphics.ColorMatrix
import androidx.annotation.DrawableRes
import java.util.UUID

enum class MotionPreset(val label: String, val shortLabel: String) {
    ZOOM_IN("Zoom Masuk", "Zoom +"),
    ZOOM_OUT("Zoom Keluar", "Zoom −"),
    PAN_RIGHT("Geser Kanan", "Pan →"),
    PAN_LEFT("Geser Kiri", "Pan ←"),
    TILT_UP("Naik Halus", "Tilt ↑"),
    TILT_DOWN("Turun Halus", "Tilt ↓"),
    KEN_BURNS("Ken Burns", "Drift ↗"),
    PULSE("Napas Halus", "Pulse")
}

enum class TransitionType(val label: String, val shortLabel: String) {
    CROSSFADE("Crossfade", "Fade"),
    SLIDE_LEFT("Geser Halus", "Slide"),
    ZOOM_DISSOLVE("Zoom Dissolve", "Zoom"),
    DIP_BLACK("Gelap Sejenak", "Black"),
    CUT("Potong Langsung", "Cut")
}

enum class FilterPreset(val label: String) {
    ORIGINAL("Asli"),
    GOLDEN_HOUR("Senja"),
    CINE_TEAL("Cine Teal"),
    WARM_FILM("Film Hangat"),
    NOIR("Noir B&W"),
    VIVID("Cerah");

    fun toColorMatrix(): ColorMatrix? = when (this) {
        ORIGINAL -> null
        GOLDEN_HOUR -> ColorMatrix(
            floatArrayOf(
                1.14f, 0.05f, 0f, 0f, 12f,
                0.03f, 1.02f, 0f, 0f, 4f,
                0f, 0f, 0.84f, 0f, -8f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        CINE_TEAL -> ColorMatrix(
            floatArrayOf(
                0.92f, 0.0f, 0.04f, 0f, -6f,
                0.04f, 1.04f, 0.06f, 0f, 2f,
                0.02f, 0.08f, 1.15f, 0f, 8f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        WARM_FILM -> {
            val sat = ColorMatrix().apply { setSaturation(0.86f) }
            val warm = ColorMatrix(
                floatArrayOf(
                    1.08f, 0f, 0f, 0f, 14f,
                    0f, 1.01f, 0f, 0f, 10f,
                    0f, 0f, 0.88f, 0f, 4f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ColorMatrix().apply { setConcat(warm, sat) }
        }
        NOIR -> {
            val bw = ColorMatrix().apply { setSaturation(0f) }
            val contrast = ColorMatrix(
                floatArrayOf(
                    1.22f, 0f, 0f, 0f, -24f,
                    0f, 1.22f, 0f, 0f, -24f,
                    0f, 0f, 1.22f, 0f, -24f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ColorMatrix().apply { setConcat(contrast, bw) }
        }
        VIVID -> {
            val sat = ColorMatrix().apply { setSaturation(1.28f) }
            val punch = ColorMatrix(
                floatArrayOf(
                    1.07f, 0f, 0f, 0f, -6f,
                    0f, 1.07f, 0f, 0f, -6f,
                    0f, 0f, 1.07f, 0f, -6f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ColorMatrix().apply { setConcat(punch, sat) }
        }
    }
}

enum class OverlayEffect(val label: String) {
    NONE("Bersih"),
    VIGNETTE("Vignette"),
    DUST_MOTES("Debu Cahaya"),
    LIGHT_LEAK("Light Leak"),
    FILM_GRAIN("Grain Film")
}

enum class EasingStyle(val label: String) {
    SMOOTH("Halus"),
    CINEMATIC("Sinematik"),
    LINEAR("Konstan");

    fun apply(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return when (this) {
            SMOOTH -> x * x * (3f - 2f * x)
            CINEMATIC -> 1f - (1f - x) * (1f - x) * (1f - x)
            LINEAR -> x
        }
    }
}

enum class AspectRatioOption(
    val label: String,
    val ratio: Float,
    val exportWidth: Int,
    val exportHeight: Int
) {
    PORTRAIT_9_16("9:16", 9f / 16f, 720, 1280),
    SQUARE_1_1("1:1", 1f, 720, 720),
    LANDSCAPE_16_9("16:9", 16f / 9f, 1280, 720)
}

enum class CaptionPosition(val label: String) {
    TOP("Atas"),
    CENTER("Tengah"),
    BOTTOM("Bawah")
}

sealed class ImageSource {
    abstract val key: String
    abstract val displayLabel: String

    data class DrawableSource(
        @param:DrawableRes val resId: Int,
        override val displayLabel: String
    ) : ImageSource() {
        override val key: String = "res:$resId"
    }

    data class UriSource(
        val uriString: String,
        override val displayLabel: String
    ) : ImageSource() {
        override val key: String = "uri:$uriString"
    }
}

data class ClipItem(
    val id: String = UUID.randomUUID().toString(),
    val source: ImageSource,
    val durationSec: Float = 3.5f,
    val motionPreset: MotionPreset = MotionPreset.KEN_BURNS,
    val motionStrength: Float = 0.72f,
    val easing: EasingStyle = EasingStyle.SMOOTH,
    val transitionOut: TransitionType = TransitionType.CROSSFADE,
    val captionText: String = ""
)

data class VideoProject(
    val title: String = "Klip Pertama",
    val clips: List<ClipItem> = emptyList(),
    val aspectRatio: AspectRatioOption = AspectRatioOption.PORTRAIT_9_16,
    val filter: FilterPreset = FilterPreset.ORIGINAL,
    val overlay: OverlayEffect = OverlayEffect.VIGNETTE,
    val transitionDurationSec: Float = 0.65f,
    val captionPosition: CaptionPosition = CaptionPosition.BOTTOM,
    val fps: Int = 24
) {
    val totalDurationMs: Long
        get() {
            if (clips.isEmpty()) return 0L
            val rawTotal = clips.sumOf { (it.durationSec * 1000f).toLong() }
            if (clips.size == 1) return rawTotal.coerceAtLeast(1000L)
            val overlapSum = clips.dropLast(1).sumOf { clip ->
                if (clip.transitionOut == TransitionType.CUT) 0L
                else (effectiveTransitionMs(clip)).toLong()
            }
            return (rawTotal - overlapSum).coerceAtLeast(1000L)
        }

    fun effectiveTransitionMs(clip: ClipItem): Float {
        if (clip.transitionOut == TransitionType.CUT) return 0f
        return (transitionDurationSec * 1000f).coerceIn(180f, (clip.durationSec * 1000f) * 0.4f)
    }

    /** Computes exact active clip, optional incoming clip, and transition blend at [timeMs]. */
    fun resolveFrameAt(timeMs: Long): TimelineFrameState {
        if (clips.isEmpty()) {
            return TimelineFrameState(
                timeMs = 0L,
                currentClipIndex = 0,
                currentLocalProgress = 0f,
                incomingClipIndex = null,
                incomingLocalProgress = 0f,
                transitionProgress = 0f,
                transitionType = TransitionType.CUT
            )
        }
        val clamped = timeMs.coerceIn(0L, totalDurationMs)
        val startTimes = LongArray(clips.size)
        var cursor = 0L
        for (i in clips.indices) {
            startTimes[i] = cursor
            val durMs = (clips[i].durationSec * 1000f).toLong().coerceAtLeast(500L)
            val overlap = if (i < clips.lastIndex) effectiveTransitionMs(clips[i]).toLong() else 0L
            cursor += (durMs - overlap)
        }

        // Check if inside a transition window between clip i and clip i+1
        for (i in 0 until clips.lastIndex) {
            val durA = (clips[i].durationSec * 1000f).toLong().coerceAtLeast(500L)
            val overlap = effectiveTransitionMs(clips[i]).toLong()
            val transStart = startTimes[i] + durA - overlap
            val transEnd = startTimes[i] + durA
            if (overlap > 0L && clamped in transStart until transEnd) {
                val p = ((clamped - transStart).toFloat() / overlap.toFloat()).coerceIn(0f, 1f)
                val durB = (clips[i + 1].durationSec * 1000f).toLong().coerceAtLeast(500L)
                return TimelineFrameState(
                    timeMs = clamped,
                    currentClipIndex = i,
                    currentLocalProgress = ((clamped - startTimes[i]).toFloat() / durA.toFloat()).coerceIn(0f, 1f),
                    incomingClipIndex = i + 1,
                    incomingLocalProgress = ((clamped - startTimes[i + 1]).toFloat() / durB.toFloat()).coerceIn(0f, 1f),
                    transitionProgress = p,
                    transitionType = clips[i].transitionOut
                )
            }
        }

        // Otherwise single active clip
        var activeIdx = clips.lastIndex
        for (i in clips.indices) {
            val dur = (clips[i].durationSec * 1000f).toLong().coerceAtLeast(500L)
            val end = startTimes[i] + dur
            if (clamped < end) {
                activeIdx = i
                break
            }
        }
        val dur = (clips[activeIdx].durationSec * 1000f).toLong().coerceAtLeast(500L)
        return TimelineFrameState(
            timeMs = clamped,
            currentClipIndex = activeIdx,
            currentLocalProgress = ((clamped - startTimes[activeIdx]).toFloat() / dur.toFloat()).coerceIn(0f, 1f),
            incomingClipIndex = null,
            incomingLocalProgress = 0f,
            transitionProgress = 0f,
            transitionType = TransitionType.CUT
        )
    }

    fun clipStartMs(index: Int): Long {
        if (index <= 0 || clips.isEmpty()) return 0L
        var cursor = 0L
        for (i in 0 until index.coerceAtMost(clips.size)) {
            val durMs = (clips[i].durationSec * 1000f).toLong().coerceAtLeast(500L)
            val overlap = if (i < clips.lastIndex) effectiveTransitionMs(clips[i]).toLong() else 0L
            cursor += (durMs - overlap)
        }
        return cursor
    }
}

data class TimelineFrameState(
    val timeMs: Long,
    val currentClipIndex: Int,
    val currentLocalProgress: Float,
    val incomingClipIndex: Int?,
    val incomingLocalProgress: Float,
    val transitionProgress: Float,
    val transitionType: TransitionType
)

data class VideoTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    @param:DrawableRes val previewResId: Int,
    val aspectRatio: AspectRatioOption,
    val filter: FilterPreset,
    val overlay: OverlayEffect,
    val transition: TransitionType,
    val transitionDurationSec: Float,
    val easing: EasingStyle,
    val defaultDurationSec: Float,
    val motionSequence: List<MotionPreset>,
    val sampleCaptions: List<String> = emptyList()
)

data class ExportedVideo(
    val id: String,
    val filePath: String,
    val displayName: String,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val sizeBytes: Long,
    val createdAtMs: Long,
    val gallerySaved: Boolean = false
)

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Rendering(val progress: Float, val frameIndex: Int, val totalFrames: Int) : ExportUiState
    data class Success(val video: ExportedVideo) : ExportUiState
    data class Error(val message: String) : ExportUiState
}
