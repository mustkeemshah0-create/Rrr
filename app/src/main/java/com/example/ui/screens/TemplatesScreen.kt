package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioGlassCard
import com.example.ui.theme.CineCyan
import com.example.ui.theme.MintSignal
import com.example.ui.theme.NeonGold
import com.example.ui.theme.SolarCoral
import com.example.ui.theme.StudioViolet
import com.example.viewmodel.StudioViewModel

@Composable
fun TemplatesScreen(
    viewModel: StudioViewModel,
    onOpenVideoStudio: () -> Unit
) {
    val installed by viewModel.installedAssets.collectAsStateWithLifecycle()
    val installedIds = remember(installed) { installed.map { it.assetId }.toSet() }
    val catalog = viewModel.marketplaceCatalog
    val categories = remember { listOf("All") + catalog.map { it.category }.distinct() }
    var selectedCategory by remember { mutableStateOf("All") }

    val filtered = remember(selectedCategory) {
        if (selectedCategory == "All") catalog else catalog.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Templates & Asset Marketplace", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Effects • 3D Transitions • LUTs • Intros • Reels • Green Screen",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(text = "${installedIds.size} INSTALLED", color = MintSignal)
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { asset ->
            val isInstalled = asset.id in installedIds
            val drawableRes = when (asset.previewDrawableKey) {
                "cinema" -> R.drawable.img_template_cinema_1795841055536
                "creator" -> R.drawable.img_template_creator_1795841056487
                else -> R.drawable.img_template_reel_1795841056496
            }
            StudioGlassCard(modifier = Modifier.fillMaxWidth().testTag("asset_card_${asset.id}")) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        Image(
                            painter = painterResource(drawableRes),
                            contentDescription = asset.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill(
                                text = if (asset.isPremium) "PRO PACK" else "FREE",
                                color = if (asset.isPremium) NeonGold else MintSignal
                            )
                            StatusPill(
                                text = if (asset.isOnlineOnly) "ONLINE" else "OFFLINE READY",
                                color = if (asset.isOnlineOnly) StudioViolet else CineCyan
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(asset.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${asset.category} • ${asset.aspectRatio.label} • ${asset.lutPreset.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CineCyan
                            )
                        }
                    }
                    Text(
                        text = asset.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.installMarketplaceAsset(asset) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isInstalled) Icons.Filled.CheckCircle else Icons.Filled.CloudDownload,
                                contentDescription = "Install",
                                tint = if (isInstalled) MintSignal else CineCyan
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isInstalled) "Installed" else "Download")
                        }
                        Button(
                            onClick = {
                                viewModel.applyTemplateAsset(asset)
                                onOpenVideoStudio()
                            },
                            modifier = Modifier.weight(1.2f).testTag("apply_asset_${asset.id}")
                        ) {
                            Icon(Icons.Filled.MovieCreation, contentDescription = "Apply")
                            Spacer(Modifier.width(6.dp))
                            Text("Apply to Edit")
                        }
                    }
                }
            }
        }
    }
}
