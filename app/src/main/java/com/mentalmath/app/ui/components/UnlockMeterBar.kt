package com.mentalmath.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import com.mentalmath.app.domain.UnlockMeter
import com.mentalmath.app.ui.theme.Cobalt
import com.mentalmath.app.ui.theme.Hairline
import com.mentalmath.app.ui.theme.LocalMissFlash
import com.mentalmath.app.ui.theme.Type
import com.mentalmath.app.ui.theme.flashAccent

@Composable
fun UnlockMeterBar(
    meter: UnlockMeter,
    modifier: Modifier = Modifier,
    caption: String = if (meter.trackingUnlock) "Toward next tier" else meter.label,
) {
    val accent = flashAccent(LocalMissFlash.current, Cobalt)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(caption, style = Type.label)
            Text(meter.label, style = Type.label.copy(color = accent))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(Hairline, RectangleShape),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(meter.fraction.coerceIn(0f, 1f))
                    .height(8.dp)
                    .background(accent, RectangleShape),
            )
        }
    }
}
