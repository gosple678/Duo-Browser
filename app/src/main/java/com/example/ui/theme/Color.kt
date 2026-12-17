package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import kotlin.math.roundToInt

// Google-style 4-color brand palette (used exclusively for the Duo Browser emblem)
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
data class M3Hct(
    val hue: Float,      // 0f..360f
    val chroma: Float,   // 0f..1f
    val tone: Float,     // 10f..95f (Material 3 tonal scale)
)

object M3ColorEngine {
    fun toArgb(hue: Float, chroma: Float, tone: Float): Int {
        val safeHue = ((hue % 360f) + 360f) % 360f
        val safeChroma = chroma.coerceIn(0f, 1f)
        val safeTone = (tone.coerceIn(10f, 95f)) / 100f
        return ColorUtils.HSLToColor(floatArrayOf(safeHue, safeChroma, safeTone))
    }

    fun fromArgb(argb: Int): M3Hct {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(argb, hsl)
        return M3Hct(
            hue = hsl[0].coerceIn(0f, 360f),
            chroma = hsl[1].coerceIn(0f, 1f),
            tone = (hsl[2] * 100f).coerceIn(10f, 95f),
        )
    }

    fun harmoniousPartnerArgb(startArgb: Int): Int {
        val hct = fromArgb(startArgb)
        val partnerHue = (hct.hue + 42f) % 360f
        val partnerTone = if (hct.tone > 55f) (hct.tone - 18f).coerceAtLeast(25f) else (hct.tone + 18f).coerceAtMost(82f)
        return toArgb(partnerHue, (hct.chroma * 0.95f).coerceIn(0.35f, 0.92f), partnerTone)
    }

    fun contrastForeground(startArgb: Int, endArgb: Int): Color {
        val lumStart = ColorUtils.calculateLuminance(startArgb)
        val lumEnd = ColorUtils.calculateLuminance(endArgb)
        val avgLum = (lumStart + lumEnd) / 2.0
        return if (avgLum > 0.42) Color(0xFF0F172A) else Color.White
    }

    fun tonalAccent(startArgb: Int, endArgb: Int): Color {
        val startLum = ColorUtils.calculateLuminance(startArgb)
        val endLum = ColorUtils.calculateLuminance(endArgb)
        val chosen = if (startLum in 0.08..0.65) startArgb else endArgb
        return Color(chosen)
    }

    fun formatToneLabel(argb: Int): String {
        val hct = fromArgb(argb)
        return "H${hct.hue.roundToInt()} · T${hct.tone.roundToInt()}"
    }
}

@Immutable
data class ProfileGradient(
    val startArgb: Int,
    val endArgb: Int,
    val label: String,
    val colors: List<Color>,
    val accent: Color,
    val onGradient: Color,
) {
    fun linearBrush(): Brush = Brush.linearGradient(
        colors = colors,
        start = Offset.Zero,
        end = Offset(400f, 300f),
    )

    fun horizontalBrush(): Brush = Brush.horizontalGradient(colors = colors)
}

object ProfileGradients {
    const val DEFAULT_START_ARGB: Int = 0xFF3F6EE8.toInt()
    const val DEFAULT_END_ARGB: Int = 0xFF00A8D6.toInt()

    const val ALT_START_ARGB: Int = 0xFF7B4DFF.toInt()
    const val ALT_END_ARGB: Int = 0xFFD946EF.toInt()

    // Legacy fallback list used solely for migrating v1 Room rows
    private val legacyPairs: List<Pair<Int, Int>> = listOf(
        0xFF4285F4.toInt() to 0xFF00C6FF.toInt(),
        0xFFEA4335.toInt() to 0xFFFF7A59.toInt(),
        0xFFFBBC05.toInt() to 0xFFFF8C00.toInt(),
        0xFF34A853.toInt() to 0xFF00D2A0.toInt(),
        0xFF7F00FF.toInt() to 0xFFE100FF.toInt(),
        0xFF0077B6.toInt() to 0xFF00B4D8.toInt(),
        0xFFFF512F.toInt() to 0xFFF09819.toInt(),
        0xFFD81B60.toInt() to 0xFFFF6F91.toInt(),
        0xFF0F9D58.toInt() to 0xFF00E5FF.toInt(),
        0xFF3F51B5.toInt() to 0xFF7C4DFF.toInt(),
        0xFFB71C1C.toInt() to 0xFFFF5252.toInt(),
        0xFF64DD17.toInt() to 0xFF00E676.toInt(),
        0xFFFF6D00.toInt() to 0xFFFFD600.toInt(),
        0xFF2979FF.toInt() to 0xFF80D8FF.toInt(),
        0xFFC51162.toInt() to 0xFFFF4081.toInt(),
        0xFF1B5E20.toInt() to 0xFF66BB6A.toInt(),
        0xFF4A148C.toInt() to 0xFFAA00FF.toInt(),
        0xFF37474F.toInt() to 0xFF78909C.toInt(),
        0xFFFF3D00.toInt() to 0xFFFF9100.toInt(),
        0xFF4285F4.toInt() to 0xFF34A853.toInt(),
    )

    fun legacyPair(index: Int): Pair<Int, Int> {
        val safe = ((index % legacyPairs.size) + legacyPairs.size) % legacyPairs.size
        return legacyPairs[safe]
    }

    fun fromArgb(startArgb: Int, endArgb: Int): ProfileGradient {
        val start = if (startArgb == 0) DEFAULT_START_ARGB else startArgb
        val end = if (endArgb == 0) DEFAULT_END_ARGB else endArgb
        return ProfileGradient(
            startArgb = start,
            endArgb = end,
            label = M3ColorEngine.formatToneLabel(start),
            colors = listOf(Color(start), Color(end)),
            accent = M3ColorEngine.tonalAccent(start, end),
            onGradient = M3ColorEngine.contrastForeground(start, end),
        )
    }

    fun fromColors(start: Color, end: Color): ProfileGradient =
        fromArgb(start.toArgb(), end.toArgb())
}
