package com.mentalmath.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mentalmath.app.audio.TonePlayer
import com.mentalmath.app.data.ProgressStore
import com.mentalmath.app.domain.AppProgress
import com.mentalmath.app.domain.Catalog
import com.mentalmath.app.domain.CategoryId
import com.mentalmath.app.domain.FailureType
import com.mentalmath.app.domain.GradeResult
import com.mentalmath.app.domain.Grading
import com.mentalmath.app.domain.MistakeAnalyzer
import com.mentalmath.app.domain.MistakeClassifier
import com.mentalmath.app.domain.MistakeEvent
import com.mentalmath.app.domain.Problem
import com.mentalmath.app.domain.ProblemFactory
import com.mentalmath.app.domain.ProgressRules
import com.mentalmath.app.domain.RunRecord
import com.mentalmath.app.domain.UnlockMeter
import com.mentalmath.app.domain.Weakness
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

sealed interface Screen {
    data object Home : Screen
    data class Lobby(val categoryId: CategoryId) : Screen
    data class Game(val categoryId: CategoryId, val tier: Int) : Screen
    data class Summary(
        val categoryId: CategoryId,
        val tier: Int,
        val streak: Int,
        val problem: Problem,
        val userAnswer: String,
        val grade: GradeResult,
        val timedOut: Boolean,
        val newHighScore: Boolean,
        val unlockedNextTier: Boolean,
        val nextTier: Int?,
        val meter: UnlockMeter,
    ) : Screen
}

data class GameState(
    val problem: Problem,
    val input: String = "",
    val streak: Int = 0,
    val tierStreak: Int = 0,
    val remainingMs: Long,
    val totalMs: Long,
    val pulseToken: Int = 0,
    val unlockedDuringRun: Int? = null,
    val showUnlockBanner: Boolean = false,
    val unlockBannerTier: Int? = null,
    val unlockBannerToken: Int = 0,
    val inputLocked: Boolean = false,
)

data class UiState(
    val screen: Screen = Screen.Home,
    val progress: AppProgress = AppProgress(),
    val selectedTier: Map<CategoryId, Int> = CategoryId.entries.associateWith { 1 },
    val tricksExpanded: Boolean = false,
    val coachExpanded: Boolean = false,
    val game: GameState? = null,
    val mistakes: List<MistakeEvent> = emptyList(),
    val weaknesses: List<Weakness> = emptyList(),
    val missFlash: Float = 0f,
    val pulseToken: Int = 0,
)

class MentalMathViewModel(application: Application) : AndroidViewModel(application) {
    private val store = ProgressStore(application)
    val tones = TonePlayer(application)

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var timerJob: Job? = null
    private var flashJob: Job? = null
    private var bannerJob: Job? = null
    private val random = Random.Default

    init {
        viewModelScope.launch {
            store.migrateIfNeeded()
            store.progress.collect { progress ->
                _state.update { current ->
                    val selected = current.selectedTier.toMutableMap()
                    CategoryId.entries.forEach { id ->
                        val unlocked = progress.progress(id).unlockedTier
                        val chosen = selected[id] ?: 1
                        selected[id] = chosen.coerceAtMost(unlocked)
                    }
                    current.copy(progress = progress, selectedTier = selected)
                }
            }
        }
        viewModelScope.launch {
            store.mistakes.collect { mistakes ->
                _state.update {
                    it.copy(
                        mistakes = mistakes,
                        weaknesses = MistakeAnalyzer.analyze(mistakes),
                    )
                }
            }
        }
    }

    fun openCategory(id: CategoryId) {
        val unlocked = _state.value.progress.progress(id).unlockedTier
        _state.update {
            it.copy(
                screen = Screen.Lobby(id),
                selectedTier = it.selectedTier + (id to unlocked),
                tricksExpanded = false,
                coachExpanded = false,
            )
        }
    }

    fun goHome() {
        stopTimer()
        flashJob?.cancel()
        bannerJob?.cancel()
        _state.update {
            it.copy(
                screen = Screen.Home,
                game = null,
                tricksExpanded = false,
                missFlash = 0f,
            )
        }
    }

    fun backFromLobby() = goHome()

    fun onSystemBack(): Boolean {
        val ui = _state.value
        if (ui.coachExpanded) {
            _state.update { it.copy(coachExpanded = false) }
            return true
        }
        if (ui.tricksExpanded) {
            _state.update { it.copy(tricksExpanded = false) }
            return true
        }
        return when (ui.screen) {
            Screen.Home -> false
            is Screen.Lobby -> {
                goHome()
                true
            }
            is Screen.Game -> {
                backFromGame()
                true
            }
            is Screen.Summary -> {
                openCategory(ui.screen.categoryId)
                true
            }
        }
    }

    fun launchTier(tier: Int) {
        val screen = _state.value.screen as? Screen.Lobby ?: return
        val playable = ProgressRules.launchTier(_state.value.progress, screen.categoryId, tier) ?: return
        startRun(screen.categoryId, playable)
    }

    fun toggleTricks() {
        _state.update { it.copy(tricksExpanded = !it.tricksExpanded) }
    }

    fun toggleCoach() {
        if (_state.value.weaknesses.isEmpty()) return
        _state.update { it.copy(coachExpanded = !it.coachExpanded) }
    }

    fun practiceWeakness(categoryId: CategoryId) {
        _state.update { it.copy(coachExpanded = false) }
        openCategory(categoryId)
    }

    fun toggleSound() {
        viewModelScope.launch {
            store.save(ProgressRules.withSound(_state.value.progress, !_state.value.progress.soundEnabled))
        }
    }

    fun toggleHaptics() {
        viewModelScope.launch {
            store.save(ProgressRules.withHaptics(_state.value.progress, !_state.value.progress.hapticsEnabled))
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            val reset = ProgressRules.resetProgress(_state.value.progress)
            store.resetProgress(reset)
            _state.update {
                it.copy(
                    progress = reset,
                    selectedTier = CategoryId.entries.associateWith { 1 },
                )
            }
        }
    }

    fun playAgain() {
        val summary = _state.value.screen as? Screen.Summary ?: return
        startRun(summary.categoryId, summary.tier)
    }

    fun tryNextTier() {
        val summary = _state.value.screen as? Screen.Summary ?: return
        val next = summary.nextTier ?: return
        startRun(summary.categoryId, next)
    }

    fun backFromGame() {
        stopTimer()
        flashJob?.cancel()
        bannerJob?.cancel()
        val game = _state.value.screen as? Screen.Game ?: return goHome()
        _state.update { it.copy(screen = Screen.Lobby(game.categoryId), game = null, missFlash = 0f) }
    }

    fun appendDigit(digit: Char) {
        val game = _state.value.game ?: return
        if (game.inputLocked || game.input.length >= 12) return
        val next = when {
            game.input == "0" -> digit.toString()
            else -> game.input + digit
        }
        _state.update { it.copy(game = game.copy(input = next)) }
        tones.playDigit(_state.value.progress.soundEnabled)
    }

    fun appendDecimal() {
        val game = _state.value.game ?: return
        if (game.inputLocked || !game.problem.allowDecimal || game.input.contains('.')) return
        val next = if (game.input.isEmpty()) "0." else game.input + "."
        _state.update { it.copy(game = game.copy(input = next)) }
        tones.playDigit(_state.value.progress.soundEnabled)
    }

    fun backspace() {
        val game = _state.value.game ?: return
        if (game.inputLocked || game.input.isEmpty()) return
        _state.update { it.copy(game = game.copy(input = game.input.dropLast(1))) }
        tones.playBackspace(_state.value.progress.soundEnabled)
    }

    fun submit() {
        val ui = _state.value
        val game = ui.game ?: return
        val screen = ui.screen as? Screen.Game ?: return
        if (game.inputLocked || game.input.isBlank() || game.input == ".") return
        tones.playSubmit(ui.progress.soundEnabled)
        val grade = Grading.grade(game.problem, game.input)
        if (grade.correct) {
            tones.playCorrect(ui.progress.soundEnabled)
            val advance = ProgressRules.advanceLiveRun(
                progress = ui.progress,
                categoryId = screen.categoryId,
                activeTier = screen.tier,
                runStreak = game.streak,
                tierStreak = game.tierStreak,
            )
            if (advance.progress != ui.progress) {
                viewModelScope.launch { store.save(advance.progress) }
            }
            val activeTier = advance.activeTier
            val problem = ProblemFactory.next(screen.categoryId, activeTier, advance.progress, random)
            val total = ProblemFactory.timeSeconds(screen.categoryId, activeTier) * 1000L
            val pulse = ui.pulseToken + 1
            val bannerToken = if (advance.unlockedNextTier) game.unlockBannerToken + 1 else game.unlockBannerToken
            _state.update {
                it.copy(
                    screen = Screen.Game(screen.categoryId, activeTier),
                    progress = advance.progress,
                    selectedTier = it.selectedTier + (screen.categoryId to activeTier),
                    pulseToken = pulse,
                    game = GameState(
                        problem = problem,
                        streak = advance.runStreak,
                        tierStreak = advance.tierStreak,
                        remainingMs = total,
                        totalMs = total,
                        pulseToken = pulse,
                        unlockedDuringRun = advance.nextTier ?: game.unlockedDuringRun,
                        showUnlockBanner = advance.unlockedNextTier,
                        unlockBannerTier = if (advance.unlockedNextTier) advance.nextTier else null,
                        unlockBannerToken = bannerToken,
                    ),
                )
            }
            if (advance.unlockedNextTier) {
                scheduleBannerDismiss(bannerToken)
            }
            startTimer()
        } else {
            beginMiss(timedOut = false, grade = grade, userAnswer = game.input)
        }
    }

    private fun startRun(categoryId: CategoryId, tier: Int) {
        val progress = _state.value.progress
        if (ProgressRules.launchTier(progress, categoryId, tier) == null) return
        val problem = ProblemFactory.next(categoryId, tier, progress, random)
        val total = ProblemFactory.timeSeconds(categoryId, tier) * 1000L
        flashJob?.cancel()
        bannerJob?.cancel()
        _state.update {
            it.copy(
                screen = Screen.Game(categoryId, tier),
                selectedTier = it.selectedTier + (categoryId to tier),
                missFlash = 0f,
                game = GameState(problem = problem, remainingMs = total, totalMs = total),
            )
        }
        startTimer()
    }

    private fun startTimer() {
        stopTimer()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(50)
                val game = _state.value.game ?: break
                if (game.inputLocked) break
                val remaining = game.remainingMs - 50
                if (remaining <= 0L) {
                    _state.update { it.copy(game = game.copy(remainingMs = 0L)) }
                    val grade = Grading.grade(game.problem, game.input)
                    beginMiss(timedOut = true, grade = grade.copy(correct = false), userAnswer = game.input)
                    break
                } else {
                    _state.update { it.copy(game = game.copy(remainingMs = remaining)) }
                }
            }
        }
    }

    private fun beginMiss(timedOut: Boolean, grade: GradeResult, userAnswer: String) {
        stopTimer()
        val ui = _state.value
        val game = ui.game ?: return
        tones.playMiss(ui.progress.soundEnabled)
        recordMistake(game.problem, grade.parsedAnswer, timedOut)
        _state.update { it.copy(game = game.copy(inputLocked = true), missFlash = 1f) }
        flashJob?.cancel()
        flashJob = viewModelScope.launch {
            val steps = 8
            repeat(steps) { index ->
                delay(50)
                val flash = 1f - (index + 1) / steps.toFloat()
                _state.update { it.copy(missFlash = flash.coerceAtLeast(0f)) }
            }
            finishRun(timedOut = timedOut, grade = grade, userAnswer = userAnswer)
        }
    }

    private fun recordMistake(problem: Problem, userAnswer: Double?, timedOut: Boolean) {
        val (failure, pattern) = MistakeClassifier.classify(problem, userAnswer, timedOut)
        val event = MistakeEvent(
            categoryId = problem.categoryId,
            sourceCategoryId = problem.sourceCategoryId,
            tier = problem.sourceTier,
            skillTag = problem.skillTag,
            failureType = if (timedOut) FailureType.TIMEOUT else failure,
            errorPattern = pattern,
            prompt = problem.prompt,
            timestampMs = System.currentTimeMillis(),
        )
        viewModelScope.launch { store.appendMistake(event) }
    }

    private fun finishRun(timedOut: Boolean, grade: GradeResult, userAnswer: String) {
        stopTimer()
        val ui = _state.value
        val screen = ui.screen as? Screen.Game ?: return
        val game = ui.game ?: return
        val transition = ProgressRules.applyRun(
            ui.progress,
            RunRecord(screen.categoryId, screen.tier, game.streak, game.tierStreak),
        )
        viewModelScope.launch { store.save(transition.progress) }
        val unlocked = transition.unlockedNextTier || game.unlockedDuringRun != null
        val nextTier = transition.nextTier ?: game.unlockedDuringRun
        val meter = ProgressRules.meter(transition.progress, screen.categoryId, screen.tier, game.tierStreak)
        _state.update {
            it.copy(
                progress = transition.progress,
                game = null,
                missFlash = 0f,
                screen = Screen.Summary(
                    categoryId = screen.categoryId,
                    tier = screen.tier,
                    streak = game.streak,
                    problem = game.problem,
                    userAnswer = userAnswer.ifBlank { "—" },
                    grade = grade,
                    timedOut = timedOut,
                    newHighScore = transition.newHighScore && game.streak > 0,
                    unlockedNextTier = unlocked,
                    nextTier = nextTier,
                    meter = meter,
                ),
            )
        }
    }

    private fun scheduleBannerDismiss(token: Int) {
        bannerJob?.cancel()
        bannerJob = viewModelScope.launch {
            delay(2200)
            _state.update { current ->
                val game = current.game ?: return@update current
                if (game.unlockBannerToken != token) current
                else current.copy(game = game.copy(showUnlockBanner = false))
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    override fun onCleared() {
        stopTimer()
        flashJob?.cancel()
        bannerJob?.cancel()
        tones.release()
        super.onCleared()
    }

    fun specTitle(id: CategoryId) = Catalog.spec(id).title
}
