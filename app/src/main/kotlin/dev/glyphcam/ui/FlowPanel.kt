package dev.glyphcam.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.glyphcam.effects.post.DEPTH
import dev.glyphcam.effects.post.MASK
import dev.glyphcam.flow.ADDABLE_EFFECTS
import dev.glyphcam.flow.BLEND
import dev.glyphcam.flow.Flow
import dev.glyphcam.flow.MOST_BOXES
import dev.glyphcam.flow.Node
import dev.glyphcam.flow.OUTPUT
import dev.glyphcam.flow.Place
import dev.glyphcam.flow.SOURCE
import dev.glyphcam.flow.Wire
import dev.glyphcam.flow.descriptorOf
import dev.glyphcam.flow.effectBox
import kotlinx.coroutines.launch

private val BOX_W = 104.dp
private val BOX_H = 46.dp
private val STEP_X = 160.dp
private val STEP_Y = 66.dp
private val EDGE = 16.dp

private fun left(p: Place): Dp = EDGE + STEP_X * p.column
private fun top(p: Place): Dp = EDGE + STEP_Y * p.row
private fun Flow.label(id: Int) = when (id) { SOURCE -> "Photo"; OUTPUT -> "Result"; else -> node(id)?.name.orEmpty() }

/** Before there is a flow: what it is, and a button to start one. */
@Composable
fun FlowStart(vm: EditorViewModel) {
    Column(
        Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(Panel).height(264.dp).padding(20.dp),
        Arrangement.spacedBy(14.dp),
    ) {
        Text("Use several styles at once", style = MaterialTheme.typography.titleMedium)
        Text(
            "Your look becomes a row of connected boxes. Put more styles and effects in between, or lay two versions of the photo over each other.",
            color = Muted, style = MaterialTheme.typography.bodyMedium,
        )
        if (MASK.id in vm.state.effects || DEPTH.id in vm.state.effects) Text("Mask and Depth are left out of a flow.", color = Muted, style = MaterialTheme.typography.bodyMedium)
        BigButton("Start from this look", Icons.Flow, filled = true, Modifier.fillMaxWidth(), onClick = vm::startFlow)
    }
}

/** The boxes, and the settings of the chosen one. Takes the place of all other tools while a look is a flow. */
@Composable
fun FlowPanel(vm: EditorViewModel, flow: Flow, onAdd: (Wire) -> Unit) {
    var chosen by rememberSaveable { mutableIntStateOf(flow.last) }
    // A box that has just been added is chosen; one that is gone no longer is.
    var known by remember { mutableStateOf(flow.nodes.map { it.id }.toSet()) }
    val now = flow.nodes.map { it.id }.toSet()
    if (now != known) {
        (now - known).singleOrNull()?.let { chosen = it }
        known = now
    }
    val node = flow.node(chosen)
    Row(Modifier.fillMaxWidth().padding(20.dp, 6.dp, 12.dp, 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Text("Flow", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Pill("Leave flow", selected = false, onClick = vm::leaveFlow)
    }
    Net(flow, chosen, onChoose = { chosen = it }, onAdd = onAdd)
    if (chosen == OUTPUT) {
        Inputs(vm, flow, Wire(OUTPUT), "Shows")
        Spacer(Modifier.height(8.dp))
        MotionPanel(vm)
    } else if (node == null) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(Panel).height(208.dp).padding(20.dp)) {
        Text(
            if (flow.nodes.size >= MOST_BOXES) "This flow is full: $MOST_BOXES boxes." else "Tap a box to change it. Tap a + to put something in between.",
            Modifier.padding(top = 10.dp), color = Muted, style = MaterialTheme.typography.bodyMedium,
        )
    } else SettingsPanel(
        descriptorOf(node.type)!!, node.values,
        onChange = { id, value -> flowNow(vm)?.let { f -> f.node(node.id)?.let { vm.changeFlow(f.change(node.id, it.values.choose(id, value))) } } },
        onDone = vm::commit, header = { NodeHeader(vm, flow, node) },
    )
}

/** The flow as it is at the moment of the change, not as it was when the panel was drawn. */
private fun flowNow(vm: EditorViewModel): Flow? = vm.state.flow

@Composable
private fun NodeHeader(vm: EditorViewModel, flow: Flow, node: Node) {
    Column {
        Row(Modifier.fillMaxWidth().padding(20.dp, 10.dp, 16.dp, 0.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Text(node.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Pill("Delete", selected = false, onClick = { vm.changeFlow(flow.remove(node.id)); vm.commit() })
        }
        // A choice only where there is one.
        if (flow.nodes.size > 1) {
            Inputs(vm, flow, Wire(node.id), if (node.over == null) "Works on" else "Below")
            if (node.over != null) Inputs(vm, flow, Wire(node.id, over = true), "On top")
        }
        node.styleId?.let { id -> VariantRow(styleOf(id), node.values) { vm.changeFlow(flow.change(node.id, it)); vm.commit() } }
    }
}

/** Which box [wire] starts from. */
@Composable
private fun Inputs(vm: EditorViewModel, flow: Flow, wire: Wire, label: String) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.width(76.dp), color = Muted, style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(end = 16.dp), Arrangement.spacedBy(8.dp)) {
            for (id in flow.startsFor(wire)) Pill(flow.label(id), id == flow.start(wire), onClick = { vm.changeFlow(flow.connect(wire, id)); vm.commit() })
        }
    }
}

/** The boxes and their connections. Drag to move the drawing. */
@Composable
private fun Net(flow: Flow, chosen: Int, onChoose: (Int) -> Unit, onAdd: (Wire) -> Unit) {
    val places = remember(flow) { flow.places() }
    val wide = EDGE * 2 + STEP_X * places.values.maxOf { it.column } + BOX_W
    val high = EDGE * 2 + STEP_Y * places.values.maxOf { it.row } + BOX_H
    val down = rememberScrollState()
    val sideways = rememberScrollState()
    val density = LocalDensity.current
    // The chosen box moves to the middle, so that a new one is never out of sight.
    LaunchedEffect(chosen, places) {
        val place = places[chosen] ?: return@LaunchedEffect
        withFrameNanos {} // the drawing first gets its new size
        withFrameNanos {}
        val (x, y) = with(density) { (left(place) + BOX_W / 2).roundToPx() to (top(place) + BOX_H / 2).roundToPx() }
        launch { down.animateScrollTo((y - down.viewportSize / 2).coerceAtLeast(0)) }
        sideways.animateScrollTo((x - sideways.viewportSize / 2).coerceAtLeast(0))
    }
    Box(Modifier.fillMaxWidth().height(148.dp).background(Ink).verticalScroll(down).horizontalScroll(sideways)) {
        Box(Modifier.size(wide, high)) {
            Canvas(Modifier.fillMaxSize()) {
                for (wire in flow.wires()) {
                    val (from, to) = ends(places, flow, wire)
                    val a = Offset(from.first.toPx(), from.second.toPx())
                    val b = Offset(to.first.toPx(), to.second.toPx())
                    val bend = (b.x - a.x).coerceAtMost(80.dp.toPx()) / 2
                    val path = Path().apply { moveTo(a.x, a.y); cubicTo(b.x - bend, a.y, b.x - bend, b.y, b.x, b.y) }
                    val counts = wire.to == OUTPUT || flow.needs(flow.last, wire.to)
                    drawPath(path, if (counts) Amber else Line, style = Stroke(1.6.dp.toPx()))
                }
            }
            for ((id, place) in places) {
                val shape = RoundedCornerShape(12.dp)
                val counts = id == OUTPUT || id == SOURCE || flow.needs(flow.last, id)
                val end = id == SOURCE || id == OUTPUT
                Box(
                    Modifier.offset(left(place), top(place)).size(BOX_W, BOX_H).clip(shape).background(if (end) Ink else Raised)
                        .border(if (id == chosen) 2.dp else 1.dp, if (id == chosen) Amber else Line, shape)
                        .clickable(role = Role.Tab) { onChoose(id) }.semantics { selected = id == chosen }.padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(flow.label(id), color = if (counts) Paper else Muted, style = Mono.copy(fontSize = 11.sp, lineHeight = 13.sp), maxLines = 2, overflow = TextOverflow.Ellipsis) }
            }
            if (flow.nodes.size < MOST_BOXES) for (wire in flow.wires()) {
                // Right before the box the connection ends in, so that two connections never share a button.
                val (_, to) = ends(places, flow, wire)
                Box(
                    Modifier.offset(to.first - 48.dp, to.second - 20.dp).size(40.dp).clip(CircleShape).clickable(role = Role.Button) { onAdd(wire) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(22.dp).background(Raised, CircleShape).border(1.dp, Amber, CircleShape), Alignment.Center) {
                        Icon(Icons.Plus, "Add before ${flow.label(wire.to)}", Modifier.size(14.dp), tint = Amber)
                    }
                }
            }
        }
    }
}

/** Where a connection leaves its first box and enters its second. The two inputs of a blend lie one above the other. */
private fun ends(places: Map<Int, Place>, flow: Flow, wire: Wire): Pair<Pair<Dp, Dp>, Pair<Dp, Dp>> {
    val from = places.getValue(flow.start(wire))
    val to = places.getValue(wire.to)
    val two = flow.node(wire.to)?.over != null
    val at = if (!two) BOX_H / 2 else if (wire.over) 2.dp else BOX_H - 2.dp
    return (left(from) + BOX_W to top(from) + BOX_H / 2) to (left(to) to top(to) + at)
}

/** What can be put into a connection. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlowAdd(onStyle: () -> Unit, onAdd: (String) -> Unit, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    Column(Modifier.fillMaxSize().background(Ink).clickable(enabled = false) {}.safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(8.dp, 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconAction(Icons.Back, "Back", onClick = onClose)
            Text("Add a box", Modifier.padding(start = 6.dp), style = MaterialTheme.typography.titleMedium)
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp, 8.dp), Arrangement.spacedBy(14.dp)) {
            BigButton("Choose a style", Icons.Grid, filled = true, Modifier.fillMaxWidth(), onClick = onStyle)
            BigButton("Blend with the photo", Icons.Compare, filled = false, Modifier.fillMaxWidth()) { onAdd(BLEND) }
            Text("Effects", Modifier.padding(top = 8.dp), color = Muted, style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (effect in ADDABLE_EFFECTS) Pill(effect.name, selected = false, onClick = { onAdd(effectBox(effect.id)) })
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

