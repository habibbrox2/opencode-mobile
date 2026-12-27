package ai.opencode.core.ui

import ai.opencode.core.testing.TestIsolationRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Android 12 (API 31) support: the shader/Canvas selection at each level. */
class RuntimeShaderSupportTests {
    @get:Rule val isolation = TestIsolationRule()

    @Test
    fun api31And32UseTheCanvasFallback() {
        assertFalse(RuntimeShaderSupport.isAvailable(31))
        assertFalse(RuntimeShaderSupport.isAvailable(32))
        assertEquals(RuntimeShaderSupport.RendererKind.CANVAS, RuntimeShaderSupport.rendererKind(31))
        assertEquals(RuntimeShaderSupport.RendererKind.CANVAS, RuntimeShaderSupport.rendererKind(32))
    }

    @Test
    fun api33AndNewerUseTheShader() {
        assertTrue(RuntimeShaderSupport.isAvailable(33))
        assertTrue(RuntimeShaderSupport.isAvailable(37))
        assertEquals(RuntimeShaderSupport.RendererKind.SHADER, RuntimeShaderSupport.rendererKind(33))
        assertEquals(RuntimeShaderSupport.RendererKind.SHADER, RuntimeShaderSupport.rendererKind(37))
    }

    @Test
    fun theThresholdIsTheRuntimeShaderLevel() {
        assertEquals(33, RuntimeShaderSupport.RUNTIME_SHADER_MIN_SDK)
    }
}
