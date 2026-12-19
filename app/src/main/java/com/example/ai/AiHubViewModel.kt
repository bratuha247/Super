package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "AiHubViewModel"

sealed interface AiTabState {
    data object Idle : AiTabState
    data object Loading : AiTabState
    data class Streaming(val text: String) : AiTabState
    data class Success(val text: String) : AiTabState
    data class Error(val message: String) : AiTabState
}

class AiHubViewModel(
    private val repository: AiCompanionRepository = AiCompanionRepository(),
) : ViewModel() {

    private val _strategistState = MutableStateFlow<AiTabState>(AiTabState.Idle)
    val strategistState: StateFlow<AiTabState> = _strategistState.asStateFlow()

    private val _voiceCoachState = MutableStateFlow<AiTabState>(AiTabState.Idle)
    val voiceCoachState: StateFlow<AiTabState> = _voiceCoachState.asStateFlow()

    private val _soundtrackState = MutableStateFlow<AiTabState>(AiTabState.Idle)
    val soundtrackState: StateFlow<AiTabState> = _soundtrackState.asStateFlow()

    fun askStrategist(question: String, currentLevelId: Int, currentWorldName: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        val fullPrompt = "Player is currently in $currentWorldName (Level $currentLevelId of 100). Question: $trimmed"
        viewModelScope.launch {
            _strategistState.value = AiTabState.Loading
            try {
                var finalText = ""
                repository.askStrategistStream(fullPrompt).collect { partial ->
                    finalText = partial
                    _strategistState.value = AiTabState.Streaming(partial)
                }
                _strategistState.value = AiTabState.Success(finalText)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Strategist timed out", e)
                _strategistState.value = AiTabState.Error("Strategist timed out. Check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Strategist failed", e)
                _strategistState.value = AiTabState.Error(e.localizedMessage ?: "Unable to reach the Strategy Oracle right now.")
            }
        }
    }

    fun sendVoiceCoachMessage(message: String) {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _voiceCoachState.value = AiTabState.Loading
            try {
                var finalText = ""
                repository.askVoiceCoachStream(trimmed).collect { partial ->
                    finalText = partial
                    _voiceCoachState.value = AiTabState.Streaming(partial)
                }
                _voiceCoachState.value = AiTabState.Success(finalText)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voice coach timed out", e)
                _voiceCoachState.value = AiTabState.Error("Voice Coach timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice coach failed", e)
                _voiceCoachState.value = AiTabState.Error(e.localizedMessage ?: "Voice Coach requires an active online connection.")
            }
        }
    }

    fun composeSoundtrack(worldName: String, mood: String) {
        val trimmedMood = mood.trim().ifEmpty { "Upbeat heroic adventure with bright marimba and strings" }
        val prompt = "Create a custom Lyria 4 soundtrack arrangement for '$worldName' in the style: $trimmedMood."
        viewModelScope.launch {
            _soundtrackState.value = AiTabState.Loading
            try {
                var finalText = ""
                repository.composeSoundtrackStream(prompt).collect { partial ->
                    finalText = partial
                    _soundtrackState.value = AiTabState.Streaming(partial)
                }
                _soundtrackState.value = AiTabState.Success(finalText)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Soundtrack studio timed out", e)
                _soundtrackState.value = AiTabState.Error("Soundtrack Studio timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Soundtrack studio failed", e)
                _soundtrackState.value = AiTabState.Error(e.localizedMessage ?: "Unable to connect to Soundtrack Studio right now.")
            }
        }
    }
}
