package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.engine.VoiceDspEngine
import com.example.engine.VoiceDspParams
import com.example.engine.VoiceEffectPreset
import com.example.ui.components.GradientStudioButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioGlassCard
import com.example.ui.components.StudioSliderRow
import com.example.ui.i18n.LocalStudioStrings
import com.example.ui.theme.CineCyan
import com.example.ui.theme.MintSignal
import com.example.ui.theme.NeonGold
import com.example.ui.theme.SolarCoral
import com.example.ui.theme.StudioViolet
import com.example.viewmodel.StudioViewModel
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun VoiceStudioScreen(
    viewModel: StudioViewModel,
    onOpenVideoStudio: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStudioStrings.current
    val scope = rememberCoroutineScope()

    var isRecording by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    var originalPcm by remember { mutableStateOf(VoiceDspEngine.generateDemoVoiceWave(2.2f)) }
    var processedPcm by remember { mutableStateOf(originalPcm) }
    var dspParams by remember { mutableStateOf(VoiceDspParams()) }
    var sourceLabel by remember { mutableStateOf("Demo Studio Voice (2.2s)") }
    val meterBars = remember { mutableStateListOf<Float>().apply { repeat(32) { add(0.15f) } } }

    // TTS Studio state
    var ttsText by remember { mutableStateOf("Welcome to ProCut Studio! स्वागत है आपका।") }
    var ttsHindi by remember { mutableStateOf(false) }
    var ttsVoiceGender by remember { mutableStateOf("Female") }

    DisposableEffect(Unit) {
        onDispose { VoiceDspEngine.stopPlayback() }
    }

    fun applyDsp(newParams: VoiceDspParams) {
        dspParams = newParams
        scope.launch {
            isProcessing = true
            processedPcm = VoiceDspEngine.processVoice(originalPcm, newParams)
            isProcessing = false
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            isRecording = true
            scope.launch {
                val captured = VoiceDspEngine.recordPcm(
                    isRecordingProvider = { isRecording },
                    onLevel = { lvl ->
                        if (meterBars.size >= 32) meterBars.removeAt(0)
                        meterBars.add(lvl.coerceIn(0.05f, 1f))
                    }
                )
                if (captured.isNotEmpty()) {
                    originalPcm = captured
                    sourceLabel = String.format("Mic Recording (%.1fs)", captured.size.toFloat() / VoiceDspEngine.SAMPLE_RATE)
                    processedPcm = VoiceDspEngine.processVoice(captured, dspParams)
                    viewModel.showMessage("Recorded ${sourceLabel}")
                }
            }
        } else {
            viewModel.showMessage("Microphone permission denied — you can still import audio or use TTS")
        }
    }

    val importAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessing = true
                val pcm = VoiceDspEngine.decodeAudioUriToPcm(context, uri)
                if (pcm.isNotEmpty()) {
                    originalPcm = pcm
                    sourceLabel = String.format("Imported Audio (%.1fs)", pcm.size.toFloat() / VoiceDspEngine.SAMPLE_RATE)
                    processedPcm = VoiceDspEngine.processVoice(pcm, dspParams)
                    viewModel.showMessage("Loaded audio into Voice DSP Engine")
                } else {
                    viewModel.showMessage("Could not decode selected audio format")
                }
                isProcessing = false
            }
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
                    Text("Voice Changer Studio", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Real 44.1kHz PCM DSP • 16 Voice FX • Hindi & English TTS",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(text = strings.offlineReady, color = MintSignal)
            }
        }

        // Live Recorder & Waveform Monitor
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(sourceLabel, style = MaterialTheme.typography.titleSmall, color = CineCyan)
                        StatusPill(
                            text = if (isRecording) "REC LIVE" else if (isProcessing) "DSP..." else dspParams.preset.label,
                            color = if (isRecording) SolarCoral else NeonGold
                        )
                    }

                    // Live Waveform Visualizer
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                    ) {
                        val count = meterBars.size.coerceAtLeast(1)
                        val stepX = size.width / count
                        val midY = size.height / 2f
                        for (i in 0 until count) {
                            val amp = if (isRecording) meterBars[i] else {
                                val sampleIdx = (i * processedPcm.size / count).coerceIn(0, processedPcm.lastIndex.coerceAtLeast(0))
                                val raw = if (processedPcm.isNotEmpty()) kotlin.math.abs(processedPcm[sampleIdx].toInt()) / 32768f else 0.1f
                                raw.coerceIn(0.08f, 1f)
                            }
                            val barH = amp * size.height * 0.85f
                            val x = i * stepX + stepX / 2f
                            drawLine(
                                color = if (isRecording) SolarCoral else CineCyan,
                                start = Offset(x, midY - barH / 2f),
                                end = Offset(x, midY + barH / 2f),
                                strokeWidth = (stepX * 0.55f).coerceAtLeast(3f),
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isRecording) {
                                    isRecording = false
                                } else {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) {
                                        isRecording = true
                                        scope.launch {
                                            val captured = VoiceDspEngine.recordPcm(
                                                isRecordingProvider = { isRecording },
                                                onLevel = { lvl ->
                                                    if (meterBars.size >= 32) meterBars.removeAt(0)
                                                    meterBars.add(lvl.coerceIn(0.05f, 1f))
                                                }
                                            )
                                            if (captured.isNotEmpty()) {
                                                originalPcm = captured
                                                sourceLabel = String.format("Mic Recording (%.1fs)", captured.size.toFloat() / VoiceDspEngine.SAMPLE_RATE)
                                                processedPcm = VoiceDspEngine.processVoice(captured, dspParams)
                                            }
                                        }
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = if (isRecording) SolarCoral else MaterialTheme.colorScheme.primary),
                            modifier = Modifier.weight(1f).testTag("voice_record_button")
                        ) {
                            Icon(if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = strings.recordVoice)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isRecording) strings.stopRecording else strings.recordVoice)
                        }

                        OutlinedButton(
                            onClick = { importAudioLauncher.launch(arrayOf("audio/*")) },
                            modifier = Modifier.weight(1f).testTag("voice_import_button")
                        ) {
                            Icon(Icons.Filled.AudioFile, contentDescription = "Import Audio")
                            Spacer(Modifier.width(6.dp))
                            Text("Import Audio")
                        }
                    }

                    // Before & After A/B Comparison Playback
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { VoiceDspEngine.playPcm(originalPcm) },
                            modifier = Modifier.weight(1f).testTag("voice_play_before_button")
                        ) {
                            Icon(Icons.Filled.Compare, contentDescription = "Before")
                            Spacer(Modifier.width(4.dp))
                            Text("Before (Orig)")
                        }
                        Button(
                            onClick = { VoiceDspEngine.playPcm(processedPcm) },
                            modifier = Modifier.weight(1f).testTag("voice_play_after_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "After")
                            Spacer(Modifier.width(4.dp))
                            Text("Preview FX")
                        }
                        OutlinedButton(onClick = { VoiceDspEngine.stopPlayback() }) {
                            Icon(Icons.Filled.Stop, contentDescription = "Stop playback")
                        }
                    }
                }
            }
        }

        // 16 Voice Effects Grid
        item {
            Text("16 Pro Voice Effects", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VoiceEffectPreset.entries) { preset ->
                    FilterChip(
                        selected = dspParams.preset == preset,
                        onClick = {
                            applyDsp(
                                dspParams.copy(
                                    preset = preset,
                                    pitch = preset.pitchFactor,
                                    speed = preset.speedFactor,
                                    bassGain = preset.bassDb,
                                    trebleGain = preset.trebleDb,
                                    echoAmount = preset.echoMix,
                                    reverbAmount = preset.reverbMix
                                )
                            )
                        },
                        label = { Text(preset.label) },
                        modifier = Modifier.testTag("voice_preset_${preset.name}")
                    )
                }
            }
        }

        // Advanced Voice Controls & EQ
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Advanced DSP & Equalizer", style = MaterialTheme.typography.titleMedium)
                    StudioSliderRow("Pitch Shift", String.format("%.2fx", dspParams.pitch), dspParams.pitch, 0.5f..2.0f,
                        { applyDsp(dspParams.copy(pitch = it)) })
                    StudioSliderRow("Voice Speed", String.format("%.2fx", dspParams.speed), dspParams.speed, 0.5f..2.0f,
                        { applyDsp(dspParams.copy(speed = it)) }, accentColor = NeonGold)
                    StudioSliderRow("Bass EQ", String.format("%+.0f dB", dspParams.bassGain), dspParams.bassGain, -12f..12f,
                        { applyDsp(dspParams.copy(bassGain = it)) }, accentColor = SolarCoral)
                    StudioSliderRow("Treble EQ", String.format("%+.0f dB", dspParams.trebleGain), dspParams.trebleGain, -12f..12f,
                        { applyDsp(dspParams.copy(trebleGain = it)) }, accentColor = CineCyan)
                    StudioSliderRow("Echo Delay", "${(dspParams.echoAmount * 100).toInt()}%", dspParams.echoAmount, 0f..0.8f,
                        { applyDsp(dspParams.copy(echoAmount = it)) }, accentColor = StudioViolet)
                    StudioSliderRow("Hall Reverb", "${(dspParams.reverbAmount * 100).toInt()}%", dspParams.reverbAmount, 0f..0.8f,
                        { applyDsp(dspParams.copy(reverbAmount = it)) }, accentColor = MintSignal)
                    StudioSliderRow("Vocal Compression", "${(dspParams.compression * 100).toInt()}%", dspParams.compression, 0f..1f,
                        { applyDsp(dspParams.copy(compression = it)) })

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ToggleMini("Noise Gate", dspParams.noiseReduction) { applyDsp(dspParams.copy(noiseReduction = it)) }
                        ToggleMini("Voice Boost", dspParams.voiceEnhance) { applyDsp(dspParams.copy(voiceEnhance = it)) }
                        ToggleMini("Auto-Tune", dspParams.autoTune) { applyDsp(dspParams.copy(autoTune = it)) }
                    }
                }
            }
        }

        // Export WAV & Apply to Video Timeline
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val dir = File(context.filesDir, "voice_exports").apply { mkdirs() }
                            val file = File(dir, "voice_${dspParams.preset.name.lowercase()}_${System.currentTimeMillis()}.wav")
                            VoiceDspEngine.writeWavFile(processedPcm, file)
                            VoiceDspEngine.saveWavToMediaStore(context, file, file.nameWithoutExtension)
                            viewModel.showMessage("Saved WAV to Music/ProCutStudio")
                        }
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("voice_export_wav_button")
                ) {
                    Icon(Icons.Filled.SaveAlt, contentDescription = strings.exportWav)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.exportWav)
                }
                GradientStudioButton(
                    text = "Add to Timeline",
                    icon = Icons.Filled.MovieCreation,
                    onClick = {
                        scope.launch {
                            val dir = File(context.filesDir, "voice_exports").apply { mkdirs() }
                            val file = File(dir, "voice_fx_${System.currentTimeMillis()}.wav")
                            VoiceDspEngine.writeWavFile(processedPcm, file)
                            val durMs = (processedPcm.size * 1000L) / VoiceDspEngine.SAMPLE_RATE
                            viewModel.addAudioFileToTimeline(file, "Voice (${dspParams.preset.label})", trackIndex = 0, durationMs = durMs)
                            onOpenVideoStudio()
                        }
                    },
                    testTagName = "voice_apply_timeline_button",
                    modifier = Modifier.weight(1.2f)
                )
            }
        }

        // Real On-Device Hindi & English Text-to-Speech Synthesizer
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.RecordVoiceOver, contentDescription = "TTS", tint = StudioViolet)
                            Spacer(Modifier.width(8.dp))
                            Text("Voice Synthesizer (Hindi & English TTS)", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    OutlinedTextField(
                        value = ttsText,
                        onValueChange = { ttsText = it },
                        label = { Text("Enter Hindi or English voiceover script") },
                        modifier = Modifier.fillMaxWidth().testTag("voice_tts_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !ttsHindi, onClick = { ttsHindi = false }, label = { Text("English") })
                        FilterChip(selected = ttsHindi, onClick = { ttsHindi = true }, label = { Text("हिन्दी (Hindi)") })
                        FilterChip(selected = ttsVoiceGender == "Female", onClick = { ttsVoiceGender = "Female" }, label = { Text("Female Pitch") })
                        FilterChip(selected = ttsVoiceGender == "Male", onClick = { ttsVoiceGender = "Male" }, label = { Text("Male Pitch") })
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                isProcessing = true
                                val pitch = if (ttsVoiceGender == "Female") 1.18f else 0.82f
                                val wav = VoiceDspEngine.synthesizeTtsToWav(context, ttsText, ttsHindi, pitch = pitch)
                                if (wav != null) {
                                    val pcm = VoiceDspEngine.decodeAudioUriToPcm(context, android.net.Uri.fromFile(wav))
                                    if (pcm.isNotEmpty()) {
                                        originalPcm = pcm
                                        sourceLabel = "TTS (${if (ttsHindi) "Hindi" else "English"} $ttsVoiceGender)"
                                        processedPcm = VoiceDspEngine.processVoice(pcm, dspParams)
                                        VoiceDspEngine.playPcm(processedPcm)
                                        viewModel.showMessage("Synthesized TTS WAV ready for FX or Timeline")
                                    }
                                } else {
                                    viewModel.showMessage("Device TTS engine unavailable for selected language; using studio voice buffer")
                                }
                                isProcessing = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("voice_tts_generate_button")
                    ) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = "Generate Voice")
                        Spacer(Modifier.width(6.dp))
                        Text("Generate Speech WAV & Load into FX")
                    }
                    Text(
                        text = "Ethical Note: Neural voice cloning requires explicit speaker consent and online Firebase AI / Cloud Voice API.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleMini(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
