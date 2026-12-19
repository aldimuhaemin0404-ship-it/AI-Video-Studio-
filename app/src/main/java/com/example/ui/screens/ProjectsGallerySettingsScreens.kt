package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.local.GalleryItemEntity
import com.example.data.local.ProjectEntity
import com.example.model.AspectRatioOption
import com.example.model.StudioSettings
import com.example.model.VideoFps
import com.example.model.VideoQuality
import com.example.model.VideoResolution
import com.example.model.resolveSceneDrawable
import com.example.ui.components.ChipSelectorRow
import com.example.ui.components.FirebaseRequiredNoticeBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioModuleTopBar
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File

@Composable
fun MyProjectsScreen(
    projects: List<ProjectEntity>,
    onOpenInEditor: (ProjectEntity) -> Unit,
    onDuplicateProject: (ProjectEntity) -> Unit,
    onDeleteProject: (Long) -> Unit,
    onBack: (() -> Unit)? = null
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(projects, query) {
        if (query.isBlank()) projects
        else projects.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.modeLabel.contains(query, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioVoid)
    ) {
        StudioModuleTopBar(
            title = "My Projects",
            subtitle = "${projects.size} proyek tersimpan di perangkat",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Cari proyek video...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_projects_input")
                )
            }

            if (filtered.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, tint = NeonCyan)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Belum ada proyek yang cocok. Buat proyek baru di Studio AI.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { project ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = resolveSceneDrawable(project.thumbnailKey)),
                                contentDescription = project.title,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = project.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${project.modeLabel} • ${project.durationSec}d • ${project.fps} FPS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan
                                )
                                Text(
                                    text = project.prompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onDuplicateProject(project) },
                                modifier = Modifier.testTag("duplicate_project_${project.id}")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Duplikat Proyek", tint = NeonCyan)
                            }
                            IconButton(
                                onClick = { onDeleteProject(project.id) },
                                modifier = Modifier.testTag("delete_project_${project.id}")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus Proyek", tint = CrimsonError)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { onOpenInEditor(project) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = StudioVoid),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_project_${project.id}")
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Edit di Video Editor")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VideoGalleryScreen(
    items: List<GalleryItemEntity>,
    onOpenImageGenerator: () -> Unit,
    onDeleteItem: (Long) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Semua (${items.size})", "Video", "Gambar")

    val displayed = remember(items, selectedTab) {
        when (selectedTab) {
            1 -> items.filter { it.mediaType == "VIDEO" }
            2 -> items.filter { it.mediaType == "IMAGE" }
            else -> items
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioVoid)
    ) {
        StudioModuleTopBar(
            title = "Video & Image Gallery",
            subtitle = "Koleksi hasil ekspor MP4 dan gambar AI",
            onBack = onBack
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = StudioObsidian,
            contentColor = NeonCyan
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, style = MaterialTheme.typography.labelLarge) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Button(
                    onClick = onOpenImageGenerator,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = TextPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("gallery_open_image_gen_button")
                ) {
                    Text("Buat Gambar AI Baru (4K / 3D / Thumbnail)")
                }
            }

            if (displayed.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Belum ada media tersimpan di kategori ini.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                items(displayed, key = { it.id }) { item ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StudioBadge(
                                text = "${item.mediaType} • ${item.styleLabel}",
                                color = if (item.mediaType == "VIDEO") NeonCyan else NeonPurple
                            )
                            IconButton(
                                onClick = { onDeleteItem(item.id) },
                                modifier = Modifier.testTag("delete_gallery_${item.id}")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus Media", tint = CrimsonError)
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        val hasFile = !item.filePath.isNullOrBlank() && File(item.filePath).exists()
                        if (hasFile && item.mediaType == "IMAGE") {
                            AsyncImage(
                                model = item.filePath,
                                contentDescription = item.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Image(
                                painter = painterResource(id = resolveSceneDrawable(item.drawableKey)),
                                contentDescription = item.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "${item.resolutionLabel} • ${item.aspectRatioLabel}" +
                                if (item.durationSec > 0) " • ${item.durationSec}d" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )

                        if (hasFile) {
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    val file = File(item.filePath!!)
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        file
                                    )
                                    val mime = if (item.mediaType == "VIDEO") "video/mp4" else "image/png"
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(uri, mime)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Buka ${item.mediaType}"))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = StudioVoid),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("open_gallery_file_${item.id}")
                            ) {
                                Icon(
                                    imageVector = if (item.mediaType == "VIDEO") Icons.Default.PlayArrow else Icons.Default.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(if (item.mediaType == "VIDEO") "Putar File MP4" else "Buka File Gambar")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: StudioSettings,
    onSaveSettings: (StudioSettings) -> Unit,
    onBack: (() -> Unit)? = null
) {
    var draft by remember(settings) { mutableStateOf(settings) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioVoid)
    ) {
        StudioModuleTopBar(
            title = "Studio Settings",
            subtitle = "Resolusi, format, FPS & panduan integrasi AI",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                FirebaseRequiredNoticeBanner(compact = false)
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Pengaturan Studio V4", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = draft.studioName,
                        onValueChange = { draft = draft.copy(studioName = it) },
                        label = { Text("Nama Studio") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_name_input")
                    )
                    Spacer(Modifier.height(12.dp))
                    ChipSelectorRow(
                        title = "Resolusi Standar",
                        items = VideoResolution.entries,
                        selected = draft.defaultResolution,
                        labelProvider = { it.label },
                        onSelect = { draft = draft.copy(defaultResolution = it) }
                    )
                    Spacer(Modifier.height(12.dp))
                    ChipSelectorRow(
                        title = "Format Aspek Rasio",
                        items = AspectRatioOption.entries,
                        selected = draft.defaultAspectRatio,
                        labelProvider = { it.label },
                        onSelect = { draft = draft.copy(defaultAspectRatio = it) }
                    )
                    Spacer(Modifier.height(12.dp))
                    ChipSelectorRow(
                        title = "Kualitas Render",
                        items = VideoQuality.entries,
                        selected = draft.defaultQuality,
                        labelProvider = { it.label },
                        onSelect = { draft = draft.copy(defaultQuality = it) }
                    )
                    Spacer(Modifier.height(12.dp))
                    ChipSelectorRow(
                        title = "Frame Rate (FPS)",
                        items = VideoFps.entries,
                        selected = draft.defaultFps,
                        labelProvider = { it.label },
                        onSelect = { draft = draft.copy(defaultFps = it) }
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Durasi Default: ${formatDuration(draft.defaultDurationSec)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = NeonCyan
                    )
                    Slider(
                        value = draft.defaultDurationSec.toFloat(),
                        onValueChange = { draft = draft.copy(defaultDurationSec = it.toInt()) },
                        valueRange = 15f..300f,
                        colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Aktifkan Subtitle Otomatis", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(
                            checked = draft.autoSubtitles,
                            onCheckedChange = { draft = draft.copy(autoSubtitles = it) }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onSaveSettings(draft) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = StudioVoid),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_settings_button")
                    ) {
                        Text("Simpan Pengaturan Default")
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = NeonPurple.copy(alpha = 0.5f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = NeonPurple)
                        Spacer(Modifier.width(8.dp))
                        Text("Keamanan & Panduan Integrasi AI", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "• Aplikasi tidak menyimpan API key rahasia di kode klien.\n" +
                            "• Semua panggilan AI disalurkan lewat antarmuka AiRepository (saat ini memakai DemoAiRepository).\n" +
                            "• Untuk mengaktifkan generasi Gemini AI langsung di Android, aktifkan Firebase AI Logic & App Check pada proyek AI Studio Anda.\n" +
                            "• Semua proyek, naskah, suara Android TTS, dan file MP4 disimpan aman secara lokal di perangkat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}
