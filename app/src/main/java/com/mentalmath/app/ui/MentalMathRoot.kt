package com.mentalmath.app.ui

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mentalmath.app.domain.ProgressRules
import com.mentalmath.app.ui.components.DotGridBackground
import com.mentalmath.app.ui.game.GameScreen
import com.mentalmath.app.ui.home.HomeScreen
import com.mentalmath.app.ui.lobby.LobbyScreen
import com.mentalmath.app.ui.shadow.rememberTiltShadowState
import com.mentalmath.app.ui.summary.SummaryScreen
import com.mentalmath.app.ui.theme.LocalMissFlash
import com.mentalmath.app.ui.theme.LocalTiltShadowDelta
import com.mentalmath.app.ui.theme.MentalMathTheme

@Composable
fun MentalMathRoot(viewModel: MentalMathViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val view = LocalView.current
    val haptics = state.progress.hapticsEnabled
    val flash by animateFloatAsState(
        targetValue = state.missFlash,
        animationSpec = tween(if (state.missFlash > 0.5f) 80 else 360),
        label = "missFlash",
    )

    fun haptic(kind: Int = HapticFeedbackConstants.KEYBOARD_TAP) {
        if (haptics) view.performHapticFeedback(kind)
    }

    BackHandler(enabled = state.screen != Screen.Home || state.coachExpanded || state.tricksExpanded) {
        viewModel.onSystemBack()
    }

    val tiltShadow = rememberTiltShadowState()

    MentalMathTheme {
        CompositionLocalProvider(
            LocalMissFlash provides flash,
            LocalTiltShadowDelta provides tiltShadow,
        ) {
            DotGridBackground(pulseToken = state.pulseToken, missFlash = flash) {
                when (val screen = state.screen) {
                    Screen.Home -> {
                        HomeScreen(
                            state = state,
                            onOpen = {
                                haptic()
                                viewModel.openCategory(it)
                            },
                            onToggleSound = {
                                haptic()
                                viewModel.toggleSound()
                            },
                            onToggleHaptics = {
                                haptic()
                                viewModel.toggleHaptics()
                            },
                            onToggleCoach = {
                                haptic()
                                viewModel.toggleCoach()
                            },
                            onPracticeWeakness = {
                                haptic()
                                viewModel.practiceWeakness(it)
                            },
                            onResetProgress = {
                                haptic()
                                viewModel.resetProgress()
                            },
                        )
                    }
                    is Screen.Lobby -> {
                        LobbyScreen(
                            categoryId = screen.categoryId,
                            state = state,
                            onBack = {
                                haptic()
                                viewModel.backFromLobby()
                            },
                            onLaunchTier = {
                                haptic(HapticFeedbackConstants.VIRTUAL_KEY)
                                viewModel.launchTier(it)
                            },
                            onToggleTricks = {
                                haptic()
                                viewModel.toggleTricks()
                            },
                        )
                    }
                    is Screen.Game -> {
                        val game = state.game
                        LaunchedEffect(game?.streak) {
                            if ((game?.streak ?: 0) > 0 && haptics) {
                                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            }
                        }
                        if (game != null) {
                            val meter = ProgressRules.meter(
                                state.progress,
                                screen.categoryId,
                                screen.tier,
                                game.tierStreak,
                            )
                            GameScreen(
                                categoryId = screen.categoryId,
                                tier = screen.tier,
                                best = state.progress.progress(screen.categoryId).highScore,
                                game = game,
                                meter = meter,
                                onBack = {
                                    haptic()
                                    viewModel.backFromGame()
                                },
                                onDigit = {
                                    haptic()
                                    viewModel.appendDigit(it)
                                },
                                onDecimal = {
                                    haptic()
                                    viewModel.appendDecimal()
                                },
                                onBackspace = {
                                    haptic()
                                    viewModel.backspace()
                                },
                                onSubmit = {
                                    haptic(HapticFeedbackConstants.VIRTUAL_KEY)
                                    viewModel.submit()
                                },
                            )
                        }
                    }
                    is Screen.Summary -> {
                        LaunchedEffect(screen) {
                            if (haptics) {
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            }
                        }
                        SummaryScreen(
                            summary = screen,
                            onPlayAgain = {
                                haptic(HapticFeedbackConstants.VIRTUAL_KEY)
                                viewModel.playAgain()
                            },
                            onNextTier = {
                                haptic(HapticFeedbackConstants.VIRTUAL_KEY)
                                viewModel.tryNextTier()
                            },
                            onLobby = {
                                haptic()
                                viewModel.openCategory(screen.categoryId)
                            },
                        )
                    }
                }
            }
        }
    }
}
