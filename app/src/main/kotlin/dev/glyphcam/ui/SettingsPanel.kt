package dev.glyphcam.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.ColorPick
import dev.glyphcam.effects.EffectDescriptor
import dev.glyphcam.effects.TextInput
import dev.glyphcam.effects.Toggle
import dev.glyphcam.effects.Values
import dev.glyphcam.effects.Slider as SliderSetting

/** Controls for any effect, built from its descriptor: one tab per group of settings. */
@Composable
fun SettingsPanel(effect: EffectDescriptor, values: Values, onChange: (String, Any) -> Unit, onDone: () -> Unit, header: @Composable () -> Unit = {}) {
    val groups = effect.settings.map { it.group }.distinct()
    var chosen by remember { mutableStateOf<String?>(null) }
    // Opens on the style's own settings, which come right after the backdrop.
    val group = chosen?.takeIf { it in groups } ?: groups.firstOrNull { it != "Backdrop" } ?: groups.first()
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(Panel)) {
        header()
        // One group needs no tabs.
        if (groups.size > 1) Row(Modifier.fillMaxWidth().padding(12.dp, 6.dp, 12.dp, 0.dp)) {
            for (name in groups) Column(
                Modifier.weight(1f).clip(CircleShape).clickable(role = Role.Tab) { chosen = name }
                    .semantics { selected = name == group }.padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(name, color = if (name == group) Paper else Muted, style = MaterialTheme.typography.labelLarge)
                Box(Modifier.padding(top = 5.dp).size(4.dp).background(if (name == group) Amber else Panel, CircleShape))
            }
        }
        key(effect.id, group) {
            Column(
                Modifier.fillMaxWidth().height(208.dp).verticalScroll(rememberScrollState()).padding(20.dp, 4.dp, 20.dp, 12.dp),
            ) {
                for (setting in effect.settings) if (setting.group == group && setting.visibleWhen(values)) key(setting.id) {
                    val change = { value: Any -> onChange(setting.id, value) }
                    val changeOnce = { value: Any -> onChange(setting.id, value); onDone() }
                    when (setting) {
                        is SliderSetting -> SliderRow(setting, values.int(setting.id), change, onDone)
                        is Choice -> ChoiceRow(setting, values.string(setting.id), changeOnce)
                        is Toggle -> ToggleRow(setting, values.bool(setting.id), changeOnce)
                        is TextInput -> TextRow(setting, values.string(setting.id), change, onDone)
                        is ColorPick -> ColorRow(setting, values.color(setting.id), changeOnce)
                    }
                }
            }
        }
    }
}

@Composable
private fun SliderRow(setting: SliderSetting, value: Int, onChange: (Any) -> Unit, onDone: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(setting.label, Modifier.width(104.dp), color = Muted, style = MaterialTheme.typography.bodyMedium)
        ThinSlider(setting.label, value, setting.min, setting.max, { if (it != value) onChange(it) }, onDone, Modifier.weight(1f))
        Text("$value", Modifier.width(40.dp), textAlign = TextAlign.End, style = Mono)
    }
}

@Composable
private fun ChoiceRow(setting: Choice, value: String, onChange: (Any) -> Unit) {
    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(setting.label, Modifier.width(104.dp), color = Muted, style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (option in setting.options) Pill(option, option == value, onClick = { onChange(option) })
        }
    }
}

@Composable
private fun ToggleRow(setting: Toggle, value: Boolean, onChange: (Any) -> Unit) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(setting.label, color = Muted, style = MaterialTheme.typography.bodyMedium)
        Switch(
            value, onChange,
            colors = SwitchDefaults.colors(uncheckedTrackColor = Raised, uncheckedBorderColor = Line, uncheckedThumbColor = Muted),
        )
    }
}

@Composable
private fun TextRow(setting: TextInput, value: String, onChange: (Any) -> Unit, onDone: () -> Unit) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value, onChange,
        Modifier.fillMaxWidth().onFocusChanged { if (!it.isFocused) onDone() },
        label = { Text(setting.label) },
        singleLine = setting.lines == 1,
        maxLines = setting.lines,
        textStyle = Mono.copy(fontSize = 15.sp),
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = if (setting.lines == 1) ImeAction.Done else ImeAction.Default),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
    )
}

private val SWATCHES = listOf(
    0xFFFF6B4A, 0xFFFF3B30, 0xFFFF9500, 0xFFFFD60A, 0xFF34C759, 0xFF00C7BE, 0xFF32ADE6, 0xFF0A62FF,
    0xFF5E5CE6, 0xFFBF5AF2, 0xFFFF2D92, 0xFFA2845E, 0xFFFFFFFF, 0xFFAAAAAA, 0xFF555555, 0xFF000000,
).map { it.toInt() }

@Composable
private fun ColorRow(setting: ColorPick, value: Int, onChange: (Any) -> Unit) {
    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(setting.label, Modifier.width(104.dp), color = Muted, style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // The style's own colour first, so that there is a way back to it.
            for (swatch in (listOf(setting.default as Int) + SWATCHES).distinct()) Box(
                Modifier.size(40.dp).clip(CircleShape).background(Color(swatch))
                    .border(
                        if (swatch == value) 3.dp else 1.dp,
                        if (swatch == value) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape,
                    )
                    .clickable(onClickLabel = setting.label) { onChange(swatch) },
            )
        }
    }
}
