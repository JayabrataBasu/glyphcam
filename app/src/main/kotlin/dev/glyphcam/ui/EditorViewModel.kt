package dev.glyphcam.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dev.glyphcam.depth.DepthFinder
import dev.glyphcam.depth.DepthSource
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
import dev.glyphcam.motion.loopOf
import dev.glyphcam.render.FlowDrawer
import dev.glyphcam.render.MovingDrawer
import dev.glyphcam.video.VideoDepth
import dev.glyphcam.video.VideoReader
import dev.glyphcam.render.drawLook
import dev.glyphcam.render.drawMockup
import dev.glyphcam.export.ClipKind
import dev.glyphcam.export.Format
import dev.glyphcam.export.LONGEST_GIF
import dev.glyphcam.export.LoopSource
import dev.glyphcam.export.VideoSource
import dev.glyphcam.export.exportClip
import dev.glyphcam.export.timesFor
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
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

/** Small enough for a moving preview to be smooth. */
private const val MOVING_EDGE = 960

/** At most about 30 pictures a second. */
private const val FRAME_MILLIS = 33L

private const val VIDEO = "video"
private const val PHOTO = "photo"
private const val CROP = "crop"
private const val DRAFT = "draft"
private const val STATE = "state"

/** The video that is open. */
class Clip(val file: File, val seconds: Float)

/** The photo or video, its crop, the chosen look and the preview. Survives rotation and being closed by Android. */
class EditorViewModel @JvmOverloads constructor(
    app: Application,
    private val saved: SavedStateHandle,
    draw: Draw? = null,
) : AndroidViewModel(app) {
    private val renderer by lazy { Renderer(app.assets) }
    private val finder = DepthFinder(app.assets)
    private val flows by lazy { FlowDrawer(renderer, app.assets) }
    private val draw: Draw = draw ?: { photo, s, w, h -> drawLook(renderer, app.assets, photo, s, w, h, finder = finder, flows = flows) }
    private val moving by lazy { MovingDrawer(renderer, app.assets, flows) }
    private val videoDepth = VideoDepth(finder)

    /** Draws a moment of a look that moves, or a picture of a video. */
    private val drawMoment: (Bitmap, EditorState, Int, Int, Float, DepthSource) -> Bitmap =
        draw?.let { d -> { photo, s, w, h, _, _ -> d(photo, s, w, h) } } ?: { photo, s, w, h, phase, depth -> moving.draw(photo, s, w, h, phase, depth) }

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
    private class Request(val state: EditorState)

    /** Only the newest request is kept, so settings changed during a render skip straight to the last one. */
    private val requests = MutableStateFlow<Request?>(null)

    /** Set while a video is open, null for a photo. */
    var clip by mutableStateOf<Clip?>(null)
        private set

    /** The moment of the video that is shown, in seconds. */
    var position by mutableFloatStateOf(0f)
        private set
    var playing by mutableStateOf(true)
        private set

    /** The picture of the video that is shown, cropped. */
    private var frame by mutableStateOf<Bitmap?>(null)

    /** The picture without its look. */
    val source: Bitmap? get() = frame ?: cropped
    private var reader: VideoReader? = null

    /** A reader must not be used from two threads at once. */
    private val videoThread = Dispatchers.IO.limitedParallelism(1)
    private var seekTo: Float? = null
    private var onScreen = true
    private var movedFor = 0f
    private var lastFrameAt = 0L
    private var clipJob: Job? = null

    private val store = LooksStore(File(app.filesDir, "saved-looks.json"), Registry.styles)

    /** Saved looks and favourite styles. */
    var kept by mutableStateOf(Kept())
        private set

    /** The user's photo in each saved look, by the look's id. */
    var lookPictures by mutableStateOf<Map<Long, Bitmap>>(emptyMap())
        private set
    private var lookPicturesOf: Bitmap? = null

    init {
        viewModelScope.launch { requests.filterNotNull().collect(::serve) }
        viewModelScope.launch { kept = withContext(Dispatchers.IO) { store.load() } }
        saved.get<String>(PHOTO)?.let { restore(File(it), saved.get<Boolean>(VIDEO) == true) }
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
                val video = context.contentResolver.getType(uri).orEmpty().startsWith("video/")
                val file = File(context.filesDir, if (video) "video" else "photo")
                val incoming = File(file.path + ".new")
                val loaded = try {
                    withContext(Dispatchers.IO) { copy(context, uri, incoming) }
                    val first = if (video) openVideo(incoming, file) else { closeVideo(); loadPhoto(context.contentResolver, Uri.fromFile(incoming)) }
                    withContext(Dispatchers.IO) {
                        if (!incoming.renameTo(file)) throw IOException("Could not keep a copy")
                        // A copied video can be large; keep only what is open.
                        if (!video) File(context.filesDir, "video").delete()
                    }
                    first
                } finally {
                    withContext(NonCancellable + Dispatchers.IO) { incoming.delete() }
                }
                saved[PHOTO] = file.path
                saved[VIDEO] = video
                saved.remove<IntArray>(CROP)
                changeCrop(CropDraft(Ratio.FREE, centeredCrop(loaded.width, loaded.height, Ratio.FREE, 0)))
                exportState = if (exportState.busy) exportState else ExportState.Idle
                cropped = null
                preview = null
                photo = loaded
                screen = Screen.CROP
            } catch (e: IOException) {
                message = "This file could not be opened"
            } catch (e: OutOfMemoryError) {
                message = "This photo is too large to open"
            } finally {
                busy = false
            }
        }
    }

    private fun copy(context: Context, uri: Uri, to: File) {
        try {
            (context.contentResolver.openInputStream(uri) ?: throw IOException("Nothing to read")).use { input ->
                to.outputStream().use { input.copyTo(it) }
            }
        } catch (e: SecurityException) {
            throw IOException("No permission to read this file", e)
        }
    }

    /** Opens the video in [from], which will be called [file], and gives its first picture. */
    private suspend fun openVideo(from: File, file: File): Bitmap {
        closeVideo()
        val (opened, first) = withContext(videoThread) {
            val r = VideoReader(getApplication<Application>().assets, from)
            try {
                r to (r.next() ?: throw IOException("The video is empty"))
            } catch (e: Throwable) {
                r.close()
                throw e
            }
        }
        reader = opened
        clip = Clip(file, opened.length / 1_000_000f)
        playing = false
        return first.picture
    }

    private fun closeVideo() {
        // After whatever is still being read.
        reader?.let { r -> CoroutineScope(videoThread).launch { r.close() } }
        reader = null
        clip = null
        frame = null
        position = 0f
        seekTo = null
        movedFor = 0f
        playing = true
    }

    private fun restore(file: File, video: Boolean) {
        busy = true
        viewModelScope.launch {
            try {
                val loaded = if (video) openVideo(file, file) else loadPhoto(getApplication<Application>().contentResolver, Uri.fromFile(file))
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

    /** The part of the photo or video that is used. */
    private var cut: CropBox? = null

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
                cut = box
                frame = null
                if (clip != null) seekTo = position
                preview = null
                message = null
                screen = Screen.EDIT
                requests.value = Request(state)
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
                closeVideo()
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
        ask()
    }

    /** Has the preview drawn again. */
    private fun ask() { if (cropped != null) requests.value = Request(state) }

    private val moves get() = playing && onScreen && screen == Screen.EDIT && exportState !is ExportState.Converting && (clip != null || loopOf(state) != null)

    fun playOrPause() { playing = !playing; ask() }

    /** Goes to a moment of the video, in seconds. */
    fun seek(seconds: Float) { seekTo = seconds; ask() }

    /** Nothing plays while the app cannot be seen. */
    fun onScreen(on: Boolean) { onScreen = on; if (on) ask() }

    /** Draws the preview, and goes on drawing while something moves and nothing newer is asked for. */
    private suspend fun serve(request: Request) {
        do {
            val now = System.nanoTime()
            val passed = if (moves && lastFrameAt != 0L) ((now - lastFrameAt) / 1e9f).coerceAtMost(1f) else 0f
            lastFrameAt = if (moves) now else 0L
            if (clip != null) showFrame(passed) else movedFor += passed
            renderPreview()
            if (!moves) return
            delay((FRAME_MILLIS - (System.nanoTime() - now) / 1_000_000).coerceAtLeast(1))
        } while (requests.value === request)
    }

    /** Reads the picture of the video that is due, [passed] seconds after the last one. Slow looks pass pictures over instead of falling behind. */
    private suspend fun showFrame(passed: Float) {
        val from = reader ?: return
        val box = cut ?: return
        val jump = seekTo
        seekTo = null
        if (jump == null && !moves) return
        try {
            val next = withContext(videoThread) {
                val f = if (jump != null) from.at((jump * 1_000_000).toLong()) else from.next(((position + passed) * 1_000_000).toLong()) ?: from.at(0)
                f?.let { applyCrop(it.picture, box) to it.time }
            } ?: return
            if (reader !== from || cut != box) return
            frame = next.first
            position = next.second / 1_000_000f
        } catch (e: IOException) {
            playing = false
            message = e.message
        }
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

    private suspend fun renderPreview() {
        val whole = cropped ?: return
        val picture = source ?: return
        val look = state
        val loop = loopOf(look)
        val (w, h) = fitWithin(picture.width, picture.height, if (moves) MOVING_EDGE else PREVIEW_EDGE)
        val video = clip != null
        val phase = loop?.let { (if (video) position else movedFor) / it.seconds % 1f } ?: 0f
        videoDepth.time = (position * 1_000_000).toLong()
        try {
            val drawn = withContext(Dispatchers.Default) {
                if (video || loop != null) drawMoment(picture, look, w, h, phase, if (video) videoDepth else finder) else draw(picture, look, w, h)
            }
            if (whole === cropped) {
                preview = drawn
                message = null
                if (thumbnailsOf !== whole) makeThumbnails(whole)
            }
        } catch (e: OutOfMemoryError) {
            message = "Not enough memory to draw the preview"
        } catch (e: RuntimeException) {
            if (e is CancellationException) throw e
            message = "The preview could not be drawn: ${e.message}"
        }
    }

    /** What can be saved of a look that moves or a video. */
    fun clipKinds(): List<ClipKind> {
        val video = clip
        return if (video != null) ClipKind.entries.filter { it != ClipKind.GIF || video.seconds <= LONGEST_GIF } else if (loopOf(state) != null) ClipKind.entries else emptyList()
    }

    fun exportClip(kind: ClipKind) {
        val picture = cropped ?: return
        val box = cut ?: return
        val look = state
        val video = clip
        val loop = loopOf(look)
        if (exportState.busy || video == null && loop == null) return
        exportState = ExportState.Converting(0f)
        clipJob = viewModelScope.launch {
            try {
                val depth = VideoDepth(finder)
                val result = exportClip(getApplication(), kind, onPart = { part -> viewModelScope.launch { if (exportState is ExportState.Converting) exportState = ExportState.Converting(part) } }) {
                    if (video != null) VideoSource(getApplication<Application>().assets, video.file, box) { frame, time, w, h ->
                        depth.time = time
                        drawMoment(frame, look, w, h, loop?.let { time / 1_000_000f / it.seconds % 1f } ?: 0f, depth)
                    } else LoopSource(picture, loop!!, timesFor(loop, kind)) { phase, w, h -> drawMoment(picture, look, w, h, phase, finder) }
                }
                exportState = result.fold(
                    onSuccess = { soundLost -> ExportState.Saved(kind.folder, if (soundLost) ", without its sound: this kind cannot be copied" else "") },
                    onFailure = { ExportState.Failed("It could not be saved: ${if (it is OutOfMemoryError) "not enough memory" else it.message ?: "unknown error"}", null) },
                )
            } catch (e: CancellationException) {
                exportState = ExportState.Idle
                throw e
            } finally {
                ask()
            }
        }
    }

    fun stopExport() { clipJob?.cancel() }

    fun export(scale: Int, format: Format) {
        val picture = source ?: return
        if (exportState.busy) return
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
        val picture = source ?: return
        val look = state
        if (exportState.busy) return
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
        val picture = source ?: return
        val look = state
        val style = styleOf(look.styleId) as? CellStyle ?: return
        if (exportState.busy) return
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
        if (!exportState.busy) exportState = ExportState.Idle
    }

    override fun onCleared() {
        closeVideo()
        renderer.close()
    }
}
