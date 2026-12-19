package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.AiHubViewModel
import com.example.ai.AiTabState
import com.example.data.WorldCatalog
import com.example.ui.theme.AdventureBlue
import com.example.ui.theme.AdventureBlueDark
import com.example.ui.theme.ForestEmerald
import com.example.ui.theme.KingdomCardDark
import com.example.ui.theme.KingdomNight
import com.example.ui.theme.ScarfOrange
import com.example.ui.theme.ScarfOrangeDark
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.TreasureGold
import com.example.ui.theme.VolcanoMagenta
import java.util.Locale

@Composable
fun AiCompanionHubScreen(
    coins: Int,
    currentWorldId: Int,
    currentLevelId: Int,
    isOnline: Boolean,
    aiViewModel: AiHubViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Voice Coach, 1 = Strategist, 2 = Soundtrack Studio
    var promptInput by remember { mutableStateOf("") }
    var moodInput by remember { mutableStateOf("Heroic upbeat adventure with marimba, bright flute, and warm strings") }
    var micDeniedNote by remember { mutableStateOf<String?>(null) }

    val voiceState by aiViewModel.voiceCoachState.collectAsStateWithLifecycle()
    val strategistState by aiViewModel.strategistState.collectAsStateWithLifecycle()
    val soundtrackState by aiViewModel.soundtrackState.collectAsStateWithLifecycle()
    val currentWorld = WorldCatalog.byId(currentWorldId)

    // Optional on-device TTS readback for the Voice Coach tab
    val tts = remember {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.US
            }
        }
        instance
    }
    DisposableEffect(tts) {
        onDispose { tts.stop(); tts.shutdown() }
    }

    LaunchedEffect(voiceState) {
        if (voiceState is AiTabState.Success) {
            tts.speak((voiceState as AiTabState.Success).text, TextToSpeech.QUEUE_FLUSH, null, "coach_reply")
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val spoken = matches?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            promptInput = spoken
            aiViewModel.sendVoiceCoachMessage(spoken)
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            micDeniedNote = null
            try {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Ask Pip your Voice Coach...")
                }
                speechLauncher.launch(intent)
            } catch (_: Exception) {
                micDeniedNote = "Voice input unavailable on this device. You can type your question below."
            }
        } else {
            micDeniedNote = "Microphone permission declined. Type your message to Pip instead."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF2D195E), KingdomNight)))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        ScreenTopBar(
            title = "AI Companion Hub",
            coins = coins,
            onBack = onBack,
        )

        if (!isOnline) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ScarfOrange.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, ScarfOrange),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Text(
                    text = "Offline mode: Connect to the internet to use the optional AI Companion Hub. Core gameplay, audio, and saves remain 100% offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TreasureGold,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val tabs = listOf(
                Triple(0, "Voice Coach", Icons.Filled.Mic),
                Triple(1, "Strategist (High Think)", Icons.Filled.Psychology),
                Triple(2, "Soundtrack Studio", Icons.Filled.MusicNote),
            )
            tabs.forEach { (idx, label, icon) ->
                FilterChip(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    leadingIcon = { androidx.compose.material3.Icon(icon, contentDescription = null) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VolcanoMagenta,
                        selectedLabelColor = SoftWhite,
                        selectedLeadingIconColor = SoftWhite,
                    ),
                )
            }
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Left input panel
            Surface(
                modifier = Modifier.weight(0.95f).fillMaxSize(),
                shape = RoundedCornerShape(22.dp),
                color = KingdomCardDark,
                border = BorderStroke(1.5.dp, SoftWhite.copy(alpha = 0.2f)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    when (activeTab) {
                        0 -> {
                            Text("Pip • Live Voice Coach", style = MaterialTheme.typography.titleLarge, color = TreasureGold)
                            Text("Ask for fast timing tips or boss callouts via voice or text.", style = MaterialTheme.typography.bodyMedium, color = SoftWhite.copy(alpha = 0.78f))
                            OutlinedTextField(
                                value = promptInput,
                                onValueChange = { promptInput = it },
                                placeholder = { Text("How do I dodge the Level 20 boss charge?") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                            )
                            micDeniedNote?.let {
                                Text(it, style = MaterialTheme.typography.labelSmall, color = TreasureGold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CartoonButton(
                                    text = "SPEAK",
                                    icon = Icons.Filled.Mic,
                                    topColor = ForestEmerald,
                                    bottomColor = Color(0xFF12733A),
                                    onClick = {
                                        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                        if (hasPerm) {
                                            try {
                                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                                }
                                                speechLauncher.launch(intent)
                                            } catch (_: Exception) {
                                                micDeniedNote = "Voice recognizer unavailable; please type your message."
                                            }
                                        } else {
                                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                CartoonButton(
                                    text = "SEND",
                                    icon = Icons.Filled.Send,
                                    topColor = AdventureBlue,
                                    bottomColor = AdventureBlueDark,
                                    onClick = { aiViewModel.sendVoiceCoachMessage(promptInput) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        1 -> {
                            Text("Strategy Oracle (gemini-4-carbon)", style = MaterialTheme.typography.titleLarge, color = TreasureGold)
                            Text("Uses HIGH thinking mode for deep 3-star routes and boss strategies.", style = MaterialTheme.typography.bodyMedium, color = SoftWhite.copy(alpha = 0.78f))
                            OutlinedTextField(
                                value = promptInput,
                                onValueChange = { promptInput = it },
                                placeholder = { Text("Plan a 3-star run for World ${currentWorld.id} Level $currentLevelId") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 2,
                            )
                            CartoonButton(
                                text = "ANALYZE STRATEGY",
                                icon = Icons.Filled.AutoAwesome,
                                topColor = ScarfOrange,
                                bottomColor = ScarfOrangeDark,
                                onClick = {
                                    val q = promptInput.ifBlank { "Give me a complete 3-star route and boss strategy for ${currentWorld.name}." }
                                    aiViewModel.askStrategist(q, currentLevelId, currentWorld.name)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        else -> {
                            Text("Soundtrack Studio (lyria-4)", style = MaterialTheme.typography.titleLarge, color = TreasureGold)
                            Text("Design custom loopable orchestral/cartoon soundtrack prompts for ${currentWorld.name}.", style = MaterialTheme.typography.bodyMedium, color = SoftWhite.copy(alpha = 0.78f))
                            OutlinedTextField(
                                value = moodInput,
                                onValueChange = { moodInput = it },
                                placeholder = { Text("Describe tempo, instruments, mood...") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 2,
                            )
                            CartoonButton(
                                text = "COMPOSE ARRANGEMENT",
                                icon = Icons.Filled.MusicNote,
                                topColor = VolcanoMagenta,
                                bottomColor = Color(0xFF7B1FA2),
                                onClick = { aiViewModel.composeSoundtrack(currentWorld.name, moodInput) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            // Right streaming output panel
            val activeState = when (activeTab) {
                0 -> voiceState
                1 -> strategistState
                else -> soundtrackState
            }
            Surface(
                modifier = Modifier.weight(1.25f).fillMaxSize(),
                shape = RoundedCornerShape(22.dp),
                color = KingdomNight.copy(alpha = 0.85f),
                border = BorderStroke(1.5.dp, TreasureGold.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    when (activeState) {
                        AiTabState.Idle -> {
                            Text(
                                text = "Ready when you are! Ask a question or pick a mood on the left. All core gameplay, 100 levels, and 10 synthesized soundtracks work offline anytime.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = SoftWhite.copy(alpha = 0.72f),
                            )
                        }
                        AiTabState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(color = TreasureGold, modifier = Modifier.width(24.dp).height(24.dp))
                                Text("Thinking...", style = MaterialTheme.typography.titleMedium, color = TreasureGold)
                            }
                        }
                        is AiTabState.Streaming -> {
                            Text(activeState.text, style = MaterialTheme.typography.bodyLarge, color = SoftWhite)
                        }
                        is AiTabState.Success -> {
                            Text(activeState.text, style = MaterialTheme.typography.bodyLarge, color = SoftWhite)
                        }
                        is AiTabState.Error -> {
                            Text(
                                text = activeState.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color(0xFFFF8A80),
                            )
                        }
                    }
                }
            }
        }
    }
}
