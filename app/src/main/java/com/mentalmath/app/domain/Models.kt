package com.mentalmath.app.domain

enum class CategoryId {
    ADD_SUB,
    MULTIPLY_SQUARE,
    INTERMEDIATE_MUL,
    DIVISION,
    GUESSTIMATION,
    ADVANCED_MUL,
    CONVERSIONS,
    WILD_CARD,
}

enum class LadderAxis {
    START,
    COMPLEXITY,
    SPEED,
}

enum class GradingMode {
    EXACT_INTEGER,
    EXACT_DECIMAL,
    TOLERANCE,
}

data class Trick(
    val title: String,
    val detail: String,
)

data class TierSpec(
    val index: Int,
    val axis: LadderAxis,
    val complexityKey: String,
    val complexityLabel: String,
    val timeSeconds: Int,
    val tolerancePercent: Double?,
    val unlockHint: String,
)

data class CategorySpec(
    val id: CategoryId,
    val title: String,
    val shortTitle: String,
    val symbol: String,
    val bestPractices: String,
    val tricks: List<Trick>,
    val streakToUnlock: Int,
    val tiers: List<TierSpec>,
) {
    val maxTier: Int get() = tiers.size
}

data class Problem(
    val categoryId: CategoryId,
    val sourceCategoryId: CategoryId,
    val sourceTier: Int,
    val prompt: String,
    val exactAnswer: Double,
    val exactDisplay: String,
    val trickHint: String,
    val gradingMode: GradingMode,
    val tolerancePercent: Double?,
    val allowDecimal: Boolean,
    val inputHint: String?,
    val skillTag: String = "general",
    val inverseAnswer: Double? = null,
)

data class GradeResult(
    val correct: Boolean,
    val parsedAnswer: Double?,
    val acceptedDisplay: String,
)

data class CategoryProgress(
    val unlockedTier: Int = 1,
    val highScore: Int = 0,
    val frontierBestStreak: Int = 0,
)

data class AppProgress(
    val categories: Map<CategoryId, CategoryProgress> = CategoryId.entries.associateWith { CategoryProgress() },
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
) {
    fun progress(id: CategoryId): CategoryProgress = categories[id] ?: CategoryProgress()
}

data class RunRecord(
    val categoryId: CategoryId,
    val tier: Int,
    val streak: Int,
    val tierStreak: Int = streak,
)

data class ProgressTransition(
    val progress: AppProgress,
    val newHighScore: Boolean,
    val unlockedNextTier: Boolean,
    val nextTier: Int?,
)
