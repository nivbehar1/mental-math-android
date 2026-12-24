package com.mentalmath.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.mentalmath.app.ui.theme.DotBlue
import com.mentalmath.app.ui.theme.FlashRed
import com.mentalmath.app.ui.theme.Paper
import com.mentalmath.app.ui.theme.flashAccent
import kotlin.math.hypot
import kotlin.math.max

@Composable
fun DotGridBackground(
    pulseToken: Int = 0,
    missFlash: Float = 0f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var touch by remember { mutableStateOf(Offset.Unspecified) }
    val pulse = remember { Animatable(0f) }
    val edgePx = with(LocalDensity.current) { 28.dp.toPx() }

    LaunchedEffect(pulseToken) {
        if (pulseToken <= 0) return@LaunchedEffect
        pulse.snapTo(0f)
        pulse.animateTo(1f, tween(140, easing = FastOutSlowInEasing))
        pulse.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(edgePx) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull() ?: continue
                        val x = change.position.x
                        val fromEdge = x <= edgePx || x >= size.width - edgePx
                        if (fromEdge) {
                            touch = Offset.Unspecified
                            continue
                        }
                        touch = if (change.pressed) change.position else Offset.Unspecified
                    }
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(Paper)
            drawDots(touch, pulse.value, missFlash)
        }
        content()
    }
}

private fun DrawScope.drawDots(touch: Offset, pulse: Float, missFlash: Float) {
    val spacing = 18.dp.toPx()
    val baseRadius = 1.15.dp.toPx()
    val cols = (size.width / spacing).toInt() + 3
    val rows = (size.height / spacing).toInt() + 3
    val originX = (size.width - (cols - 1) * spacing) / 2f
    val originY = (size.height - (rows - 1) * spacing) / 2f
    val dotColor = flashAccent(missFlash, DotBlue)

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
                radius += pulse * 0.85.dp.toPx()
                alpha += pulse * 0.22f
            }
            if (missFlash > 0f) {
                alpha += missFlash * 0.2f
            }
            drawCircle(
                color = (if (missFlash > 0.55f) FlashRed else dotColor).copy(alpha = alpha.coerceAtMost(0.82f)),
                radius = radius,
                center = Offset(x + dx, y + dy),
            )
        }
    }
}
