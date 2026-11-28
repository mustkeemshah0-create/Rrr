package com.example.ui.screens

import androidx.compose.runtime.Composable
import com.example.ui.navigation.StudioSection
import com.example.viewmodel.StudioViewModel

@Composable
fun HomeScreen(
    viewModel: StudioViewModel,
    onNavigate: (StudioSection) -> Unit
) {
    MainDashboard(
        viewModel = viewModel,
        onNavigate = onNavigate
    )
}
