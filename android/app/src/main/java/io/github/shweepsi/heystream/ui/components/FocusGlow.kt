package io.github.shweepsi.heystream.ui.components

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

/** L'image du halo est rendue à cette fraction de sa taille (1/4) : un flou large n'y perd rien. */
private const val GLOW_DOWNSCALE = 4

/**
 * Halo flou de [color] autour de l'élément, épousant [shape], qui déborde de
 * [radius] hors de ses bords ; rien n'est dessiné dans la forme (flou
 * `OUTER`) : un élément transparent ne se teinte pas. Son opacité est [alpha], lue au dessin
 * seulement (un halo animé ne recompose rien). Flou par `BlurMaskFilter` :
 * marche sous Android 11, où `RenderEffect` et `Modifier.blur` n'ont pas
 * d'effet. Le flou est rendu une seule fois, au premier focus, dans une petite
 * image ensuite étirée et teintée : dessiné directement, il était recalculé à
 * chaque image de l'agrandissement (mesuré sur la Mi Box). À placer avant
 * `clip`, sinon le halo est coupé.
 */
fun Modifier.focusGlow(alpha: () -> Float, shape: Shape, color: Color, radius: Dp = 30.dp): Modifier = drawWithCache {
    // Le flou déborde au-delà de son rayon : deux rayons de marge de chaque côté.
    val pad = ceil(radius.toPx() * 2f).toInt()
    val wide = IntSize(ceil(size.width).toInt() + pad * 2, ceil(size.height).toInt() + pad * 2)
    val tint = ColorFilter.tint(color.copy(alpha = 1f))
    var image: ImageBitmap? = null
    onDrawBehind {
        val strength = alpha().coerceIn(0f, 1f)
        if (strength > 0f) {
            val glow = image ?: run {
                val path = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }.asAndroidPath()
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    maskFilter = BlurMaskFilter(radius.toPx(), BlurMaskFilter.Blur.OUTER)
                    setColor(android.graphics.Color.WHITE)
                }
                val bitmap = Bitmap.createBitmap(
                    (wide.width / GLOW_DOWNSCALE).coerceAtLeast(1),
                    (wide.height / GLOW_DOWNSCALE).coerceAtLeast(1),
                    Bitmap.Config.ARGB_8888,
                )
                Canvas(bitmap).apply {
                    scale(1f / GLOW_DOWNSCALE, 1f / GLOW_DOWNSCALE)
                    translate(pad.toFloat(), pad.toFloat())
                    drawPath(path, paint)
                }
                bitmap.asImageBitmap().also { image = it }
            }
            drawImage(
                image = glow,
                dstOffset = IntOffset(-pad, -pad),
                dstSize = wide,
                alpha = color.alpha * strength,
                colorFilter = tint,
            )
        }
    }
}
