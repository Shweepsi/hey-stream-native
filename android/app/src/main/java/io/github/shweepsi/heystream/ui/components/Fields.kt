package io.github.shweepsi.heystream.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import io.github.shweepsi.heystream.ui.theme.HsColors

/**
 * Aspect commun des champs de texte : fond `surface2` découpé dans [shape],
 * filet de 2 dp `primary` quand le champ a le focus ([focused]), sinon filet
 * de 1 dp `glassBorder`.
 */
fun Modifier.field(focused: Boolean, shape: Shape, colors: HsColors): Modifier = this
    .background(colors.surface2, shape)
    .border(if (focused) 2.dp else 1.dp, if (focused) colors.primary else colors.glassBorder, shape)
