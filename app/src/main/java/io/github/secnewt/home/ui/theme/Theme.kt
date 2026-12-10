package io.github.secnewt.home.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.secnewt.ui.NewtIceColors
import io.github.secnewt.ui.NewtPalette
import io.github.secnewt.ui.NewtTheme

/**
 * Colors Material has no slot for: the green `~$` prompt (also "good", like a full battery)
 * and amber for "getting low". Both stay at 7:1 against the background.
 */
@Immutable
data class TerminalColors(val prompt: Color, val warn: Color)

private val NightTerminal = TerminalColors(prompt = Color(0xFF9ECE6A), warn = Color(0xFFE0AF68))
private val DayTerminal = TerminalColors(prompt = Color(0xFF2D5A0A), warn = Color(0xFF6E4500))
internal val IceTerminal = TerminalColors(prompt = NewtIceColors.green, warn = NewtIceColors.amber)

val LocalTerminalColors = staticCompositionLocalOf { NightTerminal }

/**
 * The shared Newt look (from the Newt library), plus Newt Home's terminal colors.
 * [blackIce] picks the library's Black ICE colors for dark mode; light mode stays as it is.
 * Whether it's showing: the library's `blackIce()`.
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
    CompositionLocalProvider(LocalTerminalColors provides terminal) {
        // Newt Home is where the colors are chosen, so it names the palette itself rather
        // than reading its own shared setting back.
        NewtTheme(
            darkTheme = darkTheme,
            palette = if (blackIce) NewtPalette.BLACK_ICE else NewtPalette.TOKYO,
            content = content,
        )
    }
}
