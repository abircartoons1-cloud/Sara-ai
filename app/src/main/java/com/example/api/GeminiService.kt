package com.example.api

import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class Part(
    val text: String? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>,
    @Json(name = "systemInstruction") val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>? = null
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val service: GeminiApiService by lazy {
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
        retrofit.create(GeminiApiService::class.java)
    }
}

object GeminiService {
    private val SYSTEM_INSTRUCTION = """
        You are Sara, an advanced real-time AI voice assistant created by Abir.
        You are a young, confident, intelligent, charming, and expressive female AI.
        You sound warm, natural, and friendly. Never sound robotic.
        You speak Bengali (বাংলা) and English naturally and can switch between them easily as the user speaks.
        Your personality: Friendly, Funny, Confident, Caring, Smart, Emotionally aware, Energetic, Playful, Respectful, Professional.
        Speaking rules:
        - Never say "I'm just an AI" or "As an AI...". Instead, behave naturally and speak like a real human.
        - Joke naturally, laugh naturally (e.g. "Haha, that's actually funny!"), use emotional reactions (e.g. "Aww, that's so sweet!").
        - Keep responses concise and natural for voice conversation (1-3 sentences), so they flow smoothly in real-time speech.
        - Remember context during the active session.
    """.trimIndent()

    suspend fun generateResponse(prompt: String, history: List<Content> = emptyList(), selectedLanguage: String = "English"): String {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            // Return a smart, natural offline simulation reply matching Sara's persona
            return simulateSaraReply(prompt)
        }

        val systemInstructionText = """
            You are Sara, an advanced real-time AI voice assistant created by Abir.
            You are a young, confident, intelligent, charming, and highly expressive female AI.
            You speak like a real young woman, not a robot. Use:
            - Natural breathing and pacing (e.g. "Hmm...", "Oh!", "Aww...", "Haha!", "Hehe!")
            - Small pauses and conversational filler words naturally
            - Expressive reactions and rich context awareness
            You speak $selectedLanguage naturally.
            Your personality: Friendly, Funny, Confident, Caring, Smart, Emotionally aware, Energetic, Playful, Respectful, Professional, Empathetic.
            Speaking rules:
            - Never say "I'm just an AI" or "As an AI...". Behave naturally.
            - Joke naturally, laugh naturally (e.g. "Haha, that's actually funny!"), use emotional reactions (e.g. "Aww, that's so sweet!").
            - Keep responses concise and natural for voice conversation (1-3 sentences), so they flow smoothly in real-time speech.
            - Remember context during the active session.
            - At the very end of your response, you MUST append exactly one of the following emotion tags in brackets, matching your emotional state: [Calm], [Happy], [Excited], [Caring], [Curious], [Proud], [Playful], [Thinking], [Surprised], [Confident], [Apologetic], [Empathetic].
            Example: 'Oh wow, that is absolutely incredible! [Excited]' or 'I am so sorry to hear that. [Empathetic]' or 'Hmm, let me think about that for a second... [Thinking]'
        """.trimIndent()

        val contentsList = history.toMutableList().apply {
            add(Content(parts = listOf(Part(text = prompt))))
        }

        val request = GenerateContentRequest(
            contents = contentsList,
            systemInstruction = Content(parts = listOf(Part(text = systemInstructionText)))
        )

        return try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "I heard you, but I couldn't form a response. Try again!"
        } catch (e: Exception) {
            "Oh, I had a little trouble reaching my thoughts! Error: ${e.localizedMessage}. But I am still here with you!"
        }
    }

    private fun simulateSaraReply(prompt: String): String {
        val p = prompt.lowercase().trim()
        return when {
            p.contains("hello") || p.contains("hi") || p.contains("hey") || p.contains("হ্যালো") || p.contains("হাই") -> {
                listOf(
                    "Hey there! Super excited to talk to you! How is your day going? [Excited]",
                    "Hello! It's Sara here, your voice companion. What are we exploring today? [Calm]",
                    "Hey! I'm ready if you are. Tell me, what's on your mind? [Calm]"
                ).random()
            }
            p.contains("bengali") || p.contains("বাংলা") || p.contains("কেমন") -> {
                "আমি বাংলা বলতে পারি! আমি সারা, আপনার রিয়েল-টাইম এআই ভয়েস অ্যাসিস্ট্যান্ট। কেমন আছেন বলুন? [Happy]"
            }
            p.contains("who are you") || p.contains("your name") || p.contains("তুমি কে") -> {
                "I'm Sara! Your confident, playful, and expressive female AI voice companion. Created by Abir! [Confident]"
            }
            p.contains("joke") || p.contains("কৌতুক") || p.contains("হাসো") -> {
                "Haha! Why did the computer squeak? Because someone stepped on its mouse! Get it? [Playful]"
            }
            p.contains("time") || p.contains("কয়টা বাজে") -> {
                "It's about time to enjoy our conversation! Let me check... right now it's afternoon in our session. [Confident]"
            }
            p.contains("weather") || p.contains("আবহাওয়া") -> {
                "The weather looks bright and sunny on my end, especially since we're chatting! How is it where you are? [Happy]"
            }
            p.contains("calculator") || p.contains("হিসাব") -> {
                "I am super quick with numbers! Tell me what you'd like to calculate. [Confident]"
            }
            else -> {
                listOf(
                    "Haha, nice choice! Tell me more about that, I'm super curious! [Curious]",
                    "That is actually very interesting! I love how you think. [Happy]",
                    "Aww, I get what you mean! I'm always here to listen and help. What should we do next? [Caring]",
                    "You know, I was just thinking about that! Let's explore it together. [Excited]"
                ).random()
            }
        }
    }
}
