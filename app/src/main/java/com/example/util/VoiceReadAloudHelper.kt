package com.example.util

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale
import java.util.UUID

class VoiceReadAloudController(context: Context) {
    private var tts: TextToSpeech? = null
    var isReady by mutableStateOf(false)
        private set
    var hasTtsError by mutableStateOf(false)
        private set
    var isSpeaking by mutableStateOf(false)
        private set
    var activeTag by mutableStateOf<String?>(null)
        private set
    var usingFallbackEnglishVoice by mutableStateOf(false)
        private set

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            isReady = status == TextToSpeech.SUCCESS
            hasTtsError = status != TextToSpeech.SUCCESS
            if (isReady) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        isSpeaking = true
                    }

                    override fun onDone(utteranceId: String?) {
                        isSpeaking = false
                        activeTag = null
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        isSpeaking = false
                        activeTag = null
                        hasTtsError = true
                    }
                })
            }
        }
    }

    fun speak(tag: String, text: String, isUrdu: Boolean) {
        val engine = tts ?: return
        if (!isReady) return

        val preferredLocale = if (isUrdu) Locale.forLanguageTag("ur-PK") else Locale.US
        var langResult = engine.setLanguage(preferredLocale)
        usingFallbackEnglishVoice = false

        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            if (isUrdu) {
                langResult = engine.setLanguage(Locale.forLanguageTag("ur"))
            }
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                // Fall back to English locale gracefully instead of silently failing
                val enResult = engine.setLanguage(Locale.US)
                if (enResult == TextToSpeech.LANG_MISSING_DATA || enResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    hasTtsError = true
                    isSpeaking = false
                    activeTag = null
                    return
                }
                usingFallbackEnglishVoice = isUrdu
            }
        }

        hasTtsError = false
        engine.setSpeechRate(0.92f)
        activeTag = tag
        isSpeaking = true
        val res = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        if (res == TextToSpeech.ERROR) {
            isSpeaking = false
            activeTag = null
            hasTtsError = true
        }
    }

    fun speakOrStop(tag: String, text: String, isUrdu: Boolean) {
        if (isSpeaking && activeTag == tag) {
            stop()
            return
        }
        speak(tag, text, isUrdu)
    }

    fun stop() {
        tts?.stop()
        isSpeaking = false
        activeTag = null
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}

@Composable
fun rememberVoiceReadAloud(): VoiceReadAloudController {
    val context = LocalContext.current
    val controller = remember(context) { VoiceReadAloudController(context) }
    DisposableEffect(controller) {
        onDispose { controller.shutdown() }
    }
    return controller
}
