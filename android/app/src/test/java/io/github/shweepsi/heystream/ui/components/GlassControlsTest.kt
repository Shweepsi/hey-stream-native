package io.github.shweepsi.heystream.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.shweepsi.heystream.ui.KeyboardInput
import io.github.shweepsi.heystream.ui.theme.HeyStreamTheme
import io.github.shweepsi.heystream.ui.theme.Hs
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Boutons et surfaces de verre à la télécommande : focus, clic, agrandissement. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w960dp-h540dp-land-television-xhdpi")
class GlassControlsTest {
    @get:Rule
    val compose = createComposeRule()

    private fun tv(content: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalInputModeManager provides KeyboardInput) {
                HeyStreamTheme(isTv = true) { content() }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun focusDoesNotGrowWithoutAnimations() {
        assertEquals(1f, focusScaleTarget(focused = true, focusScale = 1.05f, animations = false))
        assertEquals(1.05f, focusScaleTarget(focused = true, focusScale = 1.05f, animations = true))
        assertEquals(1f, focusScaleTarget(focused = false, focusScale = 1.05f, animations = true))
    }

    @Test
    fun everyButtonStyleClicks() {
        val clicked = mutableListOf<ButtonStyle>()
        tv { Column { ButtonStyle.entries.forEach { style -> HsButton(style.name, { clicked += style }, style = style) } } }
        ButtonStyle.entries.forEach { compose.onNodeWithText(it.name).performClick() }
        assertEquals(ButtonStyle.entries.toList(), clicked)
    }

    @Test
    fun aDisabledPrimaryButtonDoesNotClick() {
        var clicks = 0
        tv { HsButton("Lecture", { clicks++ }, style = ButtonStyle.Primary, enabled = false) }
        compose.onNodeWithText("Lecture").performClick()
        assertEquals(0, clicks)
    }

    @Test
    fun aGlassSurfaceTakesTheFocus() {
        val focus = FocusRequester()
        tv { HsSurface({}, Modifier.focusRequester(focus), glass = Hs.colors.glassFill) { Text("Direct") } }
        compose.runOnIdle { focus.requestFocus() }
        compose.onNode(hasText("Direct") and hasClickAction()).assertIsFocused()
    }

    @Test
    fun aPosterTakesTheFocusAndClicks() {
        val focus = FocusRequester()
        var clicks = 0
        tv { PosterCard("Mirage", null, { clicks++ }, Modifier.focusRequester(focus)) }
        compose.runOnIdle { focus.requestFocus() }
        compose.onNode(hasContentDescription("Mirage") and hasClickAction()).assertIsFocused().performClick()
        assertEquals(1, clicks)
    }
}
