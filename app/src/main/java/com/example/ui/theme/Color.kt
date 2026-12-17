package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Google-style 4-color brand palette
val DuoBlue = Color(0xFF4285F4)
val DuoRed = Color(0xFFEA4335)
val DuoYellow = Color(0xFFFBBC05)
val DuoGreen = Color(0xFF34A853)

val GoogleQuadColors = listOf(DuoBlue, DuoRed, DuoYellow, DuoGreen)

// M3 Light Surfaces
val LightBackground = Color(0xFFF8FAFC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF1F5F9)
val LightSurfaceContainer = Color(0xFFE2E8F0)
val LightSurfaceContainerHigh = Color(0xFFCBD5E1)
val LightOnSurface = Color(0xFF0F172A)
val LightOnSurfaceVariant = Color(0xFF475569)
val LightOutline = Color(0xFF94A3B8)
val LightOutlineVariant = Color(0xFFE2E8F0)

// M3 Dark Surfaces
val DarkBackground = Color(0xFF0B0F17)
val DarkSurface = Color(0xFF111827)
val DarkSurfaceContainerLow = Color(0xFF161F30)
val DarkSurfaceContainer = Color(0xFF1E293B)
val DarkSurfaceContainerHigh = Color(0xFF283548)
val DarkOnSurface = Color(0xFFF8FAFC)
val DarkOnSurfaceVariant = Color(0xFF94A3B8)
val DarkOutline = Color(0xFF475569)
val DarkOutlineVariant = Color(0xFF263244)

@Immutable
data class ProfileGradient(
    val index: Int,
    val label: String,
    val colors: List<Color>,
    val accent: Color,
    val onGradient: Color = Color.White,
) {
    fun linearBrush(): Brush = Brush.linearGradient(
        colors = colors,
        start = Offset.Zero,
        end = Offset(400f, 300f),
    )

    fun horizontalBrush(): Brush = Brush.horizontalGradient(colors = colors)
}

object ProfileGradients {
    val all: List<ProfileGradient> = listOf(
        ProfileGradient(0, "Cobalt Sky", listOf(Color(0xFF4285F4), Color(0xFF00C6FF)), Color(0xFF4285F4)),
        ProfileGradient(1, "Coral Flare", listOf(Color(0xFFEA4335), Color(0xFFFF7A59)), Color(0xFFEA4335)),
        ProfileGradient(2, "Solar Gold", listOf(Color(0xFFFBBC05), Color(0xFFFF8C00)), Color(0xFFE69500), Color(0xFF1A1300)),
        ProfileGradient(3, "Emerald Mint", listOf(Color(0xFF34A853), Color(0xFF00D2A0)), Color(0xFF34A853)),
        ProfileGradient(4, "Ultraviolet", listOf(Color(0xFF7F00FF), Color(0xFFE100FF)), Color(0xFF9D00FF)),
        ProfileGradient(5, "Oceanic", listOf(Color(0xFF0077B6), Color(0xFF00B4D8)), Color(0xFF0096C7)),
        ProfileGradient(6, "Sunset Peach", listOf(Color(0xFFFF512F), Color(0xFFF09819)), Color(0xFFFF6A26)),
        ProfileGradient(7, "Berry Rose", listOf(Color(0xFFD81B60), Color(0xFFFF6F91)), Color(0xFFE91E63)),
        ProfileGradient(8, "Cyber Teal", listOf(Color(0xFF0F9D58), Color(0xFF00E5FF)), Color(0xFF00BFA5)),
        ProfileGradient(9, "Indigo Pulse", listOf(Color(0xFF3F51B5), Color(0xFF7C4DFF)), Color(0xFF536DFE)),
        ProfileGradient(10, "Crimson", listOf(Color(0xFFB71C1C), Color(0xFFFF5252)), Color(0xFFD32F2F)),
        ProfileGradient(11, "Lime Volt", listOf(Color(0xFF64DD17), Color(0xFF00E676)), Color(0xFF2E7D32), Color(0xFF06200E)),
        ProfileGradient(12, "Amber Dusk", listOf(Color(0xFFFF6D00), Color(0xFFFFD600)), Color(0xFFFF8F00), Color(0xFF211300)),
        ProfileGradient(13, "Arctic Ice", listOf(Color(0xFF2979FF), Color(0xFF80D8FF)), Color(0xFF2979FF)),
        ProfileGradient(14, "Magenta", listOf(Color(0xFFC51162), Color(0xFFFF4081)), Color(0xFFE91E63)),
        ProfileGradient(15, "Forest Jade", listOf(Color(0xFF1B5E20), Color(0xFF66BB6A)), Color(0xFF2E7D32)),
        ProfileGradient(16, "Plum Aura", listOf(Color(0xFF4A148C), Color(0xFFAA00FF)), Color(0xFF7B1FA2)),
        ProfileGradient(17, "Glacier", listOf(Color(0xFF37474F), Color(0xFF78909C)), Color(0xFF546E7A)),
        ProfileGradient(18, "Tangerine", listOf(Color(0xFFFF3D00), Color(0xFFFF9100)), Color(0xFFFF5722)),
        ProfileGradient(19, "Google Quad", listOf(DuoBlue, DuoRed, DuoYellow, DuoGreen), DuoBlue),
    )

    fun byIndex(index: Int): ProfileGradient {
        val safe = ((index % all.size) + all.size) % all.size
        return all[safe]
    }
}
