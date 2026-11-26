package com.wastatusvault.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Style C — "WhatsApp Fresh".
 * The app deliberately looks like a natural companion to WhatsApp itself:
 * the same dark surfaces and greens, clean and familiar. No gradients,
 * no glow effects, no extra brand colours.
 */
val VaultBackground = Color(0xFF0B141A)
val VaultSurface = Color(0xFF111B21)
val VaultSurfaceVariant = Color(0xFF1F2C34)
val VaultBorder = Color(0xFF2A3942)
val VaultTextPrimary = Color(0xFFE9EDEF)
val VaultTextMuted = Color(0xFF8696A0)
val VaultGreen = Color(0xFF00A884)
val VaultGreenBright = Color(0xFF25D366)
val VaultSavedRing = Color(0xFF3B4A54)
val VaultError = Color(0xFFEA6962)

private val VaultColorScheme = darkColorScheme(
    primary = VaultGreen,
    onPrimary = Color.White,
    secondary = VaultGreenBright,
    onSecondary = Color(0xFF0B141A),
    background = VaultBackground,
    onBackground = VaultTextPrimary,
    surface = VaultSurface,
    onSurface = VaultTextPrimary,
    surfaceVariant = VaultSurfaceVariant,
    onSurfaceVariant = VaultTextMuted,
    outline = VaultBorder,
    outlineVariant = VaultBorder,
    error = VaultError
)

private val VaultTypography = Typography(
    headlineSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun WAStatusVaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VaultColorScheme,
        typography = VaultTypography,
        content = content
    )
}
