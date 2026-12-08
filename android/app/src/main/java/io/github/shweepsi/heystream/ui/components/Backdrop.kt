package io.github.shweepsi.heystream.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.github.shweepsi.heystream.ui.theme.Hs

/**
 * Halos de couleur doux sur le fond : du relief pour le verre dépoli, faute
 * d'image derrière lui.
 */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier) {
    val colors = Hs.colors
    Box(
        modifier = modifier.drawBehind {
            val longestSide = maxOf(size.width, size.height)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(colors.primary.copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.18f),
                    radius = longestSide * 0.6f,
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(colors.accent.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(size.width * 0.9f, size.height * 0.85f),
                    radius = longestSide * 0.7f,
                ),
            )
        },
    )
}

/**
 * Premier niveau d'Android (12L) où le verre suit seul ce qui bouge dans le
 * décor. En dessous, Haze ne refait le flou (RenderScript) que lorsque la
 * source elle-même se redessine (`invalidateOnHazeAreaPreDraw`, Haze 1.7.1) :
 * un changement dans une couche du décor (dérive, image chargée, fondu) ne
 * la redessine pas.
 */
internal const val LIVE_BLUR_SDK = 32

/**
 * Le décor peut-il bouger de lui-même (dérive du mur, fondu de l'ambiance) :
 * animations permises et flou qui suit seul ([LIVE_BLUR_SDK]). Avant Android
 * 12L, un décor en mouvement forcerait un flou RenderScript continu.
 */
internal fun decorMoves(sdk: Int, animations: Boolean): Boolean = animations && sdk >= LIVE_BLUR_SDK

/**
 * À appeler par un décor de [AppBackdrop] quand ses pixels changent hors de
 * toute recomposition (image chargée, nouvelle ambiance) : la source du flou
 * est redessinée à l'image suivante, et le verre suit. Plusieurs appels dans
 * la même image n'en font qu'un. Sans effet par défaut et dès Android 12L.
 */
val LocalBackdropRedraw: ProvidableCompositionLocal<() -> Unit> = staticCompositionLocalOf<() -> Unit> { {} }

/**
 * Fond commun des écrans : [decor] est la source du flou, et les surfaces de
 * verre du [content] le floutent par [LocalHazeState]. Flou activé aussi sous
 * Android 11 et avant (`blurEnabled = true`), où Haze ne l'active pas seul ;
 * là, le décor demande lui-même à être redessiné ([LocalBackdropRedraw]).
 */
@Composable
fun AppBackdrop(
    modifier: Modifier = Modifier,
    decor: @Composable BoxScope.() -> Unit = { AuroraBackground(Modifier.matchParentSize()) },
    content: @Composable BoxScope.() -> Unit,
) {
    val hazeState = rememberHazeState(blurEnabled = true)
    Box(modifier = modifier.fillMaxSize().background(Hs.colors.background)) {
        if (Build.VERSION.SDK_INT < LIVE_BLUR_SDK) {
            // Compteur lu en phase de dessin seulement : l'incrémenter redessine la source, sans recomposer.
            val redraws = remember { mutableIntStateOf(0) }
            val redraw: () -> Unit = remember { { redraws.intValue++ } }
            CompositionLocalProvider(LocalBackdropRedraw provides redraw) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .drawWithContent {
                            redraws.intValue
                            drawContent()
                        }
                        .hazeSource(hazeState),
                    content = decor,
                )
            }
        } else {
            Box(modifier = Modifier.matchParentSize().hazeSource(hazeState), content = decor)
        }
        CompositionLocalProvider(LocalHazeState provides hazeState) {
            content()
        }
    }
}
