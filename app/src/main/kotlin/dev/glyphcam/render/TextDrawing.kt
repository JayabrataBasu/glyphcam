package dev.glyphcam.render

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import dev.glyphcam.effects.Values
import dev.glyphcam.effects.post.FONTS
import dev.glyphcam.effects.post.ONE_WEIGHT
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ceil
import kotlin.math.roundToInt

private val typefaces = ConcurrentHashMap<String, Typeface>()

/** The font in the wanted weight: a file of its own, a setting inside the file, or as it is. */
fun typefaceOf(assets: AssetManager, font: String, weight: Int): Typeface = typefaces.getOrPut("$font $weight") {
    val file = FONTS.getValue(font)
    // The nearest heavier file, for fonts without a 600.
    val own = listOf(600, 800).filter { weight in 401..it }.map { "$file-$it.ttf" }.firstOrNull { it in assets.list("fonts").orEmpty() }
    val built = if (own != null) Typeface.Builder(assets, "fonts/$own").build()
    else Typeface.Builder(assets, "fonts/$file.ttf").setFontVariationSettings("'wght' $weight").setWeight(weight).build()
    built ?: Typeface.DEFAULT
}

/** Draws the words onto [picture]. Sizes follow its width, so preview and export agree. */
fun drawText(assets: AssetManager, picture: Bitmap, values: Values) {
    val text = values.string("text")
    if (text.isBlank()) return
    val unit = picture.width / 1080f
    val alpha = values.int("opacity") / 100f
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        typeface = typefaceOf(assets, values.string("font"), values.string("weight").toInt())
        textSize = values.int("size") / 100f * picture.width
        letterSpacing = values.int("tracking") / 100f
        isFakeBoldText = values.string("weight") == "800" && values.string("font") in ONE_WEIGHT
        if (values.bool("italic")) textSkewX = -0.21f
    }
    val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, (picture.width * 0.94f).roundToInt().coerceAtLeast(1))
        .setAlignment(
            when (values.string("align")) {
                "Left" -> Layout.Alignment.ALIGN_NORMAL
                "Right" -> Layout.Alignment.ALIGN_OPPOSITE
                else -> Layout.Alignment.ALIGN_CENTER
            },
        ).setIncludePad(false).build()
    // The block is as wide as its longest line, so that its position means the middle of the words.
    val left = (0 until layout.lineCount).minOf { layout.getLineLeft(it) }
    val right = (0 until layout.lineCount).maxOf { layout.getLineRight(it) }
    val canvas = Canvas(picture)
    canvas.translate(
        values.int("x") / 1000f * picture.width - (left + right) / 2,
        values.int("y") / 1000f * picture.height - layout.height / 2f,
    )
    if (values.bool("shadow")) {
        val spread = values.int("shadowSpread") * unit
        val blur = values.int("shadowBlur") * unit
        val shade = Color.argb((255 * alpha * values.int("shadowOpacity") / 100f).roundToInt(), 0, 0, 0)
        val filter = if (blur > 0f) BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL) else null
        canvas.save()
        canvas.translate(values.int("shadowX") * unit, values.int("shadowY") * unit)
        if (values.string("shadowType") == "Box") {
            val margin = 0.3f * paint.textSize + spread
            val box = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = shade; maskFilter = filter }
            canvas.drawRect(left - margin, -margin, ceil(right) + margin, layout.height + margin, box)
        } else {
            paint.color = shade
            paint.maskFilter = filter
            if (spread > 0f) {
                paint.style = Paint.Style.FILL_AND_STROKE
                paint.strokeWidth = 2 * spread
                paint.strokeJoin = Paint.Join.ROUND
            }
            layout.draw(canvas)
            paint.maskFilter = null
            paint.style = Paint.Style.FILL
        }
        canvas.restore()
    }
    paint.color = values.color("colour")
    paint.alpha = (255 * alpha).roundToInt()
    layout.draw(canvas)
}
