package com.mentalmath.app.ui.shadow

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable
fun rememberTiltShadowState(): TiltShadowState {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val shadowState = remember { TiltShadowState() }

    DisposableEffect(lifecycleOwner, context, shadowState) {
        val sensor = TiltShadowSensor(context.applicationContext) { next ->
            shadowState.publish(next)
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

    return shadowState
}
