package com.wayline.arrowescape.core.modes

import com.wayline.arrowescape.core.model.Difficulty
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class EventCollection(
    val id: String,
    val title: String,
    val subtitle: String,
    val difficulty: Difficulty,
    val stageCount: Int,
    val bonusCoins: Int,
    val themeHint: String,
    val daysRemaining: Int
)

object ModesManager {

    private val epoch = LocalDate.of(2026, 1, 1)

    fun todayIso(): String = LocalDate.now().toString()

    fun yesterdayIso(): String = LocalDate.now().minusDays(1).toString()

    fun dayNumber(date: LocalDate = LocalDate.now()): Int {
        return ChronoUnit.DAYS.between(epoch, date).toInt().coerceAtLeast(1)
    }

    /**
     * Identical deterministic seed worldwide for any calendar date.
     */
    fun dailySeed(date: LocalDate = LocalDate.now()): Long {
        val code = date.year * 10000L + date.monthValue * 100L + date.dayOfMonth
        return (code * 0x517CC1B727220A95UL.toLong()) xor 0x243F6A8885A308D3L
    }

    fun activeEvents(date: LocalDate = LocalDate.now()): List<EventCollection> {
        val monthDaysLeft = date.lengthOfMonth() - date.dayOfMonth + 1
        return listOf(
            EventCollection(
                id = "solstice_flow_${date.year}_${date.monthValue}",
                title = "Solstice Flow",
                subtitle = "Curated winding labyrinths",
                difficulty = Difficulty.NORMAL,
                stageCount = 6,
                bonusCoins = 120,
                themeHint = "SUNSET",
                daysRemaining = monthDaysLeft
            ),
            EventCollection(
                id = "midnight_circuit_${date.year}_${date.monthValue}",
                title = "Midnight Circuit",
                subtitle = "Deep interlocking neon grids",
                difficulty = Difficulty.HARD,
                stageCount = 6,
                bonusCoins = 200,
                themeHint = "MIDNIGHT_NEON",
                daysRemaining = monthDaysLeft
            ),
            EventCollection(
                id = "zenith_masters_${date.year}_${date.monthValue}",
                title = "Zenith Masters",
                subtitle = "Grandmaster escape trials",
                difficulty = Difficulty.EXPERT,
                stageCount = 5,
                bonusCoins = 320,
                themeHint = "CYBER_GLOW",
                daysRemaining = monthDaysLeft
            )
        )
    }

    fun eventSeed(eventId: String, stage: Int): Long {
        var h = 1125899906842597L
        for (c in eventId) {
            h = 31L * h + c.code
        }
        return h xor (stage.toLong() * 0x9E3779B97F4A7C15UL.toLong())
    }
}
