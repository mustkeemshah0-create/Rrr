package com.example.engine

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class DrumPadType(val label: String, val shortCode: String) {
    KICK("Kick 808", "KCK"),
    SNARE("Snare", "SNR"),
    HIHAT_CLOSED("Hi-Hat Cl", "HHC"),
    HIHAT_OPEN("Hi-Hat Op", "HHO"),
    CLAP("Clap", "CLP"),
    SUB_BASS("Bass Drop", "SUB"),
    RIMSHOT("Rimshot", "RIM"),
    CRASH("Synth Crash", "CRS")
}

enum class SynthInstrument(val label: String) {
    GRAND_PIANO("FM Piano"),
    WARM_PAD("Warm Pad"),
    SAW_LEAD("Cyber Lead"),
    SUB_BASS("808 Bass")
}

object MusicSynthEngine {
    const val SAMPLE_RATE = 44100

    fun synthesizeDrumHit(pad: DrumPadType): ShortArray {
        val durationSec = when (pad) {
            DrumPadType.KICK -> 0.32f
            DrumPadType.SNARE -> 0.24f
            DrumPadType.HIHAT_CLOSED -> 0.09f
            DrumPadType.HIHAT_OPEN -> 0.35f
            DrumPadType.CLAP -> 0.22f
            DrumPadType.SUB_BASS -> 0.45f
            DrumPadType.RIMSHOT -> 0.10f
            DrumPadType.CRASH -> 0.65f
        }
        val n = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(n)
        val rng = Random(pad.ordinal * 997 + 17)

        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val sample = when (pad) {
                DrumPadType.KICK -> {
                    val freq = 48.0 + 140.0 * exp(-t * 28.0)
                    val env = exp(-t * 11.0)
                    tanh(sin(2 * PI * freq * t) * env * 1.9)
                }
                DrumPadType.SNARE -> {
                    val tone = sin(2 * PI * 185.0 * t) * exp(-t * 24.0)
                    val noise = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 18.0)
                    0.45 * tone + 0.65 * noise
                }
                DrumPadType.HIHAT_CLOSED -> {
                    val noise = (rng.nextDouble() * 2.0 - 1.0)
                    val metallic = sin(2 * PI * 6800.0 * t) * sin(2 * PI * 4120.0 * t)
                    (0.7 * noise + 0.3 * metallic) * exp(-t * 52.0) * 0.75
                }
                DrumPadType.HIHAT_OPEN -> {
                    val noise = (rng.nextDouble() * 2.0 - 1.0)
                    val metallic = sin(2 * PI * 7200.0 * t) * sin(2 * PI * 3890.0 * t)
                    (0.7 * noise + 0.3 * metallic) * exp(-t * 10.5) * 0.75
                }
                DrumPadType.CLAP -> {
                    val burst = if (t < 0.012 || (t in 0.018..0.030) || (t in 0.036..0.052)) 1.0 else exp(-(t - 0.05) * 18.0)
                    (rng.nextDouble() * 2.0 - 1.0) * burst * 0.85
                }
                DrumPadType.SUB_BASS -> {
                    val freq = 41.2 * (1.0 + 0.35 * exp(-t * 14.0))
                    val env = exp(-t * 4.5)
                    tanh(sin(2 * PI * freq * t) * env * 2.1)
                }
                DrumPadType.RIMSHOT -> {
                    (sin(2 * PI * 920.0 * t) + 0.5 * sin(2 * PI * 1680.0 * t)) * exp(-t * 45.0)
                }
                DrumPadType.CRASH -> {
                    val noise = rng.nextDouble() * 2.0 - 1.0
                    val ring = sin(2 * PI * 5400.0 * t)
                    (0.75 * noise + 0.25 * ring) * exp(-t * 4.8) * 0.65
                }
            }
            out[i] = (sample * 28000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    fun synthesizeNote(midiNote: Int, instrument: SynthInstrument, durationSec: Float = 0.45f): ShortArray {
        val freq = 440.0 * 2.0.pow((midiNote - 69) / 12.0)
        val n = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.015).coerceIn(0.0, 1.0)
            val sample = when (instrument) {
                SynthInstrument.GRAND_PIANO -> {
                    val mod = 1.6 * exp(-t * 7.0) * sin(2 * PI * freq * 2.0 * t)
                    sin(2 * PI * freq * t + mod) * exp(-t * 4.2) * attack
                }
                SynthInstrument.WARM_PAD -> {
                    val s1 = sin(2 * PI * freq * t)
                    val s2 = sin(2 * PI * (freq * 1.004) * t)
                    val s3 = 0.4 * sin(2 * PI * (freq * 2.0) * t)
                    (s1 + s2 + s3) * 0.42 * (t / 0.08).coerceIn(0.0, 1.0) * exp(-t * 1.6)
                }
                SynthInstrument.SAW_LEAD -> {
                    var sum = 0.0
                    for (h in 1..6) sum += sin(2 * PI * freq * h * t) / h
                    tanh(sum * 0.9) * attack * exp(-t * 3.0)
                }
                SynthInstrument.SUB_BASS -> {
                    val subFreq = freq * 0.5
                    tanh(sin(2 * PI * subFreq * t) * 1.6) * attack * exp(-t * 2.5)
                }
            }
            out[i] = (sample * 24000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /**
     * Renders a full 16-step multi-track beat + melody loop into a real WAV file with fade-in/out & track mixer volumes.
     */
    suspend fun renderBeatLoopToWav(
        context: Context,
        bpm: Int,
        bars: Int,
        pattern: Map<DrumPadType, List<Boolean>>,
        melodySteps: List<Int?>,
        instrument: SynthInstrument,
        drumVolume: Float,
        melodyVolume: Float,
        fadeInMs: Long,
        fadeOutMs: Long,
        bassEq: Float,
        trebleEq: Float
    ): File = withContext(Dispatchers.Default) {
        val stepsPerBar = 16
        val stepDurationSec = 60.0 / bpm.coerceIn(60, 190) / 4.0
        val stepSamples = (SAMPLE_RATE * stepDurationSec).toInt()
        val totalSamples = stepSamples * stepsPerBar * bars.coerceIn(1, 8)
        val mix = FloatArray(totalSamples)

        val drumCache = DrumPadType.entries.associateWith { synthesizeDrumHit(it) }

        for (bar in 0 until bars.coerceIn(1, 8)) {
            for (step in 0 until stepsPerBar) {
                val offset = (bar * stepsPerBar + step) * stepSamples
                // Drums
                for ((pad, row) in pattern) {
                    if (step < row.size && row[step]) {
                        val hit = drumCache[pad] ?: continue
                        for (j in hit.indices) {
                            val idx = offset + j
                            if (idx < totalSamples) {
                                mix[idx] += (hit[j] / 32768f) * drumVolume
                            }
                        }
                    }
                }
                // Melody
                val note = melodySteps.getOrNull(step)
                if (note != null) {
                    val tone = synthesizeNote(note, instrument, (stepDurationSec * 1.8).toFloat())
                    for (j in tone.indices) {
                        val idx = offset + j
                        if (idx < totalSamples) {
                            mix[idx] += (tone[j] / 32768f) * melodyVolume
                        }
                    }
                }
            }
        }

        // Apply simple Master EQ & Fade In/Out
        val fadeInSamples = ((fadeInMs / 1000.0) * SAMPLE_RATE).toInt().coerceAtMost(totalSamples / 3)
        val fadeOutSamples = ((fadeOutMs / 1000.0) * SAMPLE_RATE).toInt().coerceAtMost(totalSamples / 3)
        var low = 0f
        val out = ShortArray(totalSamples)
        for (i in mix.indices) {
            var v = mix[i]
            low += 0.04f * (v - low)
            val high = v - low
            v += low * (bassEq / 12f) * 0.7f + high * (trebleEq / 12f) * 0.6f
            val fadeInGain = if (fadeInSamples > 0 && i < fadeInSamples) i.toFloat() / fadeInSamples else 1f
            val fadeOutGain = if (fadeOutSamples > 0 && i > totalSamples - fadeOutSamples) {
                (totalSamples - i).toFloat() / fadeOutSamples
            } else 1f
            val limited = tanh((v * fadeInGain * fadeOutGain).toDouble()).toFloat()
            out[i] = (limited * 31000f).toInt().coerceIn(-32767, 32767).toShort()
        }

        val outDir = File(context.filesDir, "music_studio").apply { mkdirs() }
        val wavFile = File(outDir, "beat_${bpm}bpm_${System.currentTimeMillis()}.wav")
        VoiceDspEngine.writeWavFile(out, wavFile, SAMPLE_RATE)
    }

    /**
     * On-device vocal/instrumental band separation DSP (bandpass vocal isolation vs notch karaoke instrumental).
     */
    suspend fun separateVocalsAndInstrumental(
        context: Context,
        inputPcm: ShortArray
    ): Pair<File, File> = withContext(Dispatchers.Default) {
        val vocal = ShortArray(inputPcm.size)
        val instrumental = ShortArray(inputPcm.size)
        var low = 0f
        var mid = 0f
        for (i in inputPcm.indices) {
            val x = inputPcm[i] / 32768f
            low += 0.025f * (x - low)       // < 250 Hz bass
            mid += 0.28f * ((x - low) - mid) // ~250 Hz - 3.6 kHz vocal band
            val high = x - low - mid         // > 3.6 kHz air/hats
            vocal[i] = (mid * 31000f).toInt().coerceIn(-32767, 32767).toShort()
            instrumental[i] = ((low * 1.15f + high * 1.1f + mid * 0.15f) * 31000f)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
        val outDir = File(context.filesDir, "stems").apply { mkdirs() }
        val ts = System.currentTimeMillis()
        val vocalFile = VoiceDspEngine.writeWavFile(vocal, File(outDir, "vocal_stem_$ts.wav"))
        val instFile = VoiceDspEngine.writeWavFile(instrumental, File(outDir, "instrumental_stem_$ts.wav"))
        vocalFile to instFile
    }
}
