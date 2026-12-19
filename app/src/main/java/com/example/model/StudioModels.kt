package com.example.model

import androidx.annotation.DrawableRes
import com.example.R

enum class StudioDestination(val route: String, val label: String) {
    HOME("home", "Beranda"),
    CREATE_HUB("create_hub", "Studio AI"),
    TEXT_TO_VIDEO("text_to_video", "Text to Video"),
    IMAGE_TO_VIDEO("image_to_video", "Image to Video"),
    ANIMATION_3D("animation_3d", "Animation 3D"),
    CINEMATIC_STORY("cinematic_story", "Cinematic & Story"),
    SCRIPT_WRITER("script_writer", "Script Writer"),
    VOICE_GENERATOR("voice_generator", "Voice Generator"),
    VIDEO_EDITOR("video_editor", "Video Editor"),
    SUBTITLE_GENERATOR("subtitle_generator", "Subtitle AI"),
    IMAGE_GENERATOR("image_generator", "Image AI"),
    MY_PROJECTS("my_projects", "Proyek Saya"),
    VIDEO_GALLERY("video_gallery", "Galeri"),
    SETTINGS("settings", "Setelan")
}

enum class VideoResolution(val label: String, val widthPx: Int, val heightPx: Int) {
    HD_720P("720p HD", 1280, 720),
    FHD_1080P("1080p Full HD", 1920, 1080),
    UHD_4K("4K Ultra HD", 3840, 2160)
}

enum class AspectRatioOption(val label: String, val ratioFloat: Float, val ratioText: String) {
    LANDSCAPE_16_9("16:9 YouTube", 16f / 9f, "16:9"),
    PORTRAIT_9_16("9:16 Shorts/TikTok", 9f / 16f, "9:16"),
    SQUARE_1_1("1:1 Reels/Feed", 1f, "1:1")
}

enum class VideoQuality(val label: String, val bitrateMbps: Int) {
    STANDARD("Standar (Hemat Kuota)", 4),
    HIGH("Tinggi (Direkomendasikan)", 8),
    ULTRA_CINEMATIC("Ultra Sinematik", 16)
}

enum class VideoFps(val fps: Int, val label: String) {
    FPS_24(24, "24 FPS (Film)"),
    FPS_30(30, "30 FPS (Standar)"),
    FPS_60(60, "60 FPS (Mulus)")
}

enum class VideoStylePreset(val label: String, val description: String) {
    CINEMATIC("Cinematic Realistic", "Pencahayaan dramatis & lensa anamorfik"),
    ANIMATION_3D("Animasi 3D", "Karakter 3D bergaya studio animasi"),
    DOCUMENTARY("Dokumenter Alam", "Visual alam & narasi informatif 4K"),
    ANIME("Anime", "Visual anime Jepang modern yang dinamis"),
    PRO_FILM("Film Profesional", "Sinematografi film layar lebar 35mm"),
    PRODUCT_PROMO("Promosi Produk", "Sorotan komersial modern & dinamis"),
    SPORTS("Olahraga", "Aksi cepat, high-contrast & energik"),
    SHORTS_TIKTOK("YouTube Shorts / TikTok", "Pacing cepat vertikal 9:16 viral")
}

enum class ImageGenStyle(val label: String) {
    REALISTIC_4K("Realistis 4K"),
    CHARACTER_3D("Karakter 3D"),
    CARTOON("Kartun Modern"),
    LANDSCAPE("Pemandangan Epik"),
    YOUTUBE_THUMBNAIL("Thumbnail YouTube")
}

enum class MotionPreset(val label: String) {
    ZOOM_IN("Zoom In Sinematik"),
    PAN_RIGHT("Pan Kiri ke Kanan"),
    ORBIT_3D("Orbit 3D Parallax"),
    PULSE_NEON("Pulse Dinamis")
}

enum class TransitionType(val label: String) {
    FADE("Cross Fade"),
    SLIDE_LEFT("Slide Halus"),
    ZOOM_IN("Zoom Cut"),
    GLITCH_CUT("Cyber Glitch")
}

enum class MusicTrack(val label: String, val mood: String) {
    NONE("Tanpa Musik", "Hanya narasi suara"),
    SYNTHWAVE_NEON("Synthwave Neon", "Futuristik & elektronik"),
    EPIC_CINEMATIC("Epic Sinematik", "Orkestra & dramatis"),
    LOFI_CHILL("Lo-Fi Santai", "Lembut & fokus"),
    UPBEAT_SPORT("Upbeat Energi", "Cepat & promosional")
}

enum class VoiceCharacter(
    val label: String,
    val langTag: String,
    val pitch: Float,
    val defaultRate: Float,
    val genderLabel: String
) {
    ID_MALE("Arga (Pria Indonesia)", "id-ID", 0.85f, 1.0f, "Pria • ID"),
    ID_FEMALE("Nadia (Wanita Indonesia)", "id-ID", 1.18f, 1.02f, "Wanita • ID"),
    EN_MALE("Marcus (English Male)", "en-US", 0.82f, 0.98f, "Male • EN"),
    EN_FEMALE("Elena (English Female)", "en-US", 1.16f, 1.03f, "Female • EN"),
    DOC_DEEP("Dokumenter Deep", "id-ID", 0.72f, 0.90f, "Narator Dalam")
}

data class CharacterConsistencyProfile(
    val characterName: String = "",
    val facialFeatures: String = "",
    val outfit: String = "",
    val colorPalette: String = ""
) {
    fun toLockSummary(): String {
        if (characterName.isBlank() && outfit.isBlank()) return ""
        return listOfNotNull(
            characterName.takeIf { it.isNotBlank() }?.let { "Karakter: $it" },
            facialFeatures.takeIf { it.isNotBlank() }?.let { "Wajah: $it" },
            outfit.takeIf { it.isNotBlank() }?.let { "Pakaian: $it" },
            colorPalette.takeIf { it.isNotBlank() }?.let { "Palet: $it" }
        ).joinToString(" | ")
    }
}

data class StoryScene(
    val id: String,
    val sceneNumber: Int,
    val title: String,
    val durationSec: Int,
    val visualPrompt: String,
    val narrationText: String,
    val characterLockTag: String = "",
    val motionPreset: MotionPreset = MotionPreset.ZOOM_IN,
    val transition: TransitionType = TransitionType.FADE,
    val drawableKey: String = "cyber",
    val localImageUri: String? = null,
    val trimStartFraction: Float = 0f,
    val trimEndFraction: Float = 1f
)

data class SubtitleCue(
    val index: Int,
    val startSec: Float,
    val endSec: Float,
    val text: String
)

data class GeneratedScript(
    val title: String,
    val hook: String,
    val body: String,
    val callToAction: String,
    val fullNarration: String,
    val isDemoOutput: Boolean = true
)

data class StoryPipelineResult(
    val title: String,
    val script: GeneratedScript,
    val scenes: List<StoryScene>,
    val subtitles: List<SubtitleCue>,
    val consistencySummary: String,
    val isDemoOutput: Boolean = true
)

data class GeneratedImageAsset(
    val title: String,
    val prompt: String,
    val style: ImageGenStyle,
    val aspectRatio: AspectRatioOption,
    val savedFilePath: String?,
    val drawableKey: String,
    val isDemoOutput: Boolean = true
)

data class StudioSettings(
    val studioName: String = "AI VIDEO STUDIO V4",
    val defaultResolution: VideoResolution = VideoResolution.FHD_1080P,
    val defaultAspectRatio: AspectRatioOption = AspectRatioOption.PORTRAIT_9_16,
    val defaultDurationSec: Int = 30,
    val defaultQuality: VideoQuality = VideoQuality.HIGH,
    val defaultFps: VideoFps = VideoFps.FPS_30,
    val autoSubtitles: Boolean = true
)

@DrawableRes
fun resolveSceneDrawable(key: String): Int = when (key) {
    "3d" -> R.drawable.img_scene_3d
    "nature" -> R.drawable.img_scene_nature
    "hero" -> R.drawable.img_studio_hero
    else -> R.drawable.img_scene_cyber
}
