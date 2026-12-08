package io.github.shweepsi.heystream.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import io.github.shweepsi.heystream.ui.components.AMBIENT_DETAIL_TOP
import io.github.shweepsi.heystream.ui.components.AMBIENT_GRID_TOP
import io.github.shweepsi.heystream.ui.components.WALL_DIM_CENTER
import io.github.shweepsi.heystream.ui.components.capLuminance
import io.github.shweepsi.heystream.ui.components.wallVeilAlpha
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
    // Le voile à la hauteur réelle du texte : la date sous l'heure (70 dp sur 540 à la TV), la rangée du bas.
    private fun veiledWhiteWall(y: Float) = c.background.copy(alpha = wallVeilAlpha(y)).compositeOver(Color.White)
    @Test fun theDateUnderTheClockStaysReadableOnAWhiteWall() {
        val date = veiledWhiteWall(0.13f)
        assertTrue(contrast(c.text, date) >= 4.5); assertTrue(contrast(c.textSecondary, date) >= 4.5)
    }
    @Test fun theBottomButtonsStayReadableOnAWhiteWall() {
        val button = c.chromeFill.compositeOver(veiledWhiteWall(0.90f))
        assertTrue(contrast(c.text, button) >= 4.5)
    }

    // La zone la plus claire possible d'une ambiance, sous un verre clair.
    private fun underGlass(dim: Float): Color {
        val brightest = Color(capLuminance(0xFFFFFFFF.toInt()))
        return c.glassFill.compositeOver(c.background.copy(alpha = dim).compositeOver(brightest))
    }
    @Test fun aCardStaysReadableOnTheBrightestAmbient() = listOf(AMBIENT_DETAIL_TOP, AMBIENT_GRID_TOP).forEach { dim ->
        assertTrue(contrast(c.text, underGlass(dim)) >= 4.5); assertTrue(contrast(c.textSecondary, underGlass(dim)) >= 4.5)
    }
}
