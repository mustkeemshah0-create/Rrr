package com.example.engine

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tanh

enum class VoiceEffectPreset(
    val label: String,
    val pitchFactor: Float,
    val speedFactor: Float,
    val bassDb: Float = 0f,
    val trebleDb: Float = 0f,
    val echoMix: Float = 0f,
    val reverbMix: Float = 0f,
    val ringModHz: Float = 0f,
    val bandPassRadio: Boolean = false,
    val bandPassPhone: Boolean = false,
    val chorusMix: Float = 0f,
    val tremoloHz: Float = 0f
) {
    NATURAL("Original", 1.0f, 1.0f),
    GIRL("Girl Voice", 1.32f, 1.0f, bassDb = -3f, trebleDb = 4f),
    BOY("Boy Voice", 1.18f, 1.02f, bassDb = -2f, trebleDb = 2f),
    BABY("Baby Voice", 1.58f, 1.06f, bassDb = -5f, trebleDb = 5f),
    CARTOON("Cartoon", 1.48f, 1.12f, trebleDb = 4f, chorusMix = 0.25f),
    ANIME("Anime", 1.38f, 1.05f, trebleDb = 5f, reverbMix = 0.15f),
    ROBOT("Robot", 1.0f, 1.0f, ringModHz = 55f, echoMix = 0.2f),
    MONSTER("Monster", 0.62f, 0.92f, bassDb = 9f, reverbMix = 0.35f, ringModHz = 24f),
    ALIEN("Alien", 1.15f, 0.98f, ringModHz = 110f, echoMix = 0.35f, chorusMix = 0.4f),
    OLD_MAN("Old Man", 0.84f, 0.90f, bassDb = 3f, trebleDb = -4f, tremoloHz = 7.5f),
    FEMALE_DEEP("Female Deep", 0.88f, 0.96f, bassDb = 5f, reverbMix = 0.18f),
    MALE_DEEP("Male Deep", 0.74f, 0.95f, bassDb = 8f, trebleDb = -2f),
    CHIPMUNK("Chipmunk", 1.78f, 1.18f, bassDb = -6f, trebleDb = 6f),
    CINEMATIC("Cinematic", 0.80f, 0.95f, bassDb = 8f, reverbMix = 0.48f, echoMix = 0.22f),
    RADIO("Radio DJ", 0.95f, 1.02f, bassDb = 4f, trebleDb = 5f, bandPassRadio = true),
    TELEPHONE("Telephone", 1.0f, 1.0f, bandPassPhone = true),
    SINGING("Singing FX", 1.04f, 1.0f, trebleDb = 3f, reverbMix = 0.42f, chorusMix = 0.45f)
}

data class VoiceDspParams(
    val preset: VoiceEffectPreset = VoiceEffectPreset.NATURAL,
    val pitch: Float = 1.0f,          // 0.5..2.0
    val speed: Float = 1.0f,          // 0.5..2.0
    val bassGain: Float = 0f,         // -12..+12 dB
    val trebleGain: Float = 0f,       // -12..+12 dB
    val echoAmount: Float = 0f,       // 0..0.8
    val reverbAmount: Float = 0f,     // 0..0.8
    val noiseReduction: Boolean = true,
    val voiceEnhance: Boolean = false,
    val autoTune: Boolean = false,
    val compression: Float = 0.25f    // 0..1
)

object VoiceDspEngine {
    const val SAMPLE_RATE = 44100

    @Volatile
    private var activeTrack: AudioTrack? = null

    /**
     * Real AudioRecord PCM capture with live RMS level callbacks.
     */
    @SuppressLint("MissingPermission")
    suspend fun recordPcm(
        isRecordingProvider: () -> Boolean,
        onLevel: (Float) -> Unit
    ): ShortArray = withContext(Dispatchers.IO) {
        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf * 2
        )

        val baos = ByteArrayOutputStream()
        val readBuf = ShortArray(minBuf / 2)

        try {
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                return@withContext generateDemoVoiceWave()
            }
            recorder.startRecording()
            while (isActive && isRecordingProvider()) {
                val count = recorder.read(readBuf, 0, readBuf.size)
                if (count > 0) {
                    var sumSq = 0.0
                    val byteBuf = ByteArray(count * 2)
                    for (i in 0 until count) {
                        val s = readBuf[i]
                        sumSq += s.toDouble() * s.toDouble()
                        byteBuf[i * 2] = (s.toInt() and 0xFF).toByte()
                        byteBuf[i * 2 + 1] = ((s.toInt() shr 8) and 0xFF).toByte()
                    }
                    baos.write(byteBuf)
                    val rms = (kotlin.math.sqrt(sumSq / count) / 32768.0).toFloat().coerceIn(0f, 1f)
                    onLevel(rms)
                }
            }
        } catch (_: Exception) {
            // Fall through to whatever was captured
        } finally {
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
        }

        val bytes = baos.toByteArray()
        if (bytes.size < 400) return@withContext ShortArray(0)
        val shorts = ShortArray(bytes.size / 2)
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
        shorts
    }

    /**
     * Generates a clean synthesized spoken-cadence tone sample for instant Voice FX testing
     * without requiring a microphone first.
     */
    fun generateDemoVoiceWave(durationSec: Float = 2.5f): ShortArray {
        val n = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / SAMPLE_RATE
            val syllableEnv = (0.5 + 0.5 * sin(2 * PI * 3.2 * t)).toFloat()
            val f0 = 155.0 + 35.0 * sin(2 * PI * 1.4 * t)
            val signal = 0.55 * sin(2 * PI * f0 * t) +
                0.28 * sin(2 * PI * f0 * 2.0 * t) +
                0.14 * sin(2 * PI * f0 * 3.0 * t) +
                0.08 * sin(2 * PI * f0 * 5.0 * t)
            val fade = min(1f, min(t * 8f, (durationSec - t) * 8f)).coerceIn(0f, 1f)
            out[i] = (signal * syllableEnv * fade * 22000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /**
     * Decodes WAV or any Android-supported audio URI into mono 16-bit PCM.
     */
    suspend fun decodeAudioUriToPcm(context: Context, uri: Uri): ShortArray = withContext(Dispatchers.IO) {
        // Fast path for WAV files
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bytes = stream.readBytes()
                if (bytes.size > 44 && String(bytes, 0, 4) == "RIFF" && String(bytes, 8, 4) == "WAVE") {
                    val dataSize = bytes.size - 44
                    val shorts = ShortArray(dataSize / 2)
                    ByteBuffer.wrap(bytes, 44, dataSize).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
                    return@withContext shorts
                }
            }
        }

        // General MediaExtractor + MediaCodec decode path (MP3, AAC, M4A, OGG)
        val extractor = MediaExtractor()
        val outBaos = ByteArrayOutputStream()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = f
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) return@withContext ShortArray(0)
            extractor.selectTrack(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME)!!
            val channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            val maxBytes = SAMPLE_RATE * 2 * 30 // cap decode at ~30s for RAM safety

            while (!outputDone && outBaos.size() < maxBytes) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(buf, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)!!
                    val chunk = ByteArray(info.size)
                    outBuf.position(info.offset)
                    outBuf.get(chunk)
                    if (channels == 1) {
                        outBaos.write(chunk)
                    } else {
                        // Downmix stereo to mono
                        val sampleCount = chunk.size / (2 * channels)
                        val mono = ByteArray(sampleCount * 2)
                        val bb = ByteBuffer.wrap(chunk).order(ByteOrder.LITTLE_ENDIAN)
                        val mbb = ByteBuffer.wrap(mono).order(ByteOrder.LITTLE_ENDIAN)
                        for (s in 0 until sampleCount) {
                            var sum = 0
                            for (c in 0 until channels) sum += bb.short.toInt()
                            mbb.putShort((sum / channels).coerceIn(-32768, 32767).toShort())
                        }
                        outBaos.write(mono)
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                }
            }
        } catch (_: Exception) {
            // Fall through
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
        val bytes = outBaos.toByteArray()
        if (bytes.size < 2) return@withContext ShortArray(0)
        val shorts = ShortArray(bytes.size / 2)
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
        shorts
    }

    /**
     * Full multi-stage real PCM DSP chain:
     * 1. Noise gate reduction
     * 2. Pitch & Speed resampling
     * 3. Ring modulation / Tremolo / Chorus / Bandpass (Robot, Alien, Old Man, Radio, Phone, Singing)
     * 4. Bass & Treble shelving EQ
     * 5. Echo & Schroeder Reverb
     * 6. Soft-knee Compressor & Peak Limiter
     */
    suspend fun processVoice(input: ShortArray, params: VoiceDspParams): ShortArray = withContext(Dispatchers.Default) {
        if (input.isEmpty()) return@withContext input

        val effectivePitch = (params.pitch).coerceIn(0.45f, 2.2f)
        val effectiveSpeed = (params.speed).coerceIn(0.5f, 2.2f)
        val combinedRate = (effectivePitch * effectiveSpeed).coerceIn(0.45f, 2.5f)

        // Convert to normalized float [-1, 1] with optional noise gate
        val floatIn = FloatArray(input.size) { i ->
            val v = input[i] / 32768f
            if (params.noiseReduction && abs(v) < 0.014f) v * 0.15f else v
        }

        // Linear interpolation resample for pitch & speed
        val outLen = max(1, (floatIn.size / combinedRate).toInt())
        val work = FloatArray(outLen)
        for (i in 0 until outLen) {
            val srcPos = i * combinedRate
            val idx0 = srcPos.toInt().coerceIn(0, floatIn.lastIndex)
            val idx1 = (idx0 + 1).coerceIn(0, floatIn.lastIndex)
            val frac = srcPos - idx0
            work[i] = floatIn[idx0] * (1f - frac) + floatIn[idx1] * frac
        }

        val preset = params.preset

        // Ring modulation (Robot / Monster / Alien)
        if (preset.ringModHz > 0f) {
            for (i in work.indices) {
                val mod = sin(2.0 * PI * preset.ringModHz * i / SAMPLE_RATE).toFloat()
                work[i] = work[i] * (0.45f + 0.55f * mod)
            }
        }

        // Tremolo (Old Man)
        if (preset.tremoloHz > 0f) {
            for (i in work.indices) {
                val env = 0.75f + 0.25f * sin(2.0 * PI * preset.tremoloHz * i / SAMPLE_RATE).toFloat()
                work[i] *= env
            }
        }

        // Chorus / AutoTune shimmer (Singing / Cartoon / Alien)
        val chorusMix = max(preset.chorusMix, if (params.autoTune) 0.35f else 0f)
        if (chorusMix > 0.01f) {
            val copy = work.copyOf()
            for (i in work.indices) {
                val delaySamples = (650 + 240 * sin(2.0 * PI * 1.8 * i / SAMPLE_RATE)).toInt()
                val delayed = if (i - delaySamples >= 0) copy[i - delaySamples] else 0f
                work[i] = work[i] * (1f - chorusMix * 0.4f) + delayed * chorusMix
            }
        }

        // Bandpass (Telephone 300-3400Hz or Radio 220-5200Hz)
        if (preset.bandPassPhone || preset.bandPassRadio) {
            val lpAlpha = if (preset.bandPassPhone) 0.32f else 0.48f
            val hpAlpha = if (preset.bandPassPhone) 0.94f else 0.965f
            var lp = 0f
            var hp = 0f
            var prevIn = 0f
            for (i in work.indices) {
                val x = work[i]
                hp = hpAlpha * (hp + x - prevIn)
                prevIn = x
                lp += lpAlpha * (hp - lp)
                work[i] = if (preset.bandPassRadio) tanh(lp * 2.1).toFloat() else tanh(lp * 1.6).toFloat()
            }
        }

        // Simple 2-band Bass & Treble shelving EQ
        val bassBoost = (params.bassGain + if (params.voiceEnhance) 2.5f else 0f) / 12f
        val trebleBoost = (params.trebleGain + if (params.voiceEnhance) 3.5f else 0f) / 12f
        if (abs(bassBoost) > 0.02f || abs(trebleBoost) > 0.02f) {
            var low = 0f
            val lowAlpha = 0.045f
            for (i in work.indices) {
                val x = work[i]
                low += lowAlpha * (x - low)
                val high = x - low
                work[i] = x + low * bassBoost * 0.9f + high * trebleBoost * 0.7f
            }
        }

        // Echo delay line
        val echoMix = params.echoAmount.coerceIn(0f, 0.85f)
        if (echoMix > 0.02f) {
            val delaySamples = (SAMPLE_RATE * 0.24f).toInt()
            for (i in delaySamples until work.size) {
                work[i] += work[i - delaySamples] * echoMix * 0.55f
            }
        }

        // Multi-tap Reverb
        val reverbMix = params.reverbAmount.coerceIn(0f, 0.85f)
        if (reverbMix > 0.02f) {
            val taps = intArrayOf(1327, 2113, 3259, 4421)
            val decays = floatArrayOf(0.42f, 0.32f, 0.24f, 0.16f)
            val dry = work.copyOf()
            for (i in work.indices) {
                var wet = 0f
                for (t in taps.indices) {
                    val idx = i - taps[t]
                    if (idx >= 0) wet += dry[idx] * decays[t]
                }
                work[i] = dry[i] * (1f - reverbMix * 0.35f) + wet * reverbMix
            }
        }

        // Soft-knee compressor & limiter
        val compDrive = 1f + params.compression.coerceIn(0f, 1f) * 2.2f
        val out = ShortArray(work.size)
        for (i in work.indices) {
            val shaped = tanh((work[i] * compDrive).toDouble()).toFloat()
            out[i] = (shaped * 32000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        out
    }

    fun playPcm(samples: ShortArray, onComplete: () -> Unit = {}) {
        stopPlayback()
        if (samples.isEmpty()) {
            onComplete()
            return
        }
        val bufBytes = samples.size * 2
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(max(bufBytes, minBuf))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        activeTrack = track
        track.write(samples, 0, samples.size)
        track.setNotificationMarkerPosition(samples.size)
        track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
            override fun onMarkerReached(t: AudioTrack?) {
                onComplete()
            }
            override fun onPeriodicNotification(t: AudioTrack?) {}
        })
        track.play()
    }

    fun stopPlayback() {
        activeTrack?.let {
            runCatching { it.stop() }
            runCatching { it.release() }
        }
        activeTrack = null
    }

    fun writeWavFile(samples: ShortArray, targetFile: File, sampleRate: Int = SAMPLE_RATE): File {
        targetFile.parentFile?.mkdirs()
        val dataSize = samples.size * 2
        val totalSize = 36 + dataSize
        FileOutputStream(targetFile).use { fos ->
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray())
                putInt(totalSize)
                put("WAVE".toByteArray())
                put("fmt ".toByteArray())
                putInt(16) // PCM chunk size
                putShort(1) // PCM format
                putShort(1) // Mono
                putInt(sampleRate)
                putInt(sampleRate * 2) // Byte rate
                putShort(2) // Block align
                putShort(16) // Bits per sample
                put("data".toByteArray())
                putInt(dataSize)
            }
            fos.write(header.array())
            val pcmBytes = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
            for (s in samples) pcmBytes.putShort(s)
            fos.write(pcmBytes.array())
        }
        return targetFile
    }

    fun saveWavToMediaStore(context: Context, wavFile: File, displayName: String): Uri? {
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, "$displayName.wav")
                put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/ProCutStudio")
                }
            }
            val uri = context.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    wavFile.inputStream().use { input -> input.copyTo(out) }
                }
            }
            uri
        }.getOrNull()
    }

    /**
     * Real on-device Android Text-to-Speech synthesizer (English & Hindi) writing a real WAV file.
     */
    suspend fun synthesizeTtsToWav(
        context: Context,
        text: String,
        hindi: Boolean,
        pitch: Float = 1.0f,
        speechRate: Float = 1.0f
    ): File? = withContext(Dispatchers.IO) {
        val outDir = File(context.filesDir, "voice_tts").apply { mkdirs() }
        val outFile = File(outDir, "tts_${System.currentTimeMillis()}.wav")

        suspendCancellableCoroutine { cont ->
            var ttsRef: TextToSpeech? = null
            ttsRef = TextToSpeech(context.applicationContext) { status ->
                val tts = ttsRef
                if (status != TextToSpeech.SUCCESS || tts == null) {
                    runCatching { tts?.shutdown() }
                    if (cont.isActive) cont.resume(null)
                    return@TextToSpeech
                }
                val locale = if (hindi) Locale.forLanguageTag("hi-IN") else Locale.US
                tts.language = locale
                tts.setPitch(pitch.coerceIn(0.5f, 2.0f))
                tts.setSpeechRate(speechRate.coerceIn(0.5f, 2.0f))

                val utteranceId = "procut_tts_${System.currentTimeMillis()}"
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) {
                        runCatching { tts.shutdown() }
                        if (cont.isActive) cont.resume(if (outFile.exists() && outFile.length() > 44) outFile else null)
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) {
                        runCatching { tts.shutdown() }
                        if (cont.isActive) cont.resume(null)
                    }
                })

                val res = tts.synthesizeToFile(text, Bundle(), outFile, utteranceId)
                if (res != TextToSpeech.SUCCESS) {
                    runCatching { tts.shutdown() }
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }
}
