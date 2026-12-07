package io.github.shweepsi.heystream.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Couleurs du thème, habillage verre (docs/superpowers/specs/2026-12-07-habillage-verre-design.md).
 * Thème toujours sombre : un fond presque noir, des panneaux de verre
 * translucides, un bleu pour l'action et le focus.
 */
@Immutable
data class HsColors(
    val background: Color,
    /** Transitoire : égal à [glassFillFallback], retiré avec les anciennes surfaces. */
    val surface: Color,
    /** Puces, champs, boutons secondaires, élément sélectionné (TV). */
    val surface2: Color,
    val separator: Color,
    val text: Color,
    val textSecondary: Color,
    /** Bleu d'accent : texte et icônes actifs. */
    val primary: Color,
    /** Dégradé du bouton principal, de [primaryFill] à [primaryFillEnd]. */
    val primaryFill: Color,
    val primaryFillEnd: Color,
    val onPrimary: Color,
    /** Verre : remplissage translucide, bordure et reflet du haut. */
    val glassFill: Color,
    /** Verre sans flou (appareil sans RenderEffect) : presque opaque. */
    val glassFillFallback: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    /** Barres de navigation et d'en-tête posées sur le contenu. */
    val chromeFill: Color,
    val accent: Color,
    val error: Color,
    val success: Color,
    val warning: Color,
    /** Liseré clair du focus de la télécommande. */
    val focusEdge: Color,
) {
    companion object {
        /** Contour de focus de la télécommande et du champ actif. */
        val Focus = Color(0xFF8EC1FF)

        /** Erreur, abonnement expiré ou bientôt expiré. */
        val Alert = Color(0xFFFF8A80)

        /** Cœur des favoris. */
        val Favorite = Color(0xFF4F9CF7)

        /**
         * Sur une image ou une vidéo, hors thème : badge « EN DIRECT », barre
         * de progression et coche « vu » d'une affiche.
         */
        val OnMedia = Color(0xFFF4F4F5)
        val OnMediaText = Color(0xFF121214)

        /** Noir à 60 % : rail de progression et pastille sur une image. */
        val MediaScrim = Color(0x99000000)

        /** Fond du lecteur vidéo. */
        val Video = Color(0xFF0B0B0D)
    }
}

private val GlassFallback = Color(0xFF1B1B22).copy(alpha = 0.88f)

val DarkColors = HsColors(
    background = Color(0xFF0C0C0F),
    surface = GlassFallback,
    surface2 = Color.White.copy(alpha = 0.16f),
    separator = Color.White.copy(alpha = 0.14f),
    text = Color(0xFFF5F5F8),
    textSecondary = Color(0xFFF5F5F8).copy(alpha = 0.72f),
    primary = Color(0xFF4F9CF7),
    primaryFill = Color(0xFF2E74DB),
    primaryFillEnd = Color(0xFF2462C8),
    onPrimary = Color.White,
    glassFill = Color.White.copy(alpha = 0.09f),
    glassFillFallback = GlassFallback,
    glassBorder = Color.White.copy(alpha = 0.20f),
    glassHighlight = Color.White.copy(alpha = 0.42f),
    chromeFill = Color(0xFF101015).copy(alpha = 0.68f),
    accent = Color(0xFF7C5CFF),
    error = Color(0xFFFF8A80),
    success = Color(0xFF5FD49A),
    warning = Color(0xFFF2B65A),
    focusEdge = Color(0xFF8EC1FF),
)
