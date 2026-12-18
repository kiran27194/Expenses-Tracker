package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

data class EncodedProof(
    val fileName: String,
    val mimeType: String,
    val imageBase64: String,
    val byteSize: Long
)

object ImageProofEncoder {
    private const val MAX_DIMENSION_PX = 960
    private const val MAX_BASE64_LENGTH = 380_000

    suspend fun encodeUriToProof(
        context: Context,
        uri: Uri,
        fallbackName: String
    ): Result<EncodedProof> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val displayName = queryDisplayName(context, uri) ?: fallbackName

            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            } ?: return@withContext Result.failure(IllegalStateException("Unable to open selected image"))

            val srcWidth = boundsOptions.outWidth
            val srcHeight = boundsOptions.outHeight
            if (srcWidth <= 0 || srcHeight <= 0) {
                return@withContext Result.failure(IllegalArgumentException("Unsupported or corrupted image file"))
            }

            var sampleSize = 1
            while (max(srcWidth / sampleSize, srcHeight / sampleSize) > MAX_DIMENSION_PX * 2) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
            }
            val rawBitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext Result.failure(IllegalStateException("Failed to decode image"))

            val scaledBitmap = scaleDownIfNeeded(rawBitmap, MAX_DIMENSION_PX)
            if (scaledBitmap !== rawBitmap) {
                rawBitmap.recycle()
            }

            var quality = 78
            var jpegBytes: ByteArray
            var base64: String
            do {
                val out = ByteArrayOutputStream()
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                jpegBytes = out.toByteArray()
                base64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
                quality -= 12
            } while (base64.length > MAX_BASE64_LENGTH && quality >= 30)

            scaledBitmap.recycle()

            if (base64.length > MAX_BASE64_LENGTH) {
                return@withContext Result.failure(
                    IllegalArgumentException("Compressed image is still too large. Please pick a smaller image.")
                )
            }

            val sanitizedName = displayName.trim().ifBlank { fallbackName }.take(120)
            Result.success(
                EncodedProof(
                    fileName = sanitizedName,
                    mimeType = "image/jpeg",
                    imageBase64 = base64,
                    byteSize = base64.length.toLong()
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun decodeBase64ToBitmap(base64: String): Bitmap? {
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val longest = max(width, height)
        if (longest <= maxDim) return bitmap
        val scale = maxDim.toFloat() / longest.toFloat()
        val matrix = Matrix().apply { postScale(scale, scale) }
        return Bitmap.createBitmap(
            bitmap,
            0,
            0,
            width,
            height,
            matrix,
            true
        )
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        } catch (_: Exception) {
            null
        }
    }
}
