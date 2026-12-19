package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.engine.SmartPromptDirector
import com.example.model.AspectRatioOption
import com.example.model.GeneratedImageAsset
import com.example.model.GeneratedScript
import com.example.model.ImageGenStyle
import com.example.model.MotionPreset
import com.example.model.resolveSceneDrawable
import com.example.ui.components.ChipSelectorRow
import com.example.ui.components.FirebaseRequiredNoticeBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioModuleTopBar
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.StudioVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.GeneratorUiState

@Composable
fun ImageToVideoScreen(
    pickedImageUri: String?,
    pickedImageInfo: String?,
    pickedImageError: String?,
    onPhotoPicked: (Uri) -> Unit,
    onCreateClip: (MotionPreset, Int, AspectRatioOption, String) -> Unit,
    onOpenEditor: () -> Unit,
    onBack: () -> Unit
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let(onPhotoPicked) }
    )

    var motion by remember { mutableStateOf(MotionPreset.ZOOM_IN) }
    var aspectRatio by remember { mutableStateOf(AspectRatioOption.PORTRAIT_9_16) }
    var durationSec by rememberSaveable { mutableIntStateOf(15) }
    var narration by rememberSaveable { mutableStateOf("Hidupkan foto Anda dengan efek kamera 3D sinematik.") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioVoid)
    ) {
        StudioModuleTopBar(
            title = "AI Image to Video",
            subtitle = "Ubah foto perangkat menjadi klip bergerak",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "1. Pilih Foto (Android Photo Picker)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Mendukung JPG, PNG, WebP hingga 20 MB tanpa izin penyimpanan penuh.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("pick_photo_button")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (pickedImageUri == null) "Pilih Foto dari Galeri" else "Ganti Foto")
                    }

                    if (pickedImageError != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = pickedImageError,
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonError
                        )
                    }

                    if (pickedImageUri != null) {
                        Spacer(Modifier.height(12.dp))
                        AsyncImage(
                            model = pickedImageUri,
                            contentDescription = "Foto terpilih",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                        if (pickedImageInfo != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = pickedImageInfo,
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSuccess
                            )
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    ChipSelectorRow(
                        title = "Gerakan Kamera AI",
                        items = MotionPreset.entries,
                        selected = motion,
                        labelProvider = { it.label },
                        onSelect = { motion = it }
                    )
                    Spacer(Modifier.height(12.dp))
                    ChipSelectorRow(
                        title = "Rasio Video",
                        items = AspectRatioOption.entries,
                        selected = aspectRatio,
                        labelProvider = { it.label },
                        onSelect = { aspectRatio = it }
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Durasi Klip: ${durationSec} detik",
                        style = MaterialTheme.typography.titleSmall,
                        color = NeonCyan
                    )
                    Slider(
                        value = durationSec.toFloat(),
                        onValueChange = { durationSec = it.toInt() },
                        valueRange = 8f..60f,
                        colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = narration,
                        onValueChange = { narration = it },
                        label = { Text("Teks Subtitle / Narasi Klip") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                NeonGradientButton(
                    text = "Proses Image to Video & Buka Editor",
                    icon = Icons.Default.MovieCreation,
                    onClick = {
                        onCreateClip(motion, durationSec, aspectRatio, narration)
                        if (pickedImageUri != null) {
                            onOpenEditor()
                        }
                    },
                    testTag = "create_image_to_video_button"
                )
            }
        }
    }
}

@Composable
fun ImageGeneratorScreen(
    uiState: GeneratorUiState,
    generatedImage: GeneratedImageAsset?,
    onGenerateImage: (String, ImageGenStyle, AspectRatioOption) -> Unit,
    onSaveToGallery: (GeneratedImageAsset) -> Unit,
    onBack: () -> Unit
) {
    var prompt by rememberSaveable { mutableStateOf("Karakter ksatria cyber 3D dengan zirah bercahaya cyan di atas gedung pencakar langit") }
    var style by remember { mutableStateOf(ImageGenStyle.CHARACTER_3D) }
    var aspect by remember { mutableStateOf(AspectRatioOption.LANDSCAPE_16_9) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioVoid)
    ) {
        StudioModuleTopBar(
            title = "AI Image Generator",
            subtitle = "Karakter 3D, Realistis 4K, Kartun & Thumbnail",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { FirebaseRequiredNoticeBanner() }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        label = { Text("Prompt Gambar AI") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("image_prompt_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            prompt = SmartPromptDirector.enhanceImagePrompt(prompt, style)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("enhance_image_prompt_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoFixHigh,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Perkaya Prompt AI", color = NeonCyan)
                    }
                    Spacer(Modifier.height(12.dp))
                    ChipSelectorRow(
                        title = "Gaya Visual",
                        items = ImageGenStyle.entries,
                        selected = style,
                        labelProvider = { it.label },
                        onSelect = { style = it }
                    )
                    Spacer(Modifier.height(12.dp))
                    ChipSelectorRow(
                        title = "Rasio Gambar",
                        items = AspectRatioOption.entries,
                        selected = aspect,
                        labelProvider = { it.label },
                        onSelect = { aspect = it }
                    )
                }
            }

            item {
                NeonGradientButton(
                    text = "Generate Gambar AI",
                    icon = Icons.Default.AutoAwesome,
                    enabled = uiState !is GeneratorUiState.Loading,
                    onClick = { onGenerateImage(prompt, style, aspect) },
                    testTag = "generate_image_button"
                )
            }

            when (uiState) {
                is GeneratorUiState.Loading -> {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(uiState.message, color = NeonCyan, style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = NeonCyan)
                        }
                    }
                }
                is GeneratorUiState.Error -> {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = CrimsonError) {
                            Text(uiState.message, color = CrimsonError)
                        }
                    }
                }
                is GeneratorUiState.Success -> {
                    if (generatedImage != null) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = NeonPurple.copy(alpha = 0.5f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(generatedImage.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    StudioBadge(text = "DEMO", color = NeonPurple)
                                }
                                Spacer(Modifier.height(10.dp))
                                if (!generatedImage.savedFilePath.isNullOrBlank()) {
                                    AsyncImage(
                                        model = generatedImage.savedFilePath,
                                        contentDescription = generatedImage.title,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(generatedImage.aspectRatio.ratioFloat)
                                            .clip(RoundedCornerShape(14.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = resolveSceneDrawable(generatedImage.drawableKey)),
                                        contentDescription = generatedImage.title,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(200.dp)
                                            .clip(RoundedCornerShape(14.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = { onSaveToGallery(generatedImage) },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = StudioVoid),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("save_image_to_gallery_button")
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Simpan ke Galeri")
                                }
                            }
                        }
                    }
                }
                GeneratorUiState.Idle -> Unit
            }
        }
    }
}

@Composable
fun ScriptWriterScreen(
    uiState: GeneratorUiState,
    generatedScript: GeneratedScript?,
    onGenerateScript: (topic: String, platform: String, tone: String, language: String, durationSec: Int) -> Unit,
    onApplyToEditor: (GeneratedScript) -> Unit,
    onOpenEditor: () -> Unit,
    onBack: () -> Unit
) {
    var topic by rememberSaveable { mutableStateOf("Masa depan kreativitas dengan AI Video Studio V3") }
    var platform by rememberSaveable { mutableStateOf("YouTube Shorts / TikTok") }
    var tone by rememberSaveable { mutableStateOf("Sinematik & Menginspirasi") }
    var language by rememberSaveable { mutableStateOf("Bahasa Indonesia") }
    var durationSec by rememberSaveable { mutableIntStateOf(45) }

    val platforms = listOf("YouTube Shorts / TikTok", "YouTube Long", "Dokumenter", "Promosi Produk")
    val tones = listOf("Sinematik & Menginspirasi", "Energik & Viral", "Profesional", "Santai")
    val languages = listOf("Bahasa Indonesia", "English")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioVoid)
    ) {
        StudioModuleTopBar(
            title = "AI Script Writer",
            subtitle = "Buat naskah hook, isi & CTA otomatis",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { FirebaseRequiredNoticeBanner() }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Topik atau Ide Video") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("script_topic_input")
                    )
                    Spacer(Modifier.height(12.dp))
                    ChipSelectorRow("Platform Target", platforms, platform, { it }) { platform = it }
                    Spacer(Modifier.height(12.dp))
                    ChipSelectorRow("Gaya Bahasa", tones, tone, { it }) { tone = it }
                    Spacer(Modifier.height(12.dp))
                    ChipSelectorRow("Bahasa Naskah", languages, language, { it }) { language = it }
                    Spacer(Modifier.height(12.dp))
                    Text("Target Durasi: ${durationSec} detik", style = MaterialTheme.typography.titleSmall, color = NeonCyan)
                    Slider(
                        value = durationSec.toFloat(),
                        onValueChange = { durationSec = it.toInt() },
                        valueRange = 15f..180f,
                        colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                    )
                }
            }

            item {
                NeonGradientButton(
                    text = "Tulis Naskah AI",
                    icon = Icons.Default.Description,
                    enabled = uiState !is GeneratorUiState.Loading,
                    onClick = { onGenerateScript(topic, platform, tone, language, durationSec) },
                    testTag = "generate_script_button"
                )
            }

            when (uiState) {
                is GeneratorUiState.Loading -> {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(uiState.message, color = NeonCyan)
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = NeonCyan)
                        }
                    }
                }
                is GeneratorUiState.Error -> {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = CrimsonError) {
                            Text(uiState.message, color = CrimsonError)
                        }
                    }
                }
                is GeneratorUiState.Success -> {
                    if (generatedScript != null) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = EmeraldSuccess.copy(alpha = 0.5f)) {
                                Text(generatedScript.title, style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                                Spacer(Modifier.height(8.dp))
                                Text("HOOK:", style = MaterialTheme.typography.labelMedium, color = NeonPurple)
                                Text(generatedScript.hook, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Spacer(Modifier.height(8.dp))
                                Text("ISI NASKAH:", style = MaterialTheme.typography.labelMedium, color = NeonPurple)
                                Text(generatedScript.body, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Spacer(Modifier.height(8.dp))
                                Text("CALL TO ACTION:", style = MaterialTheme.typography.labelMedium, color = NeonPurple)
                                Text(generatedScript.callToAction, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Spacer(Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        onApplyToEditor(generatedScript)
                                        onOpenEditor()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = StudioVoid),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("apply_script_to_editor_button")
                                ) {
                                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Terapkan ke Video Editor")
                                }
                            }
                        }
                    }
                }
                GeneratorUiState.Idle -> Unit
            }
        }
    }
}
