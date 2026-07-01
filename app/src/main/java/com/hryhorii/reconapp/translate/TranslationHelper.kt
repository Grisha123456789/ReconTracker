package com.hryhorii.reconapp.translate

import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.tasks.await

/**
 * ML Kit Translation + Language Identification, both fully on-device and
 * free. Flow used by StageEntryScreen:
 *   1. User types a description in whatever they're comfortable with (RU or UK).
 *   2. identifyLanguage() figures out which one it is.
 *   3. translateToPolish() produces a PL draft.
 *   4. The screen shows the draft in an editable field — user fixes any
 *      mistranslated car-repair jargon before it's saved as descriptionPl.
 *
 * Language models download once (~30MB each) and then work fully offline.
 */
class TranslationHelper {

    /** Returns an ML Kit language code ("ru", "uk", ...) or null if it can't tell. */
    suspend fun identifyLanguage(text: String): String? {
        val languageIdentifier = LanguageIdentification.getClient()
        val code = languageIdentifier.identifyLanguage(text).await()
        return code.takeIf { it != "und" }
    }

    /**
     * Translates from the detected source language (defaults to Russian if
     * detection is inconclusive — the two most likely inputs for this user
     * are ru and uk, and ru is the safer default given how he described his
     * own habits) to Polish.
     */
    suspend fun translateToPolish(text: String, sourceLanguageCode: String? = null): String {
        val source = when (sourceLanguageCode) {
            "uk" -> TranslateLanguage.UKRAINIAN
            else -> TranslateLanguage.RUSSIAN
        }

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(source)
            .setTargetLanguage(TranslateLanguage.POLISH)
            .build()

        val translator = Translation.getClient(options)
        try {
            // Downloads the model over Wi-Fi the first time; no-ops after that.
            translator.downloadModelIfNeeded().await()
            return translator.translate(text).await()
        } finally {
            translator.close()
        }
    }
}
