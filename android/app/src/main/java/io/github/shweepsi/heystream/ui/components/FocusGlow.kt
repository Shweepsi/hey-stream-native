package io.github.shweepsi.heystream.ui.components

import android.graphics.BlurMaskFilter
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Halo flou de [color] autour de l'élément, épousant [shape], qui déborde de
 * [radius] hors de ses bords ; rien n'est dessiné dans la forme (flou
 * `OUTER`) : un élément transparent ne se teinte pas. Son opacité est [alpha], lue au dessin
 * seulement (un halo animé ne recompose rien). Flou par `BlurMaskFilter` :
 * marche sous Android 11, où `RenderEffect` et `Modifier.blur` n'ont pas
 * d'effet. À placer avant `clip`, sinon le halo est coupé.
 */
fun Modifier.focusGlow(alpha: () -> Float, shape: Shape, color: Color, radius: Dp = 30.dp): Modifier = drawWithCache {
    val path = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }.asAndroidPath()
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        maskFilter = BlurMaskFilter(radius.toPx(), BlurMaskFilter.Blur.OUTER)
    }
    onDrawBehind {
        val strength = alpha().coerceIn(0f, 1f)
        if (strength > 0f) {
            paint.color = color.copy(alpha = color.alpha * strength).toArgb()
            drawIntoCanvas { it.nativeCanvas.drawPath(path, paint) }
        }
    }
}
