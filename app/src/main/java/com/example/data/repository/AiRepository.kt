package com.example.data.repository

import com.example.data.model.AspectRatioPreset
import com.example.data.model.LutPreset
import com.example.data.model.TextAnimationType
import com.example.data.model.TextOverlayItem
import com.example.data.model.TransitionType
import com.example.data.model.VideoProject
import com.example.data.model.VisualEffectType
import kotlinx.coroutines.delay

data class AiEditPlan(
    val title: String,
    val recommendedAspectRatio: AspectRatioPreset,
    val recommendedLut: LutPreset,
    val recommendedEffect: VisualEffectType,
    val recommendedTransition: TransitionType,
    val cutNotes: List<String>,
    val isSampleResponse: Boolean = true
)

data class AiCreatorPack(
    val titles: List<String>,
    val description: String,
    val hashtags: List<String>,
    val isSampleResponse: Boolean = true
)

data class AiCaptionResult(
    val captions: List<TextOverlayItem>,
    val translatedCaptions: List<TextOverlayItem>,
    val isSampleResponse: Boolean = true
)

/**
 * Abstraction for cloud Gemini / Firebase AI Logic capabilities.
 * When Firebase setup is enabled, swap LocalPlaceholderAiRepository for a FirebaseAiRepository
 * backed by Firebase.ai.generativeModel("gemini-3.8-flash") without changing any UI code.
 */
interface AiRepository {
    val isCloudConnected: Boolean
    val noticeMessage: String

    suspend fun generateAutoEditPlan(project: VideoProject, mood: String): AiEditPlan
    suspend fun generateAutoCaptions(
        durationMs: Long,
        topic: String,
        sourceLanguage: String,
        targetLanguage: String
    ): AiCaptionResult
    suspend fun generateCreatorSeoPack(topic: String, platform: String, hindi: Boolean): AiCreatorPack
    suspend fun generateVoiceScript(topic: String, tone: String, hindi: Boolean): String
}

class LocalPlaceholderAiRepository : AiRepository {
    override val isCloudConnected: Boolean = false
    override val noticeMessage: String =
        "Cloud AI features require Firebase AI Logic. Showing clearly labeled sample AI outputs while on-device editing, DSP, TTS, scene detection & Media3 export run locally."

    override suspend fun generateAutoEditPlan(project: VideoProject, mood: String): AiEditPlan {
        delay(250)
        val normalized = mood.lowercase()
        val (lut, fx, trans, ratio) = when {
            normalized.contains("reel") || normalized.contains("viral") ->
                Quad(LutPreset.CYBER_NEON, VisualEffectType.RGB_SPLIT, TransitionType.GLITCH_CUT, AspectRatioPreset.VERTICAL_9_16)
            normalized.contains("vlog") || normalized.contains("travel") ->
                Quad(LutPreset.GOLDEN_CINEMA, VisualEffectType.LIGHT_LEAK, TransitionType.WHIP_PAN, AspectRatioPreset.LANDSCAPE_16_9)
            normalized.contains("retro") || normalized.contains("vhs") ->
                Quad(LutPreset.WARM_FILM, VisualEffectType.VHS, TransitionType.FLASH_WHITE, AspectRatioPreset.SQUARE_1_1)
            else ->
                Quad(LutPreset.TEAL_ORANGE, VisualEffectType.CINEMATIC, TransitionType.CUBE_3D, project.aspectRatio)
        }
        val clipCount = project.clips.size.coerceAtLeast(1)
        return AiEditPlan(
            title = "[Sample AI Plan] $mood Studio Cut",
            recommendedAspectRatio = ratio,
            recommendedLut = lut,
            recommendedEffect = fx,
            recommendedTransition = trans,
            cutNotes = listOf(
                "Analyzed $clipCount timeline clip(s) (${project.totalDurationMs / 1000.0}s total).",
                "Hook pacing: tighten opening cut to 1.8s with ${trans.label} transition.",
                "Color grade: apply ${lut.label} LUT with subtle vignette for depth.",
                "Audio mix: duck background music by -6dB beneath dialogue peaks."
            ),
            isSampleResponse = true
        )
    }

    override suspend fun generateAutoCaptions(
        durationMs: Long,
        topic: String,
        sourceLanguage: String,
        targetLanguage: String
    ): AiCaptionResult {
        delay(250)
        val cleanTopic = topic.ifBlank { "ProCut Studio Edit" }
        val segMs = (durationMs.coerceAtLeast(6000L) / 3L).coerceAtLeast(1800L)

        val enLines = listOf(
            "Welcome to $cleanTopic",
            "Watch how every frame transforms in ProCut Studio",
            "Subscribe & share for more creator edits!"
        )
        val hiLines = listOf(
            "$cleanTopic में आपका स्वागत है",
            "देखिए ProCut Studio में हर फ्रेम कैसे बदलता है",
            "और क्रिएटर वीडियो के लिए सब्सक्राइब और शेयर करें!"
        )

        val sourceList = if (sourceLanguage == "Hindi") hiLines else enLines
        val targetList = if (targetLanguage == "Hindi") hiLines else enLines
        val sourceFont = if (sourceLanguage == "Hindi") "hindi" else "space"
        val targetFont = if (targetLanguage == "Hindi") "hindi" else "space"

        val captions = sourceList.mapIndexed { idx, line ->
            TextOverlayItem(
                text = line,
                startMs = idx * segMs,
                durationMs = segMs - 150L,
                fontKey = sourceFont,
                fontSizeSp = 20f,
                colorHex = 0xFFFFFFFF,
                bgColorHex = 0xCC0B0D12,
                animation = TextAnimationType.KARAOKE,
                yFraction = 0.84f,
                isSubtitle = true
            )
        }
        val translated = targetList.mapIndexed { idx, line ->
            TextOverlayItem(
                text = line,
                startMs = idx * segMs,
                durationMs = segMs - 150L,
                fontKey = targetFont,
                fontSizeSp = 20f,
                colorHex = 0xFF00D8FF,
                bgColorHex = 0xCC0B0D12,
                animation = TextAnimationType.KARAOKE,
                yFraction = 0.84f,
                isSubtitle = true
            )
        }
        return AiCaptionResult(captions = captions, translatedCaptions = translated, isSampleResponse = true)
    }

    override suspend fun generateCreatorSeoPack(topic: String, platform: String, hindi: Boolean): AiCreatorPack {
        delay(200)
        val subject = topic.ifBlank { "Cinematic Mobile Video Editing" }
        val tagBase = subject.lowercase().replace(Regex("[^a-z0-9]+"), "")
        return if (hindi) {
            AiCreatorPack(
                titles = listOf(
                    "[Sample] $subject — मोबाइल पर प्रो वीडियो एडिटिंग गाइड!",
                    "[Sample] 60 सेकंड में $subject कैसे बनाएं | ProCut Studio",
                    "[Sample] वायरल $subject ट्रिक्स जो हर क्रिएटर को जाननी चाहिए"
                ),
                description = "[Sample AI Description]\nइस वीडियो में आप सीखेंगे $subject को प्रोफेशनल क्वालिटी में कैसे एडिट करें।\n\n• मल्टी-लेयर टाइमलाइन और कलर ग्रेडिंग\n• वॉइस चेंजर और बीट सिंक\n• 1080p/60FPS हार्डवेयर एक्सपोर्ट\n\nवीडियो पसंद आए तो Like, Share और Subscribe करें!",
                hashtags = listOf(
                    "#$tagBase", "#ProCutStudio", "#VideoEditingHindi", "#ReelsIndia",
                    "#YouTubeShorts", "#CreatorStudio", "#MobileEditing", "#ViralEdit"
                ),
                isSampleResponse = true
            )
        } else {
            AiCreatorPack(
                titles = listOf(
                    "[Sample] $subject — Pro Mobile Workflow for $platform",
                    "[Sample] How to Edit $subject Like a Filmmaker in 60s",
                    "[Sample] Ultimate $subject Color Grade & Sound Design Breakdown"
                ),
                description = "[Sample AI Description]\nLearn how to craft studio-grade $subject edits right from Android for $platform.\n\nChapters:\n00:00 Intro & Hook\n00:15 Timeline Cuts & Speed Ramping\n00:40 Cinematic LUT & Voice Mix\n01:05 Final Export Settings\n\nEdited in ProCut Studio.",
                hashtags = listOf(
                    "#$tagBase", "#ProCutStudio", "#${platform.replace(" ", "")}",
                    "#VideoEditing", "#Filmmaking", "#ColorGrading", "#ContentCreator", "#Shorts"
                ),
                isSampleResponse = true
            )
        }
    }

    override suspend fun generateVoiceScript(topic: String, tone: String, hindi: Boolean): String {
        delay(150)
        val clean = topic.ifBlank { "ProCut Studio" }
        return if (hindi) {
            "नमस्ते दोस्तों! आज हम $clean के बारे में $tone अंदाज में बात करेंगे। इस वीडियो को अंत तक देखें और अपनी रचनात्मकता को नई ऊंचाई दें।"
        } else {
            "Hey creators! Today we are diving into $clean with a $tone vibe. Stick around to the end to see the full before-and-after transformation!"
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
