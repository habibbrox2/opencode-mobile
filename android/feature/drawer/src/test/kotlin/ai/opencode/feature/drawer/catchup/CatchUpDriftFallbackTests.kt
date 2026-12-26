package ai.opencode.feature.drawer.catchup

import ai.opencode.core.testing.TestIsolationRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The drift field's Canvas fallback (API 31-32): the frame maths both renderers share. */
class CatchUpDriftFallbackTests {
    @get:Rule val isolation = TestIsolationRule()

    private fun frame(): CatchUpDriftFrame {
        val renderer = CatchUpDriftRenderer()
        return checkNotNull(
            renderer.frame(
                widthPx = 800f,
                heightPx = 1200f,
                scale = 2f,
                now = CatchUpDriftRenderer.clock() + 1.0,
                finishStart = null,
                isFinished = false,
                isStill = true,
                isDark = true,
                safeTopPx = 0f,
                safeBottomPx = 0f,
            ),
        )
    }

    @Test
    fun theFrameGridsTheFieldAtTheShaderPitch() {
        val frame = frame()
        assertEquals(114, frame.cols)
        assertEquals(171, frame.rows)
        assertEquals(7f, frame.pitchPx, 0.001f)
        assertEquals(1.3f, frame.time, 0.001f)
    }

    @Test
    fun aDotIsFaintAndInsideTheField() {
        val frame = frame()
        val dot = checkNotNull(CatchUpDriftRenderer.dotVisual(frame, frame.cols / 2, frame.rows / 2))
        assertTrue(dot.alpha in 0.022f..0.36f)
        assertTrue(dot.radiusPx > 0f)
        assertTrue(dot.centerXPx in 0f..800f)
        assertTrue(dot.centerYPx in 0f..1200f)
        assertTrue(dot.r in 0f..1f && dot.g in 0f..1f && dot.b in 0f..1f)
    }

    @Test
    fun aStillDotIsDeterministicAndOutOfRangeDotsAreNull() {
        val frame = frame()
        assertEquals(
            CatchUpDriftRenderer.dotVisual(frame, 10, 10),
            CatchUpDriftRenderer.dotVisual(frame, 10, 10),
        )
        assertNull(CatchUpDriftRenderer.dotVisual(frame, -1, 0))
        assertNull(CatchUpDriftRenderer.dotVisual(frame, frame.cols, 0))
        assertNull(CatchUpDriftRenderer.dotVisual(frame, 0, frame.rows))
    }

    @Test
    fun anEmptyFieldHasNoFrame() {
        val renderer = CatchUpDriftRenderer()
        assertNull(
            renderer.frame(
                widthPx = 0f,
                heightPx = 1200f,
                scale = 2f,
                now = 0.0,
                finishStart = null,
                isFinished = false,
                isStill = true,
                isDark = true,
                safeTopPx = 0f,
                safeBottomPx = 0f,
            ),
        )
        assertNotNull(frame())
    }
}
