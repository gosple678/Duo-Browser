package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import kotlin.math.roundToInt

// Brand palette (used exclusively for the Duo Browser emblem)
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
    val hue: Float,
    val chroma: Float,
    val tone: Float,
)

@Immutable
data class M3GradientPair(
    val label: String,
    val startArgb: Int,
    val endArgb: Int,
)

object M3CleanPalette {
    val curatedSwatches: List<Int> = listOf(
        0xFF3B6FD8.toInt(), // Cobalt
        0xFF4E8BD6.toInt(), // Sky
        0xFF2F8F9D.toInt(), // Teal
        0xFF3E9C82.toInt(), // Mint
        0xFF538D6B.toInt(), // Sage
        0xFF6B7FD7.toInt(), // Periwinkle
        0xFF685BC7.toInt(), // Indigo
        0xFF8C6BB1.toInt(), // Lavender
        0xFFB565A7.toInt(), // Plum
        0xFFC96886.toInt(), // Rose
        0xFFD4766A.toInt(), // Coral
        0xFFD69553.toInt(), // Amber
        0xFF5E738B.toInt(), // Slate
        0xFF455468.toInt(), // Graphite
    )

    val curatedPairs: List<M3GradientPair> = listOf(
        M3GradientPair("Ocean", 0xFF3B6FD8.toInt(), 0xFF3B9BB8.toInt()),
        M3GradientPair("Dusk", 0xFF5E5CE6.toInt(), 0xFF8C6BB1.toInt()),
        M3GradientPair("Sage", 0xFF3E9C82.toInt(), 0xFF538D6B.toInt()),
        M3GradientPair("Coral", 0xFFC96886.toInt(), 0xFFD69553.toInt()),
        M3GradientPair("Cobalt", 0xFF4E8BD6.toInt(), 0xFF6B7FD7.toInt()),
        M3GradientPair("Berry", 0xFF8C6BB1.toInt(), 0xFFC96886.toInt()),
        M3GradientPair("Lagoon", 0xFF2F8F9D.toInt(), 0xFF4E8BD6.toInt()),
        M3GradientPair("Slate", 0xFF455468.toInt(), 0xFF647992.toInt()),
    )
}

object M3ColorEngine {
    fun toArgb(hue: Float, chroma: Float, tone: Float): Int {
        val safeHue = ((hue % 360f) + 360f) % 360f
        val safeChroma = chroma.coerceIn(0f, 0.85f)
        val safeTone = (tone.coerceIn(18f, 88f)) / 100f
        return ColorUtils.HSLToColor(floatArrayOf(safeHue, safeChroma, safeTone))
    }

    fun fromArgb(argb: Int): M3Hct {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(argb, hsl)
        return M3Hct(
            hue = hsl[0].coerceIn(0f, 360f),
            chroma = hsl[1].coerceIn(0f, 1f),
            tone = (hsl[2] * 100f).coerceIn(18f, 88f),
        )
    }

    fun withTone(argb: Int, tone: Float): Int {
        val hct = fromArgb(argb)
        return toArgb(hct.hue, hct.chroma.coerceIn(0.18f, 0.72f), tone)
    }

    fun harmoniousPartnerArgb(startArgb: Int): Int {
        val hct = fromArgb(startArgb)
        val partnerHue = (hct.hue + 34f) % 360f
        val partnerTone = if (hct.tone > 54f) (hct.tone - 14f).coerceAtLeast(30f) else (hct.tone + 14f).coerceAtMost(78f)
        return toArgb(partnerHue, hct.chroma.coerceIn(0.28f, 0.68f), partnerTone)
    }

    fun contrastForeground(startArgb: Int, endArgb: Int): Color {
        val lumStart = ColorUtils.calculateLuminance(startArgb)
        val lumEnd = ColorUtils.calculateLuminance(endArgb)
        val avgLum = (lumStart + lumEnd) / 2.0
        return if (avgLum > 0.44) Color(0xFF0F172A) else Color.White
    }

    fun tonalAccent(startArgb: Int, endArgb: Int): Color {
        val startLum = ColorUtils.calculateLuminance(startArgb)
        val chosen = if (startLum in 0.08..0.62) startArgb else endArgb
        return Color(chosen)
    }

    fun formatToneLabel(argb: Int): String {
        val hct = fromArgb(argb)
        return "T${hct.tone.roundToInt()}"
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
    const val DEFAULT_START_ARGB: Int = 0xFF3B6FD8.toInt()
    const val DEFAULT_END_ARGB: Int = 0xFF3B9BB8.toInt()

    const val ALT_START_ARGB: Int = 0xFF5E5CE6.toInt()
    const val ALT_END_ARGB: Int = 0xFF8C6BB1.toInt()

    fun legacyPair(index: Int): Pair<Int, Int> {
        val list = M3CleanPalette.curatedPairs
        val safe = ((index % list.size) + list.size) % list.size
        return list[safe].startArgb to list[safe].endArgb
    }

    fun fromArgb(startArgb: Int, endArgb: Int): ProfileGradient {
        val start = if (startArgb == 0) DEFAULT_START_ARGB else startArgb
        val end = if (endArgb == 0) DEFAULT_END_ARGB else endArgb
        val matchedPair = M3CleanPalette.curatedPairs.firstOrNull {
            (it.startArgb == start && it.endArgb == end) || (it.startArgb == end && it.endArgb == start)
        }
        return ProfileGradient(
            startArgb = start,
            endArgb = end,
            label = matchedPair?.label ?: M3ColorEngine.formatToneLabel(start),
            colors = listOf(Color(start), Color(end)),
            accent = M3ColorEngine.tonalAccent(start, end),
            onGradient = M3ColorEngine.contrastForeground(start, end),
        )
    }

    fun fromColors(start: Color, end: Color): ProfileGradient =
        fromArgb(start.toArgb(), end.toArgb())
}
