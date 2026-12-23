package dev.glyphcam.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ThinSliderTest {
    @Test fun theEndsAndTheMiddle() {
        assertEquals(-100, sliderValue(10f, 10f, 210f, -100, 100))
        assertEquals(0, sliderValue(110f, 10f, 210f, -100, 100))
        assertEquals(100, sliderValue(210f, 10f, 210f, -100, 100))
    }
    @Test fun aFingerPastTheEndsStops() {
        assertEquals(3, sliderValue(-50f, 10f, 210f, 3, 80))
        assertEquals(80, sliderValue(900f, 10f, 210f, 3, 80))
    }
    @Test fun aTrackWithNoWidthDoesNotCrash() = assertEquals(3, sliderValue(5f, 10f, 10f, 3, 80))
}
