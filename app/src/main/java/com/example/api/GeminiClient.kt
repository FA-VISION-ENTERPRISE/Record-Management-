package com.example.api

import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// Request Representation
data class GeminiRequest(
    val contents: List<Content>,
    val systemInstruction: Content? = null
)

data class Content(
    val parts: List<Part>
)

data class Part(
    val text: String
)

// Response Representation
data class GeminiResponse(
    val candidates: List<Candidate>?
)

data class Candidate(
    val content: Content?
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

object GeminiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    // Configured with high timeouts for reliable heavy payload responses
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val service: GeminiApiService = retrofit.create(GeminiApiService::class.java)

    /**
     * Sends the current business health data context to Gemini and returns actionable recommendations.
     */
    suspend fun getBusinessAdvice(prompt: String): String {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            return "⚠️ Gemini API Key is missing. Please configure GEMINI_API_KEY in the AI Studio Secrets panel to enable real-time Prokip AI Insights."
        }

        val request = GeminiRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = prompt)))
            ),
            systemInstruction = Content(
                parts = listOf(
                    Part(text = "You are 'Prokip AI Advisor', a business intelligence expert for FA Vision Enterprise, an engineering and product enterprise operating in Ghana. You analyze Point-of-Sale, expense, outstanding debt receivables, and inventory metrics in the database. Give 3 short, powerful, bulleted recommendations to optimize revenue, solve low stock, or follow up with customers with outstanding balances. Start your response directly with the recommendations—no conversational introduction. Use GH₵ or ₵ for prices.")
                )
            )
        )

        return try {
            val response = service.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "Unable to retrieve insights at this time. Update your sales inputs and try again."
        } catch (e: Exception) {
            "An error occurred connecting to Prokip AI: ${e.localizedMessage}. Check your internet connection and API key settings."
        }
    }
}
