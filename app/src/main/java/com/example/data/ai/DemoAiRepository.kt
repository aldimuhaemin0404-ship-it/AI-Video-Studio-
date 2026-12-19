package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.model.AspectRatioOption
import com.example.model.CharacterConsistencyProfile
import com.example.model.GeneratedImageAsset
import com.example.model.GeneratedScript
import com.example.model.ImageGenStyle
import com.example.model.MotionPreset
import com.example.model.StoryPipelineResult
import com.example.model.StoryScene
import com.example.model.SubtitleCue
import com.example.model.TransitionType
import com.example.model.VideoStylePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

class DemoAiRepository(private val context: Context) : AiRepository {
    override val isDemoMode: Boolean = true

    private val demoNotice =
        "Mode Demo Lokal: Respons contoh dibuat secara lokal. Aktifkan Firebase AI Logic untuk generasi Gemini API langsung."

    override suspend fun generateVideoStoryboard(
        prompt: String,
        style: VideoStylePreset,
        aspectRatio: AspectRatioOption,
        durationSec: Int,
        characterProfile: CharacterConsistencyProfile?
    ): AiGenerationResult<List<StoryScene>> = withContext(Dispatchers.Default) {
        if (prompt.isBlank()) {
            return@withContext AiGenerationResult.Error("Prompt tidak boleh kosong.")
        }
        delay(550)

        val sceneCount = when {
            durationSec <= 20 -> 3
            durationSec <= 60 -> 4
            else -> 5
        }
        val perSceneSec = max(3, durationSec / sceneCount)
        val lockSummary = characterProfile?.toLockSummary().orEmpty()
        val drawableCycle = when (style) {
            VideoStylePreset.ANIMATION_3D -> listOf("3d", "cyber", "nature", "hero")
            VideoStylePreset.DOCUMENTARY -> listOf("nature", "cyber", "3d", "hero")
            else -> listOf("cyber", "hero", "3d", "nature")
        }

        val cleanPrompt = prompt.trim()
        val enhancedPrompt = com.example.engine.SmartPromptDirector.enhanceVideoPrompt(cleanPrompt, style, aspectRatio)
        val scenes = (1..sceneCount).map { index ->
            val motion = com.example.engine.SmartPromptDirector.smartMotionForIndex(index - 1, style)
            val transition = com.example.engine.SmartPromptDirector.smartTransitionForIndex(index - 1, style)
            val key = com.example.engine.SmartPromptDirector.pickSmartDrawableKey(cleanPrompt, style, index - 1)
            val consistencyClause = if (lockSummary.isNotBlank()) " [$lockSummary]" else ""

            val roleTitle = when (index) {
                1 -> "Hook Pembuka"
                sceneCount -> "Klimaks & Penutup"
                else -> "Pengembangan Adegan $index"
            }

            val narration = when (index) {
                1 -> "Selamat datang dalam kisah visual: ${cleanPrompt.take(70)}."
                sceneCount -> "Inilah puncak visual bergaya ${style.label} dalam format ${aspectRatio.ratioText}."
                else -> "Adegan $index menyoroti detail utama dengan atmosfer ${style.label.lowercase()}."
            }

            StoryScene(
                id = "demo_${System.currentTimeMillis()}_$index",
                sceneNumber = index,
                title = roleTitle,
                durationSec = perSceneSec,
                visualPrompt = "Shot $index: $enhancedPrompt$consistencyClause",
                narrationText = narration,
                characterLockTag = lockSummary,
                motionPreset = motion,
                transition = transition,
                drawableKey = key
            )
        }

        AiGenerationResult.Success(scenes, demoNotice)
    }

    override suspend fun generateStoryToVideoPipeline(
        story: String,
        characterProfile: CharacterConsistencyProfile,
        style: VideoStylePreset,
        durationSec: Int,
        onStepProgress: (stepIndex: Int, stepLabel: String) -> Unit
    ): AiGenerationResult<StoryPipelineResult> = withContext(Dispatchers.Default) {
        if (story.isBlank()) {
            return@withContext AiGenerationResult.Error("Masukkan alur cerita terlebih dahulu.")
        }

        val steps = listOf(
            "1/7 Menganalisis ide cerita...",
            "2/7 Menyusun naskah & struktur narasi...",
            "3/7 Membagi cerita menjadi adegan sinematik...",
            "4/7 Mengunci konsistensi karakter & prompt gambar...",
            "5/7 Menyiapkan visual setiap adegan...",
            "6/7 Menyelaraskan narasi & musik latar...",
            "7/7 Merangkai timeline video akhir..."
        )

        steps.forEachIndexed { idx, label ->
            onStepProgress(idx + 1, label)
            delay(260)
        }

        val sentences = story.split(Regex("[.!?\\n]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf(story.trim()) }

        val targetScenes = min(5, max(3, sentences.size))
        val perSceneSec = max(4, durationSec / targetScenes)
        val lockSummary = characterProfile.toLockSummary()
            .ifBlank { "Karakter Utama Konsisten • Gaya ${style.label} • Palet Cyan-Ungu" }

        val drawables = listOf("3d", "cyber", "nature", "hero", "3d")
        val scenes = (0 until targetScenes).map { i ->
            val excerpt = sentences[i % sentences.size]
            val key = if (style == VideoStylePreset.ANIMATION_3D) {
                if (i % 2 == 0) "3d" else "hero"
            } else {
                drawables[i % drawables.size]
            }
            StoryScene(
                id = "story_${System.currentTimeMillis()}_$i",
                sceneNumber = i + 1,
                title = "Adegan ${i + 1}: ${excerpt.take(24)}${if (excerpt.length > 24) "..." else ""}",
                durationSec = perSceneSec,
                visualPrompt = "Consistent character ($lockSummary), ${style.label}, scene ${i + 1}: $excerpt",
                narrationText = excerpt,
                characterLockTag = lockSummary,
                motionPreset = MotionPreset.entries[i % MotionPreset.entries.size],
                transition = TransitionType.entries[i % TransitionType.entries.size],
                drawableKey = key
            )
        }

        val fullNarration = scenes.joinToString("\n") { it.narrationText }
        val script = GeneratedScript(
            title = "Cerita AI: ${story.trim().take(28)}",
            hook = "[Mode Demo] ${scenes.first().narrationText}",
            body = scenes.drop(1).dropLast(1).joinToString("\n\n") { it.narrationText }
                .ifBlank { scenes.first().narrationText },
            callToAction = "[Mode Demo] ${scenes.last().narrationText}",
            fullNarration = fullNarration,
            isDemoOutput = true
        )

        val subtitles = buildSubtitlesFromScenes(scenes)

        AiGenerationResult.Success(
            StoryPipelineResult(
                title = script.title,
                script = script,
                scenes = scenes,
                subtitles = subtitles,
                consistencySummary = lockSummary,
                isDemoOutput = true
            ),
            demoNotice
        )
    }

    override suspend fun generateScript(
        topic: String,
        platform: String,
        tone: String,
        language: String,
        durationSec: Int
    ): AiGenerationResult<GeneratedScript> = withContext(Dispatchers.Default) {
        if (topic.isBlank()) {
            return@withContext AiGenerationResult.Error("Topik naskah tidak boleh kosong.")
        }
        delay(450)

        val isEnglish = language.contains("English", ignoreCase = true)
        val hook = if (isEnglish) {
            "[Demo Sample] Stop scrolling! Have you wondered how $topic is transforming everything in ${durationSec}s?"
        } else {
            "[Sampel Demo] Tahukah Anda bagaimana $topic bisa mengubah cara kita berkarya hanya dalam $durationSec detik?"
        }

        val body = if (isEnglish) {
            "[Demo Sample - $platform • $tone]\nScene 1: Introduce $topic with dynamic neon visuals and bold pacing.\nScene 2: Show 3 core breakthroughs that make $topic stand out immediately.\nScene 3: Close with an unforgettable cinematic reveal."
        } else {
            "[Sampel Demo - $platform • Nada $tone]\nAdegan 1: Mulai dengan visual dramatis tentang $topic untuk menarik perhatian dalam 3 detik pertama.\nAdegan 2: Jelaskan poin utama secara ringkas dan padat sesuai ritme $platform.\nAdegan 3: Tampilkan hasil akhir yang memukau dengan transisi sinematik."
        }

        val cta = if (isEnglish) {
            "[Demo Sample] Save this project and render your final video in AI Video Studio V3!"
        } else {
            "[Sampel Demo] Simpan proyek ini dan lanjutkan ke Editor Video untuk ekspor MP4 sekarang!"
        }

        AiGenerationResult.Success(
            GeneratedScript(
                title = "Naskah $platform: ${topic.trim().take(32)}",
                hook = hook,
                body = body,
                callToAction = cta,
                fullNarration = "$hook\n\n$body\n\n$cta",
                isDemoOutput = true
            ),
            demoNotice
        )
    }

    override suspend fun generateImageAsset(
        prompt: String,
        style: ImageGenStyle,
        aspectRatio: AspectRatioOption
    ): AiGenerationResult<GeneratedImageAsset> = withContext(Dispatchers.IO) {
        if (prompt.isBlank()) {
            return@withContext AiGenerationResult.Error("Prompt gambar tidak boleh kosong.")
        }
        delay(600)

        val drawableKey = when (style) {
            ImageGenStyle.CHARACTER_3D, ImageGenStyle.CARTOON -> "3d"
            ImageGenStyle.LANDSCAPE -> "nature"
            ImageGenStyle.YOUTUBE_THUMBNAIL -> "hero"
            ImageGenStyle.REALISTIC_4K -> "cyber"
        }

        val savedPath = renderDemoPreviewBitmapToFile(prompt.trim(), style, aspectRatio)
        AiGenerationResult.Success(
            GeneratedImageAsset(
                title = "${style.label}: ${prompt.trim().take(24)}",
                prompt = prompt.trim(),
                style = style,
                aspectRatio = aspectRatio,
                savedFilePath = savedPath,
                drawableKey = drawableKey,
                isDemoOutput = true
            ),
            demoNotice
        )
    }

    override suspend fun generateSubtitles(
        script: String,
        totalDurationSec: Int
    ): AiGenerationResult<List<SubtitleCue>> = withContext(Dispatchers.Default) {
        if (script.isBlank()) {
            return@withContext AiGenerationResult.Error("Teks naskah kosong. Masukkan teks untuk membuat subtitle.")
        }
        delay(300)

        val chunks = script.split(Regex("[.!?\\n]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf(script.trim()) }

        val duration = totalDurationSec.coerceAtLeast(chunks.size * 2).toFloat()
        val slice = duration / chunks.size
        val cues = chunks.mapIndexed { idx, line ->
            SubtitleCue(
                index = idx + 1,
                startSec = idx * slice,
                endSec = (idx + 1) * slice,
                text = line.take(90)
            )
        }
        AiGenerationResult.Success(cues, demoNotice)
    }

    private fun buildSubtitlesFromScenes(scenes: List<StoryScene>): List<SubtitleCue> {
        var cursor = 0f
        return scenes.mapIndexed { idx, scene ->
            val start = cursor
            val end = cursor + scene.durationSec
            cursor = end
            SubtitleCue(
                index = idx + 1,
                startSec = start,
                endSec = end,
                text = scene.narrationText.take(90)
            )
        }
    }

    private fun renderDemoPreviewBitmapToFile(
        prompt: String,
        style: ImageGenStyle,
        aspectRatio: AspectRatioOption
    ): String? {
        return try {
            val (width, height) = when (aspectRatio) {
                AspectRatioOption.LANDSCAPE_16_9 -> 960 to 540
                AspectRatioOption.PORTRAIT_9_16 -> 540 to 960
                AspectRatioOption.SQUARE_1_1 -> 720 to 720
            }
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val (c1, c2, accent) = when (style) {
                ImageGenStyle.REALISTIC_4K -> Triple(0xFF070B1A.toInt(), 0xFF0B2A4A.toInt(), 0xFF00E5FF.toInt())
                ImageGenStyle.CHARACTER_3D -> Triple(0xFF140A2E.toInt(), 0xFF3B1578.toInt(), 0xFFA855F7.toInt())
                ImageGenStyle.CARTOON -> Triple(0xFF091B3A.toInt(), 0xFF1D4ED8.toInt(), 0xFF38BDF8.toInt())
                ImageGenStyle.LANDSCAPE -> Triple(0xFF051821.toInt(), 0xFF0F3D3E.toInt(), 0xFF10B981.toInt())
                ImageGenStyle.YOUTUBE_THUMBNAIL -> Triple(0xFF1E0826.toInt(), 0xFF4C0D38.toInt(), 0xFFF43F8E.toInt())
            }

            val bgPaint = Paint().apply {
                shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), c1, c2, Shader.TileMode.CLAMP)
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    width * 0.5f,
                    height * 0.42f,
                    width * 0.48f,
                    Color.argb(140, Color.red(accent), Color.green(accent), Color.blue(accent)),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(width * 0.5f, height * 0.42f, width * 0.48f, glowPaint)

            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 4f
                color = Color.argb(150, Color.red(accent), Color.green(accent), Color.blue(accent))
            }
            canvas.drawRoundRect(RectF(28f, 28f, width - 28f, height - 28f), 28f, 28f, framePaint)

            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(210, 10, 14, 26)
            }
            canvas.drawRoundRect(RectF(48f, 48f, width - 48f, 118f), 18f, 18f, badgePaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                textSize = 26f
                isFakeBoldText = true
            }
            canvas.drawText("MODE DEMO LOKAL • ${style.label.uppercase()}", 70f, 92f, titlePaint)

            val promptPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 28f
                isFakeBoldText = true
            }
            val lines = prompt.chunked(32).take(4)
            lines.forEachIndexed { idx, line ->
                canvas.drawText(line, 64f, height * 0.46f + idx * 40f, promptPaint)
            }

            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(200, 148, 163, 184)
                textSize = 20f
            }
            canvas.drawText(
                "Hubungkan Firebase AI Logic untuk render gambar Gemini Nano Banana",
                64f,
                height - 64f,
                footerPaint
            )

            val dir = File(context.filesDir, "images").apply { mkdirs() }
            val file = File(dir, "demo_img_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            bitmap.recycle()
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }
}
