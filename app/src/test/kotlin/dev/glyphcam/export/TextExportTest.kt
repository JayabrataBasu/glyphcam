package dev.glyphcam.export

import dev.glyphcam.cells.Marks
import dev.glyphcam.cells.Shape
import java.io.ByteArrayInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextExportTest {
    private val red = 0xFFFF0000.toInt()
    private val nearRed = 0xFFFA0302.toInt()

    /** `<&` and a gap on the first row, a smile, a dot and a backtick on the second. */
    private val marks = Marks(3, 2).apply {
        fun glyph(i: Int, c: Int, color: Int) { shape[i] = Shape.GLYPH; glyph[i] = c; this.color[i] = color }
        glyph(0, '<'.code, red); glyph(1, '&'.code, nearRed)
        glyph(3, 0x1F642, red); shape[4] = Shape.DOT; color[4] = 0xFF00FF00.toInt(); glyph(5, '`'.code, red)
    }

    private fun export(kind: TextKind, colours: TextColours = TextColours.EXACT) = textExport(marks, 0.6f, kind, colours, 0xFF102030.toInt())
    private fun parse(xml: String) = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray()))

    @Test fun plainTextKeepsGapsButNoTrailingOnes() = assertEquals("<&\n🙂●`\n", export(TextKind.TEXT))

    @Test fun markdownFenceIsLongerThanAnyInTheText() {
        marks.shape.indices.forEach { marks.shape[it] = Shape.GLYPH; marks.glyph[it] = '`'.code }
        assertEquals("````\n```\n```\n````\n", export(TextKind.MARKDOWN))
    }

    @Test fun svgIsValidAndPlacesEveryCharacter() {
        val text = parse(export(TextKind.SVG)).getElementsByTagName("text")
        assertEquals("<&🙂●`", (0 until text.length).joinToString("") { text.item(it).textContent })
        assertTrue("one x per character", text.item(0).attributes.getNamedItem("x").nodeValue.isNotBlank())
    }

    @Test fun htmlEscapesAndKeepsColours() {
        val html = export(TextKind.HTML)
        assertTrue(html, "&lt;" in html && "&amp;" in html && "#ff0000" in html && "#fa0302" in html && "#102030" in html)
        assertFalse("nothing is loaded from the network", "http" in html)
    }

    @Test fun compactJoinsColoursThatLookAlike() {
        val html = export(TextKind.HTML, TextColours.COMPACT)
        assertTrue(html, "&lt;&amp;</span>" in html)
    }

    @Test fun oneColourHasNoSpans() = assertFalse("<span" in export(TextKind.HTML, TextColours.ONE))

    @Test fun jsonHoldsRowsAndColours() {
        val root = JSONObject(export(TextKind.JSON))
        assertEquals(listOf(3, 2), listOf(root.getInt("columns"), root.getInt("rows")))
        assertEquals("<& ", root.getJSONArray("text").getString(0))
        assertEquals("#00ff00", root.getJSONArray("colours").getJSONArray(1).getString(1))
        assertTrue(root.getJSONArray("colours").getJSONArray(0).isNull(2))
    }
}
