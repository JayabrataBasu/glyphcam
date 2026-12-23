package dev.glyphcam.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.glyphcam.photo.CameraScreen

/** Decides which screen is showing. */
@Composable
fun App(vm: EditorViewModel) {
    val photo = vm.photo
    val cropped = vm.cropped
    val draft = vm.cropDraft
    when {
        vm.busy -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        vm.screen == Screen.CAMERA -> CameraScreen(
            onPhoto = vm::open,
            onError = { vm.closeCamera(); vm.message = it },
            onCancel = vm::closeCamera,
        )
        vm.screen == Screen.CROP && photo != null && draft != null ->
            CropScreen(photo, draft, onChange = vm::changeCrop, onDone = vm::crop, onCancel = vm::back)
        vm.screen == Screen.EDIT && cropped != null -> EditorScreen(vm, cropped)
        else -> StartScreen(vm.message, { vm.message = it }, onCamera = vm::openCamera, onPicked = vm::open)
    }
}
