package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.remote.GeminiApiService
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Hast Rekha - Palm Reading", appName)
    }

    @Test
    fun `default model is gemini-3_5-flash-lite and normalizes cleanly`() {
        assertEquals("gemini-3.5-flash-lite", GeminiApiService.DEFAULT_MODEL_ID)
        assertEquals("gemini-3.5-flash-lite", GeminiApiService.normalizeModelId(null))
        assertEquals("gemini-3.5-flash-lite", GeminiApiService.normalizeModelId("   "))
        assertEquals("gemini-3.5-flash-lite", GeminiApiService.normalizeModelId("models/gemini-3.5-flash-lite"))
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent",
            GeminiApiService.endpointForModel("models/gemini-3.5-flash-lite")
        )
    }

    @Test
    fun `request payload matches v1beta generateContent format and response skips thought parts`() {
        val schema = JSONObject().put("type", "OBJECT")
        val body = GeminiApiService.buildGenerateContentBody(
            prompt = "Inspect palm",
            images = listOf("BASE64_IMG"),
            temperature = 0.1,
            responseSchema = schema
        )
        val parsedReq = JSONObject(body)
        val parts = parsedReq.getJSONArray("contents").getJSONObject(0).getJSONArray("parts")
        assertEquals("image/jpeg", parts.getJSONObject(0).getJSONObject("inlineData").getString("mimeType"))
        assertEquals("Inspect palm", parts.getJSONObject(1).getString("text"))
        assertEquals("application/json", parsedReq.getJSONObject("generationConfig").getString("responseMimeType"))

        val fakeResponse = """
            {
              "candidates": [
                {
                  "finishReason": "STOP",
                  "content": {
                    "parts": [
                      {"thought": true, "text": "internal reasoning"},
                      {"text": "{\"isValidPalm\":true}"}
                    ]
                  }
                }
              ]
            }
        """.trimIndent()
        val extracted = GeminiApiService.extractTextFromResponseJson(fakeResponse)
        assertEquals("{\"isValidPalm\":true}", extracted)
    }
}
