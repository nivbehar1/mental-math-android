package com.mentalmath.app.domain

data class LiveRunAdvance(
    val progress: AppProgress,
    val activeTier: Int,
    val runStreak: Int,
    val tierStreak: Int,
    val unlockedNextTier: Boolean,
    val nextTier: Int?,
)

data class UnlockMeter(
    val current: Int,
    val target: Int,
    val label: String,
    val fraction: Float,
    val trackingUnlock: Boolean,
    val unlockedNext: Boolean,
    val atMaxTier: Boolean,
)

object ProgressRules {
    fun maxTier(categoryId: CategoryId): Int = Catalog.maxTier(categoryId)

    fun canPlay(progress: AppProgress, categoryId: CategoryId, tier: Int): Boolean {
        if (tier !in 1..maxTier(categoryId)) return false
        return tier <= progress.progress(categoryId).unlockedTier
    }

    fun launchTier(progress: AppProgress, categoryId: CategoryId, tier: Int): Int? =
        if (canPlay(progress, categoryId, tier)) tier else null

    fun meter(
        progress: AppProgress,
        categoryId: CategoryId,
        tier: Int,
        streak: Int,
    ): UnlockMeter {
        val spec = Catalog.spec(categoryId)
        val unlocked = progress.progress(categoryId).unlockedTier
        val maxTier = spec.maxTier
        val target = spec.streakToUnlock
        val atMax = unlocked >= maxTier && tier >= maxTier
        val tracking = tier == unlocked && unlocked < maxTier
        val current = when {
            tracking -> streak.coerceAtMost(target)
            tier < unlocked -> target
            else -> streak
        }
        val fraction = if (target <= 0) 0f else (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)
        val label = when {
            tracking -> "$current / $target"
            atMax -> "Max tier"
            tier < unlocked -> "Cleared"
            else -> "$streak"
        }
        return UnlockMeter(
            current = current,
            target = target,
            label = label,
            fraction = if (tracking || tier < unlocked) fraction else 0f,
            trackingUnlock = tracking,
            unlockedNext = tier < unlocked,
            atMaxTier = atMax,
        )
    }

    fun applyCorrectAnswer(
        progress: AppProgress,
        categoryId: CategoryId,
        tier: Int,
        streak: Int,
    ): ProgressTransition = applyCorrectAnswer(progress, categoryId, tier, streak, streak)

    fun applyCorrectAnswer(
        progress: AppProgress,
        categoryId: CategoryId,
        tier: Int,
        runStreak: Int,
        tierStreak: Int,
    ): ProgressTransition {
        val spec = Catalog.spec(categoryId)
        val current = progress.progress(categoryId)
        val frontier = tier == current.unlockedTier
        val frontierBest = if (frontier) maxOf(current.frontierBestStreak, tierStreak) else current.frontierBestStreak
        val highScore = maxOf(current.highScore, runStreak)
        val unlock = frontier && current.unlockedTier < spec.maxTier && tierStreak >= spec.streakToUnlock
        val updated = current.copy(
            unlockedTier = if (unlock) current.unlockedTier + 1 else current.unlockedTier,
            highScore = highScore,
            frontierBestStreak = if (unlock) 0 else frontierBest,
        )
        return ProgressTransition(
            progress = progress.copy(categories = progress.categories + (categoryId to updated)),
            newHighScore = runStreak > current.highScore,
            unlockedNextTier = unlock,
            nextTier = if (unlock) updated.unlockedTier else null,
        )
    }

    fun advanceLiveRun(
        progress: AppProgress,
        categoryId: CategoryId,
        activeTier: Int,
        runStreak: Int,
        tierStreak: Int,
    ): LiveRunAdvance {
        val nextRunStreak = runStreak + 1
        val nextTierStreak = tierStreak + 1
        val transition = applyCorrectAnswer(
            progress = progress,
            categoryId = categoryId,
            tier = activeTier,
            runStreak = nextRunStreak,
            tierStreak = nextTierStreak,
        )
        val advanced = transition.unlockedNextTier && transition.nextTier != null
        return LiveRunAdvance(
            progress = transition.progress,
            activeTier = if (advanced) transition.nextTier!! else activeTier,
            runStreak = nextRunStreak,
            tierStreak = if (advanced) 0 else nextTierStreak,
            unlockedNextTier = transition.unlockedNextTier,
            nextTier = transition.nextTier,
        )
    }

    fun applyRun(progress: AppProgress, run: RunRecord): ProgressTransition {
        val spec = Catalog.spec(run.categoryId)
        val current = progress.progress(run.categoryId)
        val newHigh = run.streak > current.highScore
        val highScore = maxOf(current.highScore, run.streak)
        val playingFrontier = run.tier == current.unlockedTier
        val unlock = playingFrontier &&
            current.unlockedTier < spec.maxTier &&
            run.tierStreak >= spec.streakToUnlock
        val unlockedTier = if (unlock) current.unlockedTier + 1 else current.unlockedTier
        val frontierBest = when {
            unlock -> 0
            playingFrontier -> maxOf(current.frontierBestStreak, run.tierStreak)
            else -> current.frontierBestStreak
        }
        val updated = current.copy(
            unlockedTier = unlockedTier,
            highScore = highScore,
            frontierBestStreak = frontierBest,
        )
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

    fun resetProgress(progress: AppProgress): AppProgress =
        ProgressMigration.resetTierProgress(progress)
}
