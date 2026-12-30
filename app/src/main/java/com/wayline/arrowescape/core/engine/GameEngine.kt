package com.wayline.arrowescape.core.engine

import com.wayline.arrowescape.core.model.Arrow
import com.wayline.arrowescape.core.model.GameMode
import com.wayline.arrowescape.core.model.MoveResult
import com.wayline.arrowescape.core.model.PuzzleBoard
import com.wayline.arrowescape.core.model.SavedRunState

/**
 * Pure Kotlin state machine for an active arrow puzzle session.
 * All mutations are synchronous and deterministic, producing atomic snapshots for auto-save.
 */
class GameEngine(
    val board: PuzzleBoard,
    initialRemovedIds: Set<Int> = emptySet(),
    initialUndoStack: List<Int> = emptyList(),
    initialMoves: Int = 0,
    initialMistakes: Int = 0,
    initialLives: Int? = null,
    initialCombo: Int = 0,
    initialScore: Int = 0,
    initialElapsedMillis: Long = 0L,
    initialHintsUsed: Int = 0
) {
    private val arrowsById: Map<Int, Arrow> = board.arrows.associateBy { it.id }
    private val removedIds: MutableSet<Int> = initialRemovedIds.toMutableSet()
    private val undoStack: MutableList<Int> = initialUndoStack.toMutableList()

    val infiniteLives: Boolean = board.mode == GameMode.RELAX
    val maxLives: Int = if (infiniteLives) 999 else board.difficulty.defaultLives

    var lives: Int = initialLives ?: maxLives
        private set
    var moves: Int = initialMoves
        private set
    var mistakes: Int = initialMistakes
        private set
    var combo: Int = initialCombo
        private set
    var bestCombo: Int = initialCombo
        private set
    var score: Int = initialScore
        private set
    var elapsedMillis: Long = initialElapsedMillis
    var hintsUsed: Int = initialHintsUsed
        private set

    val activeArrows: List<Arrow>
        get() = board.arrows.filter { it.id !in removedIds }

    val remainingCount: Int
        get() = board.arrows.size - removedIds.size

    val totalCount: Int
        get() = board.arrows.size

    val isCompleted: Boolean
        get() = remainingCount == 0

    val isFailed: Boolean
        get() = !infiniteLives && lives <= 0 && !isCompleted

    val canUndo: Boolean
        get() = undoStack.isNotEmpty() && !isCompleted

    fun attemptMove(arrowId: Int): MoveResult {
        if (isCompleted || isFailed) return MoveResult.Invalid
        val arrow = arrowsById[arrowId] ?: return MoveResult.Invalid
        if (arrowId in removedIds) return MoveResult.Invalid

        val active = activeArrows
        val blockInfo = CollisionDetector.checkExit(arrow, active, board.width, board.height)

        return if (blockInfo == null) {
            removedIds.add(arrowId)
            undoStack.add(arrowId)
            moves++
            combo++
            if (combo > bestCombo) bestCombo = combo
            val points = (100 + arrow.length * 15 + arrow.bendCount * 20) * (1 + (combo - 1).coerceAtMost(8) / 4)
            score += points
            MoveResult.Escaped(
                arrow = arrow,
                combo = combo,
                remainingCount = remainingCount,
                levelCompleted = isCompleted,
                scoreGained = points
            )
        } else {
            moves++
            mistakes++
            combo = 0
            if (!infiniteLives && lives > 0) {
                lives--
            }
            MoveResult.Blocked(
                arrow = arrow,
                blockInfo = blockInfo,
                livesRemaining = lives,
                outOfLives = isFailed
            )
        }
    }

    /** Undoes the last escaped arrow cleanly. */
    fun undo(): Arrow? {
        if (undoStack.isEmpty() || isCompleted) return null
        val restoredId = undoStack.removeAt(undoStack.lastIndex)
        removedIds.remove(restoredId)
        combo = 0
        return arrowsById[restoredId]
    }

    fun grantExtraLife(amount: Int = 1) {
        if (!infiniteLives) {
            lives = (lives + amount).coerceAtMost(maxLives)
        }
    }

    fun recordHintUsed() {
        hintsUsed++
    }

    fun restart(): GameEngine = GameEngine(board)

    fun computeStars(): Int {
        if (!isCompleted) return 0
        return when {
            mistakes == 0 && hintsUsed == 0 -> 3
            mistakes <= 1 && hintsUsed <= 1 -> 2
            else -> 1
        }
    }

    fun toSavedState(): SavedRunState = SavedRunState(
        board = board,
        removedIds = removedIds.toList(),
        undoStack = undoStack.toList(),
        moves = moves,
        mistakes = mistakes,
        lives = lives,
        maxLives = maxLives,
        combo = combo,
        score = score,
        elapsedMillis = elapsedMillis,
        hintsUsed = hintsUsed
    )

    companion object {
        fun fromSavedState(saved: SavedRunState): GameEngine = GameEngine(
            board = saved.board,
            initialRemovedIds = saved.removedIds.toSet(),
            initialUndoStack = saved.undoStack,
            initialMoves = saved.moves,
            initialMistakes = saved.mistakes,
            initialLives = saved.lives,
            initialCombo = saved.combo,
            initialScore = saved.score,
            initialElapsedMillis = saved.elapsedMillis,
            initialHintsUsed = saved.hintsUsed
        )
    }
}
