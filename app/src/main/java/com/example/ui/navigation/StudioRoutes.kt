package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PhotoFilter
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.i18n.StudioStrings

/**
 * All 10 dedicated ProCut Studio sections, each opening its own fully functional interface.
 */
enum class StudioSection(
    val route: String,
    val icon: ImageVector,
    val showInCompactBar: Boolean = false
) {
    HOME("home", Icons.Filled.Home, true),
    VIDEO_STUDIO("video_studio", Icons.Filled.MovieCreation, true),
    VOICE_STUDIO("voice_studio", Icons.Filled.Mic, true),
    MUSIC_STUDIO("music_studio", Icons.Filled.GraphicEq, true),
    AI_STUDIO("ai_studio", Icons.Filled.AutoAwesome, false),
    PHOTO_STUDIO("photo_studio", Icons.Filled.PhotoFilter, false),
    CREATOR_STUDIO("creator_studio", Icons.Filled.Subscriptions, false),
    TEMPLATES("templates", Icons.Filled.Storefront, false),
    PROJECTS("projects", Icons.Filled.FolderOpen, true),
    SETTINGS("settings", Icons.Filled.Settings, false);

    fun title(strings: StudioStrings): String = when (this) {
        HOME -> strings.navHome
        VIDEO_STUDIO -> strings.navVideo
        VOICE_STUDIO -> strings.navVoice
        MUSIC_STUDIO -> strings.navMusic
        AI_STUDIO -> strings.navAi
        PHOTO_STUDIO -> strings.navPhoto
        CREATOR_STUDIO -> strings.navCreator
        TEMPLATES -> strings.navTemplates
        PROJECTS -> strings.navProjects
        SETTINGS -> strings.navSettings
    }
}
