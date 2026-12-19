package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * Compresses a user-selected screenshot (from zero-permission Photo Picker) into a
 * Firestore-safe Base64 JPEG data URL (<= 220 KB) so manual payment proof works on the
 * Firebase Spark plan without requiring Firebase Storage.
 */
object ImageCompressHelper {
    suspend fun compressUriToDataUrl(
        context: Context,
        uri: Uri,
        maxDim: Int = 720,
        maxBytes: Int = 220_000
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sample = 1
            while (max(bounds.outWidth / sample, bounds.outHeight / sample) > maxDim * 2) {
                sample *= 2
            }
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return@runCatching null

            val scale = minOf(1f, maxDim.toFloat() / max(decoded.width, decoded.height).toFloat())
            val bmp = if (scale < 0.99f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                ).also { if (it != decoded) decoded.recycle() }
            } else decoded

            val out = ByteArrayOutputStream()
            var q = 72
            bmp.compress(Bitmap.CompressFormat.JPEG, q, out)
            while (out.size() > maxBytes && q > 28) {
                out.reset()
                q -= 10
                bmp.compress(Bitmap.CompressFormat.JPEG, q, out)
            }
            val bytes = out.toByteArray()
            bmp.recycle()
            if (bytes.size > maxBytes + 20_000) return@runCatching null
            "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrNull()
    }
}
