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
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Safely extracts and decodes images shared into One Wallet from any Android gallery,
 * Google Photos, file manager, or messaging app via ACTION_SEND / ACTION_SEND_MULTIPLE.
 */
object SharedImageHelper {
    private const val TAG = "SharedImageHelper"
    private const val DEFAULT_MAX_DIMENSION = 1600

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
