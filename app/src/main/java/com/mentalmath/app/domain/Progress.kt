package com.mentalmath.app.domain

object ProgressRules {
    fun canPlay(progress: AppProgress, categoryId: CategoryId, tier: Int): Boolean {
        if (tier !in 1..5) return false
        return tier <= progress.progress(categoryId).unlockedTier
    }

    fun applyRun(progress: AppProgress, run: RunRecord): ProgressTransition {
        val spec = Catalog.spec(run.categoryId)
        val current = progress.progress(run.categoryId)
        val newHigh = run.streak > current.highScore
        val highScore = maxOf(current.highScore, run.streak)
        val playingFrontier = run.tier == current.unlockedTier
        val unlock = playingFrontier &&
            current.unlockedTier < 5 &&
            run.streak >= spec.streakToUnlock
        val unlockedTier = if (unlock) current.unlockedTier + 1 else current.unlockedTier
        val updated = current.copy(unlockedTier = unlockedTier, highScore = highScore)
        val nextProgress = progress.copy(
            categories = progress.categories + (run.categoryId to updated),
        )
        return ProgressTransition(
            progress = nextProgress,
            newHighScore = newHigh,
            unlockedNextTier = unlock,
            nextTier = if (unlock) unlockedTier else null,
        )
    }

    fun withSound(progress: AppProgress, enabled: Boolean): AppProgress =
        progress.copy(soundEnabled = enabled)

    fun withHaptics(progress: AppProgress, enabled: Boolean): AppProgress =
        progress.copy(hapticsEnabled = enabled)
}
