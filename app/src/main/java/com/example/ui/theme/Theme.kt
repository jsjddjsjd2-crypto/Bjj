package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun DramaPixTheme(
    darkTheme: Boolean = true,
    primaryHex: String = "#F5C542",
    accentHex: String = "#38BDF8",
    content: @Composable () -> Unit,
) {
    val primaryColor = parseHexColor(primaryHex, DramaGold)
    val accentColor = parseHexColor(accentHex, DramaSky)

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = primaryColor,
            onPrimary = Color(0xFF101319),
            primaryContainer = primaryColor.copy(alpha = 0.18f),
            onPrimaryContainer = primaryColor,
            secondary = accentColor,
            onSecondary = Color(0xFF0A1018),
            secondaryContainer = accentColor.copy(alpha = 0.18f),
            onSecondaryContainer = accentColor,
            tertiary = DramaEmerald,
            background = DramaMidnight,
            onBackground = Color(0xFFF3F6FC),
            surface = DramaSurfaceDark,
            onSurface = Color(0xFFF3F6FC),
            surfaceVariant = DramaCardDark,
            onSurfaceVariant = Color(0xFF9BA6BC),
            outline = Color(0xFF2B3548),
            error = DramaRose,
        )
    } else {
        lightColorScheme(
            primary = primaryColor,
            onPrimary = Color(0xFF101319),
            primaryContainer = primaryColor.copy(alpha = 0.22f),
            onPrimaryContainer = Color(0xFF2C2100),
            secondary = accentColor,
            onSecondary = Color.White,
            secondaryContainer = accentColor.copy(alpha = 0.15f),
            onSecondaryContainer = Color(0xFF063954),
            tertiary = DramaEmerald,
            background = DramaLightBg,
            onBackground = Color(0xFF111827),
            surface = DramaLightSurface,
            onSurface = Color(0xFF111827),
            surfaceVariant = DramaLightCard,
            onSurfaceVariant = Color(0xFF4B5563),
            outline = Color(0xFFD6DFED),
            error = DramaRose,
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DramaPixTypography,
        content = content,
    )
}
