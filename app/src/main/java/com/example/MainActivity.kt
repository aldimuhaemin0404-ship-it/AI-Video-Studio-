package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.model.StudioDestination
import com.example.ui.screens.CreateHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImageGeneratorScreen
import com.example.ui.screens.ImageToVideoScreen
import com.example.ui.screens.MyProjectsScreen
import com.example.ui.screens.ScriptWriterScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SubtitleGeneratorScreen
import com.example.ui.screens.VideoEditorScreen
import com.example.ui.screens.VideoGalleryScreen
import com.example.ui.screens.VideoGeneratorScreen
import com.example.ui.screens.VideoStudioMode
import com.example.ui.screens.VoiceGeneratorScreen
import com.example.ui.theme.AiVideoStudioTheme
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanContainer
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioVoid
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.StudioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            AiVideoStudioTheme {
                AiVideoStudioApp()
            }
        }
    }
}

private data class TopLevelNavItem(
    val destination: StudioDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopLevelItems = listOf(
    TopLevelNavItem(StudioDestination.HOME, "Beranda", Icons.Filled.Home, Icons.Outlined.Home),
    TopLevelNavItem(StudioDestination.CREATE_HUB, "Studio AI", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    TopLevelNavItem(StudioDestination.VIDEO_EDITOR, "Editor", Icons.Filled.Tune, Icons.Outlined.Tune),
    TopLevelNavItem(StudioDestination.VIDEO_GALLERY, "Galeri", Icons.Filled.Collections, Icons.Outlined.Collections),
    TopLevelNavItem(StudioDestination.SETTINGS, "Setelan", Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
fun AiVideoStudioApp(
    viewModel: StudioViewModel = viewModel()
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val galleryItems by viewModel.galleryItems.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val editorState by viewModel.editorState.collectAsStateWithLifecycle()
    val videoGenState by viewModel.videoGenState.collectAsStateWithLifecycle()
    val generatedScenes by viewModel.generatedScenes.collectAsStateWithLifecycle()
    val storyResult by viewModel.storyResult.collectAsStateWithLifecycle()
    val scriptState by viewModel.scriptState.collectAsStateWithLifecycle()
    val generatedScript by viewModel.generatedScript.collectAsStateWithLifecycle()
    val imageGenState by viewModel.imageGenState.collectAsStateWithLifecycle()
    val generatedImage by viewModel.generatedImage.collectAsStateWithLifecycle()
    val subtitleState by viewModel.subtitleState.collectAsStateWithLifecycle()
    val generatedSubtitles by viewModel.generatedSubtitles.collectAsStateWithLifecycle()
    val pickedImageUri by viewModel.pickedImageUri.collectAsStateWithLifecycle()
    val pickedImageInfo by viewModel.pickedImageInfo.collectAsStateWithLifecycle()
    val pickedImageError by viewModel.pickedImageError.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val topLevelRoutes = remember { TopLevelItems.map { it.destination.route }.toSet() }
    val showPrimaryNav = currentDestination?.route in topLevelRoutes

    val navigateTo: (StudioDestination) -> Unit = { dest ->
        if (dest.route in topLevelRoutes) {
            navController.navigate(dest.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        } else {
            navController.navigate(dest.route) {
                launchSingleTop = true
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioVoid)
    ) {
        val isExpanded = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = StudioVoid,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showPrimaryNav && !isExpanded) {
                    NavigationBar(
                        containerColor = StudioObsidian,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        TopLevelItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == item.destination.route
                            } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.destination) },
                                modifier = Modifier.testTag("nav_${item.destination.route}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NeonCyan,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyanContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail(containerColor = StudioObsidian) {
                        TopLevelItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == item.destination.route
                            } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NeonCyan,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyanContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                        NavigationRailItem(
                            selected = currentDestination?.route == StudioDestination.MY_PROJECTS.route,
                            onClick = { navigateTo(StudioDestination.MY_PROJECTS) },
                            icon = {
                                Icon(
                                    imageVector = if (currentDestination?.route == StudioDestination.MY_PROJECTS.route) {
                                        Icons.Filled.FolderSpecial
                                    } else {
                                        Icons.Outlined.FolderSpecial
                                    },
                                    contentDescription = "Proyek"
                                )
                            },
                            label = { Text("Proyek") },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = NeonCyan,
                                selectedTextColor = NeonCyan,
                                indicatorColor = NeonCyanContainer,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = StudioDestination.HOME.route,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                    ) {
                        composable(StudioDestination.HOME.route) {
                            HomeScreen(
                                studioName = settings.studioName,
                                projects = projects,
                                galleryCount = galleryItems.size,
                                onNavigate = navigateTo,
                                onOpenProjectInEditor = { project ->
                                    viewModel.loadProjectIntoEditor(project)
                                    navigateTo(StudioDestination.VIDEO_EDITOR)
                                },
                                onApplyTemplate = { template ->
                                    viewModel.applySmartTemplate(template)
                                    navigateTo(StudioDestination.VIDEO_EDITOR)
                                }
                            )
                        }

                        composable(StudioDestination.CREATE_HUB.route) {
                            CreateHubScreen(onNavigate = navigateTo)
                        }

                        composable(StudioDestination.TEXT_TO_VIDEO.route) {
                            VideoGeneratorScreen(
                                mode = VideoStudioMode.TEXT_TO_VIDEO,
                                defaultSettings = settings,
                                uiState = videoGenState,
                                generatedScenes = generatedScenes,
                                storyResult = storyResult,
                                onGenerateTextVideo = { prompt, style, aspect, res, dur, fps, char ->
                                    viewModel.generateTextToVideo(prompt, style, aspect, res, dur, fps, char, "AI Text to Video")
                                },
                                onGenerateStoryPipeline = { _, _, _, _, _, _ -> },
                                onOpenInEditor = { navigateTo(StudioDestination.VIDEO_EDITOR) },
                                onSaveProject = { viewModel.saveEditorAsProject() },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(StudioDestination.ANIMATION_3D.route) {
                            VideoGeneratorScreen(
                                mode = VideoStudioMode.ANIMATION_3D,
                                defaultSettings = settings,
                                uiState = videoGenState,
                                generatedScenes = generatedScenes,
                                storyResult = storyResult,
                                onGenerateTextVideo = { prompt, style, aspect, res, dur, fps, char ->
                                    viewModel.generateTextToVideo(prompt, style, aspect, res, dur, fps, char, "AI Animation 3D")
                                },
                                onGenerateStoryPipeline = { _, _, _, _, _, _ -> },
                                onOpenInEditor = { navigateTo(StudioDestination.VIDEO_EDITOR) },
                                onSaveProject = { viewModel.saveEditorAsProject() },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(StudioDestination.CINEMATIC_STORY.route) {
                            VideoGeneratorScreen(
                                mode = VideoStudioMode.CINEMATIC_STORY,
                                defaultSettings = settings,
                                uiState = videoGenState,
                                generatedScenes = generatedScenes,
                                storyResult = storyResult,
                                onGenerateTextVideo = { _, _, _, _, _, _, _ -> },
                                onGenerateStoryPipeline = { story, char, style, aspect, res, dur ->
                                    viewModel.generateStoryToVideo(story, char, style, aspect, res, dur)
                                },
                                onOpenInEditor = { navigateTo(StudioDestination.VIDEO_EDITOR) },
                                onSaveProject = { viewModel.saveEditorAsProject() },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(StudioDestination.IMAGE_TO_VIDEO.route) {
                            ImageToVideoScreen(
                                pickedImageUri = pickedImageUri,
                                pickedImageInfo = pickedImageInfo,
                                pickedImageError = pickedImageError,
                                onPhotoPicked = { uri -> viewModel.validateAndSelectPhoto(uri) },
                                onCreateClip = { motion, dur, aspect, narration ->
                                    viewModel.createImageToVideo(motion, dur, aspect, narration)
                                },
                                onOpenEditor = { navigateTo(StudioDestination.VIDEO_EDITOR) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(StudioDestination.IMAGE_GENERATOR.route) {
                            ImageGeneratorScreen(
                                uiState = imageGenState,
                                generatedImage = generatedImage,
                                onGenerateImage = { prompt, style, aspect ->
                                    viewModel.generateAiImage(prompt, style, aspect)
                                },
                                onSaveToGallery = { asset -> viewModel.saveGeneratedImageToGallery(asset) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(StudioDestination.SCRIPT_WRITER.route) {
                            ScriptWriterScreen(
                                uiState = scriptState,
                                generatedScript = generatedScript,
                                onGenerateScript = { topic, platform, tone, lang, dur ->
                                    viewModel.generateScript(topic, platform, tone, lang, dur)
                                },
                                onApplyToEditor = { script -> viewModel.applyScriptToEditor(script) },
                                onOpenEditor = { navigateTo(StudioDestination.VIDEO_EDITOR) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(StudioDestination.VOICE_GENERATOR.route) {
                            VoiceGeneratorScreen(
                                voiceEngine = viewModel.voiceEngine,
                                initialVoice = editorState.voicePreset,
                                onSyncToEditor = { voice, text -> viewModel.syncVoiceToEditor(voice, text) },
                                onOpenEditor = { navigateTo(StudioDestination.VIDEO_EDITOR) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(StudioDestination.SUBTITLE_GENERATOR.route) {
                            SubtitleGeneratorScreen(
                                uiState = subtitleState,
                                subtitles = generatedSubtitles,
                                onGenerateSubtitles = { text, dur -> viewModel.generateSubtitlesFromText(text, dur) },
                                onApplyToEditor = { cues -> viewModel.applySubtitlesToEditor(cues) },
                                onUpdateCueText = { idx, text -> viewModel.updateSubtitleCueText(idx, text) },
                                onDeleteCue = { idx -> viewModel.deleteSubtitleCue(idx) },
                                onAddManualCue = { text -> viewModel.addManualSubtitleCue(text) },
                                onOpenEditor = { navigateTo(StudioDestination.VIDEO_EDITOR) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(StudioDestination.VIDEO_EDITOR.route) {
                            VideoEditorScreen(
                                state = editorState,
                                exportState = exportState,
                                voiceEngine = viewModel.voiceEngine,
                                musicEngine = viewModel.musicEngine,
                                onSelectScene = { viewModel.selectEditorScene(it) },
                                onUpdateTrim = { idx, s, e -> viewModel.updateSceneTrim(idx, s, e) },
                                onSplitScene = { viewModel.splitSelectedScene() },
                                onAddClip = { viewModel.addClipToTimeline() },
                                onRemoveScene = { viewModel.removeSelectedScene() },
                                onMoveScene = { viewModel.moveSelectedScene(it) },
                                onDuplicateScene = { viewModel.duplicateSelectedScene() },
                                onUpdateSceneDetails = { title, narration, dur, motion ->
                                    viewModel.updateSelectedSceneDetails(title, narration, dur, motion)
                                },
                                onUpdateTransition = { idx, t -> viewModel.updateSceneTransition(idx, t) },
                                onUpdateOverlay = { viewModel.updateEditorTextOverlay(it) },
                                onUpdateTitle = { viewModel.updateEditorTitle(it) },
                                onToggleSubtitles = { viewModel.toggleEditorSubtitles(it) },
                                onUpdateMusic = { viewModel.updateEditorMusic(it) },
                                onUpdateVolumes = { v, m -> viewModel.updateEditorVolumes(v, m) },
                                onUpdateFormat = { r, a, f -> viewModel.updateEditorFormat(r, a, f) },
                                onAutoOptimize = { viewModel.autoOptimizeEditorProject() },
                                onSaveProject = { viewModel.saveEditorAsProject() },
                                onExportMp4 = { viewModel.exportEditorVideoToMp4() },
                                onBack = null
                            )
                        }

                        composable(StudioDestination.MY_PROJECTS.route) {
                            MyProjectsScreen(
                                projects = projects,
                                onOpenInEditor = { project ->
                                    viewModel.loadProjectIntoEditor(project)
                                    navigateTo(StudioDestination.VIDEO_EDITOR)
                                },
                                onDuplicateProject = { viewModel.duplicateProject(it) },
                                onDeleteProject = { viewModel.deleteProject(it) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(StudioDestination.VIDEO_GALLERY.route) {
                            VideoGalleryScreen(
                                items = galleryItems,
                                onOpenImageGenerator = { navigateTo(StudioDestination.IMAGE_GENERATOR) },
                                onDeleteItem = { viewModel.deleteGalleryItem(it) },
                                onBack = null
                            )
                        }

                        composable(StudioDestination.SETTINGS.route) {
                            SettingsScreen(
                                settings = settings,
                                onSaveSettings = { viewModel.updateSettings(it) },
                                onBack = null
                            )
                        }
                    }
                }
            }
        }
    }
}
