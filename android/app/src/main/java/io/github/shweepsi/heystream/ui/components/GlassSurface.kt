package io.github.shweepsi.heystream.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import io.github.shweepsi.heystream.ui.theme.Hs
import io.github.shweepsi.heystream.ui.theme.HsColors

/**
 * Fond à flouter, fourni par [AppBackdrop] (la boîte `hazeSource` qui porte
 * son décor). Absent, le verre se replie sur une surface presque opaque, sans
 * flou.
 */
val LocalHazeState: ProvidableCompositionLocal<HazeState?> = compositionLocalOf { null }

/**
 * Verre dépoli : le décor derrière est flouté (Haze), recouvert de [tint] et
 * d'un filet de 1 dp qui s'éclaircit vers le haut ([glassEdge]).
 *
 * Sans [hazeState], ou quand Haze coupe le flou, la surface prend
 * [HsColors.glassFillFallback] : le texte reste lisible. Le flou coûte cher :
 * à réserver aux surfaces fixes, jamais à chaque élément d'une liste.
 */
fun Modifier.glass(
    shape: Shape,
    hazeState: HazeState?,
    colors: HsColors,
    tint: Color = colors.glassFill,
): Modifier {
    val fill = if (hazeState != null) {
        Modifier.hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = colors.background,
                tints = listOf(HazeTint(tint)),
                blurRadius = 24.dp,
                noiseFactor = 0.04f,
                fallbackTint = HazeTint(colors.glassFillFallback),
            ),
        )
    } else {
        Modifier.background(colors.glassFillFallback)
    }
    return clip(shape)
        .then(fill)
        .border(width = 1.dp, brush = glassEdge(colors), shape = shape)
}

/**
 * Barre posée sur le contenu (navigation, en-tête) : [HsColors.chromeFill]
 * et le filet du verre, sans flou.
 */
fun Modifier.chrome(shape: Shape, colors: HsColors): Modifier =
    clip(shape)
        .background(colors.chromeFill)
        .border(width = 1.dp, brush = glassEdge(colors), shape = shape)

/** Filet du verre : reflet clair en haut, filet ordinaire ensuite. */
fun glassEdge(colors: HsColors): Brush = Brush.verticalGradient(
    0f to colors.glassHighlight,
    0.35f to colors.glassBorder,
    1f to colors.glassBorder,
)

/** Panneau de verre ([glass]) qui floute le fond fourni par [LocalHazeState]. */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = Hs.shapes.card,
    tint: Color = Hs.colors.glassFill,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.glass(shape, LocalHazeState.current, Hs.colors, tint),
        content = content,
    )
}
