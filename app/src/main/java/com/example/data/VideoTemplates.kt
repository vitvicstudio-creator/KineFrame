package com.example.data

import com.example.R
import com.example.model.AspectRatioOption
import com.example.model.ClipItem
import com.example.model.EasingStyle
import com.example.model.FilterPreset
import com.example.model.ImageSource
import com.example.model.MotionPreset
import com.example.model.OverlayEffect
import com.example.model.TransitionType
import com.example.model.VideoProject
import com.example.model.VideoTemplate

object VideoTemplates {
    fun createStarterProject(): VideoProject = VideoProject(
        title = "Jejak Sinematik",
        aspectRatio = AspectRatioOption.PORTRAIT_9_16,
        filter = FilterPreset.ORIGINAL,
        overlay = OverlayEffect.DUST_MOTES,
        transitionDurationSec = 0.7f,
        clips = listOf(
            ClipItem(
                source = ImageSource.DrawableSource(R.drawable.img_sample_sunset_1797633662811, "Tebing Senja"),
                durationSec = 3.5f,
                motionPreset = MotionPreset.ZOOM_IN,
                motionStrength = 0.78f,
                easing = EasingStyle.SMOOTH,
                transitionOut = TransitionType.CROSSFADE,
                captionText = "Senja di tepi samudra"
            ),
            ClipItem(
                source = ImageSource.DrawableSource(R.drawable.img_sample_tokyo_1797633664068, "Lorong Malam"),
                durationSec = 3.5f,
                motionPreset = MotionPreset.TILT_UP,
                motionStrength = 0.74f,
                easing = EasingStyle.CINEMATIC,
                transitionOut = TransitionType.ZOOM_DISSOLVE,
                captionText = "Cahaya kota setelah hujan"
            ),
            ClipItem(
                source = ImageSource.DrawableSource(R.drawable.img_sample_alpine_1797633663800, "Danau Alpen"),
                durationSec = 3.8f,
                motionPreset = MotionPreset.ZOOM_OUT,
                motionStrength = 0.70f,
                easing = EasingStyle.SMOOTH,
                transitionOut = TransitionType.CROSSFADE,
                captionText = "Pagi tenang di puncak"
            )
        )
    )

    val allTemplates: List<VideoTemplate> = listOf(
        VideoTemplate(
            id = "golden_reel",
            title = "Golden Travel Reel",
            subtitle = "Zoom lambat hangat dengan debu cahaya dan transisi fade lembut.",
            badge = "9:16 REEL",
            previewResId = R.drawable.img_sample_sunset_1797633662811,
            aspectRatio = AspectRatioOption.PORTRAIT_9_16,
            filter = FilterPreset.GOLDEN_HOUR,
            overlay = OverlayEffect.LIGHT_LEAK,
            transition = TransitionType.CROSSFADE,
            transitionDurationSec = 0.8f,
            easing = EasingStyle.SMOOTH,
            defaultDurationSec = 3.6f,
            motionSequence = listOf(MotionPreset.KEN_BURNS, MotionPreset.ZOOM_IN, MotionPreset.ZOOM_OUT),
            sampleCaptions = listOf("Menyimpan cahaya sore", "Setiap sudut punya cerita", "Kembali ke alam")
        ),
        VideoTemplate(
            id = "neon_pulse",
            title = "Night Neon Pulse",
            subtitle = "Nuansa teal kontras dengan gerakan slide dinamis ala film malam.",
            badge = "CINEMATIC",
            previewResId = R.drawable.img_sample_tokyo_1797633664068,
            aspectRatio = AspectRatioOption.PORTRAIT_9_16,
            filter = FilterPreset.CINE_TEAL,
            overlay = OverlayEffect.VIGNETTE,
            transition = TransitionType.SLIDE_LEFT,
            transitionDurationSec = 0.55f,
            easing = EasingStyle.CINEMATIC,
            defaultDurationSec = 2.8f,
            motionSequence = listOf(MotionPreset.PAN_RIGHT, MotionPreset.TILT_UP, MotionPreset.PULSE),
            sampleCaptions = listOf("Malam yang tak pernah tidur", "Jejak lampu neon", "Ritme kota")
        ),
        VideoTemplate(
            id = "alpine_story",
            title = "Calm Landscape",
            subtitle = "Gerakan pan lebar yang menenangkan dengan partikel cahaya halus.",
            badge = "16:9 WIDE",
            previewResId = R.drawable.img_sample_alpine_1797633663800,
            aspectRatio = AspectRatioOption.LANDSCAPE_16_9,
            filter = FilterPreset.VIVID,
            overlay = OverlayEffect.DUST_MOTES,
            transition = TransitionType.ZOOM_DISSOLVE,
            transitionDurationSec = 0.75f,
            easing = EasingStyle.SMOOTH,
            defaultDurationSec = 4.0f,
            motionSequence = listOf(MotionPreset.PAN_LEFT, MotionPreset.ZOOM_OUT, MotionPreset.TILT_DOWN),
            sampleCaptions = listOf("Napas pagi", "Di atas awan")
        ),
        VideoTemplate(
            id = "vintage_film",
            title = "Vintage Memory",
            subtitle = "Tone film analog hangat lengkap dengan grain dan dip-to-black.",
            badge = "ANALOG",
            previewResId = R.drawable.img_sample_sunset_1797633662811,
            aspectRatio = AspectRatioOption.SQUARE_1_1,
            filter = FilterPreset.WARM_FILM,
            overlay = OverlayEffect.FILM_GRAIN,
            transition = TransitionType.DIP_BLACK,
            transitionDurationSec = 0.65f,
            easing = EasingStyle.LINEAR,
            defaultDurationSec = 3.2f,
            motionSequence = listOf(MotionPreset.ZOOM_OUT, MotionPreset.KEN_BURNS, MotionPreset.ZOOM_IN),
            sampleCaptions = listOf("Arsip kenangan", "Waktu berhenti sejenak")
        ),
        VideoTemplate(
            id = "noir_drama",
            title = "Noir Monochrome",
            subtitle = "Hitam-putih dramatis dengan vignette pekat dan zoom sinematik.",
            badge = "DRAMATIC",
            previewResId = R.drawable.img_sample_tokyo_1797633664068,
            aspectRatio = AspectRatioOption.PORTRAIT_9_16,
            filter = FilterPreset.NOIR,
            overlay = OverlayEffect.VIGNETTE,
            transition = TransitionType.DIP_BLACK,
            transitionDurationSec = 0.7f,
            easing = EasingStyle.CINEMATIC,
            defaultDurationSec = 3.8f,
            motionSequence = listOf(MotionPreset.ZOOM_IN, MotionPreset.TILT_DOWN, MotionPreset.ZOOM_OUT),
            sampleCaptions = listOf("Bayang dan cahaya", "Cerita tanpa suara")
        ),
        VideoTemplate(
            id = "quick_reveal",
            title = "Fast Square Showcase",
            subtitle = "Tempo cepat 2.2 detik per foto cocok untuk katalog atau highlight.",
            badge = "1:1 FAST",
            previewResId = R.drawable.img_sample_alpine_1797633663800,
            aspectRatio = AspectRatioOption.SQUARE_1_1,
            filter = FilterPreset.VIVID,
            overlay = OverlayEffect.NONE,
            transition = TransitionType.SLIDE_LEFT,
            transitionDurationSec = 0.4f,
            easing = EasingStyle.CINEMATIC,
            defaultDurationSec = 2.2f,
            motionSequence = listOf(MotionPreset.PULSE, MotionPreset.PAN_RIGHT, MotionPreset.ZOOM_IN),
            sampleCaptions = listOf("Sorotan hari ini", "Detail terbaik")
        )
    )
}
