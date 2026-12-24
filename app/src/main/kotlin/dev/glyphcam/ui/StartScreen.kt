package dev.glyphcam.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sqrt

const val CAMERA_DENIED = "Camera permission is needed to take a photo"

@Composable
fun StartScreen(message: String?, onMessage: (String?) -> Unit, onCamera: () -> Unit, onPicked: (Uri) -> Unit) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPicked(uri)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onCamera() else onMessage(CAMERA_DENIED)
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp)) {
        HalftoneSun(Modifier.fillMaxWidth().weight(1f).padding(bottom = 28.dp))
        Text("glyphcam", style = MaterialTheme.typography.headlineMedium)
        Text("Photos, redrawn in marks.", Modifier.padding(top = 6.dp, bottom = 28.dp), color = Muted)
        if (message != null) Text(message, Modifier.padding(bottom = 16.dp), color = MaterialTheme.colorScheme.error)
        BigButton("Take a photo", Icons.Camera, filled = true, Modifier.fillMaxWidth()) {
            onMessage(null)
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
            if (granted == PackageManager.PERMISSION_GRANTED) onCamera()
            else permission.launch(Manifest.permission.CAMERA)
        }
        Spacer(Modifier.height(12.dp))
        BigButton("Choose from gallery", Icons.Gallery, filled = false, Modifier.fillMaxWidth()) {
            onMessage(null)
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
        }
    }
}

/** A shaded ball made of dots: what the app does, in one picture. */
@Composable
private fun HalftoneSun(modifier: Modifier) = Canvas(modifier) {
    val step = 13.dp.toPx()
    val radius = min(size.width, size.height) * 0.42f
    val cols = (size.width / step).toInt()
    val rows = (size.height / step).toInt()
    for (row in 0..rows) for (col in 0..cols) {
        val x = (size.width - cols * step) / 2 + col * step
        val y = (size.height - rows * step) / 2 + row * step
        val dx = (x - center.x) / radius
        val dy = (y - center.y) / radius
        val r = hypot(dx, dy)
        // Lit from the upper left inside the ball; a faint field outside it.
        val light = if (r < 1) (0.25f + 0.9f * (-0.5f * dx - 0.55f * dy + 0.67f * sqrt(1 - r * r))).coerceIn(0.12f, 1f) else 0.1f
        drawCircle(if (r < 1) lerp(Color(0xFFB4452A), Color(0xFFFFE3AE), light) else Line, step * 0.5f * sqrt(light), Offset(x, y))
    }
}
