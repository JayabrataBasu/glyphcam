package dev.glyphcam.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import dev.glyphcam.photo.CameraScreen
import dev.glyphcam.photo.applyCrop
import dev.glyphcam.photo.loadPhoto
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Decides which screen is showing. */
@Composable
fun App() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var camera by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var cropped by remember { mutableStateOf<Bitmap?>(null) }

    fun open(uri: Uri) {
        camera = false
        scope.launch {
            try {
                photo = loadPhoto(context.contentResolver, uri)
            } catch (e: IOException) {
                message = "This photo could not be opened"
            }
        }
    }

    val whole = photo
    val result = cropped
    when {
        result != null -> {
            BackHandler { cropped = null }
            Image(result.asImageBitmap(), contentDescription = "Your photo", Modifier.fillMaxSize())
        }
        whole != null -> CropScreen(
            whole,
            onDone = { box -> scope.launch { cropped = withContext(Dispatchers.Default) { applyCrop(whole, box) } } },
            onCancel = { photo = null },
        )
        camera -> CameraScreen(
            onPhoto = ::open,
            onError = { message = it; camera = false },
            onCancel = { camera = false },
        )
        else -> StartScreen(message, { message = it }, { camera = true }, ::open)
    }
}
