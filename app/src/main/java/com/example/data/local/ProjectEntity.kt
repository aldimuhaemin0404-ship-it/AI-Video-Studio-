package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val modeLabel: String,
    val prompt: String,
    val styleName: String,
    val resolutionName: String,
    val aspectRatioName: String,
    val durationSec: Int,
    val fps: Int,
    val qualityName: String,
    val scriptText: String,
    val scenesJson: String,
    val subtitlesJson: String,
    val characterLockSummary: String,
    val voicePresetName: String,
    val musicTrackName: String,
    val textOverlay: String,
    val voiceVolume: Float,
    val musicVolume: Float,
    val thumbnailKey: String,
    val isDemoProject: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
