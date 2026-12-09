package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.content.IntentCompat
import com.example.ui.theme.BitmapPaletteExtractor
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max
import kotlin.math.roundToInt

data class SavedCardArtResult(
    val fileUriString: String,
    val primaryHex: String,
    val secondaryHex: String
)

/**
 * Safely extracts and decodes images shared into One Wallet from any Android gallery,
 * Google Photos, file manager, or messaging app via ACTION_SEND / ACTION_SEND_MULTIPLE,
 * and persists user-selected gallery card artwork locally inside app storage.
 */
object SharedImageHelper {
    private const val TAG = "SharedImageHelper"
    private const val DEFAULT_MAX_DIMENSION = 1600
    private const val CARD_ART_DIR = "card_art"

    /**
     * Extracts the shared image [Uri] from an incoming [Intent.ACTION_SEND] or
     * [Intent.ACTION_SEND_MULTIPLE] intent, checking both EXTRA_STREAM and ClipData.
     */
    fun extractSharedImageUri(intent: Intent?): Uri? {
        if (intent == null) return null
        val action = intent.action ?: return null
        val mimeType = intent.type

        // Ignore non-image share intents (e.g., plain text shares)
        if (mimeType != null && !mimeType.startsWith("image/") && mimeType != "*/*") {
            return null
        }

        return when (action) {
            Intent.ACTION_SEND -> {
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?.firstOrNull()
                    ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            }
            else -> null
        }
    }

    /**
     * Copies a user-picked gallery photo into private app storage so it persists across
     * app restarts without needing broad storage permissions, and extracts matching card colors.
     */
    fun saveCardArtToInternalStorage(
        context: Context,
        sourceUri: Uri,
        maxDimension: Int = 1400
    ): SavedCardArtResult? {
        val bitmap = decodeBitmapSafely(context, sourceUri, maxDimension) ?: return null
        return saveBitmapAsCardArt(context, bitmap)
    }

    /**
     * Rotates an existing card artwork image (local file URI, content URI, or remote http(s) URL)
     * by [degrees] (e.g. 90f or -90f) and persists the rotated image to a fresh internal storage file
     * so Coil reloads the updated orientation immediately without stale cache.
     */
    fun rotateCardArt(
        context: Context,
        imageUriOrUrl: String,
        degrees: Float,
        maxDimension: Int = 1400
    ): SavedCardArtResult? {
        if (imageUriOrUrl.isBlank()) return null
        val sourceBitmap = loadBitmapFromUriOrUrl(context, imageUriOrUrl, maxDimension) ?: return null
        return try {
            val matrix = Matrix().apply { postRotate(degrees) }
            val rotated = Bitmap.createBitmap(
                sourceBitmap,
                0,
                0,
                sourceBitmap.width,
                sourceBitmap.height,
                matrix,
                true
            )
            if (rotated !== sourceBitmap) {
                sourceBitmap.recycle()
            }
            val result = saveBitmapAsCardArt(context, rotated)
            rotated.recycle()
            result
        } catch (e: Exception) {
            Log.e(TAG, "Failed to rotate card art: ${e.message}")
            null
        }
    }

    private fun saveBitmapAsCardArt(context: Context, bitmap: Bitmap): SavedCardArtResult? {
        return try {
            val palette = BitmapPaletteExtractor.extractPalette(bitmap)
            val artDir = File(context.filesDir, CARD_ART_DIR).apply {
                if (!exists()) mkdirs()
            }
            val outputFile = File(artDir, "card_art_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outputFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            SavedCardArtResult(
                fileUriString = Uri.fromFile(outputFile).toString(),
                primaryHex = palette.vibrantHex,
                secondaryHex = palette.secondaryHex
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist gallery card art: ${e.message}")
            null
        }
    }

    private fun loadBitmapFromUriOrUrl(
        context: Context,
        uriOrUrl: String,
        maxDimension: Int
    ): Bitmap? {
        return try {
            when {
                uriOrUrl.startsWith("http://", ignoreCase = true) ||
                    uriOrUrl.startsWith("https://", ignoreCase = true) -> {
                    val conn = (URL(uriOrUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 10_000
                        readTimeout = 10_000
                        instanceFollowRedirects = true
                    }
                    try {
                        if (conn.responseCode in 200..299) {
                            val bytes = conn.inputStream.use { it.readBytes() }
                            decodeBytesSafely(bytes, maxDimension)
                        } else {
                            null
                        }
                    } finally {
                        conn.disconnect()
                    }
                }
                uriOrUrl.startsWith("file://", ignoreCase = true) -> {
                    val filePath = Uri.parse(uriOrUrl).path ?: return null
                    val file = File(filePath)
                    if (!file.exists()) return null
                    val bytes = file.readBytes()
                    decodeBytesSafely(bytes, maxDimension)
                }
                else -> {
                    decodeBitmapSafely(context, Uri.parse(uriOrUrl), maxDimension)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load card art for rotation: ${e.message}")
            null
        }
    }

    private fun decodeBytesSafely(bytes: ByteArray, maxDimension: Int): Bitmap? {
        if (bytes.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sampleSize = 1
        if (bounds.outWidth > 0 && bounds.outHeight > 0 && maxDimension > 0) {
            while ((bounds.outWidth / sampleSize) > maxDimension || (bounds.outHeight / sampleSize) > maxDimension) {
                sampleSize *= 2
            }
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inMutable = true
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    /**
     * Decodes a content [Uri] into a software-backed mutable [Bitmap], downscaling
     * oversized gallery photos so OCR and palette extraction never run out of memory
     * or fail on HARDWARE bitmaps.
     */
    fun decodeBitmapSafely(
        context: Context,
        uri: Uri,
        maxDimension: Int = DEFAULT_MAX_DIMENSION
    ): Bitmap? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = true
                    val srcWidth = info.size.width
                    val srcHeight = info.size.height
                    val longestSide = max(srcWidth, srcHeight)
                    if (longestSide > maxDimension && maxDimension > 0) {
                        val scale = maxDimension.toFloat() / longestSide.toFloat()
                        val targetWidth = (srcWidth * scale).roundToInt().coerceAtLeast(1)
                        val targetHeight = (srcHeight * scale).roundToInt().coerceAtLeast(1)
                        decoder.setTargetSize(targetWidth, targetHeight)
                    }
                }
            } else {
                decodeLegacyBitmap(context, uri, maxDimension)
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "No permission to read shared image URI: ${e.message}")
            null
        } catch (e: OutOfMemoryError) {
            Log.e(TAG, "Out of memory decoding shared image: ${e.message}")
            null
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode shared image URI: ${e.message}")
            null
        }
    }

    private fun decodeLegacyBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }

        val srcWidth = boundsOptions.outWidth
        val srcHeight = boundsOptions.outHeight
        var sampleSize = 1
        if (srcWidth > 0 && srcHeight > 0 && maxDimension > 0) {
            while ((srcWidth / sampleSize) > maxDimension || (srcHeight / sampleSize) > maxDimension) {
                sampleSize *= 2
            }
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inMutable = true
        }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        }
    }
}
