package com.wayline.arrowescape.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class Direction(val dx: Int, val dy: Int, val angleDeg: Float) {
    UP(0, -1, -90f),
    RIGHT(1, 0, 0f),
    DOWN(0, 1, 90f),
    LEFT(-1, 0, 180f);

    val opposite: Direction
        get() = when (this) {
            UP -> DOWN
            RIGHT -> LEFT
            DOWN -> UP
            LEFT -> RIGHT
        }

    fun perpendiculars(): List<Direction> = when (this) {
        UP, DOWN -> listOf(LEFT, RIGHT)
        LEFT, RIGHT -> listOf(UP, DOWN)
    }

    companion object {
        fun fromDelta(dx: Int, dy: Int): Direction? = when {
            dx == 0 && dy == -1 -> UP
            dx == 1 && dy == 0 -> RIGHT
            dx == 0 && dy == 1 -> DOWN
            dx == -1 && dy == 0 -> LEFT
            else -> null
        }
    }
}

@Serializable
data class GridCell(val x: Int, val y: Int) {
    fun step(dir: Direction, count: Int = 1): GridCell = GridCell(x + dir.dx * count, y + dir.dy * count)
}

/**
 * An arrow occupying an ordered self-avoiding polyline of orthogonally adjacent cells.
 * cells.first() is the tail, cells.last() is the head pointing toward exitDirection.
 */
@Serializable
data class Arrow(
    val id: Int,
    val cells: List<GridCell>,
    val exitDirection: Direction,
    val colorIndex: Int
) {
    val head: GridCell get() = cells.last()
    val tail: GridCell get() = cells.first()
    val length: Int get() = cells.size

    val bendCount: Int
        get() {
            if (cells.size < 3) return 0
            var bends = 0
            var prevDx = cells[1].x - cells[0].x
            var prevDy = cells[1].y - cells[0].y
            for (i in 2 until cells.size) {
                val dx = cells[i].x - cells[i - 1].x
                val dy = cells[i].y - cells[i - 1].y
                if (dx != prevDx || dy != prevDy) {
                    bends++
                    prevDx = dx
                    prevDy = dy
                }
            }
            return bends
        }
}

@Serializable
enum class Difficulty(
    val displayName: String,
    val defaultLives: Int,
    val starMultiplier: Int,
    val xpBase: Int,
    val coinReward: Int
) {
    NORMAL("Normal", 3, 1, 50, 20),
    HARD("Hard", 3, 2, 85, 35),
    EXPERT("Expert", 3, 3, 130, 55),
    INSANE("Insane", 3, 4, 200, 90)
}

@Serializable
enum class GameMode(val displayName: String, val subtitle: String) {
    CLASSIC("Classic", "Progressive mastery"),
    DAILY("Daily Challenge", "Same seed worldwide"),
    TIME_ATTACK("Time Attack", "Beat the countdown"),
    ENDLESS("Endless", "Infinite escalating flow"),
    RELAX("Relax", "No timer · Infinite lives"),
    SPECIAL_EVENT("Events", "Limited-time collections")
}

@Serializable
enum class BoardShape(val displayName: String) {
    RECTANGLE("Grid"),
    HEART("Heart"),
    LEAF("Leaf"),
    DIAMOND("Diamond"),
    HEXAGON("Hexagon"),
    CROSS("Plus")
}

@Serializable
data class PuzzleBoard(
    val width: Int,
    val height: Int,
    val seed: Long,
    val difficulty: Difficulty,
    val mode: GameMode,
    val levelNumber: Int,
    val arrows: List<Arrow>,
    val canonicalHash: String,
    val solutionOrder: List<Int>,
    val timeLimitSeconds: Int? = null,
    val eventId: String? = null,
    val shape: BoardShape = BoardShape.RECTANGLE
)

data class BlockInfo(
    val blockedArrowId: Int,
    val blockerArrowId: Int,
    val blockerCell: GridCell,
    val rayCells: List<GridCell>
)

@Serializable
enum class HintLevel(val cost: Int, val label: String) {
    HIGHLIGHT_ARROW(15, "Reveal Arrow"),
    SHOW_DIRECTION(30, "Show Path"),
    REVEAL_SEQUENCE(55, "Next 3 Steps")
}

data class HintResult(
    val level: HintLevel,
    val primaryArrowId: Int,
    val sequenceArrowIds: List<Int>,
    val exitDirection: Direction,
    val clearRayCells: List<GridCell>
)

data class SolveReport(
    val solvable: Boolean,
    val initialFreeMoves: Int,
    val maxDependencyDepth: Int,
    val totalBends: Int,
    val avgArrowLength: Float,
    val arrowCount: Int,
    val boardCoverage: Float,
    val branchFactorAvg: Float,
    val computedDifficultyScore: Float,
    val solutionOrder: List<Int>
)

sealed interface MoveResult {
    data class Escaped(
        val arrow: Arrow,
        val combo: Int,
        val remainingCount: Int,
        val levelCompleted: Boolean,
        val scoreGained: Int
    ) : MoveResult

    data class Blocked(
        val arrow: Arrow,
        val blockInfo: BlockInfo,
        val livesRemaining: Int,
        val outOfLives: Boolean
    ) : MoveResult

    data object Invalid : MoveResult
}

@Serializable
data class SavedRunState(
    val board: PuzzleBoard,
    val removedIds: List<Int>,
    val undoStack: List<Int>,
    val moves: Int,
    val mistakes: Int,
    val lives: Int,
    val maxLives: Int,
    val combo: Int,
    val score: Int,
    val elapsedMillis: Long,
    val hintsUsed: Int
)
