package io.github.shweepsi.heystream.ui.components

import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.PlatformContext
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import io.github.shweepsi.heystream.ui.theme.Hs

/** Voile du mur au centre de l'écran, sous les tuiles. */
internal const val WALL_DIM_CENTER = 0.40f

/** Voile du mur sur la bande du haut et celle du bas (heure, boutons, abonnement) : [wallVeilAlpha]. */
internal const val WALL_DIM_EDGE = 0.86f

/** Position du mur, fixe, quand les animations sont supprimées. */
internal const val WALL_STILL_DRIFT = 0.2f

/** Image d'une case du mur : lue dans le cache seulement, jamais sur le réseau. */
internal fun wallRequest(context: PlatformContext, url: String): ImageRequest =
    ImageRequest.Builder(context)
        .data(url)
        .networkCachePolicy(CachePolicy.DISABLED)
        .build()

/** Avancée du mur dans sa boucle (0 à 1) : [loop], ou [WALL_STILL_DRIFT] sans animations. */
internal fun wallDrift(loop: Float, animations: Boolean): Float = if (animations) loop else WALL_STILL_DRIFT

/**
 * Décor de l'accueil : un mur d'affiches incliné, qui déborde de l'écran et
 * défile lentement (une colonne sur deux monte, l'autre descend). Chaque case
 * est une affiche dessinée, recouverte de l'image de [posters] si elle est déjà
 * dans le cache, ou dès qu'elle y arrive ([arrived], affiches téléchargées depuis
 * l'ouverture) ; une liste plus courte que le mur se répète. La dérive n'est
 * lue qu'à la mise en place des couches : rien ne se recompose. Fixe avant
 * Android 12L ([decorMoves]), où chaque image chargée redessine la source du
 * flou ([LocalBackdropRedraw]). Décoratif : rien pour le lecteur d'écran.
 */
@Composable
fun PosterWall(posters: List<String>, modifier: Modifier = Modifier, arrived: Set<String> = emptySet()) {
    // Fixe sans animations, et avant Android 12L (voir [decorMoves]).
    val moves = decorMoves(Build.VERSION.SDK_INT, rememberAnimationsEnabled())
    val loop: State<Float>? = if (moves) {
        rememberInfiniteTransition(label = "poster-wall").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = LOOP_MILLIS, easing = LinearEasing)),
            label = "poster-wall-drift",
        )
    } else {
        null
    }
    val redraw = LocalBackdropRedraw.current
    val context = LocalContext.current
    val requests = remember(posters, context) { posters.map { wallRequest(context, it) } }
    BoxWithConstraints(modifier.clipToBounds()) {
        val wallWidth = maxWidth * WALL_SCALE
        val wallHeight = maxHeight * WALL_SCALE
        val tileWidth = (wallWidth - WallGap * (COLUMNS - 1)) / COLUMNS
        val tileHeight = tileWidth * 1.5f
        val period = tileHeight + WallGap
        // Assez de cases pour couvrir le mur incliné, plus une boucle qui entre.
        val repeats = ((wallHeight / period).toInt() + 2) / ROWS + 2
        Row(
            modifier = Modifier
                .requiredSize(wallWidth, wallHeight)
                .align(Alignment.Center)
                .graphicsLayer { rotationZ = TILT_DEGREES },
            horizontalArrangement = Arrangement.spacedBy(WallGap),
        ) {
            repeat(COLUMNS) { column ->
                val rising = column % 2 == 0
                Column(
                    modifier = Modifier
                        .width(tileWidth)
                        .wrapContentHeight(align = Alignment.Top, unbounded = true)
                        .graphicsLayer {
                            // Une boucle fait glisser la colonne de ROWS cases : la reprise ne se voit pas.
                            val travel = period.toPx() * ROWS
                            val drift = wallDrift(loop?.value ?: 0f, moves)
                            translationY = if (rising) (drift - 1f) * travel else -drift * travel
                        },
                    verticalArrangement = Arrangement.spacedBy(WallGap),
                ) {
                    repeat(repeats * ROWS) { row ->
                        val cell = column * ROWS + row % ROWS
                        val index = if (requests.isEmpty()) null else cell % requests.size
                        WallCell(
                            fill = Fills[(column * 3 + row % ROWS) % Fills.size],
                            request = index?.let(requests::get),
                            arrived = index != null && posters[index] in arrived,
                            onLoaded = redraw,
                            modifier = Modifier.size(tileWidth, tileHeight),
                        )
                    }
                }
            }
        }
    }
}

/** Une case : l'affiche dessinée, et par-dessus l'image si le cache l'a ; relue quand elle vient d'y arriver ([arrived]). */
@Composable
private fun WallCell(fill: Brush, request: ImageRequest?, arrived: Boolean, onLoaded: () -> Unit, modifier: Modifier) {
    Box(
        modifier
            .clip(PosterShape)
            .background(fill),
    ) {
        if (request != null) {
            key(arrived) {
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    onSuccess = { onLoaded() },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
    }
}

/**
 * Opacité du voile du mur à la hauteur [y] (0 en haut, 1 en bas) :
 * [WALL_DIM_EDGE] à plat sur la bande du haut (logo, heure, date) et sur celle
 * du bas (boutons, abonnement), puis une pente jusqu'à [WALL_DIM_CENTER] au
 * centre, sous les tuiles.
 */
internal fun wallVeilAlpha(y: Float): Float {
    val t = y.coerceIn(0f, 1f)
    return when {
        t <= VEIL_TOP_BAND -> WALL_DIM_EDGE
        t < VEIL_TOP_CENTER -> mix(WALL_DIM_EDGE, WALL_DIM_CENTER, (t - VEIL_TOP_BAND) / (VEIL_TOP_CENTER - VEIL_TOP_BAND))
        t <= VEIL_BOTTOM_CENTER -> WALL_DIM_CENTER
        t < VEIL_BOTTOM_BAND -> mix(WALL_DIM_CENTER, WALL_DIM_EDGE, (t - VEIL_BOTTOM_CENTER) / (VEIL_BOTTOM_BAND - VEIL_BOTTOM_CENTER))
        else -> WALL_DIM_EDGE
    }
}

private fun mix(from: Float, to: Float, fraction: Float): Float = from + (to - from) * fraction

/** Voile sur le mur : le fond à l'opacité [wallVeilAlpha], linéaire entre ses paliers. */
@Composable
fun WallVeil(modifier: Modifier = Modifier) {
    val background = Hs.colors.background
    val veil = remember(background) {
        Brush.verticalGradient(
            *VeilStops.map { y -> y to background.copy(alpha = wallVeilAlpha(y)) }.toTypedArray(),
        )
    }
    Box(modifier.background(veil))
}

/** Paliers du voile, en fraction de la hauteur. */
private const val VEIL_TOP_BAND = 0.18f
private const val VEIL_TOP_CENTER = 0.30f
private const val VEIL_BOTTOM_CENTER = 0.70f
private const val VEIL_BOTTOM_BAND = 0.82f
private val VeilStops = listOf(0f, VEIL_TOP_BAND, VEIL_TOP_CENTER, VEIL_BOTTOM_CENTER, VEIL_BOTTOM_BAND, 1f)

/** Teintes des affiches dessinées : du haut vers le bas de chacune. */
private val Palette = listOf(
    Color(0xFF2A4F9E) to Color(0xFF0E1630),
    Color(0xFFB4475A) to Color(0xFF3A1430),
    Color(0xFF2E8C83) to Color(0xFF0C2A2E),
    Color(0xFFD9893B) to Color(0xFF4A1F12),
    Color(0xFF6B4FD8) to Color(0xFF1B1446),
    Color(0xFF3C7A4F) to Color(0xFF0E2117),
)

private val Fills = Palette.map { (top, bottom) -> Brush.linearGradient(listOf(top, bottom)) }

private val PosterShape = RoundedCornerShape(10.dp)

/** Colonnes du mur (TV en paysage). */
private const val COLUMNS = 11

/** Cases distinctes par colonne : 11 × 4 = 44 affiches. */
private const val ROWS = 4

/** Le mur déborde de l'écran : incliné, il doit en couvrir les coins. */
private const val WALL_SCALE = 1.4f
private val WallGap = 12.dp
private const val TILT_DEGREES = -9f

/** Une boucle de dérive en 90 s. */
private const val LOOP_MILLIS = 90_000
