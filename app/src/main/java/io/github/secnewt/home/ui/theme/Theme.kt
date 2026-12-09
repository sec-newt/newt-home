package io.github.secnewt.home.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.secnewt.ui.NewtTheme

/**
 * Colors Material has no slot for: the green `~$` prompt (also "good", like a full battery)
 * and amber for "getting low". Both stay at 7:1 against the background.
 */
@Immutable
data class TerminalColors(val prompt: Color, val warn: Color)

private val NightTerminal = TerminalColors(prompt = Color(0xFF9ECE6A), warn = Color(0xFFE0AF68))
private val DayTerminal = TerminalColors(prompt = Color(0xFF2D5A0A), warn = Color(0xFF6E4500))
internal val IceTerminal = TerminalColors(prompt = Color(0xFF39FF5A), warn = Color(0xFFFFB340))

val LocalTerminalColors = staticCompositionLocalOf { NightTerminal }

/**
 * Black ICE: the desktop's neon theme on the phone (`ice on`). Dark mode only. Cyan leads,
 * purple and electric blue follow, and acid green is the prompt. Every text color keeps 7:1
 * on the background and on cards (ThemeTest checks each one), which is why the purple, blue
 * and red are a little brighter than the desktop's: there they only sit on the background.
 */
val BlackIce = darkColorScheme(
    primary = Color(0xFF00F0FF),
    onPrimary = Color(0xFF03121A),
    primaryContainer = Color(0xFF0B3A4A),
    onPrimaryContainer = Color(0xFFD6FBFF),
    secondary = Color(0xFFCB9BFF),
    onSecondary = Color(0xFF14091F),
    secondaryContainer = Color(0xFF2F2452),
    onSecondaryContainer = Color(0xFFEFE4FF),
    tertiary = Color(0xFF74ADFF),
    onTertiary = Color(0xFF041520),
    background = Color(0xFF05070C),
    onBackground = Color(0xFFE6F7FF),
    surface = Color(0xFF05070C),
    onSurface = Color(0xFFE6F7FF),
    surfaceVariant = Color(0xFF131B2B),
    onSurfaceVariant = Color(0xFFA9BBD3),
    surfaceContainerLowest = Color(0xFF05070C),
    surfaceContainerLow = Color(0xFF0C111C),
    surfaceContainer = Color(0xFF0F1522),
    surfaceContainerHigh = Color(0xFF131B2B),
    surfaceContainerHighest = Color(0xFF182236),
    outline = Color(0xFF5F7391),
    outlineVariant = Color(0xFF4566A8),
    error = Color(0xFFFF8494),
    onError = Color(0xFF1F0610),
)

/**
 * Black ICE's two outlines. [calm] is the steel-to-teal on everything; [lit] is the desktop's
 * neon border, kept for the one thing a screen is about and for what's being pressed.
 * Outlines aren't text, so they're held to 3:1, not 7:1.
 */
object IceOutline {
    val calm = listOf(Color(0xFF4A6FB5), Color(0xFF1F8F9E))
    val lit = listOf(Color(0xFF39FF5A), Color(0xFF00F0FF), Color(0xFF5B9DFF), Color(0xFFA855FF), Color(0xFFFF2BD6))
}

/** Whether Black ICE is showing (switched on, and the phone is in dark mode). */
val LocalBlackIce = staticCompositionLocalOf { false }

/**
 * The shared Newt look (from the Newt library), plus Newt Home's terminal colors.
 * [blackIce] swaps the dark colors for Black ICE; light mode stays as it is.
 */
@Composable
fun HomeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    blackIce: Boolean = false,
    content: @Composable () -> Unit,
) {
    val ice = blackIce && darkTheme
    val terminal = when {
        ice -> IceTerminal
        darkTheme -> NightTerminal
        else -> DayTerminal
    }
    CompositionLocalProvider(LocalTerminalColors provides terminal, LocalBlackIce provides ice) {
        NewtTheme(darkTheme = darkTheme) {
            if (ice) {
                MaterialTheme(
                    colorScheme = BlackIce,
                    typography = MaterialTheme.typography,
                    shapes = MaterialTheme.shapes,
                    content = content,
                )
            } else {
                content()
            }
        }
    }
}
