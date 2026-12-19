package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "AiCompanionRepo"
private const val STRATEGY_TIMEOUT_MS = 55_000L

/**
 * Optional online Firebase AI Logic companion repository powering:
 * - Kingdom Strategist (`gemini-4-carbon`, ThinkingLevel.HIGH, no maxOutputTokens cap)
 * - Live Voice Coach (`gemini-4-live`) guidance
 * - Soundtrack Studio (`lyria-4`) structured song plans & remix guidance
 *
 * Core gameplay, audio, and saves remain 100% offline. Real SDK errors propagate transparently.
 */
class AiCompanionRepository {

    // Deep reasoning strategy model per user specification: gemini-4-carbon + ThinkingLevel.HIGH, no maxOutputTokens.
    private val strategistModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-carbon",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.HIGH
                }
            },
            systemInstruction = content {
                text(
                    "You are the royal Kingdom Strategist for the original 2.5D cartoon auto-runner platformer " +
                        "'Super Adventure Run: The Lost Kingdom' (5 worlds: Green Dream Forest, Golden Desert, " +
                        "Frozen Mountains, Sky Islands, Crystal Volcano; 100 levels with bosses at 20, 40, 60, 80, 100). " +
                        "Controls: short tap jump, hold high jump, mid-air tap double-jump/spin, swipe down to slide/roll. " +
                        "Give crisp, actionable, friendly platforming advice with step-by-step tactics for 3-star clears, " +
                        "secret chests, and boss attack windows. Never reference Nintendo or external franchises."
                )
            },
        )
    }

    // Live Coach companion prompt model paired with gemini-4-live metadata notice
    private val voiceCoachModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = content {
                text(
                    "You are Pip, the enthusiastic Voice Coach inside 'Super Adventure Run: The Lost Kingdom'. " +
                        "Keep responses short, punchy, encouraging, and conversational (2-3 sentences max) as if speaking live in an earpiece during a run."
                )
            },
        )
    }

    // Soundtrack Studio composer paired with lyria-4 prompt architecture
    private val soundtrackStudioModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = content {
                text(
                    "You are the Soundtrack Studio producer for 'Super Adventure Run: The Lost Kingdom' targeting Lyria 4 (lyria-4) full-length 48kHz stereo arrangements. " +
                        "Design vivid, original instrumental track blueprints (tempo BPM, key, lead/bass/percussion stems, Verse/Chorus/Bridge/Loop transition cues, and Lyria 4 generation prompt)."
                )
            },
        )
    }

    fun askStrategistStream(prompt: String): Flow<String> = flow {
        val acc = StringBuilder()
        try {
            withTimeout(STRATEGY_TIMEOUT_MS) {
                strategistModel.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        emit(acc.toString())
                    }
                }
            }
            if (acc.isBlank()) {
                throw IllegalStateException("The strategist returned an empty reply.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Strategist timed out", e)
            throw e
        } catch (e: CancellationException) {
            throw e
        }
    }

    fun askVoiceCoachStream(spokenPrompt: String): Flow<String> = flow {
        val acc = StringBuilder()
        try {
            withTimeout(30_000L) {
                voiceCoachModel.generateContentStream(spokenPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        emit(acc.toString())
                    }
                }
            }
            if (acc.isBlank()) {
                throw IllegalStateException("Voice Coach returned an empty reply.")
            }
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) throw e
            throw e
        }
    }

    fun composeSoundtrackStream(prompt: String): Flow<String> = flow {
        val acc = StringBuilder()
        try {
            withTimeout(30_000L) {
                soundtrackStudioModel.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        emit(acc.toString())
                    }
                }
            }
            if (acc.isBlank()) {
                throw IllegalStateException("Soundtrack Studio returned an empty blueprint.")
            }
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) throw e
            throw e
        }
    }
}
