package com.mentalmath.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mentalmath.app.ui.theme.Cobalt
import com.mentalmath.app.ui.theme.LocalMissFlash
import com.mentalmath.app.ui.theme.LocalTiltShadowDelta
import com.mentalmath.app.ui.theme.PrimaryButtonBlue
import com.mentalmath.app.ui.theme.flashAccent

@Composable
fun BackArrowButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val flash = LocalMissFlash.current
    val tiltShadow = LocalTiltShadowDelta.current
    val arrow = flashAccent(flash, PrimaryButtonBlue)
    val shadow = flashAccent(flash, Cobalt)
    Box(
        modifier = modifier
            .size(48.dp)
            .semantics { contentDescription = "Back" }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(28.dp)) {
            val tilt = tiltShadow.delta.value
            val stroke = Stroke(
                width = 3.4.dp.toPx(),
                cap = StrokeCap.Square,
                join = StrokeJoin.Miter,
            )
            val shadowOffset = Offset(
                (2.5f + tilt.dxDp).dp.toPx(),
                (2.5f + tilt.dyDp).dp.toPx(),
            )
            fun arrowPath(shift: Offset) = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width * 0.62f + shift.x, size.height * 0.18f + shift.y)
                lineTo(size.width * 0.28f + shift.x, size.height * 0.50f + shift.y)
                lineTo(size.width * 0.62f + shift.x, size.height * 0.82f + shift.y)
                moveTo(size.width * 0.30f + shift.x, size.height * 0.50f + shift.y)
                lineTo(size.width * 0.86f + shift.x, size.height * 0.50f + shift.y)
            }
            drawPath(arrowPath(shadowOffset), color = shadow, style = stroke)
            drawPath(arrowPath(Offset.Zero), color = arrow, style = stroke)
        }
    }
}
