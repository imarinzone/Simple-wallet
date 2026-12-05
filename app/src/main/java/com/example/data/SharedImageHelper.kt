package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.content.IntentCompat
import com.example.ui.theme.BitmapPaletteExtractor
import java.io.File
import java.io.FileOutputStream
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
        return try {
            val palette = BitmapPaletteExtractor.extractPalette(bitmap)
            val artDir = File(context.filesDir, CARD_ART_DIR).apply {
                if (!exists()) mkdirs()
            }
            val outputFile = File(artDir, "card_art_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outputFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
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
