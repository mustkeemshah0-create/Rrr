package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.i18n.LocalStudioStrings
import com.example.ui.i18n.ProvideStudioStrings
import com.example.ui.navigation.StudioSection
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.CreatorStudioScreen
import com.example.ui.screens.MainDashboard
import com.example.ui.screens.MusicStudioScreen
import com.example.ui.screens.PhotoStudioScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.screens.VideoStudioScreen
import com.example.ui.screens.VoiceStudioScreen
import com.example.ui.theme.ProCutTheme
import com.example.viewmodel.StudioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ProCutStudioApp()
        }
    }
}

@Composable
fun ProCutStudioApp(viewModel: StudioViewModel = viewModel()) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: StudioSection.HOME.route
    val currentSection = StudioSection.entries.firstOrNull { it.route == currentRoute } ?: StudioSection.HOME
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    fun navigateToSection(section: StudioSection) {
        if (section.route == currentRoute) return
        navController.navigate(section.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    ProCutTheme(darkTheme = prefs.darkTheme) {
        ProvideStudioStrings(language = prefs.language) {
            val strings = LocalStudioStrings.current
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isWideScreen = maxWidth >= 600.dp

                    if (isWideScreen) {
                        Scaffold(
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) }
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    StudioSection.entries.forEach { section ->
                                        NavigationRailItem(
                                            selected = currentSection == section,
                                            onClick = { navigateToSection(section) },
                                            icon = { Icon(section.icon, contentDescription = section.title(strings)) },
                                            label = { Text(section.title(strings), maxLines = 1) },
                                            modifier = Modifier.testTag("rail_${section.route}")
                                        )
                                    }
                                }
                                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                    StudioNavHost(
                                        navController = navController,
                                        viewModel = viewModel,
                                        onNavigate = ::navigateToSection
                                    )
                                }
                            }
                        }
                    } else {
                        val compactTabs = remember { StudioSection.entries.filter { it.showInCompactBar } }
                        Scaffold(
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    compactTabs.forEach { section ->
                                        NavigationBarItem(
                                            selected = currentSection == section,
                                            onClick = { navigateToSection(section) },
                                            icon = { Icon(section.icon, contentDescription = section.title(strings)) },
                                            label = { Text(section.title(strings), maxLines = 1) },
                                            modifier = Modifier.testTag("nav_${section.route}")
                                        )
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                StudioNavHost(
                                    navController = navController,
                                    viewModel = viewModel,
                                    onNavigate = ::navigateToSection
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioNavHost(
    navController: NavHostController,
    viewModel: StudioViewModel,
    onNavigate: (StudioSection) -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = StudioSection.HOME.route,
        modifier = Modifier.fillMaxSize()
    ) {
        composable(StudioSection.HOME.route) {
            MainDashboard(viewModel = viewModel, onNavigate = onNavigate)
        }
        composable(StudioSection.VIDEO_STUDIO.route) {
            VideoStudioScreen(viewModel = viewModel)
        }
        composable(StudioSection.VOICE_STUDIO.route) {
            VoiceStudioScreen(
                viewModel = viewModel,
                onOpenVideoStudio = { onNavigate(StudioSection.VIDEO_STUDIO) }
            )
        }
        composable(StudioSection.MUSIC_STUDIO.route) {
            MusicStudioScreen(
                viewModel = viewModel,
                onOpenVideoStudio = { onNavigate(StudioSection.VIDEO_STUDIO) }
            )
        }
        composable(StudioSection.AI_STUDIO.route) {
            AiStudioScreen(
                viewModel = viewModel,
                onOpenVideoStudio = { onNavigate(StudioSection.VIDEO_STUDIO) }
            )
        }
        composable(StudioSection.PHOTO_STUDIO.route) {
            PhotoStudioScreen(
                viewModel = viewModel,
                onOpenVideoStudio = { onNavigate(StudioSection.VIDEO_STUDIO) }
            )
        }
        composable(StudioSection.CREATOR_STUDIO.route) {
            CreatorStudioScreen(
                viewModel = viewModel,
                onOpenVideoStudio = { onNavigate(StudioSection.VIDEO_STUDIO) }
            )
        }
        composable(StudioSection.TEMPLATES.route) {
            TemplatesScreen(
                viewModel = viewModel,
                onOpenVideoStudio = { onNavigate(StudioSection.VIDEO_STUDIO) }
            )
        }
        composable(StudioSection.PROJECTS.route) {
            ProjectsScreen(
                viewModel = viewModel,
                onOpenVideoStudio = { onNavigate(StudioSection.VIDEO_STUDIO) }
            )
        }
        composable(StudioSection.SETTINGS.route) {
            SettingsScreen(viewModel = viewModel)
        }
    }
}
