package dev.seeker.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LookConfigTest {

    @Test
    fun legacySlideMotionReadsAsGather() {
        assertEquals(PieMotion.GATHER, parseMotion("SLIDE"))
        assertEquals(PieMotion.RIPPLE, parseMotion("RIPPLE"))
        assertEquals(null, parseMotion("NOT_A_MOTION"))
        assertEquals(null, parseMotion(null))
    }

    @Test
    fun everyMotionHasTextAndGlyph() {
        assertEquals(6, PieMotion.entries.size)
        for (motion in PieMotion.entries) {
            assertTrue(motion.label().isNotBlank())
            assertTrue(motion.subtitle().isNotBlank())
            assertTrue(motion.glyph().isNotBlank())
        }
    }

    @Test
    fun everySoundHasTextAndGlyph() {
        assertEquals(6, SoundStyle.entries.size)
        for (style in SoundStyle.entries) {
            assertTrue(style.label().isNotBlank())
            assertTrue(style.subtitle().isNotBlank())
            assertTrue(style.glyph().isNotBlank())
        }
    }

    @Test
    fun applyThemeTakesPresetGeometryAndKeepsPieWideSettings() {
        val base = LookConfig(
            radiusDp = 200,
            centre = HubContent.BATTERY,
            frostPercent = 70,
            sound = true,
        )
        val glass = base.applyTheme(PieTheme.GLASS)
        assertEquals(PieTheme.GLASS, glass.theme)
        assertEquals(200, glass.radiusDp)
        assertEquals(HubContent.BATTERY, glass.centre)
        assertEquals(70, glass.frostPercent)
        assertEquals(true, glass.sound)
        assertEquals(PieTheme.GLASS.preset().holePercent, glass.holePercent)
        assertEquals(PieTheme.GLASS.preset().cornerDp, glass.cornerDp)
    }

    @Test
    fun resetReturnsCurrentThemeToItsPreset() {
        val tweaked = LookConfig(theme = PieTheme.DOT).copy(holePercent = 12, cornerDp = 3)
        val reset = tweaked.resetTheme()
        assertEquals(PieTheme.DOT, reset.theme)
        assertEquals(PieTheme.DOT.preset().holePercent, reset.holePercent)
        assertEquals(PieTheme.DOT.preset().cornerDp, reset.cornerDp)
    }
}
