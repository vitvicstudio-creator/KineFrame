package com.example.data

import com.example.model.EasingStyle
import com.example.model.FilterPreset
import com.example.model.MotionPreset
import com.example.model.OverlayEffect
import com.example.model.TransitionType

data class AiMotionSuggestion(
    val id: String,
    val title: String,
    val rationale: String,
    val motionPreset: MotionPreset,
    val filter: FilterPreset,
    val overlay: OverlayEffect,
    val transition: TransitionType,
    val easing: EasingStyle,
    val recommendedDurationSec: Float,
    val suggestedCaption: String,
    val isPlaceholder: Boolean = true
)

/**
 * Single abstraction for AI Motion Director suggestions.
 * Currently backed by [PlaceholderAiMotionRepository] because Firebase setup was declined.
 */
interface AiMotionRepository {
    val requiresFirebaseSetup: Boolean
    suspend fun suggestDirections(clipCount: Int, activeClipLabel: String): List<AiMotionSuggestion>
}

class PlaceholderAiMotionRepository : AiMotionRepository {
    override val requiresFirebaseSetup: Boolean = true

    override suspend fun suggestDirections(
        clipCount: Int,
        activeClipLabel: String
    ): List<AiMotionSuggestion> {
        val labelHint = activeClipLabel.ifBlank { "fotomu" }
        return listOf(
            AiMotionSuggestion(
                id = "sample_golden",
                title = "Contoh: Gerakan Senja Sinematik",
                rationale = "Saran bawaan untuk \"$labelHint\" ($clipCount klip): drift pelan dan cahaya hangat memberi kesan tenang.",
                motionPreset = MotionPreset.KEN_BURNS,
                filter = FilterPreset.GOLDEN_HOUR,
                overlay = OverlayEffect.LIGHT_LEAK,
                transition = TransitionType.CROSSFADE,
                easing = EasingStyle.SMOOTH,
                recommendedDurationSec = 3.8f,
                suggestedCaption = "Momen hangat yang selalu dikenang",
                isPlaceholder = true
            ),
            AiMotionSuggestion(
                id = "sample_moody",
                title = "Contoh: Tilt Malam Atmosferik",
                rationale = "Saran bawaan: gerakan naik halus memadukan nuansa teal agar kedalaman visual lebih terasa.",
                motionPreset = MotionPreset.TILT_UP,
                filter = FilterPreset.CINE_TEAL,
                overlay = OverlayEffect.DUST_MOTES,
                transition = TransitionType.ZOOM_DISSOLVE,
                easing = EasingStyle.CINEMATIC,
                recommendedDurationSec = 3.2f,
                suggestedCaption = "Di balik cahaya senja",
                isPlaceholder = true
            ),
            AiMotionSuggestion(
                id = "sample_punch",
                title = "Contoh: Reveal Cepat Dinamis",
                rationale = "Saran bawaan: zoom masuk bertempo cepat cocok untuk reel vertikal atau highlight singkat.",
                motionPreset = MotionPreset.ZOOM_IN,
                filter = FilterPreset.VIVID,
                overlay = OverlayEffect.VIGNETTE,
                transition = TransitionType.SLIDE_LEFT,
                easing = EasingStyle.CINEMATIC,
                recommendedDurationSec = 2.4f,
                suggestedCaption = "Sorotan terbaik hari ini",
                isPlaceholder = true
            )
        )
    }
}
