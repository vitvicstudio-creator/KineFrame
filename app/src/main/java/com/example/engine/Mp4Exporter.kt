package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.model.ExportedVideo
import com.example.model.VideoProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.ceil

/**
 * Real on-device H.264 MP4 exporter using MediaCodec + MediaMuxer with pure Bitmap/YUV420 feeding
 * (zero EGL dependency for maximum stability across physical devices and emulators).
 */
class Mp4Exporter(
    private val context: Context,
    private val bitmapLoader: BitmapLoader
) {
    suspend fun export(
        project: VideoProject,
        onProgress: (progress: Float, frameIndex: Int, totalFrames: Int) -> Unit
    ): ExportedVideo = withContext(Dispatchers.Default) {
        require(project.clips.isNotEmpty()) { "Tambahkan minimal 1 foto sebelum mengekspor." }

        val width = project.aspectRatio.exportWidth
        val height = project.aspectRatio.exportHeight
        val fps = project.fps.coerceIn(15, 30)
        val totalDurationMs = project.totalDurationMs.coerceAtLeast(1000L)
        val totalFrames = ceil((totalDurationMs / 1000.0) * fps).toInt().coerceAtLeast(fps)
        val frameDurationUs = 1_000_000L / fps

        // Pre-decode all clip bitmaps once so export loop is fast and deterministic
        val bitmaps = project.clips.associate { clip ->
            clip.id to bitmapLoader.loadBitmap(clip.source, maxDim = 1280)
        }

        val videosDir = File(context.filesDir, "videos").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val displayName = "KineFrame_$stamp.mp4"
        val outFile = File(videosDir, displayName)

        val encoderName = findAvcEncoderName()
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(
                MediaFormat.KEY_COLOR_FORMAT,
                MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible
            )
            setInteger(MediaFormat.KEY_BIT_RATE, 3_600_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val encoder = if (encoderName != null) {
            MediaCodec.createByCodecName(encoderName)
        } else {
            MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        }

        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1
        var frameBitmap: Bitmap? = null
        var argbBuffer: IntArray? = null

        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bufferInfo = MediaCodec.BufferInfo()

            frameBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(frameBitmap)
            argbBuffer = IntArray(width * height)

            for (frameIdx in 0 until totalFrames) {
                currentCoroutineContext().ensureActive()

                val timeMs = ((frameIdx * 1000L) / fps).coerceAtMost(totalDurationMs)
                FrameRenderer.drawFrame(
                    canvas = canvas,
                    width = width,
                    height = height,
                    project = project,
                    timeMs = timeMs,
                    bitmapProvider = { clip -> bitmaps[clip.id] }
                )

                val inputIndex = encoder.dequeueInputBuffer(15_000L)
                if (inputIndex >= 0) {
                    val ptsUs = frameIdx * frameDurationUs
                    val inputImage = try {
                        encoder.getInputImage(inputIndex)
                    } catch (_: Throwable) {
                        null
                    }

                    frameBitmap.getPixels(argbBuffer, 0, width, 0, 0, width, height)

                    if (inputImage != null) {
                        fillYuvImage(inputImage, argbBuffer, width, height)
                        encoder.queueInputBuffer(
                            inputIndex,
                            0,
                            (width * height * 3) / 2,
                            ptsUs,
                            0
                        )
                    } else {
                        val buf = encoder.getInputBuffer(inputIndex)
                        if (buf != null) {
                            buf.clear()
                            val yuv = argbToNv12(argbBuffer, width, height)
                            val putLen = minOf(buf.remaining(), yuv.size)
                            buf.put(yuv, 0, putLen)
                            encoder.queueInputBuffer(inputIndex, 0, putLen, ptsUs, 0)
                        }
                    }
                }

                drainEncoder(
                    encoder = encoder,
                    muxer = muxer,
                    bufferInfo = bufferInfo,
                    endOfStream = false,
                    onTrackReady = { idx ->
                        trackIndex = idx
                        muxerStarted = true
                    },
                    getTrackIndex = { trackIndex },
                    isMuxerStarted = { muxerStarted }
                )

                val progress = ((frameIdx + 1).toFloat() / totalFrames.toFloat()).coerceIn(0f, 1f)
                onProgress(progress, frameIdx + 1, totalFrames)
            }

            // Signal EOS cleanly
            val eosIndex = encoder.dequeueInputBuffer(15_000L)
            if (eosIndex >= 0) {
                encoder.queueInputBuffer(
                    eosIndex,
                    0,
                    0,
                    totalFrames * frameDurationUs,
                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                )
            }

            drainEncoder(
                encoder = encoder,
                muxer = muxer,
                bufferInfo = bufferInfo,
                endOfStream = true,
                onTrackReady = { idx ->
                    trackIndex = idx
                    muxerStarted = true
                },
                getTrackIndex = { trackIndex },
                isMuxerStarted = { muxerStarted }
            )
        } catch (t: Throwable) {
            if (outFile.exists()) outFile.delete()
            throw t
        } finally {
            try {
                encoder.stop()
            } catch (_: Throwable) {
            }
            try {
                encoder.release()
            } catch (_: Throwable) {
            }
            if (muxer != null) {
                try {
                    if (muxerStarted) muxer.stop()
                } catch (_: Throwable) {
                }
                try {
                    muxer.release()
                } catch (_: Throwable) {
                }
            }
            frameBitmap?.recycle()
        }

        val gallerySaved = copyToMediaStoreMovies(outFile, displayName, totalDurationMs, width, height)

        ExportedVideo(
            id = UUID.randomUUID().toString(),
            filePath = outFile.absolutePath,
            displayName = displayName,
            width = width,
            height = height,
            durationMs = totalDurationMs,
            sizeBytes = outFile.length(),
            createdAtMs = System.currentTimeMillis(),
            gallerySaved = gallerySaved
        )
    }

    private fun drainEncoder(
        encoder: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        endOfStream: Boolean,
        onTrackReady: (Int) -> Unit,
        getTrackIndex: () -> Int,
        isMuxerStarted: () -> Boolean
    ) {
        var safetyLoops = 0
        while (safetyLoops < 200) {
            safetyLoops++
            val outputIndex = encoder.dequeueOutputBuffer(bufferInfo, if (endOfStream) 15_000L else 0L)
            when {
                outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) break
                }
                outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!isMuxerStarted()) {
                        val newFormat = encoder.outputFormat
                        val idx = muxer.addTrack(newFormat)
                        muxer.start()
                        onTrackReady(idx)
                    }
                }
                outputIndex >= 0 -> {
                    val encodedData = encoder.getOutputBuffer(outputIndex)
                    if (encodedData != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        if (bufferInfo.size > 0 && isMuxerStarted()) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(getTrackIndex(), encodedData, bufferInfo)
                        }
                    }
                    encoder.releaseOutputBuffer(outputIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                }
            }
        }
    }

    private fun findAvcEncoderName(): String? {
        val list = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
        for (info in list) {
            if (!info.isEncoder) continue
            if (info.supportedTypes.any { it.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true) }) {
                val caps = try {
                    info.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC)
                } catch (_: Throwable) {
                    continue
                }
                if (caps.colorFormats.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)) {
                    return info.name
                }
            }
        }
        return null
    }

    private fun fillYuvImage(image: Image, argb: IntArray, width: Int, height: Int) {
        val planes = image.planes
        val yPlane = planes[0]
        val uPlane = planes[1]
        val vPlane = planes[2]

        val yBuf = yPlane.buffer
        val uBuf = uPlane.buffer
        val vBuf = vPlane.buffer

        val yRowStride = yPlane.rowStride
        val yPixStride = yPlane.pixelStride
        val uRowStride = uPlane.rowStride
        val uPixStride = uPlane.pixelStride
        val vRowStride = vPlane.rowStride
        val vPixStride = vPlane.pixelStride

        val yBase = yBuf.position()
        val uBase = uBuf.position()
        val vBase = vBuf.position()

        for (j in 0 until height) {
            val rowOffset = j * width
            val yRowOffset = yBase + j * yRowStride
            val uvRow = j shr 1
            val uRowOffset = uBase + uvRow * uRowStride
            val vRowOffset = vBase + uvRow * vRowStride

            for (i in 0 until width) {
                val c = argb[rowOffset + i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF

                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                val yIdx = yRowOffset + i * yPixStride
                if (yIdx < yBuf.limit()) {
                    yBuf.put(yIdx, y.coerceIn(16, 235).toByte())
                }

                if ((j and 1) == 0 && (i and 1) == 0) {
                    val uvCol = i shr 1
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    val uIdx = uRowOffset + uvCol * uPixStride
                    val vIdx = vRowOffset + uvCol * vPixStride
                    if (uIdx < uBuf.limit()) uBuf.put(uIdx, u.coerceIn(16, 240).toByte())
                    if (vIdx < vBuf.limit()) vBuf.put(vIdx, v.coerceIn(16, 240).toByte())
                }
            }
        }
    }

    private fun argbToNv12(argb: IntArray, width: Int, height: Int): ByteArray {
        val frameSize = width * height
        val yuv = ByteArray(frameSize + frameSize / 2)
        var yIndex = 0
        var uvIndex = frameSize
        for (j in 0 until height) {
            for (i in 0 until width) {
                val c = argb[j * width + i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yuv[yIndex++] = y.coerceIn(16, 235).toByte()
                if ((j and 1) == 0 && (i and 1) == 0) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    yuv[uvIndex++] = u.coerceIn(16, 240).toByte()
                    yuv[uvIndex++] = v.coerceIn(16, 240).toByte()
                }
            }
        }
        return yuv
    }

    private fun copyToMediaStoreMovies(
        source: File,
        displayName: String,
        durationMs: Long,
        width: Int,
        height: Int
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return try {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/KineFrame")
                put(MediaStore.Video.Media.DURATION, durationMs)
                put(MediaStore.Video.Media.WIDTH, width)
                put(MediaStore.Video.Media.HEIGHT, height)
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(source).use { input ->
                    input.copyTo(out)
                }
            } ?: return false
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
