package com.example.eazytalk.api

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import org.json.JSONArray
import org.json.JSONObject

object GeminiClient {
    // TODO: Masukkan API Key Gemini Anda di sini untuk mengaktifkan AI Translate
    const val GEMINI_API_KEY = "YOUR_GEMINI_API_KEY_HERE"

    private val client = HttpClient(OkHttp)

    suspend fun generateContent(prompt: String): String {
        if (GEMINI_API_KEY == "YOUR_GEMINI_API_KEY_HERE" || GEMINI_API_KEY.isEmpty()) {
            throw IllegalStateException("Gemini API Key belum dikonfigurasi.")
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-lite:generateContent?key=${GEMINI_API_KEY}"
        
        // Build JSON request body using org.json
        val partsArray = JSONArray().put(JSONObject().put("text", prompt))
        val contentsArray = JSONArray().put(JSONObject().put("parts", partsArray))
        val requestBody = JSONObject().put("contents", contentsArray).toString()

        val response = client.post(url) {
            contentType(ContentType.Application.Json)
            setBody(requestBody)
        }

        val responseText = response.bodyAsText()
        
        try {
            val jsonResponse = JSONObject(responseText)
            
            // Check for API errors
            if (jsonResponse.has("error")) {
                val errorObj = jsonResponse.getJSONObject("error")
                val message = errorObj.optString("message", "Unknown API error")
                throw Exception("API Error: $message")
            }
            
            val candidates = jsonResponse.getJSONArray("candidates")
            val firstCandidate = candidates.getJSONObject(0)
            val content = firstCandidate.getJSONObject("content")
            val parts = content.getJSONArray("parts")
            val firstPart = parts.getJSONObject(0)
            return firstPart.getString("text")
        } catch (e: Exception) {
            throw Exception("Gagal mengurai respon API Gemini. Response: $responseText. Error: ${e.message}", e)
        }
    }
}
