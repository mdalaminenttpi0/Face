package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "FaceMorphAiService"
private const val PRIMARY_MODEL_NAME = "gemini-nano-banana-2.1"
private const val FALLBACK_MODEL_NAME = "gemini-3.1-flash-lite-image"
private const val PRIMARY_TIMEOUT_MS = 60_000L
private const val FALLBACK_TIMEOUT_MS = 45_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class FaceSwapResult(
    val bitmap: Bitmap,
    val modelUsed: String
)

class FaceMorphAiService {

    private fun createImageModel(modelName: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )

    private val primaryModel: GenerativeModel by lazy {
        createImageModel(PRIMARY_MODEL_NAME)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createImageModel(FALLBACK_MODEL_NAME)
    }

    suspend fun swapFace(
        targetBitmap: Bitmap,
        faceReferenceBitmap: Bitmap,
        blendingNotes: String
    ): FaceSwapResult {
        val promptContent = buildSwapPrompt(
            targetBitmap = targetBitmap,
            faceReferenceBitmap = faceReferenceBitmap,
            blendingNotes = blendingNotes
        )

        return try {
            val bitmap = withTimeout(PRIMARY_TIMEOUT_MS) {
                executeSwap(primaryModel, promptContent)
            }
            FaceSwapResult(bitmap = bitmap, modelUsed = "Nano Banana 3")
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; trying fallback", e)
            runFallback(promptContent)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; trying fallback", e)
            runFallback(promptContent)
        }
    }

    private suspend fun runFallback(
        promptContent: com.google.firebase.ai.type.Content
    ): FaceSwapResult {
        val bitmap = withTimeout(FALLBACK_TIMEOUT_MS) {
            executeSwap(fallbackModel, promptContent)
        }
        return FaceSwapResult(bitmap = bitmap, modelUsed = "Nano Banana Lite")
    }

    private suspend fun executeSwap(
        model: GenerativeModel,
        promptContent: com.google.firebase.ai.type.Content
    ): Bitmap {
        val response = model.generateContent(promptContent)
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()

        return imagePart?.image
            ?: throw IllegalStateException(
                response.text?.takeIf { it.isNotBlank() }
                    ?: "No face-swapped image was returned by the model. Try clearer front-facing portraits."
            )
    }

    private fun buildSwapPrompt(
        targetBitmap: Bitmap,
        faceReferenceBitmap: Bitmap,
        blendingNotes: String
    ) = content {
        val trimmedNotes = blendingNotes.trim()
        val notesInstruction = if (trimmedNotes.isNotEmpty()) {
            "\nAdditional Blending Notes from the user (follow these carefully): $trimmedNotes"
        } else {
            ""
        }

        text(
            """
            Perform a photorealistic face swap between these two images.
            - Image 1 is the TARGET IMAGE: keep the exact scene, background, body, pose, clothing, framing, camera angle, and ambient lighting from Image 1.
            - Image 2 is the FACE REFERENCE: transfer this person's facial identity, eyes, eyebrows, nose, mouth, and facial structure onto the person in Image 1.

            Requirements:
            1. Preserve the exact composition, background, outfit, and body posture of Image 1.
            2. Match the head pose, gaze direction, skin tone, shadow direction, highlights, and color grading naturally to Image 1.
            3. Ensure seamless hairline, jaw, and neck blending with realistic photographic texture and zero artifacts.$notesInstruction
            """.trimIndent()
        )
        image(targetBitmap)
        image(faceReferenceBitmap)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }
}
