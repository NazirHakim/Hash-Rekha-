package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.model.DominantHand
import com.example.data.model.Gender
import com.example.data.model.HandAnalysisDetail
import com.example.data.model.HindiReadingSections
import com.example.data.model.NormalizedPoint
import com.example.data.model.PalmLineReading
import com.example.data.model.PalmLineType
import com.example.data.model.PalmReadingReport
import com.example.data.model.PalmSide
import com.example.data.model.PalmValidationResult
import com.example.data.model.ReadingSections
import com.example.data.model.UserProfile
import com.example.util.ImageUtils
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.UUID
import java.util.concurrent.TimeUnit

sealed class GeminiException(message: String) : Exception(message) {
    class NoInternet : GeminiException("No internet connection detected. Please check Wi-Fi or mobile data and try again.")
    class MissingApiKey : GeminiException("No Gemini API key configured. Please enter your API key in Settings, or try the Sample Reading.")
    class InvalidApiKey : GeminiException("Your Gemini API key was rejected (invalid or unauthorized). Please verify it in Settings.")
    class QuotaExceeded : GeminiException("Gemini API quota or rate limit reached. Please wait a moment or check your Google AI Studio quota.")
    class ParseOrServiceError(detail: String) : GeminiException(detail)
}

@JsonClass(generateAdapter = true)
data class GeminiAnalysisPayload(
    val primaryHand: String = "right",
    val leftHand: HandAnalysisDetail = HandAnalysisDetail(),
    val rightHand: HandAnalysisDetail = HandAnalysisDetail(),
    val sections: ReadingSections = ReadingSections(),
    val hindiSections: HindiReadingSections = HindiReadingSections()
)

class GeminiApiService(private val context: Context) {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun validatePalmPhoto(
        apiKey: String,
        bitmap: Bitmap,
        expectedSide: PalmSide,
        modelId: String = DEFAULT_MODEL_ID
    ): PalmValidationResult = withContext(Dispatchers.IO) {
        ensurePreconditions(apiKey)

        val imageB64 = ImageUtils.encodeBitmapToBase64Jpeg(bitmap, maxDim = 768, quality = 85)
        val expectedText = if (expectedSide == PalmSide.LEFT) "LEFT palm" else "RIGHT palm"

        val prompt = """
            You are inspecting a photo for an Indian palmistry app (Hast Rekha).
            The user was asked to photograph their $expectedText facing the camera (palmar side visible).
            Check:
            1. Is this clearly an open human palm (palmar surface with fingers/palm creases visible)?
            2. Is the photo reasonably sharp and well-lit (not severely blurry, dark, or obscured)?
            3. Which hand is shown? Remember: looking straight at an un-mirrored photo of the palm facing the camera:
               - A LEFT palm has the thumb on the RIGHT side of the image and pinky on the LEFT side.
               - A RIGHT palm has the thumb on the LEFT side of the image and pinky on the RIGHT side.
               (Also allow for minor wrist rotation, and if uncertain set detectedHand to "unknown".)

            Provide a short, polite, specific feedbackMessage. If valid and matching $expectedText, confirm clearly. If blurry, not a palm, or wrong hand, clearly ask for a retake explaining why.
        """.trimIndent()

        val requestJson = buildGenerateContentBody(
            prompt = prompt,
            images = listOf(imageB64),
            temperature = 0.1,
            responseSchema = buildValidationResponseSchema()
        )

        val rawText = executeGeminiCall(apiKey, modelId, requestJson)
        val cleaned = extractJsonObject(rawText)
        val adapter = moshi.adapter(PalmValidationResult::class.java)
        adapter.fromJson(cleaned)
            ?: throw GeminiException.ParseOrServiceError("Could not interpret photo check response. Please try again.")
    }

    suspend fun analyzePalms(
        apiKey: String,
        profile: UserProfile,
        leftBitmap: Bitmap,
        rightBitmap: Bitmap,
        leftPath: String,
        rightPath: String,
        modelId: String = DEFAULT_MODEL_ID
    ): PalmReadingReport = withContext(Dispatchers.IO) {
        ensurePreconditions(apiKey)

        val leftB64 = ImageUtils.encodeBitmapToBase64Jpeg(leftBitmap, maxDim = 1024, quality = 88)
        val rightB64 = ImageUtils.encodeBitmapToBase64Jpeg(rightBitmap, maxDim = 1024, quality = 88)

        val primaryHand = determinePrimaryHand(profile)
        val conventionRule = when (profile.gender) {
            Gender.MALE -> "User gender is Male: apply the traditional Hasta Samudrika Shastra convention where the RIGHT hand is primary (present choices and future direction) and the LEFT hand represents inherited/innate traits. Explicitly note that palmistry traditions vary across schools."
            Gender.FEMALE -> "User gender is Female: apply the traditional Hasta Samudrika Shastra convention where the LEFT hand is primary (present choices and future direction) and the RIGHT hand represents inherited/innate traits. Explicitly note that palmistry traditions vary across schools."
            Gender.PREFER_NOT_TO_SAY -> "Gender is not specified: use the user's dominant hand (${profile.dominantHand.label}) as primary (${primaryHand.label}), and the other hand for innate/supporting traits. Explicitly note that palmistry traditions vary across schools."
        }

        val prompt = """
            You are an expert, respectful scholar of Indian palmistry (Hasta Samudrika Shastra).
            You are given TWO images in order:
            - Image 1: The user's LEFT palm.
            - Image 2: The user's RIGHT palm.

            User profile:
            - Name: ${profile.name}
            - Gender: ${profile.gender.label}
            - Dominant hand: ${profile.dominantHand.label}
            - Date of birth: ${profile.dateOfBirth}
            - Time of birth: ${profile.timeOfBirth.ifBlank { "Not provided" }}
            - Place of birth: ${profile.placeOfBirth.ifBlank { "Not provided" }}

            Traditional Hand Convention:
            $conventionRule

            STRICT ETHICAL & ACCURACY RULES:
            1. Only report lines and features you can actually observe in each image. If a line (such as Sun Line or Marriage Line or Fate Line) is faint or not clearly visible on that image, set "isVisible": false, "visibilityConfidence": 0.0 to 0.35, "points": [], and honestly state in "observed" that it is not clearly visible in the photo. NEVER invent or fabricate unseen lines.
            2. Use warm, positive, balanced, empowering language.
            3. NEVER predict death, serious illness, lifespan length, or guaranteed wealth/lottery. Provide NO medical, financial, or legal advice. Frame everything as traditional Hasta Samudrika Shastra interpretation for entertainment and self-reflection.
            4. For EVERY visible line on EACH hand, provide 4 to 7 normalized (x, y) coordinates from 0.0 to 1.0 tracing the actual crease on that specific photo (where 0,0 is top-left and 1,1 is bottom-right).
            5. Include all 6 line keys in BOTH leftHand.lines and rightHand.lines:
               "life" (Life Line / Jeevan Rekha), "head" (Head Line / Mastishk Rekha), "heart" (Heart Line / Hridaya Rekha), "fate" (Fate Line / Bhagya Rekha), "sun" (Sun Line / Surya Rekha), "marriage" (Marriage Line / Vivah Rekha).
            6. Cover mounts (Guru/Jupiter, Shani/Saturn, Surya/Sun, Budha/Mercury, Shukra/Venus, Chandra/Moon, Mangal/Mars), hand shape (elemental type), and finger features on both hands.
            7. Provide natural, respectful Hindi (Devanagari script) narration summaries in "hindiSections" so the user can listen in Hindi.
            8. Set primaryHand to "${primaryHand.name.lowercase()}".
        """.trimIndent()

        val requestJson = buildGenerateContentBody(
            prompt = prompt,
            images = listOf(leftB64, rightB64),
            temperature = 0.35,
            responseSchema = buildAnalysisResponseSchema()
        )

        val rawText = executeGeminiCall(apiKey, modelId, requestJson)
        val cleaned = extractJsonObject(rawText)
        val adapter = moshi.adapter(GeminiAnalysisPayload::class.java)
        val payload = adapter.fromJson(cleaned)
            ?: throw GeminiException.ParseOrServiceError("Could not parse the palm reading output. Please try again.")

        val normalizedLeft = normalizeHandDetail(payload.leftHand)
        val normalizedRight = normalizeHandDetail(payload.rightHand)

        PalmReadingReport(
            id = UUID.randomUUID().toString(),
            createdAtMillis = System.currentTimeMillis(),
            isSample = false,
            profile = profile,
            primaryHand = primaryHand,
            leftHandPhotoPath = leftPath,
            rightHandPhotoPath = rightPath,
            leftHand = normalizedLeft,
            rightHand = normalizedRight,
            sections = payload.sections,
            hindiSections = payload.hindiSections
        )
    }

    private fun normalizeHandDetail(detail: HandAnalysisDetail): HandAnalysisDetail {
        val byKey = detail.lines.associateBy { it.lineKey.lowercase().trim() }
        val canonicalLines = PalmLineType.entries.map { type ->
            val found = byKey[type.key]
            if (found != null) {
                val clampedPoints = found.points.map { pt ->
                    NormalizedPoint(pt.x.coerceIn(0.02f, 0.98f), pt.y.coerceIn(0.02f, 0.98f))
                }
                found.copy(
                    lineKey = type.key,
                    displayName = type.displayName,
                    sanskritName = found.sanskritName.ifBlank { type.sanskritName },
                    visibilityConfidence = found.visibilityConfidence.coerceIn(0f, 1f),
                    points = if (found.isVisible) clampedPoints else emptyList()
                )
            } else {
                PalmLineReading(
                    lineKey = type.key,
                    displayName = type.displayName,
                    sanskritName = type.sanskritName,
                    isVisible = false,
                    visibilityConfidence = 0f,
                    points = emptyList(),
                    observed = "Not clearly visible in this photograph.",
                    traditionalMeaning = "Could not be reliably observed in the captured image."
                )
            }
        }
        return detail.copy(lines = canonicalLines)
    }

    private fun determinePrimaryHand(profile: UserProfile): PalmSide {
        return when (profile.gender) {
            Gender.MALE -> PalmSide.RIGHT
            Gender.FEMALE -> PalmSide.LEFT
            Gender.PREFER_NOT_TO_SAY -> {
                if (profile.dominantHand == DominantHand.LEFT) PalmSide.LEFT
                else PalmSide.RIGHT
            }
        }
    }

    private fun ensurePreconditions(apiKey: String) {
        if (apiKey.isBlank()) throw GeminiException.MissingApiKey()
        if (!isNetworkAvailable()) throw GeminiException.NoInternet()
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun executeGeminiCall(apiKey: String, modelId: String, jsonBody: String): String {
        val url = endpointForModel(modelId)
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey.trim())
            .addHeader("Content-Type", "application/json")
            .post(jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        val response = try {
            client.newCall(request).execute()
        } catch (_: UnknownHostException) {
            throw GeminiException.NoInternet()
        } catch (_: SocketTimeoutException) {
            throw GeminiException.ParseOrServiceError("Request timed out while contacting Gemini. Please check your connection and try again.")
        } catch (_: IOException) {
            throw GeminiException.NoInternet()
        }

        val bodyString = response.body?.string().orEmpty()
        if (!response.isSuccessful) {
            val lower = bodyString.lowercase()
            when {
                response.code == 401 || response.code == 403 ||
                    lower.contains("api_key_invalid") ||
                    lower.contains("api key not valid") ||
                    lower.contains("permission_denied") -> {
                    throw GeminiException.InvalidApiKey()
                }
                response.code == 429 || lower.contains("resource_exhausted") || lower.contains("quota") -> {
                    throw GeminiException.QuotaExceeded()
                }
                else -> {
                    val msg = extractErrorMessage(bodyString).ifBlank {
                        "Gemini service returned HTTP ${response.code}. Please try again."
                    }
                    throw GeminiException.ParseOrServiceError(msg)
                }
            }
        }

        return extractTextFromResponseJson(bodyString)
    }

    private fun extractErrorMessage(body: String): String {
        return runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("")
    }

    companion object {
        /**
         * Single source of truth for the default Gemini model used across photo verification and full analysis.
         */
        const val DEFAULT_MODEL_ID = "gemini-3.5-flash-lite"

        val MODEL_PRESETS = listOf(
            "gemini-3.5-flash-lite",
            "gemini-3.5-flash"
        )

        fun normalizeModelId(rawModelId: String?): String {
            val cleaned = rawModelId.orEmpty()
                .trim()
                .removePrefix("models/")
                .trim()
            return cleaned.ifBlank { DEFAULT_MODEL_ID }
        }

        fun endpointForModel(modelId: String): String {
            val clean = normalizeModelId(modelId)
            return "https://generativelanguage.googleapis.com/v1beta/models/$clean:generateContent"
        }

        internal fun buildGenerateContentBody(
            prompt: String,
            images: List<String>,
            temperature: Double,
            responseSchema: JSONObject? = null
        ): String {
            val parts = JSONArray()
            for (b64 in images) {
                parts.put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject()
                            .put("mimeType", "image/jpeg")
                            .put("data", b64)
                    )
                )
            }
            parts.put(JSONObject().put("text", prompt))

            val content = JSONObject()
                .put("role", "user")
                .put("parts", parts)

            val genConfig = JSONObject()
                .put("temperature", temperature)
                .put("responseMimeType", "application/json")
            if (responseSchema != null) {
                genConfig.put("responseSchema", responseSchema)
            }

            return JSONObject()
                .put("contents", JSONArray().put(content))
                .put("generationConfig", genConfig)
                .toString()
        }

        internal fun extractTextFromResponseJson(bodyString: String): String {
            return try {
                val root = JSONObject(bodyString)
                val promptFeedback = root.optJSONObject("promptFeedback")
                val blockReason = promptFeedback?.optString("blockReason").orEmpty()
                if (blockReason.isNotBlank()) {
                    throw GeminiException.ParseOrServiceError("Request was blocked ($blockReason). Please retake a clear, well-lit palm photo.")
                }

                val candidates = root.optJSONArray("candidates")
                if (candidates == null || candidates.length() == 0) {
                    throw GeminiException.ParseOrServiceError("Gemini returned no analysis candidates. Please retake a clearer photo.")
                }

                val firstCandidate = candidates.getJSONObject(0)
                val finishReason = firstCandidate.optString("finishReason", "")
                if (finishReason == "SAFETY" || finishReason == "RECITATION") {
                    throw GeminiException.ParseOrServiceError("Gemini stopped generating ($finishReason). Please retake a clear palm photo.")
                }

                val content = firstCandidate.optJSONObject("content")
                    ?: throw GeminiException.ParseOrServiceError("Gemini returned an empty response. Please try again.")
                val parts = content.optJSONArray("parts")
                    ?: throw GeminiException.ParseOrServiceError("Gemini returned no content parts. Please try again.")

                val textBuilder = StringBuilder()
                for (i in 0 until parts.length()) {
                    val part = parts.getJSONObject(i)
                    // Gemini 3.x models may include reasoning parts marked with "thought": true; exclude them from JSON parsing
                    if (!part.optBoolean("thought", false)) {
                        textBuilder.append(part.optString("text", ""))
                    }
                }
                val result = textBuilder.toString()
                if (result.isBlank()) {
                    throw GeminiException.ParseOrServiceError("Gemini returned empty output. Please try again.")
                }
                if (finishReason == "MAX_TOKENS") {
                    // Still allow extractJsonObject if complete, otherwise Moshi error is caught cleanly
                }
                result
            } catch (e: GeminiException) {
                throw e
            } catch (_: Exception) {
                throw GeminiException.ParseOrServiceError("Unexpected response format from Gemini.")
            }
        }

        internal fun extractJsonObject(raw: String): String {
            val trimmed = raw.trim()
            val withoutFences = trimmed
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            val start = withoutFences.indexOf('{')
            val end = withoutFences.lastIndexOf('}')
            return if (start >= 0 && end > start) {
                withoutFences.substring(start, end + 1)
            } else {
                withoutFences
            }
        }

        private fun buildValidationResponseSchema(): JSONObject {
            val props = JSONObject()
                .put("isValidPalm", JSONObject().put("type", "BOOLEAN"))
                .put(
                    "detectedHand",
                    JSONObject()
                        .put("type", "STRING")
                        .put("enum", JSONArray().put("left").put("right").put("unknown"))
                )
                .put("isBlurry", JSONObject().put("type", "BOOLEAN"))
                .put("confidence", JSONObject().put("type", "NUMBER"))
                .put("feedbackMessage", JSONObject().put("type", "STRING"))

            return JSONObject()
                .put("type", "OBJECT")
                .put("properties", props)
                .put(
                    "required",
                    JSONArray()
                        .put("isValidPalm")
                        .put("detectedHand")
                        .put("isBlurry")
                        .put("confidence")
                        .put("feedbackMessage")
                )
        }

        private fun buildAnalysisResponseSchema(): JSONObject {
            val pointSchema = JSONObject()
                .put("type", "OBJECT")
                .put(
                    "properties",
                    JSONObject()
                        .put("x", JSONObject().put("type", "NUMBER"))
                        .put("y", JSONObject().put("type", "NUMBER"))
                )
                .put("required", JSONArray().put("x").put("y"))

            val lineSchema = JSONObject()
                .put("type", "OBJECT")
                .put(
                    "properties",
                    JSONObject()
                        .put("lineKey", JSONObject().put("type", "STRING"))
                        .put("displayName", JSONObject().put("type", "STRING"))
                        .put("sanskritName", JSONObject().put("type", "STRING"))
                        .put("isVisible", JSONObject().put("type", "BOOLEAN"))
                        .put("visibilityConfidence", JSONObject().put("type", "NUMBER"))
                        .put("points", JSONObject().put("type", "ARRAY").put("items", pointSchema))
                        .put("observed", JSONObject().put("type", "STRING"))
                        .put("traditionalMeaning", JSONObject().put("type", "STRING"))
                )
                .put(
                    "required",
                    JSONArray()
                        .put("lineKey")
                        .put("displayName")
                        .put("sanskritName")
                        .put("isVisible")
                        .put("visibilityConfidence")
                        .put("points")
                        .put("observed")
                        .put("traditionalMeaning")
                )

            val mountSchema = JSONObject()
                .put("type", "OBJECT")
                .put(
                    "properties",
                    JSONObject()
                        .put("name", JSONObject().put("type", "STRING"))
                        .put("prominence", JSONObject().put("type", "STRING"))
                        .put("observed", JSONObject().put("type", "STRING"))
                        .put("meaning", JSONObject().put("type", "STRING"))
                )
                .put("required", JSONArray().put("name").put("prominence").put("observed").put("meaning"))

            fun buildHandSchema(): JSONObject = JSONObject()
                .put("type", "OBJECT")
                .put(
                    "properties",
                    JSONObject()
                        .put("handShape", JSONObject().put("type", "STRING"))
                        .put("fingerFeatures", JSONObject().put("type", "STRING"))
                        .put("lines", JSONObject().put("type", "ARRAY").put("items", lineSchema))
                        .put("mounts", JSONObject().put("type", "ARRAY").put("items", mountSchema))
                )
                .put("required", JSONArray().put("handShape").put("fingerFeatures").put("lines").put("mounts"))

            val sectionsSchema = JSONObject()
                .put("type", "OBJECT")
                .put(
                    "properties",
                    JSONObject()
                        .put("traditionConventionNote", JSONObject().put("type", "STRING"))
                        .put("personality", JSONObject().put("type", "STRING"))
                        .put("career", JSONObject().put("type", "STRING"))
                        .put("money", JSONObject().put("type", "STRING"))
                        .put("marriageAndRelationships", JSONObject().put("type", "STRING"))
                        .put("generalVitality", JSONObject().put("type", "STRING"))
                        .put("strengths", JSONObject().put("type", "STRING"))
                        .put("cautions", JSONObject().put("type", "STRING"))
                        .put("leftVsRightComparison", JSONObject().put("type", "STRING"))
                )
                .put(
                    "required",
                    JSONArray()
                        .put("traditionConventionNote")
                        .put("personality")
                        .put("career")
                        .put("money")
                        .put("marriageAndRelationships")
                        .put("generalVitality")
                        .put("strengths")
                        .put("cautions")
                        .put("leftVsRightComparison")
                )

            val hindiSectionsSchema = JSONObject()
                .put("type", "OBJECT")
                .put(
                    "properties",
                    JSONObject()
                        .put("overview", JSONObject().put("type", "STRING"))
                        .put("personality", JSONObject().put("type", "STRING"))
                        .put("career", JSONObject().put("type", "STRING"))
                        .put("money", JSONObject().put("type", "STRING"))
                        .put("marriageAndRelationships", JSONObject().put("type", "STRING"))
                        .put("generalVitality", JSONObject().put("type", "STRING"))
                        .put("strengths", JSONObject().put("type", "STRING"))
                        .put("cautions", JSONObject().put("type", "STRING"))
                        .put("leftVsRightComparison", JSONObject().put("type", "STRING"))
                )
                .put(
                    "required",
                    JSONArray()
                        .put("overview")
                        .put("personality")
                        .put("career")
                        .put("money")
                        .put("marriageAndRelationships")
                        .put("generalVitality")
                        .put("strengths")
                        .put("cautions")
                        .put("leftVsRightComparison")
                )

            return JSONObject()
                .put("type", "OBJECT")
                .put(
                    "properties",
                    JSONObject()
                        .put("primaryHand", JSONObject().put("type", "STRING"))
                        .put("leftHand", buildHandSchema())
                        .put("rightHand", buildHandSchema())
                        .put("sections", sectionsSchema)
                        .put("hindiSections", hindiSectionsSchema)
                )
                .put(
                    "required",
                    JSONArray()
                        .put("primaryHand")
                        .put("leftHand")
                        .put("rightHand")
                        .put("sections")
                        .put("hindiSections")
                )
        }
    }
}
