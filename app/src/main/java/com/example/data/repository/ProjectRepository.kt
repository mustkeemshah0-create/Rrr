package com.example.data.repository

import com.example.data.local.ExportRecordDao
import com.example.data.local.ExportRecordEntity
import com.example.data.local.InstalledAssetDao
import com.example.data.local.InstalledAssetEntity
import com.example.data.local.ProjectDao
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectSerializer
import com.example.data.model.AspectRatioPreset
import com.example.data.model.LutPreset
import com.example.data.model.MarketplaceAsset
import com.example.data.model.TransitionType
import com.example.data.model.VideoProject
import com.example.data.model.VisualEffectType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.util.UUID

class ProjectRepository(
    private val projectDao: ProjectDao,
    private val assetDao: InstalledAssetDao,
    private val exportDao: ExportRecordDao
) {
    val allProjects: Flow<List<VideoProject>> = projectDao.observeAllProjects().map { list ->
        list.mapNotNull { entity ->
            runCatching { ProjectSerializer.fromJson(entity.payloadJson) }.getOrNull()
        }
    }

    val installedAssets: Flow<List<InstalledAssetEntity>> = assetDao.observeInstalled()

    val recentExports: Flow<List<ExportRecordEntity>> = exportDao.observeRecentExports()

    suspend fun saveProject(project: VideoProject) {
        val now = System.currentTimeMillis()
        val updated = project.copy(updatedAtMs = now)
        val json = ProjectSerializer.toJson(updated)
        val entity = ProjectEntity(
            id = updated.id,
            name = updated.name,
            aspectRatio = updated.aspectRatio.name,
            payloadJson = json,
            thumbnailUri = updated.thumbnailUri.ifBlank { updated.clips.firstOrNull()?.uriString.orEmpty() },
            pinHash = updated.pinHash,
            durationMs = updated.totalDurationMs,
            clipCount = updated.clips.size,
            isDraftRecovered = updated.isDraftRecovered,
            createdAtMs = updated.createdAtMs,
            updatedAtMs = now
        )
        projectDao.upsert(entity)
    }

    suspend fun getProject(id: String): VideoProject? {
        val entity = projectDao.getById(id) ?: return null
        return runCatching { ProjectSerializer.fromJson(entity.payloadJson) }.getOrNull()
    }

    suspend fun deleteProject(id: String) {
        projectDao.deleteById(id)
    }

    suspend fun renameProject(id: String, newName: String) {
        val existing = getProject(id) ?: return
        saveProject(existing.copy(name = newName.trim().ifBlank { existing.name }))
    }

    suspend fun duplicateProject(id: String): VideoProject? {
        val existing = getProject(id) ?: return null
        val copy = existing.copy(
            id = UUID.randomUUID().toString(),
            name = "${existing.name} (Copy)",
            pinHash = "",
            createdAtMs = System.currentTimeMillis(),
            updatedAtMs = System.currentTimeMillis()
        )
        saveProject(copy)
        return copy
    }

    suspend fun setProjectPin(id: String, rawPin: String) {
        val existing = getProject(id) ?: return
        val hash = if (rawPin.isBlank()) "" else sha256(rawPin)
        saveProject(existing.copy(pinHash = hash))
    }

    fun verifyPin(project: VideoProject, candidatePin: String): Boolean {
        if (project.pinHash.isBlank()) return true
        return project.pinHash == sha256(candidatePin)
    }

    suspend fun installAsset(asset: MarketplaceAsset) {
        assetDao.install(
            InstalledAssetEntity(
                assetId = asset.id,
                title = asset.title,
                category = asset.category
            )
        )
    }

    suspend fun uninstallAsset(assetId: String) {
        assetDao.uninstall(assetId)
    }

    suspend fun recordExport(
        projectName: String,
        outputPath: String,
        formatLabel: String,
        resolutionLabel: String,
        fileSizeBytes: Long
    ) {
        exportDao.insert(
            ExportRecordEntity(
                projectName = projectName,
                outputPath = outputPath,
                formatLabel = formatLabel,
                resolutionLabel = resolutionLabel,
                fileSizeBytes = fileSizeBytes
            )
        )
    }

    fun getMarketplaceCatalog(): List<MarketplaceAsset> = listOf(
        MarketplaceAsset(
            id = "tpl_cyber_reel",
            title = "Neon Tokyo Reel Pack",
            category = "Reel Templates",
            description = "9:16 high-energy beat-synced cuts with Cyber Neon LUT & Glitch Cut transitions.",
            isPremium = false,
            isOnlineOnly = false,
            aspectRatio = AspectRatioPreset.VERTICAL_9_16,
            lutPreset = LutPreset.CYBER_NEON,
            effectType = VisualEffectType.RGB_SPLIT,
            transitionType = TransitionType.GLITCH_CUT,
            previewDrawableKey = "reel"
        ),
        MarketplaceAsset(
            id = "tpl_imax_intro",
            title = "Himalayan Golden Intro",
            category = "Intro Templates",
            description = "16:9 widescreen cinema opener with Golden Cinema LUT, 3D Title & Cross Dissolve.",
            isPremium = false,
            isOnlineOnly = false,
            aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
            lutPreset = LutPreset.GOLDEN_CINEMA,
            effectType = VisualEffectType.CINEMATIC,
            transitionType = TransitionType.CROSS_DISSOLVE,
            previewDrawableKey = "cinema"
        ),
        MarketplaceAsset(
            id = "tpl_creator_outro",
            title = "YouTube Pro Outro & Sub",
            category = "Outro Templates",
            description = "Subscribe & Like animated end-screen cards with Teal & Orange grading.",
            isPremium = false,
            isOnlineOnly = false,
            aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
            lutPreset = LutPreset.TEAL_ORANGE,
            effectType = VisualEffectType.LENS_FLARE,
            transitionType = TransitionType.CUBE_3D,
            previewDrawableKey = "creator"
        ),
        MarketplaceAsset(
            id = "fx_vhs_retro",
            title = "Retro 1994 VHS Pack",
            category = "Video Effects",
            description = "Authentic analog VHS scanlines, warm film grain, and chroma drift.",
            isPremium = false,
            isOnlineOnly = false,
            aspectRatio = AspectRatioPreset.SQUARE_1_1,
            lutPreset = LutPreset.WARM_FILM,
            effectType = VisualEffectType.VHS,
            transitionType = TransitionType.FLASH_WHITE,
            previewDrawableKey = "reel"
        ),
        MarketplaceAsset(
            id = "lut_fuji_pro",
            title = "Fuji Eterna Film LUT",
            category = "LUT Filters",
            description = "Rich cinema shadows and vibrant skin-safe highlights for travel vlogs.",
            isPremium = false,
            isOnlineOnly = false,
            aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
            lutPreset = LutPreset.FUJI_VIVID,
            effectType = VisualEffectType.LIGHT_LEAK,
            transitionType = TransitionType.WHIP_PAN,
            previewDrawableKey = "cinema"
        ),
        MarketplaceAsset(
            id = "tr_3d_cube",
            title = "3D Spatial Cube & Whip",
            category = "Transitions",
            description = "Dynamic 3D geometric transition kit tuned for 60 FPS timelines.",
            isPremium = false,
            isOnlineOnly = false,
            aspectRatio = AspectRatioPreset.VERTICAL_9_16,
            lutPreset = LutPreset.TEAL_ORANGE,
            effectType = VisualEffectType.MOTION_BLUR,
            transitionType = TransitionType.CUBE_3D,
            previewDrawableKey = "creator"
        ),
        MarketplaceAsset(
            id = "gs_chroma_sub",
            title = "Green Screen Subscribe FX",
            category = "Green Screen Assets",
            description = "Chroma-key ready lower-thirds and kinetic bell overlays.",
            isPremium = true,
            isOnlineOnly = true,
            aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
            lutPreset = LutPreset.ORIGINAL,
            effectType = VisualEffectType.NONE,
            transitionType = TransitionType.SLIDE_LEFT,
            previewDrawableKey = "creator"
        ),
        MarketplaceAsset(
            id = "sfx_cinema_boom",
            title = "Cinematic Risers & Whoosh",
            category = "Music & Sound FX",
            description = "16 synthesized transition whooshes, sub drops, and lo-fi studio loops.",
            isPremium = false,
            isOnlineOnly = false,
            aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
            lutPreset = LutPreset.NOIR_BW,
            effectType = VisualEffectType.CINEMATIC,
            transitionType = TransitionType.ZOOM_BLUR,
            previewDrawableKey = "cinema"
        ),
        MarketplaceAsset(
            id = "font_devanagari_pro",
            title = "Hindi & 3D Title Kit",
            category = "Animated Titles",
            description = "Bold Devanagari + Bebas Neue karaoke titles with shadow and outline styles.",
            isPremium = false,
            isOnlineOnly = false,
            aspectRatio = AspectRatioPreset.VERTICAL_9_16,
            lutPreset = LutPreset.GOLDEN_CINEMA,
            effectType = VisualEffectType.NONE,
            transitionType = TransitionType.CROSS_DISSOLVE,
            previewDrawableKey = "reel"
        )
    )

    companion object {
        fun sha256(input: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
