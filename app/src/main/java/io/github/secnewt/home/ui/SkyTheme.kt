package io.github.secnewt.home.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.luminance
import io.github.secnewt.home.apps.SkyTone
import io.github.secnewt.home.ui.theme.LocalBlackIce

/**
 * Tints the home screen with the sky: the two accent colors the outlines, headings and the
 * newt are drawn in. Text colors are left alone, and every sky color keeps 7:1 contrast.
 * [SkyTone.NIGHT] is the usual Newt blue to purple, so it changes nothing, and Black ICE
 * (`ice on`) keeps its own colors whatever the sky.
 */
@Composable
fun SkyTheme(tone: SkyTone, content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    // Black ICE keeps its own colors: the sky doesn't tint it.
    if (tone == SkyTone.NIGHT || LocalBlackIce.current) {
        content()
        return
    }
    val dark = darkScheme()
    MaterialTheme(
        colorScheme = scheme.copy(primary = tone.start(dark), secondary = tone.end(dark)),
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content,
    )
}

/** Whether the home screen is in dark mode right now (its background is dark). */
@Composable
internal fun darkScheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f
