package com.example.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    HINDI("hi", "हिन्दी (Hindi)")
}

@Immutable
data class StudioStrings(
    val appName: String,
    val navHome: String,
    val navVideo: String,
    val navVoice: String,
    val navMusic: String,
    val navAi: String,
    val navPhoto: String,
    val navCreator: String,
    val navTemplates: String,
    val navProjects: String,
    val navSettings: String,
    val newProject: String,
    val importMedia: String,
    val createSample: String,
    val exportVideo: String,
    val recentProjects: String,
    val allStudios: String,
    val deviceReady: String,
    val offlineReady: String,
    val onlineRequired: String,
    val saveProject: String,
    val undo: String,
    val redo: String,
    val split: String,
    val trim: String,
    val speed: String,
    val effects: String,
    val colorGrade: String,
    val textSubtitles: String,
    val audioTracks: String,
    val recordVoice: String,
    val stopRecording: String,
    val applyToTimeline: String,
    val exportWav: String,
    val settingsTitle: String,
    val darkThemeLabel: String,
    val languageLabel: String,
    val performanceLabel: String,
    val clearCache: String,
    val privacyPolicy: String,
    val termsConditions: String
)

val EnglishStrings = StudioStrings(
    appName = "ProCut Studio",
    navHome = "Home",
    navVideo = "Video",
    navVoice = "Voice",
    navMusic = "Music",
    navAi = "AI Studio",
    navPhoto = "Photo",
    navCreator = "Creator",
    navTemplates = "Templates",
    navProjects = "Projects",
    navSettings = "Settings",
    newProject = "New Video Project",
    importMedia = "Import Media",
    createSample = "Generate Demo Clip",
    exportVideo = "Export",
    recentProjects = "Recent Projects",
    allStudios = "Pro Creative Studios",
    deviceReady = "Hardware Engine Profile",
    offlineReady = "Offline Ready",
    onlineRequired = "Online • Cloud AI",
    saveProject = "Save",
    undo = "Undo",
    redo = "Redo",
    split = "Split",
    trim = "Trim",
    speed = "Speed",
    effects = "Effects",
    colorGrade = "Color",
    textSubtitles = "Text & SRT",
    audioTracks = "Audio",
    recordVoice = "Record Voice",
    stopRecording = "Stop",
    applyToTimeline = "Apply to Video Timeline",
    exportWav = "Export WAV",
    settingsTitle = "Studio Settings",
    darkThemeLabel = "Obsidian Dark Theme",
    languageLabel = "App Language",
    performanceLabel = "Proxy & Performance",
    clearCache = "Clear Cache",
    privacyPolicy = "Privacy Policy",
    termsConditions = "Terms & Conditions"
)

val HindiStrings = StudioStrings(
    appName = "प्रोकट स्टूडियो",
    navHome = "होम",
    navVideo = "वीडियो",
    navVoice = "वॉइस",
    navMusic = "म्यूज़िक",
    navAi = "AI स्टूडियो",
    navPhoto = "फोटो",
    navCreator = "क्रिएटर",
    navTemplates = "टेम्पलेट्स",
    navProjects = "प्रोजेक्ट्स",
    navSettings = "सेटिंग्स",
    newProject = "नया वीडियो प्रोजेक्ट",
    importMedia = "मीडिया इम्पोर्ट करें",
    createSample = "डेमो क्लिप बनाएं",
    exportVideo = "एक्सपोर्ट",
    recentProjects = "हाल के प्रोजेक्ट्स",
    allStudios = "प्रो क्रिएटिव स्टूडियो",
    deviceReady = "हार्डवेयर इंजन प्रोफ़ाइल",
    offlineReady = "ऑफ़लाइन तैयार",
    onlineRequired = "ऑनलाइन • क्लाउड AI",
    saveProject = "सेव करें",
    undo = "अंडू",
    redo = "रीडू",
    split = "स्प्लिट",
    trim = "ट्रिम",
    speed = "स्पीड",
    effects = "इफेक्ट्स",
    colorGrade = "कलर ग्रेड",
    textSubtitles = "टेक्स्ट / SRT",
    audioTracks = "ऑडियो",
    recordVoice = "वॉइस रिकॉर्ड करें",
    stopRecording = "रोकें",
    applyToTimeline = "वीडियो टाइमलाइन में जोड़ें",
    exportWav = "WAV एक्सपोर्ट",
    settingsTitle = "स्टूडियो सेटिंग्स",
    darkThemeLabel = "डार्क थीम",
    languageLabel = "ऐप की भाषा",
    performanceLabel = "प्रॉक्सी और परफॉर्मेंस",
    clearCache = "कैश साफ़ करें",
    privacyPolicy = "गोपनीयता नीति",
    termsConditions = "नियम और शर्तें"
)

val LocalStudioStrings = staticCompositionLocalOf { EnglishStrings }

@Composable
fun ProvideStudioStrings(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val strings = if (language == AppLanguage.HINDI) HindiStrings else EnglishStrings
    CompositionLocalProvider(LocalStudioStrings provides strings, content = content)
}
