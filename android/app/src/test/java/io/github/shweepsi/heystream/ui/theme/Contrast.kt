package io.github.shweepsi.heystream.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance

/** Rapport de contraste WCAG ; un premier plan translucide est d'abord posé sur le fond. */
fun contrast(foreground: Color, background: Color): Double {
    val fg = foreground.compositeOver(background)
    val l1 = fg.luminance().toDouble()
    val l2 = background.luminance().toDouble()
    return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
}
