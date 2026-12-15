package com.example.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "FaceMorphAiService"
private const val PRIMARY_MODEL_NAME = "gemini-nano-banana-2.1"
private const val FALLBACK_MODEL_NAME = "gemini-3.1-flash-lite-image"
private const val PRIMARY_TIMEOUT_MS = 60_000L
private const val FALLBACK_TIMEOUT_MS = 45_000L

private val PERSONAL_KEY_IMAGE_MODELS = listOf(
    "gemini-nano-banana-2.1" to "Nano Banana 3 (My Key)",
    "gemini-3.1-flash-lite-image" to "Nano Banana Lite (My Key)",
    "gemini-3.1-flash-image-preview" to "Nano Banana 3 (My Key)",
    "gemini-3-pro-image-preview" to "Nano Banana Pro (My Key)"
)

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

private class DirectApiHttpException(
    val statusCode: Int,
    override val message: String
) : Exception(message)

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
        blendingNotes: String,
        personalApiKey: String? = null
    ): FaceSwapResult {
        val trimmedKey = personalApiKey?.trim().orEmpty()
        if (trimmedKey.isNotEmpty()) {
            return swapFaceWithPersonalApiKey(
                targetBitmap = targetBitmap,
                faceReferenceBitmap = faceReferenceBitmap,
                blendingNotes = blendingNotes,
                apiKey = trimmedKey
            )
        }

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

    private suspend fun swapFaceWithPersonalApiKey(
        targetBitmap: Bitmap,
        faceReferenceBitmap: Bitmap,
        blendingNotes: String,
        apiKey: String
    ): FaceSwapResult = withContext(Dispatchers.IO) {
        val promptText = buildPromptText(blendingNotes)
        val targetBase64 = bitmapToJpegBase64(targetBitmap)
        val faceBase64 = bitmapToJpegBase64(faceReferenceBitmap)

        val requestBody = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray()
                            .put(JSONObject().put("text", promptText))
                            .put(
                                JSONObject().put(
                                    "inline_data",
                                    JSONObject()
                                        .put("mime_type", "image/jpeg")
                                        .put("data", targetBase64)
                                )
                            )
                            .put(
                                JSONObject().put(
                                    "inline_data",
                                    JSONObject()
                                        .put("mime_type", "image/jpeg")
                                        .put("data", faceBase64)
                                )
                            )
                    )
                )
            )
            put(
                "generationConfig",
                JSONObject().put("responseModalities", JSONArray().put("IMAGE"))
            )
        }.toString()

        var lastError: Exception? = null
        for ((modelId, displayLabel) in PERSONAL_KEY_IMAGE_MODELS) {
            currentCoroutineContext().ensureActive()
            try {
                val bitmap = withTimeout(PRIMARY_TIMEOUT_MS) {
                    callGeminiRestImageEndpoint(
                        modelId = modelId,
                        apiKey = apiKey,
                        requestBody = requestBody
                    )
                }
                return@withContext FaceSwapResult(bitmap = bitmap, modelUsed = displayLabel)
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Personal key model $modelId timed out; trying next", e)
                lastError = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: DirectApiHttpException) {
                val isRetriable = e.statusCode == 404 ||
                    e.statusCode == 429 ||
                    e.statusCode == 503 ||
                    e.statusCode == 504
                if (!isRetriable) {
                    throw e
                }
                Log.w(TAG, "Personal key model $modelId returned HTTP ${e.statusCode}; trying next")
                lastError = e
            }
        }

        throw lastError ?: IllegalStateException("Face swap failed with your personal API key.")
    }

    private fun callGeminiRestImageEndpoint(
        modelId: String,
        apiKey: String,
        requestBody: String
    ): Bitmap {
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            // Pass user's personal API key in header rather than URL query params.
            setRequestProperty("x-goog-api-key", apiKey)
        }

        try {
            connection.outputStream.use { out ->
                out.write(requestBody.toByteArray(Charsets.UTF_8))
            }

            val statusCode = connection.responseCode
            val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (statusCode !in 200..299) {
                val parsedMessage = runCatching {
                    JSONObject(responseText).optJSONObject("error")?.optString("message")
                }.getOrNull()?.takeIf { it.isNotBlank() }
                    ?: "Gemini API returned HTTP $statusCode"
                throw DirectApiHttpException(statusCode, parsedMessage)
            }

            return parseImageFromRestResponse(responseText)
        } finally {
            connection.disconnect()
        }
    }

    private fun parseImageFromRestResponse(responseText: String): Bitmap {
        val root = JSONObject(responseText)
        val candidates = root.optJSONArray("candidates")
        val firstCandidate = candidates?.optJSONObject(0)
        val parts = firstCandidate?.optJSONObject("content")?.optJSONArray("parts")
        var textMessage: String? = null

        if (parts != null) {
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                val inlineData = part.optJSONObject("inlineData") ?: part.optJSONObject("inline_data")
                val b64 = inlineData?.optString("data")
                if (!b64.isNullOrBlank()) {
                    val bytes = Base64.decode(b64, Base64.DEFAULT)
                    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (decoded != null) return decoded
                }
                val txt = part.optString("text")
                if (txt.isNotBlank() && textMessage == null) {
                    textMessage = txt
                }
            }
        }

        val blockReason = root.optJSONObject("promptFeedback")?.optString("blockReason")
            ?.takeIf { it.isNotBlank() }
        throw IllegalStateException(
            textMessage
                ?: blockReason?.let { "Request was blocked by safety policy ($it)." }
                ?: "No face-swapped image was returned. Try clearer front-facing portraits."
        )
    }

    private fun bitmapToJpegBase64(bitmap: Bitmap): String {
        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)
        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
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

    private fun buildPromptText(blendingNotes: String): String {
        val trimmedNotes = blendingNotes.trim()
        val notesInstruction = if (trimmedNotes.isNotEmpty()) {
            "\nAdditional Blending Notes from the user (follow these carefully): $trimmedNotes"
        } else {
            ""
        }

        return """
            Perform a photorealistic face swap between these two images.
            - Image 1 is the TARGET IMAGE: keep the exact scene, background, body, pose, clothing, framing, camera angle, and ambient lighting from Image 1.
            - Image 2 is the FACE REFERENCE: transfer this person's facial identity, eyes, eyebrows, nose, mouth, and facial structure onto the person in Image 1.

            Requirements:
            1. Preserve the exact composition, background, outfit, and body posture of Image 1.
            2. Match the head pose, gaze direction, skin tone, shadow direction, highlights, and color grading naturally to Image 1.
            3. Ensure seamless hairline, jaw, and neck blending with realistic photographic texture and zero artifacts.$notesInstruction
        """.trimIndent()
    }

    private fun buildSwapPrompt(
        targetBitmap: Bitmap,
        faceReferenceBitmap: Bitmap,
        blendingNotes: String
    ) = content {
        text(buildPromptText(blendingNotes))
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
