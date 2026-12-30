package com.wayline.arrowescape.ui.screens

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Grid3x3
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wayline.arrowescape.core.model.GameMode
import com.wayline.arrowescape.core.model.HintLevel
import com.wayline.arrowescape.core.progression.SaveData
import com.wayline.arrowescape.ui.board.ArrowBoardCanvas
import com.wayline.arrowescape.ui.board.EscapingArrowAnim
import com.wayline.arrowescape.ui.components.BoardSilhouettePreview
import com.wayline.arrowescape.ui.components.ConfettiOverlay
import com.wayline.arrowescape.ui.components.FloatingActionCircle
import com.wayline.arrowescape.ui.components.HeartsBar
import com.wayline.arrowescape.ui.components.WaylineCard
import com.wayline.arrowescape.ui.theme.LocalWaylinePalette
import com.wayline.arrowescape.viewmodel.GameUiState
import com.wayline.arrowescape.viewmodel.WaylineViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameplayScreen(
    game: GameUiState,
    save: SaveData,
    escapingAnims: List<EscapingArrowAnim>,
    onArrowTap: (Int) -> Unit,
    onArrowHover: (Int?) -> Unit,
    onAnimationTickFinished: (Long) -> Unit,
    onUndo: () -> Unit,
    onRestart: () -> Unit,
    onToggleGuides: () -> Unit,
    onResetZoom: () -> Unit,
    onPause: (Boolean) -> Unit,
    onUseHint: (HintLevel) -> Unit,
    onWatchAdForHint: (Activity?) -> Unit,
    onWatchAdForLife: (Activity?) -> Unit,
    onNextLevel: () -> Unit,
    onShare: () -> Unit,
    onOpenSettings: () -> Unit,
    onExitToMenu: () -> Unit,
    onTryRelax: () -> Unit,
    onConsumeToast: () -> Unit
) {
    val palette = LocalWaylinePalette.current
    val context = LocalContext.current
    val activity = context as? Activity
    var showHintSheet by remember { mutableStateOf(false) }

    LaunchedEffect(game.toastMessage) {
        if (game.toastMessage != null) {
            delay(2200L)
            onConsumeToast()
        }
    }

    // Complete celebration overlay screen
    if (game.isCompleted && game.board != null) {
        LevelCompleteScreen(
            game = game,
            save = save,
            onShare = onShare,
            onNextLevel = onNextLevel,
            onMainMenu = onExitToMenu
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
    ) {
        if (game.isGenerating || game.board == null) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = palette.accent)
                Spacer(Modifier.height(14.dp))
                Text("Crafting verified puzzle…", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            }
            return@Box
        }

        val board = game.board

        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar matching crisp studio minimalism
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { onPause(true) }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Pause", tint = palette.textPrimary)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val headerText = when (board.mode) {
                        GameMode.DAILY -> "Daily Challenge"
                        GameMode.ENDLESS -> "Round ${board.levelNumber}"
                        GameMode.TIME_ATTACK -> "Time Attack ${board.levelNumber}"
                        GameMode.SPECIAL_EVENT -> "Event Stage ${board.levelNumber}"
                        else -> "Level ${board.levelNumber}"
                    }
                    Text(headerText, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    if (save.settings.showTimer || game.remainingTimeMillis != null) {
                        val timerMs = game.remainingTimeMillis ?: game.elapsedMillis
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = if (game.remainingTimeMillis != null && game.remainingTimeMillis < 12000L) palette.danger else palette.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                WaylineViewModel.formatMillis(timerMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (game.remainingTimeMillis != null && game.remainingTimeMillis < 12000L) palette.danger else palette.textSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = palette.textPrimary)
                }
            }

            // Secondary HUD row: Remaining Arrows | Hearts | Difficulty Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.surfaceElevated
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.NearMe, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(14.dp))
                        Text(
                            "${game.remainingCount}",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                HeartsBar(lives = game.lives, maxLives = game.maxLives, infinite = game.infiniteLives)

                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.surfaceElevated
                ) {
                    Text(
                        "${board.difficulty.displayName} · ${board.shape.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Combo chip (only when actively chaining 3+ escapes!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
                contentAlignment = Alignment.Center
            ) {
                if (game.combo >= 3) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            "Flow ×${game.combo}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Main Puzzle Canvas (maximum screen area!)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                ArrowBoardCanvas(
                    board = board,
                    activeArrows = game.activeArrows,
                    escapingAnims = escapingAnims,
                    blockedAnim = game.blockedAnim,
                    hint = game.hint,
                    showGuides = game.showGuides,
                    safeTapPreview = save.settings.safeTapPreview,
                    reducedMotion = save.settings.reducedMotion,
                    zoomResetTrigger = game.zoomResetTrigger,
                    onArrowTap = onArrowTap,
                    onArrowHover = onArrowHover,
                    onAnimationTickFinished = onAnimationTickFinished
                )
            }

            // Bottom ergonomic action row (Thumb zone!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FloatingActionCircle(
                    onClick = onUndo,
                    active = false
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo",
                        tint = if (game.canUndo) palette.textPrimary else palette.textSecondary.copy(alpha = 0.35f)
                    )
                }

                FloatingActionCircle(
                    onClick = { showHintSheet = true },
                    badgeText = if (save.hintsInventory > 0) "${save.hintsInventory}" else null
                ) {
                    Icon(
                        Icons.Rounded.Lightbulb,
                        contentDescription = "Hints",
                        tint = palette.accent
                    )
                }

                // `#` Sightline Guide-Grid toggle button (directly honoring reference screenshot 1!)
                FloatingActionCircle(
                    onClick = onToggleGuides,
                    active = game.showGuides
                ) {
                    Icon(
                        Icons.Rounded.Grid3x3,
                        contentDescription = "Toggle guides",
                        tint = if (game.showGuides) Color.White else palette.textPrimary
                    )
                }

                FloatingActionCircle(onClick = onResetZoom) {
                    Icon(
                        Icons.Rounded.CenterFocusStrong,
                        contentDescription = "Fit board",
                        tint = palette.textPrimary
                    )
                }
            }
        }

        // Toast pill
        game.toastMessage?.let { msg ->
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.textPrimary,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp)
            ) {
                Text(
                    msg,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.background,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // Pause dialog overlay
        if (game.isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.52f)),
                contentAlignment = Alignment.Center
            ) {
                WaylineCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Pause, contentDescription = null, tint = palette.accent, modifier = Modifier.size(36.dp))
                        Text("Paused", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                        Button(
                            onClick = { onPause(false) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
                            Spacer(Modifier.width(6.dp))
                            Text("Resume", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedSecondaryButton("Restart Level", onRestart, Modifier.fillMaxWidth())
                        OutlinedSecondaryButton("Main Menu", onExitToMenu, Modifier.fillMaxWidth())
                    }
                }
            }
        }

        // Out of lives / Time up overlay
        if (game.isFailed || game.isTimeUp) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.58f)),
                contentAlignment = Alignment.Center
            ) {
                WaylineCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            if (game.isTimeUp) "Time's Up!" else "Out of Hearts",
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            "${game.remainingCount} arrows left on the grid. Try again or unwind with Relax mode.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        if (game.isFailed) {
                            Button(
                                onClick = { onWatchAdForLife(activity) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accentSecondary)
                            ) {
                                Text("Watch Ad · +1 Heart", color = Color.White, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        Button(
                            onClick = onRestart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White)
                            Spacer(Modifier.width(6.dp))
                            Text("Restart", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                        TextButton(onClick = onTryRelax) {
                            Text("Play Relax Mode (∞ Lives)", color = palette.textSecondary)
                        }
                    }
                }
            }
        }

        // 3-Tier Hint Bottom Sheet
        if (showHintSheet) {
            ModalBottomSheet(
                onDismissRequest = { showHintSheet = false },
                containerColor = palette.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Assistance", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    Text(
                        "You have ${save.hintsInventory} free hint(s) and ${save.coins} coins.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    HintLevel.entries.forEach { level ->
                        val desc = when (level) {
                            HintLevel.HIGHLIGHT_ARROW -> "Highlights the smartest removable arrow"
                            HintLevel.SHOW_DIRECTION -> "Reveals arrow + clear exit trajectory"
                            HintLevel.REVEAL_SEQUENCE -> "Marks the next 3 ordered moves"
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showHintSheet = false
                                    onUseHint(level)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(level.label, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(desc, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                                }
                                val label = if (save.hintsInventory > 0 && level != HintLevel.REVEAL_SEQUENCE) "1 Hint" else "${level.cost}c"
                                Surface(shape = RoundedCornerShape(50), color = palette.accent) {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                    TextButton(
                        onClick = {
                            showHintSheet = false
                            onWatchAdForHint(activity)
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Optional: Watch Ad for +1 Free Hint", color = palette.accentSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelCompleteScreen(
    game: GameUiState,
    save: SaveData,
    onShare: () -> Unit,
    onNextLevel: () -> Unit,
    onMainMenu: () -> Unit
) {
    val palette = LocalWaylinePalette.current
    val board = game.board ?: return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
    ) {
        ConfettiOverlay(enabled = !save.settings.reducedMotion)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (game.mistakes == 0) "FLAWLESS CLEAR" else "LEVEL COMPLETED",
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
                    color = palette.accent
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    when (board.mode) {
                        GameMode.DAILY -> "Daily Solved!"
                        GameMode.ENDLESS -> "Round ${board.levelNumber}"
                        else -> "Level ${board.levelNumber}"
                    },
                    style = MaterialTheme.typography.displayLarge,
                    color = palette.textPrimary
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 1..3) {
                        Icon(
                            imageVector = if (i <= game.lastStars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = null,
                            tint = if (i <= game.lastStars) Color(0xFFF59E0B) else palette.gridDot,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }

            // Solved puzzle mini silhouette preview card (referencing screenshot 3!)
            BoardSilhouettePreview(
                board = board,
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(240.dp)
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CompletionStat("TIME", WaylineViewModel.formatMillis(game.elapsedMillis))
                    CompletionStat("MOVES", "${game.moves}")
                    CompletionStat("MISTAKES", "${game.mistakes}")
                    CompletionStat("SCORE", "${game.score}")
                }

                if (game.newlyUnlockedAchievements.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.accentSecondary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            "Badge Unlocked: ${game.newlyUnlockedAchievements.joinToString { it.title }}",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accentSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }

                Button(
                    onClick = onNextLevel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) {
                    Text(
                        if (board.mode == GameMode.DAILY) "Continue Classic" else "Next Puzzle",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedSecondaryButton("Main Menu", onMainMenu, Modifier.weight(1f))
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clickable(onClick = onShare),
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surfaceElevated
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Card", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletionStat(label: String, value: String) {
    val palette = LocalWaylinePalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary, fontWeight = FontWeight.ExtraBold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
    }
}
