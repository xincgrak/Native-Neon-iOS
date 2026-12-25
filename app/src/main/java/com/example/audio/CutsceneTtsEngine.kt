package com.example.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.game.model.CutsceneScene
import com.example.game.model.DialogSpeaker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class SpeakerVoiceProfile(
    val pitch: Float,
    val speechRate: Float
)

/**
 * On-device Android TextToSpeech narrator for cutscenes and connected stage dialogs.
 * Reads the currently displayed scene title & dialogue aloud with distinct speaker pitch/rate profiles.
 */
object CutsceneTtsEngine {
    private val lock = Any()
    private var tts: TextToSpeech? = null
    private var initialized = false
    private var initAttempted = false

    @Volatile private var enabled = true
    @Volatile private var appInForeground = true
    private var pendingUtterance: Triple<String, Float, Float>? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    fun voiceProfileFor(speaker: DialogSpeaker): SpeakerVoiceProfile = when (speaker) {
        DialogSpeaker.DIRECTOR_VEX -> SpeakerVoiceProfile(pitch = 0.88f, speechRate = 1.00f)
        DialogSpeaker.OPERATIVE_K7 -> SpeakerVoiceProfile(pitch = 1.00f, speechRate = 1.05f)
        DialogSpeaker.ARMORY_CORE -> SpeakerVoiceProfile(pitch = 1.15f, speechRate = 1.06f)
        DialogSpeaker.BROKER_NYX -> SpeakerVoiceProfile(pitch = 1.12f, speechRate = 1.08f)
        DialogSpeaker.ORBITAL_RELAY -> SpeakerVoiceProfile(pitch = 1.05f, speechRate = 1.02f)
        DialogSpeaker.CORE_TELEMETRY -> SpeakerVoiceProfile(pitch = 0.82f, speechRate = 0.96f)
    }

    fun formatSpokenText(scene: CutsceneScene): String {
        val cleanTitle = scene.title.trim()
        val cleanBody = scene.dialogue.trim()
        return if (cleanTitle.isEmpty()) {
            cleanBody
        } else if (cleanTitle.endsWith(".") || cleanTitle.endsWith("!") || cleanTitle.endsWith("?")) {
            "$cleanTitle $cleanBody"
        } else {
            "$cleanTitle. $cleanBody"
        }
    }

    fun init(context: Context) {
        synchronized(lock) {
            if (initAttempted) return
            initAttempted = true
            val appCtx = context.applicationContext
            try {
                lateinit var engineRef: TextToSpeech
                engineRef = TextToSpeech(appCtx) { status ->
                    val queuedAfterInit: Triple<String, Float, Float>?
                    synchronized(lock) {
                        if (status == TextToSpeech.SUCCESS) {
                            val langRes = engineRef.setLanguage(Locale.US)
                            if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                                runCatching { engineRef.setLanguage(Locale.getDefault()) }
                            }
                            engineRef.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                                override fun onStart(utteranceId: String?) {
                                    _isSpeaking.value = true
                                }

                                override fun onDone(utteranceId: String?) {
                                    _isSpeaking.value = false
                                }

                                @Deprecated("Deprecated in Java")
                                override fun onError(utteranceId: String?) {
                                    _isSpeaking.value = false
                                }

                                override fun onError(utteranceId: String?, errorCode: Int) {
                                    _isSpeaking.value = false
                                }

                                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                                    _isSpeaking.value = false
                                }
                            })
                            initialized = true
                            queuedAfterInit = pendingUtterance
                            pendingUtterance = null
                        } else {
                            initialized = false
                            queuedAfterInit = null
                        }
                    }
                    if (queuedAfterInit != null && enabled && appInForeground) {
                        speakInternal(queuedAfterInit.first, queuedAfterInit.second, queuedAfterInit.third)
                    }
                }
                tts = engineRef
            } catch (_: Throwable) {
                initialized = false
            }
        }
    }

    fun speakScene(scene: CutsceneScene, context: Context? = null) {
        if (context != null && !initAttempted) {
            init(context)
        }
        val text = formatSpokenText(scene)
        if (text.isBlank()) return
        val voice = voiceProfileFor(scene.speakerEnum)
        speakText(text, voice.pitch, voice.speechRate)
    }

    fun speakText(text: String, pitch: Float = 1.0f, speechRate: Float = 1.0f) {
        if (!enabled || !appInForeground || text.isBlank()) {
            stop()
            return
        }
        val ready: Boolean
        synchronized(lock) {
            ready = initialized && tts != null
            if (!ready) {
                pendingUtterance = Triple(text, pitch, speechRate)
                return
            }
        }
        speakInternal(text, pitch, speechRate)
    }

    private fun speakInternal(text: String, pitch: Float, speechRate: Float) {
        synchronized(lock) {
            val engine = tts ?: return
            if (!initialized || !enabled || !appInForeground) return
            try {
                engine.setPitch(pitch.coerceIn(0.6f, 1.5f))
                engine.setSpeechRate(speechRate.coerceIn(0.7f, 1.4f))
                val utteranceId = UUID.randomUUID().toString()
                val params = Bundle()
                engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
                _isSpeaking.value = true
            } catch (_: Throwable) {
                _isSpeaking.value = false
            }
        }
    }

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        if (!isEnabled) {
            stop()
        }
    }

    fun setAppForeground(inForeground: Boolean) {
        appInForeground = inForeground
        if (!inForeground) {
            stop()
        }
    }

    fun stop() {
        synchronized(lock) {
            pendingUtterance = null
            _isSpeaking.value = false
            try {
                tts?.stop()
            } catch (_: Throwable) {
            }
        }
    }

    fun release() {
        synchronized(lock) {
            pendingUtterance = null
            _isSpeaking.value = false
            initialized = false
            initAttempted = false
            try {
                tts?.stop()
                tts?.shutdown()
            } catch (_: Throwable) {
            }
            tts = null
        }
    }
}
