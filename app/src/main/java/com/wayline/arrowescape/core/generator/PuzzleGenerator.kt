package com.wayline.arrowescape.core.generator

import com.wayline.arrowescape.core.difficulty.DifficultyManager
import com.wayline.arrowescape.core.difficulty.GenerationSpec
import com.wayline.arrowescape.core.engine.CollisionDetector
import com.wayline.arrowescape.core.model.Arrow
import com.wayline.arrowescape.core.model.BoardShape
import com.wayline.arrowescape.core.model.Difficulty
import com.wayline.arrowescape.core.model.Direction
import com.wayline.arrowescape.core.model.GameMode
import com.wayline.arrowescape.core.model.GridCell
import com.wayline.arrowescape.core.model.PuzzleBoard
import com.wayline.arrowescape.core.solver.PuzzleSolver

/**
 * Reverse-construction procedural arrow puzzle generator.
 *
 * Invariant: Arrows are placed in reverse removal order (first placed exits last).
 * Every newly placed arrow MUST have an unobstructed exit ray against all previously
 * placed arrows, guaranteeing 100% solvability with zero deadlocks.
 *
 * To create deep, satisfying puzzles rather than scattered sticks, body growth
 * prefers cells that intersect the exit rays of already-placed arrows.
 * Also supports shaped silhouette masks (Heart, Leaf, Diamond, Hexagon, Cross).
 */
object PuzzleGenerator {

    private const val PALETTE_SIZE = 6

    fun generate(
        mode: GameMode,
        difficulty: Difficulty,
        levelNumber: Int,
        seed: Long = DifficultyManager.seedForClassic(difficulty, levelNumber),
        eventId: String? = null,
        excludeHashes: Set<String> = emptySet(),
        maxAttempts: Int = 18,
        shapeOverride: BoardShape? = null
    ): PuzzleBoard {
        val baseSpec = DifficultyManager.specFor(mode, difficulty, levelNumber)
        val shape = shapeOverride ?: when (mode) {
            GameMode.CLASSIC, GameMode.RELAX -> BoardShapeMask.shapeForLevel(levelNumber)
            GameMode.DAILY -> BoardShape.entries[(levelNumber % BoardShape.entries.size)]
            GameMode.SPECIAL_EVENT -> BoardShapeMask.shapeForLevel(levelNumber + 2)
            GameMode.ENDLESS -> if (levelNumber >= 4 && levelNumber % 3 == 0) BoardShapeMask.shapeForLevel(levelNumber) else BoardShape.RECTANGLE
            GameMode.TIME_ATTACK -> BoardShape.RECTANGLE
        }
        // Slightly expand grid dimensions for sculpted silhouettes so shapes stay rich & readable
        val spec = if (shape != BoardShape.RECTANGLE) {
            baseSpec.copy(
                width = (baseSpec.width + 2).coerceAtMost(13),
                height = (baseSpec.height + 2).coerceAtMost(14),
                targetCoverage = 0.80f
            )
        } else {
            baseSpec
        }
        return generateWithSpec(
            spec = spec,
            mode = mode,
            difficulty = difficulty,
            levelNumber = levelNumber,
            seed = seed,
            eventId = eventId,
            excludeHashes = excludeHashes,
            maxAttempts = maxAttempts,
            shape = shape
        )
    }

    fun generateWithSpec(
        spec: GenerationSpec,
        mode: GameMode,
        difficulty: Difficulty,
        levelNumber: Int,
        seed: Long,
        eventId: String? = null,
        excludeHashes: Set<String> = emptySet(),
        maxAttempts: Int = 18,
        shape: BoardShape = BoardShape.RECTANGLE
    ): PuzzleBoard {
        val mask = BoardShapeMask.createMask(spec.width, spec.height, shape)
        var bestBoard: PuzzleBoard? = null
        var bestScore = Float.NEGATIVE_INFINITY

        for (attempt in 0 until maxAttempts) {
            val attemptSeed = seed xor (attempt.toLong() * 0x9E3779B97F4A7C15UL.toLong())
            val candidate = buildCandidate(spec, mask, attemptSeed)
            if (candidate.isEmpty()) continue

            val geometryErrors = CollisionDetector.validateBoardGeometry(spec.width, spec.height, candidate)
            if (geometryErrors.isNotEmpty()) continue

            val report = PuzzleSolver.solve(spec.width, spec.height, candidate)
            if (!report.solvable) continue

            val colored = assignHarmoniousColors(spec.width, spec.height, candidate, SeededRng(attemptSeed + 7L))
            val hash = computeCanonicalHash(spec.width, spec.height, colored)
            if (hash in excludeHashes && attempt < maxAttempts - 2) continue

            // Quality metric balancing coverage, arrow count, depth, and bends
            val depthBonus = if (report.maxDependencyDepth >= spec.minDependencyDepth) 40f else report.maxDependencyDepth * 8f
            val countPenalty = kotlin.math.abs(colored.size - spec.targetArrows) * 5f
            val score = depthBonus +
                (report.maxDependencyDepth * 10f) +
                (report.totalBends * 1.6f) +
                (report.boardCoverage * 30f) -
                countPenalty -
                (report.initialFreeMoves * 1.8f)

            if (score > bestScore) {
                bestScore = score
                bestBoard = PuzzleBoard(
                    width = spec.width,
                    height = spec.height,
                    seed = seed,
                    difficulty = difficulty,
                    mode = mode,
                    levelNumber = levelNumber,
                    arrows = colored,
                    canonicalHash = hash,
                    solutionOrder = report.solutionOrder,
                    timeLimitSeconds = spec.timeLimitSeconds,
                    eventId = eventId,
                    shape = shape
                )
            }

            if (report.maxDependencyDepth >= spec.minDependencyDepth &&
                colored.size >= (spec.targetArrows * 0.85f).toInt() &&
                report.boardCoverage >= spec.targetCoverage * 0.55f &&
                hash !in excludeHashes
            ) {
                return bestBoard!!
            }
        }

        return bestBoard ?: buildGuaranteedFallback(spec, mode, difficulty, levelNumber, seed, eventId, shape)
    }

    private fun buildCandidate(spec: GenerationSpec, mask: BooleanArray, seed: Long): List<Arrow> {
        val rng = SeededRng(seed)
        val w = spec.width
        val h = spec.height
        val occupied = BooleanArray(w * h)
        // Tracks how many earlier-placed arrows have their exit ray passing through each cell
        val rayPressure = IntArray(w * h)
        val placedReverse = mutableListOf<Arrow>()
        var nextId = 1

        val allCells = ArrayList<GridCell>(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (mask[y * w + x]) {
                    allCells.add(GridCell(x, y))
                }
            }
        }
        if (allCells.size < 4) return emptyList()

        val maxStagnation = w * h * 2
        var stagnation = 0
        val targetCells = (allCells.size * spec.targetCoverage).toInt().coerceAtLeast(spec.targetArrows * 2)
        var usedCells = 0

        while (placedReverse.size < spec.targetArrows &&
            usedCells < targetCells &&
            stagnation < maxStagnation
        ) {
            val found = tryPlaceOneArrow(
                id = nextId,
                w = w,
                h = h,
                mask = mask,
                occupied = occupied,
                rayPressure = rayPressure,
                spec = spec,
                allCells = allCells,
                rng = rng,
                isFirstArrow = placedReverse.isEmpty()
            )
            if (found != null) {
                placedReverse.add(found)
                nextId++
                for (c in found.cells) {
                    occupied[c.y * w + c.x] = true
                }
                usedCells += found.length
                // Increment rayPressure along this arrow's exit ray so future arrows can block it!
                var rx = found.head.x + found.exitDirection.dx
                var ry = found.head.y + found.exitDirection.dy
                while (rx in 0 until w && ry in 0 until h) {
                    rayPressure[ry * w + rx]++
                    rx += found.exitDirection.dx
                    ry += found.exitDirection.dy
                }
                stagnation = 0
            } else {
                stagnation++
            }
        }

        // Reverse insertion order so the natural play order is ready for inspection/rendering
        return placedReverse.asReversed()
    }

    private fun tryPlaceOneArrow(
        id: Int,
        w: Int,
        h: Int,
        mask: BooleanArray,
        occupied: BooleanArray,
        rayPressure: IntArray,
        spec: GenerationSpec,
        allCells: ArrayList<GridCell>,
        rng: SeededRng,
        isFirstArrow: Boolean
    ): Arrow? {
        val dirs = Direction.entries.toMutableList()
        val headCandidates = ArrayList<Pair<GridCell, Direction>>(32)

        // Sample candidate heads with bias toward cells near center for the first arrow
        val samples = allCells.size.coerceAtMost(48)
        for (i in 0 until samples) {
            val cell = allCells[rng.nextInt(allCells.size)]
            if (occupied[cell.y * w + cell.x]) continue
            rng.shuffle(dirs)
            for (dir in dirs) {
                val neck = cell.step(dir.opposite)
                if (neck.x !in 0 until w || neck.y !in 0 until h) continue
                val nIdx = neck.y * w + neck.x
                if (!mask[nIdx] || occupied[nIdx]) continue
                if (isRayClear(cell, dir, w, h, occupied)) {
                    headCandidates.add(cell to dir)
                    break
                }
            }
        }

        if (headCandidates.isEmpty()) return null

        // Score heads: prefer crossing existing exit rays so we build deeper blocking chains
        val chosen = headCandidates.maxByOrNull { (head, dir) ->
            var score = rng.nextFloat() * 1.5f
            if (!isFirstArrow) {
                score += rayPressure[head.y * w + head.x] * 2.8f
                val neck = head.step(dir.opposite)
                score += rayPressure[neck.y * w + neck.x] * 2.2f
            } else {
                // First arrow (last removed) sits nicely near center
                val dx = kotlin.math.abs(head.x - (w - 1) / 2f)
                val dy = kotlin.math.abs(head.y - (h - 1) / 2f)
                score -= (dx + dy) * 0.6f
            }
            score
        } ?: return null

        val head = chosen.first
        val exitDir = chosen.second
        val neck = head.step(exitDir.opposite)

        // Grow backward from head -> neck -> ... -> tail
        val backward = mutableListOf(head, neck)
        val localVisited = HashSet<Int>(spec.maxArrowLength * 2).apply {
            add(head.y * w + head.x)
            add(neck.y * w + neck.x)
        }

        val desiredLen = rng.nextInt(spec.minArrowLength.coerceAtLeast(2), spec.maxArrowLength.coerceAtLeast(2))
        var prevDir = exitDir.opposite

        while (backward.size < desiredLen) {
            val current = backward.last()
            val neighbors = mutableListOf<Pair<GridCell, Direction>>()
            for (d in Direction.entries) {
                val n = current.step(d)
                if (n.x !in 0 until w || n.y !in 0 until h) continue
                val key = n.y * w + n.x
                if (!mask[key] || occupied[key] || key in localVisited) continue
                neighbors.add(n to d)
            }
            if (neighbors.isEmpty()) break

            val wantTurn = rng.nextBoolean(spec.bendProbability)
            val pick = neighbors.maxByOrNull { (cell, dir) ->
                var s = rng.nextFloat() * 1.4f
                val isTurn = dir != prevDir
                if (isTurn == wantTurn) s += 1.6f
                // Strongly reward blocking previously placed arrows' exit rays
                s += rayPressure[cell.y * w + cell.x] * 3.0f
                // Slight compactness reward: stay adjacent to occupied cells
                var adj = 0
                for (ad in Direction.entries) {
                    val ax = cell.x + ad.dx
                    val ay = cell.y + ad.dy
                    if (ax in 0 until w && ay in 0 until h && occupied[ay * w + ax]) adj++
                }
                s += adj * 0.35f
                s
            } ?: break

            backward.add(pick.first)
            localVisited.add(pick.first.y * w + pick.first.x)
            prevDir = pick.second
        }

        val orderedCells = backward.asReversed()
        return Arrow(
            id = id,
            cells = orderedCells,
            exitDirection = exitDir,
            colorIndex = id % PALETTE_SIZE
        )
    }

    private fun isRayClear(head: GridCell, dir: Direction, w: Int, h: Int, occupied: BooleanArray): Boolean {
        var cx = head.x + dir.dx
        var cy = head.y + dir.dy
        while (cx in 0 until w && cy in 0 until h) {
            if (occupied[cy * w + cx]) return false
            cx += dir.dx
            cy += dir.dy
        }
        return true
    }

    /**
     * Greedy graph coloring so neighboring arrows visually contrast for instant readability.
     */
    private fun assignHarmoniousColors(w: Int, h: Int, arrows: List<Arrow>, rng: SeededRng): List<Arrow> {
        val grid = CollisionDetector.buildOccupancyGrid(w, h, arrows)
        val colorMap = mutableMapOf<Int, Int>()
        val colorCounts = IntArray(PALETTE_SIZE)

        for (arrow in arrows) {
            val neighborColors = mutableSetOf<Int>()
            for (cell in arrow.cells) {
                for (d in Direction.entries) {
                    val nx = cell.x + d.dx
                    val ny = cell.y + d.dy
                    if (nx in 0 until w && ny in 0 until h) {
                        val occ = grid[ny * w + nx]
                        if (occ != -1 && occ != arrow.id) {
                            colorMap[occ]?.let { neighborColors.add(it) }
                        }
                    }
                }
            }
            val candidates = (0 until PALETTE_SIZE).filter { it !in neighborColors }
            val pool = candidates.ifEmpty { (0 until PALETTE_SIZE).toList() }
            val chosen = pool.minByOrNull { colorCounts[it] * 10 + rng.nextInt(5) } ?: 0
            colorMap[arrow.id] = chosen
            colorCounts[chosen]++
        }

        return arrows.map { it.copy(colorIndex = colorMap[it.id] ?: 0) }
    }

    fun computeCanonicalHash(width: Int, height: Int, arrows: List<Arrow>): String {
        val parts = arrows.map { a ->
            val path = a.cells.joinToString(",") { "${it.x}:${it.y}" }
            "${a.exitDirection.ordinal}|$path"
        }.sorted()
        val raw = "$width x $height ; ${parts.joinToString(";")}"
        var h = 0xcbf29ce484222325UL
        val prime = 0x100000001b3UL
        for (ch in raw) {
            h = (h xor ch.code.toULong()) * prime
        }
        return h.toString(16).padStart(16, '0')
    }

    private fun buildGuaranteedFallback(
        spec: GenerationSpec,
        mode: GameMode,
        difficulty: Difficulty,
        levelNumber: Int,
        seed: Long,
        eventId: String?,
        shape: BoardShape
    ): PuzzleBoard {
        val w = spec.width.coerceAtLeast(5)
        val h = spec.height.coerceAtLeast(5)
        val arrows = listOf(
            Arrow(1, listOf(GridCell(1, 2), GridCell(2, 2), GridCell(3, 2)), Direction.RIGHT, 0),
            Arrow(2, listOf(GridCell(4, 3), GridCell(4, 2), GridCell(4, 1)), Direction.UP, 1),
            Arrow(3, listOf(GridCell(2, 0), GridCell(3, 0), GridCell(4, 0)), Direction.RIGHT, 2),
            Arrow(4, listOf(GridCell(2, 4), GridCell(2, 3)), Direction.UP, 3)
        )
        val report = PuzzleSolver.solve(w, h, arrows)
        return PuzzleBoard(
            width = w,
            height = h,
            seed = seed,
            difficulty = difficulty,
            mode = mode,
            levelNumber = levelNumber,
            arrows = arrows,
            canonicalHash = computeCanonicalHash(w, h, arrows),
            solutionOrder = report.solutionOrder,
            timeLimitSeconds = spec.timeLimitSeconds,
            eventId = eventId,
            shape = shape
        )
    }
}
