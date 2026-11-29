package com.sethy.easypay.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

private val WalletColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    primaryContainer = PrimarySoft,
    onPrimaryContainer = PrimaryActive,
    secondary = SurfaceCard,
    onSecondary = Ink,
    secondaryContainer = SurfaceSoft,
    onSecondaryContainer = Ink,
    tertiary = AccentTeal,
    onTertiary = OnPrimary,
    background = Canvas,
    onBackground = Ink,
    surface = SurfaceCard,
    surfaceContainer = SurfaceCard,
    surfaceContainerHigh = SurfaceSoft,
    onSurface = Ink,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = Body,
    surfaceTint = androidx.compose.ui.graphics.Color.Transparent,
    inverseSurface = SurfaceDark,
    inverseOnSurface = OnDark,
    error = Error,
    onError = OnPrimary,
    errorContainer = Error.copy(alpha = 0.16f),
    onErrorContainer = Error,
    outline = ControlOutline,
    outlineVariant = HairlineSoft,
    scrim = SurfaceDark.copy(alpha = 0.5f)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(EasyPayRadius.xs),
    small = RoundedCornerShape(EasyPayRadius.sm),
    medium = RoundedCornerShape(EasyPayRadius.md),
    large = RoundedCornerShape(EasyPayRadius.lg),
    extraLarge = RoundedCornerShape(EasyPayRadius.xl)
)

val LocalSpacing = staticCompositionLocalOf { EasyPaySpacing }
val LocalRadius = staticCompositionLocalOf { EasyPayRadius }
val LocalDimens = staticCompositionLocalOf { EasyPayDimens }

@Composable
fun EasyPayTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalSpacing provides EasyPaySpacing,
        LocalRadius provides EasyPayRadius,
        LocalDimens provides EasyPayDimens
    ) {
        MaterialTheme(
            colorScheme = WalletColorScheme,
            typography = Material3Typography,
            shapes = AppShapes,
            content = content
        )
    }
}