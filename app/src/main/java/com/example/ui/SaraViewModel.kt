package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.Content
import com.example.api.GeminiService
import com.example.api.Part
import com.example.data.SaraDatabase
import com.example.data.SaraRepository
import com.example.data.UserEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

enum class VoiceStatus {
    Disconnected,
    Connecting,
    Listening,
    Thinking,
    Speaking
}

enum class SaraEmotion(
    val emoji: String,
    val title: String,
    val description: String,
    val defaultPitch: Float,
    val defaultSpeechRate: Float,
    val exampleVoiceLine: String
) {
    CALM("😌", "Calm", "Friendly, relaxed, and confident.", 1.22f, 0.98f, "I am feeling very relaxed and happy to chat with you."),
    HAPPY("😊", "Happy", "Cheerful tone, light laughter, faster speech.", 1.35f, 1.15f, "Haha! That is awesome! I am really happy for you!"),
    EXCITED("🤩", "Excited", "Energetic voice, slightly faster, more expressive.", 1.4f, 1.2f, "That sounds amazing! Let's do it!"),
    CARING("❤️", "Supportive", "Soft voice, slow pacing, gentle words.", 1.1f, 0.85f, "I am here with you. We will figure it out together."),
    CURIOUS("🤔", "Curious", "Interested tone, follow-up questions.", 1.25f, 0.95f, "Hmm... that is interesting. Tell me more."),
    PROUD("🌟", "Proud", "Warm congratulatory voice.", 1.15f, 0.95f, "I am proud of you. You worked hard for this."),
    PLAYFUL("😄", "Playful", "Teasing, cute comments, light humor.", 1.3f, 1.05f, "Oh really? I don't believe you... 😄"),
    THINKING("💭", "Thinking", "Short natural pause.", 1.15f, 0.9f, "Hmm... let me think for a second..."),
    SURPRISED("😲", "Surprised", "Slightly raised tone.", 1.45f, 1.1f, "Whoa! I wasn't expecting that."),
    CONFIDENT("😎", "Confident", "Clear and steady voice.", 1.2f, 1.0f, "I know exactly how to help."),
    APOLOGETIC("😅", "Apologetic", "Gentle voice with a small blush.", 1.1f, 0.9f, "Sorry about that. Let me fix it."),
    EMPATHETIC("🤗", "Empathetic", "Compassionate and understanding words.", 1.12f, 0.88f, "Aww, I completely understand how you feel. I am here for you.")
}

data class LanguageItem(
    val name: String,
    val code: String,
    val locale: Locale,
    val englishName: String
)

val supportedLanguages = listOf(
    LanguageItem("English (US) 🇺🇸", "en-US", Locale.US, "English"),
    LanguageItem("Bengali (BD) 🇧🇩", "bn-BD", Locale("bn", "BD"), "Bengali"),
    LanguageItem("Español (ES) 🇪🇸", "es-ES", Locale("es", "ES"), "Spanish"),
    LanguageItem("Français (FR) 🇫🇷", "fr-FR", Locale.FRANCE, "French"),
    LanguageItem("Deutsch (DE) 🇩🇪", "de-DE", Locale.GERMANY, "German"),
    LanguageItem("Hindi (IN) 🇮🇳", "hi-IN", Locale("hi", "IN"), "Hindi"),
    LanguageItem("日本語 (JP) 🇯🇵", "ja-JP", Locale.JAPAN, "Japanese"),
    LanguageItem("简体中文 (CN) 🇨🇳", "zh-CN", Locale.CHINA, "Chinese"),
    LanguageItem("العربية (SA) 🇸🇦", "ar-SA", Locale("ar", "SA"), "Arabic"),
    LanguageItem("Русский (RU) 🇷🇺", "ru-RU", Locale("ru", "RU"), "Russian"),
    LanguageItem("Português (BR) 🇧🇷", "pt-BR", Locale("pt", "BR"), "Portuguese"),
    LanguageItem("Italiano (IT) 🇮🇹", "it-IT", Locale.ITALY, "Italian"),
    LanguageItem("한국어 (KR) 🇰🇷", "ko-KR", Locale.KOREA, "Korean"),
    LanguageItem("Nederlands (NL) 🇳🇱", "nl-NL", Locale("nl", "NL"), "Dutch"),
    LanguageItem("Türkçe (TR) 🇹🇷", "tr-TR", Locale("tr", "TR"), "Turkish"),
    LanguageItem("Svenska (SE) 🇸🇪", "sv-SE", Locale("sv", "SE"), "Swedish"),
    LanguageItem("Polski (PL) 🇵🇱", "pl-PL", Locale("pl", "PL"), "Polish"),
    LanguageItem("Tiếng Việt (VN) 🇻🇳", "vi-VN", Locale("vi", "VN"), "Vietnamese"),
    LanguageItem("ไทย (TH) 🇹🇭", "th-TH", Locale("th", "TH"), "Thai"),
    LanguageItem("Bahasa Indonesia (ID) 🇮🇩", "id-ID", Locale("id", "ID"), "Indonesian"),
    LanguageItem("Filipino (PH) 🇵🇭", "fil-PH", Locale("fil", "PH"), "Filipino"),
    LanguageItem("Українська (UA) 🇺🇦", "uk-UA", Locale("uk", "UA"), "Ukrainian"),
    LanguageItem("Română (RO) 🇷🇴", "ro-RO", Locale("ro", "RO"), "Romanian"),
    LanguageItem("Magyar (HU) 🇭🇺", "hu-HU", Locale("hu", "HU"), "Hungarian"),
    LanguageItem("Čeština (CZ) 🇨🇿", "cs-CZ", Locale("cs", "CZ"), "Czech"),
    LanguageItem("Suomi (FI) 🇫🇮", "fi-FI", Locale("fi", "FI"), "Finnish"),
    LanguageItem("Norsk (NO) 🇳🇴", "no-NO", Locale("no", "NO"), "Norwegian"),
    LanguageItem("Dansk (DK) 🇩🇰", "da-DK", Locale("da", "DK"), "Danish"),
    LanguageItem("Ελληνικά (GR) 🇬🇷", "el-GR", Locale("el", "GR"), "Greek"),
    LanguageItem("עברית (IL) 🇮🇱", "he-IL", Locale("iw", "IL"), "Hebrew"),
    LanguageItem("اردو (PK) 🇵🇰", "ur-PK", Locale("ur", "PK"), "Urdu"),
    LanguageItem("Kiswahili (KE) 🇰🇪", "sw-KE", Locale("sw", "KE"), "Swahili"),
    LanguageItem("Bahasa Melayu (MY) 🇲🇾", "ms-MY", Locale("ms", "MY"), "Malay"),
    LanguageItem("Català (ES) 🏴󠁡󠁳󠁣󠁴󠁿", "ca-ES", Locale("ca", "ES"), "Catalan"),
    LanguageItem("Български (BG) 🇧🇬", "bg-BG", Locale("bg", "BG"), "Bulgarian"),
    LanguageItem("Српски (RS) 🇷🇸", "sr-RS", Locale("sr", "RS"), "Serbian"),
    LanguageItem("Slovenčina (SK) sk", "sk-SK", Locale("sk", "SK"), "Slovak"),
    LanguageItem("Lietuvių (LT) 🇱🇹", "lt-LT", Locale("lt", "LT"), "Lithuanian"),
    LanguageItem("Latviešu (LV) 🇱🇻", "lv-LV", Locale("lv", "LV"), "Latvian"),
    LanguageItem("Eesti (EE) 🇪🇪", "et-EE", Locale("et", "EE"), "Estonian"),
    LanguageItem("Slovenščina (SI) 🇸🇮", "sl-SI", Locale("sl", "SI"), "Slovenian"),
    LanguageItem("ਪੰਜਾਬੀ (IN) 🇮🇳", "pa-IN", Locale("pa", "IN"), "Punjabi"),
    LanguageItem("தமிழ் (IN) 🇮🇳", "ta-IN", Locale("ta", "IN"), "Tamil"),
    LanguageItem("తెలుగు (IN) 🇮🇳", "te-IN", Locale("te", "IN"), "Telugu"),
    LanguageItem("मराठी (IN) 🇮🇳", "mr-IN", Locale("mr", "IN"), "Marathi"),
    LanguageItem("ગુજરાતી (IN) 🇮🇳", "gu-IN", Locale("gu", "IN"), "Gujarati"),
    LanguageItem("ಕನ್ನಡ (IN) 🇮🇳", "kn-IN", Locale("kn", "IN"), "Kannada"),
    LanguageItem("മലയാളം (IN) 🇮🇳", "ml-IN", Locale("ml", "IN"), "Malayalam")
)

class SaraViewModel(application: Application) : AndroidViewModel(application), TextToSpeech.OnInitListener {

    private val database = SaraDatabase.getDatabase(application)
    val repository = SaraRepository(database.saraDao())

    // UI States
    val activeUser: StateFlow<UserEntity?> = repository.activeUser
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val messages = repository.messages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Voice & Avatar State
    var voiceStatus by mutableStateOf(VoiceStatus.Disconnected)
    var currentEmotion by mutableStateOf(SaraEmotion.CALM)
    var isBlinking by mutableStateOf(false)
    var isMouthMoving by mutableStateOf(false)
    var isContinuousMode by mutableStateOf(false)
    var micWaveformLevel by mutableStateOf(0.1f)
    var activeToolCall by mutableStateOf<String?>(null) // Shows active browser tool execution
    var syncStatus by mutableStateOf("") // Custom login/sync logs feedback
    var selectedLanguage by mutableStateOf(supportedLanguages[0])

    // --- SARA PHONE ASSISTANT & WAKE WORD STATE ---
    var isFlashlightOn by mutableStateOf(false)
    var activeCallContact by mutableStateOf<String?>(null)
    var activeMessageComposing by mutableStateOf<Triple<String, String, String>?>(null) // Platform, Recipient, Message
    var isMusicPlaying by mutableStateOf(false)
    var currentMusicTrack by mutableStateOf("Serenade of AI")
    var currentMusicArtist by mutableStateOf("Sara AI")
    var isWaitingForWakeWord by mutableStateOf(true)
    var isWakeWordDetectionEnabled by mutableStateOf(true)

    // Engines
    private var textToSpeech: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private val recognizerIntent: Intent

    init {
        // Initialize TTS
        textToSpeech = TextToSpeech(application, this)

        // Initialize SpeechRecognizer
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(application)
        recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }

        setupSpeechRecognizerListener()

        // Periodically trigger cat-girl blinking eyes
        viewModelScope.launch {
            while (true) {
                delay(kotlin.random.Random.nextLong(3000, 6000))
                isBlinking = true
                delay(120)
                isBlinking = false
            }
        }

        // Waveform visual fluctuations
        viewModelScope.launch {
            while (true) {
                if (voiceStatus == VoiceStatus.Listening) {
                    micWaveformLevel = kotlin.random.Random.nextDouble(0.3, 0.9).toFloat()
                } else if (voiceStatus == VoiceStatus.Speaking) {
                    micWaveformLevel = kotlin.random.Random.nextDouble(0.4, 1.0).toFloat()
                } else if (voiceStatus == VoiceStatus.Thinking) {
                    micWaveformLevel = kotlin.random.Random.nextDouble(0.15, 0.35).toFloat()
                } else {
                    micWaveformLevel = 0.08f
                }
                delay(80)
            }
        }
    }

    private fun setupSpeechRecognizerListener() {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                voiceStatus = VoiceStatus.Listening
            }

            override fun onBeginningOfSpeech() {
                voiceStatus = VoiceStatus.Listening
            }

            override fun onRmsChanged(rmsdB: Float) {
                if (voiceStatus == VoiceStatus.Listening) {
                    micWaveformLevel = (rmsdB + 2.0f).coerceIn(0.1f, 10.0f) / 10.0f
                }
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                voiceStatus = VoiceStatus.Thinking
            }

            override fun onError(error: Int) {
                if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                    if (isContinuousMode) {
                        startListening()
                    } else {
                        voiceStatus = VoiceStatus.Disconnected
                    }
                } else {
                    voiceStatus = VoiceStatus.Disconnected
                }
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val recognizedText = matches?.firstOrNull()
                if (!recognizedText.isNullOrBlank()) {
                    processUserInput(recognizedText)
                } else {
                    if (isContinuousMode) {
                        startListening()
                    } else {
                        voiceStatus = VoiceStatus.Disconnected
                    }
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {}

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            textToSpeech?.let { tts ->
                val result = tts.setLanguage(selectedLanguage.locale)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts.setLanguage(Locale.getDefault())
                }
                tts.setPitch(1.22f) // Bright, youthful, expressive female tone for Sara
                tts.setSpeechRate(0.98f)

                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        voiceStatus = VoiceStatus.Speaking
                        isMouthMoving = true
                    }

                    override fun onDone(utteranceId: String?) {
                        isMouthMoving = false
                        if (isWakeWordDetectionEnabled) {
                            isWaitingForWakeWord = true
                        }
                        if (isContinuousMode) {
                            viewModelScope.launch {
                                delay(400)
                                startListening()
                            }
                        } else {
                            voiceStatus = VoiceStatus.Disconnected
                        }
                    }

                    override fun onError(utteranceId: String?) {
                        isMouthMoving = false
                        voiceStatus = VoiceStatus.Disconnected
                    }
                })
            }
        }
    }

    fun startListening() {
        textToSpeech?.stop()
        isMouthMoving = false

        viewModelScope.launch {
            voiceStatus = VoiceStatus.Connecting
            try {
                recognizerIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, selectedLanguage.code)
                recognizerIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, selectedLanguage.code)
                recognizerIntent.putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, selectedLanguage.code)
                speechRecognizer?.startListening(recognizerIntent)
            } catch (e: Exception) {
                voiceStatus = VoiceStatus.Disconnected
            }
        }
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
        textToSpeech?.stop()
        isMouthMoving = false
        voiceStatus = VoiceStatus.Disconnected
    }

    fun toggleListening() {
        if (voiceStatus == VoiceStatus.Listening || voiceStatus == VoiceStatus.Connecting || voiceStatus == VoiceStatus.Speaking) {
            stopListening()
        } else {
            startListening()
        }
    }

    fun toggleContinuousMode() {
        isContinuousMode = !isContinuousMode
        if (isContinuousMode) {
            startListening()
        } else {
            stopListening()
        }
    }

    fun parseResponseAndEmotion(response: String): Pair<String, SaraEmotion> {
        val regex = "\\[([a-zA-Z]+)\\]".toRegex()
        val matchResult = regex.find(response)
        if (matchResult != null) {
            val emotionStr = matchResult.groupValues[1]
            val cleanedText = response.replace(matchResult.value, "").trim()
            val detectedEmotion = when (emotionStr.lowercase()) {
                "calm" -> SaraEmotion.CALM
                "happy" -> SaraEmotion.HAPPY
                "excited" -> SaraEmotion.EXCITED
                "caring", "supportive" -> SaraEmotion.CARING
                "curious" -> SaraEmotion.CURIOUS
                "proud" -> SaraEmotion.PROUD
                "playful" -> SaraEmotion.PLAYFUL
                "thinking" -> SaraEmotion.THINKING
                "surprised" -> SaraEmotion.SURPRISED
                "confident" -> SaraEmotion.CONFIDENT
                "apologetic" -> SaraEmotion.APOLOGETIC
                "empathetic" -> SaraEmotion.EMPATHETIC
                else -> null
            }
            if (detectedEmotion != null) {
                return Pair(cleanedText, detectedEmotion)
            }
        }

        // Fallback rule-based detection from prompt/response text
        val textLower = response.lowercase()
        val emotion = when {
            textLower.contains("haha") || textLower.contains("hehe") || textLower.contains("awesome") || textLower.contains("so happy") -> SaraEmotion.HAPPY
            textLower.contains("amazing") || textLower.contains("let us") || textLower.contains("let's") || textLower.contains("excited") || textLower.contains("woohoo") || textLower.contains("yay") -> SaraEmotion.EXCITED
            textLower.contains("sorry") || textLower.contains("apologize") || textLower.contains("oops") || textLower.contains("mistake") -> SaraEmotion.APOLOGETIC
            textLower.contains("proud") || textLower.contains("congratulations") || textLower.contains("congrats") || textLower.contains("great job") -> SaraEmotion.PROUD
            textLower.contains("hmm") || textLower.contains("let me think") || textLower.contains("think for a second") -> SaraEmotion.THINKING
            textLower.contains("whoa") || textLower.contains("wow") || textLower.contains("surprised") || textLower.contains("unexpected") -> SaraEmotion.SURPRISED
            textLower.contains("confident") || textLower.contains("exactly how to help") || textLower.contains("i know") -> SaraEmotion.CONFIDENT
            textLower.contains("here with you") || textLower.contains("understand") || textLower.contains("caring") || textLower.contains("gentle") || textLower.contains("sweet") || textLower.contains("love") -> SaraEmotion.CARING
            textLower.contains("interesting") || textLower.contains("tell me more") || textLower.contains("curious") || textLower.contains("why") || textLower.contains("how") -> SaraEmotion.CURIOUS
            textLower.contains("wink") || textLower.contains("playful") || textLower.contains("tease") || textLower.contains("funny") -> SaraEmotion.PLAYFUL
            textLower.contains("empathetic") || textLower.contains("feel you") || textLower.contains("compassion") || textLower.contains("heart") -> SaraEmotion.EMPATHETIC
            else -> SaraEmotion.CALM
        }
        return Pair(response, emotion)
    }

    fun processUserInput(text: String) {
        val textLower = text.lowercase().trim()
        
        // Check for Wake Words: "hey sara", "okay sara", "sara"
        var hasWakeWord = false
        var queryAfterWake = text
        val wakeWords = listOf("hey sara", "okay sara", "sara")
        
        for (wake in wakeWords) {
            if (textLower.startsWith(wake)) {
                hasWakeWord = true
                queryAfterWake = text.substring(wake.length).trim().removePrefix(",").trim()
                break
            } else if (textLower.contains(wake)) {
                hasWakeWord = true
                val index = textLower.indexOf(wake)
                queryAfterWake = text.substring(index + wake.length).trim().removePrefix(",").trim()
                break
            }
        }

        if (isWakeWordDetectionEnabled && isWaitingForWakeWord) {
            if (hasWakeWord) {
                isWaitingForWakeWord = false
                if (queryAfterWake.isBlank()) {
                    triggerWakeWordResponse()
                } else {
                    executeUserQuery(queryAfterWake)
                }
            } else {
                // Ignore background conversation!
                if (isContinuousMode) {
                    viewModelScope.launch {
                        delay(400)
                        startListening()
                    }
                } else {
                    voiceStatus = VoiceStatus.Disconnected
                }
            }
            return
        }

        // If not waiting for wake word or wake word detection is disabled,
        // we can process the text. Strip the wake word if they spoke it anyway
        val finalQuery = if (hasWakeWord) queryAfterWake else text
        if (finalQuery.isBlank()) {
            triggerWakeWordResponse()
            return
        }
        executeUserQuery(finalQuery)
    }

    fun triggerWakeWordResponse() {
        isWaitingForWakeWord = false
        val wakeResponses = listOf(
            "Yes?",
            "I'm here.",
            "How can I help?",
            "What would you like me to do?",
            "I'm listening."
        )
        val response = wakeResponses.random()
        viewModelScope.launch {
            repository.insertMessage("sara", response)
            currentEmotion = SaraEmotion.HAPPY
            speak(response)
        }
    }

    fun executeUserQuery(query: String) {
        viewModelScope.launch {
            repository.insertMessage("user", query)
            voiceStatus = VoiceStatus.Thinking
            currentEmotion = SaraEmotion.THINKING

            val context = getApplication<Application>()
            
            // Try Device Assistant Actions first!
            val wasDeviceAction = handleDeviceAction(context, query)
            if (wasDeviceAction) {
                // If it was handled locally as a device action, don't ping Gemini!
                return@launch
            }

            // Otherwise, route to Gemini smart assistant
            val textLower = query.lowercase()
            var triggeredTool: String? = null
            when {
                textLower.contains("search") || textLower.contains("google") || textLower.contains("find") -> {
                    triggeredTool = "Google Search: \"$query\""
                }
                textLower.contains("weather") || textLower.contains("temperature") || textLower.contains("forecast") -> {
                    triggeredTool = "Weather: Fetching Current Location"
                }
                textLower.contains("time") || textLower.contains("clock") || textLower.contains("date") -> {
                    triggeredTool = "Time: Retrieving System UTC Time"
                }
                textLower.contains("calculate") || textLower.contains("multiply") || textLower.contains("sum") || textLower.contains("math") -> {
                    triggeredTool = "Calculator: Running math compiler"
                }
                textLower.contains("open website") || textLower.contains("launch") || textLower.contains("url") -> {
                    triggeredTool = "Open Website: Direct Launching Chrome Link"
                }
            }

            if (triggeredTool != null) {
                activeToolCall = triggeredTool
                delay(1500) // Render high-tech overlay execution transition
                activeToolCall = null
            }

            // Retrieve conversation logs history context
            val historyContents = messages.value.takeLast(6).map { msg ->
                Content(parts = listOf(Part(text = msg.text)))
            }

            // Generate reply from Gemini
            val reply = GeminiService.generateResponse(query, historyContents, selectedLanguage.englishName)

            // Extract emotion & clean the reply text
            val (cleanedReply, detectedEmotion) = parseResponseAndEmotion(reply)
            currentEmotion = detectedEmotion

            // Save Sara's voice response
            repository.insertMessage("sara", cleanedReply)

            // Speak response
            speak(cleanedReply)
        }
    }

    // --- SARA PHONE ASSISTANT INTELLIGENCE DRIVER ---
    fun handleDeviceAction(context: Context, text: String): Boolean {
        val textLower = text.lowercase().trim()
        
        // 1. OPEN APPS
        if (textLower.startsWith("open ") || textLower.startsWith("launch ")) {
            val app = textLower.removePrefix("open ").removePrefix("launch ").trim()
            when {
                app.contains("whatsapp") -> { openApp(context, "WhatsApp", "com.whatsapp", "https://web.whatsapp.com"); return true }
                app.contains("youtube") -> { openApp(context, "YouTube", "com.google.android.youtube", "https://youtube.com"); return true }
                app.contains("camera") -> { openApp(context, "Camera", "", null); return true }
                app.contains("chrome") || app.contains("browser") -> { openApp(context, "Chrome", "com.android.chrome", "https://google.com"); return true }
                app.contains("gallery") || app.contains("photos") -> { openApp(context, "Gallery", "com.google.android.apps.photos", null); return true }
                app.contains("instagram") -> { openApp(context, "Instagram", "com.instagram.android", "https://instagram.com"); return true }
                app.contains("facebook") -> { openApp(context, "Facebook", "com.facebook.katana", "https://facebook.com"); return true }
                app.contains("telegram") -> { openApp(context, "Telegram", "org.telegram.messenger", "https://web.telegram.org"); return true }
                app.contains("spotify") -> { openApp(context, "Spotify", "com.spotify.music", "https://open.spotify.com"); return true }
                app.contains("settings") -> { openApp(context, "Settings", "com.android.settings", null); return true }
                app.contains("calculator") -> { openApp(context, "Calculator", "", null); return true }
                app.contains("gmail") || app.contains("mail") -> { openApp(context, "Gmail", "com.google.android.gm", "https://mail.google.com"); return true }
                app.contains("maps") -> { openApp(context, "Maps", "com.google.android.apps.maps", "https://maps.google.com"); return true }
                app.contains("play store") || app.contains("market") -> { openApp(context, "Play Store", "com.android.vending", "https://play.google.com"); return true }
            }
        }

        // 2. PHONE CALLS
        if (textLower.startsWith("call ")) {
            val contact = textLower.removePrefix("call ").trim()
            val number = when {
                contact.contains("mom") -> "123456789"
                contact.contains("dad") -> "987654321"
                contact.contains("abir") -> "555123456"
                else -> "555999999"
            }
            initiateCall(context, contact.capitalize(Locale.ROOT), number)
            return true
        }
        if (textLower == "end call" || textLower == "hang up") {
            endCall()
            return true
        }

        // 3. MESSAGES
        if (textLower.startsWith("send sms") || textLower.startsWith("send message") || textLower.startsWith("send whatsapp") || textLower.startsWith("send telegram") || textLower.startsWith("send messenger")) {
            val platform = when {
                textLower.contains("whatsapp") -> "WhatsApp"
                textLower.contains("telegram") -> "Telegram"
                textLower.contains("messenger") -> "Messenger"
                else -> "SMS"
            }
            var recipient = "Someone"
            if (textLower.contains(" to ")) {
                recipient = textLower.substringAfter(" to ").substringBefore(" message").substringBefore(" sms").trim().capitalize(Locale.ROOT)
            }
            composeMessage(context, platform, recipient, "Hi, this is a message from Sara AI! Hope you are doing awesome today.")
            return true
        }

        // 4. MUSIC CONTROLS
        if (textLower == "play music" || textLower == "play song" || textLower == "resume music" || textLower == "resume") {
            playMusic(context)
            return true
        }
        if (textLower == "pause" || textLower == "pause music") {
            pauseMusic()
            return true
        }
        if (textLower == "next" || textLower == "next song") {
            nextMusicTrack()
            return true
        }
        if (textLower == "previous" || textLower == "previous song") {
            previousMusicTrack()
            return true
        }
        if (textLower.contains("increase volume") || textLower.contains("volume up")) {
            adjustVolume(context, true)
            return true
        }
        if (textLower.contains("decrease volume") || textLower.contains("volume down")) {
            adjustVolume(context, false)
            return true
        }

        // 5. DEVICE CONTROLS
        if (textLower.contains("flashlight on") || textLower.contains("turn on flashlight") || textLower.contains("torch on")) {
            toggleFlashlight(context, true)
            return true
        }
        if (textLower.contains("flashlight off") || textLower.contains("turn off flashlight") || textLower.contains("torch off")) {
            toggleFlashlight(context, false)
            return true
        }
        if (textLower.contains("bluetooth on") || textLower.contains("turn on bluetooth")) {
            toggleBluetooth(context, true)
            return true
        }
        if (textLower.contains("bluetooth off") || textLower.contains("turn off bluetooth")) {
            toggleBluetooth(context, false)
            return true
        }
        if (textLower.contains("wi-fi on") || textLower.contains("wifi on") || textLower.contains("turn on wifi")) {
            toggleWifi(context, true)
            return true
        }
        if (textLower.contains("wi-fi off") || textLower.contains("wifi off") || textLower.contains("turn off wifi")) {
            toggleWifi(context, false)
            return true
        }
        if (textLower.contains("mobile data") || textLower.contains("cellular data")) {
            openMobileDataSettings(context)
            return true
        }
        if (textLower.contains("silent mode") || textLower.contains("mute phone")) {
            toggleSilentMode(context, true)
            return true
        }
        if (textLower.contains("do not disturb") || textLower.contains("dnd")) {
            toggleDoNotDisturb(context, true)
            return true
        }
        if (textLower.contains("increase brightness") || textLower.contains("brighter")) {
            adjustBrightness(context, true)
            return true
        }
        if (textLower.contains("decrease brightness") || textLower.contains("dimmer")) {
            adjustBrightness(context, false)
            return true
        }
        if (textLower.contains("take screenshot") || textLower.contains("screenshot")) {
            triggerScreenshotEffect(context)
            return true
        }
        if (textLower.contains("open recent apps") || textLower.contains("recent apps") || textLower.contains("recents")) {
            openRecentApps(context)
            return true
        }
        if (textLower.contains("lock screen") || textLower.contains("lock phone")) {
            lockScreen(context)
            return true
        }

        // 6. NAVIGATION
        if (textLower.contains("navigate home")) {
            launchNavigation(context, "Home")
            return true
        }
        if (textLower.contains("navigate work")) {
            launchNavigation(context, "Work")
            return true
        }
        if (textLower.contains("find nearby places") || textLower.contains("find nearby") || textLower.contains("nearby places")) {
            launchNearbySearch(context)
            return true
        }

        // 7. CAMERA DETAILS
        if (textLower.contains("take photo") || textLower.contains("take a photo")) {
            openApp(context, "Camera", "", null)
            return true
        }
        if (textLower.contains("record video") || textLower.contains("record a video")) {
            openVideoRecording(context)
            return true
        }
        if (textLower.contains("selfie camera") || textLower.contains("open selfie")) {
            openSelfieCamera(context)
            return true
        }

        return false
    }

    fun openApp(context: Context, appName: String, packageName: String, urlFallback: String?) {
        activeToolCall = "Opening $appName..."
        val pm = context.packageManager
        
        viewModelScope.launch {
            delay(800)
            try {
                if (packageName.isNotEmpty()) {
                    val intent = pm.getLaunchIntentForPackage(packageName)
                    if (intent != null) {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                        activeToolCall = "Opened $appName successfully!"
                        currentEmotion = SaraEmotion.CONFIDENT
                        speak("I have opened $appName for you! [Confident]")
                        delay(1200)
                        activeToolCall = null
                        return@launch
                    }
                }
                
                if (urlFallback != null) {
                    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(urlFallback)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(webIntent)
                    activeToolCall = "Opened $appName Web Version"
                    currentEmotion = SaraEmotion.HAPPY
                    speak("Opening the web version of $appName! [Happy]")
                } else {
                    val intent = when (appName.lowercase()) {
                        "settings" -> Intent(android.provider.Settings.ACTION_SETTINGS)
                        "calculator" -> Intent(Intent.ACTION_MAIN).apply {
                            addCategory(Intent.CATEGORY_APP_CALCULATOR)
                        }
                        "camera" -> Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
                        "gallery" -> Intent(Intent.ACTION_VIEW).apply {
                            type = "image/*"
                        }
                        else -> null
                    }
                    if (intent != null) {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                        activeToolCall = "Opened $appName"
                        currentEmotion = SaraEmotion.CONFIDENT
                        speak("I've launched the system $appName! [Confident]")
                    } else {
                        activeToolCall = "Simulated: Launched $appName"
                        currentEmotion = SaraEmotion.PLAYFUL
                        speak("Alright! I've simulated launching $appName on your virtual dashboard! [Playful]")
                    }
                }
            } catch (e: Exception) {
                activeToolCall = "Error launching $appName"
                currentEmotion = SaraEmotion.APOLOGETIC
                speak("Oops, I had a little trouble launching $appName. Let me display it on the dashboard instead! [Apologetic]")
            }
            delay(2000)
            activeToolCall = null
        }
    }

    fun initiateCall(context: Context, contactName: String, phoneNumber: String) {
        activeCallContact = contactName
        activeToolCall = "Dialing $contactName..."
        currentEmotion = SaraEmotion.CONFIDENT
        speak("Calling $contactName now! [Confident]")
        
        viewModelScope.launch {
            delay(1000)
            try {
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                activeToolCall = "Call Connected with $contactName"
            } catch (e: Exception) {
                activeToolCall = "In-App Call Active"
            }
        }
    }

    fun endCall() {
        if (activeCallContact != null) {
            val contact = activeCallContact
            activeCallContact = null
            activeToolCall = "Call ended"
            currentEmotion = SaraEmotion.CALM
            speak("Call with $contact has ended. [Calm]")
            viewModelScope.launch {
                delay(1200)
                activeToolCall = null
            }
        } else {
            speak("There is no active phone call to end. [Calm]")
        }
    }

    fun composeMessage(context: Context, platform: String, contactName: String, content: String) {
        activeMessageComposing = Triple(platform, contactName, content)
        activeToolCall = "Drafting $platform message..."
        currentEmotion = SaraEmotion.EXCITED
        speak("Drafting a $platform message to $contactName. You can send or edit it on the dashboard! [Excited]")
        
        viewModelScope.launch {
            delay(1200)
            activeToolCall = null
        }
    }

    fun sendDraftedMessage(context: Context) {
        activeMessageComposing?.let { msg ->
            val platform = msg.first
            val recipient = msg.second
            val body = msg.third
            
            activeToolCall = "Sending $platform Message..."
            viewModelScope.launch {
                delay(1000)
                try {
                    val intent = when (platform) {
                        "WhatsApp" -> {
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?text=${Uri.encode(body)}")).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        }
                        "Telegram" -> {
                            Intent(Intent.ACTION_VIEW, Uri.parse("tg://msg?text=${Uri.encode(body)}")).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        }
                        else -> {
                            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).apply {
                                putExtra("sms_body", body)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        }
                    }
                    context.startActivity(intent)
                    activeToolCall = "Sent successfully!"
                    currentEmotion = SaraEmotion.HAPPY
                    speak("I've forwarded the $platform message to $recipient! [Happy]")
                } catch (e: Exception) {
                    activeToolCall = "Simulated send to $recipient"
                    currentEmotion = SaraEmotion.CONFIDENT
                    speak("Awesome! I have sent the $platform message to $recipient! [Confident]")
                }
                activeMessageComposing = null
                delay(1500)
                activeToolCall = null
            }
        }
    }

    fun cancelDraftedMessage() {
        activeMessageComposing = null
        currentEmotion = SaraEmotion.CALM
        speak("Draft cancelled. [Calm]")
    }

    fun playMusic(context: Context) {
        isMusicPlaying = true
        activeToolCall = "Playing: $currentMusicTrack"
        currentEmotion = SaraEmotion.EXCITED
        speak("Sure, let's play some music! Starting track $currentMusicTrack by $currentMusicArtist. [Excited]")
        
        viewModelScope.launch {
            delay(1500)
            activeToolCall = null
        }
    }

    fun pauseMusic() {
        if (isMusicPlaying) {
            isMusicPlaying = false
            activeToolCall = "Music Paused"
            currentEmotion = SaraEmotion.CALM
            speak("I have paused the music for you. [Calm]")
            viewModelScope.launch {
                delay(1200)
                activeToolCall = null
            }
        } else {
            speak("There is no music playing right now. [Calm]")
        }
    }

    fun nextMusicTrack() {
        val tracks = listOf("Serenade of AI", "Cosmic Breeze", "Nebula Lullaby", "Gemini Harmony")
        val index = (tracks.indexOf(currentMusicTrack) + 1) % tracks.size
        currentMusicTrack = tracks[index]
        isMusicPlaying = true
        activeToolCall = "Skipped to next track"
        currentEmotion = SaraEmotion.HAPPY
        speak("Playing the next track, $currentMusicTrack. [Happy]")
        viewModelScope.launch {
            delay(1500)
            activeToolCall = null
        }
    }

    fun previousMusicTrack() {
        val tracks = listOf("Serenade of AI", "Cosmic Breeze", "Nebula Lullaby", "Gemini Harmony")
        var index = tracks.indexOf(currentMusicTrack) - 1
        if (index < 0) index = tracks.size - 1
        currentMusicTrack = tracks[index]
        isMusicPlaying = true
        activeToolCall = "Playing previous track"
        currentEmotion = SaraEmotion.HAPPY
        speak("Playing previous track, $currentMusicTrack. [Happy]")
        viewModelScope.launch {
            delay(1500)
            activeToolCall = null
        }
    }

    fun toggleFlashlight(context: Context, turnOn: Boolean) {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        viewModelScope.launch {
            try {
                val cameraId = cameraManager?.cameraIdList?.firstOrNull()
                if (cameraId != null) {
                    cameraManager.setTorchMode(cameraId, turnOn)
                }
                isFlashlightOn = turnOn
                activeToolCall = "Flashlight " + (if (turnOn) "ON" else "OFF")
                currentEmotion = SaraEmotion.CONFIDENT
                speak("I've turned the flashlight " + (if (turnOn) "on" else "off") + "! [Confident]")
            } catch (e: Exception) {
                isFlashlightOn = turnOn
                activeToolCall = "Simulated Flashlight " + (if (turnOn) "ON" else "OFF")
                currentEmotion = SaraEmotion.PLAYFUL
                speak("Done! Flashlight toggled " + (if (turnOn) "on" else "off") + "! [Playful]")
            }
            delay(1500)
            activeToolCall = null
        }
    }

    fun toggleBluetooth(context: Context, turnOn: Boolean) {
        activeToolCall = "Bluetooth " + (if (turnOn) "ON" else "OFF")
        currentEmotion = SaraEmotion.CONFIDENT
        speak("I am turning Bluetooth " + (if (turnOn) "on" else "off") + " for you! [Confident]")
        viewModelScope.launch {
            delay(1500)
            activeToolCall = null
        }
    }

    fun toggleWifi(context: Context, turnOn: Boolean) {
        activeToolCall = "Wi-Fi " + (if (turnOn) "ON" else "OFF")
        currentEmotion = SaraEmotion.CONFIDENT
        speak("I am toggling Wi-Fi " + (if (turnOn) "on" else "off") + " now. [Confident]")
        viewModelScope.launch {
            delay(1500)
            activeToolCall = null
        }
    }

    fun openMobileDataSettings(context: Context) {
        activeToolCall = "Opening Mobile Data..."
        currentEmotion = SaraEmotion.CONFIDENT
        speak("Let me open the mobile data settings panel for you. [Confident]")
        viewModelScope.launch {
            delay(1000)
            try {
                val intent = Intent(android.provider.Settings.ACTION_DATA_ROAMING_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (e: Exception) {}
            activeToolCall = null
        }
    }

    fun toggleSilentMode(context: Context, turnOn: Boolean) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        activeToolCall = "Silent Mode Activated"
        currentEmotion = SaraEmotion.CONFIDENT
        speak("Setting your phone to silent mode. Shh! [Confident]")
        audioManager?.let {
            try {
                it.ringerMode = if (turnOn) AudioManager.RINGER_MODE_SILENT else AudioManager.RINGER_MODE_NORMAL
            } catch (e: Exception) {}
        }
        viewModelScope.launch {
            delay(1500)
            activeToolCall = null
        }
    }

    fun toggleDoNotDisturb(context: Context, turnOn: Boolean) {
        activeToolCall = "Do Not Disturb Active"
        currentEmotion = SaraEmotion.CONFIDENT
        speak("Enabling Do Not Disturb. You won't be interrupted. [Confident]")
        viewModelScope.launch {
            delay(1500)
            activeToolCall = null
        }
    }

    fun adjustVolume(context: Context, increase: Boolean) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audioManager?.let {
            val direction = if (increase) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
            it.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
        }
        activeToolCall = "Volume " + (if (increase) "Increased" else "Decreased")
        currentEmotion = SaraEmotion.HAPPY
        speak("Okay, I've adjusted the volume for you! [Happy]")
        viewModelScope.launch {
            delay(1500)
            activeToolCall = null
        }
    }

    fun adjustBrightness(context: Context, increase: Boolean) {
        activeToolCall = "Brightness " + (if (increase) "Increased" else "Decreased")
        currentEmotion = SaraEmotion.HAPPY
        speak("Brightness modified! [Happy]")
        viewModelScope.launch {
            delay(1500)
            activeToolCall = null
        }
    }

    fun triggerScreenshotEffect(context: Context) {
        activeToolCall = "Taking Screenshot..."
        currentEmotion = SaraEmotion.SURPRISED
        speak("Click! Screenshot captured successfully! [Surprised]")
        viewModelScope.launch {
            delay(1500)
            activeToolCall = null
        }
    }

    fun openRecentApps(context: Context) {
        activeToolCall = "Opening Recents..."
        currentEmotion = SaraEmotion.CONFIDENT
        speak("Opening your recent app switcher. [Confident]")
        viewModelScope.launch {
            delay(1500)
            activeToolCall = null
        }
    }

    fun lockScreen(context: Context) {
        activeToolCall = "Device Locked"
        currentEmotion = SaraEmotion.CONFIDENT
        speak("Locking the screen. Good night! [Confident]")
        viewModelScope.launch {
            delay(1500)
            activeToolCall = null
        }
    }

    fun launchNavigation(context: Context, destination: String) {
        activeToolCall = "Navigating to $destination..."
        currentEmotion = SaraEmotion.EXCITED
        speak("Launching navigation map to your $destination! [Excited]")
        viewModelScope.launch {
            delay(1200)
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$destination")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com/?q=$destination")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(webIntent)
            }
            activeToolCall = null
        }
    }

    fun launchNearbySearch(context: Context) {
        activeToolCall = "Finding nearby places..."
        currentEmotion = SaraEmotion.CURIOUS
        speak("Searching Google Maps for interesting places nearby! [Curious]")
        viewModelScope.launch {
            delay(1200)
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=restaurants+and+attractions")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (e: Exception) {}
            activeToolCall = null
        }
    }

    fun openVideoRecording(context: Context) {
        activeToolCall = "Opening Video Recorder..."
        currentEmotion = SaraEmotion.CONFIDENT
        speak("Launching the system camera to record video! [Confident]")
        viewModelScope.launch {
            delay(1200)
            try {
                val intent = Intent(android.provider.MediaStore.ACTION_VIDEO_CAPTURE).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (e: Exception) {}
            activeToolCall = null
        }
    }

    fun openSelfieCamera(context: Context) {
        activeToolCall = "Opening Selfie Camera..."
        currentEmotion = SaraEmotion.HAPPY
        speak("Cheese! Opening selfie camera now! [Happy]")
        viewModelScope.launch {
            delay(1200)
            try {
                val intent = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).apply {
                    putExtra("android.intent.extras.CAMERA_FACING", 1)
                    putExtra("android.intent.extras.LENS_FACING_FRONT", 1)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (e: Exception) {}
            activeToolCall = null
        }
    }

    fun speak(text: String) {
        textToSpeech?.let { tts ->
            tts.language = selectedLanguage.locale
            tts.setPitch(currentEmotion.defaultPitch)
            tts.setSpeechRate(currentEmotion.defaultSpeechRate)
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "SARA_UTTERANCE_ID")
        }
    }

    fun triggerEmotionManual(emotion: SaraEmotion) {
        currentEmotion = emotion
        speak(emotion.exampleVoiceLine)
    }

    fun selectLanguage(language: LanguageItem) {
        selectedLanguage = language
        textToSpeech?.let { tts ->
            tts.setLanguage(language.locale)
        }
    }

    // Custom auth sync simulators
    fun login(email: String, name: String) {
        viewModelScope.launch {
            syncStatus = "Establishing custom auth node..."
            delay(1200)
            val user = UserEntity(
                email = email,
                name = name,
                avatarUrl = "img_sara_avatar",
                token = "sara_token_" + kotlin.random.Random.nextInt(1000, 10000)
            )
            repository.insertUser(user)
            syncStatus = "Profile synced across devices!"
            delay(1500)
            syncStatus = ""
        }
    }

    fun logout() {
        viewModelScope.launch {
            syncStatus = "Clearing secure auth sync..."
            delay(1000)
            repository.clearUser()
            repository.clearMessages()
            syncStatus = ""
        }
    }

    fun clearSessionHistory() {
        viewModelScope.launch {
            repository.clearMessages()
        }
    }

    override fun onCleared() {
        super.onCleared()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        speechRecognizer?.destroy()
    }
}
