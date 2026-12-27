package ai.opencode.core.ui

import android.os.Build

/**
 * Whether this device can run an AGSL `android.graphics.RuntimeShader` (API 33+).
 *
 * Every shader consumer checks the SDK level before touching an API 33 implementation class,
 * and draws its Canvas fallback instead on API 31–32. Call sites write the check as an explicit
 * `Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU` (the form lint's NewApi check
 * recognizes); this object is the one definition of the threshold, and the check takes the SDK
 * level as a parameter so unit tests can pin the selection for each level without a device.
 */
object RuntimeShaderSupport {
    /** The first API level with `android.graphics.RuntimeShader`. */
    const val RUNTIME_SHADER_MIN_SDK = 33

    fun isAvailable(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= RUNTIME_SHADER_MIN_SDK

    /** Which rendering path a device at [sdkInt] should use. */
    fun rendererKind(sdkInt: Int = Build.VERSION.SDK_INT): RendererKind =
        if (isAvailable(sdkInt)) RendererKind.SHADER else RendererKind.CANVAS

    enum class RendererKind { SHADER, CANVAS }
}
