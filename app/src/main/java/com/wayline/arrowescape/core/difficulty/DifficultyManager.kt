package com.wayline.arrowescape.core.difficulty

import com.wayline.arrowescape.core.model.Difficulty
import com.wayline.arrowescape.core.model.GameMode

data class GenerationSpec(
    val width: Int,
    val height: Int,
    val targetArrows: Int,
    val minArrowLength: Int,
    val maxArrowLength: Int,
    val bendProbability: Float,
    val minDependencyDepth: Int,
    val targetCoverage: Float,
    val timeLimitSeconds: Int? = null
)

object DifficultyManager {

    fun specFor(mode: GameMode, difficulty: Difficulty, levelNumber: Int): GenerationSpec {
        val lvl = levelNumber.coerceAtLeast(1)
        return when (mode) {
            GameMode.CLASSIC -> classicSpec(difficulty, lvl)
            GameMode.DAILY -> dailySpec(lvl)
            GameMode.TIME_ATTACK -> {
                val base = classicSpec(difficulty, lvl)
                val timeLimit = (base.targetArrows * 3.8f + 18f).toInt().coerceIn(35, 180)
                base.copy(timeLimitSeconds = timeLimit)
            }
            GameMode.ENDLESS -> endlessSpec(lvl)
            GameMode.RELAX -> relaxSpec(difficulty, lvl)
            GameMode.SPECIAL_EVENT -> eventSpec(difficulty, lvl)
        }
    }

    private fun classicSpec(difficulty: Difficulty, level: Int): GenerationSpec {
        val progress = ((level - 1) % 20) / 19f
        return when (difficulty) {
            Difficulty.NORMAL -> {
                when {
                    level == 1 -> GenerationSpec(5, 5, 5, 2, 3, 0.25f, 1, 0.48f)
                    level == 2 -> GenerationSpec(6, 6, 8, 2, 4, 0.35f, 2, 0.54f)
                    level == 3 -> GenerationSpec(6, 6, 10, 2, 4, 0.42f, 2, 0.60f)
                    else -> {
                        val size = if (level < 10) 7 else 8
                        GenerationSpec(
                            width = size,
                            height = size,
                            targetArrows = (10 + (progress * 7).toInt()).coerceIn(9, 18),
                            minArrowLength = 2,
                            maxArrowLength = 5,
                            bendProbability = 0.45f,
                            minDependencyDepth = 2,
                            targetCoverage = 0.64f
                        )
                    }
                }
            }
            Difficulty.HARD -> GenerationSpec(
                width = if (level < 8) 8 else 9,
                height = if (level < 8) 8 else 9,
                targetArrows = (14 + (progress * 8).toInt()).coerceIn(13, 24),
                minArrowLength = 2,
                maxArrowLength = 6,
                bendProbability = 0.58f,
                minDependencyDepth = 3,
                targetCoverage = 0.70f
            )
            Difficulty.EXPERT -> GenerationSpec(
                width = if (level < 8) 9 else 10,
                height = if (level < 8) 9 else 10,
                targetArrows = (18 + (progress * 10).toInt()).coerceIn(17, 30),
                minArrowLength = 2,
                maxArrowLength = 7,
                bendProbability = 0.68f,
                minDependencyDepth = 4,
                targetCoverage = 0.74f
            )
            Difficulty.INSANE -> GenerationSpec(
                width = if (level < 6) 10 else 11,
                height = if (level < 6) 10 else 12,
                targetArrows = (23 + (progress * 12).toInt()).coerceIn(22, 38),
                minArrowLength = 2,
                maxArrowLength = 8,
                bendProbability = 0.76f,
                minDependencyDepth = 5,
                targetCoverage = 0.78f
            )
        }
    }

    private fun dailySpec(dayIndex: Int): GenerationSpec {
        // Gentle weekly wave: Mon calmer, Sun grand puzzle
        val dow = (dayIndex % 7)
        return when (dow) {
            0 -> GenerationSpec(9, 10, 20, 2, 6, 0.62f, 3, 0.72f)
            1, 2 -> GenerationSpec(8, 8, 15, 2, 5, 0.52f, 3, 0.66f)
            3, 4 -> GenerationSpec(9, 9, 18, 2, 6, 0.60f, 3, 0.70f)
            5 -> GenerationSpec(9, 10, 21, 2, 6, 0.66f, 4, 0.73f)
            else -> GenerationSpec(10, 10, 24, 2, 7, 0.70f, 4, 0.75f)
        }
    }

    private fun endlessSpec(round: Int): GenerationSpec {
        val size = when {
            round <= 2 -> 6
            round <= 5 -> 7
            round <= 10 -> 8
            round <= 18 -> 9
            round <= 28 -> 10
            else -> 11
        }
        val arrows = (7 + round * 1.4f).toInt().coerceAtMost(36)
        return GenerationSpec(
            width = size,
            height = size,
            targetArrows = arrows,
            minArrowLength = 2,
            maxArrowLength = (4 + round / 6).coerceAtMost(8),
            bendProbability = (0.35f + round * 0.02f).coerceAtMost(0.75f),
            minDependencyDepth = (2 + round / 8).coerceAtMost(5),
            targetCoverage = (0.58f + round * 0.01f).coerceAtMost(0.78f)
        )
    }

    private fun relaxSpec(difficulty: Difficulty, level: Int): GenerationSpec {
        val base = classicSpec(difficulty, level)
        return base.copy(minDependencyDepth = (base.minDependencyDepth - 1).coerceAtLeast(1))
    }

    private fun eventSpec(difficulty: Difficulty, stage: Int): GenerationSpec {
        val base = classicSpec(difficulty, stage + 4)
        return base.copy(bendProbability = (base.bendProbability + 0.08f).coerceAtMost(0.80f))
    }

    fun seedForClassic(difficulty: Difficulty, level: Int): Long {
        return 0x5741594C494E45L xor (difficulty.ordinal.toLong() * 1_000_003L) xor (level.toLong() * 97_409L)
    }

    fun difficultyForEndless(round: Int): Difficulty = when {
        round <= 4 -> Difficulty.NORMAL
        round <= 10 -> Difficulty.HARD
        round <= 20 -> Difficulty.EXPERT
        else -> Difficulty.INSANE
    }
}
