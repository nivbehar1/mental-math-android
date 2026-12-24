package com.mentalmath.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.mentalmath.app.ui.theme.DotBlue
import com.mentalmath.app.ui.theme.Paper
import kotlin.math.hypot
import kotlin.math.max

@Composable
fun DotGridBackground(
    pulse: Float = 0f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var touch by remember { mutableStateOf(Offset.Unspecified) }
    var scrollNudge by remember { mutableFloatStateOf(0f) }

    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { touch = it },
                    onDragEnd = { touch = Offset.Unspecified },
                    onDragCancel = { touch = Offset.Unspecified },
                    onDrag = { change, drag ->
                        touch = change.position
                        scrollNudge = (scrollNudge + drag.y * 0.04f).coerceIn(-8f, 8f)
                    },
                )
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(Paper)
            drawDots(touch, scrollNudge, pulse)
        }
        content()
    }
}

private fun DrawScope.drawDots(touch: Offset, scrollNudge: Float, pulse: Float) {
    val spacing = 18.dp.toPx()
    val baseRadius = 1.15.dp.toPx()
    val cols = (size.width / spacing).toInt() + 3
    val rows = (size.height / spacing).toInt() + 3
    val originX = (size.width - (cols - 1) * spacing) / 2f
    val originY = (size.height - (rows - 1) * spacing) / 2f + scrollNudge

    for (row in 0 until rows) {
        for (col in 0 until cols) {
            val x = originX + col * spacing
            val y = originY + row * spacing
            var radius = baseRadius
            var alpha = 0.38f
            var dx = 0f
            var dy = 0f
            if (touch != Offset.Unspecified) {
                val dist = hypot(x - touch.x, y - touch.y)
                val influence = max(0f, 1f - dist / 140.dp.toPx())
                radius += influence * 0.85.dp.toPx()
                alpha += influence * 0.28f
                dx = (x - touch.x) / max(dist, 1f) * influence * 1.6f
                dy = (y - touch.y) / max(dist, 1f) * influence * 1.6f
            }
            if (pulse > 0f) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val dist = hypot(x - cx, y - cy)
                val wave = max(0f, 1f - dist / (size.minDimension * 0.55f))
                radius += pulse * wave * 0.7.dp.toPx()
                alpha += pulse * wave * 0.18f
            }
            drawCircle(
                color = DotBlue.copy(alpha = alpha.coerceAtMost(0.78f)),
                radius = radius,
                center = Offset(x + dx, y + dy),
            )
        }
    }
}
