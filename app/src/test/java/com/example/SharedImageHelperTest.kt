package com.example

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import com.example.ocr.OcrCardScannerService
import com.example.ocr.OcrExtractionResult
import com.example.ocr.OcrLineInfo
import com.example.data.SharedImageHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SharedImageHelperTest {

    @Test
    fun extractSharedImageUri_returnsStreamUriForActionSendImage() {
        val expected = Uri.parse("content://media/external/images/media/42")
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, expected)
        }

        assertEquals(expected, SharedImageHelper.extractSharedImageUri(intent))
    }

    @Test
    fun extractSharedImageUri_fallsBackToClipDataWhenExtraStreamMissing() {
        val expected = Uri.parse("content://com.google.android.apps.photos.contentprovider/0/1")
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            clipData = ClipData.newRawUri("shared_card", expected)
        }

        assertEquals(expected, SharedImageHelper.extractSharedImageUri(intent))
    }

    @Test
    fun extractSharedImageUri_returnsFirstUriForActionSendMultiple() {
        val first = Uri.parse("content://media/external/images/media/101")
        val second = Uri.parse("content://media/external/images/media/102")
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf(first, second))
        }

        assertEquals(first, SharedImageHelper.extractSharedImageUri(intent))
    }

    @Test
    fun extractSharedImageUri_ignoresPlainTextShares() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "hello")
        }

        assertNull(SharedImageHelper.extractSharedImageUri(intent))
    }

    @Test
    fun parseRealCardFromOcr_extractsMmYyyyExpiryAndLabeledCvv() {
        val rawLines = listOf(
            OcrLineInfo("HDFC BANK", null, 0.12f),
            OcrLineInfo("4532 0151 1283 0366", null, 0.45f),
            OcrLineInfo("VALID THRU 08/2029", null, 0.62f),
            OcrLineInfo("CVV: 482", null, 0.68f),
            OcrLineInfo("ARINDAM ROY", null, 0.80f)
        )
        val rawText = rawLines.joinToString("\n") { it.text }
        val words = rawText.split(Regex("""\s+"""))

        val card = OcrCardScannerService.parseRealCardFromOcr(
            OcrExtractionResult(rawText = rawText, lines = rawLines, words = words)
        )

        assertEquals("4532 0151 1283 0366", card.cardNumber)
        assertEquals("08/29", card.expiryDate)
        assertEquals("482", card.cvv)
        assertEquals("HDFC Bank", card.bankOrIssuer)
        assertEquals("ARINDAM ROY", card.cardholderName)
        assertEquals("CAMERA_OCR", card.scannedVia)
    }
}
