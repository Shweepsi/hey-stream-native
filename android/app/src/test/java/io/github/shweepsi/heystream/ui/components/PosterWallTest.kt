package io.github.shweepsi.heystream.ui.components

import android.content.Context
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.request.CachePolicy
import io.github.shweepsi.heystream.ui.theme.HeyStreamTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Mur d'affiches de l'accueil : jamais de réseau, fixe sans animations, se compose vide. */
@RunWith(AndroidJUnit4::class)
class PosterWallTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test fun wallImagesNeverTouchTheNetwork() =
        assertEquals(CachePolicy.DISABLED, wallRequest(context, "https://exemple.com/a.jpg").networkCachePolicy)

    @Test fun theWallIsStillWithoutAnimations() {
        assertEquals(WALL_STILL_DRIFT, wallDrift(loop = 0.7f, animations = false)); assertEquals(0.7f, wallDrift(0.7f, true))
    }

    /** Sous Android 12L, le verre ne suivrait pas un décor qui bouge : mur fixe, ambiance sans fondu. */
    @Test fun theDecorMovesOnlyFromAndroid12L() {
        assertEquals(false, decorMoves(sdk = 30, animations = true))
        assertEquals(false, decorMoves(sdk = 31, animations = true))
        assertEquals(true, decorMoves(sdk = 32, animations = true))
        assertEquals(true, decorMoves(sdk = 35, animations = true))
        assertEquals(false, decorMoves(sdk = 35, animations = false))
        assertEquals(false, decorMoves(sdk = 30, animations = false))
    }

    @Test fun anEmptyWallComposes() {
        compose.setContent { HeyStreamTheme(isTv = true) { AppBackdrop(decor = { PosterWall(emptyList()); WallVeil() }) { Text("Accueil") } } }
        compose.onNodeWithText("Accueil").assertIsDisplayed()
    }
}
