package com.mentalmath.app.ui.shadow

import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import com.mentalmath.app.domain.TiltShadowDelta

/**
 * Stable holder for gyro shadow offsets. Composition reads the holder itself;
 * layout/draw phases read [delta] so sensor ticks never recompose the tree.
 */
@Stable
class TiltShadowState(
    initial: TiltShadowDelta = TiltShadowDelta(),
) {
    private val mutableDelta = mutableStateOf(initial)

    val delta: State<TiltShadowDelta> = mutableDelta

    fun publish(next: TiltShadowDelta) {
        if (mutableDelta.value != next) {
            mutableDelta.value = next
        }
    }
}
