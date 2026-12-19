package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.engine.BackgroundMusicEngine
import com.example.engine.SmartPromptDirector
import com.example.engine.SrtExporter
import com.example.engine.VoiceSynthEngine
import com.example.model.AspectRatioOption
import com.example.model.MotionPreset
import com.example.model.MusicTrack
import com.example.model.TransitionType
import com.example.model.VideoFps
import com.example.model.VideoResolution
import com.example.model.resolveSceneDrawable
import com.example.ui.components.AnimatedVideoPreviewStage
import com.example.ui.components.ChipSelectorRow
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioModuleTopBar
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.EditorWorkspaceState
import com.example.viewmodel.ExportState
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun VideoEditorScreen(
    state: EditorWorkspaceState,
    exportState: ExportState,
    voiceEngine: VoiceSynthEngine,
    musicEngine: BackgroundMusicEngine,
    onSelectScene: (Int) -> Unit,
    onUpdateTrim: (Int, Float, Float) -> Unit,
    onSplitScene: () -> Unit,
    onAddClip: () -> Unit,
    onRemoveScene: () -> Unit,
    onMoveScene: (Int) -> Unit,
    onDuplicateScene: () -> Unit,
    onUpdateSceneDetails: (String, String, Int, MotionPreset) -> Unit,
    onUpdateTransition: (Int, TransitionType) -> Unit,
    onUpdateTitle: (String) -> Unit,
    onUpdateOverlay: (String) -> Unit,
    onToggleSubtitles: (Boolean) -> Unit,
    onUpdateMusic: (MusicTrack) -> Unit,
    onUpdateVolumes: (Float, Float) -> Unit,
    onUpdateFormat: (VideoResolution?, AspectRatioOption?, VideoFps?) -> Unit,
    onAutoOptimize: () -> Unit,
    onSaveProject: () -> Unit,
    onExportMp4: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isPlaying by remember { mutableStateOf(false) }
    var isPreviewingMusic by remember { mutableStateOf(false) }
    var showSafeZone by remember { mutableStateOf(false) }
    var showEditSceneDialog by remember { mutableStateOf(false) }
    var showReadinessDetails by remember { mutableStateOf(false) }
    var currentPlayheadSec by remember { mutableFloatStateOf(0f) }
    var localVideoUri by remember { mutableStateOf<Uri?>(null) }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                isPlaying = false
                voiceEngine.stop()
                musicEngine.stop()
                localVideoUri = uri
            }
        }
    )

    val totalDuration = state.totalDurationSec.toFloat().coerceAtLeast(1f)

    // Ensure audio engines stop cleanly if leaving editor screen
    DisposableEffect(Unit) {
        onDispose {
            voiceEngine.stop()
            musicEngine.stop()
        }
    }

    val readiness = remember(
        state.scenes,
        state.subtitles,
        state.autoSubtitlesEnabled,
        state.musicTrack,
        state.textOverlay,
        state.voiceVolume,
        state.totalDurationSec
    ) {
        SmartPromptDirector.evaluateProjectReadiness(
            scenes = state.scenes,
            subtitles = state.subtitles,
            autoSubtitlesEnabled = state.autoSubtitlesEnabled,
            musicTrack = state.musicTrack,
            textOverlay = state.textOverlay,
            voiceVolume = state.voiceVolume,
            totalDurationSec = state.totalDurationSec
        )
    }

    // Compute which scene corresponds to playhead
    val activeSceneIndex = remember(currentPlayheadSec, state.scenes) {
        var acc = 0f
        var found = 0
        state.scenes.forEachIndexed { idx, scene ->
            val dur = (scene.durationSec * (scene.trimEndFraction - scene.trimStartFraction)).coerceAtLeast(1f)
            if (currentPlayheadSec >= acc && currentPlayheadSec < acc + dur) {
                found = idx
            }
            acc += dur
        }
        found.coerceIn(0, (state.scenes.size - 1).coerceAtLeast(0))
    }

    // Real-time timeline playback loop + live synthesized background music
    LaunchedEffect(isPlaying, totalDuration, state.musicTrack) {
        if (isPlaying) {
            isPreviewingMusic = false
            musicEngine.start(scope, state.musicTrack, state.musicVolume)
            while (isPlaying) {
                delay(100)
                currentPlayheadSec += 0.1f
                if (currentPlayheadSec >= totalDuration) {
                    currentPlayheadSec = 0f
                    isPlaying = false
                }
            }
        } else if (!isPreviewingMusic) {
            musicEngine.stop()
        }
    }

    // Speak each scene narration as the playhead enters it
    LaunchedEffect(isPlaying, activeSceneIndex) {
        if (isPlaying) {
            val narration = state.scenes.getOrNull(activeSceneIndex)?.narrationText.orEmpty()
            if (narration.isNotBlank() && state.voiceVolume > 0.05f) {
                voiceEngine.speak(
                    text = narration,
                    languageTag = state.voicePreset.langTag,
                    pitch = state.voicePreset.pitch,
                    rate = state.voicePreset.defaultRate
                )
            }
        }
    }

    val previewScene = if (isPlaying) {
        state.scenes.getOrNull(activeSceneIndex)
    } else {
        state.scenes.getOrNull(state.selectedSceneIndex)
    }

    val activeSubtitle = if (state.autoSubtitlesEnabled) {
        state.subtitles.firstOrNull { currentPlayheadSec >= it.startSec && currentPlayheadSec <= it.endSec }?.text
            ?: previewScene?.narrationText
    } else null

    val selectedScene = state.scenes.getOrNull(state.selectedSceneIndex)

    if (showEditSceneDialog && selectedScene != null) {
        EditSceneDialog(
            scene = selectedScene,
            onDismiss = { showEditSceneDialog = false },
            onSave = { title, narration, dur, motion ->
                onUpdateSceneDetails(title, narration, dur, motion)
                showEditSceneDialog = false
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioVoid)
    ) {
        StudioModuleTopBar(
            title = "AI Video Editor",
            subtitle = "${state.resolution.label} • ${state.aspectRatio.ratioText} • ${state.fps.fps} FPS",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = { showSafeZone = !showSafeZone },
                    modifier = Modifier.testTag("toggle_safe_zone_button")
                ) {
                    Icon(
                        Icons.Default.GridOn,
                        contentDescription = "Panduan Safe Zone",
                        tint = if (showSafeZone) NeonCyan else TextSecondary
                    )
                }
                IconButton(
                    onClick = onSaveProject,
                    modifier = Modifier.testTag("editor_save_icon_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = "Simpan Proyek", tint = NeonCyan)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Live Video Preview Stage
            item {
                AnimatedVideoPreviewStage(
                    scene = previewScene,
                    aspectRatio = state.aspectRatio,
                    isPlaying = isPlaying,
                    overlayText = state.textOverlay,
                    subtitleText = activeSubtitle,
                    timecodeText = "${formatTimecode(currentPlayheadSec)} / ${formatTimecode(totalDuration)}",
                    showSafeZone = showSafeZone,
                    onTogglePlay = {
                        val next = !isPlaying
                        isPlaying = next
                        if (!next) {
                            voiceEngine.stop()
                            musicEngine.stop()
                        }
                    }
                )
            }

            // 2. Smart Project Readiness Score Card
            item {
                val scoreColor = when {
                    readiness.score >= 85 -> EmeraldSuccess
                    readiness.score >= 60 -> NeonCyan
                    else -> AmberWarning
                }
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("project_readiness_card"),
                    borderColor = scoreColor.copy(alpha = 0.5f),
                    onClick = { showReadinessDetails = !showReadinessDetails }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Skor Kualitas: ${readiness.score}/100 • ${readiness.gradeLabel}",
                                style = MaterialTheme.typography.titleSmall,
                                color = scoreColor
                            )
                            Text(
                                text = "Ketuk untuk detail cek kualitas proyek",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        if (readiness.score < 100) {
                            Button(
                                onClick = onAutoOptimize,
                                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = TextPrimary),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("auto_optimize_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Optimalkan")
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { readiness.score / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        color = scoreColor
                    )
                    AnimatedVisibility(visible = showReadinessDetails) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            readiness.checks.forEach { check ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = if (check.passed) EmeraldSuccess else TextSecondary.copy(alpha = 0.4f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (check.passed) check.label else "${check.label} — ${check.hint}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (check.passed) TextPrimary else AmberWarning
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Scrubber + Timeline Controls
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Timeline Video (${state.scenes.size} Klip)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        StudioBadge(text = "${state.totalDurationSec}d Total", color = NeonCyan)
                    }

                    Slider(
                        value = currentPlayheadSec.coerceIn(0f, totalDuration),
                        onValueChange = {
                            isPlaying = false
                            voiceEngine.stop()
                            musicEngine.stop()
                            currentPlayheadSec = it
                        },
                        valueRange = 0f..totalDuration,
                        colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(state.scenes) { idx, scene ->
                            val isSelected = idx == state.selectedSceneIndex
                            Column(
                                modifier = Modifier
                                    .width(124.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) NeonCyan.copy(alpha = 0.18f) else StudioObsidian)
                                    .border(
                                        BorderStroke(1.5.dp, if (isSelected) NeonCyan else StudioObsidian),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        isPlaying = false
                                        voiceEngine.stop()
                                        onSelectScene(idx)
                                    }
                                    .padding(8.dp)
                                    .testTag("timeline_clip_$idx")
                            ) {
                                if (!scene.localImageUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = scene.localImageUri,
                                        contentDescription = scene.title,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(56.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = resolveSceneDrawable(scene.drawableKey)),
                                        contentDescription = scene.title,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(56.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${idx + 1}. ${scene.title}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) NeonCyan else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${((scene.durationSec * (scene.trimEndFraction - scene.trimStartFraction)).coerceAtLeast(1f)).toInt()}d • ${scene.transition.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    // Reorder + Edit + Duplicate + Delete toolbar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row {
                            IconButton(
                                onClick = { onMoveScene(-1) },
                                enabled = state.selectedSceneIndex > 0,
                                modifier = Modifier.testTag("move_clip_left_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geser Kiri", tint = NeonCyan)
                            }
                            IconButton(
                                onClick = { onMoveScene(1) },
                                enabled = state.selectedSceneIndex < state.scenes.lastIndex,
                                modifier = Modifier.testTag("move_clip_right_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Geser Kanan", tint = NeonCyan)
                            }
                        }
                        Row {
                            IconButton(
                                onClick = { showEditSceneDialog = true },
                                enabled = selectedScene != null,
                                modifier = Modifier.testTag("edit_clip_button")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Adegan", tint = NeonCyan)
                            }
                            IconButton(
                                onClick = onDuplicateScene,
                                enabled = selectedScene != null,
                                modifier = Modifier.testTag("duplicate_clip_button")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Duplikasi Klip", tint = NeonPurple)
                            }
                            IconButton(
                                onClick = onRemoveScene,
                                enabled = state.scenes.size > 1,
                                modifier = Modifier.testTag("delete_clip_button")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus Klip", tint = CrimsonError)
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onAddClip,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("merge_add_clip_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Gabung Klip")
                        }
                        OutlinedButton(
                            onClick = onSplitScene,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("split_clip_button")
                        ) {
                            Icon(Icons.Default.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Potong")
                        }
                    }
                }
            }

            // 4. Selected Clip Trim & Transition
            if (selectedScene != null) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Trim & Transisi: ${selectedScene.title}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            StudioBadge(text = selectedScene.motionPreset.label, color = NeonPurple)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Rentang Klip: ${(selectedScene.trimStartFraction * 100).toInt()}% – ${(selectedScene.trimEndFraction * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                        RangeSlider(
                            value = selectedScene.trimStartFraction..selectedScene.trimEndFraction,
                            onValueChange = { range ->
                                onUpdateTrim(state.selectedSceneIndex, range.start, range.endInclusive)
                            },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                        )
                        Spacer(Modifier.height(8.dp))
                        ChipSelectorRow(
                            title = "Efek Transisi Adegan",
                            items = TransitionType.entries,
                            selected = selectedScene.transition,
                            labelProvider = { it.label },
                            onSelect = { onUpdateTransition(state.selectedSceneIndex, it) }
                        )
                    }
                }
            }

            // 5. Project Title, Text Overlay & Auto-Subtitle + SRT Export
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Judul, Overlay & Subtitle SRT", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.title,
                        onValueChange = onUpdateTitle,
                        label = { Text("Nama Proyek Video") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.textOverlay,
                        onValueChange = onUpdateOverlay,
                        label = { Text("Teks Judul / Watermark di Layar") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_overlay_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tampilkan Subtitle Otomatis", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(
                            checked = state.autoSubtitlesEnabled,
                            onCheckedChange = onToggleSubtitles,
                            modifier = Modifier.testTag("editor_subtitle_switch")
                        )
                    }
                    if (state.subtitles.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                val srtFile = SrtExporter.saveSrtFile(context, state.title, state.subtitles)
                                if (srtFile != null) {
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        srtFile
                                    )
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Bagikan Subtitle SRT"))
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("export_editor_srt_button")
                        ) {
                            Icon(Icons.Default.ClosedCaption, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Ekspor & Bagikan File .SRT (${state.subtitles.size} baris)")
                        }
                    }
                }
            }

            // 6. Audio: Live Background Music Synthesizer & Volume Mixer
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = NeonPurple)
                            Spacer(Modifier.width(8.dp))
                            Text("Musik Latar & Mixer Audio", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        if (state.musicTrack != MusicTrack.NONE) {
                            TextButton(
                                onClick = {
                                    if (isPreviewingMusic) {
                                        isPreviewingMusic = false
                                        musicEngine.stop()
                                    } else {
                                        isPlaying = false
                                        isPreviewingMusic = true
                                        musicEngine.start(scope, state.musicTrack, state.musicVolume)
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(if (isPreviewingMusic) "Stop Musik" else "Tes Musik", color = NeonCyan)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    ChipSelectorRow(
                        title = "Pilih Musik Latar (Audio Sintetis Langsung)",
                        items = MusicTrack.entries,
                        selected = state.musicTrack,
                        labelProvider = { it.label },
                        onSelect = {
                            onUpdateMusic(it)
                            if (isPreviewingMusic) {
                                if (it == MusicTrack.NONE) {
                                    isPreviewingMusic = false
                                    musicEngine.stop()
                                } else {
                                    musicEngine.start(scope, it, state.musicVolume)
                                }
                            }
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Volume Narasi Suara: ${(state.voiceVolume * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                    Slider(
                        value = state.voiceVolume,
                        onValueChange = { onUpdateVolumes(it, state.musicVolume) },
                        colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                    )
                    Text("Volume Musik Latar: ${(state.musicVolume * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Slider(
                        value = state.musicVolume,
                        onValueChange = { onUpdateVolumes(state.voiceVolume, it) },
                        colors = SliderDefaults.colors(thumbColor = NeonPurple, activeTrackColor = NeonPurple)
                    )
                }
            }

            // 7. Export Format & MP4 Export Action
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = NeonCyan.copy(alpha = 0.5f)) {
                    ChipSelectorRow(
                        title = "Rasio Ekspor",
                        items = AspectRatioOption.entries,
                        selected = state.aspectRatio,
                        labelProvider = { it.ratioText },
                        onSelect = { onUpdateFormat(null, it, null) }
                    )
                    Spacer(Modifier.height(10.dp))
                    ChipSelectorRow(
                        title = "Resolusi Ekspor",
                        items = VideoResolution.entries,
                        selected = state.resolution,
                        labelProvider = { it.label },
                        onSelect = { onUpdateFormat(it, null, null) }
                    )
                    Spacer(Modifier.height(14.dp))

                    NeonGradientButton(
                        text = if (exportState.isExporting) "Merender Video MP4..." else "Ekspor Video MP4 (Dengan Transisi)",
                        icon = Icons.Default.Movie,
                        enabled = !exportState.isExporting,
                        onClick = onExportMp4,
                        testTag = "export_mp4_button"
                    )

                    if (exportState.isExporting) {
                        Spacer(Modifier.height(12.dp))
                        Text(exportState.statusText, style = MaterialTheme.typography.bodySmall, color = NeonCyan)
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { exportState.progress.coerceIn(0.05f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            color = NeonCyan
                        )
                    }

                    if (exportState.errorMessage != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(exportState.errorMessage, style = MaterialTheme.typography.bodySmall, color = CrimsonError)
                    }

                    if (exportState.exportedFilePath != null) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldSuccess.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "MP4 Berhasil Dirender (${(exportState.exportedSizeBytes / 1024).coerceAtLeast(1)} KB)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EmeraldSuccess
                                )
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        val file = File(exportState.exportedFilePath)
                                        if (file.exists()) {
                                            val uri = FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                file
                                            )
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "video/mp4"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Bagikan Video MP4"))
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = StudioVoid),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("share_exported_mp4_button")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Bagikan / Simpan MP4")
                                }
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = NeonCyan.copy(alpha = 0.4f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pratinjau Video Lokal",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        StudioBadge(text = "ZERO-PERMISSION", color = NeonCyan)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Putar file video dari perangkat Anda untuk referensi warna, tempo, atau perbandingan langsung.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                videoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pick_local_video_button")
                        ) {
                            Icon(Icons.Default.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (localVideoUri == null) "Pilih Video Lokal" else "Ganti Video", color = NeonCyan)
                        }
                        if (localVideoUri != null) {
                            OutlinedButton(
                                onClick = { localVideoUri = null },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("clear_local_video_button")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Tutup Video", tint = CrimsonError)
                            }
                        }
                    }

                    localVideoUri?.let { uri ->
                        Spacer(Modifier.height(12.dp))
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    setVideoURI(uri)
                                    start()
                                }
                            },
                            update = { view ->
                                if (view.tag != uri.toString()) {
                                    view.tag = uri.toString()
                                    view.setVideoURI(uri)
                                    view.start()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun EditSceneDialog(
    scene: com.example.model.StoryScene,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, MotionPreset) -> Unit
) {
    var title by remember(scene.id) { mutableStateOf(scene.title) }
    var narration by remember(scene.id) { mutableStateOf(scene.narrationText) }
    var durationSec by remember(scene.id) { mutableIntStateOf(scene.durationSec) }
    var motion by remember(scene.id) { mutableStateOf(scene.motionPreset) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioObsidian,
        title = { Text("Edit Adegan ${scene.sceneNumber}", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Adegan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = narration,
                    onValueChange = { narration = it },
                    label = { Text("Teks Narasi & Subtitle") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Durasi: ${durationSec} detik", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                Slider(
                    value = durationSec.toFloat(),
                    onValueChange = { durationSec = it.toInt() },
                    valueRange = 2f..30f,
                    colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                )
                ChipSelectorRow(
                    title = "Gerakan Kamera",
                    items = MotionPreset.entries,
                    selected = motion,
                    labelProvider = { it.label },
                    onSelect = { motion = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, narration, durationSec, motion) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = StudioVoid)
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = TextSecondary)
            }
        }
    )
}
