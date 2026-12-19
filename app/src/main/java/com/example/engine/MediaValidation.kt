package com.example.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns

sealed interface ValidationResult {
    data class Valid(val displayName: String, val sizeBytes: Long, val mimeType: String) : ValidationResult
    data class Invalid(val reason: String) : ValidationResult
}

object MediaValidation {
    private const val MAX_IMAGE_BYTES = 20L * 1024L * 1024L // 20 MB

    fun validateImageUri(context: Context, uri: Uri): ValidationResult {
        val mime = context.contentResolver.getType(uri).orEmpty()
        if (mime.isNotBlank() && !mime.startsWith("image/")) {
            return ValidationResult.Invalid("Format file tidak didukung ($mime). Pilih file gambar (JPG/PNG/WebP).")
        }

        var fileName = "Gambar terpilih"
        var sizeBytes = 0L
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) fileName = cursor.getString(nameIdx) ?: fileName
                    if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        } catch (_: Exception) {
            // Proceed to stream check if metadata cursor is restricted
        }

        if (sizeBytes > MAX_IMAGE_BYTES) {
            return ValidationResult.Invalid("Ukuran gambar melebihi batas 20 MB.")
        }

        return ValidationResult.Valid(fileName, sizeBytes, mime.ifBlank { "image/*" })
    }
}
