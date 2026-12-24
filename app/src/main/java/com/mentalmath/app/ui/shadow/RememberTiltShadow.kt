package com.mentalmath.app.ui.shadow

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mentalmath.app.domain.TiltShadowDelta

@Composable
fun rememberTiltShadowDelta(): TiltShadowDelta {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var delta by remember { mutableStateOf(TiltShadowDelta()) }

    DisposableEffect(lifecycleOwner, context) {
        val sensor = TiltShadowSensor(context.applicationContext) { next ->
            delta = next
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> sensor.start()
                Lifecycle.Event.ON_PAUSE -> sensor.stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            sensor.start()
        }
        onDispose {
            sensor.stop()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    return delta
}
