package com.pouchly.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.pouchly.app.domain.model.AppThemeMode

private val WarmCharcoalColorScheme = darkColorScheme(
    primary = PouchlyAccent,
    onPrimary = PouchlyAccentInk,
    primaryContainer = PouchlyAccentSoft,
    onPrimaryContainer = PouchlyAccent,
    secondary = PouchlySurface2,
    onSecondary = PouchlyText,
    secondaryContainer = PouchlySurface3,
    onSecondaryContainer = PouchlyText,
    tertiary = PouchlyOk,
    onTertiary = PouchlyAccentInk,
    background = PouchlyBg,
    onBackground = PouchlyText,
    surface = PouchlySurface,
    onSurface = PouchlyText,
    surfaceVariant = PouchlySurface2,
    onSurfaceVariant = PouchlyMuted,
    outline = PouchlyBorderStrong,
    outlineVariant = PouchlyBorder,
    error = PouchlyErr,
    onError = PouchlyAccentInk,
    errorContainer = PouchlyErrSoft,
    onErrorContainer = PouchlyErr
)

private val HighContrastDarkScheme = WarmCharcoalColorScheme.copy(
    background = PouchlyHcBg,
    surface = PouchlyHcSurface,
    outline = PouchlyHcBorder
)

val PouchlyShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun PouchlyTheme(
    themeMode: AppThemeMode = AppThemeMode.WARM_CHARCOAL,
    content: @Composable () -> Unit
) {
    val scheme = when (themeMode) {
        AppThemeMode.HIGH_CONTRAST_DARK -> HighContrastDarkScheme
        AppThemeMode.WARM_CHARCOAL, AppThemeMode.SYSTEM -> WarmCharcoalColorScheme
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = PouchlyTypography,
        shapes = PouchlyShapes,
        content = content
    )
}
