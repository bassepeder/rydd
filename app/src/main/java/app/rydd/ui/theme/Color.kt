package app.rydd.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class RyddColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val sunken: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val separator: Color,
    val pressed: Color,
    val scrim: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val checkbox: Color,
    val today: Color,
    val evening: Color,
    val upcoming: Color,
    val anytime: Color,
    val someday: Color,
    val logbook: Color,
    val trash: Color,
    val deadline: Color,
    val tag: Color,
)

val LightColors = RyddColors(
    isDark = false,
    canvas = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    sunken = Color(0xFFF4F4F6),
    ink = Color(0xFF1C1D21),
    inkSecondary = Color(0xFF6D6F78),
    inkTertiary = Color(0xFFA4A6AD),
    separator = Color(0xFFE9E9ED),
    pressed = Color(0x0F1C1D21),
    scrim = Color(0x33101114),
    accent = Color(0xFF2F6BDE),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0xFFE6EEFC),
    checkbox = Color(0xFFB9BBC2),
    today = Color(0xFFF1A12E),
    evening = Color(0xFF6070C9),
    upcoming = Color(0xFFE5534B),
    anytime = Color(0xFF2A9D96),
    someday = Color(0xFFB79A62),
    logbook = Color(0xFF3E9F65),
    trash = Color(0xFF8D9099),
    deadline = Color(0xFFE0413F),
    tag = Color(0xFF8D9099),
)

val DarkColors = RyddColors(
    isDark = true,
    canvas = Color(0xFF16171A),
    surface = Color(0xFF212226),
    sunken = Color(0xFF0E0F11),
    ink = Color(0xFFECECEF),
    inkSecondary = Color(0xFF9B9DA6),
    inkTertiary = Color(0xFF686A73),
    separator = Color(0xFF2A2B30),
    pressed = Color(0x14FFFFFF),
    scrim = Color(0x66000000),
    accent = Color(0xFF5B8CF0),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0xFF1E2A44),
    checkbox = Color(0xFF55575F),
    today = Color(0xFFF4B04A),
    evening = Color(0xFF8592E0),
    upcoming = Color(0xFFF06A62),
    anytime = Color(0xFF3DB8B0),
    someday = Color(0xFFCDB07A),
    logbook = Color(0xFF56B87C),
    trash = Color(0xFF8D9099),
    deadline = Color(0xFFF2605D),
    tag = Color(0xFF9B9DA6),
)

// Cards a bit lighter than the black so they don't disappear.
val BlackColors = DarkColors.copy(
    canvas = Color(0xFF000000),
    surface = Color(0xFF151517),
    sunken = Color(0xFF000000),
    separator = Color(0xFF222326),
    pressed = Color(0x1AFFFFFF),
)
