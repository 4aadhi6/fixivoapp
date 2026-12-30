package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

data class ProcessedDocumentImage(
    val analysisBitmap: Bitmap,
    val thumbnailBase64: String
)

object ImageUtils {
    private const val MAX_ANALYSIS_DIMENSION = 1280
    private const val MAX_THUMBNAIL_DIMENSION = 480
    private const val MAX_SOURCE_DIMENSION = 16_000
    private const val MAX_THUMBNAIL_BASE64_CHARS = 180_000

    suspend fun loadAndPrepareDocument(
        context: Context,
        uri: Uri
    ): Result<ProcessedDocumentImage> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri)
            require(mimeType == null || mimeType.startsWith("image/")) {
                "Please select a valid image file (JPEG, PNG, or WebP)."
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: error("Could not read selected image.")

            require(
                bounds.outWidth in 1..MAX_SOURCE_DIMENSION &&
                    bounds.outHeight in 1..MAX_SOURCE_DIMENSION
            ) {
                "Selected image dimensions are unsupported or corrupted."
            }

            val maxDim = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (maxDim / sampleSize > MAX_ANALYSIS_DIMENSION * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: error("Could not decode image bitmap.")

            val analysisBitmap = scaleDown(rawBitmap, MAX_ANALYSIS_DIMENSION)
            if (analysisBitmap !== rawBitmap) {
                rawBitmap.recycle()
            }
            val thumbnailBitmap = scaleDown(analysisBitmap, MAX_THUMBNAIL_DIMENSION)
            val base64 = compressToBoundedBase64(thumbnailBitmap)
            if (thumbnailBitmap !== analysisBitmap) {
                thumbnailBitmap.recycle()
            }
            ProcessedDocumentImage(
                analysisBitmap = analysisBitmap,
                thumbnailBase64 = base64
            )
        }
    }

    fun decodeBase64Thumbnail(base64: String?): Bitmap? {
        if (base64.isNullOrBlank() || base64.length > 250_000) return null
        return try {
            val bytes = Base64.decode(base64, Base64.NO_WRAP)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDown(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val longest = max(width, height)
        if (longest <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / longest.toFloat()
        val newWidth = (width * ratio).roundToInt().coerceAtLeast(1)
        val newHeight = (height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    private fun compressToBoundedBase64(initialBitmap: Bitmap): String {
        var current = initialBitmap
        var ownsCurrent = false
        val baos = ByteArrayOutputStream()
        try {
            var targetDim = max(current.width, current.height)
            while (targetDim >= 120) {
                var quality = 70
                while (quality >= 25) {
                    baos.reset()
                    current.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                    val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                    if (encoded.length <= MAX_THUMBNAIL_BASE64_CHARS) {
                        return encoded
                    }
                    quality -= 15
                }
                targetDim = (targetDim * 0.7f).roundToInt()
                val next = scaleDown(current, targetDim)
                if (next === current) break
                if (ownsCurrent) current.recycle()
                current = next
                ownsCurrent = true
            }
            error("Image is too large to attach securely. Please choose a smaller photo.")
        } finally {
            if (ownsCurrent && !current.isRecycled) {
                current.recycle()
            }
        }
    }
}
