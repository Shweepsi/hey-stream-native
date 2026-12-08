package io.github.shweepsi.heystream.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import io.github.shweepsi.heystream.ui.components.WALL_DIM_CENTER
import io.github.shweepsi.heystream.ui.components.WALL_DIM_EDGE
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {
    private val c = DarkColors
    private val fallback = c.glassFillFallback.compositeOver(c.background)

    @Test fun textOnBackground() = assertTrue(contrast(c.text, c.background) >= 4.5)
    @Test fun secondaryTextOnBackground() = assertTrue(contrast(c.textSecondary, c.background) >= 4.5)
    @Test fun textOnFallbackGlass() = assertTrue(contrast(c.text, fallback) >= 4.5)
    @Test fun secondaryTextOnFallbackGlass() = assertTrue(contrast(c.textSecondary, fallback) >= 4.5)
    @Test fun whiteOnThePrimaryButton() {
        assertTrue(contrast(c.onPrimary, c.primaryFill) >= 4.5)
        assertTrue(contrast(c.onPrimary, c.primaryFillEnd) >= 4.5)
    }
    @Test fun accentsOnBackground() {
        assertTrue(contrast(c.primary, c.background) >= 4.5)
        assertTrue(contrast(c.error, c.background) >= 4.5)
    }
    @Test fun focusEdgeStandsOut() = assertTrue(contrast(c.focusEdge, c.background) >= 3.0)

    // La pire affiche du mur est blanche.
    @Test fun tilesStayReadableOnAWhiteWall() {
        val wall = c.background.copy(alpha = WALL_DIM_CENTER).compositeOver(Color.White)
        val tile = c.chromeFill.compositeOver(wall)
        assertTrue(contrast(c.text, tile) >= 4.5); assertTrue(contrast(c.textSecondary, tile) >= 4.5)
    }
    @Test fun theClockStaysReadableAtTheTopOfAWhiteWall() {
        val top = c.background.copy(alpha = WALL_DIM_EDGE).compositeOver(Color.White)
        assertTrue(contrast(c.text, top) >= 4.5); assertTrue(contrast(c.textSecondary, top) >= 4.5)
    }
}
