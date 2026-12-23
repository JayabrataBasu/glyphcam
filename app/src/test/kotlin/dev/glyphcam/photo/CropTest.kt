package dev.glyphcam.photo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CropTest {
    @Test fun squareIsCentred() =
        assertEquals(CropBox(500, 0, 3000, 3000, 0), centeredCrop(4000, 3000, Ratio.SQUARE, 0))

    @Test fun tallRatioIsCentred() =
        assertEquals(CropBox(1156, 0, 1688, 3000, 0), centeredCrop(4000, 3000, Ratio.R9_16, 0))

    @Test fun turnedPhotoUsesTurnedSize() {
        assertEquals(CropBox(0, 500, 3000, 3000, 1), centeredCrop(4000, 3000, Ratio.SQUARE, 1))
        assertEquals(CropBox(0, 0, 3000, 4000, 1), centeredCrop(4000, 3000, Ratio.FREE, 1))
    }

    @Test fun freeIsTheWholePhoto() =
        assertEquals(CropBox(0, 0, 4000, 3000, 0), centeredCrop(4000, 3000, Ratio.FREE, 0))

    @Test fun tinyPhotoStillHasAPixel() {
        for (ratio in Ratio.entries) {
            val box = centeredCrop(1, 1, ratio, 0)
            assertEquals(CropBox(0, 0, 1, 1, 0), box)
        }
        val strip = centeredCrop(8000, 1, Ratio.R9_16, 0)
        assertTrue(strip.width >= 1 && strip.height >= 1)
    }

    @Test fun movingStopsAtTheEdges() {
        val box = CropBox(100, 100, 200, 200, 0)
        assertEquals(CropBox(150, 80, 200, 200, 0), moveCrop(box, 50, -20, 1000, 500))
        assertEquals(CropBox(800, 0, 200, 200, 0), moveCrop(box, 9999, -9999, 1000, 500))
    }

    @Test fun freeResizeKeepsTheOppositeCorner() {
        val box = CropBox(100, 100, 200, 200, 0)
        assertEquals(CropBox(100, 100, 250, 180, 0), resizeCrop(box, Corner.BOTTOM_RIGHT, 50, -20, 1000, 500, Ratio.FREE))
        assertEquals(CropBox(150, 80, 150, 220, 0), resizeCrop(box, Corner.TOP_LEFT, 50, -20, 1000, 500, Ratio.FREE))
        assertEquals(CropBox(100, 80, 250, 220, 0), resizeCrop(box, Corner.TOP_RIGHT, 50, -20, 1000, 500, Ratio.FREE))
        assertEquals(CropBox(150, 100, 150, 180, 0), resizeCrop(box, Corner.BOTTOM_LEFT, 50, -20, 1000, 500, Ratio.FREE))
    }

    @Test fun resizeStaysInsideThePhoto() {
        val box = CropBox(100, 100, 200, 200, 0)
        assertEquals(CropBox(100, 100, 900, 400, 0), resizeCrop(box, Corner.BOTTOM_RIGHT, 9999, 9999, 1000, 500, Ratio.FREE))
        assertEquals(CropBox(100, 100, 400, 400, 0), resizeCrop(box, Corner.BOTTOM_RIGHT, 9999, 9999, 1000, 500, Ratio.SQUARE))
    }

    @Test fun resizeKeepsTheRatio() {
        val box = CropBox(0, 0, 320, 180, 0)
        val bigger = resizeCrop(box, Corner.BOTTOM_RIGHT, 160, 0, 1000, 1000, Ratio.R16_9)
        assertEquals(CropBox(0, 0, 480, 270, 0), bigger)
    }

    @Test fun resizeCannotCollapseTheBox() {
        val box = CropBox(100, 100, 200, 200, 0)
        val small = resizeCrop(box, Corner.BOTTOM_RIGHT, -9999, -9999, 1000, 500, Ratio.FREE)
        assertEquals(CropBox(100, 100, MIN_CROP, MIN_CROP, 0), small)
        val onePixel = resizeCrop(CropBox(0, 0, 1, 1, 0), Corner.BOTTOM_RIGHT, -5, -5, 1, 1, Ratio.R16_9)
        assertEquals(CropBox(0, 0, 1, 1, 0), onePixel)
    }
}
