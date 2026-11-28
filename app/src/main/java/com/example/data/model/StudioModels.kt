package com.example.data.model

import java.util.UUID

enum class AspectRatioPreset(val label: String, val widthRatio: Int, val heightRatio: Int, val platformHint: String) {
    LANDSCAPE_16_9("16:9", 16, 9, "YouTube / Cinema"),
    VERTICAL_9_16("9:16", 9, 16, "Reels / Shorts"),
    SQUARE_1_1("1:1", 1, 1, "Instagram Feed"),
    PORTRAIT_4_5("4:5", 4, 5, "Facebook / Portrait")
}

enum class MediaClipType { VIDEO, PHOTO, FREEZE_FRAME }

enum class TransitionType(val label: String, val is3D: Boolean = false) {
    NONE("None"),
    CROSS_DISSOLVE("Fade"),
    CUBE_3D("3D Cube", true),
    ZOOM_BLUR("Zoom Blur"),
    GLITCH_CUT("Glitch Cut"),
    SLIDE_LEFT("Slide"),
    WHIP_PAN("Whip Pan"),
    FLASH_WHITE("Flash")
}

enum class VisualEffectType(val label: String) {
    NONE("Clean"),
    CINEMATIC("Cinematic"),
    GLITCH("Glitch"),
    SHAKE("Camera Shake"),
    BLUR_BG("Blur FX"),
    FLASH("Flash Pulse"),
    LIGHT_LEAK("Light Leak"),
    LENS_FLARE("Lens Flare"),
    RGB_SPLIT("RGB Split"),
    VINTAGE("Vintage 90s"),
    VHS("VHS Tape"),
    MOTION_BLUR("Motion Blur")
}

enum class LutPreset(val label: String, val brightness: Float, val contrast: Float, val saturation: Float, val temperature: Float) {
    ORIGINAL("Original", 0f, 1f, 1f, 0f),
    TEAL_ORANGE("Teal & Orange", 0.02f, 1.18f, 1.25f, 0.12f),
    CYBER_NEON("Cyber Neon", 0.04f, 1.30f, 1.45f, -0.25f),
    GOLDEN_CINEMA("Golden Cinema", 0.05f, 1.12f, 1.15f, 0.30f),
    NOIR_BW("Noir B&W", 0f, 1.35f, 0f, 0f),
    WARM_FILM("Warm Film", 0.03f, 1.08f, 0.92f, 0.22f),
    FUJI_VIVID("Fuji Vivid", 0.02f, 1.15f, 1.38f, -0.05f)
}

enum class TextAnimationType(val label: String) {
    NONE("Static"),
    FADE_IN("Fade In"),
    POP_SCALE("Pop Bounce"),
    SLIDE_UP("Slide Up"),
    TYPEWRITER("Typewriter"),
    KARAOKE("Karaoke Word")
}

enum class MaskShape(val label: String) {
    NONE("None"),
    CIRCLE("Circle"),
    RECTANGLE("Frame"),
    CINEMA_235("2.35:1 Bars")
}

enum class SpeedCurvePreset(val label: String) {
    LINEAR("Uniform"),
    MONTAGE("Montage Ramp"),
    HERO_SLOW("Hero Slow-Mo"),
    BULLET("Bullet Burst"),
    JUMP_CUT("Beat Sync")
}

data class ColorGradeConfig(
    val lut: LutPreset = LutPreset.ORIGINAL,
    val brightness: Float = 0f,      // -0.5f..0.5f
    val contrast: Float = 1f,        // 0.5f..2.0f
    val saturation: Float = 1f,      // 0f..2.0f
    val temperature: Float = 0f,     // -0.5f..0.5f
    val highlights: Float = 0f,      // -0.5f..0.5f
    val shadows: Float = 0f,         // -0.5f..0.5f
    val vignette: Float = 0f         // 0f..1f
)

data class VideoClip(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val uriString: String,
    val type: MediaClipType = MediaClipType.VIDEO,
    val sourceDurationMs: Long = 5000L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 5000L,
    val speed: Float = 1f,           // 0.25f..10f
    val speedCurve: SpeedCurvePreset = SpeedCurvePreset.LINEAR,
    val reversed: Boolean = false,
    val rotationDegrees: Int = 0,    // 0, 90, 180, 270
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val zoomScale: Float = 1f,       // 1f..3f
    val zoomEndScale: Float = 1f,    // keyframe end scale
    val backgroundBlur: Boolean = false,
    val volume: Float = 1f,
    val transitionIn: TransitionType = TransitionType.NONE,
    val effect: VisualEffectType = VisualEffectType.NONE,
    val colorGrade: ColorGradeConfig = ColorGradeConfig(),
    val chromaKeyEnabled: Boolean = false,
    val chromaSimilarity: Float = 0.35f,
    val maskShape: MaskShape = MaskShape.NONE
) {
    val effectiveDurationMs: Long
        get() = ((trimEndMs - trimStartMs).coerceAtLeast(250L) / speed.coerceIn(0.25f, 10f)).toLong().coerceAtLeast(200L)
}

data class OverlayLayer(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val uriString: String = "",
    val stickerEmoji: String = "",
    val startMs: Long = 0L,
    val durationMs: Long = 3000L,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.5f,
    val scale: Float = 1f,
    val opacity: Float = 1f,
    val isPip: Boolean = false
)

data class TextOverlayItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val startMs: Long = 0L,
    val durationMs: Long = 3500L,
    val fontKey: String = "space",
    val fontSizeSp: Float = 26f,
    val colorHex: Long = 0xFFFFFFFF,
    val bgColorHex: Long = 0x880B0D12,
    val is3D: Boolean = false,
    val hasShadow: Boolean = true,
    val hasOutline: Boolean = false,
    val animation: TextAnimationType = TextAnimationType.FADE_IN,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.78f,
    val isSubtitle: Boolean = false
)

data class AudioTrackClip(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val uriString: String,
    val startMs: Long = 0L,
    val durationMs: Long = 5000L,
    val volume: Float = 0.9f,
    val fadeInMs: Long = 300L,
    val fadeOutMs: Long = 500L,
    val trackIndex: Int = 0, // 0 = Voiceover / A1, 1 = Music / A2
    val muted: Boolean = false
)

data class TrackControls(
    val videoLocked: Boolean = false,
    val videoHidden: Boolean = false,
    val overlayLocked: Boolean = false,
    val overlayHidden: Boolean = false,
    val textLocked: Boolean = false,
    val textHidden: Boolean = false,
    val audioLocked: Boolean = false,
    val audioMuted: Boolean = false
)

data class VideoProject(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Untitled Edit",
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.LANDSCAPE_16_9,
    val clips: List<VideoClip> = emptyList(),
    val overlays: List<OverlayLayer> = emptyList(),
    val textOverlays: List<TextOverlayItem> = emptyList(),
    val audioClips: List<AudioTrackClip> = emptyList(),
    val trackControls: TrackControls = TrackControls(),
    val thumbnailUri: String = "",
    val pinHash: String = "",
    val isDraftRecovered: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val totalDurationMs: Long
        get() {
            val videoLen = clips.sumOf { it.effectiveDurationMs }
            val textLen = textOverlays.maxOfOrNull { it.startMs + it.durationMs } ?: 0L
            val audioLen = audioClips.maxOfOrNull { it.startMs + it.durationMs } ?: 0L
            return maxOf(videoLen, textLen, audioLen, 1000L)
        }
}

enum class ExportResolution(val label: String, val width: Int, val height: Int, val requiresHighSpec: Boolean = false) {
    SD_480P("480p", 854, 480),
    HD_720P("720p HD", 1280, 720),
    FHD_1080P("1080p Full HD", 1920, 1080),
    QHD_2K("2K QHD", 2560, 1440, true),
    UHD_4K("4K UHD", 3840, 2160, true)
}

enum class ExportCodec(val label: String, val mimeType: String) {
    H264("H.264 (AVC)", "video/avc"),
    H265("H.265 (HEVC)", "video/hevc")
}

enum class ExportFormat(val label: String, val extension: String) {
    MP4_VIDEO("MP4 Video", "mp4"),
    WAV_AUDIO("WAV Audio", "wav"),
    M4A_AUDIO("AAC Audio", "m4a")
}

data class ExportConfig(
    val resolution: ExportResolution = ExportResolution.HD_720P,
    val fps: Int = 30,
    val bitrateMbps: Int = 8,
    val codec: ExportCodec = ExportCodec.H264,
    val format: ExportFormat = ExportFormat.MP4_VIDEO,
    val compressOutput: Boolean = false
)

data class MarketplaceAsset(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val isPremium: Boolean,
    val isOnlineOnly: Boolean,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.VERTICAL_9_16,
    val lutPreset: LutPreset = LutPreset.TEAL_ORANGE,
    val effectType: VisualEffectType = VisualEffectType.CINEMATIC,
    val transitionType: TransitionType = TransitionType.CUBE_3D,
    val previewDrawableKey: String = "reel"
)
