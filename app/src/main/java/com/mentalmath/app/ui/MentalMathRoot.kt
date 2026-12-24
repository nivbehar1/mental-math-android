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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.mentalmath.app.domain.ProgressRules
import com.mentalmath.app.ui.components.DotGridBackground
import com.mentalmath.app.ui.game.GameScreen
import com.mentalmath.app.ui.home.HomeScreen
import com.mentalmath.app.ui.lobby.LobbyScreen
import com.mentalmath.app.ui.summary.SummaryScreen
import com.mentalmath.app.ui.theme.LocalMissFlash
import com.mentalmath.app.ui.theme.MentalMathTheme

private object Routes {
    const val HOME = "home"
    const val LOBBY = "lobby"
    const val GAME = "game"
    const val SUMMARY = "summary"
}

@Composable
fun MentalMathRoot(viewModel: MentalMathViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val view = LocalView.current
    val haptics = state.progress.hapticsEnabled
    val navController = rememberNavController()
    val flash by animateFloatAsState(
        targetValue = state.missFlash,
        animationSpec = tween(if (state.missFlash > 0.5f) 80 else 360),
        label = "missFlash",
    )

    fun haptic(kind: Int = HapticFeedbackConstants.KEYBOARD_TAP) {
        if (haptics) view.performHapticFeedback(kind)
    }

    val destination = when (state.screen) {
        Screen.Home -> Routes.HOME
        is Screen.Lobby -> Routes.LOBBY
        is Screen.Game -> Routes.GAME
        is Screen.Summary -> Routes.SUMMARY
    }

    LaunchedEffect(destination) {
        val current = navController.currentDestination?.route
        if (current == destination) return@LaunchedEffect
        navController.navigate(destination) {
            popUpTo(Routes.HOME) {
                inclusive = destination == Routes.HOME
                saveState = false
            }
            launchSingleTop = true
        }
    }

    BackHandler(enabled = state.screen != Screen.Home || state.coachExpanded || state.tricksExpanded) {
        viewModel.onSystemBack()
    }

    MentalMathTheme {
        CompositionLocalProvider(LocalMissFlash provides flash) {
            DotGridBackground(pulseToken = state.pulseToken, missFlash = flash) {
                NavHost(navController = navController, startDestination = Routes.HOME) {
                    composable(Routes.HOME) {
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
                        )
                    }
                    composable(Routes.LOBBY) {
                        val lobby = state.screen as? Screen.Lobby
                            ?: (state.screen as? Screen.Game)?.let { Screen.Lobby(it.categoryId) }
                            ?: (state.screen as? Screen.Summary)?.let { Screen.Lobby(it.categoryId) }
                        if (lobby != null) {
                            LobbyScreen(
                                categoryId = lobby.categoryId,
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
                    }
                    composable(Routes.GAME) {
                        val screen = state.screen as? Screen.Game
                        val game = state.game
                        LaunchedEffect(game?.streak) {
                            if ((game?.streak ?: 0) > 0 && haptics) {
                                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            }
                        }
                        if (screen != null && game != null) {
                            val meter = ProgressRules.meter(
                                state.progress,
                                screen.categoryId,
                                screen.tier,
                                game.streak,
                            ).let { raw ->
                                if (game.showUnlockBanner) {
                                    raw.copy(
                                        fraction = 1f,
                                        label = "${raw.target} / ${raw.target}",
                                        trackingUnlock = true,
                                    )
                                } else {
                                    raw
                                }
                            }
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
                    composable(Routes.SUMMARY) {
                        val summary = state.screen as? Screen.Summary
                        LaunchedEffect(summary) {
                            if (summary != null && haptics) {
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            }
                        }
                        if (summary != null) {
                            SummaryScreen(
                                summary = summary,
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
                                    viewModel.openCategory(summary.categoryId)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
