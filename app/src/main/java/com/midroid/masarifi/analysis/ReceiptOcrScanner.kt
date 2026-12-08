package com.midroid.masarifi.analysis

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * On-device OCR for receipt photos using Google ML Kit's Latin text model.
 *
 * 3.1.0: the app ships the Play-services variant, so the model (about 10 MB) arrives through Google
 * Play services on first use instead of inside the APK. Recognition itself still runs on the device:
 * the photo is never uploaded. A device without Play services gets null, which the caller reports.
 *
 * Callers must treat this as I/O: both methods suspend on [Dispatchers.IO]. Unit tests never call
 * this class; [ReceiptOcr] is the pure, testable part.
 */
class ReceiptOcrScanner {
    suspend fun recognize(file: File): String = withContext(Dispatchers.IO) {
        val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return@withContext ""
        try {
            recognize(bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun recognize(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            Tasks.await(recognizer.process(InputImage.fromBitmap(bitmap, 0))).text
        } finally {
            recognizer.close()
        }
    }
}
