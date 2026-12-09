package io.github.shweepsi.heystream.ui.components

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** Rattrapage du flou avant Android 12L : des images le temps que le flou arrive, puis un dernier dessin de la source. */
class BackdropTest {
    @Test fun aDecorChangeKeepsFramesComingThenRedrawsTheSourceOnce() = runTest {
        val frameNanos = 16_000_000L
        var now = 0L
        var frames = 0
        var redraws = 0
        val redrawnAfter = mutableListOf<Int>()
        settleBlur(
            nextFrame = { now += frameNanos; now },
            requestFrame = { frames++ },
            redrawSource = { redraws++; redrawnAfter += frames },
        )
        // Une image demandée à chaque rafraîchissement, sur toute la durée et pas au-delà.
        assertEquals((BLUR_SETTLE_NANOS / frameNanos).toInt() + 1, frames)
        // La source n'est redessinée qu'une fois, à la fin.
        assertEquals(1, redraws)
        assertEquals(listOf(frames), redrawnAfter)
    }
}
