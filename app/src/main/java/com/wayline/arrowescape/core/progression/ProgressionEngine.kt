package com.wayline.arrowescape.core.progression

import com.wayline.arrowescape.core.model.Difficulty
import com.wayline.arrowescape.core.model.GameMode
import com.wayline.arrowescape.core.model.SavedRunState
import kotlinx.serialization.Serializable

@Serializable
enum class ThemeId(
    val displayName: String,
    val description: String,
    val coinCost: Int,
    val defaultUnlocked: Boolean = false
) {
    STUDIO_CLASSIC("Studio Classic", "Warm architectural ivory", 0, true),
    MIDNIGHT_NEON("Midnight Neon", "Deep slate & luminous paths", 120, false),
    MINIMAL_WHITE("Minimal White", "Pure gallery monochrome", 90, false),
    OCEAN_BLUE("Ocean Blue", "Calm coastal marine tones", 150, false),
    SUNSET("Sunset", "Warm apricot dusk horizon", 180, false),
    CYBER_GLOW("Cyber Glow", "High-contrast synthwave grid", 240, false)
}

@Serializable
data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val rewardCoins: Int,
    val iconKey: String
)

@Serializable
data class MissionState(
    val id: String,
    val title: String,
    val target: Int,
    val progress: Int = 0,
    val rewardCoins: Int,
    val claimed: Boolean = false,
    val isWeekly: Boolean = false
)

@Serializable
data class PlayerSettings(
    val sfxEnabled: Boolean = true,
    val sfxVolume: Float = 0.85f,
    val musicEnabled: Boolean = true,
    val musicVolume: Float = 0.45f,
    val hapticsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val showTimer: Boolean = true,
    val safeTapPreview: Boolean = true,
    val colorblindContrast: Boolean = false,
    val selectedTheme: ThemeId = ThemeId.STUDIO_CLASSIC
)

@Serializable
data class PlayerStats(
    val totalLevelsCompleted: Int = 0,
    val totalArrowsCleared: Int = 0,
    val totalMoves: Int = 0,
    val totalMistakes: Int = 0,
    val perfectLevels: Int = 0,
    val bestCombo: Int = 0,
    val endlessBestRound: Int = 0,
    val timeAttackBestScore: Int = 0,
    val totalPlayMillis: Long = 0L,
    val dailyCompletedCount: Int = 0,
    val dailyStreak: Int = 0,
    val bestDailyStreak: Int = 0,
    val lastDailyDate: String = "",
    val loginStreak: Int = 1,
    val lastLoginDate: String = "",
    val dailyLoginClaimedToday: Boolean = false,
    val completedDates: List<String> = emptyList(),
    val classicUnlocked: Map<String, Int> = mapOf(
        Difficulty.NORMAL.name to 1,
        Difficulty.HARD.name to 1,
        Difficulty.EXPERT.name to 1,
        Difficulty.INSANE.name to 1
    ),
    val levelStars: Map<String, Int> = emptyMap(),
    val levelBestMillis: Map<String, Long> = emptyMap(),
    val eventCompletedStages: Map<String, List<Int>> = emptyMap()
)

@Serializable
data class SaveData(
    val schemaVersion: Int = 1,
    val playerName: String = "Wayfinder",
    val xp: Int = 0,
    val coins: Int = 100,
    val hintsInventory: Int = 5,
    val adsRemoved: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val unlockedThemes: List<ThemeId> = listOf(ThemeId.STUDIO_CLASSIC),
    val unlockedAchievements: List<String> = emptyList(),
    val seenPuzzleHashes: List<String> = emptyList(),
    val missionsDate: String = "",
    val missions: List<MissionState> = emptyList(),
    val settings: PlayerSettings = PlayerSettings(),
    val stats: PlayerStats = PlayerStats(),
    val activeRun: SavedRunState? = null
)

object ProgressionEngine {

    val achievements: List<AchievementDef> = listOf(
        AchievementDef("first_escape", "First Escape", "Complete your first puzzle", 25, "flag"),
        AchievementDef("clean_sweep", "Precision Flow", "Finish a level with zero mistakes", 40, "star"),
        AchievementDef("combo_10", "Chain Reaction", "Clear 10 arrows in a row", 50, "bolt"),
        AchievementDef("ten_cleared", "Rising Tactician", "Complete 10 levels", 60, "layers"),
        AchievementDef("fifty_cleared", "Grid Architect", "Complete 50 levels", 150, "trophy"),
        AchievementDef("hard_master", "Steel Focus", "Clear a Hard puzzle", 60, "shield"),
        AchievementDef("expert_master", "Mastermind", "Clear an Expert puzzle", 100, "brain"),
        AchievementDef("insane_master", "Wayline Legend", "Clear an Insane puzzle", 180, "crown"),
        AchievementDef("daily_3", "Daily Ritual", "Reach a 3-day Daily streak", 75, "calendar"),
        AchievementDef("endless_10", "Unstoppable", "Reach Round 10 in Endless", 90, "infinity"),
        AchievementDef("arrows_250", "Pathfinder", "Clear 250 arrows total", 80, "route"),
        AchievementDef("collector", "Aesthetic Eye", "Unlock 3 visual themes", 70, "palette")
    )

    fun playerLevelFromXp(xp: Int): Int {
        // Gentle accelerating curve: level 1 -> 0 XP, level 2 -> 120 XP, level 3 -> 280 XP...
        var level = 1
        var threshold = 0
        while (true) {
            val needed = 100 + level * 40
            if (xp < threshold + needed) return level
            threshold += needed
            level++
        }
    }

    fun xpProgressInCurrentLevel(xp: Int): Pair<Int, Int> {
        var level = 1
        var threshold = 0
        while (true) {
            val needed = 100 + level * 40
            if (xp < threshold + needed) {
                return (xp - threshold) to needed
            }
            threshold += needed
            level++
        }
    }

    fun generateMissionsForDate(todayIso: String): List<MissionState> = listOf(
        MissionState("d_clear_2", "Solve 2 puzzles today", target = 2, rewardCoins = 35, isWeekly = false),
        MissionState("d_arrows_25", "Clear 25 arrows", target = 25, rewardCoins = 30, isWeekly = false),
        MissionState("d_perfect_1", "Finish 1 puzzle flawlessly", target = 1, rewardCoins = 45, isWeekly = false),
        MissionState("w_clear_12", "Solve 12 puzzles this week", target = 12, rewardCoins = 140, isWeekly = true),
        MissionState("w_hard_3", "Beat 3 Hard+ puzzles", target = 3, rewardCoins = 120, isWeekly = true)
    )

    fun levelKey(difficulty: Difficulty, level: Int): String = "${difficulty.name}:$level"

    fun applyLevelCompletion(
        save: SaveData,
        mode: GameMode,
        difficulty: Difficulty,
        levelNumber: Int,
        arrowsCleared: Int,
        moves: Int,
        mistakes: Int,
        hintsUsed: Int,
        bestCombo: Int,
        elapsedMillis: Long,
        score: Int,
        stars: Int,
        canonicalHash: String,
        todayIso: String,
        yesterdayIso: String,
        eventId: String? = null
    ): Pair<SaveData, List<AchievementDef>> {
        val xpGain = difficulty.xpBase + stars * 20 + (if (mistakes == 0) 25 else 0) +
            (if (mode == GameMode.DAILY) 40 else 0)
        val coinGain = difficulty.coinReward + stars * 8 + (if (mode == GameMode.DAILY) 35 else 0)

        val stats = save.stats
        val newUnlockedClassic = stats.classicUnlocked.toMutableMap()
        val newStars = stats.levelStars.toMutableMap()
        val newBestMillis = stats.levelBestMillis.toMutableMap()
        val newEventStages = stats.eventCompletedStages.toMutableMap()

        if (mode == GameMode.CLASSIC) {
            val currentMax = newUnlockedClassic[difficulty.name] ?: 1
            if (levelNumber >= currentMax) {
                newUnlockedClassic[difficulty.name] = levelNumber + 1
            }
            val key = levelKey(difficulty, levelNumber)
            val prevStars = newStars[key] ?: 0
            if (stars > prevStars) newStars[key] = stars
            val prevTime = newBestMillis[key]
            if (prevTime == null || elapsedMillis < prevTime) {
                newBestMillis[key] = elapsedMillis
            }
        }

        if (mode == GameMode.SPECIAL_EVENT && eventId != null) {
            val list = (newEventStages[eventId] ?: emptyList()).toMutableSet()
            list.add(levelNumber)
            newEventStages[eventId] = list.sorted()
        }

        var dailyCompleted = stats.dailyCompletedCount
        var dailyStreak = stats.dailyStreak
        var bestDailyStreak = stats.bestDailyStreak
        var lastDaily = stats.lastDailyDate
        val completedDates = stats.completedDates.toMutableSet()

        if (mode == GameMode.DAILY && lastDaily != todayIso) {
            dailyCompleted++
            dailyStreak = if (lastDaily == yesterdayIso) dailyStreak + 1 else 1
            if (dailyStreak > bestDailyStreak) bestDailyStreak = dailyStreak
            lastDaily = todayIso
            completedDates.add(todayIso)
        }

        val updatedStats = stats.copy(
            totalLevelsCompleted = stats.totalLevelsCompleted + 1,
            totalArrowsCleared = stats.totalArrowsCleared + arrowsCleared,
            totalMoves = stats.totalMoves + moves,
            totalMistakes = stats.totalMistakes + mistakes,
            perfectLevels = stats.perfectLevels + if (mistakes == 0) 1 else 0,
            bestCombo = maxOf(stats.bestCombo, bestCombo),
            endlessBestRound = if (mode == GameMode.ENDLESS) maxOf(stats.endlessBestRound, levelNumber) else stats.endlessBestRound,
            timeAttackBestScore = if (mode == GameMode.TIME_ATTACK) maxOf(stats.timeAttackBestScore, score) else stats.timeAttackBestScore,
            totalPlayMillis = stats.totalPlayMillis + elapsedMillis,
            dailyCompletedCount = dailyCompleted,
            dailyStreak = dailyStreak,
            bestDailyStreak = bestDailyStreak,
            lastDailyDate = lastDaily,
            completedDates = completedDates.toList().sorted(),
            classicUnlocked = newUnlockedClassic,
            levelStars = newStars,
            levelBestMillis = newBestMillis,
            eventCompletedStages = newEventStages
        )

        val currentMissions = if (save.missionsDate == todayIso && save.missions.isNotEmpty()) {
            save.missions
        } else {
            generateMissionsForDate(todayIso)
        }

        val updatedMissions = currentMissions.map { m ->
            if (m.claimed) m
            else {
                val delta = when (m.id) {
                    "d_clear_2", "w_clear_12" -> 1
                    "d_arrows_25" -> arrowsCleared
                    "d_perfect_1" -> if (mistakes == 0) 1 else 0
                    "w_hard_3" -> if (difficulty.ordinal >= Difficulty.HARD.ordinal) 1 else 0
                    else -> 0
                }
                m.copy(progress = (m.progress + delta).coerceAtMost(m.target))
            }
        }

        val seenHashes = (save.seenPuzzleHashes + canonicalHash).distinct().takeLast(300)

        var nextSave = save.copy(
            xp = save.xp + xpGain,
            coins = save.coins + coinGain,
            seenPuzzleHashes = seenHashes,
            missionsDate = todayIso,
            missions = updatedMissions,
            stats = updatedStats,
            activeRun = null
        )

        val unlockedNow = mutableListOf<AchievementDef>()
        val unlockedSet = nextSave.unlockedAchievements.toMutableSet()
        fun tryUnlock(id: String, condition: Boolean) {
            if (condition && id !in unlockedSet) {
                val def = achievements.firstOrNull { it.id == id } ?: return
                unlockedSet.add(id)
                unlockedNow.add(def)
            }
        }

        tryUnlock("first_escape", updatedStats.totalLevelsCompleted >= 1)
        tryUnlock("clean_sweep", mistakes == 0)
        tryUnlock("combo_10", updatedStats.bestCombo >= 10)
        tryUnlock("ten_cleared", updatedStats.totalLevelsCompleted >= 10)
        tryUnlock("fifty_cleared", updatedStats.totalLevelsCompleted >= 50)
        tryUnlock("hard_master", difficulty == Difficulty.HARD)
        tryUnlock("expert_master", difficulty == Difficulty.EXPERT)
        tryUnlock("insane_master", difficulty == Difficulty.INSANE)
        tryUnlock("daily_3", updatedStats.bestDailyStreak >= 3)
        tryUnlock("endless_10", updatedStats.endlessBestRound >= 10)
        tryUnlock("arrows_250", updatedStats.totalArrowsCleared >= 250)
        tryUnlock("collector", nextSave.unlockedThemes.size >= 3)

        if (unlockedNow.isNotEmpty()) {
            nextSave = nextSave.copy(
                unlockedAchievements = unlockedSet.toList(),
                coins = nextSave.coins + unlockedNow.sumOf { it.rewardCoins }
            )
        }

        return nextSave to unlockedNow
    }
}
