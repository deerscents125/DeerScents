package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import kotlin.math.max

object ImageCompressionHelper {
    /**
     * Scales and compresses a user-selected photo from Photo Picker into a compact
     * data URI suitable for syncing through Firestore (< 240 KB) when Firebase Storage
     * bucket hosting is not active.
     */
    fun uriToCompressedDataUri(context: Context, uri: Uri, maxDim: Int = 560): String? {
        return try {
            val resolver = context.contentResolver
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val origW = boundsOpts.outWidth
            val origH = boundsOpts.outHeight
            if (origW <= 0 || origH <= 0) return null

            var sampleSize = 1
            while (max(origW / sampleSize, origH / sampleSize) > maxDim * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val scale = minOf(1f, maxDim.toFloat() / max(decoded.width, decoded.height).toFloat())
            val finalBitmap = if (scale < 0.99f) {
                val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it != decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val out = ByteArrayOutputStream()
            var quality = 78
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            while (out.size() > 160_000 && quality > 40) {
                out.reset()
                quality -= 10
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
            val bytes = out.toByteArray()
            finalBitmap.recycle()
            if (bytes.size > 220_000) return null
            "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    fun decodeDataUriBitmap(dataUri: String): Bitmap? {
        return try {
            if (!dataUri.startsWith("data:image/")) return null
            val comma = dataUri.indexOf(',')
            if (comma < 0) return null
            val raw = Base64.decode(dataUri.substring(comma + 1), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(raw, 0, raw.size)
        } catch (_: Exception) {
            null
        }
    }
}
