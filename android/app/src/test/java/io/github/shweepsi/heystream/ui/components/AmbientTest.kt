package io.github.shweepsi.heystream.ui.components

import android.graphics.Bitmap
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.shweepsi.heystream.ui.theme.HeyStreamTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/** Ambiance : pixels plafonnés, image réduite, rafales de focus ignorées, halos sans image. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AmbientTest {
    @get:Rule
    val compose = createComposeRule()

    @Test fun brightPixelsAreCapped() {
        assertTrue(Color(capLuminance(0xFFFFFFFF.toInt())).luminance() <= 0.131f)
        val green = Color(capLuminance(0xFF00FF00.toInt()))
        assertTrue(green.luminance() <= 0.131f); assertTrue(green.green > green.red && green.green > green.blue) // teinte gardée
    }

    @Test fun darkPixelsAreUntouched() = assertEquals(0xFF101830.toInt(), capLuminance(0xFF101830.toInt()))

    @Test fun theAmbientBitmapIsSmallAndCapped() {
        val out = ambientBitmap(Bitmap.createBitmap(300, 450, Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.WHITE) })
        assertEquals(32, out.width); assertTrue(Color(out.getPixel(16, 24)).luminance() <= 0.131f)
    }

    @Test fun aColourlessAmbientFadesAndAColourfulOneStays() {
        val grey = IntArray(16) { 0xFF656565.toInt() }
        val blue = IntArray(16) { 0xFF102060.toInt() }
        assertEquals(0f, colorfulness(grey), 0.001f)
        assertEquals(AMBIENT_FADED_OPACITY, ambientOpacity(colorfulness(grey)), 0.001f)
        assertEquals(1f, ambientOpacity(colorfulness(blue)), 0.001f)
        // Entre les deux seuils, l'opacité monte avec la couleur.
        val between = ambientOpacity((AMBIENT_GREY + AMBIENT_COLORFUL) / 2)
        assertTrue(between > AMBIENT_FADED_OPACITY && between < 1f)
        // Image noire : pas de division par zéro, traitée comme sans couleur.
        assertEquals(0f, colorfulness(IntArray(4) { 0xFF000000.toInt() }), 0.001f)
    }

    @Test fun settledKeepsOnlyTheLastOfAQuickRun() = runTest {
        val seen = flow { emit("a"); delay(100); emit("b"); delay(100); emit("c"); delay(1_000) }.settled(300).toList()
        assertEquals(listOf("c"), seen)
    }

    @Test fun withoutAnImageTheBackdropStillComposes() {
        compose.setContent { HeyStreamTheme(isTv = true) { AppBackdrop(decor = { AmbientBackdrop(null, 0.42f, 0.70f) }) { Text("Fiche") } } }
        compose.onNodeWithText("Fiche").assertIsDisplayed()
    }
}
