package dev.glyphcam.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.glyphcam.export.FOLDER
import dev.glyphcam.export.Format
import dev.glyphcam.export.exportSize

/** How the last export is going. */
sealed interface ExportState {
    data object Idle : ExportState
    data object Working : ExportState
    data object Saved : ExportState
    data class Failed(val message: String, val smallerScale: Int?) : ExportState
}

/** What the editor says about an export while the sheet is closed, so a failure is never missed. */
fun exportNotice(state: ExportState, sheetOpen: Boolean): String? = when {
    sheetOpen -> null
    state is ExportState.Failed -> state.message
    state == ExportState.Working -> "Saving…"
    state == ExportState.Saved -> "Saved to $FOLDER"
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(cropW: Int, cropH: Int, state: ExportState, onExport: (Int, Format) -> Unit, onClose: () -> Unit) {
    var scale by rememberSaveable { mutableIntStateOf(1) }
    var format by rememberSaveable { mutableStateOf(Format.PNG) }
    val idle = state != ExportState.Working
    ModalBottomSheet(onDismissRequest = onClose) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val (w, h) = exportSize(cropW, cropH, scale)
            Text("Save picture", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (option in 1..4) FilterChip(option == scale, { scale = option }, { Text("${option}x") }, enabled = idle)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (option in Format.entries) FilterChip(option == format, { format = option }, { Text(option.name) }, enabled = idle)
            }
            Text("$w × $h pixels", style = MaterialTheme.typography.bodyMedium)
            when (state) {
                ExportState.Working -> LinearProgressIndicator(Modifier.fillMaxWidth())
                ExportState.Saved -> Text("Saved to $FOLDER", color = MaterialTheme.colorScheme.primary)
                is ExportState.Failed -> {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                    state.smallerScale?.let { smaller ->
                        TextButton(onClick = { scale = smaller; onExport(smaller, format) }) { Text("Save at ${smaller}x instead") }
                    }
                }
                ExportState.Idle -> Unit
            }
            Button(onClick = { onExport(scale, format) }, Modifier.fillMaxWidth(), enabled = idle) { Text("Save") }
        }
    }
}
