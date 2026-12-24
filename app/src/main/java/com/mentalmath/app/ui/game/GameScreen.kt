package com.mentalmath.app.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mentalmath.app.domain.Catalog
import com.mentalmath.app.domain.CategoryId
import com.mentalmath.app.domain.Grading
import com.mentalmath.app.domain.UnlockMeter
import com.mentalmath.app.ui.GameState
import com.mentalmath.app.ui.components.Numpad
import com.mentalmath.app.ui.components.PaperCard
import com.mentalmath.app.ui.components.UnlockMeterBar
import com.mentalmath.app.ui.theme.Cobalt
import com.mentalmath.app.ui.theme.Hairline
import com.mentalmath.app.ui.theme.InkMuted
import com.mentalmath.app.ui.theme.LocalMissFlash
import com.mentalmath.app.ui.theme.Type
import com.mentalmath.app.ui.theme.flashAccent

@Composable
fun GameScreen(
    categoryId: CategoryId,
    tier: Int,
    best: Int,
    game: GameState,
    meter: UnlockMeter,
    onBack: () -> Unit,
    onDigit: (Char) -> Unit,
    onDecimal: () -> Unit,
    onBackspace: () -> Unit,
    onSubmit: () -> Unit,
) {
    val fraction = if (game.totalMs == 0L) 0f else game.remainingMs.toFloat() / game.totalMs.toFloat()
    val accent = flashAccent(LocalMissFlash.current, Cobalt)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PaperCard(onClick = onBack, shadow = 4.dp) {
                Text("←", modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), fontSize = 18.sp)
            }
            Column(Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(Hairline, RectangleShape),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction.coerceIn(0f, 1f))
                            .height(8.dp)
                            .background(accent, RectangleShape),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Streak  ${game.streak}", style = Type.label.copy(color = accent))
                    Text("Best  $best", style = Type.label)
                    Text("T$tier", style = Type.label)
                    if (categoryId == CategoryId.WILD_CARD) {
                        Text(Catalog.spec(game.problem.sourceCategoryId).shortTitle, style = Type.label.copy(color = accent))
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        UnlockMeterBar(meter)
        if (game.showUnlockBanner && game.unlockedDuringRun != null) {
            Spacer(Modifier.height(8.dp))
            PaperCard(Modifier.fillMaxWidth()) {
                Text(
                    "Tier ${game.unlockedDuringRun} Unlocked!",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    color = accent,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                game.problem.prompt,
                style = Type.problem.copy(fontSize = if (game.problem.prompt.length > 18) 30.sp else 40.sp),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            PaperCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        game.input.ifBlank { " " },
                        style = Type.answer.copy(color = flashAccent(LocalMissFlash.current, Type.answer.color)),
                    )
                    val hint = Grading.toleranceHint(game.problem) ?: game.problem.inputHint
                    if (hint != null) {
                        Text(hint, style = Type.label.copy(color = InkMuted))
                    }
                }
            }
        }

        Numpad(
            allowDecimal = game.problem.allowDecimal,
            onDigit = onDigit,
            onDecimal = onDecimal,
            onBackspace = onBackspace,
            onSubmit = onSubmit,
        )
        Spacer(Modifier.height(4.dp))
    }
}
