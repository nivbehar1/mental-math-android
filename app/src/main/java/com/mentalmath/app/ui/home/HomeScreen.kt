package com.mentalmath.app.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mentalmath.app.domain.Catalog
import com.mentalmath.app.domain.CategoryId
import com.mentalmath.app.domain.Weakness
import com.mentalmath.app.ui.UiState
import com.mentalmath.app.ui.components.PaperCard
import com.mentalmath.app.ui.theme.Cobalt
import com.mentalmath.app.ui.theme.Ink
import com.mentalmath.app.ui.theme.InkMuted
import com.mentalmath.app.ui.theme.Type

@Composable
fun HomeScreen(
    state: UiState,
    onOpen: (CategoryId) -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleCoach: () -> Unit,
    onPracticeWeakness: (CategoryId) -> Unit,
    onResetProgress: () -> Unit,
) {
    var confirmReset by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("MENTAL MATH", style = Type.label)
                Text("Practice", style = Type.display)
            }
            ToggleChip(
                label = if (state.progress.soundEnabled) "Sound" else "Muted",
                active = state.progress.soundEnabled,
                onClick = onToggleSound,
            )
            Spacer(Modifier.width(8.dp))
            ToggleChip(
                label = if (state.progress.hapticsEnabled) "Haptics" else "Still",
                active = state.progress.hapticsEnabled,
                onClick = onToggleHaptics,
            )
        }
        val top = state.weaknesses.firstOrNull()
        if (top != null) {
            Spacer(Modifier.height(10.dp))
            WeaknessCoachCard(
                top = top,
                all = state.weaknesses,
                expanded = state.coachExpanded,
                onToggle = onToggleCoach,
                onPractice = onPracticeWeakness,
            )
        }
        Spacer(Modifier.height(14.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Catalog.categories.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    row.forEach { spec ->
                        val progress = state.progress.progress(spec.id)
                        CategoryTile(
                            symbol = spec.symbol,
                            title = spec.shortTitle,
                            highScore = progress.highScore,
                            unlocked = progress.unlockedTier,
                            maxTier = spec.maxTier,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            fill = true,
                            onClick = { onOpen(spec.id) },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Reset Progress",
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clickable { confirmReset = true }
                .padding(vertical = 4.dp),
            style = Type.label.copy(color = InkMuted),
        )
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset progress?") },
            text = { Text("This clears tier unlocks, unlock streaks, and high scores. Sound and haptics stay as they are.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmReset = false
                        onResetProgress()
                    },
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun WeaknessCoachCard(
    top: Weakness,
    all: List<Weakness>,
    expanded: Boolean,
    onToggle: () -> Unit,
    onPractice: (CategoryId) -> Unit,
) {
    PaperCard(modifier = Modifier.fillMaxWidth(), onClick = onToggle) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("WEAKNESS COACH", style = Type.label.copy(color = Cobalt, fontWeight = FontWeight.SemiBold))
            Text(top.title, style = Type.title.copy(fontSize = 16.sp))
            Text(top.tip, style = Type.body.copy(fontSize = 14.sp, color = InkMuted))
            Text(
                if (expanded) "Hide insights" else "Tap for full insights",
                style = Type.label.copy(color = Cobalt),
            )
            if (expanded) {
                all.drop(1).forEach { weakness ->
                    Text(weakness.title, style = Type.body.copy(fontWeight = FontWeight.SemiBold))
                    Text(weakness.tip, style = Type.body.copy(fontSize = 13.sp, color = InkMuted))
                }
                PaperCard(onClick = { onPractice(top.categoryId) }, shadow = 4.dp) {
                    Text(
                        "Practice ${Catalog.spec(top.categoryId).shortTitle}",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        style = Type.label.copy(color = Cobalt, fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryTile(
    symbol: String,
    title: String,
    highScore: Int,
    unlocked: Int,
    maxTier: Int,
    modifier: Modifier,
    fill: Boolean,
    onClick: () -> Unit,
) {
    PaperCard(modifier = modifier, fill = fill, onClick = onClick) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(symbol, color = Cobalt, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
            Column {
                Text(title, style = Type.title.copy(fontSize = 16.sp))
                Text("High  $highScore", style = Type.label.copy(color = InkMuted))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(maxTier) { index ->
                    Box(modifier = Modifier.size(6.dp)) {
                        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                            drawRect(if (index < unlocked) Cobalt else Ink.copy(alpha = 0.16f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleChip(label: String, active: Boolean, onClick: () -> Unit) {
    PaperCard(onClick = onClick, shadow = 4.dp) {
        Text(
            text = label.uppercase(),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            style = Type.label.copy(color = if (active) Cobalt else InkMuted, fontWeight = FontWeight.SemiBold),
        )
    }
}
