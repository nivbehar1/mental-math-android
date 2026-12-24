package com.mentalmath.app.ui.lobby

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mentalmath.app.domain.Catalog
import com.mentalmath.app.domain.CategoryId
import com.mentalmath.app.domain.LadderAxis
import com.mentalmath.app.domain.ProgressRules
import com.mentalmath.app.ui.UiState
import com.mentalmath.app.ui.components.BackArrowButton
import com.mentalmath.app.ui.components.PaperCard
import com.mentalmath.app.ui.components.UnlockMeterBar
import com.mentalmath.app.ui.theme.Cobalt
import com.mentalmath.app.ui.theme.Ink
import com.mentalmath.app.ui.theme.InkMuted
import com.mentalmath.app.ui.theme.Type

@Composable
fun LobbyScreen(
    categoryId: CategoryId,
    state: UiState,
    onBack: () -> Unit,
    onLaunchTier: (Int) -> Unit,
    onToggleTricks: () -> Unit,
) {
    val spec = Catalog.spec(categoryId)
    val progress = state.progress.progress(categoryId)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackArrowButton(onClick = onBack)
            Spacer(Modifier.padding(6.dp))
            Column {
                Text(spec.symbol, color = Cobalt, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(spec.title, style = Type.title)
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            spec.tiers.forEach { tier ->
                val unlocked = tier.index <= progress.unlockedTier
                val meter = ProgressRules.meter(
                    state.progress,
                    categoryId,
                    tier.index,
                    if (tier.index == progress.unlockedTier) progress.frontierBestStreak else spec.streakToUnlock,
                )
                PaperCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = if (unlocked) ({ onLaunchTier(tier.index) }) else null,
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "Tier ${tier.index}",
                                style = Type.title.copy(fontSize = 16.sp, color = if (unlocked) Ink else InkMuted),
                            )
                            Text(
                                if (unlocked) "Tap to play" else "Locked",
                                style = Type.label.copy(color = if (unlocked) Cobalt else InkMuted),
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(tier.complexityLabel, style = Type.body)
                        val axis = when (tier.axis) {
                            LadderAxis.START -> "Starting tier"
                            LadderAxis.COMPLEXITY -> "Unlock steps up complexity"
                            LadderAxis.SPEED -> "Unlock steps up speed"
                        }
                        Text(
                            "$axis  ·  ${tier.timeSeconds} seconds / problem" +
                                (tier.tolerancePercent?.let { "  ·  ±${it.toInt()}%" } ?: ""),
                            style = Type.label,
                        )
                        val unlockLabel = when {
                            !unlocked -> "0 / ${spec.streakToUnlock}"
                            tier.index < progress.unlockedTier -> "${spec.streakToUnlock} / ${spec.streakToUnlock}"
                            tier.index == progress.unlockedTier && progress.unlockedTier < spec.maxTier ->
                                "${progress.frontierBestStreak.coerceAtMost(spec.streakToUnlock)} / ${spec.streakToUnlock}"
                            else -> "Max tier"
                        }
                        Text(
                            unlockLabel,
                            style = Type.label.copy(color = if (unlocked) Cobalt else InkMuted),
                        )
                        if (!unlocked) {
                            Text(
                                "Reach a ${spec.streakToUnlock}-streak on Tier ${tier.index - 1} to unlock",
                                style = Type.label.copy(color = Cobalt),
                            )
                        } else if (tier.index == progress.unlockedTier && progress.unlockedTier < spec.maxTier) {
                            Spacer(Modifier.height(8.dp))
                            UnlockMeterBar(meter, caption = "Best streak toward unlock")
                        } else if (tier.index < progress.unlockedTier) {
                            Spacer(Modifier.height(8.dp))
                            UnlockMeterBar(meter.copy(fraction = 1f, label = "Cleared"), caption = "Tier cleared")
                        }
                    }
                }
            }

            PaperCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("BEST PRACTICES", style = Type.label)
                    Spacer(Modifier.height(6.dp))
                    Text(spec.bestPractices, style = Type.body)
                    Spacer(Modifier.height(10.dp))
                    PaperCard(onClick = onToggleTricks, shadow = 4.dp) {
                        Text(
                            if (state.tricksExpanded) "Hide tricks & examples" else "Tricks & examples",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            style = Type.label.copy(color = Cobalt, fontWeight = FontWeight.SemiBold),
                        )
                    }
                    if (state.tricksExpanded) {
                        Spacer(Modifier.height(10.dp))
                        spec.tricks.forEach { trick ->
                            Text(trick.title, style = Type.body.copy(fontWeight = FontWeight.SemiBold))
                            Text(trick.detail, style = Type.body.copy(color = InkMuted, fontSize = 14.sp))
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
