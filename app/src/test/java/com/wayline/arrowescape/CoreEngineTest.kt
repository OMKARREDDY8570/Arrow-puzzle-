package com.wayline.arrowescape

import com.wayline.arrowescape.core.difficulty.DifficultyManager
import com.wayline.arrowescape.core.engine.CollisionDetector
import com.wayline.arrowescape.core.engine.GameEngine
import com.wayline.arrowescape.core.generator.PuzzleGenerator
import com.wayline.arrowescape.core.model.Arrow
import com.wayline.arrowescape.core.model.BoardShape
import com.wayline.arrowescape.core.model.Difficulty
import com.wayline.arrowescape.core.model.Direction
import com.wayline.arrowescape.core.model.GameMode
import com.wayline.arrowescape.core.model.GridCell
import com.wayline.arrowescape.core.model.HintLevel
import com.wayline.arrowescape.core.model.MoveResult
import com.wayline.arrowescape.core.model.PuzzleBoard
import com.wayline.arrowescape.core.model.SavedRunState
import com.wayline.arrowescape.core.modes.ModesManager
import com.wayline.arrowescape.core.progression.ProgressionEngine
import com.wayline.arrowescape.core.progression.SaveData
import com.wayline.arrowescape.core.solver.PuzzleSolver
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CoreEngineTest {

    @Test
    fun arrowBendCountAndDirectionDetection() {
        val straight = Arrow(1, listOf(GridCell(0, 0), GridCell(1, 0), GridCell(2, 0)), Direction.RIGHT, 0)
        assertEquals(0, straight.bendCount)
        assertEquals(Direction.RIGHT, Direction.fromDelta(1, 0))
        assertEquals(Direction.UP, Direction.fromDelta(0, -1))

        val uTurn = Arrow(
            2,
            listOf(GridCell(0, 0), GridCell(1, 0), GridCell(1, 1), GridCell(0, 1)),
            Direction.LEFT,
            1
        )
        assertEquals(2, uTurn.bendCount)
    }

    @Test
    fun collisionDetectorFindsExactBlockerAndRay() {
        val blocked = Arrow(1, listOf(GridCell(0, 2), GridCell(1, 2)), Direction.RIGHT, 0)
        val blocker = Arrow(2, listOf(GridCell(4, 1), GridCell(4, 2), GridCell(4, 3)), Direction.DOWN, 1)
        val info = CollisionDetector.checkExit(blocked, listOf(blocked, blocker), 6, 6)
        assertNotNull(info)
        assertEquals(1, info!!.blockedArrowId)
        assertEquals(2, info.blockerArrowId)
        assertEquals(GridCell(4, 2), info.blockerCell)
        assertEquals(listOf(GridCell(2, 2), GridCell(3, 2)), info.rayCells)

        // Blocker itself should be unobstructed heading down
        assertNull(CollisionDetector.checkExit(blocker, listOf(blocked, blocker), 6, 6))
    }

    @Test
    fun solverDetectsUnsolvableDeadlockCycle() {
        // Two arrows pointing directly at each other
        val a = Arrow(1, listOf(GridCell(0, 2), GridCell(1, 2)), Direction.RIGHT, 0)
        val b = Arrow(2, listOf(GridCell(4, 2), GridCell(3, 2)), Direction.LEFT, 1)
        val report = PuzzleSolver.solve(5, 5, listOf(a, b))
        assertFalse(report.solvable)
    }

    @Test
    fun geometryValidatorRejectsOverlapsAndBadVectors() {
        val a = Arrow(1, listOf(GridCell(1, 1), GridCell(2, 1)), Direction.RIGHT, 0)
        val b = Arrow(2, listOf(GridCell(2, 1), GridCell(2, 2)), Direction.UP, 1)
        val errors = CollisionDetector.validateBoardGeometry(5, 5, listOf(a, b))
        assertTrue(errors.any { it.contains("overlaps") })
        assertTrue(errors.any { it.contains("mismatches") })
    }

    @Test
    fun gameEngineHandlesEscapeBlockedUndoAndCompletion() {
        val a = Arrow(1, listOf(GridCell(0, 2), GridCell(1, 2)), Direction.RIGHT, 0)
        val b = Arrow(2, listOf(GridCell(3, 3), GridCell(3, 2), GridCell(3, 1)), Direction.UP, 1)
        val board = PuzzleBoard(5, 5, 42L, Difficulty.NORMAL, GameMode.CLASSIC, 1, listOf(a, b), "hash", listOf(2, 1))
        val engine = GameEngine(board)

        // Tapping blocked arrow deducts 1 life
        val blk = engine.attemptMove(1)
        assertTrue(blk is MoveResult.Blocked)
        assertEquals(2, engine.lives)
        assertEquals(1, engine.mistakes)

        // Tapping free arrow escapes
        val esc1 = engine.attemptMove(2)
        assertTrue(esc1 is MoveResult.Escaped)
        assertEquals(1, engine.remainingCount)
        assertTrue(engine.canUndo)

        // Undo restores arrow 2
        val undone = engine.undo()
        assertNotNull(undone)
        assertEquals(2, undone!!.id)
        assertEquals(2, engine.remainingCount)

        // Clear all arrows to finish
        assertTrue(engine.attemptMove(2) is MoveResult.Escaped)
        val esc2 = engine.attemptMove(1) as MoveResult.Escaped
        assertTrue(esc2.levelCompleted)
        assertTrue(engine.isCompleted)
        assertEquals(2, engine.computeStars()) // 1 mistake -> 2 stars
    }

    @Test
    fun relaxModeNeverLosesLives() {
        val a = Arrow(1, listOf(GridCell(0, 2), GridCell(1, 2)), Direction.RIGHT, 0)
        val b = Arrow(2, listOf(GridCell(3, 2), GridCell(3, 1)), Direction.UP, 1)
        val board = PuzzleBoard(5, 5, 7L, Difficulty.NORMAL, GameMode.RELAX, 1, listOf(a, b), "h", listOf(2, 1))
        val engine = GameEngine(board)
        repeat(10) {
            val res = engine.attemptMove(1) as MoveResult.Blocked
            assertFalse(res.outOfLives)
        }
        assertFalse(engine.isFailed)
    }

    @Test
    fun allDifficultiesGenerateValidSolvableUniqueBoards() {
        val hashes = mutableSetOf<String>()
        var totalGenerated = 0
        val startNs = System.nanoTime()

        for (diff in Difficulty.entries) {
            for (lvl in 1..12) {
                val board = PuzzleGenerator.generate(
                    mode = GameMode.CLASSIC,
                    difficulty = diff,
                    levelNumber = lvl,
                    excludeHashes = hashes
                )
                val geomErrors = CollisionDetector.validateBoardGeometry(board.width, board.height, board.arrows)
                assertTrue("Geometry errors for $diff L$lvl: $geomErrors", geomErrors.isEmpty())

                val report = PuzzleSolver.verify(board)
                assertTrue("Unsolvable board generated for $diff L$lvl", report.solvable)
                assertTrue("Empty board for $diff L$lvl", board.arrows.size >= 4)
                assertTrue("Zero initial free moves for $diff L$lvl", report.initialFreeMoves >= 1)
                assertTrue("Duplicate hash for $diff L$lvl", hashes.add(board.canonicalHash))
                totalGenerated++
            }
        }

        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
        println("BENCHMARK: Generated & verified $totalGenerated Classic boards in ${elapsedMs}ms (avg ${elapsedMs / totalGenerated}ms/board)")
        assertEquals(48, totalGenerated)
    }

    @Test
    fun allShapedSilhouettesGenerateValidSolvableBoards() {
        for (shape in BoardShape.entries) {
            val board = PuzzleGenerator.generate(
                mode = GameMode.CLASSIC,
                difficulty = Difficulty.HARD,
                levelNumber = 5,
                seed = 123456L + shape.ordinal,
                shapeOverride = shape
            )
            assertEquals(shape, board.shape)
            val geom = CollisionDetector.validateBoardGeometry(board.width, board.height, board.arrows)
            assertTrue("Shape $shape geometry errors: $geom", geom.isEmpty())
            val report = PuzzleSolver.verify(board)
            assertTrue("Shape $shape unsolvable!", report.solvable)
            assertTrue("Shape $shape too few arrows: ${board.arrows.size}", board.arrows.size >= 4)
        }
    }

    @Test
    fun deterministicSeedsProduceIdenticalBoards() {
        val d = LocalDate.of(2026, 12, 30)
        val s1 = ModesManager.dailySeed(d)
        val s2 = ModesManager.dailySeed(d)
        assertEquals(s1, s2)

        val b1 = PuzzleGenerator.generate(GameMode.DAILY, Difficulty.HARD, 10, seed = s1)
        val b2 = PuzzleGenerator.generate(GameMode.DAILY, Difficulty.HARD, 10, seed = s2)
        assertEquals(b1.canonicalHash, b2.canonicalHash)
        assertEquals(b1.arrows, b2.arrows)
        assertNotEquals(ModesManager.dailySeed(d), ModesManager.dailySeed(d.plusDays(1)))
    }

    @Test
    fun hintEngineProvidesValidRemovableArrowsForAllThreeTiers() {
        val board = PuzzleGenerator.generate(GameMode.CLASSIC, Difficulty.EXPERT, 6)
        for (tier in HintLevel.entries) {
            val hint = PuzzleSolver.getHint(board.width, board.height, board.arrows, tier)
            assertNotNull(hint)
            val primary = board.arrows.first { it.id == hint!!.primaryArrowId }
            assertNull("Hint primary arrow must be immediately removable!", CollisionDetector.checkExit(primary, board.arrows, board.width, board.height))
            if (tier == HintLevel.REVEAL_SEQUENCE) {
                assertTrue(hint!!.sequenceArrowIds.size >= 2)
            }
        }
    }

    @Test
    fun saveAndRestoreRoundtripPreservesProgressAndActiveRun() {
        val board = PuzzleGenerator.generate(GameMode.CLASSIC, Difficulty.NORMAL, 3)
        val eng = GameEngine(board)
        val firstFree = CollisionDetector.getFreeArrows(eng.activeArrows, board.width, board.height).first()
        eng.attemptMove(firstFree.id)

        val original = SaveData(playerName = "Omkar", xp = 420, coins = 333, activeRun = eng.toSavedState())
        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<SaveData>(encoded)

        assertEquals("Omkar", decoded.playerName)
        assertEquals(420, decoded.xp)
        assertEquals(333, decoded.coins)
        assertNotNull(decoded.activeRun)

        val restoredEng = GameEngine.fromSavedState(decoded.activeRun!!)
        assertEquals(eng.remainingCount, restoredEng.remainingCount)
        assertEquals(eng.score, restoredEng.score)
        assertEquals(eng.board.canonicalHash, restoredEng.board.canonicalHash)
    }

    @Test
    fun progressionUnlocksAchievementsAndTracksDailyStreak() {
        val initial = SaveData()
        val (after1, unlocked1) = ProgressionEngine.applyLevelCompletion(
            save = initial,
            mode = GameMode.DAILY,
            difficulty = Difficulty.HARD,
            levelNumber = 1,
            arrowsCleared = 16,
            moves = 16,
            mistakes = 0,
            hintsUsed = 0,
            bestCombo = 12,
            elapsedMillis = 32_000L,
            score = 1850,
            stars = 3,
            canonicalHash = "abc123",
            todayIso = "2026-12-30",
            yesterdayIso = "2026-12-29"
        )
        assertTrue(after1.xp > initial.xp)
        assertTrue(after1.coins > initial.coins)
        assertEquals(1, after1.stats.dailyStreak)
        assertTrue(unlocked1.any { it.id == "first_escape" })
        assertTrue(unlocked1.any { it.id == "clean_sweep" })
        assertTrue(unlocked1.any { it.id == "combo_10" })
        assertTrue(unlocked1.any { it.id == "hard_master" })

        val (after2, _) = ProgressionEngine.applyLevelCompletion(
            save = after1,
            mode = GameMode.DAILY,
            difficulty = Difficulty.HARD,
            levelNumber = 2,
            arrowsCleared = 18,
            moves = 19,
            mistakes = 1,
            hintsUsed = 0,
            bestCombo = 8,
            elapsedMillis = 41_000L,
            score = 1600,
            stars = 2,
            canonicalHash = "def456",
            todayIso = "2026-12-31",
            yesterdayIso = "2026-12-30"
        )
        assertEquals(2, after2.stats.dailyStreak)
        assertEquals(2, after2.stats.bestDailyStreak)
    }
}
