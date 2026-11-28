package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.DrumPadType
import com.example.engine.MusicSynthEngine
import com.example.engine.SynthInstrument
import com.example.engine.VoiceDspEngine
import com.example.ui.components.GradientStudioButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioGlassCard
import com.example.ui.components.StudioSliderRow
import com.example.ui.theme.CineCyan
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.MintSignal
import com.example.ui.theme.NeonGold
import com.example.ui.theme.SolarCoral
import com.example.ui.theme.StudioViolet
import com.example.viewmodel.StudioViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MusicStudioScreen(
    viewModel: StudioViewModel,
    onOpenVideoStudio: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalStudioColors.current
    val scope = rememberCoroutineScope()

    var bpm by remember { mutableIntStateOf(122) }
    var isSequencerPlaying by remember { mutableStateOf(false) }
    var currentStep by remember { mutableIntStateOf(-1) }
    var selectedInstrument by remember { mutableStateOf(SynthInstrument.GRAND_PIANO) }

    // 16-step drum pattern preloaded with an instant punchy groove
    val pattern = remember {
        mutableStateMapOf<DrumPadType, List<Boolean>>(
            DrumPadType.KICK to List(16) { it % 4 == 0 || it == 14 },
            DrumPadType.SNARE to List(16) { it == 4 || it == 12 },
            DrumPadType.HIHAT_CLOSED to List(16) { it % 2 == 0 },
            DrumPadType.CLAP to List(16) { it == 4 || it == 12 || it == 15 },
            DrumPadType.SUB_BASS to List(16) { it == 0 || it == 6 || it == 10 }
        )
    }

    // 16-step melody notes (MIDI numbers, null = rest)
    var melodySteps by remember {
        mutableStateOf(
            listOf<Int?>(60, null, 63, null, 67, null, 65, null, 60, null, 70, null, 67, null, 63, null)
        )
    }
    var activeMelodyStep by remember { mutableIntStateOf(0) }

    // Audio Mixer & EQ
    var drumVolume by remember { mutableFloatStateOf(0.85f) }
    var melodyVolume by remember { mutableFloatStateOf(0.75f) }
    var bassEq by remember { mutableFloatStateOf(2f) }
    var trebleEq by remember { mutableFloatStateOf(1f) }
    var fadeInMs by remember { mutableFloatStateOf(250f) }
    var fadeOutMs by remember { mutableFloatStateOf(400f) }

    val drumSamples = remember { DrumPadType.entries.associateWith { MusicSynthEngine.synthesizeDrumHit(it) } }

    DisposableEffect(Unit) {
        onDispose { VoiceDspEngine.stopPlayback() }
    }

    // Live 16-step sequencer clock
    LaunchedEffect(isSequencerPlaying, bpm) {
        if (!isSequencerPlaying) {
            currentStep = -1
            return@LaunchedEffect
        }
        var step = 0
        while (isSequencerPlaying) {
            currentStep = step
            val kickOn = pattern[DrumPadType.KICK]?.getOrNull(step) == true
            val snareOn = pattern[DrumPadType.SNARE]?.getOrNull(step) == true
            val hatOn = pattern[DrumPadType.HIHAT_CLOSED]?.getOrNull(step) == true
            val note = melodySteps.getOrNull(step)
            // Play audible real-time PCM trigger
            when {
                kickOn -> VoiceDspEngine.playPcm(drumSamples[DrumPadType.KICK]!!)
                snareOn -> VoiceDspEngine.playPcm(drumSamples[DrumPadType.SNARE]!!)
                note != null -> VoiceDspEngine.playPcm(MusicSynthEngine.synthesizeNote(note, selectedInstrument, 0.22f))
                hatOn -> VoiceDspEngine.playPcm(drumSamples[DrumPadType.HIHAT_CLOSED]!!)
            }
            val stepDelayMs = (60_000L / bpm.coerceIn(60, 190)) / 4L
            delay(stepDelayMs)
            step = (step + 1) % 16
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Music Production Studio", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "8-Pad Drum Machine • 16-Step Beat Maker • Synth Keyboard • Stem Split",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(text = "$bpm BPM", color = NeonGold)
            }
        }

        // 8-Pad Live Drum Machine
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Live Drum Pad (Tap to Play)", style = MaterialTheme.typography.titleMedium)
                    val pads = DrumPadType.entries
                    val padColors = listOf(SolarCoral, NeonGold, CineCyan, MintSignal, StudioViolet, Color(0xFFFF6B00), Color(0xFF00B4D8), Color(0xFFFF2E63))
                    for (rowIdx in 0..1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (colIdx in 0..3) {
                                val idx = rowIdx * 4 + colIdx
                                val pad = pads[idx]
                                val col = padColors[idx]
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(64.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            VoiceDspEngine.playPcm(drumSamples[pad]!!)
                                        }
                                        .testTag("drum_pad_${pad.name}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = col.copy(alpha = 0.22f),
                                    border = BorderStroke(1.5.dp, col)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(pad.shortCode, style = MaterialTheme.typography.labelLarge, color = col, fontWeight = FontWeight.Bold)
                                        Text(pad.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 16-Step Beat Sequencer
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("16-Step Beat Sequencer", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { isSequencerPlaying = !isSequencerPlaying },
                                modifier = Modifier.testTag("music_play_beat_button")
                            ) {
                                Icon(if (isSequencerPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = "Play Beat")
                                Spacer(Modifier.width(4.dp))
                                Text(if (isSequencerPlaying) "Stop" else "Play Loop")
                            }
                        }
                    }

                    StudioSliderRow(
                        label = "Tempo (BPM)",
                        valueText = "$bpm BPM",
                        value = bpm.toFloat(),
                        valueRange = 70f..175f,
                        onValueChange = { bpm = it.toInt() },
                        accentColor = NeonGold
                    )

                    val tracks = listOf(
                        DrumPadType.KICK to SolarCoral,
                        DrumPadType.SNARE to NeonGold,
                        DrumPadType.HIHAT_CLOSED to CineCyan,
                        DrumPadType.CLAP to StudioViolet,
                        DrumPadType.SUB_BASS to MintSignal
                    )

                    tracks.forEach { (pad, col) ->
                        val rowSteps = pattern[pad] ?: List(16) { false }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = pad.shortCode,
                                style = MaterialTheme.typography.labelSmall,
                                color = col,
                                modifier = Modifier.width(34.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                rowSteps.forEachIndexed { stepIdx, active ->
                                    val isCurrent = currentStep == stepIdx
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                when {
                                                    isCurrent && active -> Color.White
                                                    active -> col
                                                    isCurrent -> col.copy(alpha = 0.35f)
                                                    stepIdx % 4 == 0 -> MaterialTheme.colorScheme.surfaceContainerHigh
                                                    else -> MaterialTheme.colorScheme.surfaceContainer
                                                }
                                            )
                                            .clickable {
                                                val updated = rowSteps.toMutableList()
                                                updated[stepIdx] = !updated[stepIdx]
                                                pattern[pad] = updated
                                                if (updated[stepIdx]) VoiceDspEngine.playPcm(drumSamples[pad]!!)
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Playable Piano & Bass Synth Keyboard
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Piano, contentDescription = "Keyboard", tint = CineCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("Piano, Keyboard & Bass Synth", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SynthInstrument.entries.forEach { inst ->
                            FilterChip(
                                selected = selectedInstrument == inst,
                                onClick = { selectedInstrument = inst },
                                label = { Text(inst.label) }
                            )
                        }
                    }
                    val keys = listOf(
                        60 to "C4", 62 to "D4", 64 to "E4", 65 to "F4",
                        67 to "G4", 69 to "A4", 71 to "B4", 72 to "C5"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        keys.forEach { (midi, noteLabel) ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp, topStart = 4.dp, topEnd = 4.dp))
                                    .clickable {
                                        VoiceDspEngine.playPcm(MusicSynthEngine.synthesizeNote(midi, selectedInstrument, 0.42f))
                                        val mutable = melodySteps.toMutableList()
                                        mutable[activeMelodyStep] = midi
                                        melodySteps = mutable
                                        activeMelodyStep = (activeMelodyStep + 2) % 16
                                    }
                                    .testTag("piano_key_$noteLabel"),
                                color = Color(0xFFF1F5FC),
                                border = BorderStroke(1.dp, ext.hairlineBorder)
                            ) {
                                Box(contentAlignment = Alignment.BottomCenter, modifier = Modifier.padding(bottom = 8.dp)) {
                                    Text(noteLabel, style = MaterialTheme.typography.labelSmall, color = Color(0xFF101522), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    Text(
                        text = "Tip: Tapping keys plays live audio AND writes notes into your 16-step melody loop!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Multi-Track Mixer, Fade & EQ + Render WAV to Timeline
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Audio Mixer, Fade & Master EQ", style = MaterialTheme.typography.titleMedium)
                    StudioSliderRow("Drums Volume", "${(drumVolume * 100).toInt()}%", drumVolume, 0f..1.2f, { drumVolume = it }, SolarCoral)
                    StudioSliderRow("Synth / Bass Volume", "${(melodyVolume * 100).toInt()}%", melodyVolume, 0f..1.2f, { melodyVolume = it }, CineCyan)
                    StudioSliderRow("Bass EQ", String.format("%+.0f dB", bassEq), bassEq, -10f..10f, { bassEq = it }, NeonGold)
                    StudioSliderRow("Treble EQ", String.format("%+.0f dB", trebleEq), trebleEq, -10f..10f, { trebleEq = it }, MintSignal)
                    StudioSliderRow("Fade In / Out", "${fadeInMs.toInt()}ms", fadeInMs, 0f..2000f, { fadeInMs = it; fadeOutMs = it }, StudioViolet)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val wav = MusicSynthEngine.renderBeatLoopToWav(
                                        context, bpm, 2, pattern.toMap(), melodySteps,
                                        selectedInstrument, drumVolume, melodyVolume,
                                        fadeInMs.toLong(), fadeOutMs.toLong(), bassEq, trebleEq
                                    )
                                    VoiceDspEngine.saveWavToMediaStore(context, wav, wav.nameWithoutExtension)
                                    val pcm = VoiceDspEngine.decodeAudioUriToPcm(context, android.net.Uri.fromFile(wav))
                                    if (pcm.isNotEmpty()) VoiceDspEngine.playPcm(pcm)
                                    viewModel.showMessage("Rendered 2-bar WAV loop & saved to Music/ProCutStudio")
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("music_export_wav_button")
                        ) {
                            Icon(Icons.Filled.SaveAlt, contentDescription = "Save WAV")
                            Spacer(Modifier.width(4.dp))
                            Text("Render WAV")
                        }
                        GradientStudioButton(
                            text = "Add Beat to Video",
                            icon = Icons.Filled.MovieCreation,
                            onClick = {
                                scope.launch {
                                    val wav = MusicSynthEngine.renderBeatLoopToWav(
                                        context, bpm, 2, pattern.toMap(), melodySteps,
                                        selectedInstrument, drumVolume, melodyVolume,
                                        fadeInMs.toLong(), fadeOutMs.toLong(), bassEq, trebleEq
                                    )
                                    viewModel.addAudioFileToTimeline(wav, "Beat ${bpm}BPM (${selectedInstrument.label})", trackIndex = 1, durationMs = 7800L)
                                    onOpenVideoStudio()
                                }
                            },
                            testTagName = "music_add_timeline_button",
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                }
            }
        }

        // Vocal & Instrumental Separation DSP Tool
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Splitscreen, contentDescription = "Stem Separation", tint = StudioViolet)
                        Spacer(Modifier.width(8.dp))
                        Text("Vocal & Instrumental Separation", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Run on-device frequency-band DSP separation to isolate vocal mid-band vs bass/instrumental stems.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                val wav = MusicSynthEngine.renderBeatLoopToWav(
                                    context, bpm, 1, pattern.toMap(), melodySteps,
                                    selectedInstrument, drumVolume, melodyVolume, 0L, 0L, 0f, 0f
                                )
                                val pcm = VoiceDspEngine.decodeAudioUriToPcm(context, android.net.Uri.fromFile(wav))
                                if (pcm.isNotEmpty()) {
                                    val (vocalFile, instFile) = MusicSynthEngine.separateVocalsAndInstrumental(context, pcm)
                                    viewModel.addAudioFileToTimeline(instFile, "Instrumental Stem", trackIndex = 1)
                                    viewModel.showMessage("Split stems: ${vocalFile.name} & ${instFile.name}")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = "Separate Stems")
                        Spacer(Modifier.width(6.dp))
                        Text("Split Vocal & Instrumental Stems")
                    }
                }
            }
        }
    }
}
