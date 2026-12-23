package dev.glyphcam.photo

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.glyphcam.ui.Amber
import dev.glyphcam.ui.IconAction
import dev.glyphcam.ui.Icons
import dev.glyphcam.ui.Muted
import dev.glyphcam.ui.Paper
import dev.glyphcam.ui.Raised
import java.io.File
import java.util.concurrent.ExecutionException

/** Live camera view with a shutter button. The photo goes to the app's private cache. */
@Composable
fun CameraScreen(onPhoto: (Uri) -> Unit, onError: (String) -> Unit, onCancel: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var busy by remember { mutableStateOf(false) }
    val controller = remember {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_CAPTURE)
            cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
        }
    }
    // Until the camera has started, taking a photo or switching camera would throw.
    var ready by remember { mutableStateOf(false) }
    val reportError by rememberUpdatedState(onError)
    DisposableEffect(owner) {
        controller.bindToLifecycle(owner)
        val starting = controller.initializationFuture
        starting.addListener({
            try {
                starting.get()
                ready = true
            } catch (e: ExecutionException) {
                reportError("The camera could not be started")
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose { controller.unbind() }
    }
    BackHandler(onBack = onCancel)

    fun takePhoto() {
        busy = true
        val file = File(context.cacheDir, "capture.jpg")
        controller.takePicture(
            ImageCapture.OutputFileOptions.Builder(file).build(),
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    busy = false
                    onPhoto(Uri.fromFile(file))
                }

                override fun onError(exception: ImageCaptureException) {
                    busy = false
                    onError("The photo could not be taken")
                }
            },
        )
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = {
                PreviewView(it).apply {
                    scaleType = PreviewView.ScaleType.FIT_CENTER
                    this.controller = controller
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(Icons.Back, "Cancel", onClick = onCancel)
            val working = ready && !busy
            Box(
                Modifier.size(76.dp).border(3.dp, if (working) Paper else Muted, CircleShape).padding(7.dp).clip(CircleShape)
                    .background(if (working) Amber else Raised)
                    .clickable(working, onClickLabel = "Take photo", role = Role.Button, onClick = ::takePhoto)
                    .semantics { contentDescription = "Take photo" },
            )
            IconAction(Icons.Flip, "Switch camera", working) {
                val other = if (controller.cameraSelector == CameraSelector.DEFAULT_BACK_CAMERA)
                    CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                if (controller.hasCamera(other)) controller.cameraSelector = other
            }
        }
    }
}
