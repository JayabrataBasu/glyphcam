package dev.glyphcam.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import dev.glyphcam.render.fitWithin
import dev.glyphcam.ui.Draw
import dev.glyphcam.ui.EditorState
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class Format(val extension: String, val mime: String, val encoder: Bitmap.CompressFormat, val quality: Int) {
    PNG("png", "image/png", Bitmap.CompressFormat.PNG, 100),
    JPG("jpg", "image/jpeg", Bitmap.CompressFormat.JPEG, 95),
}

const val FOLDER = "Pictures/glyphcam"
private const val EXPORT_EDGE = 2048

/** 1x is the cropped photo with its long side at most 2048 pixels; the other scales multiply that. */
fun exportSize(cropW: Int, cropH: Int, scale: Int): Pair<Int, Int> {
    val (w, h) = fitWithin(cropW, cropH, EXPORT_EDGE)
    return w * scale to h * scale
}

/** Draws the picture at full size and saves it to the gallery. Nothing is left behind if it fails. */
suspend fun export(
    context: Context, photo: Bitmap, state: EditorState, scale: Int, format: Format, draw: Draw,
): Result<Uri> = withContext(Dispatchers.IO) {
    try {
        val (w, h) = exportSize(photo.width, photo.height, scale)
        Result.success(save(context, draw(photo, state, w, h), format))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    } catch (e: OutOfMemoryError) {
        Result.failure(e)
    }
}

private fun save(context: Context, picture: Bitmap, format: Format): Uri {
    val resolver = context.contentResolver
    val name = "glyphcam_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
    val uri = resolver.insert(
        MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
        ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$name.${format.extension}")
            put(MediaStore.Images.Media.MIME_TYPE, format.mime)
            put(MediaStore.Images.Media.RELATIVE_PATH, FOLDER)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        },
    ) ?: throw IOException("The gallery did not accept a new picture")
    try {
        (resolver.openOutputStream(uri) ?: throw IOException("The new picture could not be opened")).use {
            // JPG has no transparency; the encoder writes the colours as already mixed with black.
            if (!picture.compress(format.encoder, format.quality, it)) throw IOException("The picture could not be written")
        }
        resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        return uri
    } catch (e: Throwable) {
        resolver.delete(uri, null, null)
        throw e
    }
}
