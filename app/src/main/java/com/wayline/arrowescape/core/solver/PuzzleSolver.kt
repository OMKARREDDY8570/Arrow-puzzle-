package com.wayline.arrowescape.core.solver

import com.wayline.arrowescape.core.engine.CollisionDetector
import com.wayline.arrowescape.core.model.Arrow
import com.wayline.arrowescape.core.model.GridCell
import com.wayline.arrowescape.core.model.HintLevel
import com.wayline.arrowescape.core.model.HintResult
import com.wayline.arrowescape.core.model.PuzzleBoard
import com.wayline.arrowescape.core.model.SolveReport

/**
 * Independent topological solver, difficulty analyzer, and 3-tier hint engine.
 * Because removing an unobstructed arrow never blocks another arrow (monotonicity),
 * greedy elimination is both sound and complete for exact solvability.
 */
object PuzzleSolver {

    fun solve(width: Int, height: Int, arrows: List<Arrow>): SolveReport {
        if (arrows.isEmpty()) {
            return SolveReport(
                solvable = true,
                initialFreeMoves = 0,
                maxDependencyDepth = 0,
                totalBends = 0,
                avgArrowLength = 0f,
                arrowCount = 0,
                boardCoverage = 0f,
                branchFactorAvg = 0f,
                computedDifficultyScore = 0f,
                solutionOrder = emptyList()
            )
        }

        val grid = CollisionDetector.buildOccupancyGrid(width, height, arrows)
        val remaining = arrows.associateBy { it.id }.toMutableMap()

        // Build full blocking DAG: edge blocker -> blocked (blocker must exit before blocked)
        val blocksOut = mutableMapOf<Int, MutableSet<Int>>()
        val blockedByCount = mutableMapOf<Int, Int>()
        val blockersOf = mutableMapOf<Int, MutableSet<Int>>()
        for (a in arrows) {
            blocksOut[a.id] = mutableSetOf()
            blockersOf[a.id] = mutableSetOf()
        }
        for (a in arrows) {
            val dir = a.exitDirection
            var cx = a.head.x + dir.dx
            var cy = a.head.y + dir.dy
            while (cx in 0 until width && cy in 0 until height) {
                val occ = grid[cy * width + cx]
                if (occ != -1 && occ != a.id) {
                    if (blockersOf[a.id]!!.add(occ)) {
                        blocksOut[occ]!!.add(a.id)
                    }
                }
                cx += dir.dx
                cy += dir.dy
            }
            blockedByCount[a.id] = blockersOf[a.id]!!.size
        }

        val initialFree = remaining.keys.filter { (blockedByCount[it] ?: 0) == 0 }
        val solutionOrder = mutableListOf<Int>()
        var branchFactorSum = 0

        // Wave-based topological peel (accurately measures max dependency depth)
        val depthMap = mutableMapOf<Int, Int>()
        while (remaining.isNotEmpty()) {
            val freeNow = remaining.keys
                .filter { (blockedByCount[it] ?: 0) == 0 }
                .sortedByDescending { blocksOut[it]?.size ?: 0 }

            if (freeNow.isEmpty()) {
                // Deadlock / cycle detected — unsolvable!
                return SolveReport(
                    solvable = false,
                    initialFreeMoves = initialFree.size,
                    maxDependencyDepth = 0,
                    totalBends = arrows.sumOf { it.bendCount },
                    avgArrowLength = arrows.map { it.length }.average().toFloat(),
                    arrowCount = arrows.size,
                    boardCoverage = arrows.sumOf { it.length }.toFloat() / (width * height).toFloat(),
                    branchFactorAvg = 0f,
                    computedDifficultyScore = 0f,
                    solutionOrder = emptyList()
                )
            }

            branchFactorSum += freeNow.size
            // Pick the arrow that unblocks the largest number of downstream arrows
            val pick = freeNow.first()
            solutionOrder.add(pick)
            remaining.remove(pick)

            val pickDepth = depthMap.getOrPut(pick) { 1 }
            for (downstream in blocksOut[pick].orEmpty()) {
                if (downstream in remaining) {
                    blockedByCount[downstream] = (blockedByCount[downstream] ?: 1) - 1
                    val nextDepth = pickDepth + 1
                    if (nextDepth > (depthMap[downstream] ?: 0)) {
                        depthMap[downstream] = nextDepth
                    }
                }
            }
        }

        val totalCells = (width * height).toFloat().coerceAtLeast(1f)
        val usedCells = arrows.sumOf { it.length }
        val coverage = usedCells / totalCells
        val totalBends = arrows.sumOf { it.bendCount }
        val avgLen = usedCells.toFloat() / arrows.size.toFloat()
        val maxDepth = depthMap.values.maxOrNull() ?: 1
        val branchAvg = branchFactorSum.toFloat() / arrows.size.toFloat()

        // Higher score = harder puzzle (depth + bends + density - trivial starting freedom)
        val difficultyScore = (maxDepth * 14f) +
            (totalBends * 1.8f) +
            (arrows.size * 2.2f) +
            (coverage * 25f) -
            (initialFree.size * 2.5f)

        return SolveReport(
            solvable = true,
            initialFreeMoves = initialFree.size,
            maxDependencyDepth = maxDepth,
            totalBends = totalBends,
            avgArrowLength = avgLen,
            arrowCount = arrows.size,
            boardCoverage = coverage,
            branchFactorAvg = branchAvg,
            computedDifficultyScore = difficultyScore.coerceAtLeast(1f),
            solutionOrder = solutionOrder
        )
    }

    fun verify(board: PuzzleBoard): SolveReport = solve(board.width, board.height, board.arrows)

    /**
     * Generates a Level 1, 2, or 3 hint from the current active board state.
     * Prefers moves that unlock the greatest number of blocked arrows next.
     */
    fun getHint(
        width: Int,
        height: Int,
        activeArrows: List<Arrow>,
        level: HintLevel
    ): HintResult? {
        if (activeArrows.isEmpty()) return null
        val report = solve(width, height, activeArrows)
        if (!report.solvable || report.solutionOrder.isEmpty()) return null

        val arrowsById = activeArrows.associateBy { it.id }
        val count = when (level) {
            HintLevel.HIGHLIGHT_ARROW -> 1
            HintLevel.SHOW_DIRECTION -> 1
            HintLevel.REVEAL_SEQUENCE -> 3
        }
        val seq = report.solutionOrder.take(count)
        val primary = arrowsById[seq.first()] ?: return null
        val ray = CollisionDetector.getClearRayToEdge(primary, width, height)

        return HintResult(
            level = level,
            primaryArrowId = primary.id,
            sequenceArrowIds = seq,
            exitDirection = primary.exitDirection,
            clearRayCells = ray
        )
    }
}
