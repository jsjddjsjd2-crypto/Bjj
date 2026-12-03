package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val DramaMidnight = Color(0xFF0E1117)
val DramaSurfaceDark = Color(0xFF161B26)
val DramaCardDark = Color(0xFF1E2534)
val DramaGold = Color(0xFFF5C542)
val DramaSky = Color(0xFF38BDF8)
val DramaEmerald = Color(0xFF22C55E)
val DramaRose = Color(0xFFF43F5E)
val DramaViolet = Color(0xFFA855F7)

val DramaLightBg = Color(0xFFF5F7FB)
val DramaLightSurface = Color(0xFFFFFFFF)
val DramaLightCard = Color(0xFFEFF3FA)

fun parseHexColor(hex: String, fallback: Color): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        when (clean.length) {
            6 -> Color(("FF$clean").toLong(16))
            8 -> Color(clean.toLong(16))
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}
