package dev.glyphcam.export

import dev.glyphcam.cells.Marks
import dev.glyphcam.cells.Shape
import dev.glyphcam.effects.Style
import dev.glyphcam.effects.character.AsciiStudio
import dev.glyphcam.effects.character.Beacon
import dev.glyphcam.effects.character.Block
import dev.glyphcam.effects.character.Braille
import dev.glyphcam.effects.character.Characters
import dev.glyphcam.effects.character.Cross
import dev.glyphcam.effects.character.Diagonal
import dev.glyphcam.effects.character.Diamond
import dev.glyphcam.effects.character.Dots
import dev.glyphcam.effects.character.Keycap
import dev.glyphcam.effects.character.Lines
import dev.glyphcam.effects.character.Mixed
import org.json.JSONArray
import org.json.JSONObject

enum class TextKind(val label: String, val extension: String, val mime: String) {
    TEXT("Text", "txt", "text/plain"),
    HTML("HTML", "html", "text/html"),
    SVG("SVG", "svg", "image/svg+xml"),
    JSON("JSON", "json", "application/json"),
    MARKDOWN("Markdown", "md", "text/markdown"),
}

/** COMPACT rounds colours so that neighbours can share one, which makes the file several times smaller. */
enum class TextColours(val label: String) { EXACT("Exact colours"), COMPACT("Compact"), ONE("One colour") }

private val TEXT_STYLES = setOf<Style>(Characters, AsciiStudio, Beacon, Keycap, Block, Dots, Mixed, Braille, Cross, Diamond, Lines, Diagonal)

/** Styles made of marks that also exist as characters. */
fun canBeText(style: Style) = style in TEXT_STYLES

private fun character(marks: Marks, i: Int): Int = when (marks.shape[i]) {
    Shape.NONE -> ' '.code
    Shape.GLYPH, Shape.KEY -> marks.glyph[i].takeIf { it > ' '.code } ?: ' '.code
    Shape.DOT -> '●'.code
    Shape.CROSS -> '+'.code
    Shape.DIAMOND -> '◆'.code
    Shape.HLINE -> '─'.code
    Shape.DIAGONAL -> '╱'.code
    Shape.VLINE -> '│'.code
    Shape.CROSSED -> '╳'.code
    Shape.CHECKER -> '▒'.code
    else -> '■'.code
}

private fun hex(color: Int) = "#%06x".format(color and 0xFFFFFF)

/** Sixteen steps per channel. */
private fun rounded(color: Int): Int {
    fun step(shift: Int) = (((color shr shift and 0xFF) + 8) / 17).coerceAtMost(15) * 17 shl shift
    return step(16) or step(8) or step(0)
}

private fun escaped(c: Int) = when (c) {
    '<'.code -> "&lt;"
    '>'.code -> "&gt;"
    '&'.code -> "&amp;"
    else -> String(Character.toChars(c))
}

/** Neighbours in a row with the same colour. A space has no colour of its own and joins what is before it. */
private class Run(val start: Int, val color: Int) { val characters = ArrayList<Int>() }

private fun runs(marks: Marks, row: Int, colours: TextColours): List<Run> {
    val runs = ArrayList<Run>()
    val last = (0 until marks.cols).lastOrNull { character(marks, row * marks.cols + it) != ' '.code } ?: return runs
    for (x in 0..last) {
        val i = row * marks.cols + x
        val c = character(marks, i)
        // On a key the character has a colour of its own, but the key is what one sees.
        val color = when (colours) {
            TextColours.EXACT -> marks.color[i] and 0xFFFFFF
            TextColours.COMPACT -> rounded(marks.color[i])
            TextColours.ONE -> 0xFFFFFF
        }
        if (runs.isEmpty() || c != ' '.code && color != runs.last().color) runs += Run(x, color)
        runs.last().characters += c
    }
    return runs
}

private fun plain(marks: Marks) = (0 until marks.rows).joinToString("") { y ->
    buildString { for (x in 0 until marks.cols) appendCodePoint(character(marks, y * marks.cols + x)) }.trimEnd() + "\n"
}

/** [aspect] is a cell's width divided by its height; [background] the colour behind the characters. */
fun textExport(marks: Marks, aspect: Float, kind: TextKind, colours: TextColours, background: Int): String = when (kind) {
    TextKind.TEXT -> plain(marks)
    TextKind.MARKDOWN -> plain(marks).let { text ->
        val longest = Regex("`+").findAll(text).maxOfOrNull { it.value.length } ?: 0
        val fence = "`".repeat(maxOf(3, longest + 1))
        "$fence\n$text$fence\n"
    }
    TextKind.HTML -> buildString {
        append("<!DOCTYPE html>\n<html><head><meta charset=\"utf-8\"><title>glyphcam</title><style>\n")
        append("body{margin:0;background:${hex(background)}}\n")
        append("pre{margin:0;padding:1em;color:#ffffff;font:10px/${"%.2f".format(java.util.Locale.ROOT, 6 / aspect)}px monospace}\n</style></head><body><pre>")
        for (y in 0 until marks.rows) {
            for (run in runs(marks, y, colours)) {
                val text = run.characters.joinToString("", transform = ::escaped)
                if (colours == TextColours.ONE) append(text) else append("<span style=\"color:${hex(run.color)}\">$text</span>")
            }
            append('\n')
        }
        append("</pre></body></html>\n")
    }
    TextKind.SVG -> buildString {
        val h = 10f
        val w = h * aspect
        fun n(v: Float) = "%.1f".format(java.util.Locale.ROOT, v).removeSuffix(".0")
        append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 ${n(marks.cols * w)} ${n(marks.rows * h)}\" font-family=\"monospace\" font-size=\"${n(minOf(h, w / 0.6f))}\" text-anchor=\"middle\">\n")
        append("<rect width=\"100%\" height=\"100%\" fill=\"${hex(background)}\"/>\n")
        for (y in 0 until marks.rows) for (run in runs(marks, y, colours)) {
            // Each character gets its own place, so that the picture does not depend on the font's widths.
            val shown = run.characters.withIndex().filter { it.value != ' '.code }
            // An SVG place belongs to a UTF-16 unit; the second half of a pair takes the place of the first.
            val places = shown.joinToString(" ") { (i, c) -> n((run.start + i + 0.5f) * w).let { if (Character.charCount(c) == 2) "$it $it" else it } }
            if (shown.isNotEmpty()) append("<text x=\"$places\" y=\"${n((y + 0.8f) * h)}\" fill=\"${hex(run.color)}\">${shown.joinToString("") { escaped(it.value) }}</text>\n")
        }
        append("</svg>\n")
    }
    TextKind.JSON -> JSONObject()
        .put("columns", marks.cols).put("rows", marks.rows).put("cellAspect", aspect.toDouble()).put("background", hex(background))
        .put("text", JSONArray().apply {
            for (y in 0 until marks.rows) put(buildString { for (x in 0 until marks.cols) appendCodePoint(character(marks, y * marks.cols + x)) })
        })
        .put("colours", JSONArray().apply {
            if (colours != TextColours.ONE) for (y in 0 until marks.rows) put(JSONArray().apply {
                for (x in 0 until marks.cols) {
                    val i = y * marks.cols + x
                    put(if (marks.shape[i] == Shape.NONE) JSONObject.NULL else hex(if (colours == TextColours.COMPACT) rounded(marks.color[i]) else marks.color[i]))
                }
            })
        }).toString()
}
