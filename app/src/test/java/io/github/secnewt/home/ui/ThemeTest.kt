package io.github.secnewt.home.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import io.github.secnewt.home.ui.theme.IceTerminal
import io.github.secnewt.ui.NewtIce
import io.github.secnewt.ui.NewtIceColors
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Black ICE's colors against the house rule: 7:1 for anything read, 3:1 for outlines. The
 * colors are the Newt library's; this checks them where Newt Home uses them.
 */
class ThemeTest {

    private val grounds = listOf(
        "background" to NewtIce.background,
        "card" to NewtIce.surfaceContainerLow,
        "sheet" to NewtIce.surfaceContainer,
        "lifted card" to NewtIce.surfaceContainerHigh,
    )

    @Test
    fun `every Black ICE text color keeps 7 to 1 on the background, cards and sheets`() {
        val texts = listOf(
            "text" to NewtIce.onSurface,
            "muted text" to NewtIce.onSurfaceVariant,
            "cyan" to NewtIce.primary,
            "purple" to NewtIce.secondary,
            "blue" to NewtIce.tertiary,
            "red" to NewtIce.error,
            "green prompt" to IceTerminal.prompt,
            "amber" to IceTerminal.warn,
        )
        for ((name, color) in texts) {
            for ((where, ground) in grounds) {
                val ratio = contrast(color, ground)
                assertTrue("$name on $where: ${"%.2f".format(ratio)}:1", ratio >= 7f)
            }
        }
    }

    @Test
    fun `dark text on a filled Black ICE button keeps 7 to 1`() {
        for ((name, fill, on) in listOf(
            Triple("cyan", NewtIce.primary, NewtIce.onPrimary),
            Triple("purple", NewtIce.secondary, NewtIce.onSecondary),
            Triple("blue", NewtIce.tertiary, NewtIce.onTertiary),
            Triple("red", NewtIce.error, NewtIce.onError),
        )) {
            val ratio = contrast(on, fill)
            assertTrue("on $name: ${"%.2f".format(ratio)}:1", ratio >= 7f)
        }
    }

    @Test
    fun `Black ICE outlines keep 3 to 1 so cards read as cards`() {
        val edges = NewtIceColors.calm + NewtIceColors.lit + NewtIce.outline + NewtIce.outlineVariant
        for (edge in edges) {
            for ((where, ground) in grounds.take(2)) {
                val ratio = contrast(edge, ground)
                assertTrue("outline ${edge.value.toString(16).take(8)} on $where: ${"%.2f".format(ratio)}:1", ratio >= 3f)
            }
        }
    }

    @Test
    fun `the cyan glow behind the clock keeps the clock and date at 7 to 1`() {
        val glow = NewtIce.primary.copy(alpha = ICE_GLOW_ALPHA).compositeOver(NewtIce.background)
        for (text in listOf(NewtIce.onBackground, NewtIce.onSurfaceVariant, NewtIce.tertiary)) {
            val ratio = contrast(text, glow)
            assertTrue("${"%.2f".format(ratio)}:1", ratio >= 7f)
        }
    }

    private fun contrast(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }
}
