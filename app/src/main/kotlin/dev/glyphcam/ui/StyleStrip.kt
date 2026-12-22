package dev.glyphcam.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.glyphcam.effects.Registry

/** Every style as a small picture of the user's own photo. */
@Composable
fun StyleStrip(selected: String, thumbnails: Map<String, Bitmap>, onAll: () -> Unit, onSelect: (String) -> Unit) {
    // The first place in the row is the button for all styles.
    val start = 1 + remember { Registry.styles.indexOfFirst { it.descriptor.id == selected }.coerceAtLeast(0) }
    LazyRow(
        Modifier.fillMaxWidth(), rememberLazyListState(start),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "all") {
            Column(Modifier.width(68.dp).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onAll), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(68.dp).clip(RoundedCornerShape(14.dp)).background(Raised), Alignment.Center) { Icon(Icons.Grid, null, Modifier.size(26.dp), tint = Paper) }
                Text("All styles", Modifier.padding(top = 5.dp), color = Paper, style = Mono.copy(fontSize = 10.sp, lineHeight = 12.sp), textAlign = TextAlign.Center, minLines = 2, maxLines = 2)
            }
        }
        items(Registry.styles, key = { it.descriptor.id }) { style ->
            val id = style.descriptor.id
            val shape = RoundedCornerShape(14.dp)
            val chosen = id == selected
            Column(
                Modifier.width(68.dp).clip(shape).clickable(role = Role.Tab) { onSelect(id) }.semantics { this.selected = chosen },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(68.dp).clip(shape).background(Raised).then(if (chosen) Modifier.border(2.dp, Amber, shape) else Modifier)) {
                    thumbnails[id]?.let {
                        Image(remember(it) { it.asImageBitmap() }, null, Modifier.fillMaxSize().padding(if (chosen) 2.dp else 0.dp).clip(shape), contentScale = ContentScale.Crop)
                    }
                }
                Text(
                    style.descriptor.name, Modifier.padding(top = 5.dp), color = if (chosen) Amber else Muted,
                    style = Mono.copy(fontSize = 10.sp, lineHeight = 12.sp), textAlign = TextAlign.Center, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
