package com.wayline.arrowescape.viewmodel

import android.app.Activity
import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wayline.arrowescape.audio.AudioManager
import com.wayline.arrowescape.audio.HapticsManager
import com.wayline.arrowescape.core.difficulty.DifficultyManager
import com.wayline.arrowescape.core.engine.GameEngine
import com.wayline.arrowescape.core.generator.PuzzleGenerator
import com.wayline.arrowescape.core.model.Arrow
import com.wayline.arrowescape.core.model.BoardShape
import com.wayline.arrowescape.core.model.Difficulty
import com.wayline.arrowescape.core.model.GameMode
import com.wayline.arrowescape.core.model.HintLevel
import com.wayline.arrowescape.core.model.HintResult
import com.wayline.arrowescape.core.model.MoveResult
import com.wayline.arrowescape.core.model.PuzzleBoard
import com.wayline.arrowescape.core.modes.ModesManager
import com.wayline.arrowescape.core.progression.AchievementDef
import com.wayline.arrowescape.core.progression.PlayerSettings
import com.wayline.arrowescape.core.progression.ProgressionEngine
import com.wayline.arrowescape.core.progression.SaveData
import com.wayline.arrowescape.core.progression.ThemeId
import com.wayline.arrowescape.core.solver.PuzzleSolver
import com.wayline.arrowescape.data.SaveManager
import com.wayline.arrowescape.monetization.AdMobMonetizationManager
import com.wayline.arrowescape.monetization.MonetizationManager
import com.wayline.arrowescape.social.OfflineFirstOnlineServices
import com.wayline.arrowescape.social.OnlineServicesProvider
import com.wayline.arrowescape.social.ShareCardGenerator
import com.wayline.arrowescape.social.ShareManager
import com.wayline.arrowescape.ui.board.BlockedArrowAnim
import com.wayline.arrowescape.ui.board.EscapingArrowAnim
import com.wayline.arrowescape.ui.theme.paletteFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class GameUiState(
    val board: PuzzleBoard? = null,
    val activeArrows: List<Arrow> = emptyList(),
    val remainingCount: Int = 0,
    val totalCount: Int = 0,
    val lives: Int = 3,
    val maxLives: Int = 3,
    val infiniteLives: Boolean = false,
    val moves: Int = 0,
    val mistakes: Int = 0,
    val combo: Int = 0,
    val score: Int = 0,
    val hintsUsed: Int = 0,
    val canUndo: Boolean = false,
    val isPaused: Boolean = false,
    val isCompleted: Boolean = false,
    val isFailed: Boolean = false,
    val isTimeUp: Boolean = false,
    val isGenerating: Boolean = false,
    val elapsedMillis: Long = 0L,
    val remainingTimeMillis: Long? = null,
    val showGuides: Boolean = false,
    val hint: HintResult? = null,
    val blockedAnim: BlockedArrowAnim? = null,
    val zoomResetTrigger: Int = 0,
    val lastStars: Int = 0,
    val newlyUnlockedAchievements: List<AchievementDef> = emptyList(),
    val toastMessage: String? = null
)

class WaylineViewModel(application: Application) : AndroidViewModel(application) {

    private val saveManager = SaveManager(application)
    val audioManager = AudioManager(application)
    val hapticsManager = HapticsManager(application)
    val monetization: MonetizationManager = AdMobMonetizationManager(application)
    val onlineServices: OnlineServicesProvider = OfflineFirstOnlineServices()

    private val _save = MutableStateFlow(loadAndRefreshSave())
    val save: StateFlow<SaveData> = _save.asStateFlow()

    private val _game = MutableStateFlow(GameUiState())
    val game: StateFlow<GameUiState> = _game.asStateFlow()

    val escapingAnims = mutableStateListOf<EscapingArrowAnim>()

    private var engine: GameEngine? = null
    private var timerJob: Job? = null

    init {
        audioManager.init()
        audioManager.updateSettings(_save.value.settings)
        hapticsManager.enabled = _save.value.settings.hapticsEnabled
        monetization.initialize()
    }

    private fun loadAndRefreshSave(): SaveData {
        val loaded = saveManager.load()
        val today = ModesManager.todayIso()
        val yesterday = ModesManager.yesterdayIso()
        val stats = loaded.stats
        val newLoginStreak = when (stats.lastLoginDate) {
            today -> stats.loginStreak
            yesterday -> stats.loginStreak + 1
            else -> 1
        }
        val dailyClaimed = if (stats.lastLoginDate == today) stats.dailyLoginClaimedToday else false
        val missions = if (loaded.missionsDate == today && loaded.missions.isNotEmpty()) {
            loaded.missions
        } else {
            ProgressionEngine.generateMissionsForDate(today)
        }
        return loaded.copy(
            missionsDate = today,
            missions = missions,
            stats = stats.copy(
                loginStreak = newLoginStreak,
                lastLoginDate = today,
                dailyLoginClaimedToday = dailyClaimed
            )
        ).also { saveManager.save(it) }
    }

    private fun commitSave(transform: (SaveData) -> SaveData) {
        _save.update { current ->
            val updated = transform(current)
            saveManager.save(updated)
            updated
        }
    }

    fun onAppResumed() = audioManager.onAppResumed()
    fun onAppPaused() {
        audioManager.onAppPaused()
        persistActiveRun()
    }

    fun completeOnboarding() {
        audioManager.playButton()
        commitSave { it.copy(onboardingCompleted = true) }
    }

    fun updateSettings(transform: (PlayerSettings) -> PlayerSettings) {
        commitSave { s ->
            val next = transform(s.settings)
            audioManager.updateSettings(next)
            hapticsManager.enabled = next.hapticsEnabled
            s.copy(settings = next)
        }
    }

    fun updatePlayerName(name: String) {
        val trimmed = name.trim().take(20).ifEmpty { "Wayfinder" }
        commitSave { it.copy(playerName = trimmed) }
    }

    fun selectOrUnlockTheme(themeId: ThemeId) {
        val current = _save.value
        if (themeId in current.unlockedThemes) {
            audioManager.playButton()
            updateSettings { it.copy(selectedTheme = themeId) }
        } else if (current.coins >= themeId.coinCost) {
            audioManager.playAchievement()
            hapticsManager.escape()
            commitSave { s ->
                val newUnlocked = (s.unlockedThemes + themeId).distinct()
                val achUnlocked = if (newUnlocked.size >= 3 && "collector" !in s.unlockedAchievements) {
                    s.unlockedAchievements + "collector"
                } else s.unlockedAchievements
                s.copy(
                    coins = s.coins - themeId.coinCost,
                    unlockedThemes = newUnlocked,
                    unlockedAchievements = achUnlocked,
                    settings = s.settings.copy(selectedTheme = themeId)
                )
            }
            showToast("Unlocked ${themeId.displayName}!")
        } else {
            audioManager.playBlocked()
            showToast("Need ${themeId.coinCost - current.coins} more coins")
        }
    }

    fun claimDailyLoginReward() {
        val s = _save.value
        if (s.stats.dailyLoginClaimedToday) return
        val bonus = 30 + (s.stats.loginStreak.coerceAtMost(7) * 10)
        audioManager.playAchievement()
        commitSave {
            it.copy(
                coins = it.coins + bonus,
                hintsInventory = it.hintsInventory + 1,
                stats = it.stats.copy(dailyLoginClaimedToday = true)
            )
        }
        showToast("+$bonus coins & +1 hint!")
    }

    fun claimMission(missionId: String) {
        val target = _save.value.missions.firstOrNull { it.id == missionId } ?: return
        if (target.claimed || target.progress < target.target) return
        audioManager.playAchievement()
        commitSave { s ->
            s.copy(
                coins = s.coins + target.rewardCoins,
                missions = s.missions.map { if (it.id == missionId) it.copy(claimed = true) else it }
            )
        }
        showToast("+${target.rewardCoins} coins claimed!")
    }

    fun buyHintPack() {
        val cost = 45
        if (_save.value.coins < cost) {
            audioManager.playBlocked()
            showToast("Need ${cost - _save.value.coins} more coins")
            return
        }
        audioManager.playButton()
        commitSave { it.copy(coins = it.coins - cost, hintsInventory = it.hintsInventory + 3) }
        showToast("+3 hints added!")
    }

    fun purchaseRemoveAdsMock() {
        // Production Play Billing hook replaces this toggle after Play Console setup.
        audioManager.playAchievement()
        commitSave { it.copy(adsRemoved = true) }
        showToast("Ads removed (dev toggle · link Play Billing for store)")
    }

    fun exportSave(): String = saveManager.exportSaveJson(_save.value)

    fun importSave(rawJson: String): Boolean {
        val res = saveManager.importSaveJson(rawJson)
        return res.fold(
            onSuccess = { loaded ->
                _save.value = loaded
                audioManager.updateSettings(loaded.settings)
                hapticsManager.enabled = loaded.settings.hapticsEnabled
                showToast("Save imported successfully!")
                true
            },
            onFailure = {
                showToast("Invalid save backup code")
                false
            }
        )
    }

    fun hasResumableRun(): Boolean {
        val run = _save.value.activeRun ?: return false
        return run.removedIds.size < run.board.arrows.size && run.lives > 0
    }

    fun resumeActiveRun(): Boolean {
        val savedRun = _save.value.activeRun ?: return false
        val eng = GameEngine.fromSavedState(savedRun)
        engine = eng
        escapingAnims.clear()
        syncFromEngine(eng, isGenerating = false)
        startTimerLoop()
        return true
    }

    fun startGame(
        mode: GameMode,
        difficulty: Difficulty,
        levelNumber: Int,
        seedOverride: Long? = null,
        eventId: String? = null,
        shapeOverride: BoardShape? = null
    ) {
        timerJob?.cancel()
        escapingAnims.clear()
        _game.value = GameUiState(isGenerating = true)
        viewModelScope.launch {
            val board = withContext(Dispatchers.Default) {
                val seed = seedOverride ?: when (mode) {
                    GameMode.DAILY -> ModesManager.dailySeed()
                    GameMode.SPECIAL_EVENT -> ModesManager.eventSeed(eventId ?: "event", levelNumber)
                    GameMode.ENDLESS -> System.currentTimeMillis() xor (levelNumber.toLong() * 31337L)
                    GameMode.TIME_ATTACK -> DifficultyManager.seedForClassic(difficulty, levelNumber) xor 0xABCDEF1L
                    else -> DifficultyManager.seedForClassic(difficulty, levelNumber)
                }
                val effDifficulty = if (mode == GameMode.ENDLESS) DifficultyManager.difficultyForEndless(levelNumber) else difficulty
                PuzzleGenerator.generate(
                    mode = mode,
                    difficulty = effDifficulty,
                    levelNumber = levelNumber,
                    seed = seed,
                    eventId = eventId,
                    excludeHashes = _save.value.seenPuzzleHashes.toSet(),
                    shapeOverride = shapeOverride
                )
            }
            val eng = GameEngine(board)
            engine = eng
            syncFromEngine(eng, isGenerating = false)
            persistActiveRun()
            startTimerLoop()
        }
    }

    fun startNextLevel() {
        val b = engine?.board ?: return
        when (b.mode) {
            GameMode.CLASSIC, GameMode.RELAX, GameMode.TIME_ATTACK -> startGame(b.mode, b.difficulty, b.levelNumber + 1)
            GameMode.ENDLESS -> startGame(GameMode.ENDLESS, DifficultyManager.difficultyForEndless(b.levelNumber + 1), b.levelNumber + 1)
            GameMode.SPECIAL_EVENT -> startGame(GameMode.SPECIAL_EVENT, b.difficulty, b.levelNumber + 1, eventId = b.eventId)
            GameMode.DAILY -> startGame(GameMode.CLASSIC, Difficulty.NORMAL, _save.value.stats.classicUnlocked[Difficulty.NORMAL.name] ?: 1)
        }
    }

    fun restartLevel() {
        val b = engine?.board ?: return
        audioManager.playButton()
        escapingAnims.clear()
        val eng = GameEngine(b)
        engine = eng
        syncFromEngine(eng, isGenerating = false)
        persistActiveRun()
        startTimerLoop()
    }

    fun togglePause(paused: Boolean) {
        audioManager.playButton()
        _game.update { it.copy(isPaused = paused) }
        if (paused) persistActiveRun()
    }

    fun toggleGuides() {
        audioManager.playButton()
        hapticsManager.tick()
        _game.update { it.copy(showGuides = !it.showGuides) }
    }

    fun resetZoom() {
        audioManager.playButton()
        _game.update { it.copy(zoomResetTrigger = it.zoomResetTrigger + 1) }
    }

    fun onArrowHover(arrowId: Int?) {
        if (arrowId != null && arrowId != lastHoverId) {
            hapticsManager.tick()
            audioManager.playSelect()
        }
        lastHoverId = arrowId
    }
    private var lastHoverId: Int? = null

    fun onArrowTap(arrowId: Int) {
        val eng = engine ?: return
        val g = _game.value
        if (g.isPaused || g.isCompleted || g.isFailed || g.isTimeUp) return

        when (val result = eng.attemptMove(arrowId)) {
            is MoveResult.Escaped -> {
                audioManager.playEscape(result.combo)
                hapticsManager.escape()
                val animDuration = if (_save.value.settings.reducedMotion) 120_000_000L else 420_000_000L
                escapingAnims.add(EscapingArrowAnim(result.arrow, System.nanoTime(), animDuration))

                val updatedHint = if (g.hint?.primaryArrowId == arrowId) null else g.hint
                syncFromEngine(eng, isGenerating = false, keepHint = updatedHint, keepBlocked = null)

                if (result.levelCompleted) {
                    handleLevelCompleted(eng)
                } else {
                    persistActiveRun()
                }
            }
            is MoveResult.Blocked -> {
                audioManager.playBlocked()
                hapticsManager.blocked()
                val blockAnim = BlockedArrowAnim(result.arrow, result.blockInfo, System.nanoTime(), 650_000_000L)
                syncFromEngine(eng, isGenerating = false, keepHint = g.hint, keepBlocked = blockAnim)
                persistActiveRun()
            }
            MoveResult.Invalid -> Unit
        }
    }

    fun undoMove() {
        val eng = engine ?: return
        val restored = eng.undo()
        if (restored != null) {
            audioManager.playButton()
            hapticsManager.tick()
            escapingAnims.removeAll { it.arrow.id == restored.id }
            syncFromEngine(eng, isGenerating = false)
            persistActiveRun()
        }
    }

    fun useHint(level: HintLevel) {
        val eng = engine ?: return
        val s = _save.value
        if (s.hintsInventory <= 0 && s.coins < level.cost) {
            audioManager.playBlocked()
            showToast("Need a hint or ${level.cost} coins")
            return
        }
        val hint = PuzzleSolver.getHint(eng.board.width, eng.board.height, eng.activeArrows, level) ?: return
        audioManager.playHint()
        hapticsManager.tick()
        eng.recordHintUsed()
        commitSave { data ->
            if (level == HintLevel.HIGHLIGHT_ARROW && data.hintsInventory > 0) {
                data.copy(hintsInventory = data.hintsInventory - 1)
            } else if (data.hintsInventory > 0 && level == HintLevel.SHOW_DIRECTION) {
                data.copy(hintsInventory = data.hintsInventory - 1)
            } else {
                data.copy(coins = (data.coins - level.cost).coerceAtLeast(0))
            }
        }
        _game.update { it.copy(hint = hint, hintsUsed = eng.hintsUsed) }
        persistActiveRun()
    }

    fun grantExtraLifeFromAd(activity: Activity?) {
        monetization.showRewardedAd(
            activity = activity,
            reasonLabel = "Extra Life",
            onRewarded = {
                engine?.grantExtraLife(1)
                engine?.let { syncFromEngine(it, isGenerating = false) }
                showToast("+1 life restored!")
                persistActiveRun()
            },
            onUnavailable = {
                // Offline/dev fallback: never trap the player
                showToast("Ad unavailable right now — try Restart or Relax mode")
            }
        )
    }

    fun grantHintFromAd(activity: Activity?) {
        monetization.showRewardedAd(
            activity = activity,
            reasonLabel = "Free Hint",
            onRewarded = {
                commitSave { it.copy(hintsInventory = it.hintsInventory + 1) }
                showToast("+1 hint added!")
            },
            onUnavailable = {
                showToast("Ad unavailable offline")
            }
        )
    }

    fun maybeShowPostLevelInterstitial(activity: Activity?, onDone: () -> Unit) {
        monetization.maybeShowInterstitial(activity, _save.value.adsRemoved, onDone)
    }

    fun shareCurrentResult(context: android.content.Context) {
        val eng = engine ?: return
        val b = eng.board
        val palette = paletteFor(_save.value.settings.selectedTheme, _save.value.settings.colorblindContrast)
        val timeText = formatMillis(eng.elapsedMillis)
        val stars = eng.computeStars()
        val headline = when (b.mode) {
            GameMode.DAILY -> "Daily Solved!"
            GameMode.ENDLESS -> "Round ${b.levelNumber}"
            else -> "Level ${b.levelNumber}"
        }
        val subtitle = "${b.difficulty.displayName} · ${b.shape.displayName} · ${b.arrows.size} arrows"
        val card = ShareCardGenerator.renderResultCard(
            context = context,
            board = b,
            palette = palette,
            headline = headline,
            subtitle = subtitle,
            timeText = timeText,
            moves = eng.moves,
            mistakes = eng.mistakes,
            stars = stars,
            streakDays = _save.value.stats.dailyStreak
        )
        val seedHex = java.lang.Long.toUnsignedString(b.seed, 16).takeLast(8).uppercase()
        val text = "I cleared WAYLINE $headline (${b.difficulty.displayName}) in $timeText with ${eng.mistakes} mistakes! ★".repeat(1) +
            "\nCan you beat Seed #$seedHex? #WAYLINE #ArrowEscape"
        ShareManager.shareTextAndCard(context, text, card)
    }

    fun onAnimationTickFinished(nowNanos: Long) {
        escapingAnims.removeAll { nowNanos - it.startNanos >= it.durationNanos }
        val blk = _game.value.blockedAnim
        if (blk != null && nowNanos - blk.startNanos >= blk.durationNanos) {
            _game.update { it.copy(blockedAnim = null) }
        }
    }

    fun consumeToast() {
        _game.update { it.copy(toastMessage = null) }
    }

    private fun showToast(msg: String) {
        _game.update { it.copy(toastMessage = msg) }
    }

    private fun handleLevelCompleted(eng: GameEngine) {
        timerJob?.cancel()
        val stars = eng.computeStars()
        audioManager.playComplete()
        hapticsManager.complete()
        monetization.recordLevelCompleted()

        val unlockedList = mutableListOf<AchievementDef>()
        commitSave { current ->
            val (next, unlocked) = ProgressionEngine.applyLevelCompletion(
                save = current,
                mode = eng.board.mode,
                difficulty = eng.board.difficulty,
                levelNumber = eng.board.levelNumber,
                arrowsCleared = eng.totalCount,
                moves = eng.moves,
                mistakes = eng.mistakes,
                hintsUsed = eng.hintsUsed,
                bestCombo = eng.bestCombo,
                elapsedMillis = eng.elapsedMillis,
                score = eng.score,
                stars = stars,
                canonicalHash = eng.board.canonicalHash,
                todayIso = ModesManager.todayIso(),
                yesterdayIso = ModesManager.yesterdayIso(),
                eventId = eng.board.eventId
            )
            unlockedList.addAll(unlocked)
            next
        }
        if (unlockedList.isNotEmpty()) {
            audioManager.playAchievement()
        }
        _game.update {
            it.copy(
                isCompleted = true,
                lastStars = stars,
                newlyUnlockedAchievements = unlockedList
            )
        }
    }

    private fun persistActiveRun() {
        val eng = engine ?: return
        if (eng.isCompleted) {
            commitSave { it.copy(activeRun = null) }
        } else {
            commitSave { it.copy(activeRun = eng.toSavedState()) }
        }
    }

    private fun syncFromEngine(
        eng: GameEngine,
        isGenerating: Boolean,
        keepHint: HintResult? = null,
        keepBlocked: BlockedArrowAnim? = null
    ) {
        val limitSec = eng.board.timeLimitSeconds
        val remMs = limitSec?.let { (it * 1000L - eng.elapsedMillis).coerceAtLeast(0L) }
        _game.update { old ->
            GameUiState(
                board = eng.board,
                activeArrows = eng.activeArrows,
                remainingCount = eng.remainingCount,
                totalCount = eng.totalCount,
                lives = eng.lives,
                maxLives = eng.maxLives,
                infiniteLives = eng.infiniteLives,
                moves = eng.moves,
                mistakes = eng.mistakes,
                combo = eng.combo,
                score = eng.score,
                hintsUsed = eng.hintsUsed,
                canUndo = eng.canUndo,
                isPaused = false,
                isCompleted = eng.isCompleted,
                isFailed = eng.isFailed,
                isTimeUp = remMs != null && remMs <= 0L && !eng.isCompleted,
                isGenerating = isGenerating,
                elapsedMillis = eng.elapsedMillis,
                remainingTimeMillis = remMs,
                showGuides = old.showGuides,
                hint = keepHint,
                blockedAnim = keepBlocked,
                zoomResetTrigger = old.zoomResetTrigger,
                lastStars = if (eng.isCompleted) eng.computeStars() else old.lastStars,
                newlyUnlockedAchievements = old.newlyUnlockedAchievements,
                toastMessage = old.toastMessage
            )
        }
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(200L)
                val eng = engine ?: break
                val st = _game.value
                if (st.isPaused || st.isCompleted || st.isFailed || st.isTimeUp) continue
                eng.elapsedMillis += 200L
                val limit = eng.board.timeLimitSeconds?.let { it * 1000L }
                val rem = limit?.let { (it - eng.elapsedMillis).coerceAtLeast(0L) }
                val timedOut = rem != null && rem <= 0L
                _game.update {
                    it.copy(
                        elapsedMillis = eng.elapsedMillis,
                        remainingTimeMillis = rem,
                        isTimeUp = timedOut
                    )
                }
                if (timedOut) {
                    audioManager.playBlocked()
                    hapticsManager.blocked()
                    break
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        persistActiveRun()
        audioManager.release()
    }

    companion object {
        fun formatMillis(ms: Long): String {
            val totalSec = (ms / 1000L).coerceAtLeast(0L)
            val m = totalSec / 60L
            val s = totalSec % 60L
            return "%d:%02d".format(m, s)
        }
    }
}
