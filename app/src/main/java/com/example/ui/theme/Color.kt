package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Deep obsidian / midnight meteorological surfaces
val MidnightBg = Color(0xFF060D1A)
val NavySurface = Color(0xFF0B1528)
val NavySurfaceElevated = Color(0xFF101E36)
val NavyCardGlass = Color(0xCC0D1B31)
val NavyCardStrong = Color(0xE611223E)
val NavyHairline = Color(0x2E38BDF8)
val NavyHairlineSubtle = Color(0x1C94A3B8)

// Accents
val CyanPrimary = Color(0xFF38BDF8)
val CyanBright = Color(0xFF7DD3FC)
val ElectricBlue = Color(0xFF0EA5E9)
val DeepAzure = Color(0xFF0284C7)
val IndigoAccent = Color(0xFF6366F1)

// Semantic status tokens
val EmeraldLive = Color(0xFF10B981)
val AmberWarn = Color(0xFFF59E0B)
val CoralOutlier = Color(0xFFFB7185)
val SlateMuted = Color(0xFF94A3B8)
val SlateDim = Color(0xFF64748B)
val ArcticWhite = Color(0xFFF1F5F9)
val IceText = Color(0xFFCBD5E1)

// Distinct colors for up to 9 NWP model traces on charts
val ModelPalette = listOf(
    Color(0xFF38BDF8), // ECMWF IFS
    Color(0xFFA78BFA), // ECMWF AIFS
    Color(0xFF34D399), // GFS
    Color(0xFFFBBF24), // ICON
    Color(0xFFFB7185), // GEM
    Color(0xFF60A5FA), // UKMO
    Color(0xFF2DD4BF), // JMA
    Color(0xFFF97316), // ARPEGE
    Color(0xFFE879F9)  // CMA GRAPES
)
