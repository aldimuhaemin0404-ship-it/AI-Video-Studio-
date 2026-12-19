package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.util.Log
import com.example.model.AspectRatioOption
import com.example.model.MotionPreset
import com.example.model.StoryScene
import com.example.model.SubtitleCue
import com.example.model.TransitionType
import com.example.model.VideoFps
import com.example.model.VideoQuality
import com.example.model.VideoResolution
import com.example.model.resolveSceneDrawable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

private const val TAG = "VideoExportEngine"

sealed interface ExportResult {
    data class Success(val filePath: String, val sizeBytes: Long) : ExportResult
    data class Error(val message: String) : ExportResult
}

private data class SceneSegment(
    val scene: StoryScene,
    val bitmap: Bitmap,
    val startSec: Float,
    val endSec: Float
)

object VideoExportEngine {

    suspend fun exportMp4(
        context: Context,
        projectTitle: String,
        scenes: List<StoryScene>,
        subtitles: List<SubtitleCue>,
        textOverlay: String,
        resolution: VideoResolution,
        aspectRatio: AspectRatioOption,
        quality: VideoQuality,
        fps: VideoFps,
        onProgress: (Float, String) -> Unit
    ): ExportResult = withContext(Dispatchers.IO) {
        if (scenes.isEmpty()) {
            return@withContext ExportResult.Error("Tidak ada adegan untuk diekspor.")
        }

        val (width, height) = computeExportDimensions(resolution, aspectRatio)
        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val safeName = projectTitle.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "studio_video" }
        val outFile = File(exportsDir, "${safeName}_${System.currentTimeMillis()}.mp4")

        val bitmaps = scenes.map { scene -> loadSceneBitmap(context, scene, width, height) }

        // Build exact timeline segments respecting per-scene trim ranges
        var cursor = 0f
        val rawSegments = scenes.mapIndexed { idx, scene ->
            val segDur = (scene.durationSec * (scene.trimEndFraction - scene.trimStartFraction)).coerceAtLeast(1.5f)
            val seg = SceneSegment(scene, bitmaps[idx], cursor, cursor + segDur)
            cursor += segDur
            seg
        }
        val rawTotal = cursor.coerceAtLeast(1f)
        val totalDurationSec = rawTotal.coerceIn(3f, 45f)
        val timeScale = totalDurationSec / rawTotal
        val segments = rawSegments.map {
            it.copy(startSec = it.startSec * timeScale, endSec = it.endSec * timeScale)
        }

        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var inputSurface: android.view.Surface? = null

        try {
            val targetFps = fps.fps.coerceIn(24, 30)
            val mimeType = MediaFormat.MIMETYPE_VIDEO_AVC
            val format = MediaFormat.createVideoFormat(mimeType, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, quality.bitrateMbps * 1_000_000 / 2)
                setInteger(MediaFormat.KEY_FRAME_RATE, targetFps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            encoder = MediaCodec.createEncoderByType(mimeType)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = encoder.createInputSurface()
            encoder.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            var muxerStarted = false

            val totalFrames = (totalDurationSec * targetFps).toInt().coerceAtLeast(1)
            val bufferInfo = MediaCodec.BufferInfo()
            val transitionDurationSec = 0.55f

            for (frameIdx in 0 until totalFrames) {
                val overallProgress = frameIdx.toFloat() / totalFrames.toFloat()
                val timeSec = frameIdx.toFloat() / targetFps.toFloat()
                if (frameIdx % targetFps == 0) {
                    onProgress(
                        overallProgress,
                        "Merender adegan & transisi ${frameIdx + 1}/$totalFrames (${(overallProgress * 100).toInt()}%)"
                    )
                }

                val segIndex = segments.indexOfFirst { timeSec >= it.startSec && timeSec < it.endSec }
                    .let { if (it >= 0) it else segments.lastIndex }
                val seg = segments[segIndex]
                val segDuration = (seg.endSec - seg.startSec).coerceAtLeast(0.5f)
                val sceneProgress = ((timeSec - seg.startSec) / segDuration).coerceIn(0f, 1f)
                val prevSeg = if (segIndex > 0) segments[segIndex - 1] else null
                val elapsedInScene = timeSec - seg.startSec
                val transitionProgress = if (prevSeg != null && elapsedInScene < transitionDurationSec) {
                    (elapsedInScene / transitionDurationSec).coerceIn(0f, 1f)
                } else 1f

                val activeSubtitle = subtitles.firstOrNull { timeSec >= it.startSec && timeSec <= it.endSec }?.text
                    ?: seg.scene.narrationText

                val canvas = inputSurface.lockCanvas(null)
                try {
                    drawVideoFrame(
                        canvas = canvas,
                        width = width,
                        height = height,
                        currentSegment = seg,
                        previousSegment = prevSeg,
                        sceneProgress = sceneProgress,
                        transitionProgress = transitionProgress,
                        overallProgress = overallProgress,
                        overlayText = textOverlay,
                        subtitleText = activeSubtitle
                    )
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                drainEncoder(
                    encoder = encoder,
                    muxer = muxer,
                    bufferInfo = bufferInfo,
                    endOfStream = false,
                    trackIndexRef = intArrayOf(trackIndex),
                    muxerStartedRef = booleanArrayOf(muxerStarted)
                ).let { (newTrack, newStarted) ->
                    trackIndex = newTrack
                    muxerStarted = newStarted
                }
            }

            encoder.signalEndOfInputStream()
            drainEncoder(
                encoder = encoder,
                muxer = muxer,
                bufferInfo = bufferInfo,
                endOfStream = true,
                trackIndexRef = intArrayOf(trackIndex),
                muxerStartedRef = booleanArrayOf(muxerStarted)
            )

            onProgress(1f, "Finalisasi file MP4...")
            ExportResult.Success(outFile.absolutePath, outFile.length())
        } catch (e: Exception) {
            Log.e(TAG, "MP4 export failed", e)
            outFile.delete()
            ExportResult.Error(
                "Ekspor MP4 gagal pada encoder perangkat (${e.localizedMessage ?: "codec tidak didukung"})."
            )
        } finally {
            bitmaps.forEach { it.recycle() }
            try { inputSurface?.release() } catch (_: Exception) {}
            try { encoder?.stop(); encoder?.release() } catch (_: Exception) {}
            try { muxer?.stop(); muxer?.release() } catch (_: Exception) {}
        }
    }

    private fun drainEncoder(
        encoder: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        endOfStream: Boolean,
        trackIndexRef: IntArray,
        muxerStartedRef: BooleanArray
    ): Pair<Int, Boolean> {
        var trackIndex = trackIndexRef[0]
        var muxerStarted = muxerStartedRef[0]
        val timeoutUs = 10_000L

        while (true) {
            val outputIndex = encoder.dequeueOutputBuffer(bufferInfo, timeoutUs)
            when {
                outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) break
                }
                outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!muxerStarted) {
                        trackIndex = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                }
                outputIndex >= 0 -> {
                    val encodedData = encoder.getOutputBuffer(outputIndex)
                    if (encodedData != null) {
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                            bufferInfo.size = 0
                        }
                        if (bufferInfo.size > 0 && muxerStarted) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                        }
                        encoder.releaseOutputBuffer(outputIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            break
                        }
                    }
                }
            }
        }
        return trackIndex to muxerStarted
    }

    private fun computeExportDimensions(
        resolution: VideoResolution,
        aspectRatio: AspectRatioOption
    ): Pair<Int, Int> {
        val baseShort = when (resolution) {
            VideoResolution.HD_720P -> 480
            VideoResolution.FHD_1080P -> 720
            VideoResolution.UHD_4K -> 1080
        }
        return when (aspectRatio) {
            AspectRatioOption.LANDSCAPE_16_9 -> ((baseShort * 16 / 9) / 16 * 16) to (baseShort / 16 * 16)
            AspectRatioOption.PORTRAIT_9_16 -> (baseShort / 16 * 16) to ((baseShort * 16 / 9) / 16 * 16)
            AspectRatioOption.SQUARE_1_1 -> (baseShort / 16 * 16) to (baseShort / 16 * 16)
        }
    }

    private fun loadSceneBitmap(context: Context, scene: StoryScene, width: Int, height: Int): Bitmap {
        val raw = try {
            val uriStr = scene.localImageUri
            if (!uriStr.isNullOrBlank()) {
                if (uriStr.startsWith("/")) {
                    BitmapFactory.decodeFile(uriStr)
                } else {
                    context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }
            } else null
        } catch (_: Exception) {
            null
        } ?: BitmapFactory.decodeResource(context.resources, resolveSceneDrawable(scene.drawableKey))

        return Bitmap.createScaledBitmap(raw, width, height, true).also {
            if (raw != it) raw.recycle()
        }
    }

    private fun drawMotionBitmap(
        canvas: Canvas,
        width: Int,
        height: Int,
        bitmap: Bitmap,
        motion: MotionPreset,
        progress: Float,
        alpha: Int = 255,
        offsetX: Float = 0f
    ) {
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply { this.alpha = alpha.coerceIn(0, 255) }
        val (scale, tx, ty) = when (motion) {
            MotionPreset.ZOOM_IN -> Triple(1.0f + progress * 0.12f, 0f, 0f)
            MotionPreset.PAN_RIGHT -> Triple(1.12f, (progress - 0.5f) * width * 0.08f, 0f)
            MotionPreset.ORBIT_3D -> Triple(
                1.08f + sin(progress * PI).toFloat() * 0.06f,
                sin(progress * PI * 2).toFloat() * width * 0.03f,
                (progress - 0.5f) * height * 0.03f
            )
            MotionPreset.PULSE_NEON -> Triple(1.03f + sin(progress * PI * 4).toFloat() * 0.05f, 0f, 0f)
        }
        val drawW = (width * scale).toInt()
        val drawH = (height * scale).toInt()
        val left = (width - drawW) / 2 + (tx + offsetX).toInt()
        val top = (height - drawH) / 2 + ty.toInt()
        canvas.drawBitmap(bitmap, null, Rect(left, top, left + drawW, top + drawH), paint)
    }

    private fun drawVideoFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        currentSegment: SceneSegment,
        previousSegment: SceneSegment?,
        sceneProgress: Float,
        transitionProgress: Float,
        overallProgress: Float,
        overlayText: String,
        subtitleText: String
    ) {
        canvas.drawColor(Color.BLACK)

        if (previousSegment != null && transitionProgress < 1f) {
            when (currentSegment.scene.transition) {
                TransitionType.FADE -> {
                    drawMotionBitmap(canvas, width, height, previousSegment.bitmap, previousSegment.scene.motionPreset, 1f, 255)
                    drawMotionBitmap(canvas, width, height, currentSegment.bitmap, currentSegment.scene.motionPreset, sceneProgress, (transitionProgress * 255).toInt())
                }
                TransitionType.SLIDE_LEFT -> {
                    val shift = transitionProgress * width
                    drawMotionBitmap(canvas, width, height, previousSegment.bitmap, previousSegment.scene.motionPreset, 1f, 255, -shift)
                    drawMotionBitmap(canvas, width, height, currentSegment.bitmap, currentSegment.scene.motionPreset, sceneProgress, 255, width - shift)
                }
                TransitionType.ZOOM_IN -> {
                    drawMotionBitmap(canvas, width, height, previousSegment.bitmap, MotionPreset.ZOOM_IN, 1f, ((1f - transitionProgress) * 255).toInt())
                    drawMotionBitmap(canvas, width, height, currentSegment.bitmap, currentSegment.scene.motionPreset, sceneProgress, (transitionProgress * 255).toInt())
                }
                TransitionType.GLITCH_CUT -> {
                    val jitter = sin(transitionProgress * PI * 10).toFloat() * width * 0.04f
                    drawMotionBitmap(canvas, width, height, currentSegment.bitmap, currentSegment.scene.motionPreset, sceneProgress, 255, jitter)
                    val glitchPaint = Paint().apply { color = Color.argb(((1f - transitionProgress) * 90).toInt(), 0, 229, 255) }
                    canvas.drawRect(0f, height * 0.25f, width.toFloat(), height * 0.30f, glitchPaint)
                    glitchPaint.color = Color.argb(((1f - transitionProgress) * 80).toInt(), 168, 85, 247)
                    canvas.drawRect(0f, height * 0.65f, width.toFloat(), height * 0.70f, glitchPaint)
                }
            }
        } else {
            drawMotionBitmap(canvas, width, height, currentSegment.bitmap, currentSegment.scene.motionPreset, sceneProgress)
        }

        // Bottom cinema vignette gradient
        val vignette = Paint().apply {
            shader = LinearGradient(
                0f, height * 0.56f, 0f, height.toFloat(),
                Color.TRANSPARENT, Color.argb(210, 6, 8, 18),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, height * 0.56f, width.toFloat(), height.toFloat(), vignette)

        // Overlay badge
        if (overlayText.isNotBlank()) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = (width * 0.036f).coerceIn(20f, 40f)
                isFakeBoldText = true
            }
            val displayText = overlayText.take(28)
            val textW = textPaint.measureText(displayText)
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(185, 16, 23, 42)
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = Color.argb(220, 0, 229, 255)
            }
            val rect = RectF(28f, 28f, (64f + textW).coerceAtMost(width - 28f), 84f)
            canvas.drawRoundRect(rect, 14f, 14f, badgePaint)
            canvas.drawRoundRect(rect, 14f, 14f, borderPaint)
            canvas.drawText(displayText, 46f, 65f, textPaint)
        }

        // Subtitles
        if (subtitleText.isNotBlank()) {
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = (width * 0.034f).coerceIn(19f, 36f)
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                setShadowLayer(6f, 0f, 2f, Color.BLACK)
            }
            val lines = subtitleText.chunked(38).take(2)
            lines.forEachIndexed { idx, line ->
                canvas.drawText(line, width / 2f, height - 86f + idx * 38f, subPaint)
            }
        }

        // Subtle cinema progress line at very bottom
        val barBg = Paint().apply { color = Color.argb(120, 255, 255, 255) }
        val barFg = Paint().apply {
            shader = LinearGradient(0f, 0f, width.toFloat(), 0f, 0xFF00E5FF.toInt(), 0xFFA855F7.toInt(), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, height - 8f, width.toFloat(), height.toFloat(), barBg)
        canvas.drawRect(0f, height - 8f, width * overallProgress.coerceIn(0f, 1f), height.toFloat(), barFg)
    }
}
