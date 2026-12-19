package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import androidx.core.content.FileProvider
import com.example.model.ExportedVideo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class ExportLibraryRepository(private val context: Context) {

    private val videosDir: File
        get() = File(context.filesDir, "videos").apply { mkdirs() }

    suspend fun loadVideos(): List<ExportedVideo> = withContext(Dispatchers.IO) {
        val files = videosDir.listFiles { file ->
            file.isFile && file.extension.equals("mp4", ignoreCase = true) && file.length() > 0L
        } ?: return@withContext emptyList()

        files.sortedByDescending { it.lastModified() }.map { file ->
            var w = 0
            var h = 0
            var dur = 0L
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            } catch (_: Throwable) {
            } finally {
                try {
                    retriever.release()
                } catch (_: Throwable) {
                }
            }
            ExportedVideo(
                id = file.name,
                filePath = file.absolutePath,
                displayName = file.name,
                width = w,
                height = h,
                durationMs = dur,
                sizeBytes = file.length(),
                createdAtMs = file.lastModified(),
                gallerySaved = false
            )
        }
    }

    suspend fun extractThumbnail(filePath: String): Bitmap? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(filePath)
            retriever.getFrameAtTime(300_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
        } catch (_: Throwable) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Throwable) {
            }
        }
    }

    fun deleteVideo(video: ExportedVideo): Boolean {
        val f = File(video.filePath)
        return f.exists() && f.delete()
    }

    fun buildShareIntent(video: ExportedVideo): Intent? {
        val file = File(video.filePath)
        if (!file.exists()) return null
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
