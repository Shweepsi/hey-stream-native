package io.github.shweepsi.heystream.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

/**
 * Faux quand les animations sont supprimées dans les réglages d'accessibilité
 * d'Android (échelle de durée des animations à zéro) : rien ne s'agrandit ni
 * ne s'anime alors. Lu à l'affichage de l'écran.
 */
@Composable
fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }
}

/**
 * Retour d'appui au doigt de toute l'app (`LocalIndication`, posé par
 * `HeyStreamTheme`) : un voile de [color] sur l'élément tant qu'on appuie, qui
 * vient et repart en 150 ms ([animated] faux : sans transition). L'élément le
 * découpe à sa forme en plaçant `clip` avant `clickable`.
 */
class PressVeil(private val color: Color, private val animated: Boolean) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        PressVeilNode(interactionSource, color, animated)

    override fun equals(other: Any?): Boolean = other is PressVeil && other.color == color && other.animated == animated

    override fun hashCode(): Int = 31 * color.hashCode() + animated.hashCode()
}

private class PressVeilNode(
    private val interactionSource: InteractionSource,
    private val color: Color,
    private val animated: Boolean,
) : Modifier.Node(), DrawModifierNode {
    private val strength = Animatable(0f)

    override fun onAttach() {
        coroutineScope.launch {
            var presses = 0
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> presses++
                    is PressInteraction.Release, is PressInteraction.Cancel -> presses = (presses - 1).coerceAtLeast(0)
                }
                val target = if (presses > 0) 1f else 0f
                launch {
                    if (animated) {
                        strength.animateTo(target, tween(PRESS_MILLIS)) { invalidateDraw() }
                    } else {
                        strength.snapTo(target)
                        invalidateDraw()
                    }
                }
            }
        }
    }

    // Redessiné à chaque pas de l'animation, sans recomposition.
    override fun ContentDrawScope.draw() {
        drawContent()
        if (strength.value > 0f) drawRect(color = color, alpha = strength.value)
    }
}

private const val PRESS_MILLIS = 150
