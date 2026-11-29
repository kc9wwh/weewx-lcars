package me.roskos.lcarsweather.ui

import androidx.compose.ui.graphics.Color
import me.roskos.lcarsweather.data.AlertLevel

data class LcarsRoleColors(
    val rail: Color,
    val railText: Color,
    val accent: Color,
    val bPeach: Color,
    val bCoral: Color,
    val bLav: Color,
    val bMist: Color,
    val bDark: Color,
    val bDarkText: Color,
    val bSlate: Color,
    val bSky: Color,
    val gaugeFill: Color,
    val wire: Color,
    val alertBg: Color
)

object LcarsPalette {
    val bg = Color(0xFF000000)
    val frame = Color(0xFF313749)
    val slate = Color(0xFF54596E)
    val lavender = Color(0xFF6F748C)
    val mist = Color(0xFF98A0B8)
    val charcoal = Color(0xFF1F2229)
    val panel = Color(0xFF16181D)
    val navy = Color(0xFF243B55)
    val steelDeep = Color(0xFF2B4E66)
    val steel = Color(0xFF3E6F92)
    val sky = Color(0xFF78C0E8)
    val peach = Color(0xFFF29D7D)
    val coral = Color(0xFFEF7257)
    val red = Color(0xFFD75331)
    val rust = Color(0xFF915E4B)
    val ember = Color(0xFF3D2C2E)
    val text = Color(0xFFD6D9E4)
    val dim = Color(0xFF8A90A6)

    private val nominalRoles = LcarsRoleColors(
        rail = slate,
        railText = text,
        accent = peach,
        bPeach = peach,
        bCoral = coral,
        bLav = lavender,
        bMist = mist,
        bDark = steelDeep,
        bDarkText = text,
        bSlate = slate,
        bSky = sky,
        gaugeFill = steel,
        wire = frame,
        alertBg = peach
    )

    private val redRoles = LcarsRoleColors(
        rail = red,
        railText = Color(0xFF000000),
        accent = coral,
        bPeach = coral,
        bCoral = red,
        bLav = Color(0xFFF6C2AE),
        bMist = peach,
        bDark = ember,
        bDarkText = Color(0xFFF6C2AE),
        bSlate = ember,
        bSky = peach,
        gaugeFill = red,
        wire = ember,
        alertBg = red
    )

    fun forAlert(level: AlertLevel): LcarsRoleColors = when (level) {
        AlertLevel.RED -> redRoles
        AlertLevel.AMBER, AlertLevel.NOMINAL -> nominalRoles
    }
}
