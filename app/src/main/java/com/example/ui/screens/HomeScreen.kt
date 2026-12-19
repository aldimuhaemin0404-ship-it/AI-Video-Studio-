package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoSettings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ProjectEntity
import com.example.engine.SmartPromptDirector
import com.example.engine.SmartTemplate
import com.example.model.StudioDestination
import com.example.model.resolveSceneDrawable
import com.example.ui.components.FirebaseRequiredNoticeBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StudioBadge
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

data class StudioToolItem(
    val destination: StudioDestination,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

val AllStudioTools = listOf(
    StudioToolItem(StudioDestination.TEXT_TO_VIDEO, "AI Text to Video", "Teks jadi video sinematik", Icons.Default.MovieCreation, NeonCyan),
    StudioToolItem(StudioDestination.IMAGE_TO_VIDEO, "AI Image to Video", "Hidupkan foto jadi klip", Icons.Default.Image, ElectricBlue),
    StudioToolItem(StudioDestination.ANIMATION_3D, "AI Animation 3D", "Karakter 3D konsisten", Icons.Default.Animation, NeonPurple),
    StudioToolItem(StudioDestination.CINEMATIC_STORY, "Cinematic & Story", "Cerita ke 7 tahap video", Icons.Default.AutoAwesome, CyberMagenta),
    StudioToolItem(StudioDestination.SCRIPT_WRITER, "AI Script Writer", "Naskah hook & narasi", Icons.Default.Description, NeonCyan),
    StudioToolItem(StudioDestination.VOICE_GENERATOR, "AI Voice Generator", "Narator ID & EN asli", Icons.Default.GraphicEq, EmeraldSuccess),
    StudioToolItem(StudioDestination.VIDEO_EDITOR, "AI Video Editor", "Timeline & ekspor MP4", Icons.Default.Tune, ElectricBlue),
    StudioToolItem(StudioDestination.SUBTITLE_GENERATOR, "Subtitle Generator", "Subtitle SRT otomatis", Icons.Default.ClosedCaption, NeonPurple),
    StudioToolItem(StudioDestination.IMAGE_GENERATOR, "AI Image Generator", "Gambar 4K & thumbnail", Icons.Default.PhotoLibrary, CyberMagenta),
    StudioToolItem(StudioDestination.MY_PROJECTS, "My Projects", "Proyek tersimpan lokal", Icons.Default.FolderSpecial, NeonCyan),
    StudioToolItem(StudioDestination.VIDEO_GALLERY, "Video Gallery", "Hasil video & gambar", Icons.Default.Collections, ElectricBlue),
    StudioToolItem(StudioDestination.SETTINGS, "Settings", "Resolusi 4K, FPS & API", Icons.Default.Settings, TextSecondary)
)

private val V4QuickStudioTools = listOf(
    StudioToolItem(StudioDestination.TEXT_TO_VIDEO, "Teks ke Video", "Prompt V4", Icons.Default.MovieCreation, NeonCyan),
    StudioToolItem(StudioDestination.IMAGE_GENERATOR, "Gambar AI", "4K & 3D", Icons.Default.Image, ElectricBlue),
    StudioToolItem(StudioDestination.ANIMATION_3D, "Animasi 3D", "Karakter", Icons.Default.Animation, NeonPurple),
    StudioToolItem(StudioDestination.CINEMATIC_STORY, "Cinematic 4K", "Film Pro", Icons.Default.AutoAwesome, CyberMagenta),
    StudioToolItem(StudioDestination.CINEMATIC_STORY, "Storyboard", "Adegan", Icons.Default.Description, NeonCyan),
    StudioToolItem(StudioDestination.VOICE_GENERATOR, "AI Voice", "Narator", Icons.Default.GraphicEq, EmeraldSuccess),
    StudioToolItem(StudioDestination.VIDEO_EDITOR, "Editor Video", "Timeline", Icons.Default.Tune, ElectricBlue)
)

@Composable
fun HomeScreen(
    studioName: String,
    projects: List<ProjectEntity>,
    galleryCount: Int,
    onNavigate: (StudioDestination) -> Unit,
    onOpenProjectInEditor: (ProjectEntity) -> Unit,
    onApplyTemplate: (SmartTemplate) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalDurationSec = remember(projects) { projects.sumOf { it.durationSec } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(StudioVoid),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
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
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = studioName.ifBlank { "AI VIDEO STUDIO V4" },
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StudioBadge(text = "ULTIMATE CREATOR", color = CyberMagenta)
            }
        }

        item {
            HeroStudioBanner(
                studioName = studioName.ifBlank { "AI VIDEO STUDIO V4" },
                projectCount = projects.size,
                galleryCount = galleryCount,
                onStartCreate = { onNavigate(StudioDestination.TEXT_TO_VIDEO) },
                onOpenStory = { onNavigate(StudioDestination.CINEMATIC_STORY) }
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudioStatPill(
                    label = "Proyek",
                    value = "${projects.size}",
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                StudioStatPill(
                    label = "Media Galeri",
                    value = "$galleryCount",
                    accent = NeonPurple,
                    modifier = Modifier.weight(1f)
                )
                StudioStatPill(
                    label = "Total Durasi",
                    value = formatDuration(totalDurationSec),
                    accent = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            FirebaseRequiredNoticeBanner(compact = false)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Studio Kreatif",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                StudioBadge(text = "7 AKSES CEPAT", color = ElectricBlue)
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(V4QuickStudioTools) { quickTool ->
                    Surface(
                        onClick = { onNavigate(quickTool.destination) },
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, Color(0xFF293B80)),
                        modifier = Modifier
                            .width(106.dp)
                            .testTag("quick_tool_${quickTool.title.lowercase().replace(" ", "_")}")
                    ) {
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFF102C66), Color(0xFF27105D))
                                    )
                                )
                                .padding(horizontal = 8.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = quickTool.icon,
                                contentDescription = quickTool.title,
                                tint = quickTool.accent,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = quickTool.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Template Populer (1-Tap)",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                StudioBadge(text = "INSTAN", color = NeonCyan, icon = Icons.Default.Bolt)
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(SmartPromptDirector.quickTemplates, key = { it.id }) { template ->
                    SmartTemplateCard(
                        template = template,
                        onClick = { onApplyTemplate(template) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Suite Produksi AI (12 Modul)",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                StudioBadge(text = "V4 ULTIMATE", color = CyberMagenta)
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AllStudioTools.chunked(2).forEach { rowTools ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowTools.forEach { tool ->
                            StudioToolCard(
                                tool = tool,
                                onClick = { onNavigate(tool.destination) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Proyek Terbaru",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Surface(
                    onClick = { onNavigate(StudioDestination.MY_PROJECTS) },
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Transparent,
                    modifier = Modifier.testTag("view_all_projects_button")
                ) {
                    Text(
                        text = "Lihat Semua",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonCyan,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                    )
                }
            }
        }

        if (projects.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Belum ada proyek video. Mulai buat video pertama Anda dengan AI Text to Video.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(projects.take(6), key = { it.id }) { project ->
                        RecentProjectCard(
                            project = project,
                            onClick = { onOpenProjectInEditor(project) }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun HeroStudioBanner(
    studioName: String,
    projectCount: Int,
    galleryCount: Int,
    onStartCreate: () -> Unit,
    onOpenStory: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF09275A),
                        Color(0xFF11114C),
                        Color(0xFF42117C)
                    )
                )
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_studio_hero),
            contentDescription = "$studioName Banner",
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.28f
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xD809275A),
                            Color(0xCC11114C),
                            Color(0xCC42117C)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioBadge(text = studioName, color = CyberMagenta)
                StudioBadge(text = "$projectCount Proyek • $galleryCount Media", color = NeonCyan, icon = Icons.Default.VideoSettings)
            }

            Text(
                text = "Buat Video Impian Anda dengan AI!",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Dari ide sederhana menjadi konsep video luar biasa. Lebih kreatif, lebih mudah, dan lebih powerful.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeonGradientButton(
                    text = "Mulai Sekarang",
                    icon = Icons.Default.AutoAwesome,
                    onClick = onStartCreate,
                    modifier = Modifier.weight(1f),
                    testTag = "hero_create_video_button"
                )
                Surface(
                    onClick = onOpenStory,
                    shape = RoundedCornerShape(30.dp),
                    color = StudioObsidian.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, CyberMagenta.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("hero_story_video_button")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Storyboard",
                            style = MaterialTheme.typography.labelLarge,
                            color = CyberMagenta
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioToolCard(
    tool: StudioToolItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.testTag("tool_card_${tool.destination.route}"),
        borderColor = tool.accent.copy(alpha = 0.35f),
        onClick = onClick
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = tool.accent.copy(alpha = 0.16f),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = tool.icon,
                    contentDescription = tool.title,
                    tint = tool.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = tool.title,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tool.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RecentProjectCard(
    project: ProjectEntity,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .width(230.dp)
            .testTag("recent_project_${project.id}"),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .clip(RoundedCornerShape(12.dp))
        ) {
            Image(
                painter = painterResource(id = resolveSceneDrawable(project.thumbnailKey)),
                contentDescription = project.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayCircle,
                    contentDescription = "Buka di Editor",
                    tint = NeonCyan,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = project.title,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${project.modeLabel} • ${project.durationSec}d",
            style = MaterialTheme.typography.labelSmall,
            color = NeonCyan,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun StudioStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        borderColor = accent.copy(alpha = 0.35f)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = accent,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SmartTemplateCard(
    template: SmartTemplate,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .width(240.dp)
            .testTag("template_card_${template.id}"),
        borderColor = NeonPurple.copy(alpha = 0.45f),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(98.dp)
                .clip(RoundedCornerShape(12.dp))
        ) {
            Image(
                painter = painterResource(id = resolveSceneDrawable(template.drawableKey)),
                contentDescription = template.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, StudioVoid.copy(alpha = 0.85f))
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                StudioBadge(text = template.badge, color = NeonCyan)
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "${template.durationSec}d • ${template.music.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = template.title,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = template.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Pakai Template Langsung",
                style = MaterialTheme.typography.labelSmall,
                color = NeonCyan,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun CreateHubScreen(
    onNavigate: (StudioDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(StudioVoid),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "AI Creation Studio",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = "Pilih mesin AI untuk membuat video, animasi 3D, cerita, naskah, gambar, atau suara.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        item { FirebaseRequiredNoticeBanner(compact = true) }

        items(AllStudioTools.take(9), key = { it.destination.route }) { tool ->
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hub_item_${tool.destination.route}"),
                borderColor = tool.accent.copy(alpha = 0.4f),
                onClick = { onNavigate(tool.destination) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tool.accent.copy(alpha = 0.18f),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = tool.icon,
                                contentDescription = tool.title,
                                tint = tool.accent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tool.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = tool.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    StudioBadge(text = "BUKA", color = tool.accent)
                }
            }
        }
    }
}
