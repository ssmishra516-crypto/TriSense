package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min

private const val MAX_IMAGE_DIM = 1024
private const val MAX_INLINE_MEDIA_BYTES = 14 * 1024 * 1024 // Keep safely under 20MB Gemini inline limit

object MediaUtils {

    fun createCameraCaptureUri(context: Context): Uri {
        val dir = File(context.cacheDir, "captures").apply { mkdirs() }
        val file = File(dir, "face_scan_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    suspend fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            val origW = boundsOptions.outWidth
            val origH = boundsOptions.outHeight
            if (origW <= 0 || origH <= 0) return@withContext null

            var sampleSize = 1
            while (max(origW / sampleSize, origH / sampleSize) > MAX_IMAGE_DIM * 2) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext null

            scaleDownBitmap(decoded, MAX_IMAGE_DIM)
        } catch (_: Exception) {
            null
        }
    }

    fun decodeDrawableBitmap(context: Context, resId: Int): Bitmap? {
        return try {
            val raw = BitmapFactory.decodeResource(context.resources, resId) ?: return null
            scaleDownBitmap(raw, MAX_IMAGE_DIM)
        } catch (_: Exception) {
            null
        }
    }

    fun scaleDownBitmap(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val largest = max(width, height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val matrix = Matrix().apply { postScale(ratio, ratio) }
        return Bitmap.createBitmap(bitmap, 0, 0, width, height, matrix, true)
    }

    suspend fun readAudioFromUri(context: Context, uri: Uri): Triple<ByteArray, String, String>? =
        withContext(Dispatchers.IO) {
            try {
                val mime = context.contentResolver.getType(uri) ?: "audio/mpeg"
                val name = queryDisplayName(context, uri) ?: "Uploaded Audio Clip"
                val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                    val buffer = input.readBytes()
                    if (buffer.isEmpty() || buffer.size > MAX_INLINE_MEDIA_BYTES) return@withContext null
                    buffer
                } ?: return@withContext null

                // Also copy to cache so MediaPlayer can preview it reliably
                val cacheDir = File(context.cacheDir, "audio").apply { mkdirs() }
                val cached = File(cacheDir, "uploaded_${System.currentTimeMillis()}.audio")
                cached.writeBytes(bytes)

                Triple(bytes, mime, "$name|${cached.absolutePath}")
            } catch (_: Exception) {
                null
            }
        }

    suspend fun copyAudioBytesFromFile(file: File): ByteArray? = withContext(Dispatchers.IO) {
        try {
            if (!file.exists() || file.length() <= 0L || file.length() > MAX_INLINE_MEDIA_BYTES) {
                return@withContext null
            }
            file.readBytes()
        } catch (_: Exception) {
            null
        }
    }

    data class VideoMetadata(
        val title: String,
        val durationMs: Long,
        val sizeBytes: Long,
        val mimeType: String,
    )

    suspend fun inspectVideo(context: Context, uri: Uri): VideoMetadata = withContext(Dispatchers.IO) {
        val title = queryDisplayName(context, uri) ?: "Studio Video Clip"
        val mime = context.contentResolver.getType(uri) ?: "video/mp4"
        val size = queryFileSize(context, uri)
        var duration = 0L
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
        VideoMetadata(
            title = title,
            durationMs = duration,
            sizeBytes = size,
            mimeType = mime,
        )
    }

    suspend fun readInlineVideoBytesIfSmall(context: Context, uri: Uri): Pair<ByteArray, String>? =
        withContext(Dispatchers.IO) {
            try {
                val size = queryFileSize(context, uri)
                if (size > MAX_INLINE_MEDIA_BYTES) return@withContext null
                val mime = context.contentResolver.getType(uri) ?: "video/mp4"
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext null
                if (bytes.isEmpty() || bytes.size > MAX_INLINE_MEDIA_BYTES) return@withContext null
                bytes to mime
            } catch (_: Exception) {
                null
            }
        }

    suspend fun extractVideoKeyframes(
        context: Context,
        uri: Uri,
        durationMs: Long,
        count: Int = 4,
    ): List<Pair<Long, Bitmap>> = withContext(Dispatchers.IO) {
        val frames = mutableListOf<Pair<Long, Bitmap>>()
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val safeDuration = max(durationMs, 4000L)
            val safeCount = min(count, 6)
            for (i in 0 until safeCount) {
                val fraction = if (safeCount <= 1) 0f else i.toFloat() / safeCount.toFloat()
                val timeMs = (safeDuration * fraction).toLong()
                val frame = retriever.getFrameAtTime(
                    timeMs * 1000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                )
                if (frame != null) {
                    frames.add(timeMs to scaleDownBitmap(frame, 720))
                }
            }
        } catch (_: Exception) {
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
        frames
    }

    fun formatMillis(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val minutes = totalSec / 60L
        val seconds = totalSec % 60L
        return "%d:%02d".format(minutes, seconds)
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }

    private fun queryFileSize(context: Context, uri: Uri): Long {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getLong(0) else 0L
                } ?: 0L
        } catch (_: Exception) {
            0L
        }
    }
}
