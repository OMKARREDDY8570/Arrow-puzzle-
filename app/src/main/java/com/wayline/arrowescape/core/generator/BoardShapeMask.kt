package com.wayline.arrowescape.core.generator

import com.wayline.arrowescape.core.model.BoardShape
import kotlin.math.abs

/**
 * Generates crisp boolean cell masks for shaped silhouette arrow puzzles
 * (inspired by viral heart/leaf/geometric silhouette boards).
 */
object BoardShapeMask {

    fun createMask(width: Int, height: Int, shape: BoardShape): BooleanArray {
        val mask = BooleanArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                // Normalized coords in [-1, 1]
                val nx = if (width <= 1) 0f else (x.toFloat() / (width - 1)) * 2f - 1f
                val ny = if (height <= 1) 0f else (y.toFloat() / (height - 1)) * 2f - 1f
                mask[y * width + x] = when (shape) {
                    BoardShape.RECTANGLE -> true
                    BoardShape.DIAMOND -> abs(nx) + abs(ny) <= 1.18f
                    BoardShape.HEXAGON -> abs(ny) <= 0.96f && (abs(nx) + abs(ny) * 0.58f) <= 1.16f
                    BoardShape.CROSS -> abs(nx) <= 0.42f || abs(ny) <= 0.42f
                    BoardShape.HEART -> {
                        val hx = nx * 1.18f
                        val hy = -ny * 1.15f + 0.12f
                        val a = hx * hx + hy * hy - 0.72f
                        (a * a * a - hx * hx * hy * hy * hy) <= 0.0f
                    }
                    BoardShape.LEAF -> {
                        // Tilted organic leaf silhouette
                        val rx = (nx * 0.78f + ny * 0.62f)
                        val ry = (-nx * 0.62f + ny * 0.78f)
                        val inside = (rx * rx / 0.55f + ry * ry / 1.05f) <= 1.0f
                        val stem = (y >= height - 2 && x >= width - 3)
                        inside || stem
                    }
                }
            }
        }
        // Guarantee minimum usable cells even for very small grids
        if (mask.count { it } < 12) {
            mask.fill(true)
        }
        return mask
    }

    fun shapeForLevel(levelNumber: Int): BoardShape = when {
        levelNumber <= 2 -> BoardShape.RECTANGLE
        levelNumber % 6 == 3 -> BoardShape.HEART
        levelNumber % 6 == 4 -> BoardShape.DIAMOND
        levelNumber % 6 == 5 -> BoardShape.LEAF
        levelNumber % 6 == 0 -> BoardShape.HEXAGON
        levelNumber % 11 == 0 -> BoardShape.CROSS
        else -> BoardShape.RECTANGLE
    }
}
