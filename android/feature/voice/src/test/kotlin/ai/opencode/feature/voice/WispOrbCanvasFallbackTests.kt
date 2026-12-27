package ai.opencode.feature.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Wisp's Canvas fallback (API 31-32): plate, feather and bottom fade over the same cells. */
class WispOrbCanvasFallbackTests {
    @Test
    fun thePlateIsPlainAtRestAndTheMutedPlateWhenMuted() {
        val plain = wispPlateColor(confirm = 0f, muted = 0f)
        assertEquals(15 / 255f, plain[0], 0.0001f)
        assertEquals(16 / 255f, plain[1], 0.0001f)
        assertEquals(20 / 255f, plain[2], 0.0001f)

        val muted = wispPlateColor(confirm = 0f, muted = 1f)
        assertEquals(26 / 255f, muted[0], 0.0001f)
        assertEquals(14 / 255f, muted[1], 0.0001f)
        assertEquals(16 / 255f, muted[2], 0.0001f)
    }

    @Test
    fun theBoxDistanceIsNegativeInsideAndPositiveOutside() {
        val box = floatArrayOf(0f, 0f, 100f, 100f)
        assertTrue(wispBoxSdf(50f, 50f, box, corner = 10f) < 0f)
        assertTrue(wispBoxSdf(150f, 50f, box, corner = 10f) > 0f)
        assertEquals(-50f, wispBoxSdf(50f, 50f, box, corner = 0f), 0.001f)
    }

    @Test
    fun theFadeIsFullInsideFadesBelowTheBottomAndEndsOutsideTheBox() {
        val box = floatArrayOf(0f, 0f, 100f, 100f)
        assertEquals(1f, wispFadeAt(50f, 50f, box, corner = 10f, feather = 8f, bottom = 1e9f, fadePx = 1f), 0.001f)
        assertEquals(0f, wispFadeAt(150f, 50f, box, corner = 10f, feather = 8f, bottom = 1e9f, fadePx = 1f), 0.001f)
        assertEquals(0.5f, wispFadeAt(50f, 50f, box, corner = -1f, feather = 8f, bottom = 55f, fadePx = 10f), 0.001f)
        assertEquals(0f, wispFadeAt(50f, 55f, box, corner = -1f, feather = 8f, bottom = 55f, fadePx = 10f), 0.001f)
    }

    @Test
    fun theRenderersBuildWithoutTouchingAShader() {
        assertNotNull(DotScopeRenderer.make())
        assertNotNull(WispOrbRenderer.make())
    }
}
