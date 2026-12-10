package io.github.shweepsi.heystream.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.github.shweepsi.heystream.ui.theme.Hs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter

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

/** Attentes successives (ms) après un changement du décor, chacune suivie d'une demande d'image ([settleBlur]). */
internal val BLUR_KICK_WAITS_MS = longArrayOf(80, 120)

/** Attente (ms) après la dernière demande d'image, avant de redessiner une dernière fois la source. */
internal const val BLUR_FINAL_WAIT_MS = 250L

/**
 * Laisse le verre rattraper un décor qui vient de changer, avant Android 12L.
 * Haze y refait le flou hors du dessin (RenderScript) et ne redemande une
 * image à la fin que si un dessin a été sauté entre-temps : sur un écran
 * immobile, le verre garderait l'ancien fond jusqu'au prochain mouvement (vu
 * sur la Mi Box, Android 11 : carte restée bleue sur une ambiance brune). On
 * demande donc une image à 80 puis 200 ms ([requestFrame], qui ne redessine
 * pas la source) : le flou s'affiche dès qu'il est prêt. À 450 ms, la source
 * est redessinée une dernière fois ([redrawSource]) : ce dessin montre le flou
 * s'il n'était pas encore à l'écran, et un flou toujours en cours à ce
 * moment-là redemande lui-même son image. Pas une image à chaque
 * rafraîchissement : mesuré sur la Mi Box, cela faisait dessiner l'app en
 * continu pendant tout un défilement.
 */
internal suspend fun settleBlur(wait: suspend (Long) -> Unit, requestFrame: () -> Unit, redrawSource: () -> Unit) {
    for (millis in BLUR_KICK_WAITS_MS) {
        wait(millis)
        requestFrame()
    }
    wait(BLUR_FINAL_WAIT_MS)
    redrawSource()
}

/**
 * À appeler par un décor de [AppBackdrop] quand ses pixels changent hors de
 * toute recomposition (image chargée, nouvelle ambiance) : la source du flou
 * est redessinée à l'image suivante, et le verre suit ([settleBlur]).
 * Plusieurs appels dans la même image n'en font qu'un. Sans effet par défaut
 * et dès Android 12L.
 */
val LocalBackdropRedraw: ProvidableCompositionLocal<() -> Unit> = staticCompositionLocalOf<() -> Unit> { {} }

/**
 * Fond commun des écrans : [decor] est la source du flou, et les surfaces de
 * verre du [content] le floutent par [LocalHazeState]. Flou activé aussi sous
 * Android 11 et avant (`blurEnabled = true`), où Haze ne l'active pas seul ;
 * là, le décor demande lui-même à être redessiné ([LocalBackdropRedraw]), et
 * des images sont demandées le temps que le flou arrive ([settleBlur]). Là
 * aussi, le décor ne bouge pas : il est gardé en texture, et la source a sa
 * propre couche (mesures sur la Mi Box, `docs/DESIGN.md`).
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
            // Compteurs lus en phase de dessin seulement : les incrémenter redessine, sans recomposer.
            val redraws = remember { mutableIntStateOf(0) }
            val frames = remember { mutableIntStateOf(0) }
            val changes = remember { mutableIntStateOf(0) }
            val redraw: () -> Unit = remember {
                {
                    redraws.intValue++
                    changes.intValue++
                }
            }
            LaunchedEffect(Unit) {
                // Un nouveau changement relance l'attente : seule la dernière va au bout.
                snapshotFlow { changes.intValue }.filter { it > 0 }.collectLatest {
                    settleBlur(
                        wait = { millis -> delay(millis) },
                        requestFrame = { frames.intValue++ },
                        redrawSource = { redraws.intValue++ },
                    )
                }
            }
            CompositionLocalProvider(LocalBackdropRedraw provides redraw) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        // Couche à part : redessiner le reste de l'écran ne redessine pas la source,
                        // ce qui relancerait le flou de tous les panneaux.
                        .graphicsLayer { }
                        .drawWithContent {
                            redraws.intValue
                            drawContent()
                        }
                        .hazeSource(hazeState),
                ) {
                    // Décor fixe gardé en texture : un rectangle par image, au lieu des halos en
                    // dégradé, de l'image d'ambiance ou du mur, et de leur voile, tous plein écran.
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
                        content = decor,
                    )
                }
            }
            // Couche à part, vide : la redessiner demande une image sans redessiner la source.
            Spacer(Modifier.size(1.dp).graphicsLayer { }.drawBehind { frames.intValue })
        } else {
            Box(modifier = Modifier.matchParentSize().hazeSource(hazeState), content = decor)
        }
        CompositionLocalProvider(LocalHazeState provides hazeState) {
            content()
        }
    }
}
