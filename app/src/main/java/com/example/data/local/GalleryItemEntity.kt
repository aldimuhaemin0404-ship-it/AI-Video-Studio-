package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "gallery_items")
data class GalleryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val mediaType: String, // "VIDEO" or "IMAGE"
    val styleLabel: String,
    val prompt: String,
    val resolutionLabel: String,
    val aspectRatioLabel: String,
    val durationSec: Int,
    val filePath: String?,
    val drawableKey: String,
    val isDemoGenerated: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
