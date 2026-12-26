package dz.oran.ilham.core.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.Locale

class VoiceInput(private val context: Context) {
    private var recognizer: SpeechRecognizer? = null

    fun available(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun start(onResult: (String) -> Unit, onError: () -> Unit) {
        if (!available()) { onError(); return }
        val languages = listOf("ar-DZ", "ar-SA", Locale.getDefault().toLanguageTag()).distinct()
        fun attempt(index: Int) {
            recognizer?.destroy()
            val speech = runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrElse { onError(); return }
            recognizer = speech
            speech.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onError(error: Int) {
                    if (index + 1 < languages.size) attempt(index + 1) else onError()
                }
                override fun onResults(results: Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (text.isNullOrBlank()) onError() else onResult(text)
                }
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languages[index])
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languages[index])
            }
            runCatching { speech.startListening(intent) }.onFailure {
                if (index + 1 < languages.size) attempt(index + 1) else onError()
            }
        }
        attempt(0)
    }

    fun destroy() { recognizer?.destroy(); recognizer = null }
}
