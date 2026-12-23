package io.github.shweepsi.heystream.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import io.github.shweepsi.heystream.R
import io.github.shweepsi.heystream.ui.Formats
import io.github.shweepsi.heystream.ui.components.AMBIENT_DETAIL_BOTTOM
import io.github.shweepsi.heystream.ui.components.AMBIENT_DETAIL_TOP
import io.github.shweepsi.heystream.ui.components.AmbientBackdrop
import io.github.shweepsi.heystream.ui.components.AppBackdrop
import io.github.shweepsi.heystream.ui.components.ButtonStyle
import io.github.shweepsi.heystream.ui.components.GlassSurface
import io.github.shweepsi.heystream.ui.components.HsButton
import io.github.shweepsi.heystream.ui.components.HsIconButton
import io.github.shweepsi.heystream.ui.components.HsTopBar
import io.github.shweepsi.heystream.ui.components.ProgressRail
import io.github.shweepsi.heystream.ui.components.RemoteImage
import io.github.shweepsi.heystream.ui.components.imageEdge
import io.github.shweepsi.heystream.ui.theme.Hs
import io.github.shweepsi.heystream.ui.theme.Lucide
import io.github.shweepsi.heystream.ui.theme.tabular

/** En dessous, le résumé est ramené à 2 lignes pour que les boutons restent visibles. */
private val COMPACT_HEIGHT = 400.dp

/** Marges d'une fiche : maquette TV (64 × 80 px) ramenée un peu pour les boutons. */
internal object DetailLayout {
    val tvHorizontal = 48.dp
    val tvVertical = 36.dp
    val tvGap = 36.dp

    /** Marge intérieure d'une carte de verre : TV, doigt. */
    val tvCardPadding = 28.dp
    val touchCardPadding = 20.dp
}

/** Marge intérieure des cartes de verre d'une fiche. */
internal val detailCardPadding: Dp
    @Composable get() = if (Hs.isTv) DetailLayout.tvCardPadding else DetailLayout.touchCardPadding

/**
 * Cadre d'une fiche : l'affiche du titre ([imageUrl]) floutée en fond
 * d'ambiance, source du flou des cartes de verre ; barre du haut au doigt
 * (retour, section), rien sur TV (la touche Retour suffit). Le contenu évite
 * les barres système.
 */
@Composable
internal fun DetailFrame(imageUrl: String?, sectionTitle: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    AppBackdrop(decor = { AmbientBackdrop(imageUrl, AMBIENT_DETAIL_TOP, AMBIENT_DETAIL_BOTTOM) }) {
        Column(Modifier.fillMaxSize()) {
            if (!Hs.isTv) HsTopBar(title = sectionTitle, onBack = onBack)
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
            ) {
                content()
            }
        }
    }
}

/**
 * Affiche à gauche (coins de l'affiche, filet du verre), contenu défilant à
 * droite. L'affiche, large de [posterWidth] au plus, se réduit sur un écran
 * bas (téléphone en paysage, tablette en fenêtre) pour rester entière, en
 * gardant le 2:3 ; [body] reçoit sa hauteur (`posterHeight`).
 */
@Composable
internal fun PosterLayout(
    image: String?,
    fallbackIcon: ImageVector,
    posterWidth: Dp = Hs.dimens.detailPosterWidth,
    body: @Composable (modifier: Modifier, contentPadding: PaddingValues, compact: Boolean, posterHeight: Dp) -> Unit,
) {
    val dimens = Hs.dimens
    val horizontal = if (dimens.isTv) DetailLayout.tvHorizontal else dimens.screenHorizontal
    val vertical = if (dimens.isTv) DetailLayout.tvVertical else dimens.screenVertical
    val gap = if (dimens.isTv) DetailLayout.tvGap else dimens.gapLarge
    val posterShape = Hs.shapes.poster
    val posterEdge = Hs.colors.glassBorder
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val byHeight: Dp = (maxHeight - vertical * 2) * (2f / 3f)
        val shownWidth = min(posterWidth, byHeight).coerceAtLeast(96.dp)
        val compact = maxHeight < COMPACT_HEIGHT
        Row(
            Modifier
                .fillMaxSize()
                .padding(start = horizontal),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            RemoteImage(
                url = image,
                fallback = fallbackIcon,
                modifier = Modifier
                    .padding(vertical = vertical)
                    .width(shownWidth)
                    .aspectRatio(2f / 3f)
                    .clip(posterShape)
                    .imageEdge(posterShape, posterEdge),
            )
            body(
                Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                PaddingValues(top = vertical, bottom = vertical, end = horizontal),
                // Écran bas (téléphone en paysage) : résumé raccourci, boutons visibles.
                compact,
                shownWidth * 1.5f,
            )
        }
    }
}

/**
 * Carte de verre d'une fiche, sur toute la largeur de la colonne : elle
 * floute l'ambiance derrière elle. [spacing] sépare ses blocs. [minHeight] :
 * hauteur minimale de la carte (celle de l'affiche, fiche film) ; un contenu
 * plus haut l'agrandit, jamais rogné.
 */
@Composable
internal fun DetailCard(
    spacing: Dp,
    modifier: Modifier = Modifier,
    minHeight: Dp = Dp.Unspecified,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassSurface(modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .padding(detailCardPadding),
            verticalArrangement = Arrangement.spacedBy(spacing),
            content = content,
        )
    }
}

/**
 * Titre, ligne d'infos (seulement les champs fournis) et résumé ([plotLines]
 * lignes au plus : 4 par défaut, 6 sur la fiche film à la TV et sur tablette ;
 * 2 sur un écran bas).
 */
@Composable
internal fun DetailHeaderBlock(header: DetailHeader, modifier: Modifier = Modifier, compact: Boolean = false, plotLines: Int = 4) {
    val dimens = Hs.dimens
    Column(modifier, verticalArrangement = Arrangement.spacedBy(if (dimens.isTv) 9.dp else 10.dp)) {
        Text(
            text = header.title,
            style = Hs.type.headline,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val parts = metaParts(header)
        if (parts.isNotEmpty()) MetaLine(parts)
        val plot = header.plot
        if (plot != null) {
            Text(
                text = plot,
                style = Hs.type.bodyLarge,
                maxLines = if (compact) 2 else plotLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(top = if (dimens.isTv) 9.dp else if (compact) 0.dp else 6.dp)
                    .widthIn(max = 640.dp),
            )
        }
    }
}

/** « 2025 · 1 h 52 · ★ 7.2 » ; les points ne sont pas lus par l'accessibilité. */
@Composable
private fun MetaLine(parts: List<MetaPart>) {
    val color = Hs.colors.textSecondary
    val style = Hs.type.body.tabular()
    Row(horizontalArrangement = Arrangement.spacedBy(if (Hs.isTv) 9.dp else 10.dp), verticalAlignment = Alignment.CenterVertically) {
        parts.forEachIndexed { index, part ->
            if (index > 0) {
                Text("·", style = style, color = color, modifier = Modifier.clearAndSetSemantics { })
            }
            when (part) {
                is MetaPart.Year -> Text(part.text, style = style, color = color, maxLines = 1)
                is MetaPart.Duration -> Text(durationText(part.hours, part.minutes), style = style, color = color, maxLines = 1)
                is MetaPart.Rating -> {
                    val label = stringResource(R.string.detail_rating, part.text)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clearAndSetSemantics { contentDescription = label },
                    ) {
                        Icon(Lucide.Star, contentDescription = null, tint = color, modifier = Modifier.size(Hs.dimens.icon * 0.85f))
                        Text(part.text, style = style, color = color, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** « 1 h 52 », « 45 min ». */
@Composable
internal fun durationText(hours: Long, minutes: Long): String =
    if (hours > 0) stringResource(R.string.duration_hm, hours, minutes) else stringResource(R.string.duration_m, minutes)

@Composable
internal fun durationText(seconds: Long): String {
    val (hours, minutes) = Formats.hoursMinutes(seconds)
    return durationText(hours, minutes)
}

/** « Vu jusqu’à 1:07:20 » et « 45 min restantes » au-dessus de la barre. */
@Composable
internal fun ProgressBlock(progress: WatchProgress, modifier: Modifier = Modifier) {
    val dimens = Hs.dimens
    Column(
        modifier.widthIn(max = if (dimens.isTv) 315.dp else 380.dp),
        verticalArrangement = Arrangement.spacedBy(if (dimens.isTv) 6.dp else 8.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.watched_until, Formats.clock(progress.positionMs)),
                style = Hs.type.small.tabular(),
                color = Hs.colors.textSecondary,
                maxLines = 1,
            )
            Spacer(Modifier.weight(1f))
            progress.remainingMinutes?.let { minutes ->
                Text(
                    text = pluralStringResource(R.plurals.remaining_minutes, minutes.toInt(), minutes),
                    style = Hs.type.small.tabular(),
                    color = Hs.colors.textSecondary,
                    maxLines = 1,
                )
            }
        }
        progress.fraction?.let { ProgressRail(it) }
    }
}

/** Favori : cœur plein, couleur principale, quand le titre est dans les favoris ; sinon cœur au trait. */
@Composable
internal fun FavoriteButton(favorite: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    HsIconButton(
        icon = if (favorite) Lucide.HeartFilled else Lucide.Heart,
        tint = if (favorite) Hs.colors.primary else null,
        label = stringResource(if (favorite) R.string.favorite_remove else R.string.favorite_add),
        onClick = onClick,
        modifier = modifier,
    )
}

/**
 * « Marquer comme vu / non vu » (icône `check`). Sur un écran bas
 * ([compact], téléphone en paysage), icône seule, libellé lu par
 * l'accessibilité (docs/DESIGN.md) : tous les boutons tiennent sur une ligne,
 * visibles sans défiler. L'icône montre l'état, comme le cœur du favori.
 */
@Composable
internal fun WatchedButton(watched: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, compact: Boolean = false) {
    if (compact) {
        HsIconButton(
            icon = if (watched) Lucide.CircleCheck else Lucide.Check,
            label = stringResource(if (watched) R.string.mark_unwatched else R.string.mark_watched),
            onClick = onClick,
            modifier = modifier,
        )
        return
    }
    HsButton(
        text = stringResource(if (watched) R.string.mark_unwatched else R.string.mark_watched),
        onClick = onClick,
        icon = Lucide.Check,
        style = ButtonStyle.Secondary,
        modifier = modifier,
    )
}

/** Erreur d'une fiche (rien à afficher) : message et « Réessayer », qui prend le focus. */
@Composable
internal fun DetailError(message: String, onRetry: () -> Unit) {
    val retry = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { retry.requestFocus() } }
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.widthIn(max = 420.dp),
        ) {
            Icon(Lucide.CircleAlert, contentDescription = null, tint = Hs.colors.error, modifier = Modifier.size(32.dp))
            Text(stringResource(R.string.detail_unavailable), style = Hs.type.itemTitle, textAlign = TextAlign.Center)
            Text(message, style = Hs.type.body, color = Hs.colors.textSecondary, textAlign = TextAlign.Center)
            HsButton(
                text = stringResource(R.string.retry),
                onClick = onRetry,
                icon = Lucide.RefreshCw,
                modifier = Modifier.focusRequester(retry),
            )
        }
    }
}
