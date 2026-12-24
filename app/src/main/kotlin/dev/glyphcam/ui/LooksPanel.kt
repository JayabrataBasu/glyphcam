package dev.glyphcam.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Random looks, and the looks the user keeps: tap to use, Edit to rename or delete. */
@Composable
fun LooksPanel(vm: EditorViewModel) {
    var naming by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    val clipboard = LocalContext.current.getSystemService(ClipboardManager::class.java)
    val looks = vm.kept.looks
    LaunchedEffect(looks, vm.cropped) { vm.drawLooks() }
    Column(
        Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(Panel).height(264.dp).padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), Arrangement.spacedBy(8.dp)) {
            Pill("Surprise me", selected = true, onClick = vm::surprise)
            Pill("Vary this style", selected = false, onClick = vm::vary)
            Pill("Restyle", selected = false, onClick = vm::restyle)
            Pill("Reset", selected = false, onClick = vm::reset)
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), Arrangement.spacedBy(8.dp)) {
            Pill("Save this look", selected = false, onClick = { naming = true })
            Pill("Copy as text", selected = false, onClick = { clipboard.setPrimaryClip(ClipData.newPlainText("glyphcam look", encodeState(vm.state))) })
            Pill("Paste", selected = false, onClick = {
                vm.paste(clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString().orEmpty())
            })
        }
        if (looks.isEmpty()) Text("Looks you save appear here, drawn on your photo.", Modifier.padding(horizontal = 20.dp), color = Muted, style = MaterialTheme.typography.bodyMedium)
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(looks, key = { it.id }) { look ->
                val shape = RoundedCornerShape(14.dp)
                Column(Modifier.width(84.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(84.dp).clip(shape).background(Raised).clickable(role = Role.Button, onClickLabel = "Use ${look.name}") { vm.use(look) }) {
                        vm.lookPictures[look.id]?.let { Image(remember(it) { it.asImageBitmap() }, look.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                    }
                    Text(look.name, Modifier.padding(top = 4.dp), style = Mono.copy(fontSize = 10.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Edit", Modifier.clip(shape).clickable(role = Role.Button, onClickLabel = "Edit ${look.name}") { editing = look.id }.padding(14.dp, 4.dp), color = Muted, style = Mono.copy(fontSize = 10.sp))
                }
            }
        }
    }
    if (naming) NameDialog("Save this look", styleOf(vm.state.styleId).descriptor.name, onClose = { naming = false }, onName = vm::keep)
    looks.firstOrNull { it.id == editing }?.let { look ->
        NameDialog("Edit look", look.name, onClose = { editing = null }, onName = { vm.rename(look, it) }, onDelete = { vm.forget(look) })
    }
}

@Composable
private fun NameDialog(title: String, start: String, onClose: () -> Unit, onName: (String) -> Unit, onDelete: (() -> Unit)? = null) {
    var name by rememberSaveable { mutableStateOf(start) }
    AlertDialog(
        onDismissRequest = onClose, containerColor = Panel, title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = { OutlinedTextField(name, { name = it.take(40) }, singleLine = true, shape = RoundedCornerShape(14.dp), label = { Text("Name") }) },
        confirmButton = { TextButton({ onName(name.trim()); onClose() }, enabled = name.isNotBlank()) { Text("Save") } },
        dismissButton = {
            Row {
                if (onDelete != null) TextButton({ onDelete(); onClose() }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                TextButton(onClose) { Text("Cancel") }
            }
        },
    )
}
