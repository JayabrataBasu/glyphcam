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
import java.io.OutputStream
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
const val TEXT_FOLDER = "Download/glyphcam"
private const val EXPORT_EDGE = 2048

/** 1x is the cropped photo with its long side at most 2048 pixels; the other scales multiply that. */
fun exportSize(cropW: Int, cropH: Int, scale: Int): Pair<Int, Int> {
    val (w, h) = fitWithin(cropW, cropH, EXPORT_EDGE)
    return w * scale to h * scale
}

/** Draws the picture at full size and saves it to the gallery. Nothing is left behind if it fails. */
suspend fun export(
    context: Context, photo: Bitmap, state: EditorState, scale: Int, format: Format, draw: Draw,
): Result<Uri> {
    val (w, h) = exportSize(photo.width, photo.height, scale)
    return exportPicture(context, format) { draw(photo, state, w, h) }
}

/** Saves what [make] draws to the gallery. */
suspend fun exportPicture(context: Context, format: Format, make: () -> Bitmap): Result<Uri> = withContext(Dispatchers.IO) {
    try {
        Result.success(save(context, make(), format))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    } catch (e: OutOfMemoryError) {
        Result.failure(e)
    }
}

/** Saves a text file to the phone's downloads. */
suspend fun exportText(context: Context, text: String, kind: TextKind): Result<Uri> = withContext(Dispatchers.IO) {
    try {
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        Result.success(save(context, collection, TEXT_FOLDER, kind.extension, kind.mime) { it.write(text.toByteArray()) })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun save(context: Context, picture: Bitmap, format: Format): Uri =
    save(context, MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), FOLDER, format.extension, format.mime) {
        // JPG has no transparency; the encoder writes the colours as already mixed with black.
        if (!picture.compress(format.encoder, format.quality, it)) throw IOException("The picture could not be written")
    }

private fun save(context: Context, collection: Uri, folder: String, extension: String, mime: String, write: (OutputStream) -> Unit): Uri =
    saveTo(context, collection, folder, extension, mime) { uri ->
        (context.contentResolver.openOutputStream(uri) ?: throw IOException("The new file could not be opened")).use(write)
    }

/** Makes a file the phone's other apps see only once [write] has filled it, and removes it if that fails. */
internal fun saveTo(context: Context, collection: Uri, folder: String, extension: String, mime: String, write: (Uri) -> Unit): Uri {
    val resolver = context.contentResolver
    val name = "glyphcam_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
    val uri = resolver.insert(
        collection,
        ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$name.$extension")
            put(MediaStore.Images.Media.MIME_TYPE, mime)
            put(MediaStore.Images.Media.RELATIVE_PATH, folder)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        },
    ) ?: throw IOException("The phone did not accept a new file")
    try {
        write(uri)
        resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        return uri
    } catch (e: Throwable) {
        resolver.delete(uri, null, null)
        throw e
    }
}
