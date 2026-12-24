package com.mentalmath.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mentalmath.app.ui.theme.Cobalt
import com.mentalmath.app.ui.theme.Hairline
import com.mentalmath.app.ui.theme.Ink
import com.mentalmath.app.ui.theme.LocalMissFlash
import com.mentalmath.app.ui.theme.LocalTiltShadowDelta
import com.mentalmath.app.ui.theme.PaperWhite
import com.mentalmath.app.ui.theme.flashAccent

@Composable
fun Numpad(
    allowDecimal: Boolean,
    onDigit: (Char) -> Unit,
    onDecimal: () -> Unit,
    onBackspace: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
        ).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { label ->
                    Key(
                        label = label,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigit(label[0]) },
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Key(
                label = if (allowDecimal) "." else "⌫",
                modifier = Modifier.weight(1f),
                muted = !allowDecimal,
                onClick = { if (allowDecimal) onDecimal() else onBackspace() },
            )
            Key(
                label = "0",
                modifier = Modifier.weight(1f),
                onClick = { onDigit('0') },
            )
            Key(
                label = if (allowDecimal) "⌫" else "Submit",
                modifier = Modifier.weight(1f),
                filled = !allowDecimal,
                onClick = { if (allowDecimal) onBackspace() else onSubmit() },
            )
        }
        if (allowDecimal) {
            Key(
                label = "Submit",
                modifier = Modifier.fillMaxWidth(),
                filled = true,
                tall = true,
                onClick = onSubmit,
            )
        }
    }
}

@Composable
private fun Key(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    muted: Boolean = false,
    tall: Boolean = false,
) {
    val shadow = 4.dp
    val flash = LocalMissFlash.current
    val tiltShadow = LocalTiltShadowDelta.current
    val accent = flashAccent(flash, Cobalt)
    val border = if (filled) accent else flashAccent(flash, Hairline)
    Box(
        modifier = modifier
            .height(if (tall) 58.dp else 56.dp)
            .padding(end = shadow, bottom = shadow),
    ) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    val tilt = tiltShadow.delta.value
                    translationX = (shadow + tilt.dxDp.dp).toPx()
                    translationY = (shadow + tilt.dyDp.dp).toPx()
                }
                .background(accent, RectangleShape),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(if (filled) accent else PaperWhite, RectangleShape)
                .border(1.dp, border, RectangleShape)
                .clickable(
                    enabled = !muted || label == "⌫",
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                color = if (filled) Color.White else Ink,
                fontSize = if (label.length > 2) 16.sp else 22.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.SansSerif,
            )
        }
    }
}
