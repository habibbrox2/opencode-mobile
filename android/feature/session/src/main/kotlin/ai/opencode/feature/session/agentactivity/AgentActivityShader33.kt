package ai.opencode.feature.session.agentactivity

import android.graphics.Paint
import android.graphics.RuntimeShader
import androidx.annotation.RequiresApi

/**
 * The orb's shared shader and paint. Isolated behind API 33 so API 31–32 never load it:
 * [AgentActivityOrb.drawOrb] draws its Canvas fallback there instead.
 *
 * Main thread only: a glyph sets its uniforms and draws at once; a recorded draw keeps the
 * native shader it was recorded with, since every uniform change makes a new native instance.
 */
@RequiresApi(33)
internal object AgentActivityShader33 {
    val shader: RuntimeShader = RuntimeShader(AgentActivityShaders.ACTIVITY_ORB_FIELD)
    val paint: Paint = Paint().also { it.shader = shader }
}
