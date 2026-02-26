// app/src/main/java/com/genius/shot/data/repository/TextRecognitionManager.kt

package com.genius.shot.data.repository

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class TextRecognitionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    // 해외여행용 라틴 문자 인식기
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    suspend fun extractTextFromUri(uri: Uri): List<String> = withContext(Dispatchers.IO) {
        suspendCancellableCoroutine { continuation ->
            try {
                val image = InputImage.fromFilePath(context, uri)
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        // 텍스트 블록 단위로 리스트를 만들어 반환 (메뉴별 구분 용이)
                        val menuItems = visionText.textBlocks.map { it.text }
                        continuation.resume(menuItems)
                    }
                    .addOnFailureListener { e ->
                        continuation.resume(emptyList())
                    }
            } catch (e: Exception) {
                continuation.resume(emptyList())
            }
        }
    }
}