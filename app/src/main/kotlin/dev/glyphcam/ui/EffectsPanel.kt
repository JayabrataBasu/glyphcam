package dev.glyphcam.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import dev.glyphcam.effects.EffectDescriptor
import dev.glyphcam.effects.Style
import dev.glyphcam.effects.Values
import dev.glyphcam.effects.Variant
import dev.glyphcam.effects.variantsOf
import dev.glyphcam.effects.post.ANIMATION
import dev.glyphcam.effects.post.COLOR_SETTINGS
import dev.glyphcam.effects.post.DEPTH
import dev.glyphcam.effects.post.LIGHTS
import dev.glyphcam.effects.post.MASK
import dev.glyphcam.effects.post.POST_EFFECTS
import dev.glyphcam.effects.post.STYLE_BLUR
import dev.glyphcam.effects.post.TEXT
import dev.glyphcam.effects.post.lightsOn
import dev.glyphcam.effects.post.startShape
import dev.glyphcam.effects.post.withLight
import dev.glyphcam.effects.post.withoutLight
import kotlin.math.roundToInt

enum class Tool(val label: String) {
    STYLE("Style"), LOOKS("Looks"), EFFECTS("Effects"), COLOR("Color"), BLUR("Blur"), LIGHTS("Lights"), MASK("Mask"), DEPTH("Depth"), TEXT("Text"), MOTION("Motion"), FLOW("Flow"),
}

/** What the lower half of the editor is for. */
@Composable
fun ToolTabs(tool: Tool, onSelect: (Tool) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, top = 8.dp),
    ) {
        for (one in Tool.entries) key(one) {
            val place = remember { BringIntoViewRequester() }
            // The row follows the choice, and a little beyond, to show that there is more.
            LaunchedEffect(tool) { if (one == tool) place.bringIntoView(Rect(-160f, 0f, 420f, 1f)) }
            Box(
                Modifier.bringIntoViewRequester(place).clip(CircleShape).clickable(role = Role.Tab) { onSelect(one) }.semantics { selected = one == tool }
                    .background(if (one == tool) Raised else Ink).padding(horizontal = 15.dp, vertical = 9.dp),
            ) { Text(one.label, color = if (one == tool) Paper else Muted, style = MaterialTheme.typography.labelLarge) }
        }
    }
}

/** The settings of the chosen tool. [effect] is the one shown under Effects. */
@Composable
fun ToolPanel(vm: EditorViewModel, tool: Tool, effect: EffectDescriptor, onAllStyles: () -> Unit, onEffect: (String) -> Unit) {
    if (tool != Tool.STYLE && tool != Tool.EFFECTS && tool != Tool.LOOKS && tool != Tool.FLOW) Spacer(Modifier.height(10.dp))
    when (tool) {
        Tool.STYLE -> {
            StyleStrip(vm.state.styleId, vm.thumbnails, onAllStyles, vm::chooseStyle)
            SettingsPanel(styleOf(vm.state.styleId).descriptor, vm.state.values, onChange = vm::edit, onDone = vm::commit) {
                VariantRow(styleOf(vm.state.styleId), vm.state.values, vm::useValues)
            }
        }
        Tool.LOOKS -> LooksPanel(vm)
        Tool.FLOW -> FlowStart(vm)
        Tool.EFFECTS -> {
            EffectStrip(vm, effect.id, onEffect)
            Switched(vm, effect)
        }
        Tool.COLOR -> Plain(vm, COLOR_SETTINGS)
        Tool.BLUR -> Plain(vm, STYLE_BLUR.descriptor)
        Tool.LIGHTS -> {
            val values = vm.settingsOf(LIGHTS.descriptor)
            Switched(vm, LIGHTS.descriptor, hint = "Tap the picture to add a light, up to four. Drag to move it.") {
                if (values.lightsOn().isNotEmpty()) Pill("Delete light", selected = false, onClick = {
                    vm.setEffect(LIGHTS.descriptor, values.withoutLight(values.int("active")))
                    vm.commit()
                })
            }
        }
        Tool.MASK -> Switched(vm, MASK, hint = "Paint where the style should show.") {
            if (vm.state.mask.isNotEmpty()) Pill("Clear", selected = false, onClick = { vm.paint(emptyList()); vm.commit() })
        }
        Tool.DEPTH -> Switched(vm, DEPTH, hint = "Fog hides what is far away. Falloff weakens the style there. Parallax moves near and far apart.")
        Tool.MOTION -> MotionPanel(vm)
        Tool.TEXT -> Switched(vm, TEXT, hint = "Drag the picture to move the words.")
    }
}

/** The style as it comes and its ready-made variants. */
@Composable
fun VariantRow(style: Style, values: Values, onUse: (Values) -> Unit) {
    val all = remember(style) { listOf(Variant("Original", style.descriptor.defaults())) + variantsOf(style) }
    key(style) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) { for (variant in all) Pill(variant.name, variant.values == values, onClick = { onUse(variant.values) }) }
    }
}

/** Also the settings of a flow's result. */
@Composable
fun MotionPanel(vm: EditorViewModel, extra: @Composable () -> Unit = {}) =
    Switched(vm, ANIMATION, hint = "Makes the picture move. Save it as a video or GIF.", extra)

@Composable
private fun Plain(vm: EditorViewModel, effect: EffectDescriptor) =
    SettingsPanel(effect, vm.settingsOf(effect), onChange = { id, value -> vm.editEffect(effect, id, value) }, onDone = vm::commit)

/** Settings with a switch above them. Changing a setting switches it on. */
@Composable
private fun Switched(vm: EditorViewModel, effect: EffectDescriptor, hint: String? = null, extra: @Composable () -> Unit = {}) {
    SettingsPanel(
        effect, vm.settingsOf(effect), onChange = { id, value -> vm.editEffect(effect, id, value) }, onDone = vm::commit,
        header = {
            Row(
                Modifier.fillMaxWidth().padding(20.dp, 10.dp, 20.dp, 0.dp),
                Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
            ) {
                Text(
                    hint ?: effect.name, Modifier.weight(1f), color = if (hint == null) Paper else Muted,
                    style = if (hint == null) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodySmall,
                )
                extra()
                Switch(
                    effect.id in vm.state.effects, { vm.switchEffect(effect, it) }, Modifier.semantics { stateDescription = effect.name },
                    colors = SwitchDefaults.colors(uncheckedTrackColor = Raised, uncheckedBorderColor = Line, uncheckedThumbColor = Muted),
                )
            }
        },
    )
}

/** Every effect, the ones in use marked with a dot. Tapping one switches it on. */
@Composable
private fun EffectStrip(vm: EditorViewModel, shownId: String, onShow: (String) -> Unit) {
    LazyRow(
        Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(POST_EFFECTS, key = { it.descriptor.id }) { effect ->
            val d = effect.descriptor
            val active = d.id in vm.state.effects
            Row(
                Modifier.height(40.dp).clip(CircleShape).background(Raised)
                    .then(if (d.id == shownId) Modifier.border(1.5.dp, Amber, CircleShape) else Modifier)
                    .clickable(role = Role.Tab) {
                        onShow(d.id)
                        if (!active) vm.switchEffect(d, true)
                    }
                    .semantics { selected = d.id == shownId; stateDescription = if (active) "On" else "Off" }
                    .padding(horizontal = 14.dp),
                Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
            ) {
                if (active) Box(Modifier.size(6.dp).background(Amber, CircleShape))
                Text(d.name, color = if (active) Paper else Muted, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** Whether [tool] works on the picture itself, so that a finger there does not zoom. */
fun touchesPicture(vm: EditorViewModel, tool: Tool, effect: EffectDescriptor): Boolean = if (vm.state.flow != null) false else when (tool) {
    Tool.LIGHTS, Tool.MASK, Tool.TEXT -> true
    Tool.EFFECTS -> effect.id in vm.state.effects && effect.settings.any { it.id == "x" && it.visibleWhen(vm.settingsOf(effect)) }
    Tool.STYLE -> vm.state.values.has("x")
    else -> false
}

@Composable
fun ToolOverlay(vm: EditorViewModel, tool: Tool, effect: EffectDescriptor, width: Int, height: Int) {
    when (tool) {
        Tool.LIGHTS -> {
            val d = LIGHTS.descriptor
            val values = vm.settingsOf(d)
            val points = if (d.id !in vm.state.effects) emptyMap() else
                values.lightsOn().associateWith { Offset(values.int("x$it") / 1000f, values.int("y$it") / 1000f) }
            PointsOverlay(
                width, height, points, values.int("active"), onPick = { vm.editEffect(d, "active", it) }, onDone = vm::commit,
                onMove = { i, p -> vm.setEffect(d, vm.settingsOf(d).with("x$i", thousandths(p.x)).with("y$i", thousandths(p.y))) },
                onTap = { p -> vm.settingsOf(d).withLight(thousandths(p.x), thousandths(p.y))?.let { vm.setEffect(d, it); vm.commit() } },
            )
        }
        Tool.MASK -> {
            val values = vm.settingsOf(MASK)
            MaskOverlay(
                width, height, if (MASK.id in vm.state.effects) vm.state.mask else emptyList(), values.bool("overlay"), onDone = vm::commit,
                onStart = { p -> vm.paint(vm.state.mask + startShape(values.string("tool"), values.int("brush"), p.x, p.y)) },
                onMove = { p -> vm.state.mask.lastOrNull()?.let { vm.paint(vm.state.mask.dropLast(1) + it.to(p.x, p.y)) } },
            )
        }
        Tool.TEXT -> OnePoint(vm.settingsOf(TEXT), 1000, width, height, TEXT.id in vm.state.effects, vm::commit) { x, y ->
            vm.setEffect(TEXT, vm.settingsOf(TEXT).with("x", x).with("y", y))
        }
        Tool.EFFECTS -> OnePoint(vm.settingsOf(effect), 100, width, height, true, vm::commit) { x, y ->
            vm.setEffect(effect, vm.settingsOf(effect).with("x", x).with("y", y))
        }
        Tool.STYLE -> OnePoint(vm.state.values, 100, width, height, true, vm::commit, vm::moveCentre)
        else -> {}
    }
}

private fun thousandths(part: Float) = (part * 1000).roundToInt()

/** The centre of a style or effect, or the place of the words: the settings `x` and `y`, which go up to [most]. */
@Composable
private fun OnePoint(values: Values, most: Int, width: Int, height: Int, shown: Boolean, onDone: () -> Unit, onMove: (Int, Int) -> Unit) {
    val place = { p: Offset -> onMove((p.x * most).roundToInt(), (p.y * most).roundToInt()) }
    PointsOverlay(
        width, height, if (shown) mapOf(0 to Offset(values.int("x").toFloat() / most, values.int("y").toFloat() / most)) else emptyMap(), 0,
        onPick = {}, onMove = { _, p -> place(p) }, onDone = onDone, onTap = { if (shown) { place(it); onDone() } },
    )
}
