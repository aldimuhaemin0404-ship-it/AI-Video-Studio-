package com.example.engine

import com.example.model.AspectRatioOption
import com.example.model.CharacterConsistencyProfile
import com.example.model.ImageGenStyle
import com.example.model.MotionPreset
import com.example.model.MusicTrack
import com.example.model.StoryScene
import com.example.model.SubtitleCue
import com.example.model.TransitionType
import com.example.model.VideoFps
import com.example.model.VideoResolution
import com.example.model.VideoStylePreset
import com.example.model.VoiceCharacter

data class PromptRecommendation(
    val detectedTheme: String,
    val suggestedStyle: VideoStylePreset,
    val suggestedAspectRatio: AspectRatioOption,
    val suggestedFps: VideoFps,
    val suggestedMusic: MusicTrack,
    val suggestedVoice: VoiceCharacter,
    val suggestedDurationSec: Int,
    val reason: String
)

data class QualityCheckItem(
    val label: String,
    val passed: Boolean,
    val hint: String
)

data class ProjectReadinessReport(
    val score: Int,
    val gradeLabel: String,
    val checks: List<QualityCheckItem>
)

data class SmartTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val prompt: String,
    val style: VideoStylePreset,
    val aspectRatio: AspectRatioOption,
    val resolution: VideoResolution,
    val fps: VideoFps,
    val music: MusicTrack,
    val voice: VoiceCharacter,
    val durationSec: Int,
    val drawableKey: String,
    val overlayText: String,
    val characterProfile: CharacterConsistencyProfile? = null
)

object SmartPromptDirector {

    val quickTemplates: List<SmartTemplate> = listOf(
        SmartTemplate(
            id = "tpl_tiktok_viral",
            title = "TikTok / Shorts Viral",
            subtitle = "Vertikal 9:16 • Cepat & Neon",
            badge = "9:16 • 60 FPS",
            prompt = "5 fakta mengejutkan tentang masa depan teknologi AI dengan visual neon futuristik cepat dan teks tebal",
            style = VideoStylePreset.SHORTS_TIKTOK,
            aspectRatio = AspectRatioOption.PORTRAIT_9_16,
            resolution = VideoResolution.FHD_1080P,
            fps = VideoFps.FPS_60,
            music = MusicTrack.UPBEAT_SPORT,
            voice = VoiceCharacter.ID_FEMALE,
            durationSec = 30,
            drawableKey = "cyber",
            overlayText = "FAKTA AI 2026"
        ),
        SmartTemplate(
            id = "tpl_doc_4k",
            title = "Dokumenter Alam 4K",
            subtitle = "16:9 Sinematik • 24 FPS",
            badge = "4K • 24 FPS",
            prompt = "Keajaiban pegunungan berkabut di bawah cahaya aurora keemasan dengan rekaman drone lambat dan narasi dalam",
            style = VideoStylePreset.DOCUMENTARY,
            aspectRatio = AspectRatioOption.LANDSCAPE_16_9,
            resolution = VideoResolution.UHD_4K,
            fps = VideoFps.FPS_24,
            music = MusicTrack.EPIC_CINEMATIC,
            voice = VoiceCharacter.DOC_DEEP,
            durationSec = 45,
            drawableKey = "nature",
            overlayText = "EARTH CHRONICLES"
        ),
        SmartTemplate(
            id = "tpl_3d_story",
            title = "Cerita Animasi 3D",
            subtitle = "Karakter Konsisten • Fantasi",
            badge = "3D • STORY",
            prompt = "Petualang muda menemukan kota kristal melayang di langit malam dengan dua bulan bercahaya cyan dan ungu",
            style = VideoStylePreset.ANIMATION_3D,
            aspectRatio = AspectRatioOption.LANDSCAPE_16_9,
            resolution = VideoResolution.FHD_1080P,
            fps = VideoFps.FPS_30,
            music = MusicTrack.SYNTHWAVE_NEON,
            voice = VoiceCharacter.ID_MALE,
            durationSec = 30,
            drawableKey = "3d",
            overlayText = "KISAH NOVA 3D",
            characterProfile = CharacterConsistencyProfile(
                characterName = "Nova",
                facialFeatures = "Mata biru bercahaya, ekspresi berani",
                outfit = "Jaket penjelajah futuristik cyan-perak",
                colorPalette = "Obsidian, cyan neon, ungu elektrik"
            )
        ),
        SmartTemplate(
            id = "tpl_product_promo",
            title = "Promosi Produk Pro",
            subtitle = "Iklan Komersial • 1:1 Feed",
            badge = "1:1 • PROMO",
            prompt = "Peluncuran headphone nirkabel futuristik berdesain matte hitam dengan kilau lampu biru neon dan transisi tajam",
            style = VideoStylePreset.PRODUCT_PROMO,
            aspectRatio = AspectRatioOption.SQUARE_1_1,
            resolution = VideoResolution.FHD_1080P,
            fps = VideoFps.FPS_30,
            music = MusicTrack.SYNTHWAVE_NEON,
            voice = VoiceCharacter.EN_MALE,
            durationSec = 20,
            drawableKey = "hero",
            overlayText = "NEW LAUNCH • 2026"
        )
    )

    fun analyzePrompt(rawPrompt: String): PromptRecommendation {
        val text = rawPrompt.lowercase()
        return when {
            containsAny(text, "tiktok", "shorts", "reels", "viral", "vertikal", "fakta", "tips") ->
                PromptRecommendation(
                    detectedTheme = "Konten Pendek Viral",
                    suggestedStyle = VideoStylePreset.SHORTS_TIKTOK,
                    suggestedAspectRatio = AspectRatioOption.PORTRAIT_9_16,
                    suggestedFps = VideoFps.FPS_60,
                    suggestedMusic = MusicTrack.UPBEAT_SPORT,
                    suggestedVoice = VoiceCharacter.ID_FEMALE,
                    suggestedDurationSec = 30,
                    reason = "Format 9:16 60 FPS & musik upbeat paling efektif untuk retensi penonton Shorts/TikTok."
                )

            containsAny(text, "3d", "pixar", "animasi", "kartun", "karakter", "petualang", "fantasi") ->
                PromptRecommendation(
                    detectedTheme = "Animasi 3D & Karakter",
                    suggestedStyle = VideoStylePreset.ANIMATION_3D,
                    suggestedAspectRatio = AspectRatioOption.LANDSCAPE_16_9,
                    suggestedFps = VideoFps.FPS_30,
                    suggestedMusic = MusicTrack.SYNTHWAVE_NEON,
                    suggestedVoice = VoiceCharacter.ID_MALE,
                    suggestedDurationSec = 30,
                    reason = "Mode Animasi 3D mengunci ciri wajah, pakaian, dan warna karakter di setiap adegan."
                )

            containsAny(text, "alam", "gunung", "hutan", "laut", "aurora", "dokumenter", "hewan", "sejarah", "nature") ->
                PromptRecommendation(
                    detectedTheme = "Dokumenter Alam",
                    suggestedStyle = VideoStylePreset.DOCUMENTARY,
                    suggestedAspectRatio = AspectRatioOption.LANDSCAPE_16_9,
                    suggestedFps = VideoFps.FPS_24,
                    suggestedMusic = MusicTrack.EPIC_CINEMATIC,
                    suggestedVoice = VoiceCharacter.DOC_DEEP,
                    suggestedDurationSec = 45,
                    reason = "Rasio 16:9 24 FPS dengan narator dalam memberikan nuansa dokumenter bioskop."
                )

            containsAny(text, "olahraga", "sport", "lari", "sepak bola", "gym", "balap", "aksi") ->
                PromptRecommendation(
                    detectedTheme = "Aksi & Olahraga",
                    suggestedStyle = VideoStylePreset.SPORTS,
                    suggestedAspectRatio = AspectRatioOption.PORTRAIT_9_16,
                    suggestedFps = VideoFps.FPS_60,
                    suggestedMusic = MusicTrack.UPBEAT_SPORT,
                    suggestedVoice = VoiceCharacter.EN_MALE,
                    suggestedDurationSec = 25,
                    reason = "Frame rate tinggi 60 FPS menjaga detail gerakan cepat tetap tajam."
                )

            containsAny(text, "produk", "iklan", "promo", "jual", "brand", "diskon", "review", "unboxing") ->
                PromptRecommendation(
                    detectedTheme = "Promosi Produk",
                    suggestedStyle = VideoStylePreset.PRODUCT_PROMO,
                    suggestedAspectRatio = AspectRatioOption.SQUARE_1_1,
                    suggestedFps = VideoFps.FPS_30,
                    suggestedMusic = MusicTrack.SYNTHWAVE_NEON,
                    suggestedVoice = VoiceCharacter.ID_FEMALE,
                    suggestedDurationSec = 20,
                    reason = "Rasio 1:1 fleksibel untuk feed sosial media dengan fokus visual produk di tengah."
                )

            containsAny(text, "anime", "manga", "ghibli", "shonen", "jepang") ->
                PromptRecommendation(
                    detectedTheme = "Anime Sinematik",
                    suggestedStyle = VideoStylePreset.ANIME,
                    suggestedAspectRatio = AspectRatioOption.LANDSCAPE_16_9,
                    suggestedFps = VideoFps.FPS_24,
                    suggestedMusic = MusicTrack.EPIC_CINEMATIC,
                    suggestedVoice = VoiceCharacter.ID_FEMALE,
                    suggestedDurationSec = 30,
                    reason = "Gaya Anime dengan pencahayaan dramatis 24 FPS menonjolkan nuansa cerita dan warna vibran."
                )

            containsAny(text, "film", "bioskop", "drama", "layar lebar", "thriller") ->
                PromptRecommendation(
                    detectedTheme = "Film Profesional",
                    suggestedStyle = VideoStylePreset.PRO_FILM,
                    suggestedAspectRatio = AspectRatioOption.LANDSCAPE_16_9,
                    suggestedFps = VideoFps.FPS_24,
                    suggestedMusic = MusicTrack.EPIC_CINEMATIC,
                    suggestedVoice = VoiceCharacter.DOC_DEEP,
                    suggestedDurationSec = 45,
                    reason = "Format layar lebar 16:9 24 FPS menciptakan ritme visual setara film profesional."
                )

            else ->
                PromptRecommendation(
                    detectedTheme = "Sinematik Futuristik",
                    suggestedStyle = VideoStylePreset.CINEMATIC,
                    suggestedAspectRatio = AspectRatioOption.LANDSCAPE_16_9,
                    suggestedFps = VideoFps.FPS_24,
                    suggestedMusic = MusicTrack.SYNTHWAVE_NEON,
                    suggestedVoice = VoiceCharacter.ID_FEMALE,
                    suggestedDurationSec = 30,
                    reason = "24 FPS dan pencahayaan sinematik neon menghasilkan atmosfer film modern."
                )
        }
    }

    fun enhanceVideoPrompt(rawPrompt: String, style: VideoStylePreset, aspect: AspectRatioOption): String {
        val base = rawPrompt.trim().ifBlank { "Seekor elang terbang di atas pegunungan saat matahari terbit" }
        if (base.contains("anamorphic", ignoreCase = true) || base.contains("pencahayaan volumetrik", ignoreCase = true)) {
            return base
        }
        val styleSuffix = when (style) {
            VideoStylePreset.CINEMATIC -> "lensa anamorphic 35mm, pencahayaan volumetrik dramatis, depth of field sinematik, color grading teal-magenta"
            VideoStylePreset.ANIMATION_3D -> "render 3D bergaya studio modern, subsurface scattering halus, rim lighting cyan-ungu, ekspresi karakter hidup"
            VideoStylePreset.DOCUMENTARY -> "rekaman udara drone 4K ultra-realistis, cahaya golden hour alami, tekstur tajam, komposisi dokumenter"
            VideoStylePreset.ANIME -> "gaya anime Jepang modern kualitas bioskop, cel-shading halus, partikel cahaya dramatis, ekspresi dinamis"
            VideoStylePreset.PRO_FILM -> "sinematografi layar lebar 35mm, color grading film profesional, pencahayaan natural kontras dalam, gerakan kamera stabil"
            VideoStylePreset.PRODUCT_PROMO -> "studio lighting refleksi glossy, macro hero shot, latar gelap minimal dengan aksen neon halus"
            VideoStylePreset.SPORTS -> "shutter speed cepat, dynamic tracking shot, kontras tinggi, partikel gerak energik"
            VideoStylePreset.SHORTS_TIKTOK -> "hook visual 3 detik pertama, framing vertikal dinamis ${aspect.ratioText}, pacing cepat, warna kontras tajam"
        }
        return "$base, $styleSuffix, ultra detail, transisi mulus"
    }

    fun buildStructuredV4Prompt(
        idea: String,
        style: VideoStylePreset,
        aspect: AspectRatioOption,
        durationSec: Int,
        character: CharacterConsistencyProfile? = null
    ): String {
        val cleanIdea = idea.trim().ifBlank { "Seekor elang terbang di atas pegunungan saat matahari terbit" }
        val durationLabel = if (durationSec >= 60) "${durationSec / 60} menit ${if (durationSec % 60 > 0) "${durationSec % 60} detik" else ""}".trim() else "$durationSec detik"
        val characterSection = character?.toLockSummary()?.takeIf { it.isNotBlank() }?.let {
            "\n\nKONSISTENSI KARAKTER:\n$it"
        }.orEmpty()
        return """BUAT VIDEO AI PROFESIONAL

IDE CERITA:
$cleanIdea

GAYA VISUAL:
${style.label}, detail tinggi, pencahayaan profesional, gerakan kamera sinematik.$characterSection

RASIO:
${aspect.label}

DURASI:
$durationLabel

ARAHAN:
Buat alur visual yang menarik, transisi halus, komposisi seimbang, warna konsisten, dan kualitas gambar terbaik yang didukung layanan render.

AUDIO:
Tambahkan musik latar yang sesuai dan narasi berbahasa Indonesia bila diperlukan.

NEGATIVE PROMPT:
Hindari gambar buram, distorsi, objek ganda, gerakan patah-patah, dan perubahan karakter yang tidak konsisten."""
    }

    fun buildQuickStoryboardText(story: String): String {
        val clean = story.trim().ifBlank { "Seorang penjelajah menemukan portal cahaya di puncak gunung berkabut." }
        val sentences = clean.split(Regex("[.!?]+")).map { it.trim() }.filter { it.isNotEmpty() }
        val scenes = if (sentences.isEmpty()) listOf(clean) else sentences
        return scenes.mapIndexed { idx, line ->
            "ADEGAN ${idx + 1}\n$line\nVisual: $line\nKamera: cinematic slow movement\n"
        }.joinToString("\n")
    }

    fun enhanceImagePrompt(rawPrompt: String, style: ImageGenStyle): String {
        val base = rawPrompt.trim().ifBlank { "Potret futuristik dengan pencahayaan neon" }
        if (base.contains("global illumination", ignoreCase = true)) return base
        val suffix = when (style) {
            ImageGenStyle.REALISTIC_4K -> "fotorealistis 4K, global illumination, lensa 85mm f/1.4, tekstur mikro tajam"
            ImageGenStyle.CHARACTER_3D -> "model karakter 3D Pixar-inspired, global illumination, rim light cyan, material halus"
            ImageGenStyle.CARTOON -> "ilustrasi kartun modern garis bersih, cel shading vibrant, ekspresi dinamis"
            ImageGenStyle.LANDSCAPE -> "pemandangan epik wide-angle, kabut atmosferik, komposisi rule of thirds"
            ImageGenStyle.YOUTUBE_THUMBNAIL -> "komposisi thumbnail kontras tinggi, subjek ekspresif menonjol, ruang kosong untuk teks judul"
        }
        return "$base, $suffix, kualitas studio profesional"
    }

    fun pickSmartDrawableKey(prompt: String, style: VideoStylePreset, index: Int): String {
        val lower = prompt.lowercase()
        val primary = when {
            containsAny(lower, "alam", "gunung", "hutan", "aurora", "pantai", "laut", "nature") -> "nature"
            containsAny(lower, "3d", "karakter", "kristal", "bulan", "fantasi", "robot", "kartun") -> "3d"
            containsAny(lower, "produk", "studio", "prism", "kamera", "logo", "promo", "iklan") -> "hero"
            style == VideoStylePreset.ANIMATION_3D -> "3d"
            style == VideoStylePreset.DOCUMENTARY -> "nature"
            style == VideoStylePreset.PRODUCT_PROMO -> "hero"
            else -> "cyber"
        }
        val pool = listOf(primary, "cyber", "3d", "nature", "hero").distinct()
        return pool[index % pool.size]
    }

    fun evaluateProjectReadiness(
        scenes: List<StoryScene>,
        subtitles: List<SubtitleCue>,
        autoSubtitlesEnabled: Boolean,
        musicTrack: MusicTrack,
        textOverlay: String,
        voiceVolume: Float,
        totalDurationSec: Int
    ): ProjectReadinessReport {
        val hasMultiScenes = scenes.size >= 2
        val hasSubtitles = autoSubtitlesEnabled && subtitles.isNotEmpty()
        val hasNarration = scenes.any { it.narrationText.isNotBlank() } && voiceVolume >= 0.2f
        val hasMusic = musicTrack != MusicTrack.NONE
        val hasOverlay = textOverlay.isNotBlank()
        val optimalDuration = totalDurationSec in 10..180
        val hasVariedTransitions = scenes.map { it.transition }.distinct().size >= 2 || scenes.size <= 1

        val checks = listOf(
            QualityCheckItem("Multi-adegan (${scenes.size} klip)", hasMultiScenes, "Tambahkan minimal 2 klip agar pacing dinamis"),
            QualityCheckItem("Narasi suara aktif", hasNarration, "Isi narasi & pastikan volume suara >= 20%"),
            QualityCheckItem("Subtitle otomatis aktif", hasSubtitles, "Aktifkan subtitle untuk meningkatkan retensi 40%"),
            QualityCheckItem("Musik latar dipilih", hasMusic, "Pilih track musik latar sesuai suasana video"),
            QualityCheckItem("Judul / watermark overlay", hasOverlay, "Tambahkan teks judul agar branding kuat"),
            QualityCheckItem("Transisi bervariasi", hasVariedTransitions, "Gunakan variasi transisi antar adegan"),
            QualityCheckItem("Durasi ideal (${totalDurationSec}d)", optimalDuration, "Target ideal 10 detik hingga 3 menit")
        )

        val passedCount = checks.count { it.passed }
        val score = ((passedCount.toFloat() / checks.size.toFloat()) * 100f).toInt()
        val grade = when {
            score >= 90 -> "Siap Tayang Pro"
            score >= 70 -> "Hampir Sempurna"
            score >= 50 -> "Perlu Sentuhan"
            else -> "Draf Awal"
        }

        return ProjectReadinessReport(score = score, gradeLabel = grade, checks = checks)
    }

    fun smartMotionForIndex(index: Int, style: VideoStylePreset): MotionPreset {
        return when (style) {
            VideoStylePreset.SPORTS, VideoStylePreset.SHORTS_TIKTOK ->
                if (index % 2 == 0) MotionPreset.PULSE_NEON else MotionPreset.ZOOM_IN
            VideoStylePreset.DOCUMENTARY, VideoStylePreset.PRO_FILM ->
                if (index % 2 == 0) MotionPreset.PAN_RIGHT else MotionPreset.ZOOM_IN
            VideoStylePreset.ANIMATION_3D, VideoStylePreset.ANIME ->
                if (index % 2 == 0) MotionPreset.ORBIT_3D else MotionPreset.PAN_RIGHT
            else -> MotionPreset.entries[index % MotionPreset.entries.size]
        }
    }

    fun smartTransitionForIndex(index: Int, style: VideoStylePreset): TransitionType {
        return when (style) {
            VideoStylePreset.DOCUMENTARY, VideoStylePreset.PRO_FILM -> TransitionType.FADE
            VideoStylePreset.SPORTS -> if (index % 2 == 0) TransitionType.ZOOM_IN else TransitionType.SLIDE_LEFT
            VideoStylePreset.SHORTS_TIKTOK, VideoStylePreset.ANIME -> if (index % 2 == 0) TransitionType.GLITCH_CUT else TransitionType.ZOOM_IN
            else -> TransitionType.entries[index % TransitionType.entries.size]
        }
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { text.contains(it) }
    }
}
