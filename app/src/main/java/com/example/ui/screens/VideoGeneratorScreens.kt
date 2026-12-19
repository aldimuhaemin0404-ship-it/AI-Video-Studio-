package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TipsAndUpdates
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.engine.SmartPromptDirector
import com.example.model.AspectRatioOption
import com.example.model.CharacterConsistencyProfile
import com.example.model.StoryPipelineResult
import com.example.model.StoryScene
import com.example.model.StudioSettings
import com.example.model.VideoFps
import com.example.model.VideoResolution
import com.example.model.VideoStylePreset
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

enum class VideoStudioMode(val title: String, val subtitle: String, val defaultStyle: VideoStylePreset) {
    TEXT_TO_VIDEO("AI Text to Video", "Teks menjadi rangkaian video otomatis", VideoStylePreset.CINEMATIC),
    ANIMATION_3D("AI Animation 3D", "Animasi 3D dengan karakter konsisten", VideoStylePreset.ANIMATION_3D),
    CINEMATIC_STORY("AI Cinematic & Story", "Cerita ke Video (Pipeline 7 Tahap)", VideoStylePreset.CINEMATIC)
}

@Composable
fun VideoGeneratorScreen(
    mode: VideoStudioMode,
    defaultSettings: StudioSettings,
    uiState: GeneratorUiState,
    generatedScenes: List<StoryScene>,
    storyResult: StoryPipelineResult?,
    onGenerateTextVideo: (
        prompt: String,
        style: VideoStylePreset,
        aspect: AspectRatioOption,
        res: VideoResolution,
        durationSec: Int,
        fps: VideoFps,
        character: CharacterConsistencyProfile?
    ) -> Unit,
    onGenerateStoryPipeline: (
        story: String,
        character: CharacterConsistencyProfile,
        style: VideoStylePreset,
        aspect: AspectRatioOption,
        res: VideoResolution,
        durationSec: Int
    ) -> Unit,
    onOpenInEditor: () -> Unit,
    onSaveProject: () -> Unit,
    onBack: () -> Unit
) {
    var prompt by rememberSaveable(mode) {
        mutableStateOf(
            when (mode) {
                VideoStudioMode.TEXT_TO_VIDEO -> "Kota cyberpunk futuristik di malam hujan dengan kendaraan terbang neon"
                VideoStudioMode.ANIMATION_3D -> "Petualang muda menjelajahi tebing kristal bercahaya di bawah dua bulan"
                VideoStudioMode.CINEMATIC_STORY -> "Seorang penjelajah menemukan portal cahaya di puncak gunung berkabut. Ia melangkah masuk ke kota masa depan yang damai. Perjalanan berakhir dengan harapan baru bagi umat manusia."
            }
        )
    }
    var style by remember { mutableStateOf(mode.defaultStyle) }
    var aspectRatio by remember { mutableStateOf(defaultSettings.defaultAspectRatio) }
    var resolution by remember { mutableStateOf(defaultSettings.defaultResolution) }
    var fps by remember { mutableStateOf(defaultSettings.defaultFps) }
    var durationSec by rememberSaveable { mutableIntStateOf(defaultSettings.defaultDurationSec) }

    val clipboardManager = LocalClipboardManager.current
    var structuredPromptText by rememberSaveable(mode) { mutableStateOf("") }
    var quickStoryboardText by rememberSaveable(mode) { mutableStateOf("") }
    var copiedNotice by remember { mutableStateOf(false) }

    // Character consistency lock fields (critical for Story-to-Video & Animation 3D)
    var charName by rememberSaveable { mutableStateOf("Aria") }
    var charFace by rememberSaveable { mutableStateOf("Mata biru neon, ekspresi fokus") }
    var charOutfit by rememberSaveable { mutableStateOf("Jaket sci-fi perak dengan aksen cyan") }
    var charPalette by rememberSaveable { mutableStateOf("Hitam obsidian, biru neon, ungu") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioVoid)
    ) {
        StudioModuleTopBar(
            title = mode.title,
            subtitle = mode.subtitle,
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
                    Text(
                        text = if (mode == VideoStudioMode.CINEMATIC_STORY) "1. Alur Cerita Anda" else "Prompt Video AI",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_prompt_input"),
                        minLines = 3,
                        maxLines = 6,
                        label = {
                            Text(
                                if (mode == VideoStudioMode.CINEMATIC_STORY) {
                                    "Tulis cerita (akan dipecah menjadi adegan otomatis)"
                                } else {
                                    "Jelaskan adegan, gaya visual, dan suasana"
                                }
                            )
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            prompt = SmartPromptDirector.enhanceVideoPrompt(prompt, style, aspectRatio)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("enhance_prompt_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoFixHigh,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Perkaya Prompt AI (Sinematik)", color = NeonCyan)
                    }
                }
            }

            item {
                val recommendation = remember(prompt) { SmartPromptDirector.analyzePrompt(prompt) }
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = NeonCyan.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.TipsAndUpdates,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Smart Director",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                        }
                        StudioBadge(text = recommendation.detectedTheme, color = NeonPurple)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = recommendation.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Saran: ${recommendation.suggestedStyle.label} • ${recommendation.suggestedAspectRatio.ratioText} • ${recommendation.suggestedFps.label} • ${recommendation.suggestedDurationSec}d",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            style = recommendation.suggestedStyle
                            aspectRatio = recommendation.suggestedAspectRatio
                            fps = recommendation.suggestedFps
                            durationSec = recommendation.suggestedDurationSec
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan.copy(alpha = 0.2f),
                            contentColor = NeonCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("apply_smart_director_button")
                    ) {
                        Text("Terapkan Rekomendasi Otomatis")
                    }
                }
            }

            if (mode == VideoStudioMode.ANIMATION_3D || mode == VideoStudioMode.CINEMATIC_STORY) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = NeonPurple.copy(alpha = 0.5f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Kunci Konsistensi Karakter",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            StudioBadge(text = "KONSISTEN", color = NeonPurple)
                        }
                        Text(
                            text = "Menjaga wajah, pakaian, dan warna tetap sama di setiap adegan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = charName,
                            onValueChange = { charName = it },
                            label = { Text("Nama Karakter") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = charFace,
                            onValueChange = { charFace = it },
                            label = { Text("Detail Wajah & Ekspresi") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = charOutfit,
                            onValueChange = { charOutfit = it },
                            label = { Text("Pakaian & Aksesoris") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = charPalette,
                            onValueChange = { charPalette = it },
                            label = { Text("Palet Warna Utama") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    ChipSelectorRow(
                        title = "Gaya & Kategori Video",
                        items = VideoStylePreset.entries,
                        selected = style,
                        labelProvider = { it.label },
                        onSelect = { style = it }
                    )
                    Spacer(Modifier.height(14.dp))
                    ChipSelectorRow(
                        title = "Format Rasio",
                        items = AspectRatioOption.entries,
                        selected = aspectRatio,
                        labelProvider = { it.label },
                        onSelect = { aspectRatio = it }
                    )
                    Spacer(Modifier.height(14.dp))
                    ChipSelectorRow(
                        title = "Resolusi & FPS",
                        items = VideoResolution.entries,
                        selected = resolution,
                        labelProvider = { it.label },
                        onSelect = { resolution = it }
                    )
                    Spacer(Modifier.height(10.dp))
                    ChipSelectorRow(
                        title = "Frame Rate",
                        items = VideoFps.entries,
                        selected = fps,
                        labelProvider = { it.label },
                        onSelect = { fps = it }
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Durasi Target: ${formatDuration(durationSec)} (15 detik – 5 menit)",
                        style = MaterialTheme.typography.titleSmall,
                        color = NeonCyan
                    )
                    Slider(
                        value = durationSec.toFloat(),
                        onValueChange = { durationSec = it.toInt() },
                        valueRange = 15f..300f,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonCyan,
                            activeTrackColor = NeonCyan
                        )
                    )
                }
            }

            item {
                val isLoading = uiState is GeneratorUiState.Loading
                NeonGradientButton(
                    text = if (mode == VideoStudioMode.CINEMATIC_STORY) {
                        "Jalankan Pipeline Story-to-Video (7 Tahap)"
                    } else {
                        "Generate Storyboard & Video"
                    },
                    icon = Icons.Default.AutoAwesome,
                    enabled = !isLoading,
                    onClick = {
                        val charProfile = CharacterConsistencyProfile(charName, charFace, charOutfit, charPalette)
                        if (mode == VideoStudioMode.CINEMATIC_STORY) {
                            onGenerateStoryPipeline(prompt, charProfile, style, aspectRatio, resolution, durationSec)
                        } else {
                            onGenerateTextVideo(
                                prompt,
                                style,
                                aspectRatio,
                                resolution,
                                durationSec,
                                fps,
                                if (mode == VideoStudioMode.ANIMATION_3D) charProfile else null
                            )
                        }
                    },
                    testTag = "generate_video_button"
                )
            }

            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = NeonPurple.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Generator Prompt Video V4",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        StudioBadge(text = "NEGATIVE PROMPT", color = NeonPurple)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Susun prompt terstruktur (Ide, Gaya, Rasio, Durasi, Arahan, Audio & Negative Prompt) siap salin ke mesin AI pilihan Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val charProfile = if (mode == VideoStudioMode.ANIMATION_3D || mode == VideoStudioMode.CINEMATIC_STORY) {
                                    CharacterConsistencyProfile(charName, charFace, charOutfit, charPalette)
                                } else null
                                structuredPromptText = SmartPromptDirector.buildStructuredV4Prompt(
                                    idea = prompt,
                                    style = style,
                                    aspect = aspectRatio,
                                    durationSec = durationSec,
                                    character = charProfile
                                )
                                copiedNotice = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = TextPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("build_v4_prompt_button")
                        ) {
                            Text("Buat Prompt V4")
                        }
                        if (mode == VideoStudioMode.CINEMATIC_STORY) {
                            OutlinedButton(
                                onClick = {
                                    quickStoryboardText = SmartPromptDirector.buildQuickStoryboardText(prompt)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("build_quick_storyboard_button")
                            ) {
                                Text("Storyboard Teks", color = NeonCyan)
                            }
                        }
                    }

                    if (structuredPromptText.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = structuredPromptText,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(structuredPromptText))
                                copiedNotice = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (copiedNotice) EmeraldSuccess else NeonCyan,
                                contentColor = StudioVoid
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("copy_v4_prompt_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (copiedNotice) "Prompt Berhasil Disalin!" else "Salin Prompt")
                        }
                    }

                    if (quickStoryboardText.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Storyboard Teks Instan:",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonCyan
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = quickStoryboardText,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(quickStoryboardText))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("copy_storyboard_text_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Salin Storyboard", color = NeonCyan)
                        }
                    }
                }
            }

            when (uiState) {
                is GeneratorUiState.Loading -> {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = uiState.message,
                                style = MaterialTheme.typography.titleSmall,
                                color = NeonCyan
                            )
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { uiState.progress.coerceIn(0.05f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                color = NeonCyan
                            )
                        }
                    }
                }
                is GeneratorUiState.Error -> {
                    item {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = CrimsonError
                        ) {
                            Text(
                                text = uiState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CrimsonError
                            )
                        }
                    }
                }
                is GeneratorUiState.Success -> {
                    item {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = EmeraldSuccess.copy(alpha = 0.6f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Storyboard Siap (${generatedScenes.size} Adegan)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = EmeraldSuccess
                                )
                                StudioBadge(text = "DEMO", color = NeonCyan)
                            }
                            if (storyResult != null && storyResult.consistencySummary.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Kunci Karakter: ${storyResult.consistencySummary}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NeonPurple
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onOpenInEditor,
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = StudioVoid),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("open_generated_in_editor_button")
                                ) {
                                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Buka di Editor")
                                }
                                OutlinedButton(
                                    onClick = onSaveProject,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("save_generated_project_button")
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Simpan Proyek")
                                }
                            }
                        }
                    }

                    items(generatedScenes, key = { it.id }) { scene ->
                        SceneBreakdownCard(scene = scene)
                    }
                }
                GeneratorUiState.Idle -> Unit
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SceneBreakdownCard(scene: StoryScene) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = resolveSceneDrawable(scene.drawableKey)),
                contentDescription = scene.title,
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Adegan ${scene.sceneNumber}: ${scene.title}",
                        style = MaterialTheme.typography.titleSmall,
                        color = NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${scene.durationSec}d",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonPurple
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Narasi: ${scene.narrationText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Prompt Visual: ${scene.visualPrompt}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

fun formatDuration(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return if (m > 0) "${m}m ${s}d" else "${s} detik"
}
