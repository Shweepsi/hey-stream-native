package io.github.shweepsi.heystream.ui.theme

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import io.github.shweepsi.heystream.ui.components.PressVeil
import io.github.shweepsi.heystream.ui.components.rememberAnimationsEnabled

val LocalHsColors = staticCompositionLocalOf { DarkColors }
val LocalHsType = staticCompositionLocalOf { TvType }
val LocalHsDimens = staticCompositionLocalOf { TvDimens }
val LocalHsShapes = staticCompositionLocalOf { GlassShapes }

/** Jetons du design (docs/DESIGN.md), lus dans les composables. */
object Hs {
    val colors: HsColors
        @Composable @ReadOnlyComposable
        get() = LocalHsColors.current

    val type: HsType
        @Composable @ReadOnlyComposable
        get() = LocalHsType.current

    val dimens: HsDimens
        @Composable @ReadOnlyComposable
        get() = LocalHsDimens.current

    val shapes: HsShapes
        @Composable @ReadOnlyComposable
        get() = LocalHsShapes.current

    /** Télécommande d'abord : TV (Android TV, Google TV). */
    val isTv: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalHsDimens.current.isTv
}

/** Vrai sur un téléviseur (Android TV, Google TV, Fire TV). */
fun Context.isTelevision(): Boolean {
    val uiMode = getSystemService(UiModeManager::class.java)?.currentModeType
    return uiMode == Configuration.UI_MODE_TYPE_TELEVISION ||
        packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
}

/**
 * Vrai sur un téléphone : pas un téléviseur et plus petit côté sous 600 dp
 * (une tablette en a plus). Lu une fois, hors composition ; le thème fait le
 * même calcul à partir de `LocalConfiguration`.
 */
fun Context.isPhone(): Boolean =
    !isTelevision() && resources.configuration.smallestScreenWidthDp < 600

/**
 * Thème de l'app : toujours sombre (décidé le 2026-10-29 : on regarde des
 * vidéos, souvent le soir ; un seul rendu à soigner). Les
 * tailles suivent l'appareil (TV : écran de 960 × 540 dp ; tablette :
 * valeurs tactiles ; téléphone : plus dense).
 */
@Composable
fun HeyStreamTheme(
    isTv: Boolean = LocalContext.current.let { context -> remember(context) { context.isTelevision() } },
    content: @Composable () -> Unit,
) {
    val colors = DarkColors
    val animations = rememberAnimationsEnabled()
    // Téléphone : plus petit côté sous 600 dp (une tablette en a plus).
    val phone = !isTv && LocalConfiguration.current.smallestScreenWidthDp < 600
    val type = when {
        isTv -> TvType
        phone -> PhoneType
        else -> TouchType
    }
    val dimens = when {
        isTv -> TvDimens
        phone -> PhoneDimens
        else -> TouchDimens
    }
    val scheme = darkColorScheme(
        primary = colors.text,
        onPrimary = colors.background,
        background = colors.background,
        onBackground = colors.text,
        surface = colors.glassFillFallback,
        onSurface = colors.text,
        surfaceVariant = colors.surface2,
        onSurfaceVariant = colors.textSecondary,
        surfaceContainerHigh = colors.glassFillFallback,
        outline = colors.separator,
    )
    MaterialTheme(colorScheme = scheme, typography = type.toMaterial()) {
        CompositionLocalProvider(
            LocalHsColors provides colors,
            LocalHsType provides type,
            LocalHsDimens provides dimens,
            LocalHsShapes provides GlassShapes,
            LocalContentColor provides colors.text,
            LocalTextStyle provides type.body,
            // Appui au doigt : voile clair, à la place de l'ondulation de Material.
            LocalIndication provides PressVeil(colors.text.copy(alpha = 0.08f), animations),
            LocalTextSelectionColors provides TextSelectionColors(
                handleColor = colors.primary,
                backgroundColor = colors.primary.copy(alpha = 0.35f),
            ),
            content = content,
        )
    }
}
