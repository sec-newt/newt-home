package io.github.secnewt.home.ui

import io.github.secnewt.home.apps.SkyTone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneTest {
    @Test
    fun `every Black ICE sky has the city, and the usual skies keep their mountains`() {
        SkyTone.entries.forEach { tone ->
            assertNotNull("$tone", SceneLook.of(tone, ice = true).city)
            assertNull("$tone", SceneLook.of(tone).city)
        }
    }

    @Test
    fun `Black ICE keeps each sky's weather`() {
        SkyTone.entries.forEach { tone ->
            val usual = SceneLook.of(tone)
            val ice = SceneLook.of(tone, ice = true)
            assertEquals("$tone rain", usual.rain, ice.rain)
            assertEquals("$tone snow", usual.snow, ice.snow)
            assertEquals("$tone bolt", usual.bolt, ice.bolt)
            assertEquals("$tone fog", usual.fog, ice.fog)
            assertEquals("$tone sun", usual.sun != null, ice.sun != null)
        }
    }

    @Test
    fun `the Black ICE ground is the theme's own black, so cards sit on it unseen`() {
        SkyTone.entries.forEach { tone ->
            assertEquals("$tone", io.github.secnewt.home.ui.theme.BlackIce.background, SceneLook.of(tone, ice = true).front)
        }
    }

    @Test
    fun `more windows are lit at night than by day`() {
        val night = SceneLook.of(SkyTone.NIGHT, ice = true).city!!.lit
        val day = SceneLook.of(SkyTone.DAY, ice = true).city!!.lit
        assertTrue(night > day)
    }
}
