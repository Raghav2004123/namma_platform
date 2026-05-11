package com.namma.platform.utils

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

class KannadaTTSHelper(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isReady = false
    private var pendingText: String? = null
    private var onReadyCallback: (() -> Unit)? = null

    init {
        tts = TextToSpeech(context, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            // Try Kannada first, fallback to Hindi, then English
            val kannada = Locale("kn", "IN")
            val hindi = Locale("hi", "IN")

            val result = tts?.setLanguage(kannada)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.w("TTS", "Kannada not supported, trying Hindi")
                val hindiResult = tts?.setLanguage(hindi)
                if (hindiResult == TextToSpeech.LANG_MISSING_DATA || hindiResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale.ENGLISH)
                }
            }

            tts?.setSpeechRate(0.85f)  // Slightly slower for clarity
            tts?.setPitch(1.0f)

            isReady = true
            pendingText?.let { speak(it) }
            pendingText = null
            onReadyCallback?.invoke()
        } else {
            Log.e("TTS", "TextToSpeech initialization failed")
        }
    }

    fun speak(text: String) {
        if (!isReady) {
            pendingText = text
            return
        }
        tts?.stop()
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "NammaPlatform_${System.currentTimeMillis()}")
    }

    fun setOnReadyCallback(callback: () -> Unit) {
        onReadyCallback = callback
        if (isReady) callback()
    }

    fun stop() {
        tts?.stop()
    }

    fun isSpeaking(): Boolean = tts?.isSpeaking == true

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
