package com.mentalmath.app.domain

import kotlin.random.Random

object ProblemFactory {
    fun next(
        categoryId: CategoryId,
        tier: Int,
        progress: AppProgress,
        random: Random = Random.Default,
    ): Problem {
        require(tier in 1..5) { "tier must be 1..5" }
        val unlocked = CategoryId.entries.associateWith { progress.progress(it).unlockedTier }
        return Generators.generate(categoryId, tier, random, unlocked)
    }

    fun timeSeconds(categoryId: CategoryId, tier: Int): Int =
        Catalog.tier(categoryId, tier).timeSeconds
}
