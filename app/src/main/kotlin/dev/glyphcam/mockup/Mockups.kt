package dev.glyphcam.mockup

/** One thing drawn in a mock-up. Places and sizes are in units of a 1000-wide layout. */
sealed interface Part

/** A rectangle; [to] makes it fade downwards into a second colour. */
class Box(val x: Float, val y: Float, val w: Float, val h: Float, val color: Long, val round: Float = 0f, val to: Long = color) : Part

/** A soft shadow. */
class Shade(val x: Float, val y: Float, val w: Float, val h: Float, val blur: Float, val strength: Float, val round: Float = 0f) : Part

/** Any shape with straight sides: x, y, x, y, ... */
class Shape(val color: Long, vararg val points: Float) : Part

/** The user's picture, cut to fill four corners given clockwise from the top left. */
class Slot(val corners: FloatArray, val round: Float = 0f) : Part

/** [x] is the left end, the middle or the right end, by [align]; [y] is the line the letters stand on. */
class Words(val text: String, val x: Float, val y: Float, val size: Float, val color: Long, val font: String = "Inter", val weight: Int = 400, val align: Align = Align.LEFT) : Part

enum class Align { LEFT, CENTER, RIGHT }

class Mockup(val id: String, val name: String, val group: String, val height: Int, val parts: List<Part>)

private const val INK = 0xFF16161A
private const val PAPER = 0xFFF6F3EC
private const val WHITE = 0xFFFFFFFF
private const val GREY = 0xFF8C8A85

private class Page(val height: Int) {
    val parts = ArrayList<Part>()
    val h = height.toFloat()

    fun back(color: Long, to: Long = color) = box(0f, 0f, 1000f, h, color, to = to)
    fun box(x: Float, y: Float, w: Float, h: Float, color: Long, round: Float = 0f, to: Long = color) { parts += Box(x, y, w, h, color, round, to) }
    fun shade(x: Float, y: Float, w: Float, h: Float, blur: Float = 30f, strength: Float = 0.35f, round: Float = 0f) { parts += Shade(x, y, w, h, blur, strength, round) }
    fun shape(color: Long, vararg points: Float) { parts += Shape(color, *points) }
    fun photo(x: Float, y: Float, w: Float, h: Float, round: Float = 0f) { parts += Slot(floatArrayOf(x, y, x + w, y, x + w, y + h, x, y + h), round) }
    fun photo(vararg corners: Float) { parts += Slot(corners) }
    fun left(text: String, x: Float, y: Float, size: Float, color: Long = INK, font: String = "Inter", weight: Int = 400) { parts += Words(text, x, y, size, color, font, weight) }
    fun middle(text: String, x: Float, y: Float, size: Float, color: Long = INK, font: String = "Inter", weight: Int = 400) { parts += Words(text, x, y, size, color, font, weight, Align.CENTER) }
    fun right(text: String, x: Float, y: Float, size: Float, color: Long = INK, font: String = "Inter", weight: Int = 400) { parts += Words(text, x, y, size, color, font, weight, Align.RIGHT) }

    /** Grey bars in place of lines of text; the last is shorter. */
    fun lines(x: Float, y: Float, w: Float, count: Int, color: Long = 0xFFD5D1C8, step: Float = 24f, thick: Float = 9f) {
        for (i in 0 until count) box(x, y + i * step, if (i == count - 1) w * 0.62f else w, thick, color, thick / 2)
    }

    /** A sheet of paper with a shadow under it. */
    fun sheet(x: Float, y: Float, w: Float, h: Float, color: Long = WHITE, round: Float = 0f) {
        shade(x + 4, y + 16, w - 8, h - 6, 34f, 0.32f, round)
        box(x, y, w, h, color, round)
    }

    /** A frame on a wall, with a mount of [mount] inside it. */
    fun frame(x: Float, y: Float, w: Float, h: Float, wood: Long, thick: Float, mount: Float) {
        shade(x + 6, y + 22, w - 6, h, 36f, 0.4f)
        box(x, y, w, h, wood)
        box(x + thick, y + thick, w - 2 * thick, h - 2 * thick, 0xFFFBFAF6)
        val i = thick + mount
        photo(x + i, y + i, w - 2 * i, h - 2 * i)
    }

    /** A phone; [inside] is given its screen: left, top, width and height. */
    fun phone(x: Float, y: Float, w: Float, body: Long = 0xFF0E0E11, inside: (Float, Float, Float, Float) -> Unit) {
        val tall = w * 2.12f
        val rim = w * 0.035f
        shade(x + 8, y + 28, w - 16, tall - 10, 46f, 0.42f, w * 0.14f)
        box(x, y, w, tall, body, w * 0.14f)
        inside(x + rim, y + rim, w - 2 * rim, tall - 2 * rim)
        box(x + w / 2 - w * 0.022f, y + rim + w * 0.035f, w * 0.044f, w * 0.044f, 0xFF000000, w * 0.022f)
    }

    /** The top of a browser window [w] wide; the page starts 46 below [y]. */
    fun browser(x: Float, y: Float, w: Float, h: Float, address: String) {
        shade(x + 6, y + 24, w - 12, h, 44f, 0.3f, 16f)
        box(x, y, w, h, WHITE, 16f)
        box(x, y, w, 46f, 0xFFE9E7E2, 16f)
        box(x, y + 26, w, 20f, 0xFFE9E7E2)
        for (i in 0..2) box(x + 20 + i * 22, y + 17, 12f, 12f, 0xFFBDB9B0, 6f)
        box(x + w * 0.25f, y + 10, w * 0.5f, 26f, WHITE, 13f)
        middle(address, x + w / 2, y + 28, 13f, GREY)
    }

    fun face(x: Float, y: Float, size: Float, color: Long = 0xFFE0B27A) { box(x, y, size, size, color, size / 2, to = 0xFFB4705A) }
}

private fun page(id: String, name: String, group: String, height: Int, draw: Page.() -> Unit) = Mockup(id, name, group, height, Page(height).apply(draw).parts)

private const val POSTERS = "Posters"
private const val PRINT = "Print"
private const val WALLS = "Walls"
private const val SCREENS = "Screens"
private const val SOCIAL = "Social"
private const val WEB = "Web"

private val posters = listOf(
    page("gallery", "Gallery", POSTERS, 1414) {
        back(PAPER); photo(70f, 70f, 860f, 1010f)
        left("OPEN", 66f, 1250f, 150f, font = "Archivo", weight = 800); left("STUDIO", 66f, 1360f, 100f, font = "Archivo", weight = 800)
        right("12–28 May", 930f, 1210f, 30f); right("Daily 10–18", 930f, 1250f, 30f); right("Free entry", 930f, 1356f, 30f, GREY)
    },
    page("concert", "Concert", POSTERS, 1414) {
        back(INK); photo(0f, 0f, 1000f, 1414f); box(0f, 700f, 1000f, 714f, 0x00000000, to = 0xF0000000)
        middle("LOUD", 500f, 1130f, 330f, WHITE, "Anton"); middle("LIVE AT THE OLD HALL · SAT 21:00", 500f, 1230f, 34f, WHITE, "Oswald", 600)
        middle("Doors 20:00", 500f, 1320f, 28f, 0xFFC9C5BC)
    },
    page("swiss", "Grid", POSTERS, 1414) {
        back(0xFFE4391F); left("form", 60f, 210f, 210f, WHITE, "Inter", 800); left("follows", 60f, 390f, 210f, WHITE, "Inter", 800)
        photo(310f, 480f, 630f, 800f); left("Lecture", 60f, 520f, 28f, WHITE, weight = 600); left("series", 60f, 556f, 28f, WHITE, weight = 600)
        left("1 – 6", 60f, 1278f, 60f, WHITE, weight = 600); left("Room 204", 310f, 1340f, 26f, WHITE)
    },
    page("film", "Film", POSTERS, 1480) {
        back(0xFF0C0D10); photo(0f, 0f, 1000f, 1100f); box(0f, 760f, 1000f, 340f, 0x000C0D10, to = 0xFF0C0D10)
        middle("THE LONG LIGHT", 500f, 1180f, 104f, PAPER, "Cormorant Garamond", 600); middle("A FILM ABOUT WAITING", 500f, 1238f, 24f, 0xFFB9A98A, "Montserrat", 600)
        middle("written, shot and cut by nobody in particular", 500f, 1360f, 22f, GREY, "Oswald"); middle("COMING SOON", 500f, 1420f, 30f, PAPER, "Montserrat", 600)
    },
    page("circle", "Circle", POSTERS, 1414) {
        back(0xFFF2C230); photo(120f, 170f, 760f, 760f, 380f); left("Sunday", 90f, 1140f, 130f, font = "DM Serif Display")
        left("market", 90f, 1262f, 130f, font = "DM Serif Display"); right("8 – 14 h", 910f, 1140f, 34f, weight = 600); right("Harbour square", 910f, 1184f, 34f)
    },
    page("split", "Half and Half", POSTERS, 1414) {
        back(0xFF1F3A34); photo(500f, 0f, 500f, 1414f); left("New", 60f, 170f, 120f, PAPER, "Instrument Serif"); left("plants", 60f, 280f, 120f, PAPER, "Instrument Serif")
        left("for old", 60f, 390f, 120f, PAPER, "Instrument Serif"); left("rooms", 60f, 500f, 120f, PAPER, "Instrument Serif")
        left("Spring list", 62f, 1300f, 30f, 0xFFA9C2B6); left("out now", 62f, 1340f, 30f, 0xFFA9C2B6)
    },
    page("strips", "Three Strips", POSTERS, 1414) {
        back(0xFFEDE8DD)
        for (i in 0..2) photo(60f + i * 300, 60f, 280f, 1060f)
        left("ONE PICTURE", 58f, 1236f, 84f, font = "Space Grotesk", weight = 700); left("THREE TIMES", 58f, 1330f, 84f, font = "Space Grotesk", weight = 700)
    },
    page("type", "Big Letters", POSTERS, 1414) {
        back(WHITE); photo(180f, 330f, 640f, 760f); middle("LOOK", 500f, 420f, 420f, 0xFF2433E0, "Anton"); middle("AGAIN", 500f, 1330f, 330f, 0xFF2433E0, "Anton")
    },
)

private val print = listOf(
    page("magazine", "Magazine Cover", PRINT, 1310) {
        back(0xFFCFCBC2, 0xFFB9B4A9); sheet(90f, 60f, 820f, 1130f); photo(90f, 60f, 820f, 1130f)
        middle("MODE", 500f, 280f, 245f, WHITE, "Playfair Display", 800); left("The quiet issue", 130f, 1000f, 54f, WHITE, "Playfair Display")
        left("Eleven rooms, one chair", 130f, 1050f, 28f, WHITE); right("No. 14", 870f, 1140f, 28f, WHITE, weight = 600)
    },
    page("spread", "Magazine Spread", PRINT, 750) {
        back(0xFFD9D5CB); sheet(60f, 80f, 880f, 580f); photo(60f, 80f, 440f, 580f); box(500f, 80f, 60f, 580f, 0x22000000, to = 0x22000000)
        left("On looking", 590f, 200f, 64f, font = "Instrument Serif"); left("slowly", 590f, 262f, 64f, font = "Instrument Serif")
        lines(592f, 320f, 140f, 11); lines(756f, 320f, 140f, 11); left("42", 880f, 635f, 14f, GREY)
    },
    page("book", "Book Cover", PRINT, 1250) {
        back(0xFFB7C4C0, 0xFF93A6A1); sheet(200f, 130f, 600f, 940f, 0xFF20302D, 6f); photo(200f, 130f, 600f, 600f)
        box(200f, 130f, 26f, 940f, 0x30000000); left("Small", 256f, 840f, 92f, PAPER, "Libre Baskerville"); left("Weather", 256f, 936f, 92f, PAPER, "Libre Baskerville")
        left("a novel", 258f, 1010f, 30f, 0xFFA8BBB5, "Libre Baskerville")
    },
    page("record", "Record Sleeve", PRINT, 1000) {
        back(0xFFE6DFD3, 0xFFD2C8B7); shade(430f, 190f, 520f, 640f, 40f, 0.35f, 300f); box(400f, 200f, 560f, 560f, 0xFF141416, 280f)
        for (i in 1..5) box(400f + i * 32, 200f + i * 32, 560f - i * 64, 560f - i * 64, if (i % 2 == 0) 0xFF141416 else 0xFF1E1E21, 280f - i * 32)
        box(590f, 390f, 180f, 180f, 0xFFE4572E, 90f); sheet(80f, 180f, 600f, 600f); photo(80f, 180f, 600f, 600f)
    },
    page("cassette", "Cassette", PRINT, 700) {
        back(0xFFF0B9A8); shade(130f, 130f, 740f, 460f, 40f, 0.35f, 24f); box(120f, 110f, 760f, 480f, 0xFF2A2A2E, 24f); photo(160f, 145f, 680f, 320f, 14f)
        box(290f, 250f, 420f, 120f, 0xFF1A1A1C, 60f); for (x in listOf(310f, 610f)) box(x, 270f, 80f, 80f, PAPER, 40f)
        left("SIDE A", 185f, 200f, 32f, WHITE, "Space Mono", 800); shape(0xFF1F1F22, 290f, 590f, 320f, 495f, 680f, 495f, 710f, 590f)
    },
    page("polaroid", "Instant Photo", PRINT, 1150) {
        back(0xFFC9A27C, 0xFFB08A66); sheet(170f, 110f, 660f, 840f, 0xFFFBFAF5, 6f); photo(215f, 160f, 570f, 590f); middle("that afternoon", 500f, 872f, 70f, 0xFF33333A, "Caveat")
    },
    page("postcard", "Postcard", PRINT, 720) {
        back(0xFF7FA3B5); sheet(80f, 80f, 840f, 550f, WHITE); photo(104f, 104f, 792f, 502f); left("Wish you were here", 140f, 555f, 66f, WHITE, "Pacifico")
    },
    page("stamp", "Stamp", PRINT, 1100) {
        back(0xFF38423F); shade(190f, 150f, 620f, 800f, 40f, 0.4f); box(180f, 130f, 640f, 820f, WHITE)
        for (i in 0..15) { box(168f + i * 42, 118f, 24f, 24f, 0xFF38423F, 12f); box(168f + i * 42, 938f, 24f, 24f, 0xFF38423F, 12f) }
        for (i in 1..19) { box(168f, 118f + i * 41.0f, 24f, 24f, 0xFF38423F, 12f); box(808f, 118f + i * 41.0f, 24f, 24f, 0xFF38423F, 12f) }
        photo(225f, 175f, 550f, 640f); left("POST", 228f, 895f, 50f, font = "Oswald", weight = 600); right("85", 772f, 898f, 72f, font = "DM Serif Display")
    },
    page("ticket", "Ticket", PRINT, 560) {
        back(0xFF2C2A4A); shade(80f, 110f, 840f, 370f, 34f, 0.45f, 20f); box(70f, 90f, 860f, 380f, PAPER, 20f); photo(70f, 90f, 380f, 380f, 20f)
        for (i in 0..11) box(716f, 104f + i * 31, 5f, 16f, 0xFFB9B4A9); for (y in listOf(66f, 446f)) box(694f, y, 48f, 48f, 0xFF2C2A4A, 24f)
        left("ADMIT", 490f, 205f, 72f, font = "Bebas Neue"); left("ONE", 490f, 275f, 72f, font = "Bebas Neue"); left("Row 7  Seat 12", 490f, 410f, 22f, GREY, "Space Mono")
        middle("0712", 822f, 300f, 50f, font = "Space Mono", weight = 800)
    },
    page("newspaper", "Newspaper", PRINT, 1350) {
        back(0xFFBDB8AC); sheet(80f, 60f, 840f, 1200f, 0xFFF3EFE4); middle("The Morning Page", 500f, 170f, 88f, font = "Playfair Display", weight = 800)
        box(120f, 200f, 760f, 3f, INK); middle("Friday · Late edition · Nothing urgent", 500f, 232f, 20f, GREY, "Libre Baskerville"); box(120f, 250f, 760f, 3f, INK)
        photo(120f, 280f, 760f, 480f); left("Picture found again after years", 120f, 836f, 50f, font = "Playfair Display", weight = 800)
        for (i in 0..2) lines(120f + i * 260, 880f, 236f, 14, 0xFFC4BFB2)
    },
    page("card", "Business Cards", PRINT, 760) {
        back(0xFFDCD6CB); sheet(130f, 90f, 560f, 320f, WHITE, 8f); photo(130f, 90f, 560f, 320f, 8f); sheet(310f, 350f, 560f, 320f, WHITE, 8f)
        left("Your Name", 350f, 440f, 44f, font = "Space Grotesk", weight = 700); left("Makes pictures", 350f, 480f, 24f, GREY); left("hello@example.com", 350f, 630f, 22f)
    },
    page("tote", "Tote Bag", PRINT, 1300) {
        back(0xFFDDE3E0); shade(200f, 420f, 600f, 790f, 50f, 0.3f)
        shape(0xFFE9DFC9, 340f, 420f, 365f, 130f, 400f, 90f, 600f, 90f, 635f, 130f, 660f, 420f, 618f, 420f, 596f, 150f, 580f, 132f, 420f, 132f, 404f, 150f, 382f, 420f)
        shape(0xFFF3EAD6, 195f, 400f, 805f, 400f, 825f, 1200f, 175f, 1200f); box(195f, 400f, 610f, 26f, 0xFFE2D7BF); photo(310f, 540f, 380f, 480f)
    },
    page("mug", "Mug", PRINT, 900) {
        back(0xFFF4D9C6, 0xFFE8BFA5); shade(250f, 690f, 480f, 70f, 40f, 0.5f, 30f)
        box(640f, 300f, 220f, 280f, 0xFFF1EEE8, 110f); box(690f, 350f, 120f, 180f, 0xFFEFCDB7, 60f)
        box(240f, 190f, 470f, 540f, 0xFFFBF9F4, 40f); photo(320f, 290f, 310f, 340f); box(240f, 230f, 70f, 460f, 0x14000000); box(640f, 230f, 70f, 460f, 0x1E000000)
    },
)

private val walls = listOf(
    page("frameoak", "Oak Frame", WALLS, 1200) { back(0xFFE9E4DA, 0xFFDAD3C6); frame(210f, 130f, 580f, 780f, 0xFFB78A58, 24f, 60f); box(0f, 1090f, 1000f, 110f, 0xFF9C7B5B) },
    page("frameblack", "Black Frame", WALLS, 1200) { back(0xFFC9D0CE, 0xFFB4BDBA); frame(170f, 180f, 660f, 660f, 0xFF17171A, 16f, 90f); box(0f, 1080f, 1000f, 12f, 0xFFE9ECEA); box(0f, 1092f, 1000f, 108f, 0xFF6E5A49) },
    page("frametrio", "Three Frames", WALLS, 800) { back(0xFFE4D5C7, 0xFFD5C3B2); for (i in 0..2) frame(80f + i * 290, 150f, 260f, 360f, 0xFF2A2623, 10f, 26f); box(0f, 700f, 1000f, 100f, 0xFF7C6350) },
    page("sofa", "Living Room", WALLS, 1000) {
        back(0xFFD8DED4, 0xFFC7CFC2); frame(280f, 80f, 440f, 440f, 0xFFF7F5EF, 14f, 24f); box(0f, 850f, 1000f, 150f, 0xFFA98A6B)
        shade(130f, 850f, 740f, 70f, 30f, 0.4f, 30f); box(130f, 610f, 740f, 220f, 0xFF4E6B5E, 40f); box(90f, 690f, 110f, 190f, 0xFF45604F, 36f); box(800f, 690f, 110f, 190f, 0xFF45604F, 36f)
        box(190f, 740f, 310f, 110f, 0xFF5B7A6B, 22f); box(502f, 740f, 310f, 110f, 0xFF5B7A6B, 22f); box(170f, 878f, 18f, 40f, 0xFF3A2C22); box(812f, 878f, 18f, 40f, 0xFF3A2C22)
    },
    page("museum", "Museum", WALLS, 750) {
        back(0xFFF3F1EC); shape(0xFFDCD8CF, 0f, 750f, 0f, 640f, 140f, 560f, 860f, 560f, 1000f, 640f, 1000f, 750f); shape(0xFFE8E5DE, 0f, 0f, 140f, 70f, 140f, 560f, 0f, 640f)
        shape(0xFFE8E5DE, 1000f, 0f, 860f, 70f, 860f, 560f, 1000f, 640f); shade(290f, 140f, 420f, 300f, 24f, 0.35f); photo(280f, 125f, 440f, 300f); box(745f, 380f, 46f, 34f, WHITE)
        box(420f, 590f, 160f, 24f, 0xFF4A3D33, 4f); box(432f, 614f, 12f, 50f, 0xFF4A3D33); box(556f, 614f, 12f, 50f, 0xFF4A3D33)
    },
    page("corridor", "Side View", WALLS, 900) {
        back(0xFFCED4DA); shape(0xFFB4BCC4, 0f, 0f, 1000f, 140f, 1000f, 700f, 0f, 900f); shape(0xFF7F8890, 0f, 900f, 1000f, 700f, 1000f, 900f)
        shape(0x44000000, 196f, 190f, 810f, 262f, 810f, 616f, 196f, 730f); photo(180f, 160f, 800f, 240f, 800f, 600f, 180f, 700f)
    },
    page("billboard", "Billboard", WALLS, 800) {
        back(0xFF7FB2DD, 0xFFE3EEF3); box(0f, 690f, 1000f, 110f, 0xFF59614F); for (x in listOf(260f, 700f)) box(x, 500f, 34f, 220f, 0xFF4B4E52)
        shade(110f, 150f, 780f, 380f, 20f, 0.25f); box(100f, 120f, 800f, 400f, 0xFF3A3D42, 6f); photo(114f, 134f, 772f, 372f)
    },
    page("busstop", "Bus Stop", WALLS, 1300) {
        back(0xFF232A36, 0xFF3B4454); box(0f, 1130f, 1000f, 170f, 0xFF1A1D23); shade(290f, 1110f, 420f, 60f, 30f, 0.7f); box(280f, 130f, 440f, 1000f, 0xFF0F1114, 14f)
        photo(310f, 160f, 380f, 860f); box(290f, 1130f, 24f, 40f, 0xFF0F1114); box(686f, 1130f, 24f, 40f, 0xFF0F1114); middle("Line 4 · 6 min", 500f, 1086f, 28f, 0xFFF2C230, "Space Mono")
    },
    page("pasted", "Pasted Up", WALLS, 1000) {
        back(0xFFA7604A); for (r in 0..19) for (c in 0..6) box(c * 170f - (r % 2) * 85, r * 52f, 162f, 44f, if ((r * 7 + c * 3) % 5 == 0) 0xFFB26C54 else 0xFF9C5641, 3f)
        for (c in 0..1) for (r in 0..1) photo(150f + c * 355, 90f + r * 415, 345f, 405f)
    },
)

private val screens = listOf(
    page("wallpaper", "Phone Wallpaper", SCREENS, 1300) {
        back(0xFFD9D2F0, 0xFFB7C6EA); phone(245f, 90f, 510f) { x, y, w, h -> photo(x, y, w, h, 56f); middle("9:41", x + w / 2, y + 230, 120f, WHITE, weight = 600); middle("Friday 12 June", x + w / 2, y + 122, 27f, WHITE) }
    },
    page("music", "Music Player", SCREENS, 1300) {
        back(0xFFF0C9B8, 0xFFE0A48F); phone(245f, 90f, 510f) { x, y, w, h ->
            box(x, y, w, h, 0xFF1C1719, 56f); photo(x + 38, y + 130, w - 76, w - 76, 18f); left("Slow Train", x + 38, y + 640, 38f, WHITE, weight = 600); left("The Parallel Lines", x + 38, y + 678, 24f, 0xFFA89B9D)
            box(x + 38, y + 728, w - 76, 6f, 0xFF4A4143, 3f); box(x + 38, y + 728, 170f, 6f, WHITE, 3f); box(x + w / 2 - 44, y + 800, 88f, 88f, WHITE, 44f)
            shape(0xFF1C1719, x + w / 2 - 12, y + 822, x + w / 2 + 22, y + 844, x + w / 2 - 12, y + 866)
        }
    },
    page("onboarding", "App Welcome", SCREENS, 1300) {
        back(0xFFCDE3D5, 0xFFA9CDB8); phone(245f, 90f, 510f) { x, y, w, h ->
            box(x, y, w, h, WHITE, 56f); photo(x, y, w, h * 0.58f, 56f); box(x, y + h * 0.52f, w, h * 0.08f, WHITE); left("Find your", x + 40, y + 670, 52f, font = "DM Sans", weight = 700); left("next walk", x + 40, y + 726, 52f, font = "DM Sans", weight = 700)
            lines(x + 40, y + 766, w - 120, 2); box(x + 40, y + 880, w - 80, 76f, 0xFF1F5C42, 38f); middle("Get started", x + w / 2, y + 927, 26f, WHITE, weight = 600)
        }
    },
    page("shop", "Shop App", SCREENS, 1300) {
        back(0xFFEFE6D6); phone(245f, 90f, 510f) { x, y, w, h ->
            box(x, y, w, h, 0xFFF7F5F1, 56f); photo(x + 30, y + 90, w - 60, 520f, 26f); left("Print No. 7", x + 32, y + 670, 36f, weight = 600); right("€45", x + w - 32, y + 670, 36f, weight = 600)
            lines(x + 32, y + 700, w - 64, 3); for (i in 0..2) photo(x + 32 + i * 92, y + 790, 78f, 78f, 14f); box(x + 32, y + 910, w - 64, 72f, INK, 18f); middle("Add to bag", x + w / 2, y + 955, 25f, WHITE, weight = 600)
        }
    },
    page("twophones", "Two Phones", SCREENS, 1000) {
        back(0xFF1F2130, 0xFF34304E); phone(110f, 150f, 350f) { x, y, w, h -> photo(x, y, w, h, 38f) }
        phone(540f, 90f, 350f, 0xFFE8E6E1) { x, y, w, h -> box(x, y, w, h, WHITE, 38f); left("Today", x + 24, y + 104, 40f, weight = 800); photo(x + 20, y + 130, w - 40, 300f, 18f); lines(x + 24, y + 456, w - 70, 3); photo(x + 20, y + 550, w - 40, 130f, 18f) }
    },
    page("laptop", "Laptop", SCREENS, 720) {
        back(0xFFE8E3DA, 0xFFCFC8BB); shade(100f, 590f, 800f, 50f, 34f, 0.45f, 20f); box(170f, 70f, 660f, 450f, 0xFF17171A, 20f); photo(188f, 88f, 624f, 400f, 6f)
        shape(0xFFB9BBBF, 170f, 520f, 830f, 520f, 920f, 600f, 80f, 600f); box(80f, 598f, 840f, 18f, 0xFF93969B, 9f); shape(0xFF9EA1A6, 420f, 560f, 580f, 560f, 592f, 592f, 408f, 592f)
    },
    page("monitor", "Monitor", SCREENS, 800) {
        back(0xFFBFD0D6, 0xFFA5BBC3); box(0f, 660f, 1000f, 140f, 0xFFD9B48C); shade(340f, 660f, 320f, 30f, 24f, 0.5f, 10f); box(455f, 540f, 90f, 120f, 0xFFB5B8BC); box(360f, 648f, 280f, 20f, 0xFFC7CACE, 8f)
        box(130f, 80f, 740f, 470f, 0xFF1A1B1E, 14f); photo(146f, 96f, 708f, 438f)
    },
    page("tablet", "Tablet", SCREENS, 1250) {
        back(0xFFF3D77B, 0xFFE8BE4C); shade(150f, 130f, 700f, 1000f, 50f, 0.4f, 50f); box(140f, 100f, 720f, 1010f, 0xFF141417, 50f); photo(172f, 132f, 656f, 946f, 24f)
    },
    page("tv", "Television", SCREENS, 720) {
        back(0xFF4B4038, 0xFF383029); shade(90f, 60f, 820f, 470f, 60f, 0.5f); box(90f, 60f, 820f, 466f, 0xFF08080A, 8f); photo(98f, 68f, 804f, 448f, 4f)
        box(120f, 590f, 760f, 80f, 0xFF8A6A4C, 6f); box(120f, 628f, 760f, 3f, 0xFF6B503A)
    },
    page("watch", "Watch", SCREENS, 1100) {
        back(0xFFE9ECEF, 0xFFD3D8DD); box(370f, 60f, 260f, 980f, 0xFF2F3A4A, 60f); shade(300f, 330f, 400f, 470f, 40f, 0.45f, 110f); box(300f, 300f, 400f, 480f, 0xFF16171A, 110f)
        photo(326f, 326f, 348f, 428f, 88f); middle("10:08", 500f, 470f, 92f, WHITE, weight = 600)
    },
)

private val social = listOf(
    page("post", "Square Post", SOCIAL, 1320) {
        back(WHITE); face(36f, 34f, 76f); left("your.name", 134f, 70f, 30f, weight = 600); left("Somewhere quiet", 134f, 104f, 24f, GREY); photo(0f, 140f, 1000f, 1000f)
        left("1,204 likes", 36f, 1204f, 30f, weight = 600); lines(36f, 1232f, 640f, 2, step = 30f, thick = 12f)
    },
    page("story", "Story", SOCIAL, 1778) {
        back(INK); photo(0f, 0f, 1000f, 1778f); box(0f, 0f, 1000f, 260f, 0x88000000, to = 0x00000000); for (i in 0..2) box(30f + i * 316, 34f, 306f, 7f, if (i == 0) WHITE else 0x77FFFFFF, 3f)
        face(36f, 70f, 80f); left("your.name", 138f, 122f, 32f, WHITE, weight = 600); left("2h", 312f, 122f, 32f, 0xBBFFFFFF); box(40f, 1650f, 780f, 86f, 0x33FFFFFF, 43f); left("Send a message", 84f, 1704f, 30f, WHITE)
    },
    page("feedgrid", "Profile Grid", SOCIAL, 1500) {
        back(WHITE); face(50f, 50f, 210f); left("your.name", 310f, 110f, 42f, weight = 600)
        for ((i, t) in listOf("96" to "posts", "2,410" to "followers", "188" to "following").withIndex()) { left(t.first, 310f + i * 215, 180f, 34f, weight = 600); left(t.second, 310f + i * 215, 216f, 25f, GREY) }
        lines(50f, 300f, 520f, 2, step = 28f, thick = 11f)
        val colours = listOf(0xFFE4D9C8, 0xFFB8C7C0, 0xFFD9A48A, 0xFF3E4A5B, 0, 0xFFEBC96B, 0xFFA3B4CE, 0xFFD5CEC3, 0xFF8A5F57)
        for (i in 0..8) if (i == 4) photo(336f, 736f, 328f, 328f) else box(i % 3 * 336f, 400f + i / 3 * 336, 328f, 328f, colours[i])
    },
    page("banner", "Profile Banner", SOCIAL, 640) {
        back(WHITE); photo(0f, 0f, 1000f, 334f); box(40f, 236f, 196f, 196f, WHITE, 98f); face(50f, 246f, 176f); left("Your Name", 44f, 490f, 44f, weight = 800); left("@yourname", 44f, 526f, 26f, GREY)
        box(790f, 366f, 170f, 58f, INK, 29f); middle("Follow", 875f, 404f, 25f, WHITE, weight = 600); lines(44f, 560f, 600f, 2, thick = 11f)
    },
    page("video", "Video Cover", SOCIAL, 740) {
        back(0xFF111113); photo(0f, 0f, 1000f, 562f); box(435f, 226f, 130f, 110f, 0xCC000000, 28f); shape(WHITE, 480f, 252f, 532f, 281f, 480f, 310f); box(880f, 510f, 96f, 36f, 0xCC000000, 8f); middle("12:04", 928f, 536f, 22f, WHITE, weight = 600)
        face(30f, 596f, 76f); left("How I made this picture", 130f, 630f, 36f, WHITE, weight = 600); left("Your Name · 48K views · 3 days ago", 130f, 670f, 25f, GREY)
    },
    page("quote", "Quote Card", SOCIAL, 1250) {
        back(0xFF1B2A41); photo(0f, 0f, 1000f, 620f); left("“", 60f, 800f, 220f, 0xFFF2C230, "DM Serif Display"); left("Keep the ones", 66f, 860f, 84f, WHITE, "DM Serif Display"); left("you nearly threw", 66f, 956f, 84f, WHITE, "DM Serif Display")
        left("away.", 66f, 1052f, 84f, WHITE, "DM Serif Display"); left("— a note to myself", 68f, 1160f, 30f, 0xFFA9B6CC)
    },
    page("message", "Chat", SOCIAL, 1300) {
        back(0xFFEFEAE2); box(40f, 70f, 420f, 86f, WHITE, 30f); left("Did it turn out well?", 74f, 124f, 32f); box(320f, 190f, 640f, 800f, 0xFFD5EFC3, 34f); photo(334f, 204f, 612f, 700f, 24f)
        left("See for yourself", 356f, 960f, 32f); right("18:42", 930f, 960f, 22f, GREY); box(40f, 1030f, 330f, 86f, WHITE, 30f); left("Oh. Wow.", 74f, 1084f, 32f); box(40f, 1180f, 820f, 80f, WHITE, 40f); left("Message", 84f, 1231f, 30f, GREY)
    },
)

private val web = listOf(
    page("hero", "Website Front", WEB, 760) {
        back(0xFFD4D9E6, 0xFFB9C1D6); browser(60f, 60f, 880f, 630f, "example.com"); left("studio", 96f, 150f, 24f, weight = 800); for (i in 0..2) left(listOf("Work", "About", "Write")[i], 700f + i * 74, 150f, 17f)
        left("We make", 96f, 300f, 70f, font = "Space Grotesk", weight = 700); left("odd things", 96f, 372f, 70f, font = "Space Grotesk", weight = 700); lines(98f, 410f, 300f, 3); box(96f, 510f, 170f, 52f, INK, 26f); middle("See work", 181f, 543f, 18f, WHITE, weight = 600)
        photo(520f, 190f, 384f, 460f, 14f)
    },
    page("fullhero", "Full-Width Site", WEB, 760) {
        back(0xFF24262B); browser(60f, 60f, 880f, 630f, "example.com"); photo(60f, 106f, 880f, 584f); box(60f, 106f, 880f, 584f, 0x33000000); middle("Elsewhere", 500f, 420f, 130f, WHITE, "Instrument Serif"); middle("Pictures from the long way round", 500f, 474f, 26f, WHITE)
    },
    page("article", "Article", WEB, 1200) {
        back(0xFFE9E2D5); browser(110f, 60f, 780f, 1080f, "example.com/notes"); left("A walk without", 190f, 200f, 60f, font = "Libre Baskerville"); left("a destination", 190f, 272f, 60f, font = "Libre Baskerville"); left("6 minutes · June", 192f, 318f, 20f, GREY)
        photo(190f, 350f, 620f, 390f); lines(190f, 780f, 620f, 13)
    },
    page("portfolio", "Portfolio", WEB, 900) {
        back(0xFFF1B79B, 0xFFE39A7C); browser(60f, 60f, 880f, 770f, "example.com/work"); left("Selected work", 96f, 180f, 44f, weight = 800); photo(96f, 216f, 520f, 370f, 8f); photo(632f, 216f, 272f, 177f, 8f)
        box(632f, 409f, 272f, 177f, 0xFFE6E2DA, 8f); lines(660f, 450f, 200f, 4, 0xFFC5C0B5); for (i in 0..2) if (i == 1) photo(371f, 602f, 259f, 190f, 8f) else box(96f + i * 275, 602f, 259f, 190f, if (i == 0) 0xFF2F4858 else 0xFFF2C230, 8f)
    },
    page("store", "Online Shop", WEB, 800) {
        back(0xFFDDE8DC); browser(60f, 60f, 880f, 670f, "example.com/prints"); photo(96f, 146f, 440f, 548f, 6f); left("Print No. 7", 580f, 220f, 46f, weight = 600); left("€45", 580f, 272f, 34f, GREY); lines(580f, 310f, 310f, 5)
        for ((i, t) in listOf("A4", "A3", "A2").withIndex()) { box(580f + i * 82, 460f, 70f, 46f, if (i == 1) INK else 0xFFEDEAE4, 10f); middle(t, 615f + i * 82, 490f, 19f, if (i == 1) WHITE else INK) }
        box(580f, 540f, 310f, 62f, 0xFF1F5C42, 12f); middle("Add to basket", 735f, 579f, 21f, WHITE, weight = 600)
    },
    page("newsletter", "Newsletter", WEB, 1200) {
        back(0xFFECECEC); sheet(170f, 60f, 660f, 1080f); middle("the monthly", 500f, 150f, 58f, font = "Caveat", weight = 700); photo(170f, 190f, 660f, 420f); middle("What we saw in June", 500f, 690f, 44f, font = "DM Serif Display"); lines(250f, 730f, 500f, 6)
        box(390f, 910f, 220f, 60f, 0xFFE4572E, 30f); middle("Read on", 500f, 948f, 22f, WHITE, weight = 600); middle("Unsubscribe", 500f, 1080f, 16f, GREY)
    },
)

val MOCKUPS: List<Mockup> = posters + print + walls + screens + social + web

/** The part of a [w] x [h] picture that fills [corners]: left, top, right, bottom. */
fun cutFor(w: Int, h: Int, corners: FloatArray): IntArray {
    fun side(a: Int, b: Int) = kotlin.math.hypot(corners[2 * b] - corners[2 * a], corners[2 * b + 1] - corners[2 * a + 1])
    val wanted = (side(0, 1) + side(3, 2)) / (side(1, 2) + side(0, 3))
    val cutW = minOf(w.toFloat(), h * wanted).toInt().coerceAtLeast(1)
    val cutH = minOf(h.toFloat(), w / wanted).toInt().coerceAtLeast(1)
    val left = (w - cutW) / 2
    val top = (h - cutH) / 2
    return intArrayOf(left, top, left + cutW, top + cutH)
}
