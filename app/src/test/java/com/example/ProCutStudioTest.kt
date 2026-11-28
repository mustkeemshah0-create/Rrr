package com.example

import com.example.data.model.AspectRatioPreset
import com.example.data.model.ColorGradeConfig
import com.example.data.model.LutPreset
import com.example.data.model.TextOverlayItem
import com.example.data.model.VideoClip
import com.example.data.model.VideoProject
import com.example.data.repository.ProjectRepository
import com.example.engine.DrumPadType
import com.example.engine.MusicSynthEngine
import com.example.engine.SrtSubtitleEngine
import com.example.engine.SynthInstrument
import com.example.engine.VoiceDspEngine
import com.example.engine.VoiceDspParams
import com.example.engine.VoiceEffectPreset
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ProCutStudioTest {

    @Test
    fun timelineClipDurationAndPinHashingWork() {
        val clip = VideoClip(
            name = "Scene 01",
            uriString = "file:///tmp/demo.mp4",
            sourceDurationMs = 8000L,
            trimStartMs = 1000L,
            trimEndMs = 5000L,
            speed = 2.0f,
            colorGrade = ColorGradeConfig(lut = LutPreset.CYBER_NEON)
        )
        assertEquals(2000L, clip.effectiveDurationMs)

        val project = VideoProject(
            name = "Hindi Reel Master",
            aspectRatio = AspectRatioPreset.VERTICAL_9_16,
            clips = listOf(clip),
            pinHash = ProjectRepository.sha256("2468")
        )
        assertEquals(2000L, project.totalDurationMs)
        assertEquals(ProjectRepository.sha256("2468"), project.pinHash)
        assertNotEquals(ProjectRepository.sha256("0000"), project.pinHash)
    }

    @Test
    fun srtSubtitleExportAndParseRoundTrip() {
        val items = listOf(
            TextOverlayItem(text = "Welcome to ProCut Studio", startMs = 500L, durationMs = 2000L, isSubtitle = true),
            TextOverlayItem(text = "हिन्दी सबटाइटल तैयार है", startMs = 3000L, durationMs = 2500L, fontKey = "hindi", isSubtitle = true)
        )
        val srt = SrtSubtitleEngine.exportToSrtString(items)
        assertTrue(srt.contains("00:00:00,500 --> 00:00:02,500"))
        assertTrue(srt.contains("हिन्दी सबटाइटल तैयार है"))

        val parsed = SrtSubtitleEngine.parseSrtString(srt)
        assertEquals(2, parsed.size)
        assertEquals("Welcome to ProCut Studio", parsed[0].text)
        assertEquals("hindi", parsed[1].fontKey)
    }

    @Test
    fun voiceDspProcessesAllPresetsAndWritesValidWav() = runBlocking {
        val raw = VoiceDspEngine.generateDemoVoiceWave(0.4f)
        assertTrue(raw.isNotEmpty())

        for (preset in listOf(
            VoiceEffectPreset.GIRL,
            VoiceEffectPreset.ROBOT,
            VoiceEffectPreset.MONSTER,
            VoiceEffectPreset.CHIPMUNK,
            VoiceEffectPreset.RADIO,
            VoiceEffectPreset.TELEPHONE,
            VoiceEffectPreset.SINGING
        )) {
            val processed = VoiceDspEngine.processVoice(
                raw,
                VoiceDspParams(
                    preset = preset,
                    pitch = preset.pitchFactor,
                    speed = preset.speedFactor,
                    echoAmount = 0.2f,
                    reverbAmount = 0.2f
                )
            )
            assertTrue("Preset ${preset.label} produced empty PCM", processed.isNotEmpty())
        }

        val tempWav = File.createTempFile("procut_voice_", ".wav")
        try {
            VoiceDspEngine.writeWavFile(raw, tempWav)
            assertTrue(tempWav.exists() && tempWav.length() == 44L + raw.size * 2L)
            val header = tempWav.readBytes().copyOfRange(0, 4)
            assertEquals("RIFF", String(header))
        } finally {
            tempWav.delete()
        }
    }

    @Test
    fun musicSynthSynthesizesDrumsAndNotesCleanly() {
        for (pad in DrumPadType.entries) {
            val hit = MusicSynthEngine.synthesizeDrumHit(pad)
            assertTrue("Drum pad ${pad.label} empty", hit.size > 1000)
        }
        for (inst in SynthInstrument.entries) {
            val note = MusicSynthEngine.synthesizeNote(60, inst, 0.3f)
            assertTrue("Synth ${inst.label} empty", note.size > 4000)
        }
    }

    @Test
    fun dashboardModuleCatalogCoversAllStudioRoutesUniquely() {
        val routes = com.example.ui.navigation.StudioSection.entries.map { it.route }
        assertEquals(routes.size, routes.distinct().size)

        val expectedModules = com.example.ui.navigation.StudioSection.entries
            .filter { it != com.example.ui.navigation.StudioSection.HOME }
            .toSet()
        val catalogModules = com.example.ui.screens.DashboardModuleCatalog.modules
            .map { it.section }
            .toSet()
        assertEquals(expectedModules, catalogModules)
    }
}
