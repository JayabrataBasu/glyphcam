package dev.glyphcam.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.glyphcam.effects.post.POST_EFFECTS
import dev.glyphcam.export.canBeText
import dev.glyphcam.flow.Wire
import dev.glyphcam.flow.styleBox
import dev.glyphcam.motion.loopOf
import kotlin.math.roundToInt

@Composable
fun EditorScreen(vm: EditorViewModel, cropped: Bitmap) {
    var comparing by remember { mutableStateOf(false) }
    var saving by rememberSaveable { mutableStateOf(false) }
    var browsing by rememberSaveable { mutableStateOf(false) }
    var framing by rememberSaveable { mutableStateOf(false) }
    var adding by rememberSaveable { mutableStateOf<Pair<Int, Boolean>?>(null) }
    var choosing by rememberSaveable { mutableStateOf(false) }
    var tool by rememberSaveable { mutableStateOf(Tool.STYLE) }
    var effectId by rememberSaveable { mutableStateOf(POST_EFFECTS.firstOrNull { it.descriptor.id in vm.state.effects }?.descriptor?.id ?: "blur") }
    val effect = POST_EFFECTS.first { it.descriptor.id == effectId }.descriptor
    BackHandler(onBack = vm::back)
    val view = LocalView.current
    val converting = vm.exportState is ExportState.Converting
    DisposableEffect(converting) {
        view.keepScreenOn = converting
        onDispose { view.keepScreenOn = false }
    }
    LifecycleStartEffect(vm) {
        vm.onScreen(true)
        onStopOrDispose { vm.onScreen(false) }
    }
    if (saving) ExportSheet(cropped.width, cropped.height, vm.exportState, vm::export, if (vm.state.flow == null && canBeText(styleOf(vm.state.styleId))) vm::exportText else null, vm.clipKinds(), vm.clip != null, vm::exportClip, vm::stopExport, onClose = { saving = false; vm.exportSeen() })

    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconAction(Icons.Back, "Back", onClick = vm::back)
            Spacer(Modifier.weight(1f))
            IconAction(Icons.Undo, "Undo", vm.canUndo, vm::undo)
            IconAction(Icons.Redo, "Redo", vm.canRedo, vm::redo)
            Box(
                Modifier.size(48.dp).pointerInput(Unit) {
                    detectTapGestures(onPress = {
                        comparing = true
                        tryAwaitRelease()
                        comparing = false
                    })
                },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Compare, "Hold to see the original", Modifier.size(24.dp), tint = if (comparing) Amber else Paper) }
            IconAction(Icons.Frame, "Mock-ups", vm.preview != null) { vm.exportSeen(); framing = true }
            Spacer(Modifier.weight(1f))
            Pill("Save", selected = true, onClick = { saving = true })
            Spacer(Modifier.width(8.dp))
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val shown = if (comparing) vm.source else vm.preview
            val touching = touchesPicture(vm, tool, effect)
            if (shown == null) CircularProgressIndicator() else ZoomableImage(shown, resetKey = cropped to touching)
            if (shown != null && touching && !comparing) ToolOverlay(vm, tool, effect, cropped.width, cropped.height)
            if (vm.clip == null && loopOf(vm.state) != null) Box(Modifier.align(Alignment.BottomEnd).padding(8.dp).background(Panel, CircleShape)) { PlayButton(vm) }
        }
        vm.clip?.let { clip ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                PlayButton(vm)
                ThinSlider("Place in the video", (vm.position * 10).roundToInt(), 0, (clip.seconds * 10).roundToInt().coerceAtLeast(1), { vm.seek(it / 10f) }, {}, Modifier.weight(1f))
                Text("%.1f s".format(vm.position), Modifier.padding(horizontal = 8.dp), color = Muted, style = Mono)
            }
        }
        exportNotice(vm.exportState, saving || framing)?.let {
            Text(
                it, Modifier.fillMaxWidth().padding(8.dp), textAlign = TextAlign.Center,
                color = if (vm.exportState is ExportState.Failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        }
        vm.message?.let {
            Text(
                it, Modifier.fillMaxWidth().padding(8.dp),
                color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center,
            )
        }
        val flow = vm.state.flow
        if (flow != null) FlowPanel(vm, flow) { adding = it.to to it.over } else {
            ToolTabs(tool) { tool = it }
            ToolPanel(vm, tool, effect, onAllStyles = { browsing = true }) { effectId = it }
        }
    }
    val preview = vm.preview
    if (framing && preview != null) MockupBrowser(preview, vm.exportState, vm::exportMockup, vm::exportSeen) { framing = false; vm.exportSeen() }
    adding?.let { (to, over) ->
        val add = { type: String ->
            vm.addBox(Wire(to, over), type)
            adding = null
            choosing = false
        }
        if (!choosing) FlowAdd(onStyle = { choosing = true }, onAdd = add, onClose = { adding = null })
        else StyleBrowser("", vm.thumbnails, vm.kept.favourites, onFavourite = vm::favourite, onClose = { choosing = false }, onSelect = { add(styleBox(it)) })
    }
    if (browsing) StyleBrowser(
        vm.state.styleId, vm.thumbnails, vm.kept.favourites, onFavourite = vm::favourite, onClose = { browsing = false },
        onSelect = { vm.chooseStyle(it); browsing = false },
    )
}

@Composable
private fun PlayButton(vm: EditorViewModel) = IconAction(if (vm.playing) Icons.Pause else Icons.Play, if (vm.playing) "Pause" else "Play", onClick = vm::playOrPause)

/** Pinch to zoom, drag to move, double tap to go back to the whole picture. */
@Composable
private fun ZoomableImage(bitmap: Bitmap, resetKey: Any) {
    var zoom by remember(resetKey) { mutableFloatStateOf(1f) }
    var pan by remember(resetKey) { mutableStateOf(Offset.Zero) }
    Image(
        remember(bitmap) { bitmap.asImageBitmap() },
        contentDescription = "Preview",
        Modifier.fillMaxSize().clipToBounds()
            .pointerInput(resetKey) { detectTapGestures(onDoubleTap = { zoom = 1f; pan = Offset.Zero }) }
            .pointerInput(resetKey) {
                detectTransformGestures { centroid, move, change, _ ->
                    val next = (zoom * change).coerceIn(1f, 12f)
                    val middle = Offset(size.width / 2f, size.height / 2f)
                    // Keep the point between the fingers under the fingers.
                    val moved = (pan + middle - centroid) * (next / zoom) - middle + centroid + move
                    val limitX = size.width * (next - 1) / 2
                    val limitY = size.height * (next - 1) / 2
                    zoom = next
                    pan = Offset(moved.x.coerceIn(-limitX, limitX), moved.y.coerceIn(-limitY, limitY))
                }
            }
            .graphicsLayer { scaleX = zoom; scaleY = zoom; translationX = pan.x; translationY = pan.y },
    )
}
