package io.github.shweepsi.heystream.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.shweepsi.heystream.R
import io.github.shweepsi.heystream.ui.theme.Hs
import io.github.shweepsi.heystream.ui.theme.HsColors
import io.github.shweepsi.heystream.ui.theme.Lucide
import kotlin.math.roundToInt

/**
 * Image du fournisseur (affiche, logo). Rien n'est affiché tant qu'elle n'est
 * pas chargée : le fond [placeholder] reste visible. Si elle manque ou ne se
 * charge pas, l'icône [fallback] (s'il y en a une) est posée au centre.
 */
@Composable
fun RemoteImage(
    url: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholder: Color = Hs.colors.surface2,
    fallback: ImageVector? = null,
) {
    var failed by remember(url) { mutableStateOf(false) }
    Box(modifier.background(placeholder), contentAlignment = Alignment.Center) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = contentScale,
                onError = { failed = true },
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (fallback != null && (url.isNullOrBlank() || failed)) {
            Icon(
                fallback,
                contentDescription = null,
                tint = Hs.colors.textSecondary.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxSize(0.28f),
            )
        }
    }
}

/** Logo de chaîne, sur un petit fond Surface 2 ; ses initiales s'il manque. */
@Composable
fun ChannelLogo(url: String?, name: String, modifier: Modifier = Modifier) {
    val dimens = Hs.dimens
    Box(
        modifier
            .size(dimens.channelLogoWidth, dimens.channelLogoHeight)
            .clip(Hs.shapes.logo)
            .background(Hs.colors.surface2),
        contentAlignment = Alignment.Center,
    ) {
        if (url.isNullOrBlank()) {
            Text(
                text = initials(name),
                style = Hs.type.badge,
                color = Hs.colors.textSecondary,
                maxLines = 1,
            )
        } else {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp),
            )
        }
    }
}

/** Deux initiales au plus (« Info Monde » → « IM »). */
fun initials(name: String): String =
    name.split(' ', '-', '_', '.', '|', ':')
        .filter { word -> word.firstOrNull()?.isLetterOrDigit() == true }
        .take(2)
        .joinToString("") { it.first().uppercase() }

/**
 * Barre de progression. Sur une image ou une vidéo ([onMedia]) : barre
 * `#F4F4F5` sur rail noir à 60 %, hors thème ; ailleurs : Primaire sur Surface 2.
 */
@Composable
fun ProgressRail(fraction: Float, modifier: Modifier = Modifier, onMedia: Boolean = false) {
    val height = Hs.dimens.progressHeight
    val shape = RoundedCornerShape(height / 2)
    val rail = if (onMedia) HsColors.MediaScrim else Hs.colors.surface2
    val bar = if (onMedia) HsColors.OnMedia else Hs.colors.primary
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(rail),
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .clip(shape)
                .background(bar),
        )
    }
}

/** Pastille « vu » : icône `check` sur fond noir à 60 %, hors thème. */
@Composable
fun WatchedBadge(modifier: Modifier = Modifier, size: Dp = if (Hs.isTv) 22.dp else 28.dp) {
    val label = stringResource(R.string.watched)
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(HsColors.MediaScrim)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Lucide.Check, contentDescription = null, tint = HsColors.OnMedia, modifier = Modifier.size(size * 0.62f))
    }
}

/** Badge « EN DIRECT » sur l'aperçu vidéo, hors thème. */
@Composable
fun LiveBadge(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.live_badge),
        style = Hs.type.badge,
        color = HsColors.OnMediaText,
        modifier = modifier
            .clip(Hs.shapes.pill)
            .background(HsColors.OnMedia)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

/** Filet intérieur de 1 dp de [color], tracé le long de [shape] par-dessus l'image. */
fun Modifier.imageEdge(shape: Shape, color: Color): Modifier = drawWithContent {
    drawContent()
    val width = 1.dp.toPx()
    val outline = shape.createOutline(Size(size.width - width, size.height - width), layoutDirection, this)
    translate(width / 2, width / 2) {
        drawOutline(outline, color, style = Stroke(width))
    }
}

/**
 * Affiche 2:3 avec le titre dessous (films, séries). Barre de progression si
 * commencée, pastille si vue (pas de barre sur un titre vu, sauf revisionnage).
 *
 * Lecteur d'écran : la zone qui prend le focus porte le titre (`contentDescription`, avec
 * l'avancement s'il y en a ; la pastille « vu » s'y ajoute), et le texte dessous sort de l'arbre
 * d'accessibilité : il serait lu deux fois. Pas de libellé d'action : « appuyez deux fois pour
 * *titre* » nommait l'action au lieu de lire le titre.
 */
@Composable
fun PosterCard(
    title: String,
    imageUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    progress: Float? = null,
    watched: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    fallbackIcon: ImageVector = Lucide.Film,
) {
    val dimens = Hs.dimens
    val shape = Hs.shapes.poster
    var focused by remember { mutableStateOf(false) }
    val description = if (progress != null) {
        stringResource(R.string.poster_in_progress, title, (progress * 100).roundToInt().coerceIn(0, 100))
    } else {
        title
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(POSTER_TITLE_GAP)) {
        HsSurface(
            onClick = onClick,
            onLongClick = onLongClick,
            focusScale = FocusScale.DEFAULT,
            shape = shape,
            color = Hs.colors.surface2,
            focusStyle = FocusStyle.Ring,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .onFocusChanged { focused = it.isFocused }
                .semantics { contentDescription = description },
        ) {
            RemoteImage(imageUrl, Modifier.fillMaxSize().imageEdge(shape, Hs.colors.glassBorder), fallback = fallbackIcon)
            if (watched) {
                WatchedBadge(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(if (dimens.isTv) 6.dp else 8.dp),
                )
            }
            if (progress != null) {
                ProgressRail(
                    fraction = progress,
                    onMedia = true,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(if (dimens.isTv) 8.dp else 10.dp),
                )
            }
        }
        Text(
            text = title,
            style = posterTitleStyle().copy(fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Normal),
            minLines = POSTER_TITLE_LINES,
            maxLines = POSTER_TITLE_LINES,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
            // Déjà dit par l'affiche (contentDescription) : pas lu une deuxième fois.
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

/**
 * Lignes du titre sous une affiche : deux, à la TV comme au doigt.
 * « American Gangster (2007) » se lit sans sélectionner l'affiche, et le II
 * se distingue du III.
 */
const val POSTER_TITLE_LINES = 2

/** Écart entre une affiche et son titre, à la TV comme au doigt (passe de densité). */
val POSTER_TITLE_GAP = 6.dp

@Composable
fun posterTitleStyle(): TextStyle = if (Hs.dimens.isTv) Hs.type.small else Hs.type.body
