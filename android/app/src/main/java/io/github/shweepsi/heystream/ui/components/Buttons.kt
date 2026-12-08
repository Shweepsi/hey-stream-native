package io.github.shweepsi.heystream.ui.components

import android.graphics.ComposeShader
import android.graphics.PorterDuff
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.shweepsi.heystream.ui.theme.Hs

/** Importance d'un bouton. */
enum class ButtonStyle {
    /** Action principale : dégradé bleu, reflet et halo, comme « Reprendre ». */
    Primary,

    /** Action secondaire : verre. */
    Secondary,

    /** Sur le mur d'affiches : verre sombre, teinte `chromeFill` (« Rechercher », « Réglages » de l'accueil). */
    Surface,

    /** Sans fond (retour de la barre du haut). */
    Ghost,
}

/**
 * Bouton en pastille. Principal : dégradé bleu, reflet en haut et halo
 * dessous ; inactif, il perd sa couleur (verre neutre, texte estompé) au lieu
 * de devenir un bleu délavé qu'on prendrait pour un bouton actif.
 */
@Composable
fun HsButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    style: ButtonStyle = ButtonStyle.Secondary,
    enabled: Boolean = true,
) {
    val colors = Hs.colors
    val dimens = Hs.dimens
    val shape = Hs.shapes.pill
    val prominent = style == ButtonStyle.Primary && enabled
    val glow = colors.primaryFill.copy(alpha = 0.45f)
    val primaryFill = remember(colors.primaryFill, colors.primaryFillEnd) {
        SheenGradient(colors.primaryFill, colors.primaryFillEnd)
    }
    HsSurface(
        onClick = onClick,
        modifier = modifier
            .defaultMinSize(minHeight = dimens.minTouch)
            // Halo coloré sous le bouton principal.
            .then(if (prominent) Modifier.shadow(14.dp, shape, clip = false, ambientColor = glow, spotColor = glow) else Modifier),
        enabled = enabled,
        shape = shape,
        contentColor = when {
            !enabled -> colors.textSecondary
            prominent -> colors.onPrimary
            else -> colors.text
        },
        contentPadding = PaddingValues(
            horizontal = if (dimens.isTv) 18.dp else 20.dp,
            vertical = if (dimens.isTv) 10.dp else 12.dp,
        ),
        contentAlignment = Alignment.Center,
        glass = when {
            style == ButtonStyle.Ghost || prominent -> null
            // Lisible sur une affiche blanche du mur.
            style == ButtonStyle.Surface -> colors.chromeFill
            else -> colors.glassFill
        },
        fill = if (prominent) primaryFill else null,
        focusStyle = if (prominent) FocusStyle.Primary else FocusStyle.Glass,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(if (dimens.isTv) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(dimens.icon), tint = LocalContentColor.current)
            }
            Text(text, style = Hs.type.label, color = LocalContentColor.current, maxLines = 1)
        }
    }
}

/** Bouton rond à icône seule, en verre (sans fond : [ButtonStyle.Ghost]) ; [label] est lu par l'accessibilité. */
@Composable
fun HsIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Secondary,
    selected: Boolean = false,
    /** Petit texte au centre d'une icône plus grande (« 10 » dans la flèche du recul). */
    caption: String? = null,
    /** Couleur de l'icône, si elle n'est pas celle du texte (cœur rouge d'un favori). */
    tint: Color? = null,
) {
    val colors = Hs.colors
    val dimens = Hs.dimens
    HsSurface(
        onClick = onClick,
        modifier = modifier
            .size(if (dimens.isTv) 40.dp else 48.dp)
            .semantics { contentDescription = label },
        selected = selected,
        shape = CircleShape,
        contentColor = colors.text,
        contentAlignment = Alignment.Center,
        glass = if (style == ButtonStyle.Ghost) null else colors.glassFill,
    ) {
        if (caption == null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(dimens.icon), tint = tint ?: LocalContentColor.current)
        } else {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(dimens.icon * 1.6f), tint = LocalContentColor.current)
                Text(
                    caption,
                    style = Hs.type.badge.copy(fontSize = if (dimens.isTv) 9.sp else 10.sp, letterSpacing = 0.sp),
                    color = LocalContentColor.current,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Fond du bouton principal : dégradé de [top] à [bottom], recouvert d'un
 * reflet blanc à 20 % en haut, effacé à 60 % de la hauteur.
 */
private data class SheenGradient(val top: Color, val bottom: Color) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val end = Offset(0f, size.height)
        val base = LinearGradientShader(Offset.Zero, end, listOf(top, bottom))
        val sheen = LinearGradientShader(
            from = Offset.Zero,
            to = end,
            colors = listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0f), Color.White.copy(alpha = 0f)),
            colorStops = listOf(0f, 0.6f, 1f),
        )
        return ComposeShader(base, sheen, PorterDuff.Mode.SRC_OVER)
    }
}
