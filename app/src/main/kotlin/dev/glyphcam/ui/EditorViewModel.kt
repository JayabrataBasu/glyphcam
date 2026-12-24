package dev.glyphcam.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dev.glyphcam.depth.DepthFinder
import dev.glyphcam.effects.CellStyle
import dev.glyphcam.effects.EffectDescriptor
import dev.glyphcam.effects.Registry
import dev.glyphcam.effects.Style
import dev.glyphcam.effects.Values
import dev.glyphcam.effects.nextVariant
import dev.glyphcam.effects.randomValues
import dev.glyphcam.effects.post.MASK
import dev.glyphcam.effects.post.MaskShape
import dev.glyphcam.mockup.Mockup
import dev.glyphcam.flow.Flow
import dev.glyphcam.flow.Wire
import dev.glyphcam.flow.flowOf
import dev.glyphcam.render.FlowDrawer
import dev.glyphcam.render.drawLook
import dev.glyphcam.render.drawMockup
import dev.glyphcam.export.Format
import dev.glyphcam.export.FOLDER
import dev.glyphcam.export.TEXT_FOLDER
import dev.glyphcam.export.TextColours
import dev.glyphcam.export.TextKind
import dev.glyphcam.export.export
import dev.glyphcam.export.exportPicture
import dev.glyphcam.export.exportText
import dev.glyphcam.export.textExport
import dev.glyphcam.export.exportSize
import dev.glyphcam.photo.CropBox
import dev.glyphcam.photo.CropDraft
import dev.glyphcam.photo.Ratio
import dev.glyphcam.photo.applyCrop
import dev.glyphcam.photo.centeredCrop
import dev.glyphcam.photo.loadPhoto
import dev.glyphcam.render.PREVIEW_EDGE
import dev.glyphcam.render.Renderer
import dev.glyphcam.render.fitWithin
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

enum class Screen { START, CAMERA, CROP, EDIT }

fun styleOf(id: String): Style = Registry.styles.first { it.descriptor.id == id }

private fun firstState() = Registry.styles.first().descriptor.let { EditorState(it.id, it.defaults(), seed = 1) }

/** Draws a picture of the given size. Replaced in tests. */
typealias Draw = (photo: Bitmap, state: EditorState, width: Int, height: Int) -> Bitmap

private const val THUMBNAIL_EDGE = 320

/** Larger marks than usual, or they would be lost in so small a picture. */
private const val THUMBNAIL_SIZE = 44

private const val MOCKUP_WIDTH = 2160

private const val PHOTO = "photo"
private const val CROP = "crop"
private const val DRAFT = "draft"
private const val STATE = "state"

/** The photo, its crop, the chosen look and the preview. Survives rotation and being closed by Android. */
class EditorViewModel @JvmOverloads constructor(
    app: Application,
    private val saved: SavedStateHandle,
    draw: Draw? = null,
) : AndroidViewModel(app) {
    private val renderer by lazy { Renderer(app.assets) }
    private val finder = DepthFinder(app.assets)
    private val flows by lazy { FlowDrawer(renderer, app.assets) }
    private val draw: Draw = draw ?: { photo, s, w, h -> drawLook(renderer, app.assets, photo, s, w, h, finder = finder, flows = flows) }

    private val drawSmall: Draw = draw ?: { photo, s, w, h -> drawLook(renderer, app.assets, photo, s, w, h, magnify = 3f, finder = finder, flows = flows) }

    var screen by mutableStateOf(Screen.START)
        private set
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
    var photo by mutableStateOf<Bitmap?>(null)
        private set
    var cropDraft by mutableStateOf<CropDraft?>(null)
        private set
    var cropped by mutableStateOf<Bitmap?>(null)
        private set
    var preview by mutableStateOf<Bitmap?>(null)
        private set
    var state by mutableStateOf(saved.get<String>(STATE)?.let { decodeState(it, Registry.styles) } ?: firstState())
        private set
    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set

    /** A small picture of the photo in each style, by style id. */
    var thumbnails by mutableStateOf<Map<String, Bitmap>>(emptyMap())
        private set
    private var thumbnailJob: Job? = null
    private var thumbnailsOf: Bitmap? = null
    var exportState by mutableStateOf<ExportState>(ExportState.Idle)
        private set

    private val history = History(state)

    /** Not a data class: asking again for the same picture must count as a new request. */
    private class Request(val photo: Bitmap, val state: EditorState)

    /** Only the newest request is kept, so settings changed during a render skip straight to the last one. */
    private val requests = MutableStateFlow<Request?>(null)

    private val store = LooksStore(File(app.filesDir, "saved-looks.json"), Registry.styles)

    /** Saved looks and favourite styles. */
    var kept by mutableStateOf(Kept())
        private set

    /** The user's photo in each saved look, by the look's id. */
    var lookPictures by mutableStateOf<Map<Long, Bitmap>>(emptyMap())
        private set
    private var lookPicturesOf: Bitmap? = null

    init {
        viewModelScope.launch { requests.filterNotNull().collect(::renderPreview) }
        viewModelScope.launch { kept = withContext(Dispatchers.IO) { store.load() } }
        saved.get<String>(PHOTO)?.let { restore(File(it)) }
    }

    fun openCamera() { message = null; screen = Screen.CAMERA }
    fun closeCamera() { screen = Screen.START }

    /** Copies the photo into the app, so it is still there if Android closes the app. */
    fun open(uri: Uri) {
        screen = Screen.START
        message = null
        busy = true
        viewModelScope.launch {
            try {
                val context = getApplication<Application>()
                val file = File(context.filesDir, "photo")
                val loaded = withContext(Dispatchers.IO) { copyAndLoad(context, uri, file) }
                saved[PHOTO] = file.path
                saved.remove<IntArray>(CROP)
                changeCrop(CropDraft(Ratio.FREE, centeredCrop(loaded.width, loaded.height, Ratio.FREE, 0)))
                exportState = if (exportState == ExportState.Working) exportState else ExportState.Idle
                cropped = null
                preview = null
                photo = loaded
                screen = Screen.CROP
            } catch (e: IOException) {
                message = "This photo could not be opened"
            } catch (e: OutOfMemoryError) {
                message = "This photo is too large to open"
            } finally {
                busy = false
            }
        }
    }

    private suspend fun copyAndLoad(context: Context, uri: Uri, file: File): Bitmap {
        val incoming = File(file.path + ".new")
        try {
            (context.contentResolver.openInputStream(uri) ?: throw IOException("Nothing to read")).use { input ->
                incoming.outputStream().use { input.copyTo(it) }
            }
        } catch (e: SecurityException) {
            throw IOException("No permission to read this photo", e)
        }
        val loaded = loadPhoto(context.contentResolver, Uri.fromFile(incoming))
        if (!incoming.renameTo(file)) throw IOException("Could not keep a copy of the photo")
        return loaded
    }

    private fun restore(file: File) {
        busy = true
        viewModelScope.launch {
            try {
                val loaded = loadPhoto(getApplication<Application>().contentResolver, Uri.fromFile(file))
                photo = loaded
                cropDraft = saved.get<IntArray>(DRAFT)?.let { CropDraft(Ratio.entries[it[5]], boxOf(it)) }
                    ?: CropDraft(Ratio.FREE, centeredCrop(loaded.width, loaded.height, Ratio.FREE, 0))
                val c = saved.get<IntArray>(CROP)
                if (c == null) screen = Screen.CROP else crop(boxOf(c))
            } catch (e: IOException) {
                message = "The last photo could not be opened again"
            } finally {
                busy = false
            }
        }
    }

    private fun boxOf(n: IntArray) = CropBox(n[0], n[1], n[2], n[3], n[4])
    private fun numbersOf(b: CropBox) = intArrayOf(b.left, b.top, b.width, b.height, b.quarterTurns)

    /** Remembers what the crop screen shows. */
    fun changeCrop(draft: CropDraft) {
        cropDraft = draft
        saved[DRAFT] = numbersOf(draft.box) + draft.ratio.ordinal
    }

    fun crop(box: CropBox) {
        val whole = photo ?: return
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.Default) { applyCrop(whole, box) }
                saved[CROP] = numbersOf(box)
                cropped = result
                preview = null
                message = null
                screen = Screen.EDIT
                requests.value = Request(result, state)
                thumbnailJob?.cancel()
                thumbnails = emptyMap()
                thumbnailsOf = null
            } catch (e: OutOfMemoryError) {
                message = "Not enough memory to crop this photo"
            }
        }
    }

    fun back() {
        message = null
        when (screen) {
            Screen.EDIT -> {
                screen = Screen.CROP
                saved.remove<IntArray>(CROP)
            }
            Screen.CROP -> {
                screen = Screen.START
                saved.remove<String>(PHOTO)
                photo = null
                cropped = null
                preview = null
            }
            else -> screen = Screen.START
        }
    }

    /** Changes one setting straight away. Call [commit] when the change is finished, to make it one undo step. */
    fun edit(id: String, value: Any) {
        show(state.copy(values = state.values.choose(id, value)))
        historyChanged()
    }

    /** Changes a setting of an effect or of Color, switching it on if it was off. */
    fun editEffect(effect: EffectDescriptor, id: String, value: Any) {
        setEffect(effect, settingsOf(effect).choose(id, value))
    }

    fun setEffect(effect: EffectDescriptor, values: Values) {
        show(state.copy(effects = state.effects + (effect.id to values)))
        historyChanged()
    }

    /** What effects were set to when they were switched off, so that switching off and on again changes nothing. */
    private val switchedOff = HashMap<String, Values>()

    fun settingsOf(effect: EffectDescriptor): Values = state.effects[effect.id] ?: switchedOff[effect.id] ?: effect.defaults()

    fun switchEffect(effect: EffectDescriptor, on: Boolean) {
        val values = settingsOf(effect)
        if (!on) switchedOff[effect.id] = values
        show(state.copy(effects = if (on) state.effects + (effect.id to values) else state.effects - effect.id))
        commit()
    }

    /** Replaces the painted shapes, switching the mask on. */
    fun paint(shapes: List<MaskShape>) {
        show(state.copy(effects = state.effects + (MASK.id to settingsOf(MASK)), mask = shapes))
        historyChanged()
    }

    /** Moves the centre of the style. Call [commit] at the end of the drag. */
    fun moveCentre(x: Int, y: Int) {
        show(state.copy(values = state.values.with("x", x).with("y", y)))
        historyChanged()
    }

    fun commit() {
        history.push(state)
        historyChanged()
    }

    fun chooseStyle(id: String) {
        if (id == state.styleId) return
        show(state.copy(styleId = id, values = styleOf(id).descriptor.defaults()))
        commit()
    }

    // A change still being made, such as text being typed, becomes its own step first.
    fun undo() { commit(); show(history.undo()); historyChanged() }
    fun redo() { commit(); show(history.redo()); historyChanged() }

    private fun historyChanged() {
        val unfinished = state != history.shown
        canUndo = history.canUndo || unfinished
        canRedo = history.canRedo && !unfinished
    }

    private fun show(next: EditorState) {
        state = next
        saved[STATE] = encodeState(next)
        cropped?.let { requests.value = Request(it, next) }
    }

    /** One file at a time, so that a later change is never overwritten by an earlier one. */
    private val oneFile = Dispatchers.IO.limitedParallelism(1)

    private fun change(next: Kept) {
        kept = next
        viewModelScope.launch {
            try {
                withContext(oneFile) { store.save(next) }
            } catch (e: IOException) {
                message = "Your looks could not be saved: ${e.message}"
            }
        }
    }

    fun keep(name: String) = change(kept.copy(looks = listOf(SavedLook(System.currentTimeMillis(), name, state)) + kept.looks))
    fun rename(look: SavedLook, name: String) = change(kept.copy(looks = kept.looks.map { if (it.id == look.id) it.copy(name = name) else it }))
    fun forget(look: SavedLook) = change(kept.copy(looks = kept.looks.filter { it.id != look.id }))
    fun favourite(id: String) = change(kept.copy(favourites = if (id in kept.favourites) kept.favourites - id else kept.favourites + id))

    fun use(look: SavedLook) { show(look.state); commit() }

    /** A random style with random settings; effects, mask and text stay as they are. */
    fun surprise() {
        val style = (Registry.styles - styleOf(state.styleId)).random()
        show(state.copy(flow = null, styleId = style.descriptor.id, values = randomValues(style, Random.Default), seed = Random.nextInt(1, 10_000)))
        commit()
    }

    /** Turns the look into connected boxes. The look itself is kept for [leaveFlow]. */
    fun startFlow() {
        changeFlow(flowOf(state.styleId, state.values, state.seed, state.effects))
        commit()
    }

    fun leaveFlow() {
        show(state.copy(flow = null))
        commit()
    }

    /** Call [commit] when the change is finished. */
    fun changeFlow(flow: Flow) {
        show(state.copy(flow = flow))
        historyChanged()
    }

    fun addBox(wire: Wire, type: String) {
        val flow = state.flow ?: return
        // The connection may have gone while the list was open.
        if (wire !in flow.wires()) return
        flow.insert(wire, type)?.let { changeFlow(it.first); commit() }
    }

    /** The style's next ready-made variant. */
    fun restyle() = useValues(nextVariant(styleOf(state.styleId), state.values))

    /** Other settings for the same style. */
    fun useValues(values: Values) {
        show(state.copy(values = values))
        commit()
    }

    fun vary() {
        show(state.copy(values = randomValues(styleOf(state.styleId), Random.Default), seed = Random.nextInt(1, 10_000)))
        commit()
    }

    /** The style as it came, with nothing else switched on. */
    fun reset() { show(EditorState(state.styleId, styleOf(state.styleId).descriptor.defaults(), seed = 1)); commit() }

    fun paste(text: String) {
        val look = decodeState(text, Registry.styles)
        if (look == null) message = "The clipboard holds no look" else { message = null; show(look); commit() }
    }

    /** Draws the looks that have no picture yet. */
    suspend fun drawLooks() {
        val picture = cropped ?: return
        if (lookPicturesOf !== picture) lookPictures = emptyMap()
        lookPicturesOf = picture
        val (w, h) = fitWithin(picture.width, picture.height, THUMBNAIL_EDGE)
        for (look in kept.looks) if (look.id !in lookPictures) try {
            val small = withContext(Dispatchers.Default) { drawSmall(picture, look.state, w, h) }
            lookPictures = lookPictures + (look.id to small)
        } catch (e: CancellationException) {
            throw e
        } catch (e: RuntimeException) {
            continue
        } catch (e: OutOfMemoryError) {
            return
        }
    }

    /** One style at a time, after the preview; a style that fails simply has no picture. */
    private fun makeThumbnails(picture: Bitmap) {
        thumbnailsOf = picture
        val (w, h) = fitWithin(picture.width, picture.height, THUMBNAIL_EDGE)
        thumbnailJob = viewModelScope.launch {
            for (style in Registry.styles) {
                val id = style.descriptor.id
                val look = EditorState(id, style.descriptor.defaults().let { if (style is CellStyle) it.with("size", THUMBNAIL_SIZE) else it }, 1)
                try {
                    val small = withContext(Dispatchers.Default) { drawSmall(picture, look, w, h) }
                    thumbnails = thumbnails + (id to small)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: RuntimeException) {
                    continue
                } catch (e: OutOfMemoryError) {
                    return@launch
                }
            }
        }
    }

    private suspend fun renderPreview(request: Request) {
        val (w, h) = fitWithin(request.photo.width, request.photo.height, PREVIEW_EDGE)
        try {
            val drawn = withContext(Dispatchers.Default) { draw(request.photo, request.state, w, h) }
            if (request.photo === cropped) {
                preview = drawn
                message = null
                if (thumbnailsOf !== request.photo) makeThumbnails(request.photo)
            }
        } catch (e: OutOfMemoryError) {
            message = "Not enough memory to draw the preview"
        } catch (e: RuntimeException) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            message = "The preview could not be drawn: ${e.message}"
        }
    }

    fun export(scale: Int, format: Format) {
        val picture = cropped ?: return
        if (exportState == ExportState.Working) return
        exportState = ExportState.Working
        viewModelScope.launch {
            val result = export(getApplication(), picture, state, scale, format, draw)
            exportState = result.fold(
                onSuccess = { ExportState.Saved(FOLDER) },
                onFailure = {
                    val (w, h) = exportSize(picture.width, picture.height, scale)
                    val reason = if (it is OutOfMemoryError) "not enough memory" else it.message ?: "unknown error"
                    ExportState.Failed("$w × $h could not be saved: $reason", (scale - 1).takeIf { s -> s >= 1 })
                },
            )
        }
    }

    /** Saves the finished picture in a mock-up, 2160 pixels wide. */
    fun exportMockup(mockup: Mockup) {
        val picture = cropped ?: return
        val look = state
        if (exportState == ExportState.Working) return
        exportState = ExportState.Working
        viewModelScope.launch {
            val result = exportPicture(getApplication(), Format.PNG) {
                val (w, h) = exportSize(picture.width, picture.height, 1)
                drawMockup(getApplication<Application>().assets, mockup, draw(picture, look, w, h), MOCKUP_WIDTH)
            }
            exportState = result.fold(
                onSuccess = { ExportState.Saved(FOLDER) },
                onFailure = { ExportState.Failed("The mock-up could not be saved: ${if (it is OutOfMemoryError) "not enough memory" else it.message}", null) },
            )
        }
    }

    /** Saves the characters of a character style as a text file. */
    fun exportText(kind: TextKind, colours: TextColours) {
        val picture = cropped ?: return
        val look = state
        val style = styleOf(look.styleId) as? CellStyle ?: return
        if (exportState == ExportState.Working) return
        exportState = ExportState.Working
        viewModelScope.launch {
            val result = try {
                val text = withContext(Dispatchers.Default) {
                    val (w, h) = fitWithin(picture.width, picture.height, PREVIEW_EDGE)
                    val marks = renderer.marks(picture, style, look.values, w, h, look.seed)
                    textExport(marks, style.aspect(look.values), kind, colours, marks.background)
                }
                exportText(getApplication(), text, kind)
            } catch (e: RuntimeException) {
                if (e is CancellationException) throw e
                Result.failure(e)
            }
            exportState = result.fold(
                onSuccess = { ExportState.Saved(TEXT_FOLDER) },
                onFailure = { ExportState.Failed("The file could not be saved: ${it.message}", null) },
            )
        }
    }

    /** The result has been shown in the sheet and the sheet is closed; an export still running is kept. */
    fun exportSeen() {
        if (exportState != ExportState.Working) exportState = ExportState.Idle
    }

    override fun onCleared() = renderer.close()
}
