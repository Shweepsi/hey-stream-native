package io.github.shweepsi.heystream.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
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
 * Fond commun des écrans : [decor] est la source du flou, et les surfaces de
 * verre du [content] le floutent par [LocalHazeState]. Flou activé aussi sous
 * Android 11 et avant (`blurEnabled = true`), où Haze ne l'active pas seul.
 */
@Composable
fun AppBackdrop(
    modifier: Modifier = Modifier,
    decor: @Composable BoxScope.() -> Unit = { AuroraBackground(Modifier.matchParentSize()) },
    content: @Composable BoxScope.() -> Unit,
) {
    val hazeState = rememberHazeState(blurEnabled = true)
    Box(modifier = modifier.fillMaxSize().background(Hs.colors.background)) {
        Box(modifier = Modifier.matchParentSize().hazeSource(hazeState), content = decor)
        CompositionLocalProvider(LocalHazeState provides hazeState) {
            content()
        }
    }
}
