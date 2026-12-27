package ai.opencode.feature.settings.onboarding

import ai.opencode.core.testing.TestIsolationRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The Resonance field's Canvas fallback (API 31-32): ground pool and mark colours. */
class ResonanceCanvasFallbackTests {
    @get:Rule val isolation = TestIsolationRule()

    @Test
    fun thePoolIsBrighterInDarkAndGrowsWithTheConnectedWeight() {
        val dark = resonanceGroundPool(dark = 1f, wc = 0f, visible = 1f)
        val light = resonanceGroundPool(dark = 0f, wc = 0f, visible = 1f)
        val connected = resonanceGroundPool(dark = 1f, wc = 1f, visible = 1f)
        assertEquals(0.040f, dark[0], 0.0001f)
        assertEquals(0.03f, light[0], 0.0001f)
        assertEquals(0.060f, connected[0], 0.0001f)
        assertTrue(resonanceGroundPool(dark = 1f, wc = 0f, visible = 0f).all { it == 0f })
    }

    @Test
    fun theBlockCoolsToLitWhenConnectedAndEmbersWhenInError() {
        val lit = resonanceMarkBlockColor(
            dark = 1f, wc = 1f, wp = 0f, we = 0f, phase = 0f, breath = 0f,
            emberR = 0.87f, emberG = 0.35f, emberB = 0.23f,
        )
        assertEquals(floatArrayOf(1f, 1f, 1f).contentToString(), lit.contentToString())

        val ember = resonanceMarkBlockColor(
            dark = 1f, wc = 0f, wp = 0f, we = 1f, phase = 0f, breath = 0f,
            emberR = 0.87f, emberG = 0.35f, emberB = 0.23f,
        )
        assertEquals(0.87f * 0.94f, ember[0], 0.001f)
        assertEquals(0.35f * 0.94f, ember[1], 0.001f)
    }

    @Test
    fun theFrameWarmsTowardItsLitColourWhileConnected() {
        val rest = resonanceMarkFrameColor(dark = 1f, wc = 0f, top = true)
        val lit = resonanceMarkFrameColor(dark = 1f, wc = 1f, top = true)
        assertEquals(0.972f, rest[0], 0.0001f)
        assertTrue(lit[0] < rest[0])
        assertEquals(0.972f + (0.70f - 0.972f) * 0.6f, lit[0], 0.0001f)
    }
}
