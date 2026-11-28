package com.example.data.local

import com.example.data.model.AspectRatioPreset
import com.example.data.model.AudioTrackClip
import com.example.data.model.ColorGradeConfig
import com.example.data.model.LutPreset
import com.example.data.model.MaskShape
import com.example.data.model.MediaClipType
import com.example.data.model.OverlayLayer
import com.example.data.model.SpeedCurvePreset
import com.example.data.model.TextAnimationType
import com.example.data.model.TextOverlayItem
import com.example.data.model.TrackControls
import com.example.data.model.TransitionType
import com.example.data.model.VideoClip
import com.example.data.model.VideoProject
import com.example.data.model.VisualEffectType
import org.json.JSONArray
import org.json.JSONObject

object ProjectSerializer {

    fun toJson(project: VideoProject): String {
        val root = JSONObject().apply {
            put("id", project.id)
            put("name", project.name)
            put("aspectRatio", project.aspectRatio.name)
            put("thumbnailUri", project.thumbnailUri)
            put("pinHash", project.pinHash)
            put("isDraftRecovered", project.isDraftRecovered)
            put("createdAtMs", project.createdAtMs)
            put("updatedAtMs", project.updatedAtMs)

            put("trackControls", JSONObject().apply {
                put("videoLocked", project.trackControls.videoLocked)
                put("videoHidden", project.trackControls.videoHidden)
                put("overlayLocked", project.trackControls.overlayLocked)
                put("overlayHidden", project.trackControls.overlayHidden)
                put("textLocked", project.trackControls.textLocked)
                put("textHidden", project.trackControls.textHidden)
                put("audioLocked", project.trackControls.audioLocked)
                put("audioMuted", project.trackControls.audioMuted)
            })

            put("clips", JSONArray().apply {
                project.clips.forEach { clip ->
                    put(JSONObject().apply {
                        put("id", clip.id)
                        put("name", clip.name)
                        put("uriString", clip.uriString)
                        put("type", clip.type.name)
                        put("sourceDurationMs", clip.sourceDurationMs)
                        put("trimStartMs", clip.trimStartMs)
                        put("trimEndMs", clip.trimEndMs)
                        put("speed", clip.speed.toDouble())
                        put("speedCurve", clip.speedCurve.name)
                        put("reversed", clip.reversed)
                        put("rotationDegrees", clip.rotationDegrees)
                        put("flipHorizontal", clip.flipHorizontal)
                        put("flipVertical", clip.flipVertical)
                        put("zoomScale", clip.zoomScale.toDouble())
                        put("zoomEndScale", clip.zoomEndScale.toDouble())
                        put("backgroundBlur", clip.backgroundBlur)
                        put("volume", clip.volume.toDouble())
                        put("transitionIn", clip.transitionIn.name)
                        put("effect", clip.effect.name)
                        put("chromaKeyEnabled", clip.chromaKeyEnabled)
                        put("chromaSimilarity", clip.chromaSimilarity.toDouble())
                        put("maskShape", clip.maskShape.name)
                        put("colorGrade", JSONObject().apply {
                            put("lut", clip.colorGrade.lut.name)
                            put("brightness", clip.colorGrade.brightness.toDouble())
                            put("contrast", clip.colorGrade.contrast.toDouble())
                            put("saturation", clip.colorGrade.saturation.toDouble())
                            put("temperature", clip.colorGrade.temperature.toDouble())
                            put("highlights", clip.colorGrade.highlights.toDouble())
                            put("shadows", clip.colorGrade.shadows.toDouble())
                            put("vignette", clip.colorGrade.vignette.toDouble())
                        })
                    })
                }
            })

            put("overlays", JSONArray().apply {
                project.overlays.forEach { ov ->
                    put(JSONObject().apply {
                        put("id", ov.id)
                        put("label", ov.label)
                        put("uriString", ov.uriString)
                        put("stickerEmoji", ov.stickerEmoji)
                        put("startMs", ov.startMs)
                        put("durationMs", ov.durationMs)
                        put("xFraction", ov.xFraction.toDouble())
                        put("yFraction", ov.yFraction.toDouble())
                        put("scale", ov.scale.toDouble())
                        put("opacity", ov.opacity.toDouble())
                        put("isPip", ov.isPip)
                    })
                }
            })

            put("textOverlays", JSONArray().apply {
                project.textOverlays.forEach { tx ->
                    put(JSONObject().apply {
                        put("id", tx.id)
                        put("text", tx.text)
                        put("startMs", tx.startMs)
                        put("durationMs", tx.durationMs)
                        put("fontKey", tx.fontKey)
                        put("fontSizeSp", tx.fontSizeSp.toDouble())
                        put("colorHex", tx.colorHex)
                        put("bgColorHex", tx.bgColorHex)
                        put("is3D", tx.is3D)
                        put("hasShadow", tx.hasShadow)
                        put("hasOutline", tx.hasOutline)
                        put("animation", tx.animation.name)
                        put("xFraction", tx.xFraction.toDouble())
                        put("yFraction", tx.yFraction.toDouble())
                        put("isSubtitle", tx.isSubtitle)
                    })
                }
            })

            put("audioClips", JSONArray().apply {
                project.audioClips.forEach { au ->
                    put(JSONObject().apply {
                        put("id", au.id)
                        put("name", au.name)
                        put("uriString", au.uriString)
                        put("startMs", au.startMs)
                        put("durationMs", au.durationMs)
                        put("volume", au.volume.toDouble())
                        put("fadeInMs", au.fadeInMs)
                        put("fadeOutMs", au.fadeOutMs)
                        put("trackIndex", au.trackIndex)
                        put("muted", au.muted)
                    })
                }
            })
        }
        return root.toString()
    }

    fun fromJson(raw: String): VideoProject {
        val root = JSONObject(raw)
        val tcObj = root.optJSONObject("trackControls")
        val trackControls = if (tcObj != null) {
            TrackControls(
                videoLocked = tcObj.optBoolean("videoLocked", false),
                videoHidden = tcObj.optBoolean("videoHidden", false),
                overlayLocked = tcObj.optBoolean("overlayLocked", false),
                overlayHidden = tcObj.optBoolean("overlayHidden", false),
                textLocked = tcObj.optBoolean("textLocked", false),
                textHidden = tcObj.optBoolean("textHidden", false),
                audioLocked = tcObj.optBoolean("audioLocked", false),
                audioMuted = tcObj.optBoolean("audioMuted", false)
            )
        } else TrackControls()

        val clips = mutableListOf<VideoClip>()
        val clipsArr = root.optJSONArray("clips") ?: JSONArray()
        for (i in 0 until clipsArr.length()) {
            val c = clipsArr.getJSONObject(i)
            val cgObj = c.optJSONObject("colorGrade")
            val colorGrade = if (cgObj != null) {
                ColorGradeConfig(
                    lut = LutPreset.entries.firstOrNull { it.name == cgObj.optString("lut") } ?: LutPreset.ORIGINAL,
                    brightness = cgObj.optDouble("brightness", 0.0).toFloat(),
                    contrast = cgObj.optDouble("contrast", 1.0).toFloat(),
                    saturation = cgObj.optDouble("saturation", 1.0).toFloat(),
                    temperature = cgObj.optDouble("temperature", 0.0).toFloat(),
                    highlights = cgObj.optDouble("highlights", 0.0).toFloat(),
                    shadows = cgObj.optDouble("shadows", 0.0).toFloat(),
                    vignette = cgObj.optDouble("vignette", 0.0).toFloat()
                )
            } else ColorGradeConfig()

            clips.add(
                VideoClip(
                    id = c.optString("id"),
                    name = c.optString("name", "Clip ${i + 1}"),
                    uriString = c.optString("uriString"),
                    type = MediaClipType.entries.firstOrNull { it.name == c.optString("type") } ?: MediaClipType.VIDEO,
                    sourceDurationMs = c.optLong("sourceDurationMs", 5000L),
                    trimStartMs = c.optLong("trimStartMs", 0L),
                    trimEndMs = c.optLong("trimEndMs", 5000L),
                    speed = c.optDouble("speed", 1.0).toFloat(),
                    speedCurve = SpeedCurvePreset.entries.firstOrNull { it.name == c.optString("speedCurve") } ?: SpeedCurvePreset.LINEAR,
                    reversed = c.optBoolean("reversed", false),
                    rotationDegrees = c.optInt("rotationDegrees", 0),
                    flipHorizontal = c.optBoolean("flipHorizontal", false),
                    flipVertical = c.optBoolean("flipVertical", false),
                    zoomScale = c.optDouble("zoomScale", 1.0).toFloat(),
                    zoomEndScale = c.optDouble("zoomEndScale", 1.0).toFloat(),
                    backgroundBlur = c.optBoolean("backgroundBlur", false),
                    volume = c.optDouble("volume", 1.0).toFloat(),
                    transitionIn = TransitionType.entries.firstOrNull { it.name == c.optString("transitionIn") } ?: TransitionType.NONE,
                    effect = VisualEffectType.entries.firstOrNull { it.name == c.optString("effect") } ?: VisualEffectType.NONE,
                    colorGrade = colorGrade,
                    chromaKeyEnabled = c.optBoolean("chromaKeyEnabled", false),
                    chromaSimilarity = c.optDouble("chromaSimilarity", 0.35).toFloat(),
                    maskShape = MaskShape.entries.firstOrNull { it.name == c.optString("maskShape") } ?: MaskShape.NONE
                )
            )
        }

        val overlays = mutableListOf<OverlayLayer>()
        val ovArr = root.optJSONArray("overlays") ?: JSONArray()
        for (i in 0 until ovArr.length()) {
            val o = ovArr.getJSONObject(i)
            overlays.add(
                OverlayLayer(
                    id = o.optString("id"),
                    label = o.optString("label", "Overlay"),
                    uriString = o.optString("uriString"),
                    stickerEmoji = o.optString("stickerEmoji"),
                    startMs = o.optLong("startMs", 0L),
                    durationMs = o.optLong("durationMs", 3000L),
                    xFraction = o.optDouble("xFraction", 0.5).toFloat(),
                    yFraction = o.optDouble("yFraction", 0.5).toFloat(),
                    scale = o.optDouble("scale", 1.0).toFloat(),
                    opacity = o.optDouble("opacity", 1.0).toFloat(),
                    isPip = o.optBoolean("isPip", false)
                )
            )
        }

        val texts = mutableListOf<TextOverlayItem>()
        val txArr = root.optJSONArray("textOverlays") ?: JSONArray()
        for (i in 0 until txArr.length()) {
            val t = txArr.getJSONObject(i)
            texts.add(
                TextOverlayItem(
                    id = t.optString("id"),
                    text = t.optString("text", ""),
                    startMs = t.optLong("startMs", 0L),
                    durationMs = t.optLong("durationMs", 3500L),
                    fontKey = t.optString("fontKey", "space"),
                    fontSizeSp = t.optDouble("fontSizeSp", 26.0).toFloat(),
                    colorHex = t.optLong("colorHex", 0xFFFFFFFF),
                    bgColorHex = t.optLong("bgColorHex", 0x880B0D12),
                    is3D = t.optBoolean("is3D", false),
                    hasShadow = t.optBoolean("hasShadow", true),
                    hasOutline = t.optBoolean("hasOutline", false),
                    animation = TextAnimationType.entries.firstOrNull { it.name == t.optString("animation") } ?: TextAnimationType.FADE_IN,
                    xFraction = t.optDouble("xFraction", 0.5).toFloat(),
                    yFraction = t.optDouble("yFraction", 0.78).toFloat(),
                    isSubtitle = t.optBoolean("isSubtitle", false)
                )
            )
        }

        val audios = mutableListOf<AudioTrackClip>()
        val auArr = root.optJSONArray("audioClips") ?: JSONArray()
        for (i in 0 until auArr.length()) {
            val a = auArr.getJSONObject(i)
            audios.add(
                AudioTrackClip(
                    id = a.optString("id"),
                    name = a.optString("name", "Audio"),
                    uriString = a.optString("uriString"),
                    startMs = a.optLong("startMs", 0L),
                    durationMs = a.optLong("durationMs", 5000L),
                    volume = a.optDouble("volume", 0.9).toFloat(),
                    fadeInMs = a.optLong("fadeInMs", 300L),
                    fadeOutMs = a.optLong("fadeOutMs", 500L),
                    trackIndex = a.optInt("trackIndex", 0),
                    muted = a.optBoolean("muted", false)
                )
            )
        }

        return VideoProject(
            id = root.optString("id"),
            name = root.optString("name", "Imported Project"),
            aspectRatio = AspectRatioPreset.entries.firstOrNull { it.name == root.optString("aspectRatio") } ?: AspectRatioPreset.LANDSCAPE_16_9,
            clips = clips,
            overlays = overlays,
            textOverlays = texts,
            audioClips = audios,
            trackControls = trackControls,
            thumbnailUri = root.optString("thumbnailUri"),
            pinHash = root.optString("pinHash"),
            isDraftRecovered = root.optBoolean("isDraftRecovered", false),
            createdAtMs = root.optLong("createdAtMs", System.currentTimeMillis()),
            updatedAtMs = root.optLong("updatedAtMs", System.currentTimeMillis())
        )
    }
}
