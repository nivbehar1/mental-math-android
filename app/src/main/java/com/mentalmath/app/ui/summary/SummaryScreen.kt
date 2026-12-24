package com.mentalmath.app.ui.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mentalmath.app.domain.Catalog
import com.mentalmath.app.ui.Screen
import com.mentalmath.app.ui.components.PaperButton
import com.mentalmath.app.ui.components.PaperCard
import com.mentalmath.app.ui.components.UnlockMeterBar
import com.mentalmath.app.ui.theme.Cobalt
import com.mentalmath.app.ui.theme.Danger
import com.mentalmath.app.ui.theme.InkMuted
import com.mentalmath.app.ui.theme.Success
import com.mentalmath.app.ui.theme.Type

@Composable
fun SummaryScreen(
    summary: Screen.Summary,
    onPlayAgain: () -> Unit,
    onNextTier: () -> Unit,
    onLobby: () -> Unit,
) {
    val spec = Catalog.spec(summary.categoryId)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("RUN COMPLETE", style = Type.label)
        Text(spec.title, style = Type.display)
        PaperCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Streak  ${summary.streak}", style = Type.title.copy(fontSize = 28.sp))
                if (summary.newHighScore) {
                    Text("NEW HIGH SCORE", color = Success, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                }
                if (summary.unlockedNextTier) {
                    Text("Tier ${summary.nextTier} Unlocked!", color = Cobalt, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                }
                UnlockMeterBar(
                    summary.meter.copy(
                        fraction = if (summary.unlockedNextTier) 1f else summary.meter.fraction,
                        label = if (summary.unlockedNextTier) "${summary.meter.target} / ${summary.meter.target}" else summary.meter.label,
                    ),
                    caption = if (summary.unlockedNextTier) "Unlock complete" else "Unlock progress",
                )
                Text(
                    if (summary.timedOut) "Time ran out" else "Miss",
                    style = Type.label.copy(color = Danger),
                )
            }
        }
        PaperCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(summary.problem.prompt, style = Type.title)
                Text("Your answer  ${summary.userAnswer}", style = Type.body)
                Text("Accepted  ${summary.grade.acceptedDisplay}", style = Type.body)
                Spacer(Modifier.height(4.dp))
                Text("TRICK", style = Type.label)
                Text(summary.problem.trickHint, style = Type.body.copy(color = InkMuted))
            }
        }
        PaperButton(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            onClick = onPlayAgain,
        ) {
            Text("Play Again", modifier = Modifier.align(Alignment.Center), color = Color.White, fontWeight = FontWeight.SemiBold)
        }
        if (summary.unlockedNextTier) {
            PaperButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                filled = false,
                onClick = onNextTier,
            ) {
                Text("Try Next Tier", modifier = Modifier.align(Alignment.Center), color = Cobalt, fontWeight = FontWeight.SemiBold)
            }
        }
        PaperCard(Modifier.fillMaxWidth(), onClick = onLobby) {
            Text(
                "Back to ${spec.shortTitle}",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                style = Type.body.copy(color = Cobalt, fontWeight = FontWeight.SemiBold),
            )
        }
    }
}
