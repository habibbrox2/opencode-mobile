package ai.opencode.core.ui

import android.content.Context
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * TalkBack (touch exploration) is on, live-updating. The platform listener is API 33; below it
 * the secure setting is observed instead.
 */
@Composable
fun rememberTouchExplorationEnabled(): Boolean {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(AccessibilityManager::class.java) }
    var enabled by remember(manager) { mutableStateOf(manager?.isTouchExplorationEnabled == true) }
    DisposableEffect(manager, context) {
        enabled = manager?.isTouchExplorationEnabled == true
        val unregister = registerTouchExploration(context, manager) { enabled = it }
        onDispose { unregister() }
    }
    return enabled
}

/** Reports touch exploration changes until the returned call runs. */
fun registerTouchExploration(
    context: Context,
    manager: AccessibilityManager?,
    onChange: (Boolean) -> Unit,
): () -> Unit {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && manager != null) {
        return TouchExploration33.register(manager, onChange)
    }
    val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            onChange(manager?.isTouchExplorationEnabled == true)
        }
    }
    val uri = Settings.Secure.getUriFor(Settings.Secure.TOUCH_EXPLORATION_ENABLED)
    context.contentResolver.registerContentObserver(uri, false, observer)
    return { context.contentResolver.unregisterContentObserver(observer) }
}

/** The touch-exploration listener, isolated behind API 33 so 31-32 observe the setting instead. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object TouchExploration33 {
    fun register(manager: AccessibilityManager, onChange: (Boolean) -> Unit): () -> Unit {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { onChange(it) }
        manager.addTouchExplorationStateChangeListener(listener)
        return { manager.removeTouchExplorationStateChangeListener(listener) }
    }
}
