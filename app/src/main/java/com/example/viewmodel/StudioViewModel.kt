package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiGenerationResult
import com.example.data.ai.AiRepository
import com.example.data.ai.DemoAiRepository
import com.example.data.local.GalleryItemEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.StudioDatabase
import com.example.data.local.StudioRepository
import com.example.engine.BackgroundMusicEngine
import com.example.engine.ExportResult
import com.example.engine.MediaValidation
import com.example.engine.SmartPromptDirector
import com.example.engine.SmartTemplate
import com.example.engine.ValidationResult
import com.example.engine.VideoExportEngine
import com.example.engine.VoiceSynthEngine
import com.example.model.AspectRatioOption
import com.example.model.CharacterConsistencyProfile
import com.example.model.GeneratedImageAsset
import com.example.model.GeneratedScript
import com.example.model.ImageGenStyle
import com.example.model.MotionPreset
import com.example.model.MusicTrack
import com.example.model.StoryPipelineResult
import com.example.model.StoryScene
import com.example.model.StudioSettings
import com.example.model.SubtitleCue
import com.example.model.TransitionType
import com.example.model.VideoFps
import com.example.model.VideoQuality
import com.example.model.VideoResolution
import com.example.model.VideoStylePreset
import com.example.model.VoiceCharacter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface GeneratorUiState {
    data object Idle : GeneratorUiState
    data class Loading(val progress: Float = 0f, val message: String = "Memproses...") : GeneratorUiState
    data class Success(val notice: String) : GeneratorUiState
    data class Error(val message: String) : GeneratorUiState
}

data class EditorWorkspaceState(
    val projectId: Long = 0L,
    val title: String = "Proyek Studio Baru",
    val modeLabel: String = "AI Video Editor",
    val prompt: String = "Video futuristik neon sinematik",
    val style: VideoStylePreset = VideoStylePreset.CINEMATIC,
    val resolution: VideoResolution = VideoResolution.FHD_1080P,
    val aspectRatio: AspectRatioOption = AspectRatioOption.PORTRAIT_9_16,
    val quality: VideoQuality = VideoQuality.HIGH,
    val fps: VideoFps = VideoFps.FPS_30,
    val scenes: List<StoryScene> = listOf(
        StoryScene(
            id = "default_1",
            sceneNumber = 1,
            title = "Adegan Pembuka",
            durationSec = 5,
            visualPrompt = "Neon cyberpunk Tokyo street",
            narrationText = "Selamat datang di AI Video Studio V3.",
            drawableKey = "cyber"
        ),
        StoryScene(
            id = "default_2",
            sceneNumber = 2,
            title = "Adegan Eksplorasi",
            durationSec = 5,
            visualPrompt = "3D explorer on crystal cliff",
            narrationText = "Ubah teks dan cerita menjadi video profesional.",
            drawableKey = "3d"
        )
    ),
    val selectedSceneIndex: Int = 0,
    val subtitles: List<SubtitleCue> = listOf(
        SubtitleCue(1, 0f, 5f, "Selamat datang di AI Video Studio V3."),
        SubtitleCue(2, 5f, 10f, "Ubah teks dan cerita menjadi video profesional.")
    ),
    val autoSubtitlesEnabled: Boolean = true,
    val textOverlay: String = "AI VIDEO STUDIO V3",
    val voicePreset: VoiceCharacter = VoiceCharacter.ID_FEMALE,
    val musicTrack: MusicTrack = MusicTrack.SYNTHWAVE_NEON,
    val voiceVolume: Float = 0.9f,
    val musicVolume: Float = 0.35f,
    val characterLockSummary: String = ""
) {
    val totalDurationSec: Int
        get() = scenes.sumOf {
            ((it.durationSec * (it.trimEndFraction - it.trimStartFraction)).coerceAtLeast(1f)).toInt()
        }.coerceAtLeast(1)
}

data class ExportState(
    val isExporting: Boolean = false,
    val progress: Float = 0f,
    val statusText: String = "",
    val exportedFilePath: String? = null,
    val exportedSizeBytes: Long = 0L,
    val errorMessage: String? = null
)

class StudioViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val database = StudioDatabase.getInstance(application)
    private val settingsDataStore = SettingsDataStore(application)
    private val repository = StudioRepository(database.studioDao(), settingsDataStore)
    private val aiRepository: AiRepository = DemoAiRepository(application)
    val voiceEngine = VoiceSynthEngine(application)
    val musicEngine = BackgroundMusicEngine()

    val projects: StateFlow<List<ProjectEntity>> = repository.projectsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val galleryItems: StateFlow<List<GalleryItemEntity>> = repository.galleryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<StudioSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudioSettings())

    private val _editorState = MutableStateFlow(EditorWorkspaceState())
    val editorState: StateFlow<EditorWorkspaceState> = _editorState.asStateFlow()

    private val _videoGenState = MutableStateFlow<GeneratorUiState>(GeneratorUiState.Idle)
    val videoGenState: StateFlow<GeneratorUiState> = _videoGenState.asStateFlow()

    private val _generatedScenes = MutableStateFlow<List<StoryScene>>(emptyList())
    val generatedScenes: StateFlow<List<StoryScene>> = _generatedScenes.asStateFlow()

    private val _storyResult = MutableStateFlow<StoryPipelineResult?>(null)
    val storyResult: StateFlow<StoryPipelineResult?> = _storyResult.asStateFlow()

    private val _scriptState = MutableStateFlow<GeneratorUiState>(GeneratorUiState.Idle)
    val scriptState: StateFlow<GeneratorUiState> = _scriptState.asStateFlow()

    private val _generatedScript = MutableStateFlow<GeneratedScript?>(null)
    val generatedScript: StateFlow<GeneratedScript?> = _generatedScript.asStateFlow()

    private val _imageGenState = MutableStateFlow<GeneratorUiState>(GeneratorUiState.Idle)
    val imageGenState: StateFlow<GeneratorUiState> = _imageGenState.asStateFlow()

    private val _generatedImage = MutableStateFlow<GeneratedImageAsset?>(null)
    val generatedImage: StateFlow<GeneratedImageAsset?> = _generatedImage.asStateFlow()

    private val _subtitleState = MutableStateFlow<GeneratorUiState>(GeneratorUiState.Idle)
    val subtitleState: StateFlow<GeneratorUiState> = _subtitleState.asStateFlow()

    private val _generatedSubtitles = MutableStateFlow<List<SubtitleCue>>(emptyList())
    val generatedSubtitles: StateFlow<List<SubtitleCue>> = _generatedSubtitles.asStateFlow()

    private val _pickedImageUri = MutableStateFlow<String?>(null)
    val pickedImageUri: StateFlow<String?> = _pickedImageUri.asStateFlow()

    private val _pickedImageInfo = MutableStateFlow<String?>(null)
    val pickedImageInfo: StateFlow<String?> = _pickedImageInfo.asStateFlow()

    private val _pickedImageError = MutableStateFlow<String?>(null)
    val pickedImageError: StateFlow<String?> = _pickedImageError.asStateFlow()

    private val _exportState = MutableStateFlow(ExportState())
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureStarterProjectsIfEmpty()
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun generateTextToVideo(
        prompt: String,
        style: VideoStylePreset,
        aspectRatio: AspectRatioOption,
        resolution: VideoResolution,
        durationSec: Int,
        fps: VideoFps,
        characterProfile: CharacterConsistencyProfile? = null,
        modeLabel: String = "AI Text to Video"
    ) {
        viewModelScope.launch {
            _videoGenState.value = GeneratorUiState.Loading(0.35f, "Menyusun storyboard $modeLabel...")
            try {
                when (val result = aiRepository.generateVideoStoryboard(
                    prompt = prompt,
                    style = style,
                    aspectRatio = aspectRatio,
                    durationSec = durationSec,
                    characterProfile = characterProfile
                )) {
                    is AiGenerationResult.Success -> {
                        _generatedScenes.value = result.data
                        val subs = buildSubtitles(result.data)
                        _editorState.update {
                            it.copy(
                                projectId = 0L,
                                title = prompt.trim().take(32).ifBlank { modeLabel },
                                modeLabel = modeLabel,
                                prompt = prompt.trim(),
                                style = style,
                                resolution = resolution,
                                aspectRatio = aspectRatio,
                                fps = fps,
                                scenes = result.data,
                                selectedSceneIndex = 0,
                                subtitles = subs,
                                characterLockSummary = characterProfile?.toLockSummary().orEmpty()
                            )
                        }
                        _videoGenState.value = GeneratorUiState.Success(result.notice)
                    }
                    is AiGenerationResult.Error -> {
                        _videoGenState.value = GeneratorUiState.Error(result.message)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _videoGenState.value = GeneratorUiState.Error(e.localizedMessage ?: "Gagal memproses video.")
            }
        }
    }

    fun generateStoryToVideo(
        story: String,
        characterProfile: CharacterConsistencyProfile,
        style: VideoStylePreset,
        aspectRatio: AspectRatioOption,
        resolution: VideoResolution,
        durationSec: Int
    ) {
        viewModelScope.launch {
            _videoGenState.value = GeneratorUiState.Loading(0.1f, "Memulai pipeline 7 langkah...")
            try {
                val result = aiRepository.generateStoryToVideoPipeline(
                    story = story,
                    characterProfile = characterProfile,
                    style = style,
                    durationSec = durationSec
                ) { step, label ->
                    _videoGenState.value = GeneratorUiState.Loading(step / 7f, label)
                }
                when (result) {
                    is AiGenerationResult.Success -> {
                        _storyResult.value = result.data
                        _generatedScenes.value = result.data.scenes
                        _editorState.update {
                            it.copy(
                                projectId = 0L,
                                title = result.data.title,
                                modeLabel = "AI Story to Video",
                                prompt = story.trim(),
                                style = style,
                                resolution = resolution,
                                aspectRatio = aspectRatio,
                                scenes = result.data.scenes,
                                selectedSceneIndex = 0,
                                subtitles = result.data.subtitles,
                                characterLockSummary = result.data.consistencySummary
                            )
                        }
                        _videoGenState.value = GeneratorUiState.Success(result.notice)
                    }
                    is AiGenerationResult.Error -> {
                        _videoGenState.value = GeneratorUiState.Error(result.message)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _videoGenState.value = GeneratorUiState.Error(e.localizedMessage ?: "Pipeline gagal.")
            }
        }
    }

    fun validateAndSelectPhoto(uri: Uri) {
        when (val res = MediaValidation.validateImageUri(getApplication(), uri)) {
            is ValidationResult.Valid -> {
                _pickedImageUri.value = uri.toString()
                _pickedImageInfo.value = "${res.displayName} • ${(res.sizeBytes / 1024).coerceAtLeast(1)} KB"
                _pickedImageError.value = null
            }
            is ValidationResult.Invalid -> {
                _pickedImageError.value = res.reason
            }
        }
    }

    fun createImageToVideo(
        motionPreset: MotionPreset,
        durationSec: Int,
        aspectRatio: AspectRatioOption,
        narration: String
    ) {
        val uri = _pickedImageUri.value
        if (uri.isNullOrBlank()) {
            _pickedImageError.value = "Pilih gambar dari perangkat terlebih dahulu."
            return
        }
        val scene1 = StoryScene(
            id = "img2vid_${System.currentTimeMillis()}_1",
            sceneNumber = 1,
            title = "Foto Utama (${motionPreset.label})",
            durationSec = (durationSec / 2).coerceAtLeast(4),
            visualPrompt = "Image-to-Video motion: ${motionPreset.label}",
            narrationText = narration.ifBlank { "Foto dihidupkan dengan gerakan ${motionPreset.label}." },
            motionPreset = motionPreset,
            transition = TransitionType.FADE,
            localImageUri = uri
        )
        val scene2 = scene1.copy(
            id = "img2vid_${System.currentTimeMillis()}_2",
            sceneNumber = 2,
            title = "Lanjutan Efek Sinematik",
            durationSec = (durationSec - scene1.durationSec).coerceAtLeast(4),
            motionPreset = MotionPreset.ORBIT_3D,
            transition = TransitionType.ZOOM_IN
        )
        val scenes = listOf(scene1, scene2)
        _generatedScenes.value = scenes
        _editorState.update {
            it.copy(
                projectId = 0L,
                title = "Image to Video Clip",
                modeLabel = "AI Image to Video",
                prompt = narration,
                aspectRatio = aspectRatio,
                scenes = scenes,
                selectedSceneIndex = 0,
                subtitles = buildSubtitles(scenes)
            )
        }
        _snackbarMessage.value = "Klip Image-to-Video siap di Editor!"
    }

    fun generateScript(
        topic: String,
        platform: String,
        tone: String,
        language: String,
        durationSec: Int
    ) {
        viewModelScope.launch {
            _scriptState.value = GeneratorUiState.Loading(0.4f, "Menulis naskah terstruktur...")
            try {
                when (val result = aiRepository.generateScript(topic, platform, tone, language, durationSec)) {
                    is AiGenerationResult.Success -> {
                        _generatedScript.value = result.data
                        _scriptState.value = GeneratorUiState.Success(result.notice)
                    }
                    is AiGenerationResult.Error -> {
                        _scriptState.value = GeneratorUiState.Error(result.message)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _scriptState.value = GeneratorUiState.Error(e.localizedMessage ?: "Gagal membuat naskah.")
            }
        }
    }

    fun applyScriptToEditor(script: GeneratedScript) {
        viewModelScope.launch {
            val cues = when (val res = aiRepository.generateSubtitles(script.fullNarration, _editorState.value.totalDurationSec)) {
                is AiGenerationResult.Success -> res.data
                is AiGenerationResult.Error -> emptyList()
            }
            _editorState.update { current ->
                current.copy(
                    title = script.title,
                    subtitles = if (cues.isNotEmpty()) cues else current.subtitles
                )
            }
            _snackbarMessage.value = "Naskah & subtitle diterapkan ke Video Editor."
        }
    }

    fun generateAiImage(prompt: String, style: ImageGenStyle, aspectRatio: AspectRatioOption) {
        viewModelScope.launch {
            _imageGenState.value = GeneratorUiState.Loading(0.5f, "Menyiapkan visual ${style.label}...")
            try {
                when (val result = aiRepository.generateImageAsset(prompt, style, aspectRatio)) {
                    is AiGenerationResult.Success -> {
                        _generatedImage.value = result.data
                        _imageGenState.value = GeneratorUiState.Success(result.notice)
                    }
                    is AiGenerationResult.Error -> {
                        _imageGenState.value = GeneratorUiState.Error(result.message)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _imageGenState.value = GeneratorUiState.Error(e.localizedMessage ?: "Gagal membuat gambar.")
            }
        }
    }

    fun saveGeneratedImageToGallery(asset: GeneratedImageAsset) {
        viewModelScope.launch {
            repository.saveGalleryItem(
                GalleryItemEntity(
                    title = asset.title,
                    mediaType = "IMAGE",
                    styleLabel = asset.style.label,
                    prompt = asset.prompt,
                    resolutionLabel = "HD Preview",
                    aspectRatioLabel = asset.aspectRatio.ratioText,
                    durationSec = 0,
                    filePath = asset.savedFilePath,
                    drawableKey = asset.drawableKey,
                    isDemoGenerated = asset.isDemoOutput
                )
            )
            _snackbarMessage.value = "Gambar disimpan ke Galeri."
        }
    }

    fun generateSubtitlesFromText(script: String, totalDurationSec: Int) {
        viewModelScope.launch {
            _subtitleState.value = GeneratorUiState.Loading(0.4f, "Menyusun timestamp subtitle SRT...")
            try {
                when (val result = aiRepository.generateSubtitles(script, totalDurationSec)) {
                    is AiGenerationResult.Success -> {
                        _generatedSubtitles.value = result.data
                        _subtitleState.value = GeneratorUiState.Success(result.notice)
                    }
                    is AiGenerationResult.Error -> {
                        _subtitleState.value = GeneratorUiState.Error(result.message)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _subtitleState.value = GeneratorUiState.Error(e.localizedMessage ?: "Gagal membuat subtitle.")
            }
        }
    }

    fun applySubtitlesToEditor(cues: List<SubtitleCue>) {
        _editorState.update { it.copy(subtitles = cues, autoSubtitlesEnabled = true) }
        _snackbarMessage.value = "Subtitle berhasil disinkronkan ke Video Editor."
    }

    fun syncVoiceToEditor(character: VoiceCharacter, narrationText: String) {
        _editorState.update { current ->
            val updatedScenes = if (narrationText.isNotBlank() && current.scenes.isNotEmpty()) {
                current.scenes.mapIndexed { idx, scene ->
                    if (idx == 0) scene.copy(narrationText = narrationText) else scene
                }
            } else {
                current.scenes
            }
            current.copy(voicePreset = character, scenes = updatedScenes)
        }
        _snackbarMessage.value = "Suara ${character.label} disinkronkan ke proyek Editor."
    }

    // --- Video Editor Mutations ---
    fun selectEditorScene(index: Int) {
        _editorState.update {
            it.copy(selectedSceneIndex = index.coerceIn(0, (it.scenes.size - 1).coerceAtLeast(0)))
        }
    }

    fun updateSceneTrim(index: Int, startFrac: Float, endFrac: Float) {
        _editorState.update { state ->
            val list = state.scenes.toMutableList()
            if (index in list.indices) {
                val safeStart = startFrac.coerceIn(0f, 0.8f)
                val safeEnd = endFrac.coerceIn(safeStart + 0.15f, 1f)
                list[index] = list[index].copy(trimStartFraction = safeStart, trimEndFraction = safeEnd)
            }
            state.copy(scenes = list)
        }
    }

    fun splitSelectedScene() {
        _editorState.update { state ->
            val idx = state.selectedSceneIndex
            val list = state.scenes.toMutableList()
            if (idx in list.indices) {
                val target = list[idx]
                val halfDur = (target.durationSec / 2).coerceAtLeast(2)
                val first = target.copy(durationSec = halfDur)
                val second = target.copy(
                    id = "${target.id}_split_${System.currentTimeMillis()}",
                    sceneNumber = target.sceneNumber + 1,
                    title = "${target.title} (Bagian 2)",
                    durationSec = (target.durationSec - halfDur).coerceAtLeast(2)
                )
                list[idx] = first
                list.add(idx + 1, second)
                val renumbered = list.mapIndexed { i, s -> s.copy(sceneNumber = i + 1) }
                state.copy(scenes = renumbered)
            } else state
        }
        _snackbarMessage.value = "Klip berhasil dipotong menjadi dua bagian."
    }

    fun addClipToTimeline(drawableKey: String = "nature", localUri: String? = null) {
        _editorState.update { state ->
            val nextNum = state.scenes.size + 1
            val newScene = StoryScene(
                id = "clip_${System.currentTimeMillis()}",
                sceneNumber = nextNum,
                title = "Klip Tambahan $nextNum",
                durationSec = 5,
                visualPrompt = "Klip visual gabungan timeline",
                narrationText = "Transisi menuju adegan $nextNum.",
                drawableKey = drawableKey,
                localImageUri = localUri
            )
            val updated = state.scenes + newScene
            state.copy(
                scenes = updated,
                selectedSceneIndex = updated.lastIndex,
                subtitles = buildSubtitles(updated)
            )
        }
        _snackbarMessage.value = "Klip baru digabungkan ke timeline."
    }

    fun removeSelectedScene() {
        _editorState.update { state ->
            if (state.scenes.size <= 1) return@update state
            val idx = state.selectedSceneIndex
            val remaining = state.scenes.filterIndexed { i, _ -> i != idx }
                .mapIndexed { i, s -> s.copy(sceneNumber = i + 1) }
            state.copy(
                scenes = remaining,
                selectedSceneIndex = idx.coerceIn(0, remaining.lastIndex),
                subtitles = buildSubtitles(remaining)
            )
        }
    }

    fun updateSceneTransition(index: Int, transition: TransitionType) {
        _editorState.update { state ->
            val list = state.scenes.toMutableList()
            if (index in list.indices) {
                list[index] = list[index].copy(transition = transition)
            }
            state.copy(scenes = list)
        }
    }

    fun moveSelectedScene(direction: Int) {
        _editorState.update { state ->
            val from = state.selectedSceneIndex
            val to = from + direction
            if (from !in state.scenes.indices || to !in state.scenes.indices) return@update state
            val list = state.scenes.toMutableList()
            val moved = list.removeAt(from)
            list.add(to, moved)
            val renumbered = list.mapIndexed { i, s -> s.copy(sceneNumber = i + 1) }
            state.copy(
                scenes = renumbered,
                selectedSceneIndex = to,
                subtitles = buildSubtitles(renumbered)
            )
        }
    }

    fun duplicateSelectedScene() {
        _editorState.update { state ->
            val idx = state.selectedSceneIndex
            val list = state.scenes.toMutableList()
            if (idx !in list.indices) return@update state
            val copy = list[idx].copy(
                id = "dup_${System.currentTimeMillis()}",
                title = "${list[idx].title} (Salinan)"
            )
            list.add(idx + 1, copy)
            val renumbered = list.mapIndexed { i, s -> s.copy(sceneNumber = i + 1) }
            state.copy(
                scenes = renumbered,
                selectedSceneIndex = idx + 1,
                subtitles = buildSubtitles(renumbered)
            )
        }
        _snackbarMessage.value = "Klip berhasil diduplikasi."
    }

    fun updateSelectedSceneDetails(
        title: String,
        narration: String,
        durationSec: Int,
        motion: MotionPreset
    ) {
        _editorState.update { state ->
            val idx = state.selectedSceneIndex
            val list = state.scenes.toMutableList()
            if (idx !in list.indices) return@update state
            list[idx] = list[idx].copy(
                title = title.trim().ifBlank { "Adegan ${idx + 1}" },
                narrationText = narration.trim(),
                durationSec = durationSec.coerceIn(2, 60),
                motionPreset = motion
            )
            state.copy(
                scenes = list,
                subtitles = buildSubtitles(list)
            )
        }
        _snackbarMessage.value = "Detail adegan & subtitle diperbarui."
    }

    fun updateEditorTextOverlay(text: String) {
        _editorState.update { it.copy(textOverlay = text) }
    }

    fun updateEditorTitle(title: String) {
        _editorState.update { it.copy(title = title) }
    }

    fun toggleEditorSubtitles(enabled: Boolean) {
        _editorState.update { it.copy(autoSubtitlesEnabled = enabled) }
    }

    fun updateEditorMusic(track: MusicTrack) {
        _editorState.update { it.copy(musicTrack = track) }
        if (track == MusicTrack.NONE) {
            musicEngine.stop()
        }
    }

    fun updateEditorVolumes(voiceVol: Float, musicVol: Float) {
        val safeMusic = musicVol.coerceIn(0f, 1f)
        musicEngine.updateVolume(safeMusic)
        _editorState.update {
            it.copy(
                voiceVolume = voiceVol.coerceIn(0f, 1f),
                musicVolume = safeMusic
            )
        }
    }

    fun autoOptimizeEditorProject() {
        _editorState.update { state ->
            val rec = SmartPromptDirector.analyzePrompt("${state.title} ${state.prompt}")
            val optimizedScenes = state.scenes.mapIndexed { idx, s ->
                s.copy(
                    motionPreset = SmartPromptDirector.smartMotionForIndex(idx, rec.suggestedStyle),
                    transition = SmartPromptDirector.smartTransitionForIndex(idx, rec.suggestedStyle),
                    narrationText = s.narrationText.ifBlank { "Adegan ${idx + 1}: ${s.title}" }
                )
            }
            state.copy(
                scenes = optimizedScenes,
                subtitles = if (state.subtitles.isNotEmpty()) state.subtitles else buildSubtitles(optimizedScenes),
                autoSubtitlesEnabled = true,
                musicTrack = if (state.musicTrack == MusicTrack.NONE) rec.suggestedMusic else state.musicTrack,
                textOverlay = state.textOverlay.ifBlank { state.title.uppercase().take(24) },
                voiceVolume = if (state.voiceVolume < 0.5f) 0.9f else state.voiceVolume,
                musicVolume = if (state.musicVolume < 0.15f) 0.35f else state.musicVolume
            )
        }
        _snackbarMessage.value = "Smart Optimize diterapkan: transisi, subtitle & audio diseimbangkan!"
    }

    fun applySmartTemplate(template: SmartTemplate) {
        val scenes = listOf(
            StoryScene(
                id = "${template.id}_1",
                sceneNumber = 1,
                title = "Hook: ${template.title}",
                durationSec = (template.durationSec / 3).coerceAtLeast(4),
                visualPrompt = SmartPromptDirector.enhanceVideoPrompt(template.prompt, template.style, template.aspectRatio),
                narrationText = "Memulai kisah: ${template.prompt.take(64)}.",
                characterLockTag = template.characterProfile?.toLockSummary().orEmpty(),
                motionPreset = SmartPromptDirector.smartMotionForIndex(0, template.style),
                transition = TransitionType.FADE,
                drawableKey = template.drawableKey
            ),
            StoryScene(
                id = "${template.id}_2",
                sceneNumber = 2,
                title = "Adegan Inti",
                durationSec = (template.durationSec / 3).coerceAtLeast(4),
                visualPrompt = "Close-up sinematik melanjutkan tema ${template.title}",
                narrationText = "Setiap detail dirancang tajam untuk gaya ${template.style.label}.",
                characterLockTag = template.characterProfile?.toLockSummary().orEmpty(),
                motionPreset = SmartPromptDirector.smartMotionForIndex(1, template.style),
                transition = SmartPromptDirector.smartTransitionForIndex(1, template.style),
                drawableKey = SmartPromptDirector.pickSmartDrawableKey(template.prompt, template.style, 1)
            ),
            StoryScene(
                id = "${template.id}_3",
                sceneNumber = 3,
                title = "Penutup & CTA",
                durationSec = (template.durationSec / 3).coerceAtLeast(4),
                visualPrompt = "Grand finale shot dengan pencahayaan neon dramatis",
                narrationText = "Simpan, bagikan, dan ekspor langsung ke MP4 sekarang!",
                characterLockTag = template.characterProfile?.toLockSummary().orEmpty(),
                motionPreset = SmartPromptDirector.smartMotionForIndex(2, template.style),
                transition = SmartPromptDirector.smartTransitionForIndex(2, template.style),
                drawableKey = SmartPromptDirector.pickSmartDrawableKey(template.prompt, template.style, 2)
            )
        )

        _editorState.value = EditorWorkspaceState(
            projectId = 0L,
            title = template.title,
            modeLabel = "Smart Template • ${template.style.label}",
            prompt = template.prompt,
            style = template.style,
            resolution = template.resolution,
            aspectRatio = template.aspectRatio,
            quality = VideoQuality.HIGH,
            fps = template.fps,
            scenes = scenes,
            selectedSceneIndex = 0,
            subtitles = buildSubtitles(scenes),
            autoSubtitlesEnabled = true,
            textOverlay = template.overlayText,
            voicePreset = template.voice,
            musicTrack = template.music,
            voiceVolume = 0.9f,
            musicVolume = 0.35f,
            characterLockSummary = template.characterProfile?.toLockSummary().orEmpty()
        )
        _snackbarMessage.value = "Template '${template.title}' siap diedit & diekspor!"
    }

    fun duplicateProject(project: ProjectEntity) {
        viewModelScope.launch {
            val copy = project.copy(
                id = 0L,
                title = "${project.title} (Salinan)",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            repository.saveProject(copy)
            _snackbarMessage.value = "Proyek diduplikasi."
        }
    }

    fun updateSubtitleCueText(index: Int, newText: String) {
        _generatedSubtitles.update { list ->
            list.map { if (it.index == index) it.copy(text = newText) else it }
        }
    }

    fun deleteSubtitleCue(index: Int) {
        _generatedSubtitles.update { list ->
            list.filterNot { it.index == index }.mapIndexed { i, cue -> cue.copy(index = i + 1) }
        }
    }

    fun addManualSubtitleCue(text: String) {
        if (text.isBlank()) return
        _generatedSubtitles.update { list ->
            val lastEnd = list.lastOrNull()?.endSec ?: 0f
            list + SubtitleCue(list.size + 1, lastEnd, lastEnd + 4f, text.trim())
        }
    }

    fun updateEditorFormat(
        resolution: VideoResolution? = null,
        aspectRatio: AspectRatioOption? = null,
        fps: VideoFps? = null
    ) {
        _editorState.update {
            it.copy(
                resolution = resolution ?: it.resolution,
                aspectRatio = aspectRatio ?: it.aspectRatio,
                fps = fps ?: it.fps
            )
        }
    }

    fun saveEditorAsProject() {
        val state = _editorState.value
        viewModelScope.launch {
            val entity = ProjectEntity(
                id = state.projectId,
                title = state.title.ifBlank { "Proyek Studio" },
                modeLabel = state.modeLabel,
                prompt = state.prompt,
                styleName = state.style.name,
                resolutionName = state.resolution.name,
                aspectRatioName = state.aspectRatio.name,
                durationSec = state.totalDurationSec,
                fps = state.fps.fps,
                qualityName = state.quality.name,
                scriptText = state.scenes.joinToString("\n") { it.narrationText },
                scenesJson = StudioRepository.serializeScenes(state.scenes),
                subtitlesJson = StudioRepository.serializeSubtitles(state.subtitles),
                characterLockSummary = state.characterLockSummary,
                voicePresetName = state.voicePreset.name,
                musicTrackName = state.musicTrack.name,
                textOverlay = state.textOverlay,
                voiceVolume = state.voiceVolume,
                musicVolume = state.musicVolume,
                thumbnailKey = state.scenes.firstOrNull()?.drawableKey ?: "cyber",
                isDemoProject = true
            )
            val savedId = repository.saveProject(entity)
            _editorState.update { it.copy(projectId = savedId) }
            _snackbarMessage.value = "Proyek '${entity.title}' disimpan secara lokal."
        }
    }

    fun loadProjectIntoEditor(project: ProjectEntity) {
        val scenes = StudioRepository.deserializeScenes(project.scenesJson)
        val subs = StudioRepository.deserializeSubtitles(project.subtitlesJson)
        _editorState.value = EditorWorkspaceState(
            projectId = project.id,
            title = project.title,
            modeLabel = project.modeLabel,
            prompt = project.prompt,
            style = VideoStylePreset.entries.firstOrNull { it.name == project.styleName } ?: VideoStylePreset.CINEMATIC,
            resolution = VideoResolution.entries.firstOrNull { it.name == project.resolutionName } ?: VideoResolution.FHD_1080P,
            aspectRatio = AspectRatioOption.entries.firstOrNull { it.name == project.aspectRatioName } ?: AspectRatioOption.PORTRAIT_9_16,
            quality = VideoQuality.entries.firstOrNull { it.name == project.qualityName } ?: VideoQuality.HIGH,
            fps = VideoFps.entries.firstOrNull { it.fps == project.fps } ?: VideoFps.FPS_30,
            scenes = scenes.ifEmpty { EditorWorkspaceState().scenes },
            selectedSceneIndex = 0,
            subtitles = subs,
            textOverlay = project.textOverlay,
            voicePreset = VoiceCharacter.entries.firstOrNull { it.name == project.voicePresetName } ?: VoiceCharacter.ID_FEMALE,
            musicTrack = MusicTrack.entries.firstOrNull { it.name == project.musicTrackName } ?: MusicTrack.SYNTHWAVE_NEON,
            voiceVolume = project.voiceVolume,
            musicVolume = project.musicVolume,
            characterLockSummary = project.characterLockSummary
        )
    }

    fun deleteProject(id: Long) {
        viewModelScope.launch {
            repository.deleteProject(id)
            _snackbarMessage.value = "Proyek dihapus."
        }
    }

    fun deleteGalleryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteGalleryItem(id)
            _snackbarMessage.value = "Item galeri dihapus."
        }
    }

    fun exportEditorVideoToMp4() {
        val state = _editorState.value
        if (_exportState.value.isExporting) return

        viewModelScope.launch {
            _exportState.value = ExportState(
                isExporting = true,
                progress = 0.05f,
                statusText = "Menyiapkan encoder MP4..."
            )
            val result = VideoExportEngine.exportMp4(
                context = getApplication(),
                projectTitle = state.title,
                scenes = state.scenes,
                subtitles = if (state.autoSubtitlesEnabled) state.subtitles else emptyList(),
                textOverlay = state.textOverlay,
                resolution = state.resolution,
                aspectRatio = state.aspectRatio,
                quality = state.quality,
                fps = state.fps,
                onProgress = { progress, label ->
                    _exportState.update { it.copy(progress = progress, statusText = label) }
                }
            )
            when (result) {
                is ExportResult.Success -> {
                    _exportState.value = ExportState(
                        isExporting = false,
                        progress = 1f,
                        statusText = "Ekspor MP4 berhasil!",
                        exportedFilePath = result.filePath,
                        exportedSizeBytes = result.sizeBytes
                    )
                    repository.saveGalleryItem(
                        GalleryItemEntity(
                            title = state.title,
                            mediaType = "VIDEO",
                            styleLabel = state.style.label,
                            prompt = state.prompt,
                            resolutionLabel = state.resolution.label,
                            aspectRatioLabel = state.aspectRatio.ratioText,
                            durationSec = state.totalDurationSec,
                            filePath = result.filePath,
                            drawableKey = state.scenes.firstOrNull()?.drawableKey ?: "cyber",
                            isDemoGenerated = true
                        )
                    )
                    _snackbarMessage.value = "Video MP4 tersimpan di Galeri Video!"
                }
                is ExportResult.Error -> {
                    _exportState.value = ExportState(
                        isExporting = false,
                        errorMessage = result.message
                    )
                }
            }
        }
    }

    fun clearExportStatus() {
        _exportState.value = ExportState()
    }

    fun updateSettings(newSettings: StudioSettings) {
        viewModelScope.launch {
            repository.updateSettings(newSettings)
            _editorState.update {
                it.copy(
                    resolution = newSettings.defaultResolution,
                    aspectRatio = newSettings.defaultAspectRatio,
                    quality = newSettings.defaultQuality,
                    fps = newSettings.defaultFps,
                    autoSubtitlesEnabled = newSettings.autoSubtitles
                )
            }
            _snackbarMessage.value = "Pengaturan video default disimpan."
        }
    }

    private fun buildSubtitles(scenes: List<StoryScene>): List<SubtitleCue> {
        var cursor = 0f
        return scenes.mapIndexed { idx, scene ->
            val effectiveDur = (scene.durationSec * (scene.trimEndFraction - scene.trimStartFraction)).coerceAtLeast(1f)
            val start = cursor
            val end = cursor + effectiveDur
            cursor = end
            SubtitleCue(idx + 1, start, end, scene.narrationText)
        }
    }

    override fun onCleared() {
        voiceEngine.shutdown()
        musicEngine.stop()
        super.onCleared()
    }
}
