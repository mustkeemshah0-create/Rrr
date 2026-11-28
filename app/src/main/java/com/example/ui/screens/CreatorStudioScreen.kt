package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AspectRatioPreset
import com.example.data.model.TextAnimationType
import com.example.data.model.TextOverlayItem
import com.example.data.repository.AiCreatorPack
import com.example.engine.PhotoEditEngine
import com.example.ui.components.GradientStudioButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioGlassCard
import com.example.ui.theme.CineCyan
import com.example.ui.theme.MintSignal
import com.example.ui.theme.NeonGold
import com.example.ui.theme.SolarCoral
import com.example.ui.theme.StudioViolet
import com.example.viewmodel.StudioViewModel
import kotlinx.coroutines.launch

@Composable
fun CreatorStudioScreen(
    viewModel: StudioViewModel,
    onOpenVideoStudio: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Thumbnail Designer State
    var thumbHeadline by remember { mutableStateOf("PRO EDIT IN 60 SEC") }
    var thumbSub by remember { mutableStateOf("ProCut Studio • 4K Workflow") }
    var thumbBadge by remember { mutableStateOf("NEW 2026") }
    var backdropKey by remember { mutableIntStateOf(0) }
    var accentArgb by remember { mutableIntStateOf(AndroidColor.rgb(255, 77, 109)) }
    var renderedThumb by remember { mutableStateOf<Bitmap?>(null) }

    // Intro / Outro / Subscribe Builder State
    var channelName by remember { mutableStateOf("ProCut Creator") }
    var creatorAspect by remember { mutableStateOf(AspectRatioPreset.VERTICAL_9_16) }

    // SEO Title / Description / Hashtag Generator
    var seoTopic by remember { mutableStateOf("Mobile Video Editing Tutorial") }
    var seoPlatform by remember { mutableStateOf("YouTube") }
    var seoHindi by remember { mutableStateOf(false) }
    var seoPack by remember { mutableStateOf<AiCreatorPack?>(null) }

    val backdropRes = when (backdropKey) {
        1 -> R.drawable.img_template_reel_1795841056496
        2 -> R.drawable.img_template_cinema_1795841055536
        else -> R.drawable.img_template_creator_1795841056487
    }

    LaunchedEffect(thumbHeadline, thumbSub, thumbBadge, backdropKey, accentArgb) {
        val bg = PhotoEditEngine.loadDrawableBitmap(context, backdropRes, 960)
        renderedThumb = PhotoEditEngine.renderYouTubeThumbnail(
            context = context,
            backdrop = bg,
            headline = thumbHeadline,
            subHeadline = thumbSub,
            badgeText = thumbBadge,
            accentColor = accentArgb,
            fontKey = if (thumbHeadline.any { it in '\u0900'..'\u097F' }) "hindi" else "bebas"
        )
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        viewModel.showMessage("Copied $label to clipboard")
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
                    Text("YouTube & Social Creator Studio", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "1280×720 Thumbnail Maker • Intros/Outros • Reels/Shorts • SEO",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(text = "CREATOR PRO", color = SolarCoral)
            }
        }

        // 1. Live 1280x720 YouTube Thumbnail Maker
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("YouTube Thumbnail Maker (1280×720 HD)", style = MaterialTheme.typography.titleMedium)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        renderedThumb?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "YouTube thumbnail preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "Creator Neon", 1 to "Tokyo Night", 2 to "Cinema Peaks").forEach { (k, lbl) ->
                            FilterChip(selected = backdropKey == k, onClick = { backdropKey = k }, label = { Text(lbl) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "Coral" to AndroidColor.rgb(255, 77, 109),
                            "Cyan" to AndroidColor.rgb(0, 216, 255),
                            "Gold" to AndroidColor.rgb(255, 184, 48),
                            "Violet" to AndroidColor.rgb(155, 107, 255)
                        ).forEach { (lbl, col) ->
                            FilterChip(selected = accentArgb == col, onClick = { accentArgb = col }, label = { Text(lbl) })
                        }
                    }
                    OutlinedTextField(
                        value = thumbHeadline,
                        onValueChange = { thumbHeadline = it },
                        label = { Text("Bold Headline (English / हिन्दी)") },
                        modifier = Modifier.fillMaxWidth().testTag("creator_thumb_headline_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = thumbSub,
                            onValueChange = { thumbSub = it },
                            label = { Text("Subheadline") },
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = thumbBadge,
                            onValueChange = { thumbBadge = it },
                            label = { Text("Badge") },
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                    GradientStudioButton(
                        text = "Export 1280×720 Thumbnail to Gallery",
                        icon = Icons.Filled.SaveAlt,
                        onClick = {
                            renderedThumb?.let { bmp ->
                                PhotoEditEngine.saveBitmapToGallery(context, bmp, "YT_Thumbnail_${System.currentTimeMillis()}")
                                viewModel.showMessage("Saved 1280×720 YouTube Thumbnail PNG to Gallery!")
                            }
                        },
                        testTagName = "creator_export_thumb_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 2. Intro / Outro / Subscribe / Reels & Shorts Builder
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Subscriptions, contentDescription = "Intro Outro", tint = CineCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("Intro, Outro, Subscribe & Reels Builder", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(
                        value = channelName,
                        onValueChange = { channelName = it },
                        label = { Text("Channel / Brand Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AspectRatioPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = creatorAspect == preset,
                                onClick = { creatorAspect = preset },
                                label = { Text("${preset.label} ${preset.platformHint.substringBefore(" ")}") }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                viewModel.setAspectRatio(creatorAspect)
                                viewModel.addTextOverlay(
                                    TextOverlayItem(
                                        text = channelName.uppercase(),
                                        startMs = 0L,
                                        durationMs = 3000L,
                                        fontKey = "bebas",
                                        fontSizeSp = 32f,
                                        colorHex = 0xFF00D8FF,
                                        is3D = true,
                                        animation = TextAnimationType.POP_SCALE
                                    )
                                )
                                viewModel.addStickerOverlay("🔔", "Subscribe Bell")
                                viewModel.showMessage("Built Intro + Subscribe Animation on timeline")
                                onOpenVideoStudio()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.MovieCreation, contentDescription = "Build Intro")
                            Spacer(Modifier.width(4.dp))
                            Text("Build Intro + Sub")
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.setAspectRatio(creatorAspect)
                                viewModel.addTextOverlay(
                                    TextOverlayItem(
                                        text = "LIKE • SHARE • SUBSCRIBE",
                                        startMs = 0L,
                                        durationMs = 3500L,
                                        fontKey = "bebas",
                                        fontSizeSp = 28f,
                                        colorHex = 0xFFFF4D6D,
                                        is3D = true,
                                        animation = TextAnimationType.SLIDE_UP
                                    )
                                )
                                viewModel.addStickerOverlay("👍", "Like & Share")
                                viewModel.showMessage("Built Outro & Like/Share card on timeline")
                                onOpenVideoStudio()
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Build Outro Card") }
                    }
                }
            }
        }

        // 3. Title, Description & Automatic Hashtag Generator
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Tag, contentDescription = "Hashtag Generator", tint = NeonGold)
                            Spacer(Modifier.width(8.dp))
                            Text("Title, Description & Hashtags", style = MaterialTheme.typography.titleMedium)
                        }
                        StatusPill(text = if (seoHindi) "हिन्दी" else "EN", color = StudioViolet)
                    }
                    OutlinedTextField(
                        value = seoTopic,
                        onValueChange = { seoTopic = it },
                        label = { Text("Video Topic") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("YouTube", "Instagram Reels", "YouTube Shorts", "Facebook").forEach { plat ->
                            FilterChip(selected = seoPlatform == plat, onClick = { seoPlatform = plat }, label = { Text(plat) })
                        }
                        FilterChip(selected = seoHindi, onClick = { seoHindi = !seoHindi }, label = { Text("हिन्दी Mode") })
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                seoPack = viewModel.aiRepository.generateCreatorSeoPack(seoTopic, seoPlatform, seoHindi)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("creator_generate_seo_button")
                    ) {
                        Text("Generate Titles, Description & Hashtags")
                    }
                    seoPack?.let { pack ->
                        Text("Titles:", style = MaterialTheme.typography.labelLarge, color = CineCyan)
                        pack.titles.forEach { t -> Text("• $t", style = MaterialTheme.typography.bodySmall) }
                        Text("Description:", style = MaterialTheme.typography.labelLarge, color = MintSignal)
                        Text(pack.description, style = MaterialTheme.typography.bodySmall)
                        Text("Hashtags:", style = MaterialTheme.typography.labelLarge, color = NeonGold)
                        Text(pack.hashtags.joinToString(" "), style = MaterialTheme.typography.bodySmall, color = CineCyan)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { copyToClipboard("Description", pack.description) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Description")
                                Spacer(Modifier.width(4.dp))
                                Text("Copy Desc")
                            }
                            OutlinedButton(
                                onClick = { copyToClipboard("Hashtags", pack.hashtags.joinToString(" ")) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Hashtags")
                                Spacer(Modifier.width(4.dp))
                                Text("Copy Tags")
                            }
                        }
                    }
                }
            }
        }
    }
}
