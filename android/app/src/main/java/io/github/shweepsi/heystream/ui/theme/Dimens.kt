package io.github.shweepsi.heystream.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Mesures (docs/DESIGN.md). TV : maquettes × 0,75 (écran de 960 × 540 dp).
 * Tablette : zones tactiles d'au moins 48 dp. Téléphone : plus dense
 * ([PhoneDimens]).
 */
@Immutable
data class HsDimens(
    val isTv: Boolean,
    /** Marges d'écran. */
    val screenHorizontal: Dp,
    val screenVertical: Dp,
    /** Espacements. */
    val gapSmall: Dp,
    val gap: Dp,
    val gapLarge: Dp,
    /** Contour de focus. */
    val focusBorder: Dp,
    /** Hauteur minimale d'un élément activable. */
    val minTouch: Dp,
    /** Ligne de catégorie. */
    val categoryRowHeight: Dp,
    /** Ligne de chaîne (numéro, logo, nom, programme). */
    val channelRowHeight: Dp,
    /** Logo de chaîne (16:10 environ). */
    val channelLogoWidth: Dp,
    val channelLogoHeight: Dp,
    /** Largeur des panneaux du direct. */
    val categoriesPanelWidth: Dp,
    val channelsPanelWidth: Dp,
    /**
     * Largeur du panneau des catégories des films / séries. Sur TV, plus large
     * que celui du direct (où il prendrait la place de l'aperçu vidéo) : un nom
     * comme « |FR| ✪ CRIME THRILLER DRAME » y tient sans être coupé.
     */
    val vodCategoriesPanelWidth: Dp,
    /** Grille d'affiches : colonnes fixes (TV, téléphone), sinon largeur minimale (tablette). */
    val posterColumns: Int,
    val posterMinWidth: Dp,
    val posterGapHorizontal: Dp,
    val posterGapVertical: Dp,
    /** Icônes. */
    val icon: Dp,
    val iconLarge: Dp,
    /** Barre de progression. */
    val progressHeight: Dp,
    /** Affiche de la fiche série. */
    val detailPosterWidth: Dp,
    /** Affiche de la fiche film (plus grande sur TV et tablette : la carte de verre prend sa hauteur). */
    val movieDetailPosterWidth: Dp,
    /** Lignes du résumé de la fiche film (hors écran bas). */
    val moviePlotLines: Int,
    /** Barre du haut (au doigt). */
    val topBarHeight: Dp = 48.dp,
)

val TvDimens = HsDimens(
    isTv = true,
    // Marges sûres d'un téléviseur (48 × 27 dp).
    screenHorizontal = 48.dp,
    screenVertical = 27.dp,
    gapSmall = 8.dp,
    gap = 16.dp,
    gapLarge = 24.dp,
    focusBorder = 2.dp,
    minTouch = 32.dp,
    // Passe de densité (2026-12-08) : lignes, grille et fiche film resserrées.
    categoryRowHeight = 30.dp,
    channelRowHeight = 44.dp,
    channelLogoWidth = 36.dp,
    channelLogoHeight = 24.dp,
    categoriesPanelWidth = 180.dp,
    channelsPanelWidth = 285.dp,
    vodCategoriesPanelWidth = 244.dp,
    posterColumns = 7,
    posterMinWidth = 110.dp,
    // 12 dp comme entre les rangées : rend aux affiches une part de ce que prend le panneau élargi.
    posterGapHorizontal = 12.dp,
    posterGapVertical = 12.dp,
    icon = 16.dp,
    iconLarge = 48.dp,
    progressHeight = 3.dp,
    detailPosterWidth = 255.dp,
    movieDetailPosterWidth = 300.dp,
    moviePlotLines = 6,
)

val TouchDimens = HsDimens(
    isTv = false,
    screenHorizontal = 24.dp,
    screenVertical = 16.dp,
    gapSmall = 8.dp,
    gap = 16.dp,
    gapLarge = 24.dp,
    focusBorder = 2.dp,
    minTouch = 48.dp,
    categoryRowHeight = 48.dp,
    channelRowHeight = 48.dp,
    channelLogoWidth = 48.dp,
    channelLogoHeight = 32.dp,
    categoriesPanelWidth = 220.dp,
    channelsPanelWidth = 360.dp,
    vodCategoriesPanelWidth = 220.dp,
    posterColumns = 0,
    posterMinWidth = 108.dp,
    posterGapHorizontal = 16.dp,
    posterGapVertical = 14.dp,
    icon = 20.dp,
    iconLarge = 48.dp,
    progressHeight = 4.dp,
    detailPosterWidth = 240.dp,
    movieDetailPosterWidth = 300.dp,
    moviePlotLines = 6,
)

/**
 * Téléphone : plus dense que la tablette, surtout les marges (16 dp au lieu
 * de 24). Cibles tactiles d'au moins 40 dp.
 *
 * Grille commune : marges d'écran de 16 (téléphone), 24 (tablette) ou 48 dp
 * (TV) ; espacements de 8, 16, 24 ou 32 dp ; coins de 12 dp.
 */
val PhoneDimens = TouchDimens.copy(
    screenHorizontal = 16.dp,
    screenVertical = 8.dp,
    minTouch = 40.dp,
    categoryRowHeight = 40.dp,
    channelRowHeight = 44.dp,
    channelLogoWidth = 42.dp,
    channelLogoHeight = 28.dp,
    iconLarge = 40.dp,
    // Téléphone récent en paysage : 6 affiches par ligne.
    posterColumns = 6,
    posterGapVertical = 12.dp,
    // Fiche film comme la fiche série : affiche de 240 dp, résumé de 4 lignes.
    movieDetailPosterWidth = 240.dp,
    moviePlotLines = 4,
)
