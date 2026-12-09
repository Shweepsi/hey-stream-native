package io.github.shweepsi.heystream.ui.components

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** Rattrapage du flou avant Android 12L : quelques images le temps que le flou arrive, puis un dernier dessin de la source. */
class BackdropTest {
    @Test fun aDecorChangeAsksForAFewFramesThenRedrawsTheSourceOnce() = runTest {
        var now = 0L
        val events = mutableListOf<String>()
        settleBlur(
            wait = { millis -> now += millis },
            requestFrame = { events += "image@$now" },
            redrawSource = { events += "source@$now" },
        )
        assertEquals(listOf("image@80", "image@200", "source@450"), events)
    }
}
