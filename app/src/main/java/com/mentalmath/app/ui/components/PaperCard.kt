package com.mentalmath.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mentalmath.app.ui.theme.Cobalt
import com.mentalmath.app.ui.theme.Hairline
import com.mentalmath.app.ui.theme.LocalMissFlash
import com.mentalmath.app.ui.theme.LocalTiltShadowDelta
import com.mentalmath.app.ui.theme.PaperWhite
import com.mentalmath.app.ui.theme.PrimaryButtonBlue
import com.mentalmath.app.ui.theme.flashAccent

@Composable
fun PaperCard(
    modifier: Modifier = Modifier,
    shadow: Dp = 6.dp,
    fill: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val flash = LocalMissFlash.current
    val tilt = LocalTiltShadowDelta.current
    val accent = flashAccent(flash, Cobalt)
    val border = flashAccent(flash, Hairline)
    val shadowX = shadow + tilt.dxDp.dp
    val shadowY = shadow + tilt.dyDp.dp
    Box(modifier = modifier.padding(end = shadow, bottom = shadow)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowX, y = shadowY)
                .background(accent, RectangleShape),
        )
        val clickMod = if (onClick != null) {
            Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
        } else {
            Modifier
        }
        Box(
            modifier = Modifier
                .then(if (fill) Modifier.matchParentSize() else Modifier)
                .background(PaperWhite, RectangleShape)
                .border(1.dp, border, RectangleShape)
                .then(clickMod),
            content = content,
        )
    }
}

@Composable
fun PaperButton(
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val flash = LocalMissFlash.current
    val tilt = LocalTiltShadowDelta.current
    val shadowBlue = flashAccent(flash, Cobalt)
    val fillBlue = flashAccent(flash, PrimaryButtonBlue)
    val shadow = 5.dp
    val shadowX = shadow + tilt.dxDp.dp
    val shadowY = shadow + tilt.dyDp.dp
    Box(modifier = modifier.padding(end = shadow, bottom = shadow)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowX, y = shadowY)
                .background(if (filled) shadowBlue else shadowBlue.copy(alpha = 0.35f), RectangleShape),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(if (filled) fillBlue else PaperWhite, RectangleShape)
                .border(1.dp, if (filled) fillBlue else shadowBlue, RectangleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                ),
            content = content,
        )
    }
}
