package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.LruCache
import com.example.model.ImageSource
import kotlin.math.max

/**
 * Memory-safe, EXIF-aware bitmap loader with LRU cache shared by preview and MP4 exporter.
 */
class BitmapLoader(private val context: Context) {
    private val maxCacheBytes = (Runtime.getRuntime().maxMemory() / 10L).coerceAtMost(40L * 1024L * 1024L).toInt()
    private val cache = object : LruCache<String, Bitmap>(maxCacheBytes.coerceAtLeast(8 * 1024 * 1024)) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun loadBitmap(source: ImageSource, maxDim: Int = 1280): Bitmap? {
        val cacheKey = "${source.key}@$maxDim"
        cache.get(cacheKey)?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        val decoded = when (source) {
            is ImageSource.DrawableSource -> decodeDrawable(source.resId, maxDim)
            is ImageSource.UriSource -> decodeUri(Uri.parse(source.uriString), maxDim)
        }
        if (decoded != null) {
            val safe = if (decoded.config == Bitmap.Config.ARGB_8888 && !decoded.isHardwareCompat()) {
                decoded
            } else {
                decoded.copy(Bitmap.Config.ARGB_8888, false) ?: decoded
            }
            cache.put(cacheKey, safe)
            return safe
        }
        return null
    }

    private fun Bitmap.isHardwareCompat(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && config == Bitmap.Config.HARDWARE

    private fun decodeDrawable(resId: Int, maxDim: Int): Bitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeResource(context.resources, resId, opts)
    } catch (_: Throwable) {
        null
    }

    private fun decodeUri(uri: Uri, maxDim: Int): Bitmap? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val src = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val largest = max(w, h)
                if (largest > maxDim) {
                    val scale = maxDim.toFloat() / largest.toFloat()
                    decoder.setTargetSize(
                        (w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        }
    } catch (_: Throwable) {
        null
    }

    private fun calculateInSampleSize(outWidth: Int, outHeight: Int, maxDim: Int): Int {
        var sample = 1
        var longest = max(outWidth, outHeight)
        while (longest / 2 >= maxDim) {
            longest /= 2
            sample *= 2
        }
        return sample
    }
}
