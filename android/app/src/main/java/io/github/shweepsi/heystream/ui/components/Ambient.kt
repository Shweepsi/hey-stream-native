package io.github.shweepsi.heystream.ui.components

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import io.github.shweepsi.heystream.ui.theme.Hs
import kotlin.math.pow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext

/** Luminance relative la plus haute d'un point de l'ambiance : le texte reste lisible dessus. */
internal const val AMBIENT_MAX_LUMINANCE = 0.13f

/** Part de couleur ([colorfulness]) en dessous de laquelle l'ambiance s'efface le plus ([AMBIENT_FADED_OPACITY]). */
internal const val AMBIENT_GREY = 0.05f

/** Part de couleur à partir de laquelle l'ambiance est montrée entière. */
internal const val AMBIENT_COLORFUL = 0.25f

/** Opacité d'une ambiance sans couleur (affiche blanche, grise, en noir et blanc). */
internal const val AMBIENT_FADED_OPACITY = 0.35f

/** Voile de l'ambiance sous la grille d'affiches : en haut, en bas. */
const val AMBIENT_GRID_TOP = 0.60f
const val AMBIENT_GRID_BOTTOM = 0.82f

/** Voile de l'ambiance sous une fiche : en haut, en bas. */
const val AMBIENT_DETAIL_TOP = 0.42f
const val AMBIENT_DETAIL_BOTTOM = 0.70f

/** Largeur de l'image d'ambiance, avant étirement plein cadre. */
private const val AMBIENT_WIDTH = 32

/** Image demandée au cache : assez pour 32 px de large, sans décoder l'affiche entière. */
private const val AMBIENT_SOURCE_SIZE = 64

private const val BLUR_RADIUS = 2
private const val BLUR_PASSES = 3
private const val CROSSFADE_MILLIS = 300

/**
 * Plafonne la luminance relative (lumière linéaire) d'un pixel ARGB à [max] :
 * ses trois composantes linéaires sont réduites d'un même facteur, la teinte
 * est gardée ; alpha inchangé. Un pixel déjà assez sombre est rendu tel quel.
 */
internal fun capLuminance(argb: Int, max: Float = AMBIENT_MAX_LUMINANCE): Int {
    val r = toLinear((argb shr 16) and 0xFF)
    val g = toLinear((argb shr 8) and 0xFF)
    val b = toLinear(argb and 0xFF)
    val luminance = 0.2126f * r + 0.7152f * g + 0.0722f * b
    if (luminance <= max) return argb
    val scale = max / luminance
    return (argb and 0xFF000000.toInt()) or
        (toSrgb(r * scale) shl 16) or
        (toSrgb(g * scale) shl 8) or
        toSrgb(b * scale)
}

private fun toLinear(channel: Int): Float {
    val c = channel / 255f
    return if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
}

/** Vers sRGB sur 8 bits, arrondi vers le bas : le plafond n'est jamais dépassé. */
private fun toSrgb(linear: Float): Int {
    val c = if (linear <= 0.0031308f) linear * 12.92f else 1.055f * linear.pow(1f / 2.4f) - 0.055f
    return (c * 255f).toInt().coerceIn(0, 255)
}

/**
 * Ambiance tirée d'une affiche : réduite à 32 px de large (hauteur au
 * prorata), floutée (trois passes de flou de boîte de rayon 2), puis chaque
 * pixel plafonné par [capLuminance]. Pur Kotlin sur les pixels : marche sous
 * Android 11, sans RenderEffect. [source] n'est jamais modifiée.
 */
internal fun ambientBitmap(source: Bitmap): Bitmap {
    // Une image matérielle ne se lit pas pixel par pixel.
    val readable = if (source.config == Bitmap.Config.HARDWARE) source.copy(Bitmap.Config.ARGB_8888, false) ?: source else source
    val width = AMBIENT_WIDTH
    val height = (readable.height.toLong() * width / readable.width.coerceAtLeast(1)).toInt().coerceAtLeast(1)
    val scaled = Bitmap.createScaledBitmap(readable, width, height, true)
    val pixels = IntArray(width * height)
    scaled.getPixels(pixels, 0, width, 0, 0, width, height)
    repeat(BLUR_PASSES) { boxBlur(pixels, width, height, BLUR_RADIUS) }
    for (i in pixels.indices) pixels[i] = capLuminance(pixels[i])
    val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    out.setPixels(pixels, 0, width, 0, 0, width, height)
    return out
}

/**
 * Part de couleur d'une image, de 0 (grise) à 1 (couleurs pures) : l'écart
 * entre la plus forte et la plus faible composante de chaque pixel, rapporté
 * à la plus forte ; les pixels clairs comptent plus que les sombres.
 */
internal fun colorfulness(pixels: IntArray): Float {
    var spread = 0L
    var peak = 0L
    for (p in pixels) {
        val r = (p shr 16) and 0xFF
        val g = (p shr 8) and 0xFF
        val b = p and 0xFF
        val max = maxOf(r, g, b)
        spread += max - minOf(r, g, b)
        peak += max
    }
    return if (peak == 0L) 0f else spread.toFloat() / peak
}

/**
 * Opacité de l'ambiance selon sa part de couleur : une affiche blanche, grise
 * ou en noir et blanc donnait un fond gris et plat (vu sur la Mi Box). Elle
 * s'efface donc en partie, jusqu'à [AMBIENT_FADED_OPACITY], et les halos du
 * fond gardent de la couleur à l'écran.
 */
internal fun ambientOpacity(colorfulness: Float): Float {
    val t = ((colorfulness - AMBIENT_GREY) / (AMBIENT_COLORFUL - AMBIENT_GREY)).coerceIn(0f, 1f)
    return AMBIENT_FADED_OPACITY + (1f - AMBIENT_FADED_OPACITY) * t
}

/** Une ambiance prête à dessiner : l'image, et l'opacité que sa part de couleur lui laisse ([ambientOpacity]). */
private class AmbientLook(val image: ImageBitmap, val opacity: Float)

/** Une passe de flou de boîte : horizontale puis verticale, bords répétés. */
private fun boxBlur(pixels: IntArray, width: Int, height: Int, radius: Int) {
    val buffer = IntArray(pixels.size)
    blurLine(pixels, buffer, lines = height, length = width, lineStep = width, step = 1, radius = radius)
    blurLine(buffer, pixels, lines = width, length = height, lineStep = 1, step = width, radius = radius)
}

/** Moyenne de chaque canal sur la fenêtre de ±[radius] pixels, le long de chaque ligne. */
private fun blurLine(from: IntArray, to: IntArray, lines: Int, length: Int, lineStep: Int, step: Int, radius: Int) {
    val window = 2 * radius + 1
    for (line in 0 until lines) {
        val start = line * lineStep
        for (i in 0 until length) {
            var a = 0
            var r = 0
            var g = 0
            var b = 0
            for (k in -radius..radius) {
                val p = from[start + (i + k).coerceIn(0, length - 1) * step]
                a += (p ushr 24) and 0xFF
                r += (p shr 16) and 0xFF
                g += (p shr 8) and 0xFF
                b += p and 0xFF
            }
            to[start + i * step] = ((a / window) shl 24) or ((r / window) shl 16) or ((g / window) shl 8) or (b / window)
        }
    }
}

/** Ne garde que la dernière valeur d'une rafale ([millis] sans changement), sans répétition. */
@OptIn(FlowPreview::class)
internal fun <T> Flow<T>.settled(millis: Long = 300): Flow<T> = debounce(millis).distinctUntilChanged()

/** Ambiance de [url] : lue dans le cache seulement (comme [wallRequest]), petite, pixels lisibles. */
private suspend fun loadAmbient(context: PlatformContext, url: String): AmbientLook? {
    val request = wallRequest(context, url).newBuilder()
        .size(AMBIENT_SOURCE_SIZE)
        .allowHardware(false)
        .build()
    val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult ?: return null
    return withContext(Dispatchers.Default) {
        runCatching {
            val bitmap = ambientBitmap(result.image.toBitmap())
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            AmbientLook(bitmap.asImageBitmap(), ambientOpacity(colorfulness(pixels)))
        }.getOrNull()
    }
}

/**
 * Fond d'ambiance : les halos ([AuroraBackground]), et par-dessus l'affiche
 * [imageUrl] réduite, floutée et assombrie ([ambientBitmap]), étirée plein
 * cadre, en fondu de 300 ms (aucun sans animations, ni avant Android
 * 12L : [decorMoves]). Image absente du cache ou illisible : les halos seuls, sans
 * voile. L'image est recouverte d'un voile du fond, de [dimTop] en haut à
 * [dimBottom] en bas, qui se fond avec elle. Une affiche sans couleur s'efface
 * en partie devant les halos ([ambientOpacity]). Chaque nouvelle ambiance
 * redessine la source du flou ([LocalBackdropRedraw]). Décoratif : rien pour
 * le lecteur d'écran.
 */
@Composable
fun AmbientBackdrop(imageUrl: String?, dimTop: Float, dimBottom: Float, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val moves = decorMoves(Build.VERSION.SDK_INT, rememberAnimationsEnabled())
    val redraw = LocalBackdropRedraw.current
    var ambient by remember { mutableStateOf<AmbientLook?>(null) }
    LaunchedEffect(imageUrl, context) {
        ambient = if (imageUrl.isNullOrBlank()) null else loadAmbient(context, imageUrl)
        redraw()
    }
    val background = Hs.colors.background
    val veil = remember(background, dimTop, dimBottom) {
        Brush.verticalGradient(listOf(background.copy(alpha = dimTop), background.copy(alpha = dimBottom)))
    }
    Box(modifier.fillMaxSize()) {
        AuroraBackground(Modifier.matchParentSize())
        if (moves) {
            Crossfade(
                targetState = ambient,
                animationSpec = tween(CROSSFADE_MILLIS),
                modifier = Modifier.matchParentSize(),
                label = "ambient",
            ) { look -> AmbientImage(look, veil) }
        } else {
            // Sans fondu : l'image change en une fois, sans couche animée que le flou ne suivrait pas.
            Box(Modifier.matchParentSize()) { AmbientImage(ambient, veil) }
        }
    }
}

/** L'image d'ambiance et son voile ; sans image, rien : les halos restent entiers. */
@Composable
private fun AmbientImage(look: AmbientLook?, veil: Brush) {
    // Le voile va avec l'image et se fond avec elle ; l'opacité porte sur les deux ensemble.
    if (look != null) {
        Box(if (look.opacity < 1f) Modifier.fillMaxSize().alpha(look.opacity) else Modifier.fillMaxSize()) {
            Image(
                bitmap = look.image,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.matchParentSize(),
            )
            Box(Modifier.matchParentSize().background(veil))
        }
    }
}
