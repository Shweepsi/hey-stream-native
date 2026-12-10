package io.github.shweepsi.heystream.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Formes de l'habillage verre : grands rayons, pastilles. */
@Immutable
data class HsShapes(
    val card: RoundedCornerShape,
    val pill: RoundedCornerShape,
    val poster: RoundedCornerShape,
    val row: RoundedCornerShape,
    val logo: RoundedCornerShape,
)

/** Rayon d'une carte de verre. */
val CardRadius = 28.dp

val GlassShapes = HsShapes(
    card = RoundedCornerShape(CardRadius),
    pill = RoundedCornerShape(50),
    poster = RoundedCornerShape(16.dp),
    row = RoundedCornerShape(18.dp),
    logo = RoundedCornerShape(10.dp),
)

/** Forme concentrique : le rayon du parent moins la marge, jamais négatif. */
fun concentric(parentRadius: Dp, padding: Dp): RoundedCornerShape =
    RoundedCornerShape((parentRadius - padding).coerceAtLeast(0.dp))
