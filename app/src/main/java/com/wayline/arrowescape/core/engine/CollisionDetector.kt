package com.wayline.arrowescape.core.engine

import com.wayline.arrowescape.core.model.Arrow
import com.wayline.arrowescape.core.model.BlockInfo
import com.wayline.arrowescape.core.model.GridCell

/**
 * Fast, allocation-light occupancy grid and exit-ray obstruction detector.
 */
object CollisionDetector {

    fun buildOccupancyGrid(width: Int, height: Int, activeArrows: Collection<Arrow>): IntArray {
        val grid = IntArray(width * height) { -1 }
        for (arrow in activeArrows) {
            for (cell in arrow.cells) {
                if (cell.x in 0 until width && cell.y in 0 until height) {
                    grid[cell.y * width + cell.x] = arrow.id
                }
            }
        }
        return grid
    }

    /**
     * Checks whether the arrow's exit ray from head along exitDirection is completely clear.
     * Returns null if unobstructed, or BlockInfo identifying the first blocking arrow and cell.
     */
    fun checkExit(arrow: Arrow, grid: IntArray, width: Int, height: Int): BlockInfo? {
        val rayCells = mutableListOf<GridCell>()
        val dir = arrow.exitDirection
        var cx = arrow.head.x + dir.dx
        var cy = arrow.head.y + dir.dy
        while (cx in 0 until width && cy in 0 until height) {
            val occupant = grid[cy * width + cx]
            if (occupant != -1 && occupant != arrow.id) {
                return BlockInfo(
                    blockedArrowId = arrow.id,
                    blockerArrowId = occupant,
                    blockerCell = GridCell(cx, cy),
                    rayCells = rayCells
                )
            }
            rayCells.add(GridCell(cx, cy))
            cx += dir.dx
            cy += dir.dy
        }
        return null
    }

    fun checkExit(arrow: Arrow, activeArrows: Collection<Arrow>, width: Int, height: Int): BlockInfo? {
        val grid = buildOccupancyGrid(width, height, activeArrows)
        return checkExit(arrow, grid, width, height)
    }

    fun getClearRayToEdge(arrow: Arrow, width: Int, height: Int): List<GridCell> {
        val cells = mutableListOf<GridCell>()
        val dir = arrow.exitDirection
        var cx = arrow.head.x + dir.dx
        var cy = arrow.head.y + dir.dy
        while (cx in 0 until width && cy in 0 until height) {
            cells.add(GridCell(cx, cy))
            cx += dir.dx
            cy += dir.dy
        }
        return cells
    }

    fun getFreeArrows(activeArrows: Collection<Arrow>, width: Int, height: Int): List<Arrow> {
        val grid = buildOccupancyGrid(width, height, activeArrows)
        return activeArrows.filter { checkExit(it, grid, width, height) == null }
    }

    /**
     * Validates structural integrity: arrows remain inside board bounds, no self-intersection,
     * no overlapping cells between arrows, consecutive cells orthogonally adjacent,
     * and exitDirection consistent with head segment when length >= 2.
     */
    fun validateBoardGeometry(width: Int, height: Int, arrows: List<Arrow>): List<String> {
        val errors = mutableListOf<String>()
        val seenIds = mutableSetOf<Int>()
        val occupied = mutableMapOf<GridCell, Int>()

        for (arrow in arrows) {
            if (!seenIds.add(arrow.id)) {
                errors.add("Duplicate arrow id ${arrow.id}")
            }
            if (arrow.cells.isEmpty()) {
                errors.add("Arrow ${arrow.id} has no cells")
                continue
            }
            val localSeen = mutableSetOf<GridCell>()
            for ((idx, cell) in arrow.cells.withIndex()) {
                if (cell.x !in 0 until width || cell.y !in 0 until height) {
                    errors.add("Arrow ${arrow.id} cell $cell out of bounds ${width}x$height")
                }
                if (!localSeen.add(cell)) {
                    errors.add("Arrow ${arrow.id} self-intersects at $cell")
                }
                val other = occupied.put(cell, arrow.id)
                if (other != null) {
                    errors.add("Arrow ${arrow.id} overlaps arrow $other at $cell")
                }
                if (idx > 0) {
                    val prev = arrow.cells[idx - 1]
                    val dist = kotlin.math.abs(cell.x - prev.x) + kotlin.math.abs(cell.y - prev.y)
                    if (dist != 1) {
                        errors.add("Arrow ${arrow.id} non-adjacent segment $prev -> $cell")
                    }
                }
            }
            if (arrow.cells.size >= 2) {
                val prev = arrow.cells[arrow.cells.size - 2]
                val head = arrow.cells.last()
                val expectedDx = head.x - prev.x
                val expectedDy = head.y - prev.y
                if (arrow.exitDirection.dx != expectedDx || arrow.exitDirection.dy != expectedDy) {
                    errors.add("Arrow ${arrow.id} exitDirection ${arrow.exitDirection} mismatches head vector ($expectedDx,$expectedDy)")
                }
            }
        }
        return errors
    }
}
