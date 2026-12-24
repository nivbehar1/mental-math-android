package com.mentalmath.app.domain

object ProgressMigration {
    const val LADDER_VERSION = 2

    fun needsReset(storedVersion: Int?): Boolean =
        (storedVersion ?: 1) < LADDER_VERSION

    fun migrate(storedVersion: Int?, progress: AppProgress): AppProgress {
        if (!needsReset(storedVersion)) return progress
        return progress.copy(
            categories = CategoryId.entries.associateWith { id ->
                val current = progress.progress(id)
                CategoryProgress(
                    unlockedTier = 1,
                    highScore = current.highScore,
                    frontierBestStreak = 0,
                )
            },
        )
    }

    fun resetTierProgress(progress: AppProgress): AppProgress =
        progress.copy(
            categories = CategoryId.entries.associateWith { CategoryProgress() },
        )
}
