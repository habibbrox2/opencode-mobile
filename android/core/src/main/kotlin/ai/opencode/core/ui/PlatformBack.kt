package ai.opencode.core.ui

import android.app.Activity
import android.os.Build
import android.window.BackEvent
import android.window.OnBackAnimationCallback
import android.window.OnBackInvokedCallback
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.annotation.RequiresApi

/** Priorities for [registerPlatformBack], matching the platform dispatcher's values. */
object PlatformBackPriorities {
    const val DEFAULT = 0
    const val OVERLAY = 1_000_000
}

/**
 * Registers [onBack] as this activity's back handling at [priority].
 *
 * On API 33+ this is the platform `OnBackInvokedDispatcher` the app was built on. Below that,
 * the activity's `OnBackPressedDispatcher` takes the callback instead: registration order
 * decides there (last registered wins), which matches how these handlers register when their
 * surface appears. Returns the unregister call.
 */
fun Activity.registerPlatformBack(priority: Int, onBack: () -> Unit): () -> Unit {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        return Api33Back.register(this, priority, onBack)
    }
    val component = this as? ComponentActivity ?: return {}
    val callback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() = onBack()
    }
    component.onBackPressedDispatcher.addCallback(component, callback)
    return {
        callback.isEnabled = false
        callback.remove()
    }
}

/**
 * [registerPlatformBack] that also hears the back gesture's progress where the platform
 * reports it (API 34+). On API 33 and below only [onInvoked] runs.
 */
fun Activity.registerPlatformBackWithProgress(
    priority: Int,
    onStarted: () -> Unit,
    onProgressed: (progress: Float, fromRightEdge: Boolean) -> Unit,
    onCancelled: () -> Unit,
    onInvoked: () -> Unit,
): () -> Unit {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        return Api34Back.register(this, priority, onStarted, onProgressed, onCancelled, onInvoked)
    }
    return registerPlatformBack(priority, onInvoked)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object Api33Back {
    fun register(activity: Activity, priority: Int, onBack: () -> Unit): () -> Unit {
        val callback = OnBackInvokedCallback { onBack() }
        activity.onBackInvokedDispatcher.registerOnBackInvokedCallback(priority, callback)
        return { activity.onBackInvokedDispatcher.unregisterOnBackInvokedCallback(callback) }
    }
}

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
private object Api34Back {
    fun register(
        activity: Activity,
        priority: Int,
        onStarted: () -> Unit,
        onProgressed: (progress: Float, fromRightEdge: Boolean) -> Unit,
        onCancelled: () -> Unit,
        onInvoked: () -> Unit,
    ): () -> Unit {
        val callback = object : OnBackAnimationCallback {
            override fun onBackStarted(backEvent: BackEvent) = onStarted()

            override fun onBackProgressed(backEvent: BackEvent) {
                onProgressed(backEvent.progress, backEvent.swipeEdge == BackEvent.EDGE_RIGHT)
            }

            override fun onBackCancelled() = onCancelled()

            override fun onBackInvoked() = onInvoked()
        }
        activity.onBackInvokedDispatcher.registerOnBackInvokedCallback(priority, callback)
        return { activity.onBackInvokedDispatcher.unregisterOnBackInvokedCallback(callback) }
    }
}
