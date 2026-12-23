package dev.glyphcam.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Ink = Color(0xFF0B0B0C)
val Panel = Color(0xFF151517)
val Raised = Color(0xFF232326)
val Line = Color(0xFF3A3A3E)
val Paper = Color(0xFFF3EFE6)
val Muted = Color(0xFF9C988F)
val Amber = Color(0xFFFFB347)

private val colors = darkColorScheme(
    primary = Amber, onPrimary = Ink, secondary = Amber, onSecondary = Ink,
    background = Ink, onBackground = Paper, surface = Ink, onSurface = Paper,
    surfaceVariant = Raised, onSurfaceVariant = Muted, outline = Line, outlineVariant = Raised,
    surfaceContainerLow = Panel, surfaceContainer = Panel, surfaceContainerHigh = Raised, surfaceContainerHighest = Raised,
    error = Color(0xFFFF7A66), onError = Ink,
)

/** Numbers, names of styles and the title are set like type on a terminal. */
val Mono = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, letterSpacing = 0.sp)

private val type = Typography().run {
    copy(
        headlineMedium = headlineMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = 34.sp, letterSpacing = (-1).sp),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.Medium, fontSize = 18.sp),
        bodyMedium = bodyMedium.copy(fontSize = 14.sp, letterSpacing = 0.sp),
        labelLarge = labelLarge.copy(fontSize = 14.sp, letterSpacing = 0.sp),
    )
}

@Composable
fun GlyphcamTheme(content: @Composable () -> Unit) = MaterialTheme(colors, typography = type, content = content)

/** One option of several. */
@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit, enabled: Boolean = true) {
    Box(
        Modifier.height(36.dp).clip(CircleShape)
            .background(if (!selected) Raised else if (enabled) Amber else Line)
            .clickable(enabled, role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (!enabled) Muted else if (selected) Ink else Paper, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
}

@Composable
fun IconAction(icon: ImageVector, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).clickable(enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, Modifier.size(24.dp), tint = if (enabled) Paper else Line) }
}

/** A large button; [filled] for the one thing most people come to do. */
@Composable
fun BigButton(text: String, icon: ImageVector?, filled: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val ink = when { !enabled -> Muted; filled -> Ink; else -> Paper }
    Row(
        modifier.height(56.dp).clip(shape)
            .background(if (filled && enabled) Amber else if (filled) Raised else Color.Transparent)
            .then(if (filled) Modifier else Modifier.border(1.dp, Line, shape))
            .clickable(enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(22.dp), tint = ink)
        Text(text, color = ink, style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium))
    }
}
