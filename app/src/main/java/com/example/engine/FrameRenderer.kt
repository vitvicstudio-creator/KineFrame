package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.model.CaptionPosition
import com.example.model.ClipItem
import com.example.model.FilterPreset
import com.example.model.MotionPreset
import com.example.model.OverlayEffect
import com.example.model.TransitionType
import com.example.model.VideoProject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Shared pure-Canvas frame renderer used by BOTH live Compose preview and on-device MP4 export,
 * ensuring the exported video matches the studio preview pixel-for-pixel.
 */
object FrameRenderer {

    private data class DustMote(
        val seedX: Float,
        val seedY: Float,
        val speedY: Float,
        val driftAmp: Float,
        val radiusFraction: Float,
        val alpha: Float,
        val phase: Float
    )

    private val dustMotes: List<DustMote> = List(26) { idx ->
        val f = idx * 1.618034f
        DustMote(
            seedX = (f * 3.17f) % 1f,
            seedY = (f * 5.23f) % 1f,
            speedY = 0.03f + ((idx * 17) % 10) * 0.008f,
            driftAmp = 0.015f + ((idx * 7) % 5) * 0.009f,
            radiusFraction = 0.004f + ((idx * 11) % 6) * 0.0022f,
            alpha = 0.16f + ((idx * 13) % 7) * 0.045f,
            phase = idx * 0.9f
        )
    }

    fun drawFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        project: VideoProject,
        timeMs: Long,
        bitmapProvider: (ClipItem) -> Bitmap?
    ) {
        if (width <= 0 || height <= 0) return

        // Base dark studio backdrop
        canvas.drawColor(Color.rgb(14, 14, 18))

        if (project.clips.isEmpty()) return

        val state = project.resolveFrameAt(timeMs)
        val clipA = project.clips.getOrNull(state.currentClipIndex) ?: return
        val bitmapA = bitmapProvider(clipA)

        val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            val matrix = project.filter.toColorMatrix()
            if (matrix != null) {
                colorFilter = ColorMatrixColorFilter(matrix)
            }
        }

        val incomingIdx = state.incomingClipIndex
        if (incomingIdx != null && state.transitionType != TransitionType.CUT) {
            val clipB = project.clips.getOrNull(incomingIdx)
            val bitmapB = clipB?.let(bitmapProvider)
            val rawT = state.transitionProgress.coerceIn(0f, 1f)
            val smoothT = rawT * rawT * (3f - 2f * rawT)

            when (state.transitionType) {
                TransitionType.CROSSFADE -> {
                    if (bitmapA != null) {
                        imagePaint.alpha = ((1f - smoothT * 0.2f) * 255f).toInt().coerceIn(0, 255)
                        drawAnimatedClip(canvas, width, height, bitmapA, clipA, state.currentLocalProgress, imagePaint)
                    }
                    if (bitmapB != null && clipB != null) {
                        imagePaint.alpha = (smoothT * 255f).toInt().coerceIn(0, 255)
                        drawAnimatedClip(canvas, width, height, bitmapB, clipB, state.incomingLocalProgress, imagePaint)
                    }
                }
                TransitionType.SLIDE_LEFT -> {
                    val shift = smoothT * width
                    if (bitmapA != null) {
                        canvas.save()
                        canvas.translate(-shift, 0f)
                        imagePaint.alpha = 255
                        drawAnimatedClip(canvas, width, height, bitmapA, clipA, state.currentLocalProgress, imagePaint)
                        canvas.restore()
                    }
                    if (bitmapB != null && clipB != null) {
                        canvas.save()
                        canvas.translate(width - shift, 0f)
                        imagePaint.alpha = 255
                        drawAnimatedClip(canvas, width, height, bitmapB, clipB, state.incomingLocalProgress, imagePaint)
                        canvas.restore()
                    }
                }
                TransitionType.ZOOM_DISSOLVE -> {
                    if (bitmapA != null) {
                        canvas.save()
                        val sA = 1f + smoothT * 0.16f
                        canvas.scale(sA, sA, width * 0.5f, height * 0.5f)
                        imagePaint.alpha = ((1f - smoothT) * 255f).toInt().coerceIn(0, 255)
                        drawAnimatedClip(canvas, width, height, bitmapA, clipA, state.currentLocalProgress, imagePaint)
                        canvas.restore()
                    }
                    if (bitmapB != null && clipB != null) {
                        canvas.save()
                        val sB = 1.16f - smoothT * 0.16f
                        canvas.scale(sB, sB, width * 0.5f, height * 0.5f)
                        imagePaint.alpha = (smoothT * 255f).toInt().coerceIn(0, 255)
                        drawAnimatedClip(canvas, width, height, bitmapB, clipB, state.incomingLocalProgress, imagePaint)
                        canvas.restore()
                    }
                }
                TransitionType.DIP_BLACK -> {
                    if (smoothT < 0.5f) {
                        val fadeOut = 1f - smoothT * 2f
                        if (bitmapA != null) {
                            imagePaint.alpha = (fadeOut * 255f).toInt().coerceIn(0, 255)
                            drawAnimatedClip(canvas, width, height, bitmapA, clipA, state.currentLocalProgress, imagePaint)
                        }
                    } else {
                        val fadeIn = (smoothT - 0.5f) * 2f
                        if (bitmapB != null && clipB != null) {
                            imagePaint.alpha = (fadeIn * 255f).toInt().coerceIn(0, 255)
                            drawAnimatedClip(canvas, width, height, bitmapB, clipB, state.incomingLocalProgress, imagePaint)
                        }
                    }
                }
                TransitionType.CUT -> {
                    if (bitmapA != null) {
                        imagePaint.alpha = 255
                        drawAnimatedClip(canvas, width, height, bitmapA, clipA, state.currentLocalProgress, imagePaint)
                    }
                }
            }

            // Atmospheric overlay across transition frame
            drawOverlay(canvas, width, height, project.overlay, timeMs / 1000f)

            // Crossfade captions cleanly
            if (smoothT < 0.5f && clipA.captionText.isNotBlank()) {
                drawCaption(
                    canvas = canvas,
                    width = width,
                    height = height,
                    text = clipA.captionText,
                    position = project.captionPosition,
                    alphaMultiplier = 1f - smoothT * 2f,
                    slideFraction = 0f
                )
            } else if (smoothT >= 0.5f && clipB != null && clipB.captionText.isNotBlank()) {
                drawCaption(
                    canvas = canvas,
                    width = width,
                    height = height,
                    text = clipB.captionText,
                    position = project.captionPosition,
                    alphaMultiplier = (smoothT - 0.5f) * 2f,
                    slideFraction = 1f - ((smoothT - 0.5f) * 2f)
                )
            }
        } else {
            if (bitmapA != null) {
                imagePaint.alpha = 255
                drawAnimatedClip(canvas, width, height, bitmapA, clipA, state.currentLocalProgress, imagePaint)
            }
            drawOverlay(canvas, width, height, project.overlay, timeMs / 1000f)

            if (clipA.captionText.isNotBlank()) {
                val p = state.currentLocalProgress
                val enterAlpha = (p / 0.16f).coerceIn(0f, 1f)
                val exitAlpha = ((1f - p) / 0.14f).coerceIn(0f, 1f)
                val captionAlpha = min(enterAlpha, exitAlpha)
                val slide = (1f - enterAlpha) * 0.45f
                drawCaption(
                    canvas = canvas,
                    width = width,
                    height = height,
                    text = clipA.captionText,
                    position = project.captionPosition,
                    alphaMultiplier = captionAlpha,
                    slideFraction = slide
                )
            }
        }
    }

    private fun drawAnimatedClip(
        canvas: Canvas,
        width: Int,
        height: Int,
        bitmap: Bitmap,
        clip: ClipItem,
        rawProgress: Float,
        paint: Paint
    ) {
        val bw = bitmap.width.toFloat().coerceAtLeast(1f)
        val bh = bitmap.height.toFloat().coerceAtLeast(1f)
        val fw = width.toFloat()
        val fh = height.toFloat()

        val eased = clip.easing.apply(rawProgress)
        val strength = clip.motionStrength.coerceIn(0.15f, 1f)

        // Base center-crop scale so image always fills frame with extra headroom for motion
        val baseScale = max(fw / bw, fh / bh)
        val zoomRange = 0.22f * strength
        val panFactor = 0.085f * strength

        var scaleFactor = 1.04f
        var tx = 0f
        var ty = 0f

        when (clip.motionPreset) {
            MotionPreset.ZOOM_IN -> {
                scaleFactor = 1.02f + zoomRange * eased
            }
            MotionPreset.ZOOM_OUT -> {
                scaleFactor = 1.02f + zoomRange * (1f - eased)
            }
            MotionPreset.PAN_RIGHT -> {
                scaleFactor = 1.14f + 0.08f * strength
                tx = (-0.5f + eased) * fw * panFactor * 1.45f
            }
            MotionPreset.PAN_LEFT -> {
                scaleFactor = 1.14f + 0.08f * strength
                tx = (0.5f - eased) * fw * panFactor * 1.45f
            }
            MotionPreset.TILT_UP -> {
                scaleFactor = 1.14f + 0.08f * strength
                ty = (0.5f - eased) * fh * panFactor * 1.35f
            }
            MotionPreset.TILT_DOWN -> {
                scaleFactor = 1.14f + 0.08f * strength
                ty = (-0.5f + eased) * fh * panFactor * 1.35f
            }
            MotionPreset.KEN_BURNS -> {
                scaleFactor = 1.06f + zoomRange * 0.9f * eased
                tx = (-0.35f + eased * 0.7f) * fw * panFactor
                ty = (0.28f - eased * 0.56f) * fh * panFactor
            }
            MotionPreset.PULSE -> {
                val wave = sin(rawProgress * PI.toFloat() * 2f)
                scaleFactor = 1.06f + zoomRange * 0.35f + wave * 0.045f * strength
                tx = cos(rawProgress * PI.toFloat() * 2f) * fw * 0.014f * strength
            }
        }

        val finalScale = baseScale * scaleFactor
        val drawW = bw * finalScale
        val drawH = bh * finalScale

        // Clamp translation so edges never expose empty background
        val maxTx = max(0f, (drawW - fw) * 0.5f)
        val maxTy = max(0f, (drawH - fh) * 0.5f)
        val clampedTx = tx.coerceIn(-maxTx, maxTx)
        val clampedTy = ty.coerceIn(-maxTy, maxTy)

        val matrix = Matrix().apply {
            postScale(finalScale, finalScale)
            postTranslate(
                (fw - drawW) * 0.5f + clampedTx,
                (fh - drawH) * 0.5f + clampedTy
            )
        }

        canvas.save()
        canvas.clipRect(0, 0, width, height)
        canvas.drawBitmap(bitmap, matrix, paint)
        canvas.restore()
    }

    private fun drawOverlay(
        canvas: Canvas,
        width: Int,
        height: Int,
        overlay: OverlayEffect,
        timeSec: Float
    ) {
        val fw = width.toFloat()
        val fh = height.toFloat()
        val minDim = min(fw, fh)

        when (overlay) {
            OverlayEffect.NONE -> Unit

            OverlayEffect.VIGNETTE -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        fw * 0.5f,
                        fh * 0.5f,
                        max(fw, fh) * 0.72f,
                        intArrayOf(
                            Color.TRANSPARENT,
                            Color.argb(42, 0, 0, 0),
                            Color.argb(158, 6, 6, 10)
                        ),
                        floatArrayOf(0.45f, 0.76f, 1.0f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, fw, fh, paint)
            }

            OverlayEffect.DUST_MOTES -> {
                // Soft ambient vignette first for depth
                val vigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        fw * 0.5f,
                        fh * 0.5f,
                        max(fw, fh) * 0.75f,
                        intArrayOf(Color.TRANSPARENT, Color.argb(95, 8, 8, 12)),
                        floatArrayOf(0.55f, 1.0f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, fw, fh, vigPaint)

                val motePaint = Paint(Paint.ANTI_ALIAS_FLAG)
                for (mote in dustMotes) {
                    val yNorm = ((mote.seedY - timeSec * mote.speedY) % 1f + 1f) % 1f
                    val xNorm = mote.seedX + sin(timeSec * 0.85f + mote.phase) * mote.driftAmp
                    val cx = xNorm * fw
                    val cy = yNorm * fh
                    val r = mote.radiusFraction * minDim
                    val twinkle = 0.65f + 0.35f * sin(timeSec * 1.9f + mote.phase * 1.3f)
                    val a = (mote.alpha * twinkle * 255f).toInt().coerceIn(0, 255)
                    motePaint.shader = RadialGradient(
                        cx, cy, r * 2.2f,
                        intArrayOf(
                            Color.argb(a, 255, 232, 186),
                            Color.argb(0, 255, 210, 140)
                        ),
                        null,
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawCircle(cx, cy, r * 2.2f, motePaint)
                }
            }

            OverlayEffect.LIGHT_LEAK -> {
                val pulse = 0.7f + 0.3f * sin(timeSec * 1.15f)
                val driftX = sin(timeSec * 0.45f) * fw * 0.12f
                val leakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        fw * 0.12f + driftX,
                        fh * 0.18f,
                        max(fw, fh) * 0.78f,
                        intArrayOf(
                            Color.argb((125 * pulse).toInt(), 255, 134, 64),
                            Color.argb((68 * pulse).toInt(), 255, 190, 92),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.42f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, fw, fh, leakPaint)

                val tealKiss = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        fw * 0.92f - driftX * 0.6f,
                        fh * 0.85f,
                        max(fw, fh) * 0.56f,
                        intArrayOf(
                            Color.argb((64 * (1.3f - pulse * 0.4f)).toInt(), 46, 216, 195),
                            Color.TRANSPARENT
                        ),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, fw, fh, tealKiss)
            }

            OverlayEffect.FILM_GRAIN -> {
                // Warm cinema edge fade + subtle deterministic speckles
                val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, fh,
                        intArrayOf(
                            Color.argb(65, 18, 12, 8),
                            Color.TRANSPARENT,
                            Color.TRANSPARENT,
                            Color.argb(85, 18, 12, 8)
                        ),
                        floatArrayOf(0f, 0.22f, 0.78f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, fw, fh, edgePaint)

                val frameSeed = (timeSec * 12f).toInt()
                val grainPaint = Paint().apply {
                    strokeWidth = max(1f, minDim * 0.0022f)
                }
                var h = frameSeed * 374761393 + 668265263
                for (i in 0 until 130) {
                    h = (h xor (h shr 13)) * 1274126177
                    val rx = ((h and 0x7FFF).toFloat() / 32767f) * fw
                    h = (h xor (h shr 11)) * 1103515245
                    val ry = ((h and 0x7FFF).toFloat() / 32767f) * fh
                    val bright = (i and 1) == 0
                    grainPaint.color = if (bright) {
                        Color.argb(28, 255, 245, 230)
                    } else {
                        Color.argb(30, 12, 10, 8)
                    }
                    canvas.drawPoint(rx, ry, grainPaint)
                }
            }
        }
    }

    private fun drawCaption(
        canvas: Canvas,
        width: Int,
        height: Int,
        text: String,
        position: CaptionPosition,
        alphaMultiplier: Float,
        slideFraction: Float
    ) {
        val clean = text.trim()
        if (clean.isEmpty() || alphaMultiplier <= 0.01f) return

        val fw = width.toFloat()
        val fh = height.toFloat()
        val minDim = min(fw, fh)
        val textSizePx = (minDim * 0.048f).coerceIn(14f, 52f)
        val padH = textSizePx * 0.72f
        val padV = textSizePx * 0.36f
        val maxTextWidth = (fw * 0.80f).toInt().coerceAtLeast(100)

        val alpha = (alphaMultiplier * 255f).toInt().coerceIn(0, 255)
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, 248, 247, 252)
            textSize = textSizePx
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(textSizePx * 0.18f, 0f, textSizePx * 0.06f, Color.argb((alpha * 0.65f).toInt(), 0, 0, 0))
        }

        val layout = StaticLayout.Builder
            .obtain(clean, 0, clean.length, textPaint, maxTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .build()

        var maxLineW = 0f
        for (i in 0 until layout.lineCount) {
            maxLineW = max(maxLineW, layout.getLineWidth(i))
        }
        val boxW = maxLineW + padH * 2f
        val boxH = layout.height + padV * 2f
        val slideOffset = slideFraction * textSizePx * 0.8f

        val baseTop = when (position) {
            CaptionPosition.TOP -> fh * 0.11f
            CaptionPosition.CENTER -> (fh - boxH) * 0.5f
            CaptionPosition.BOTTOM -> fh - boxH - fh * 0.115f
        } + slideOffset

        val left = (fw - boxW) * 0.5f
        val rect = RectF(left, baseTop, left + boxW, baseTop + boxH)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alpha * 0.54f).toInt(), 12, 12, 18)
        }
        val radius = min(boxH * 0.36f, textSizePx * 0.65f)
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        // Subtle warm accent underline for editorial polish
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alpha * 0.85f).toInt(), 255, 122, 61)
        }
        val barW = min(boxW * 0.38f, textSizePx * 2.4f)
        val barTop = baseTop + boxH - max(2f, textSizePx * 0.11f)
        canvas.drawRoundRect(
            RectF((fw - barW) * 0.5f, barTop, (fw + barW) * 0.5f, barTop + max(2f, textSizePx * 0.1f)),
            4f, 4f, accentPaint
        )

        canvas.save()
        canvas.translate((fw - maxTextWidth) * 0.5f, baseTop + padV)
        layout.draw(canvas)
        canvas.restore()
    }
}
