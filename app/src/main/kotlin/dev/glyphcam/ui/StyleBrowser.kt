package dev.glyphcam.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.glyphcam.effects.Registry

private const val ALL = "All"
private const val FAVOURITES = "Favourites"

/** Every style on one page, with search, categories and favourites. */
@Composable
fun StyleBrowser(
    selected: String, thumbnails: Map<String, Bitmap>, favourites: Set<String>,
    onSelect: (String) -> Unit, onFavourite: (String) -> Unit, onClose: () -> Unit,
) {
    var search by rememberSaveable { mutableStateOf("") }
    var shown by rememberSaveable { mutableStateOf(ALL) }
    val categories = remember { Registry.styles.map { it.descriptor.category }.distinct() }
    val found = findStyles(Registry.styles, search, shown.takeIf { it in categories })
        .filter { shown != FAVOURITES || it.descriptor.id in favourites }
    BackHandler(onBack = onClose)
    Column(Modifier.fillMaxSize().background(Ink).safeDrawingPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(8.dp, 4.dp, 16.dp, 0.dp), verticalAlignment = Alignment.CenterVertically) {
            IconAction(Icons.Back, "Back", onClick = onClose)
            OutlinedTextField(
                search, { search = it }, Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(14.dp),
                placeholder = { Text("Search ${Registry.styles.size} styles", color = Muted) },
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
            )
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) { for (name in listOf(ALL, FAVOURITES) + categories) Pill(name, name == shown, onClick = { shown = name }) }
        if (found.isEmpty()) Text(
            if (shown == FAVOURITES && search.isBlank()) "Tap the star on a style to keep it here." else "No style found.",
            Modifier.padding(24.dp), color = Muted,
        )
        LazyVerticalGrid(
            GridCells.Adaptive(104.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(found, key = { it.descriptor.id }) { style ->
                val d = style.descriptor
                val chosen = d.id == selected
                val kept = d.id in favourites
                val shape = RoundedCornerShape(16.dp)
                Column(Modifier.clip(shape).clickable(role = Role.Button) { onSelect(d.id) }.semantics { this.selected = chosen }) {
                    Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(shape).background(Raised).then(if (chosen) Modifier.border(2.dp, Amber, shape) else Modifier)) {
                        thumbnails[d.id]?.let { Image(remember(it) { it.asImageBitmap() }, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                        Box(
                            Modifier.align(Alignment.TopEnd).size(44.dp).clip(CircleShape).clickable(role = Role.Checkbox) { onFavourite(d.id) }.padding(9.dp)
                                .background(Ink.copy(alpha = 0.55f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (kept) Icons.StarFilled else Icons.Star, if (kept) "Remove ${d.name} from favourites" else "Add ${d.name} to favourites",
                                Modifier.size(17.dp), tint = if (kept) Amber else Paper,
                            )
                        }
                    }
                    Text(d.name, Modifier.padding(2.dp, 6.dp), color = if (chosen) Amber else Paper, style = Mono.copy(fontSize = 11.sp, lineHeight = 13.sp), maxLines = 2)
                }
            }
        }
    }
}
