package dev.glyphcam.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.glyphcam.export.ClipKind
import dev.glyphcam.export.Format
import dev.glyphcam.export.TextColours
import dev.glyphcam.export.TextKind
import dev.glyphcam.export.exportSize

/** How the last export is going. */
sealed interface ExportState {
    data object Idle : ExportState
    data object Working : ExportState
    /** Writing a video or GIF; [part] of it is done, 0..1. */
    data class Converting(val part: Float) : ExportState
    data class Saved(val folder: String, val note: String = "") : ExportState
    data class Failed(val message: String, val smallerScale: Int?) : ExportState
}

val ExportState.busy get() = this == ExportState.Working || this is ExportState.Converting

/** What the editor says about an export while the sheet is closed, so a failure is never missed. */
fun exportNotice(state: ExportState, sheetOpen: Boolean): String? = when {
    sheetOpen -> null
    state is ExportState.Failed -> state.message
    state == ExportState.Working -> "Saving…"
    state is ExportState.Converting -> "Saving… ${(state.part * 100).toInt()} %"
    state is ExportState.Saved -> "Saved to ${state.folder}${state.note}"
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(cropW: Int, cropH: Int, state: ExportState, onExport: (Int, Format) -> Unit, onText: ((TextKind, TextColours) -> Unit)?, clips: List<ClipKind>, clipFirst: Boolean, onClip: (ClipKind) -> Unit, onStop: () -> Unit, onClose: () -> Unit) {
    val kinds = listOfNotNull("Picture", "Video".takeIf { clips.isNotEmpty() }, "Text".takeIf { onText != null })
    var chosen by rememberSaveable { mutableStateOf(if (clipFirst) "Video" else "Picture") }
    val saves = chosen.takeIf { it in kinds } ?: "Picture"
    var clip by rememberSaveable { mutableStateOf(ClipKind.MP4) }
    var kind by rememberSaveable { mutableStateOf(TextKind.TEXT) }
    var colours by rememberSaveable { mutableStateOf(TextColours.EXACT) }
    val text = saves == "Text"
    val moving = saves == "Video"
    var scale by rememberSaveable { mutableIntStateOf(1) }
    var format by rememberSaveable { mutableStateOf(Format.PNG) }
    val idle = !state.busy
    ModalBottomSheet(onDismissRequest = onClose, containerColor = Panel) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val (w, h) = exportSize(cropW, cropH, scale)
            Text(if (text) "Save as text" else if (moving) "Save video" else "Save picture", style = MaterialTheme.typography.titleMedium)
            if (kinds.size > 1) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (option in kinds) Pill(option, option == saves, { chosen = option }, idle)
            }
            if (text) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (option in TextKind.entries) Pill(option.label, option == kind, { kind = option }, idle)
                }
                if (kind != TextKind.TEXT && kind != TextKind.MARKDOWN) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (option in TextColours.entries) Pill(option.label, option == colours, { colours = option }, idle)
                }
                Text("The characters only, without effects or words", color = Muted, style = MaterialTheme.typography.bodyMedium)
            } else if (moving) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (option in clips) Pill(option.name, option == clip, { clip = option }, idle)
                }
                Text(
                    if (clip == ClipKind.GIF) "Small and without sound, for places that take no video" else "Full HD. This can take a while; keep the app open until it is done.",
                    color = Muted, style = MaterialTheme.typography.bodyMedium,
                )
            } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (option in 1..4) Pill("${option}x", option == scale, { scale = option }, idle)
            }
            if (!text && !moving) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (option in Format.entries) Pill(option.name, option == format, { format = option }, idle)
            }
            if (!text && !moving) Text("$w × $h pixels", color = Muted, style = Mono)
            when (state) {
                ExportState.Working -> LinearProgressIndicator(Modifier.fillMaxWidth())
                is ExportState.Converting -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LinearProgressIndicator({ state.part }, Modifier.weight(1f))
                    TextButton(onClick = onStop) { Text("Stop") }
                }
                is ExportState.Saved -> Text("Saved to ${state.folder}${state.note}", color = MaterialTheme.colorScheme.primary)
                is ExportState.Failed -> {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                    state.smallerScale?.let { smaller ->
                        TextButton(onClick = { scale = smaller; onExport(smaller, format) }) { Text("Save at ${smaller}x instead") }
                    }
                }
                ExportState.Idle -> Unit
            }
            BigButton(if (text) "Save file" else "Save to gallery", Icons.Save, filled = true, Modifier.fillMaxWidth().padding(bottom = 8.dp), idle) {
                if (text) onText!!(kind, colours) else if (moving) onClip(if (clip in clips) clip else clips.first()) else onExport(scale, format)
            }
        }
    }
}
