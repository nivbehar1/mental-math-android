package com.mentalmath.app.domain

import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlin.random.Random

class GeneratorStressTest {
    @Test
    fun everyCategoryAndTierGeneratesHundredsOfProblemsWithoutHanging() {
        val unlocked = AppProgress(
            categories = CategoryId.entries.associateWith { id ->
                CategoryProgress(unlockedTier = Catalog.maxTier(id), highScore = 40, frontierBestStreak = 3)
            },
        )
        val executor = Executors.newSingleThreadExecutor()
        try {
            CategoryId.entries.forEach { category ->
                Catalog.spec(category).tiers.forEach { specTier ->
                    val tier = specTier.index
                    val future = executor.submit {
                        repeat(PROBLEMS_PER_TIER) { seed ->
                            val started = System.nanoTime()
                            val problem = ProblemFactory.next(
                                category,
                                tier,
                                unlocked,
                                Random(seed * 1_000_003L + category.ordinal * 97L + tier),
                            )
                            val elapsedMs = (System.nanoTime() - started) / 1_000_000.0
                            assertTrue(
                                "${category.name} tier $tier seed $seed hung or ran too long: ${elapsedMs}ms",
                                elapsedMs < PER_PROBLEM_BUDGET_MS,
                            )
                            assertTrue(problem.prompt.isNotBlank())
                            assertTrue(problem.exactAnswer.isFinite())
                            assertTrue(problem.trickHint.isNotBlank())
                        }
                    }
                    try {
                        future.get(TIER_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    } catch (timeout: TimeoutException) {
                        future.cancel(true)
                        throw AssertionError(
                            "${category.name} tier $tier failed to generate $PROBLEMS_PER_TIER problems within ${TIER_TIMEOUT_SECONDS}s",
                            timeout,
                        )
                    }
                }
            }
        } finally {
            executor.shutdownNow()
        }
    }

    companion object {
        private const val PROBLEMS_PER_TIER = 250
        private const val PER_PROBLEM_BUDGET_MS = 50.0
        private const val TIER_TIMEOUT_SECONDS = 5L
    }
}
