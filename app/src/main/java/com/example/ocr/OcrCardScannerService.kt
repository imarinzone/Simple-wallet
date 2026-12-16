package com.example.ocr

import android.graphics.Bitmap
import android.graphics.Rect
import android.util.Log
import com.example.data.CardBinLookupEngine
import com.example.data.CardEntity
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

sealed class ScanResult {
    data class Success(
        val card: CardEntity,
        val rawOcrText: String,
        val engineUsed: String
    ) : ScanResult()

    data class Error(val message: String, val fallbackCard: CardEntity? = null) : ScanResult()
}

data class OcrLineInfo(
    val text: String,
    val bounds: Rect?,
    val yCenterRatio: Float // 0.0 (top of card) to 1.0 (bottom of card)
)

data class OcrExtractionResult(
    val rawText: String,
    val lines: List<OcrLineInfo>,
    val words: List<String>
)

object OcrCardScannerService {
    private const val TAG = "OcrCardScanner"
    private const val ENGINE_NAME = "Google ML Kit (On-Device OCR)"

    /**
     * Performs structured on-device text recognition using Google ML Kit with spatial layout awareness.
     */
    private suspend fun runOnDeviceMlKitOcr(bitmap: Bitmap): OcrExtractionResult = suspendCancellableCoroutine { continuation ->
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val bitmapH = bitmap.height.toFloat().coerceAtLeast(1f)

            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val lines = mutableListOf<OcrLineInfo>()
                    val words = mutableListOf<String>()

                    for (block in visionText.textBlocks) {
                        for (line in block.lines) {
                            val lineText = line.text.trim()
                            if (lineText.isNotBlank()) {
                                val rect = line.boundingBox
                                val yCenter = if (rect != null) (rect.top + rect.bottom) / (2f * bitmapH) else 0.5f
                                lines.add(OcrLineInfo(text = lineText, bounds = rect, yCenterRatio = yCenter))
                            }
                            for (elem in line.elements) {
                                val elemText = elem.text.trim()
                                if (elemText.isNotBlank()) words.add(elemText)
                            }
                        }
                    }

                    recognizer.close()
                    if (continuation.isActive) {
                        continuation.resume(
                            OcrExtractionResult(
                                rawText = visionText.text,
                                lines = lines,
                                words = words
                            )
                        )
                    }
                }
                .addOnFailureListener { error ->
                    Log.w(TAG, "ML Kit OCR failed: ${error.message}")
                    recognizer.close()
                    if (continuation.isActive) {
                        continuation.resume(OcrExtractionResult("", emptyList(), emptyList()))
                    }
                }
        } catch (e: Exception) {
            Log.e(TAG, "ML Kit initialization error: ${e.message}")
            recognizer.close()
            if (continuation.isActive) {
                continuation.resume(OcrExtractionResult("", emptyList(), emptyList()))
            }
        }
    }

    /**
     * Heuristic parser that extracts cardholder name, PAN, expiry, CVV, network, and bank
     * from recognized ML Kit OCR text lines.
     */
    fun parseRealCardFromOcr(extraction: OcrExtractionResult): CardEntity {
        val lines = extraction.lines
        val rawFullText = extraction.rawText
        val allWords = extraction.words

        var detectedNumber = ""
        var detectedExpiry = ""
        var detectedCardholder = ""
        var detectedBank = ""
        var detectedType = "VISA"

        // ==========================================
        // 1. EXTRACT CARD NUMBER (PAN)
        // ==========================================
        val candidatePans = mutableListOf<String>()

        // Approach A: Check lines for continuous or spaced sequences of 13-19 digits
        val numberRegex = Regex("""(?:\d[ -.]*?){13,19}""")
        for (line in lines) {
            val lineClean = line.text.replace(" ", "").replace("-", "").replace(".", "")
            val matches = numberRegex.findAll(line.text)
            for (match in matches) {
                val digitsOnly = match.value.filter { it.isDigit() }
                if (digitsOnly.length in 13..19) {
                    candidatePans.add(digitsOnly)
                }
            }
            if (lineClean.length in 13..19 && lineClean.all { it.isDigit() }) {
                candidatePans.add(lineClean)
            }
        }

        // Approach B: Concatenate 4-digit groups (frequent on embossed cards where ML Kit splits blocks)
        val fourDigitBlocks = mutableListOf<String>()
        val chunkRegex = Regex("""\b\d{4}\b""")
        for (word in allWords) {
            if (chunkRegex.matches(word)) {
                fourDigitBlocks.add(word)
            }
        }
        if (fourDigitBlocks.size >= 4) {
            for (i in 0..fourDigitBlocks.size - 4) {
                val combined = fourDigitBlocks[i] + fourDigitBlocks[i + 1] + fourDigitBlocks[i + 2] + fourDigitBlocks[i + 3]
                candidatePans.add(combined)
            }
        }

        // Approach C: OCR character confusion recovery with Luhn algorithm verification
        // (e.g. 'O'/'D' for 0, 'I'/'l' for 1, 'B' for 8, 'S' for 5, 'Z' for 2, 'G' for 6)
        for (line in lines) {
            val potentialNumber = line.text.uppercase(Locale.US).replace(" ", "").replace("-", "")
            if (potentialNumber.length in 13..19) {
                val substituted = potentialNumber.map { c ->
                    when (c) {
                        'O', 'D', 'Q' -> '0'
                        'I', 'L', '|' -> '1'
                        'Z' -> '2'
                        'E' -> '3'
                        'A' -> '4'
                        'S' -> '5'
                        'G' -> '6'
                        'B' -> '8'
                        else -> c
                    }
                }.joinToString("")

                if (substituted.all { it.isDigit() }) {
                    candidatePans.add(substituted)
                }
            }
        }

        // Validate all candidates against Luhn Checksum algorithm (ISO/IEC 7812)
        val verifiedPan = candidatePans.firstOrNull { CardBinLookupEngine.passesLuhnCheck(it) }
        val finalRawPan = verifiedPan ?: candidatePans.firstOrNull { it.length == 16 } ?: candidatePans.firstOrNull() ?: ""
        val binLookup = if (finalRawPan.isNotBlank()) CardBinLookupEngine.lookup(finalRawPan) else null

        if (finalRawPan.isNotBlank()) {
            detectedNumber = formatPan(finalRawPan)
            detectedType = binLookup?.network ?: "VISA"
        }

        // ==========================================
        // 2. EXTRACT EXPIRATION DATE (MM/YY or MM/YYYY)
        // ==========================================
        val expiryRegex = Regex("""\b(0[1-9]|1[0-2])\s*[/.\-]\s*(?:20)?([2-4]\d)\b""")
        for (line in lines) {
            val match = expiryRegex.find(line.text)
            if (match != null) {
                val month = match.groupValues[1]
                val year = match.groupValues[2]
                detectedExpiry = "$month/$year"
                break
            }
        }

        if (detectedExpiry.isBlank()) {
            val thruRegex = Regex("""(?:THRU|GOOD|EXP|EXPIRES|VALID)[\s:]*(0[1-9]|1[0-2])\s*[/.\- ]\s*(?:20)?([2-4]\d)\b""", RegexOption.IGNORE_CASE)
            val match = thruRegex.find(rawFullText)
            if (match != null) {
                val mm = match.groupValues[1]
                val yy = match.groupValues[2]
                detectedExpiry = "$mm/$yy"
            }
        }

        // ==========================================
        // 2B. EXTRACT EXPLICITLY LABELED CVV / CVC
        // ==========================================
        val cvvRegex = Regex("""\b(?:CVV|CVC|CID|SECURITY\s*CODE)\s*[:#\-]?\s*(\d{3,4})\b""", RegexOption.IGNORE_CASE)
        val detectedCvv = cvvRegex.find(rawFullText)?.groupValues?.getOrNull(1) ?: ""

        // ==========================================
        // 3. EXTRACT BANK / ISSUING INSTITUTION
        // ==========================================
        val knownBanks = listOf(
            "HDFC BANK", "HDFC", "SBI CARD", "STATE BANK OF INDIA", "SBI",
            "ICICI BANK", "ICICI", "AXIS BANK", "AXIS", "KOTAK MAHINDRA", "KOTAK",
            "INDUSIND", "YES BANK", "IDFC FIRST", "CHASE", "JPMORGAN",
            "BANK OF AMERICA", "CAPITAL ONE", "CITI", "CITIBANK",
            "WELLS FARGO", "AMERICAN EXPRESS", "AMEX", "DISCOVER", "BARCLAYS", "BARCLAYCARD",
            "USAA", "NAVY FEDERAL", "PNC", "TD BANK", "HSBC", "SYNCHRONY", "US BANK",
            "REGIONS", "FIFTH THIRD", "BMO", "HARRIS", "KEYBANK", "HUNTINGTON", "SANTANDER",
            "FIDELITY", "SCHWAB", "ALLY", "APPLE CARD", "GOLDMAN SACHS"
        )

        for (bank in knownBanks) {
            if (rawFullText.uppercase(Locale.US).contains(bank)) {
                detectedBank = when (bank) {
                    "HDFC BANK", "HDFC" -> "HDFC Bank"
                    "SBI CARD", "SBI" -> "SBI Card"
                    "STATE BANK OF INDIA" -> "State Bank of India"
                    "ICICI BANK", "ICICI" -> "ICICI Bank"
                    "AXIS BANK", "AXIS" -> "Axis Bank"
                    "KOTAK MAHINDRA", "KOTAK" -> "Kotak Mahindra Bank"
                    "INDUSIND" -> "IndusInd Bank"
                    "YES BANK" -> "Yes Bank"
                    "IDFC FIRST" -> "IDFC FIRST Bank"
                    "HSBC" -> "HSBC"
                    "CHASE", "JPMORGAN" -> "JPMorgan Chase"
                    "BANK OF AMERICA" -> "Bank of America"
                    "CAPITAL ONE" -> "Capital One"
                    "CITI", "CITIBANK" -> "Citibank"
                    "WELLS FARGO" -> "Wells Fargo"
                    "AMERICAN EXPRESS", "AMEX" -> "American Express"
                    "DISCOVER" -> "Discover"
                    "USAA" -> "USAA"
                    "NAVY FEDERAL" -> "Navy Federal Credit Union"
                    "TD BANK" -> "TD Bank"
                    "APPLE CARD" -> "Apple Card"
                    else -> bank.lowercase(Locale.US).split(" ").joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
                }
                break
            }
        }

        // Offline BIN lookup fallback when issuing bank was not matched in OCR text
        if (detectedBank.isBlank() && binLookup?.issuerBank != null) {
            detectedBank = binLookup.issuerBank
        }

        // ==========================================
        // 4. EXTRACT CARDHOLDER NAME
        // ==========================================
        val excludedTerms = setOf(
            "VISA", "MASTERCARD", "AMERICAN", "EXPRESS", "AMEX", "DISCOVER", "UNIONPAY", "JCB",
            "DEBIT", "CREDIT", "CARD", "PREPAID", "BUSINESS", "COMMERCIAL", "CORPORATE", "ENTERPRISE",
            "PLATINUM", "GOLD", "SILVER", "TITANIUM", "INFINITE", "SIGNATURE", "WORLD", "ELITE",
            "PREMIER", "PREFERRED", "ADVANTAGE", "REWARDS", "CASH", "BACK", "POINTS", "PLUS",
            "FREEDOM", "UNLIMITED", "SAPPHIRE", "FLEX", "CUSTOM", "VENTURE", "QUICKSILVER", "SAVOR",
            "DOUBLE", "STRATA", "ACTIVE", "PRO", "SELECT", "PRIME", "MILES", "TRAVEL", "HOTEL",
            "VALID", "THRU", "FROM", "UNTIL", "DATES", "GOOD", "EXPIRES", "EXP", "MEMBER", "SINCE",
            "SECURITY", "CODE", "CVV", "CVC", "CID", "AUTHORIZED", "SIGNATURE", "NOT", "TRANSFERABLE",
            "ISSUED", "BY", "LICENSE", "PURSUANT", "CUSTOMER", "SERVICE", "ASSISTANCE", "CALL", "HELP",
            "ONLINE", "WWW", "COM", "NET", "ORG", "HTTP", "HTTPS", "PHONE", "INTERNATIONAL", "DOMESTIC",
            "FDIC", "INSURED", "UNION", "FINANCIAL", "TRUST", "SAVINGS", "NATIONAL", "ASSOCIATION",
            "CHECK", "ATM", "ELECTRON", "MAESTRO", "CIRRUS", "STAR", "INTERAC", "PULSE", "NYCE",
            "PAYPASS", "PAYWAVE", "EXPRESSPAY", "CONTACTLESS", "BANK", "AMERICA", "CHASE", "CITI",
            "CAPITAL", "ONE", "WELLS", "FARGO", "BARCLAYS", "USAA", "PNC", "HSBC", "CARDHOLDER", "NAME"
        )

        val nameCandidates = mutableListOf<Pair<String, Float>>()

        for (line in lines) {
            val upper = line.text.uppercase(Locale.US).trim()
            val words = upper.split(Regex("""\s+""")).filter { it.isNotBlank() }

            val hasDigits = upper.any { it.isDigit() }
            val hasSpecial = upper.any { it in "@#$%^&*()_=+{}[]|\\<>~`\"/?" }
            val hasExcluded = words.any { it.replace(".", "") in excludedTerms }

            if (!hasDigits && !hasSpecial && !hasExcluded && words.size in 2..4) {
                val allValidLengths = words.all { it.length >= 2 || (it.length == 1 && upper.contains(".")) }
                val allLetters = words.all { word -> word.all { it.isLetter() || it == '.' || it == '-' || it == '\'' } }

                if (allValidLengths && allLetters) {
                    var score = 10f
                    if (line.yCenterRatio >= 0.55f) score += 30f
                    if (line.yCenterRatio >= 0.70f) score += 15f
                    if (words.size == 2) score += 10f

                    nameCandidates.add(Pair(upper, score))
                }
            }
        }

        detectedCardholder = nameCandidates.maxByOrNull { it.second }?.first ?: ""

        // ==========================================
        // 5. DETERMINE NETWORK FROM OCR TEXT IF PAN IS MASKED
        // ==========================================
        if (binLookup?.network == null) {
            val upperText = rawFullText.uppercase(Locale.US)
            when {
                upperText.contains("MASTERCARD") || upperText.contains("MASTER CARD") -> detectedType = "MASTERCARD"
                upperText.contains("AMERICAN EXPRESS") || upperText.contains("AMEX") -> detectedType = "AMEX"
                upperText.contains("RUPAY") -> detectedType = "RUPAY"
                upperText.contains("DINERS") -> detectedType = "DINERS"
                upperText.contains("DISCOVER") -> detectedType = "DISCOVER"
                upperText.contains("UNIONPAY") -> detectedType = "UNIONPAY"
                upperText.contains("JCB") -> detectedType = "JCB"
            }
        }

        val colors = CardBinLookupEngine.getDefaultColorsForType(detectedType, detectedBank.ifBlank { null })
        val issuerTitle = if (detectedBank.isNotBlank()) "$detectedBank $detectedType" else "$detectedType Card"

        return CardEntity(
            title = issuerTitle,
            cardholderName = detectedCardholder,
            cardNumber = detectedNumber,
            expiryDate = detectedExpiry,
            cvv = detectedCvv,
            cardType = detectedType,
            category = "PAYMENT",
            bankOrIssuer = detectedBank,
            themeColorHex = colors.first,
            gradientEndHex = colors.second,
            notes = "Scanned on-device with Google ML Kit Text OCR",
            scannedVia = "CAMERA_OCR",
            createdAt = System.currentTimeMillis()
        )
    }

    private fun formatPan(rawDigits: String): String {
        val clean = rawDigits.filter { it.isDigit() }
        return if (clean.length == 15) {
            "${clean.substring(0, 4)} ${clean.substring(4, 10)} ${clean.substring(10)}"
        } else {
            clean.chunked(4).joinToString(" ")
        }
    }

    /**
     * Analyzes card image completely on-device using Google ML Kit Text Recognition OCR.
     */
    suspend fun analyzeCardImage(bitmap: Bitmap): ScanResult = withContext(Dispatchers.IO) {
        val extraction = runOnDeviceMlKitOcr(bitmap)
        val onDeviceCard = parseRealCardFromOcr(extraction)
        ScanResult.Success(
            card = onDeviceCard,
            rawOcrText = extraction.rawText.ifBlank { "On-device OCR complete. Please verify extracted fields." },
            engineUsed = ENGINE_NAME
        )
    }
}
