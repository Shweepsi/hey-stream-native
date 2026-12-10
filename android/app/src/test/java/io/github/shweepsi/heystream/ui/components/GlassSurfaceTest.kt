package io.github.shweepsi.heystream.ui.components

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.chrisbanes.haze.HazeState
import io.github.shweepsi.heystream.ui.theme.HeyStreamTheme
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Verre et fond à halos : contenu visible, avec ou sans source de flou. */
@RunWith(AndroidJUnit4::class)
class GlassSurfaceTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun withoutABackdropTheGlassShowsItsContent() {
        compose.setContent { HeyStreamTheme(isTv = true) { GlassSurface { Text("Direct") } } }
        compose.onNodeWithText("Direct").assertIsDisplayed()
    }

    @Test
    fun theBackdropGivesItsSurfacesABlurSource() {
        var state: HazeState? = null
        compose.setContent {
            HeyStreamTheme(isTv = true) {
                AppBackdrop {
                    state = LocalHazeState.current
                    GlassSurface { Text("Direct") }
                }
            }
        }
        compose.onNodeWithText("Direct").assertIsDisplayed()
        assertNotNull(state)
    }
}
