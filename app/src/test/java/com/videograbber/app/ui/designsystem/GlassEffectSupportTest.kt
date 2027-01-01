package com.videograbber.app.ui.designsystem

import com.videograbber.app.domain.model.GlassEffectMode
import org.junit.Assert.assertEquals
import org.junit.Test

class GlassEffectSupportTest {

    @Test
    fun liquidUsesFrostedFallbackOnAndroid12() {
        assertEquals(
            GlassEffectMode.LIQUID,
            resolveGlassEffectMode(GlassEffectMode.LIQUID, 33, lowRam = false),
        )
        assertEquals(
            GlassEffectMode.FROSTED,
            resolveGlassEffectMode(GlassEffectMode.LIQUID, 32, lowRam = false),
        )
        assertEquals(
            GlassEffectMode.FROSTED,
            resolveGlassEffectMode(GlassEffectMode.LIQUID, 31, lowRam = false),
        )
    }

    @Test
    fun frostedFallsBackToPlainBeforeAndroid12() {
        assertEquals(
            GlassEffectMode.FROSTED,
            resolveGlassEffectMode(GlassEffectMode.FROSTED, 31, lowRam = false),
        )
        assertEquals(
            GlassEffectMode.OFF,
            resolveGlassEffectMode(GlassEffectMode.FROSTED, 30, lowRam = false),
        )
    }

    @Test
    fun offAndLowMemoryNeverUseGlass() {
        assertEquals(
            GlassEffectMode.OFF,
            resolveGlassEffectMode(GlassEffectMode.OFF, 34, lowRam = false),
        )
        assertEquals(
            GlassEffectMode.OFF,
            resolveGlassEffectMode(GlassEffectMode.LIQUID, 34, lowRam = true),
        )
        assertEquals(
            GlassEffectMode.OFF,
            resolveGlassEffectMode(GlassEffectMode.FROSTED, 34, lowRam = true),
        )
    }
}
