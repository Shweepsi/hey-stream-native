package io.github.shweepsi.heystream.ui.components

import android.os.Build
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.shweepsi.heystream.ui.theme.Hs

/** Agrandissement au focus (docs/DESIGN.md). */
object FocusScale {
    /** Tuiles, boutons, affiches. */
    const val DEFAULT = 1.05f

    /** Lignes de liste pleine largeur : pas d'agrandissement (déborderait du panneau). */
    const val NONE = 1f
}

/** Dessin du focus de la télécommande sur un [HsSurface]. */
enum class FocusStyle {
    /** Verre éclairé : voile blanc, liseré clair, reflet en haut, halo bleu. */
    Glass,

    /** Contour clair à 2 dp autour de la forme, halo bleu (affiches, images). */
    Ring,

    /** Bouton principal : bleu plus vif, liseré clair, halo bleu intense. */
    Primary,
}

/** Agrandissement visé : aucun sans focus, ni quand les animations sont supprimées. */
internal fun focusScaleTarget(focused: Boolean, focusScale: Float, animations: Boolean): Float =
    if (focused && animations) focusScale else 1f

/** Ombre de l'élément focalisé. */
private val FOCUS_SHADOW = 12.dp

/** Courbe « ease-out » des animations de focus. */
val EaseOut = CubicBezierEasing(0f, 0f, 0.58f, 1f)

/** Durée des animations de focus (120–150 ms). */
const val FOCUS_ANIMATION_MS = 130

/**
 * Élément activable à la télécommande comme au doigt (docs/DESIGN.md).
 *
 * - **Fond** : [fill] s'il est donné, sinon le verre teinté de [glass]
 *   (flou du fond fourni par [LocalHazeState]), sinon [color].
 * - **Focus** (télécommande, clavier) : selon [focusStyle] (verre éclairé,
 *   contour ou bouton principal), halo bleu et agrandissement [focusScale]
 *   (aucun si les animations sont supprimées).
 * - **Sélectionné** ([selected]) : fond Surface 2 et filet clair, partout (TV,
 *   tablette, téléphone) ; le texte garde sa couleur.
 * - **Appui au doigt** : le voile de `LocalIndication` ([PressVeil]).
 *
 * La couleur du contenu est fournie par `LocalContentColor`.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HsSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    shape: Shape = Hs.shapes.row,
    color: Color = Color.Transparent,
    contentColor: Color = Hs.colors.text,
    focusScale: Float = FocusScale.DEFAULT,
    contentPadding: PaddingValues = PaddingValues(),
    contentAlignment: Alignment = Alignment.TopStart,
    role: Role = Role.Button,
    onClickLabel: String? = null,
    interactionSource: MutableInteractionSource? = null,
    glass: Color? = null,
    fill: Brush? = null,
    focusStyle: FocusStyle = FocusStyle.Glass,
    content: @Composable BoxScope.() -> Unit,
) {
    val interaction = interactionSource ?: remember { MutableInteractionSource() }
    // État de focus lu directement (pas par les interactions) : un focus
    // demandé dès l'ouverture de l'écran arrive avant que ses écouteurs ne
    // soient prêts, et son dessin manquerait.
    var focused by remember { mutableStateOf(false) }
    val isTv = Hs.isTv
    val colors = Hs.colors
    val hazeState = LocalHazeState.current
    val indication = LocalIndication.current
    val scale by animateFloatAsState(
        targetValue = focusScaleTarget(focused, focusScale, rememberAnimationsEnabled()),
        animationSpec = tween(FOCUS_ANIMATION_MS, easing = EaseOut),
        label = "focusScale",
    )
    // Force du dessin de focus (0 à 1), lue au dessin seulement.
    val focusAmount = animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = tween(FOCUS_ANIMATION_MS, easing = EaseOut),
        label = "focusAmount",
    )
    val hasBackground = selected || fill != null || glass != null || color.alpha > 0f
    val background = when {
        selected -> Modifier
            .background(colors.surface2)
            .border(1.dp, SelectedEdge, shape)
        fill != null -> Modifier.background(fill)
        glass != null -> Modifier.glass(shape, hazeState, colors, glass)
        else -> Modifier.background(color)
    }
    // Verre flouté : le voile, le liseré et le contenu vont dans une couche à part, pour que
    // l'animation du focus ne redessine pas le flou (avant Android 12L, Haze le recalcule à chaque dessin).
    val blurredGlass = !selected && fill == null && glass != null && hazeState != null
    // Avant Android 12L, Haze refait le flou dès que la position de l'élément change, agrandissement
    // de couche compris : toute l'animation du focus relançait le flou (mesuré sur la Mi Box). Là,
    // l'agrandissement est donc appliqué au dessin, que Haze ne voit pas. Et l'élément focalisé ne
    // passe pas au premier plan : le replacer faisait refaire le flou de tout le verre de l'écran
    // (six surfaces sur l'accueil, 40 à 90 ms chacune) ; la fin de son halo passe alors sous le voisin
    // dessiné après lui. Enfin le verre n'est plus un fond du modificateur mais un élément à part,
    // gardé en texture : pendant l'animation, la puce graphique pose une image par tuile au lieu de
    // refaire le flou étiré, le grain, la teinte et le filet (20 ms par image sur la Mi Box).
    val drawScaled = blurredGlass && Build.VERSION.SDK_INT < LIVE_BLUR_SDK
    val (glowStrength, glowRadius) = when (focusStyle) {
        FocusStyle.Glass -> 0.60f to 30.dp
        FocusStyle.Ring -> 0.75f to 28.dp
        FocusStyle.Primary -> 0.90f to 30.dp
    }
    val ringWidth = Hs.dimens.focusBorder
    Box(
        modifier = modifier
            .zIndex(if (focused && !drawScaled) 1f else 0f)
            .graphicsLayer {
                if (!drawScaled) {
                    scaleX = scale
                    scaleY = scale
                }
                // Ombre douce sous le verre focalisé et agrandi, s'il a un fond :
                // sous un fond transparent, l'ombre dessinerait une tache grise.
                if (focused && focusStyle == FocusStyle.Glass && focusScale > 1f && hasBackground) {
                    this.shape = shape
                    shadowElevation = FOCUS_SHADOW.toPx()
                }
            }
            .then(
                if (drawScaled) {
                    Modifier.drawWithContent {
                        val factor = scale
                        scale(factor) { this@drawWithContent.drawContent() }
                    }
                } else {
                    Modifier
                },
            )
            // Halo hors de la découpe : il déborde autour de la forme.
            .focusGlow({ focusAmount.value * glowStrength }, shape, colors.primary, glowRadius)
            .then(
                if (focusStyle == FocusStyle.Ring) {
                    Modifier.focusRing({ focusAmount.value }, colors.focusEdge, shape, ringWidth)
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .then(if (drawScaled) Modifier else background)
            .then(if (blurredGlass && !drawScaled) Modifier.graphicsLayer { } else Modifier)
            .focusOverlay(focusStyle, { focusAmount.value }, shape, colors.focusEdge, under = !drawScaled)
            .semantics { this.selected = selected }
            .onFocusChanged { focused = it.isFocused }
            .combinedClickable(
                interactionSource = interaction,
                indication = if (isTv) null else indication,
                enabled = enabled,
                role = role,
                onClickLabel = onClickLabel,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .padding(contentPadding),
        contentAlignment = contentAlignment,
    ) {
        if (drawScaled) {
            // Gardé d'une recomposition à l'autre : un modificateur de mise en page neuf à chaque
            // changement de focus replaçait le verre, et Haze refaisait alors le flou de tout l'écran.
            val full = remember(contentPadding) { Modifier.outset(contentPadding) }
            // Le verre, en texture, sur toute la surface (marges du contenu comprises).
            Box(
                Modifier
                    .matchParentSize()
                    .then(full)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .glass(shape, hazeState, colors, glass ?: colors.glassFill),
            )
            // Le voile du focus, entre le verre et le contenu.
            Box(
                Modifier
                    .matchParentSize()
                    .then(full)
                    .drawBehind { drawFocusUnder(focusStyle, focusAmount.value, shape) },
            )
        }
        CompositionLocalProvider(LocalContentColor provides contentColor, LocalSurfaceFocused provides focused) {
            content()
        }
    }
}

/** Déborde de [padding] autour de la place donnée : un fond posé dans un contenu à marges couvre toute la surface. */
private fun Modifier.outset(padding: PaddingValues): Modifier = layout { measurable, constraints ->
    val left = padding.calculateLeftPadding(layoutDirection).roundToPx()
    val right = padding.calculateRightPadding(layoutDirection).roundToPx()
    val top = padding.calculateTopPadding().roundToPx()
    val bottom = padding.calculateBottomPadding().roundToPx()
    val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth + left + right, constraints.maxHeight + top + bottom))
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(-left, -top) }
}

/** Le [HsSurface] englobant a le focus (télécommande) : un nom trop long y défile ([marqueeWhen]). */
val LocalSurfaceFocused = compositionLocalOf { false }

/**
 * Nom trop long pour sa place : il défile quand l'élément est mis en avant
 * (focus à la télécommande, sélection au doigt) au lieu d'être coupé par
 * « … ». Sur TV, seul l'élément focalisé défile : une ligne à la fois sur la
 * Mi Box S.
 */
fun Modifier.marqueeWhen(active: Boolean): Modifier =
    if (active) basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1_000, repeatDelayMillis = 1_500) else this

/**
 * Focus dessiné dans la forme, d'opacité [amount] : sous le contenu, l'aplat
 * du bouton principal ou le voile du verre ; par-dessus, le liseré et le
 * reflet.
 */
private fun Modifier.focusOverlay(
    style: FocusStyle,
    amount: () -> Float,
    shape: Shape,
    edge: Color,
    /** Faux quand le dessous est dessiné ailleurs ([drawFocusUnder], verre gardé en texture). */
    under: Boolean = true,
): Modifier =
    drawWithContent {
        val alpha = amount()
        if (under) drawFocusUnder(style, alpha, shape)
        drawContent()
        if (alpha <= 0f) return@drawWithContent
        when (style) {
            FocusStyle.Glass -> {
                insetStroke(shape, SolidColor(edge), FOCUS_EDGE.toPx(), alpha)
                insetStroke(shape, FocusHighlight, 1.dp.toPx(), alpha)
            }
            FocusStyle.Primary -> insetStroke(shape, SolidColor(PrimaryFocusEdge), FOCUS_EDGE.toPx(), alpha)
            FocusStyle.Ring -> Unit
        }
    }

/** Le dessous du focus, d'opacité [alpha] : l'aplat du bouton principal ou le voile du verre. */
private fun DrawScope.drawFocusUnder(style: FocusStyle, alpha: Float, shape: Shape) {
    if (alpha <= 0f) return
    when (style) {
        FocusStyle.Primary ->
            drawOutline(shape.createOutline(size, layoutDirection, this), PrimaryFocusFill, alpha = alpha)
        // Le verre s'éclaircit, pas ce qui est posé dessus (logo, icône).
        FocusStyle.Glass -> drawRect(FocusVeil, alpha = alpha)
        FocusStyle.Ring -> Unit
    }
}

/** Trait de [width] tracé dans la forme, contre ses bords. */
private fun DrawScope.insetStroke(shape: Shape, brush: Brush, width: Float, alpha: Float) {
    val outline = shape.createOutline(Size(size.width - width, size.height - width), layoutDirection, this)
    translate(width / 2, width / 2) {
        drawOutline(outline, brush, alpha = alpha, style = Stroke(width))
    }
}

/** Contour de focus tracé à [FOCUS_RING_GAP] autour de la forme, hors de ses bords. */
private fun Modifier.focusRing(amount: () -> Float, color: Color, shape: Shape, width: Dp): Modifier = drawWithContent {
    drawContent()
    val alpha = amount()
    if (alpha > 0f) {
        val inset = FOCUS_RING_GAP.toPx() + width.toPx() / 2
        val size = Size(size.width + inset * 2, size.height + inset * 2)
        val outline = shape.createOutline(size, layoutDirection, this)
        translate(-inset, -inset) {
            drawOutline(outline, color, alpha = alpha, style = Stroke(width.toPx()))
        }
    }
}

/** Écart entre la forme et son contour de focus. */
private val FOCUS_RING_GAP = 2.dp

/** Liseré intérieur du focus. */
private val FOCUS_EDGE = 2.dp

/** Filet de l'élément sélectionné. */
private val SelectedEdge = Color.White.copy(alpha = 0.18f)

/** Voile du verre focalisé. */
private val FocusVeil = Color.White.copy(alpha = 0.20f)

/** Reflet du bord haut du verre focalisé. */
private val FocusHighlight = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.80f),
    0.3f to Color.White.copy(alpha = 0f),
)

/** Bouton principal focalisé : bleu plus vif que son repos. */
private val PrimaryFocusFill = Brush.verticalGradient(listOf(Color(0xFF3D86EA), Color(0xFF2A6AD4)))

/** Liseré intérieur du bouton principal focalisé. */
private val PrimaryFocusEdge = Color(0xFFDBEAFF)
