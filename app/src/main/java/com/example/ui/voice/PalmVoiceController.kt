package com.example.ui.voice

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.data.model.PalmReadingReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

enum class NarrationLanguage(val label: String, val locale: Locale) {
    ENGLISH("English", Locale("en", "IN")),
    HINDI("हिन्दी (Hindi)", Locale("hi", "IN"))
}

enum class PlaybackState {
    STOPPED, PLAYING, PAUSED
}

data class VoiceUiState(
    val isReady: Boolean = false,
    val language: NarrationLanguage = NarrationLanguage.ENGLISH,
    val speed: Float = 1.0f,
    val playbackState: PlaybackState = PlaybackState.STOPPED,
    val activeNarrationId: String? = null,
    val activeTitle: String = "",
    val currentChunkIndex: Int = 0,
    val totalChunks: Int = 0,
    val noticeMessage: String? = null
)

class PalmVoiceController(context: Context) {

    private val _state = MutableStateFlow(VoiceUiState())
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    private var tts: TextToSpeech? = null
    private var chunks: List<String> = emptyList()
    private var currentIndex: Int = 0

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        val idx = utteranceId?.removePrefix("chunk_")?.toIntOrNull() ?: return
                        currentIndex = idx
                        _state.update { it.copy(currentChunkIndex = idx) }
                    }

                    override fun onDone(utteranceId: String?) {
                        val idx = utteranceId?.removePrefix("chunk_")?.toIntOrNull() ?: return
                        if (_state.value.playbackState != PlaybackState.PLAYING) return
                        val next = idx + 1
                        if (next < chunks.size) {
                            currentIndex = next
                            speakCurrentChunk()
                        } else {
                            currentIndex = 0
                            chunks = emptyList()
                            _state.update {
                                it.copy(
                                    playbackState = PlaybackState.STOPPED,
                                    activeNarrationId = null,
                                    activeTitle = "",
                                    currentChunkIndex = 0,
                                    totalChunks = 0
                                )
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.update {
                            it.copy(
                                playbackState = PlaybackState.STOPPED,
                                noticeMessage = "Voice narration encountered an audio error."
                            )
                        }
                    }
                })
                applyLanguage(_state.value.language)
                _state.update { it.copy(isReady = true) }
            } else {
                _state.update {
                    it.copy(
                        isReady = false,
                        noticeMessage = "Text-to-Speech engine is unavailable on this device."
                    )
                }
            }
        }
    }

    fun setLanguage(language: NarrationLanguage) {
        val wasPlaying = _state.value.playbackState == PlaybackState.PLAYING
        if (wasPlaying) stop()
        _state.update { it.copy(language = language, noticeMessage = null) }
        applyLanguage(language)
    }

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 1.75f)
        _state.update { it.copy(speed = clamped) }
        tts?.setSpeechRate(clamped)
        if (_state.value.playbackState == PlaybackState.PLAYING && chunks.isNotEmpty()) {
            tts?.stop()
            speakCurrentChunk()
        }
    }

    fun speakWholeReport(report: PalmReadingReport) {
        val lang = _state.value.language
        val script = if (lang == NarrationLanguage.HINDI) {
            listOf(
                report.hindiSections.overview.ifBlank { report.sections.traditionConventionNote },
                report.hindiSections.personality.ifBlank { report.sections.personality },
                report.hindiSections.career.ifBlank { report.sections.career },
                report.hindiSections.money.ifBlank { report.sections.money },
                report.hindiSections.marriageAndRelationships.ifBlank { report.sections.marriageAndRelationships },
                report.hindiSections.generalVitality.ifBlank { report.sections.generalVitality },
                report.hindiSections.strengths.ifBlank { report.sections.strengths },
                report.hindiSections.cautions.ifBlank { report.sections.cautions },
                report.hindiSections.leftVsRightComparison.ifBlank { report.sections.leftVsRightComparison }
            ).joinToString(". ")
        } else {
            buildString {
                append("Hast Rekha reading for ${report.profile.name}. ")
                append("${report.sections.traditionConventionNote} ")
                append("Personality. ${report.sections.personality} ")
                append("Career. ${report.sections.career} ")
                append("Money. ${report.sections.money} ")
                append("Marriage and Relationships. ${report.sections.marriageAndRelationships} ")
                append("General Vitality. ${report.sections.generalVitality} ")
                append("Strengths. ${report.sections.strengths} ")
                append("Cautions. ${report.sections.cautions} ")
                append("Left versus Right comparison. ${report.sections.leftVsRightComparison}")
            }
        }
        startNarration(
            id = "full_report",
            title = "Full Palm Reading",
            text = script
        )
    }

    fun speakSection(sectionId: String, title: String, englishText: String, hindiText: String) {
        val text = if (_state.value.language == NarrationLanguage.HINDI) {
            hindiText.ifBlank { englishText }
        } else {
            englishText
        }
        startNarration(id = sectionId, title = title, text = text)
    }

    fun togglePlayPause() {
        when (_state.value.playbackState) {
            PlaybackState.PLAYING -> pause()
            PlaybackState.PAUSED -> resume()
            PlaybackState.STOPPED -> Unit
        }
    }

    fun pause() {
        if (_state.value.playbackState != PlaybackState.PLAYING) return
        _state.update { it.copy(playbackState = PlaybackState.PAUSED) }
        tts?.stop()
    }

    fun resume() {
        if (_state.value.playbackState != PlaybackState.PAUSED || chunks.isEmpty()) return
        _state.update { it.copy(playbackState = PlaybackState.PLAYING) }
        speakCurrentChunk()
    }

    fun stop() {
        _state.update {
            it.copy(
                playbackState = PlaybackState.STOPPED,
                activeNarrationId = null,
                activeTitle = "",
                currentChunkIndex = 0,
                totalChunks = 0
            )
        }
        currentIndex = 0
        chunks = emptyList()
        tts?.stop()
    }

    private fun startNarration(id: String, title: String, text: String) {
        if (!_state.value.isReady) {
            _state.update { it.copy(noticeMessage = "Text-to-Speech is still initializing.") }
            return
        }
        applyLanguage(_state.value.language)
        tts?.setSpeechRate(_state.value.speed)

        val split = splitIntoSentences(text)
        if (split.isEmpty()) return
        chunks = split
        currentIndex = 0

        _state.update {
            it.copy(
                playbackState = PlaybackState.PLAYING,
                activeNarrationId = id,
                activeTitle = title,
                currentChunkIndex = 0,
                totalChunks = split.size
            )
        }
        speakCurrentChunk()
    }

    private fun speakCurrentChunk() {
        val engine = tts ?: return
        val text = chunks.getOrNull(currentIndex) ?: return
        val params = Bundle()
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, "chunk_$currentIndex")
    }

    private fun applyLanguage(language: NarrationLanguage) {
        val engine = tts ?: return
        val result = engine.setLanguage(language.locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            val fallback = if (language == NarrationLanguage.ENGLISH) {
                engine.setLanguage(Locale.US)
            } else {
                result
            }
            if (fallback == TextToSpeech.LANG_MISSING_DATA || fallback == TextToSpeech.LANG_NOT_SUPPORTED) {
                _state.update {
                    it.copy(
                        noticeMessage = if (language == NarrationLanguage.HINDI) {
                            "Hindi voice data may not be installed on this device; check Android Text-to-Speech settings."
                        } else {
                            "Voice language pack not available."
                        }
                    )
                }
            }
        } else {
            _state.update { it.copy(noticeMessage = null) }
        }
    }

    private fun splitIntoSentences(text: String): List<String> {
        return text
            .split(Regex("(?<=[.!?।])\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
