package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlin.math.max

data class StorageUploadOutcome(
    val uploadedUrls: List<String>,
    val errorMessage: String? = null
)

object FirebaseStorageHelper {
    private const val TAG = "FirebaseStorageHelper"

    suspend fun uploadProductImages(
        context: Context,
        productId: String,
        uris: List<Uri>
    ): StorageUploadOutcome = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext StorageUploadOutcome(emptyList())
        val safeProductId = productId.ifBlank { "product_${System.currentTimeMillis()}" }
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .take(80)

        val storageRoot = Firebase.storage.reference
        val urls = mutableListOf<String>()

        for (uri in uris.take(10)) {
            val bytes = compressUriToJpegBytes(context, uri)
            if (bytes == null || bytes.isEmpty()) {
                return@withContext StorageUploadOutcome(
                    uploadedUrls = urls,
                    errorMessage = "Could not read selected image."
                )
            }
            try {
                val fileName = "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg"
                val ref = storageRoot.child("products/$safeProductId/$fileName")
                ref.putBytes(bytes).await()
                val downloadUrl = ref.downloadUrl.await().toString()
                urls.add(downloadUrl)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Firebase Storage upload failed", e)
                val friendly = when {
                    e is StorageException && e.errorCode == StorageException.ERROR_NOT_AUTHORIZED ->
                        "Firebase Storage permission denied. Publish storage.rules and sign in with Admin email."
                    e is StorageException && e.errorCode == StorageException.ERROR_BUCKET_NOT_FOUND ->
                        "Firebase Storage bucket not enabled yet. Enable Storage in Firebase Console."
                    (e.message ?: "").contains("404") || (e.message ?: "").contains("does not exist") ->
                        "Enable Firebase Storage in Firebase Console first, then retry upload."
                    else -> e.localizedMessage ?: "Firebase Storage upload failed."
                }
                return@withContext StorageUploadOutcome(uploadedUrls = urls, errorMessage = friendly)
            }
        }
        StorageUploadOutcome(uploadedUrls = urls)
    }

    suspend fun deleteImageByUrlBestEffort(url: String) = withContext(Dispatchers.IO) {
        if (!url.startsWith("https://firebasestorage.") && !url.startsWith("gs://")) return@withContext
        try {
            Firebase.storage.getReferenceFromUrl(url).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "Best-effort Storage image delete skipped: ${e.message}")
        }
    }

    private fun compressUriToJpegBytes(
        context: Context,
        uri: Uri,
        maxDim: Int = 1080
    ): ByteArray? {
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
            var quality = 85
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            while (out.size() > 650_000 && quality > 50) {
                out.reset()
                quality -= 10
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
            val bytes = out.toByteArray()
            finalBitmap.recycle()
            bytes
        } catch (_: Exception) {
            null
        }
    }
}
