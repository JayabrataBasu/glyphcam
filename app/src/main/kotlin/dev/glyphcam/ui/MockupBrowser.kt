package dev.glyphcam.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.glyphcam.mockup.MOCKUPS
import dev.glyphcam.mockup.Mockup
import dev.glyphcam.render.drawMockup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Two at a time, so that scrolling stays smooth. */
private val drawing = Dispatchers.Default.limitedParallelism(2)

@Composable
private fun MockupPicture(mockup: Mockup, picture: Bitmap, width: Int, modifier: Modifier) {
    val assets = LocalContext.current.assets
    val drawn by produceState<Bitmap?>(null, mockup, picture) {
        value = try { withContext(drawing) { drawMockup(assets, mockup, picture, width) } } catch (e: OutOfMemoryError) { null }
    }
    Box(modifier.aspectRatio(1000f / mockup.height).background(Raised), contentAlignment = Alignment.Center) {
        drawn?.let { Image(remember(it) { it.asImageBitmap() }, mockup.name, Modifier.fillMaxSize()) } ?: if (width > 600) CircularProgressIndicator() else Unit
    }
}

/** The user's picture on posters, walls, screens and pages. */
@Composable
fun MockupBrowser(picture: Bitmap, state: ExportState, onSave: (Mockup) -> Unit, onSeen: () -> Unit, onClose: () -> Unit) {
    var group by rememberSaveable { mutableStateOf("All") }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    val open = MOCKUPS.firstOrNull { it.id == openId }
    val back = { if (open != null) { onSeen(); openId = null } else onClose() }
    val grid = rememberLazyStaggeredGridState()
    BackHandler(onBack = back)
    Column(Modifier.fillMaxSize().background(Ink).clickable(enabled = false) {}.safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(8.dp, 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconAction(Icons.Back, "Back", onClick = back)
            Text(open?.name ?: "Mock-ups", Modifier.padding(start = 6.dp), style = MaterialTheme.typography.titleMedium)
        }
        if (open != null) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(16.dp, 4.dp), contentAlignment = Alignment.Center) {
                MockupPicture(open, picture, 1080, Modifier.clip(RoundedCornerShape(10.dp)))
            }
            Column(Modifier.fillMaxWidth().padding(20.dp, 12.dp), Arrangement.spacedBy(10.dp)) {
                when (state) {
                    ExportState.Working, is ExportState.Converting -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    is ExportState.Saved -> Text("Saved to ${state.folder}", color = MaterialTheme.colorScheme.primary)
                    is ExportState.Failed -> Text(state.message, color = MaterialTheme.colorScheme.error)
                    ExportState.Idle -> Unit
                }
                BigButton("Save to gallery", Icons.Save, filled = true, Modifier.fillMaxWidth(), !state.busy) { onSave(open) }
            }
        } else {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) { for (name in listOf("All") + MOCKUPS.map { it.group }.distinct()) Pill(name, name == group, onClick = { group = name }) }
            LazyVerticalStaggeredGrid(
                StaggeredGridCells.Fixed(2), Modifier.fillMaxSize(), grid, PaddingValues(16.dp, 4.dp, 16.dp, 24.dp),
                verticalItemSpacing = 14.dp, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(MOCKUPS.filter { group == "All" || it.group == group }, key = { it.id }) { mockup ->
                    Column(Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { onSeen(); openId = mockup.id }) {
                        MockupPicture(mockup, picture, 480, Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)))
                        Text(mockup.name, Modifier.padding(2.dp, 6.dp), style = Mono.copy(fontSize = 11.sp))
                    }
                }
            }
        }
    }
}
