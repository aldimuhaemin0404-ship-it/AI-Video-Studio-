package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.SrtExporter
import com.example.engine.VoiceSynthEngine
import com.example.model.SubtitleCue
import com.example.model.VoiceCharacter
import com.example.ui.components.ChipSelectorRow
import com.example.ui.components.FirebaseRequiredNoticeBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioModuleTopBar
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.StudioVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.GeneratorUiState
import java.util.Locale

@Composable
fun VoiceGeneratorScreen(
    voiceEngine: VoiceSynthEngine,
    initialVoice: VoiceCharacter,
    onSyncToEditor: (VoiceCharacter, String) -> Unit,
    onOpenEditor: () -> Unit,
    onBack: () -> Unit
) {
    val isReady by voiceEngine.isReady.collectAsStateWithLifecycle()
    val isSpeaking by voiceEngine.isSpeaking.collectAsStateWithLifecycle()
    val statusMsg by voiceEngine.statusMessage.collectAsStateWithLifecycle()

    var selectedCharacter by remember { mutableStateOf(initialVoice) }
    var speed by rememberSaveable { mutableFloatStateOf(initialVoice.defaultRate) }
    var pitch by rememberSaveable { mutableFloatStateOf(initialVoice.pitch) }
    var narrationText by rememberSaveable {
        mutableStateOf("Selamat datang di AI Video Studio V3. Kini membuat video profesional jauh lebih mudah dan cepat.")
    }

    val infiniteTransition = rememberInfiniteTransition(label = "voiceWave")
    val waveFactor by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "bar"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioVoid)
    ) {
        StudioModuleTopBar(
            title = "AI Voice Generator",
            subtitle = "Narator Indonesia & English (Android TTS Asli)",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (isReady) EmeraldSuccess.copy(alpha = 0.5f) else NeonCyan.copy(alpha = 0.4f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Status Mesin Suara", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        StudioBadge(
                            text = if (isReady) "ON-DEVICE AKTIF" else "MENYIAPKAN",
                            color = if (isReady) EmeraldSuccess else NeonCyan,
                            icon = Icons.Default.GraphicEq
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(statusMsg, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(12.dp))

                    // Animated equalizer visualizer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(16) { idx ->
                            val frac = if (isSpeaking) {
                                val phase = ((idx % 4) + 1) * 0.25f
                                (waveFactor * phase).coerceIn(0.15f, 1f)
                            } else 0.16f
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height((34 * frac).dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (idx % 2 == 0) NeonCyan else NeonPurple)
                            )
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    ChipSelectorRow(
                        title = "Pilih Karakter & Bahasa Narator",
                        items = VoiceCharacter.entries,
                        selected = selectedCharacter,
                        labelProvider = { "${it.label} (${it.genderLabel})" },
                        onSelect = {
                            selectedCharacter = it
                            speed = it.defaultRate
                            pitch = it.pitch
                            if (it.langTag == "en-US" && narrationText.startsWith("Selamat datang")) {
                                narrationText = "Welcome to AI Video Studio V3. Turn your ideas into cinematic videos effortlessly."
                            } else if (it.langTag == "id-ID" && narrationText.startsWith("Welcome to")) {
                                narrationText = "Selamat datang di AI Video Studio V3. Kini membuat video profesional jauh lebih mudah dan cepat."
                            }
                        }
                    )
                    Spacer(Modifier.height(14.dp))

                    OutlinedTextField(
                        value = narrationText,
                        onValueChange = { narrationText = it },
                        label = { Text("Teks Narasi Suara") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_narration_input")
                    )

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Kecepatan Bicara: ${String.format(Locale.US, "%.2fx", speed)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = NeonCyan
                    )
                    Slider(
                        value = speed,
                        onValueChange = { speed = it },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                    )

                    Text(
                        text = "Intonasi / Pitch Suara: ${String.format(Locale.US, "%.2fx", pitch)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = NeonPurple
                    )
                    Slider(
                        value = pitch,
                        onValueChange = { pitch = it },
                        valueRange = 0.65f..1.45f,
                        colors = SliderDefaults.colors(thumbColor = NeonPurple, activeTrackColor = NeonPurple)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeonGradientButton(
                        text = if (isSpeaking) "Putar Ulang" else "Putar Suara",
                        icon = Icons.Default.PlayArrow,
                        enabled = isReady && narrationText.isNotBlank(),
                        onClick = {
                            voiceEngine.speak(
                                text = narrationText,
                                languageTag = selectedCharacter.langTag,
                                pitch = pitch,
                                rate = speed
                            )
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "play_voice_button"
                    )
                    OutlinedButton(
                        onClick = { voiceEngine.stop() },
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("stop_voice_button")
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = "Hentikan Suara")
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        onSyncToEditor(selectedCharacter, narrationText)
                        onOpenEditor()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = TextPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sync_voice_to_editor_button")
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sinkronkan Suara ke Video Editor")
                }
            }
        }
    }
}

@Composable
fun SubtitleGeneratorScreen(
    uiState: GeneratorUiState,
    subtitles: List<SubtitleCue>,
    onGenerateSubtitles: (String, Int) -> Unit,
    onApplyToEditor: (List<SubtitleCue>) -> Unit,
    onUpdateCueText: (Int, String) -> Unit,
    onDeleteCue: (Int) -> Unit,
    onAddManualCue: (String) -> Unit,
    onOpenEditor: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var inputScript by rememberSaveable {
        mutableStateOf(
            "Selamat datang di AI Video Studio V3. " +
                "Buat video dari teks, gambar, dan cerita secara otomatis. " +
                "Ekspor langsung ke MP4 dengan resolusi hingga 4K."
        )
    }
    var newCueText by rememberSaveable { mutableStateOf("") }
    var totalDurationSec by rememberSaveable { mutableIntStateOf(15) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioVoid)
    ) {
        StudioModuleTopBar(
            title = "Subtitle Generator",
            subtitle = "Buat subtitle ber-timestamp otomatis",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { FirebaseRequiredNoticeBanner(compact = true) }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = inputScript,
                        onValueChange = { inputScript = it },
                        label = { Text("Teks / Naskah Narasi") },
                        minLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subtitle_script_input")
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Total Durasi Video: ${totalDurationSec} detik",
                        style = MaterialTheme.typography.titleSmall,
                        color = NeonCyan
                    )
                    Slider(
                        value = totalDurationSec.toFloat(),
                        onValueChange = { totalDurationSec = it.toInt() },
                        valueRange = 10f..180f,
                        colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                    )
                }
            }

            item {
                NeonGradientButton(
                    text = "Generate Subtitle Otomatis",
                    icon = Icons.Default.ClosedCaption,
                    enabled = uiState !is GeneratorUiState.Loading,
                    onClick = { onGenerateSubtitles(inputScript, totalDurationSec) },
                    testTag = "generate_subtitles_button"
                )
            }

            if (uiState is GeneratorUiState.Loading) {
                item {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = NeonCyan)
                }
            }
            if (uiState is GeneratorUiState.Error) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = CrimsonError) {
                        Text(uiState.message, color = CrimsonError)
                    }
                }
            }

            if (subtitles.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                onApplyToEditor(subtitles)
                                onOpenEditor()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = StudioVoid),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("apply_subtitles_to_editor_button")
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ke Editor (${subtitles.size})")
                        }
                        OutlinedButton(
                            onClick = {
                                val file = SrtExporter.saveSrtFile(context, "AI_Video_Studio", subtitles)
                                if (file != null) {
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        file
                                    )
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Ekspor File .SRT"))
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_srt_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ekspor File .SRT")
                        }
                    }
                }

                itemsIndexed(subtitles, key = { idx, cue -> "${cue.index}_$idx" }) { index, cue ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${cue.index} • ${formatTimecode(cue.startSec)} → ${formatTimecode(cue.endSec)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonCyan
                            )
                            IconButton(
                                onClick = { onDeleteCue(index) },
                                modifier = Modifier.testTag("delete_subtitle_cue_$index")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Hapus baris subtitle",
                                    tint = CrimsonError,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = cue.text,
                            onValueChange = { onUpdateCueText(index, it) },
                            label = { Text("Edit teks subtitle") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("subtitle_cue_input_$index")
                        )
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = NeonPurple.copy(alpha = 0.45f)) {
                    Text(
                        text = "Tambah Baris Subtitle Manual",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newCueText,
                        onValueChange = { newCueText = it },
                        label = { Text("Teks subtitle baru") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_subtitle_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (newCueText.isNotBlank()) {
                                onAddManualCue(newCueText)
                                newCueText = ""
                            }
                        },
                        enabled = newCueText.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = TextPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_manual_subtitle_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tambah Baris Subtitle")
                    }
                }
            }
        }
    }
}

fun formatTimecode(sec: Float): String {
    val totalMs = (sec * 1000).toInt().coerceAtLeast(0)
    val mins = (totalMs / 60000)
    val secs = (totalMs % 60000) / 1000
    val tenths = (totalMs % 1000) / 100
    return String.format(Locale.US, "%02d:%02d.%d", mins, secs, tenths)
}
