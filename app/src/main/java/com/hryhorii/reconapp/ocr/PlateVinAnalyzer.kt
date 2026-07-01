package com.hryhorii.reconapp.ocr

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await

/**
 * Wraps ML Kit's on-device Text Recognition (free, offline, no API key) to
 * pull a license plate or VIN out of a photo. This is intentionally "dumb":
 * it returns raw recognized text/candidates, and the calling screen always
 * lets the user confirm or correct before saving — OCR on a photo taken by
 * hand in a garage will misread characters often enough that a silent
 * auto-accept would be worse than useless.
 */
object PlateVinAnalyzer {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    /** Returns every recognized text block, most-confident-looking first is NOT guaranteed — caller picks. */
    suspend fun recognizeText(bitmap: Bitmap): List<String> {
        val image = InputImage.fromBitmap(bitmap, 0)
        val result = recognizer.process(image).await()
        return result.textBlocks.flatMap { block -> block.lines.map { it.text } }
    }

    /**
     * Polish plates are 4-8 chars, letters+digits, first 1-3 letters = registration
     * district code. We don't try to be clever about validating the district —
     * just filter to plausible plate-shaped tokens (no spaces, mixed alnum, right length).
     */
    fun guessPlateCandidates(lines: List<String>): List<String> =
        lines
            .map { it.replace(" ", "").replace("-", "").uppercase() }
            .filter { it.length in 4..8 && it.any { c -> c.isDigit() } && it.any { c -> c.isLetter() } }
            .distinct()

    /** VIN is always exactly 17 alphanumeric characters, excluding I/O/Q. */
    fun guessVinCandidates(lines: List<String>): List<String> {
        val vinRegex = Regex("[A-HJ-NPR-Z0-9]{17}")
        val joined = lines.joinToString("") { it.replace(" ", "").uppercase() }
        val fromJoined = vinRegex.findAll(joined).map { it.value }.toList()
        val fromLines = lines.mapNotNull { line ->
            val cleaned = line.replace(" ", "").replace("-", "").uppercase()
            cleaned.takeIf { vinRegex.matches(it) }
        }
        return (fromLines + fromJoined).distinct()
    }
}
