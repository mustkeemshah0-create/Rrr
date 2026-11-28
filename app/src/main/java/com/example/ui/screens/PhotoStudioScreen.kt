package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.data.model.LutPreset
import com.example.engine.PhotoEditEngine
import com.example.engine.PhotoEditState
import com.example.ui.components.GradientStudioButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioGlassCard
import com.example.ui.components.StudioSliderRow
import com.example.ui.theme.CineCyan
import com.example.ui.theme.MintSignal
import com.example.ui.theme.NeonGold
import com.example.ui.theme.SolarCoral
import com.example.ui.theme.StudioViolet
import com.example.viewmodel.StudioViewModel
import kotlinx.coroutines.launch

@Composable
fun PhotoStudioScreen(
    viewModel: StudioViewModel,
    onOpenVideoStudio: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember {
        mutableStateOf(PhotoEditEngine.loadDrawableBitmap(context, R.drawable.img_template_cinema_1795841055536, 960))
    }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var editState by remember { mutableStateOf(PhotoEditState()) }

    val singlePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = PhotoEditEngine.loadBitmapFromUri(context, uri, 1280)
                if (bmp != null) {
                    sourceBitmap = bmp
                    viewModel.showMessage("Loaded photo into Photo Studio")
                }
            }
        }
    }

    val collagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val bitmaps = uris.mapNotNull { PhotoEditEngine.loadBitmapFromUri(context, it, 720) }
                if (bitmaps.isNotEmpty()) {
                    sourceBitmap = PhotoEditEngine.renderCollage(bitmaps)
                    editState = PhotoEditState()
                    viewModel.showMessage("Created ${bitmaps.size}-photo collage!")
                }
            }
        }
    }

    LaunchedEffect(sourceBitmap, editState) {
        previewBitmap = PhotoEditEngine.renderEditedBitmap(context, sourceBitmap, editState)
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
                    Text("Photo Editing Studio", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Crop • LUTs • Blur • BG Cutout • Collage • Photo-to-Video",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(text = "BITMAP ENGINE", color = MintSignal)
            }
        }

        // Live Rendered Photo Preview
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF0A0D14)),
                contentAlignment = Alignment.Center
            ) {
                val bmp = previewBitmap ?: sourceBitmap
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Edited photo preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Import Photo & Collage Maker Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        singlePhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f).testTag("photo_pick_button")
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = "Pick Photo")
                    Spacer(Modifier.width(6.dp))
                    Text("Import Photo")
                }
                OutlinedButton(
                    onClick = {
                        collagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f).testTag("photo_collage_button")
                ) {
                    Icon(Icons.Filled.GridView, contentDescription = "Collage")
                    Spacer(Modifier.width(6.dp))
                    Text("Collage (2-4)")
                }
            }
        }

        // Crop, Rotate, Flip & Background Removal
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Crop, Transform & Cutout", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = editState.cropRatio == null,
                            onClick = { editState = editState.copy(cropRatio = null) },
                            label = { Text("Free") }
                        )
                        AspectRatioPreset.entries.forEach { ratio ->
                            FilterChip(
                                selected = editState.cropRatio == ratio,
                                onClick = { editState = editState.copy(cropRatio = ratio) },
                                label = { Text(ratio.label) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { editState = editState.copy(rotationDegrees = (editState.rotationDegrees + 90) % 360) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.RotateRight, contentDescription = "Rotate")
                            Spacer(Modifier.width(4.dp))
                            Text("Rotate ${editState.rotationDegrees}°")
                        }
                        OutlinedButton(
                            onClick = { editState = editState.copy(flipHorizontal = !editState.flipHorizontal) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Flip, contentDescription = "Flip")
                            Spacer(Modifier.width(4.dp))
                            Text("Flip H")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Background Removal & Replace", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Replaces border backdrop with studio color",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = editState.removeBackground,
                            onCheckedChange = { editState = editState.copy(removeBackground = it) }
                        )
                    }
                    if (editState.removeBackground) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "Obsidian" to AndroidColor.rgb(11, 13, 22),
                                "Studio Blue" to AndroidColor.rgb(12, 42, 76),
                                "Coral Glow" to AndroidColor.rgb(156, 26, 56),
                                "Green Screen" to AndroidColor.rgb(0, 177, 64)
                            ).forEach { (label, hex) ->
                                FilterChip(
                                    selected = editState.bgReplacementHex == hex,
                                    onClick = { editState = editState.copy(bgReplacementHex = hex) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // LUT Filters & Color Correction + Blur
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Filters, Color & Blur", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(LutPreset.entries) { lut ->
                            FilterChip(
                                selected = editState.lut == lut,
                                onClick = { editState = editState.copy(lut = lut) },
                                label = { Text(lut.label) }
                            )
                        }
                    }
                    StudioSliderRow("Brightness", String.format("%+.2f", editState.brightness), editState.brightness, -0.4f..0.4f,
                        { editState = editState.copy(brightness = it) })
                    StudioSliderRow("Contrast", String.format("%.2f", editState.contrast), editState.contrast, 0.5f..2.0f,
                        { editState = editState.copy(contrast = it) }, NeonGold)
                    StudioSliderRow("Saturation", String.format("%.2f", editState.saturation), editState.saturation, 0f..2.0f,
                        { editState = editState.copy(saturation = it) }, SolarCoral)
                    StudioSliderRow("Temperature", String.format("%+.2f", editState.temperature), editState.temperature, -0.4f..0.4f,
                        { editState = editState.copy(temperature = it) }, CineCyan)
                    StudioSliderRow("Vignette", "${(editState.vignette * 100).toInt()}%", editState.vignette, 0f..1f,
                        { editState = editState.copy(vignette = it) }, StudioViolet)
                    StudioSliderRow("Gaussian Soft Blur", "${editState.blurRadius}px", editState.blurRadius.toFloat(), 0f..12f,
                        { editState = editState.copy(blurRadius = it.toInt()) }, MintSignal)
                }
            }
        }

        // Text & Stickers on Photo
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Text & Stickers", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = editState.overlayText,
                        onValueChange = { editState = editState.copy(overlayText = it) },
                        label = { Text("Caption Text (English or हिन्दी)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("" to "No Sticker", "🔥" to "🔥", "✨" to "✨", "🎬" to "🎬", "🇮🇳" to "🇮🇳").forEach { (st, lbl) ->
                            FilterChip(
                                selected = editState.stickerText == st,
                                onClick = { editState = editState.copy(stickerText = st) },
                                label = { Text(lbl) }
                            )
                        }
                    }
                }
            }
        }

        // Save to Gallery & Photo-to-Video Action
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val out = previewBitmap ?: sourceBitmap
                        PhotoEditEngine.saveBitmapToGallery(context, out, "ProCut_Photo_${System.currentTimeMillis()}")
                        viewModel.showMessage("Saved high-res PNG to Pictures/ProCutStudio")
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("photo_save_gallery_button")
                ) {
                    Icon(Icons.Filled.SaveAlt, contentDescription = "Save to Gallery")
                    Spacer(Modifier.width(6.dp))
                    Text("Save PNG")
                }
                GradientStudioButton(
                    text = "Photo to Video",
                    icon = Icons.Filled.MovieCreation,
                    onClick = {
                        val out = previewBitmap ?: sourceBitmap
                        val file = PhotoEditEngine.saveBitmapToAppStorage(context, out, "photo_clip")
                        viewModel.addPhotoFileAsVideoClip(file, "Edited Photo")
                        onOpenVideoStudio()
                    },
                    testTagName = "photo_to_video_button",
                    modifier = Modifier.weight(1.2f)
                )
            }
        }
    }
}
