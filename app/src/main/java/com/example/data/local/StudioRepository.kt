package com.example.data.local

import com.example.model.AspectRatioOption
import com.example.model.MotionPreset
import com.example.model.MusicTrack
import com.example.model.StoryScene
import com.example.model.StudioSettings
import com.example.model.SubtitleCue
import com.example.model.TransitionType
import com.example.model.VideoFps
import com.example.model.VideoQuality
import com.example.model.VideoResolution
import com.example.model.VideoStylePreset
import com.example.model.VoiceCharacter
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class StudioRepository(
    private val dao: StudioDao,
    private val settingsDataStore: SettingsDataStore
) {
    val projectsFlow: Flow<List<ProjectEntity>> = dao.observeProjects()
    val galleryFlow: Flow<List<GalleryItemEntity>> = dao.observeGalleryItems()
    val settingsFlow: Flow<StudioSettings> = settingsDataStore.settingsFlow

    suspend fun ensureStarterProjectsIfEmpty() {
        if (dao.getProjectCount() > 0) return

        val cyberScenes = listOf(
            StoryScene(
                id = "s1",
                sceneNumber = 1,
                title = "Pembuka Kota Neon",
                durationSec = 5,
                visualPrompt = "Wide establishing shot jalanan Tokyo neon hujan malam hari",
                narrationText = "Di balik hujan neon kota masa depan, setiap piksel menyimpan cerita.",
                motionPreset = MotionPreset.ZOOM_IN,
                transition = TransitionType.FADE,
                drawableKey = "cyber"
            ),
            StoryScene(
                id = "s2",
                sceneNumber = 2,
                title = "Eksplorasi Horizon 3D",
                durationSec = 5,
                visualPrompt = "Karakter penjelajah 3D di tebing kristal menatap dua bulan",
                narrationText = "Imajinasi tanpa batas kini bisa divisualisasikan dalam hitungan detik.",
                motionPreset = MotionPreset.ORBIT_3D,
                transition = TransitionType.SLIDE_LEFT,
                drawableKey = "3d"
            ),
            StoryScene(
                id = "s3",
                sceneNumber = 3,
                title = "Puncak Aurora",
                durationSec = 5,
                visualPrompt = "Rekaman udara pegunungan berkabut dengan aurora emas",
                narrationText = "Buat karya sinematik Anda bersama AI Video Studio V3.",
                motionPreset = MotionPreset.PAN_RIGHT,
                transition = TransitionType.ZOOM_IN,
                drawableKey = "nature"
            )
        )

        val cyberSubs = listOf(
            SubtitleCue(1, 0f, 5f, "Di balik hujan neon kota masa depan, setiap piksel menyimpan cerita."),
            SubtitleCue(2, 5f, 10f, "Imajinasi tanpa batas kini bisa divisualisasikan dalam hitungan detik."),
            SubtitleCue(3, 10f, 15f, "Buat karya sinematik Anda bersama AI Video Studio V3.")
        )

        dao.insertProject(
            ProjectEntity(
                title = "[Template] Neon Future Cinema",
                modeLabel = "AI Text to Video",
                prompt = "Film pendek futuristik kota neon Tokyo berlanjut ke petualangan luar angkasa dan alam aurora.",
                styleName = VideoStylePreset.CINEMATIC.name,
                resolutionName = VideoResolution.FHD_1080P.name,
                aspectRatioName = AspectRatioOption.LANDSCAPE_16_9.name,
                durationSec = 15,
                fps = VideoFps.FPS_30.fps,
                qualityName = VideoQuality.HIGH.name,
                scriptText = cyberScenes.joinToString("\n") { it.narrationText },
                scenesJson = serializeScenes(cyberScenes),
                subtitlesJson = serializeSubtitles(cyberSubs),
                characterLockSummary = "Karakter: Nova | Pakaian: Jaket Cyber Cyan-Ungu",
                voicePresetName = VoiceCharacter.ID_FEMALE.name,
                musicTrackName = MusicTrack.SYNTHWAVE_NEON.name,
                textOverlay = "AI VIDEO STUDIO V3",
                voiceVolume = 0.9f,
                musicVolume = 0.35f,
                thumbnailKey = "cyber",
                isDemoProject = true
            )
        )

        dao.insertGalleryItem(
            GalleryItemEntity(
                title = "[Template] Neon Tokyo 4K Frame",
                mediaType = "IMAGE",
                styleLabel = "Realistis 4K",
                prompt = "Cinematic neon Tokyo night street in rain with cyan reflections",
                resolutionLabel = "1920x1080",
                aspectRatioLabel = "16:9",
                durationSec = 0,
                filePath = null,
                drawableKey = "cyber",
                isDemoGenerated = true
            )
        )

        dao.insertGalleryItem(
            GalleryItemEntity(
                title = "[Template] Eksplorasi 3D Twin Moons",
                mediaType = "VIDEO",
                styleLabel = "Animasi 3D",
                prompt = "3D explorer standing on crystal cliff looking at twin moons",
                resolutionLabel = "1080p",
                aspectRatioLabel = "16:9",
                durationSec = 15,
                filePath = null,
                drawableKey = "3d",
                isDemoGenerated = true
            )
        )
    }

    suspend fun saveProject(project: ProjectEntity): Long {
        return if (project.id == 0L) {
            dao.insertProject(project)
        } else {
            dao.updateProject(project.copy(updatedAt = System.currentTimeMillis()))
            project.id
        }
    }

    suspend fun getProject(id: Long): ProjectEntity? = dao.getProjectById(id)

    suspend fun deleteProject(id: Long) = dao.deleteProjectById(id)

    suspend fun saveGalleryItem(item: GalleryItemEntity): Long = dao.insertGalleryItem(item)

    suspend fun deleteGalleryItem(id: Long) = dao.deleteGalleryItemById(id)

    suspend fun updateSettings(settings: StudioSettings) = settingsDataStore.updateSettings(settings)

    companion object {
        fun serializeScenes(scenes: List<StoryScene>): String {
            val array = JSONArray()
            scenes.forEach { scene ->
                val obj = JSONObject().apply {
                    put("id", scene.id)
                    put("sceneNumber", scene.sceneNumber)
                    put("title", scene.title)
                    put("durationSec", scene.durationSec)
                    put("visualPrompt", scene.visualPrompt)
                    put("narrationText", scene.narrationText)
                    put("characterLockTag", scene.characterLockTag)
                    put("motionPreset", scene.motionPreset.name)
                    put("transition", scene.transition.name)
                    put("drawableKey", scene.drawableKey)
                    put("localImageUri", scene.localImageUri ?: "")
                    put("trimStartFraction", scene.trimStartFraction.toDouble())
                    put("trimEndFraction", scene.trimEndFraction.toDouble())
                }
                array.put(obj)
            }
            return array.toString()
        }

        fun deserializeScenes(json: String): List<StoryScene> {
            if (json.isBlank()) return emptyList()
            return try {
                val array = JSONArray(json)
                (0 until array.length()).map { idx ->
                    val obj = array.getJSONObject(idx)
                    StoryScene(
                        id = obj.optString("id", "scene_$idx"),
                        sceneNumber = obj.optInt("sceneNumber", idx + 1),
                        title = obj.optString("title", "Adegan ${idx + 1}"),
                        durationSec = obj.optInt("durationSec", 5).coerceAtLeast(1),
                        visualPrompt = obj.optString("visualPrompt", ""),
                        narrationText = obj.optString("narrationText", ""),
                        characterLockTag = obj.optString("characterLockTag", ""),
                        motionPreset = MotionPreset.entries.firstOrNull {
                            it.name == obj.optString("motionPreset")
                        } ?: MotionPreset.ZOOM_IN,
                        transition = TransitionType.entries.firstOrNull {
                            it.name == obj.optString("transition")
                        } ?: TransitionType.FADE,
                        drawableKey = obj.optString("drawableKey", "cyber"),
                        localImageUri = obj.optString("localImageUri").takeIf { it.isNotBlank() },
                        trimStartFraction = obj.optDouble("trimStartFraction", 0.0).toFloat(),
                        trimEndFraction = obj.optDouble("trimEndFraction", 1.0).toFloat()
                    )
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

        fun serializeSubtitles(cues: List<SubtitleCue>): String {
            val array = JSONArray()
            cues.forEach { cue ->
                array.put(JSONObject().apply {
                    put("index", cue.index)
                    put("startSec", cue.startSec.toDouble())
                    put("endSec", cue.endSec.toDouble())
                    put("text", cue.text)
                })
            }
            return array.toString()
        }

        fun deserializeSubtitles(json: String): List<SubtitleCue> {
            if (json.isBlank()) return emptyList()
            return try {
                val array = JSONArray(json)
                (0 until array.length()).map { idx ->
                    val obj = array.getJSONObject(idx)
                    SubtitleCue(
                        index = obj.optInt("index", idx + 1),
                        startSec = obj.optDouble("startSec", 0.0).toFloat(),
                        endSec = obj.optDouble("endSec", 3.0).toFloat(),
                        text = obj.optString("text", "")
                    )
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
