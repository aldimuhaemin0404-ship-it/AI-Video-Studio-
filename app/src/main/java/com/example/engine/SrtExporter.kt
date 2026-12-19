package com.example.engine

import android.content.Context
import com.example.model.SubtitleCue
import java.io.File
import java.util.Locale

object SrtExporter {
    fun toSrtContent(cues: List<SubtitleCue>): String {
        val sb = StringBuilder()
        cues.sortedBy { it.startSec }.forEachIndexed { idx, cue ->
            sb.appendLine(idx + 1)
            sb.appendLine("${formatSrtTime(cue.startSec)} --> ${formatSrtTime(cue.endSec)}")
            sb.appendLine(cue.text.trim())
            sb.appendLine()
        }
        return sb.toString().trim()
    }

    fun saveSrtFile(context: Context, title: String, cues: List<SubtitleCue>): File? {
        if (cues.isEmpty()) return null
        return try {
            val dir = File(context.filesDir, "exports").apply { mkdirs() }
            val safeName = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "subtitles" }
            val file = File(dir, "${safeName}_${System.currentTimeMillis()}.srt")
            file.writeText(toSrtContent(cues), Charsets.UTF_8)
            file
        } catch (_: Exception) {
            null
        }
    }

    private fun formatSrtTime(seconds: Float): String {
        val totalMs = (seconds * 1000).toInt().coerceAtLeast(0)
        val hours = totalMs / 3_600_000
        val mins = (totalMs % 3_600_000) / 60_000
        val secs = (totalMs % 60_000) / 1000
        val millis = totalMs % 1000
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, mins, secs, millis)
    }
}
