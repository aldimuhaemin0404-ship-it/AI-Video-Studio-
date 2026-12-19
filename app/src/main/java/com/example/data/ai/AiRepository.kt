package com.example.data.ai

import com.example.model.AspectRatioOption
import com.example.model.CharacterConsistencyProfile
import com.example.model.GeneratedImageAsset
import com.example.model.GeneratedScript
import com.example.model.ImageGenStyle
import com.example.model.StoryPipelineResult
import com.example.model.StoryScene
import com.example.model.SubtitleCue
import com.example.model.VideoStylePreset

sealed interface AiGenerationResult<out T> {
    data class Success<T>(val data: T, val notice: String) : AiGenerationResult<T>
    data class Error(val message: String) : AiGenerationResult<Nothing>
}

interface AiRepository {
    val isDemoMode: Boolean

    suspend fun generateVideoStoryboard(
        prompt: String,
        style: VideoStylePreset,
        aspectRatio: AspectRatioOption,
        durationSec: Int,
        characterProfile: CharacterConsistencyProfile? = null
    ): AiGenerationResult<List<StoryScene>>

    suspend fun generateStoryToVideoPipeline(
        story: String,
        characterProfile: CharacterConsistencyProfile,
        style: VideoStylePreset,
        durationSec: Int,
        onStepProgress: (stepIndex: Int, stepLabel: String) -> Unit = { _, _ -> }
    ): AiGenerationResult<StoryPipelineResult>

    suspend fun generateScript(
        topic: String,
        platform: String,
        tone: String,
        language: String,
        durationSec: Int
    ): AiGenerationResult<GeneratedScript>

    suspend fun generateImageAsset(
        prompt: String,
        style: ImageGenStyle,
        aspectRatio: AspectRatioOption
    ): AiGenerationResult<GeneratedImageAsset>

    suspend fun generateSubtitles(
        script: String,
        totalDurationSec: Int
    ): AiGenerationResult<List<SubtitleCue>>
}
