package ai.opencode.feature.settings.connection

import ai.opencode.core.testing.TestIsolationRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The connection scope's Canvas fallback (API 31-32) over the CPU-lit field. */
class ConnectionScopeFallbackTests {
    @get:Rule val isolation = TestIsolationRule()

    private val grid = DotScopeGrid(pixelWidth = 600, pixelHeight = 180, scale = 2f)
    private val palette = ConnectionScopeRenderer.palette(dark = true, highContrast = false)
    private val main = palette.main
    private val mainCore = palette.mainCore

    private fun dot(pixel: Int, column: Int = grid.columns / 2, row: Int = grid.rows / 2) =
        connectionScopeDotVisual(grid, column, row, pixel, dark = true, highContrast = false, main, mainCore, palette.alert, palette.alertCore)

    private fun pixel(alert: Int, main: Int, fresh: Int) =
        (0xFF shl 24) or (alert shl 16) or (main shl 8) or fresh

    @Test
    fun anUnlitDotIsTheFaintGrid() {
        val dot = checkNotNull(dot(pixel(alert = 0, main = 0, fresh = 0)))
        assertTrue(dot.alpha in 0.01f..0.1f)
        assertTrue(dot.haloAlpha < 0.01f)
    }

    @Test
    fun aLitDotIsBrighterAndBiggerThanAnUnlitOne() {
        val unlit = checkNotNull(dot(pixel(alert = 0, main = 0, fresh = 0)))
        val lit = checkNotNull(dot(pixel(alert = 0, main = 255, fresh = 255)))
        assertTrue(lit.alpha > unlit.alpha)
        assertTrue(lit.radius > unlit.radius)
        assertTrue(lit.alpha <= 1f)
    }

    @Test
    fun anAlertDotLeansToTheAlertColour() {
        val alertDot = checkNotNull(dot(pixel(alert = 255, main = 0, fresh = 255)))
        val mainDot = checkNotNull(dot(pixel(alert = 0, main = 255, fresh = 255)))
        assertTrue(alertDot.r > mainDot.r)
        assertTrue(mainDot.g >= mainDot.r)
    }

    @Test
    fun outOfRangeDotsAreNullAndTheRendererBuildsWithoutAShader() {
        assertNull(dot(pixel(0, 0, 0), column = -1))
        assertNull(dot(pixel(0, 0, 0), column = grid.columns))
        assertNull(dot(pixel(0, 0, 0), row = grid.rows))
        assertNotNull(ConnectionScopeRenderer())
    }
}
