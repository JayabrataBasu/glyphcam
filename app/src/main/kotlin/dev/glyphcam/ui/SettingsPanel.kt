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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.ColorPick
import dev.glyphcam.effects.EffectDescriptor
import dev.glyphcam.effects.TextInput
import dev.glyphcam.effects.Toggle
import dev.glyphcam.effects.Values
import kotlin.math.roundToInt
import dev.glyphcam.effects.Slider as SliderSetting

/** Controls for any effect, built from its descriptor: one tab per group of settings. */
@Composable
fun SettingsPanel(effect: EffectDescriptor, values: Values, onChange: (String, Any) -> Unit, onDone: () -> Unit) {
    val groups = effect.settings.map { it.group }.distinct()
    var chosen by remember { mutableStateOf("Characters") }
    val group = chosen.takeIf { it in groups } ?: groups.first()
    Column(Modifier.fillMaxWidth()) {
        PrimaryTabRow(groups.indexOf(group)) {
            for (name in groups) Tab(name == group, onClick = { chosen = name }, text = { Text(name) })
        }
        key(effect.id, group) {
            Column(
                Modifier.fillMaxWidth().height(220.dp).verticalScroll(rememberScrollState()).padding(16.dp, 8.dp),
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
        Text(setting.label, Modifier.width(104.dp), style = MaterialTheme.typography.bodyMedium)
        Slider(
            value.toFloat(),
            onValueChange = { if (it.roundToInt() != value) onChange(it.roundToInt()) },
            Modifier.weight(1f),
            valueRange = setting.min.toFloat()..setting.max.toFloat(),
            onValueChangeFinished = onDone,
        )
        Text("$value", Modifier.width(44.dp), textAlign = TextAlign.End, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ChoiceRow(setting: Choice, value: String, onChange: (Any) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(setting.label, Modifier.width(104.dp), style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (option in setting.options) FilterChip(option == value, onClick = { onChange(option) }, label = { Text(option) })
        }
    }
}

@Composable
private fun ToggleRow(setting: Toggle, value: Boolean, onChange: (Any) -> Unit) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(setting.label, style = MaterialTheme.typography.bodyMedium)
        Switch(value, onChange)
    }
}

@Composable
private fun TextRow(setting: TextInput, value: String, onChange: (Any) -> Unit, onDone: () -> Unit) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value, onChange,
        Modifier.fillMaxWidth().onFocusChanged { if (!it.isFocused) onDone() },
        label = { Text(setting.label) },
        singleLine = true,
        textStyle = TextStyle(fontFamily = FontFamily.Monospace),
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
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
        Text(setting.label, Modifier.width(104.dp), style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (swatch in SWATCHES) Box(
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
