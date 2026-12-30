package com.wayline.arrowescape.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wayline.arrowescape.core.model.Difficulty
import com.wayline.arrowescape.core.modes.ModesManager
import com.wayline.arrowescape.core.progression.PlayerSettings
import com.wayline.arrowescape.core.progression.ProgressionEngine
import com.wayline.arrowescape.core.progression.SaveData
import com.wayline.arrowescape.core.progression.ThemeId
import com.wayline.arrowescape.social.OnlineServicesProvider
import com.wayline.arrowescape.ui.components.CoinPill
import com.wayline.arrowescape.ui.components.WaylineCard
import com.wayline.arrowescape.ui.theme.LocalWaylinePalette
import com.wayline.arrowescape.ui.theme.paletteFor
import com.wayline.arrowescape.viewmodel.WaylineViewModel

@Composable
fun DailyChallengeScreen(
    save: SaveData,
    onBack: () -> Unit,
    onPlayToday: () -> Unit
) {
    val palette = LocalWaylinePalette.current
    val todayIso = ModesManager.todayIso()
    val solvedToday = save.stats.lastDailyDate == todayIso
    val dayNum = ModesManager.dayNumber()
    val seedHex = java.lang.Long.toUnsignedString(ModesManager.dailySeed(), 16).takeLast(8).uppercase()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
    ) {
        TopBackHeader("Daily Challenge", onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            WaylineCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = palette.accent, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Puzzle #$dayNum", style = MaterialTheme.typography.displayLarge, color = palette.textPrimary)
                    Text("$todayIso · Seed #$seedHex", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = onPlayToday,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (solvedToday) palette.success else palette.accent)
                    ) {
                        Text(
                            if (solvedToday) "Replay Today's Seed" else "Play Today's Puzzle",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WaylineCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFF97316))
                        Text("${save.stats.dailyStreak}", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                        Text("Current Streak", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                }
                WaylineCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Color(0xFFF59E0B))
                        Text("${save.stats.bestDailyStreak}", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                        Text("Best Streak", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                }
            }

            WaylineCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Worldwide Determinism", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Every player gets the exact same solver-verified board offline or online. Bonus +40 XP & +35 coins on completion!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun EventModeScreen(
    save: SaveData,
    onBack: () -> Unit,
    onStartEventStage: (String, Difficulty, Int) -> Unit
) {
    val palette = LocalWaylinePalette.current
    val events = remember { ModesManager.activeEvents() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
    ) {
        TopBackHeader("Seasonal Events", onBack)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(events) { ev ->
                val done = save.stats.eventCompletedStages[ev.id].orEmpty()
                WaylineCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.accent)
                                Spacer(Modifier.width(8.dp))
                                Text(ev.title, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                            }
                            Surface(shape = RoundedCornerShape(50), color = palette.surfaceElevated) {
                                Text(
                                    "${ev.daysRemaining}d left",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("${ev.subtitle} · ${ev.difficulty.displayName} · +${ev.bonusCoins}c", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (s in 1..ev.stageCount) {
                                val completed = s in done
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (completed) palette.success else palette.surfaceElevated)
                                        .clickable { onStartEventStage(ev.id, ev.difficulty, s) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "$s",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (completed) Color.White else palette.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ThemesScreen(
    save: SaveData,
    onBack: () -> Unit,
    onSelectTheme: (ThemeId) -> Unit
) {
    val palette = LocalWaylinePalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
    ) {
        TopBackHeader("Themes", onBack, trailing = {
            Box(Modifier.padding(end = 10.dp)) { CoinPill(save.coins) }
        })
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(ThemeId.entries) { tid ->
                val p = paletteFor(tid)
                val unlocked = tid in save.unlockedThemes
                val active = save.settings.selectedTheme == tid
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = p.boardBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (active) 3.dp else 1.dp,
                            color = if (active) palette.accent else palette.gridDot.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(22.dp)
                        )
                        .clickable { onSelectTheme(tid) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Canvas(modifier = Modifier.size(58.dp)) {
                            val w = size.width
                            drawLine(p.arrowColors[0], Offset(8f, 16f), Offset(w - 10f, 16f), strokeWidth = 10f, cap = StrokeCap.Round)
                            drawLine(p.arrowColors[1], Offset(10f, 34f), Offset(w - 16f, 34f), strokeWidth = 10f, cap = StrokeCap.Round)
                            drawLine(p.arrowColors[2], Offset(14f, 50f), Offset(w - 8f, 50f), strokeWidth = 10f, cap = StrokeCap.Round)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tid.displayName, style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                            Text(tid.description, style = MaterialTheme.typography.bodyMedium, color = p.textSecondary)
                        }
                        when {
                            active -> Icon(Icons.Rounded.CheckCircle, contentDescription = "Active", tint = palette.accent)
                            unlocked -> Text("Equip", style = MaterialTheme.typography.labelLarge, color = p.accent)
                            else -> Surface(shape = RoundedCornerShape(50), color = Color(0xFFF59E0B)) {
                                Text("${tid.coinCost}c", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AchievementsScreen(save: SaveData, onBack: () -> Unit) {
    val palette = LocalWaylinePalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
    ) {
        TopBackHeader("Achievements (${save.unlockedAchievements.size}/${ProgressionEngine.achievements.size})", onBack)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(ProgressionEngine.achievements) { ach ->
                val unlocked = ach.id in save.unlockedAchievements
                WaylineCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (unlocked) Color(0xFFF59E0B).copy(alpha = 0.2f) else palette.surfaceElevated,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (unlocked) Color(0xFFF59E0B) else palette.textSecondary.copy(alpha = 0.5f)
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ach.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(ach.description, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        }
                        Text(
                            if (unlocked) "✓" else "+${ach.rewardCoins}c",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (unlocked) palette.success else palette.accent
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LeaderboardsScreen(
    save: SaveData,
    onlineServices: OnlineServicesProvider,
    onBack: () -> Unit
) {
    val palette = LocalWaylinePalette.current
    val entries = remember(save.playerName, save.xp, save.stats.bestDailyStreak) {
        onlineServices.getLocalBenchmarks(save.playerName, save.xp, save.stats.bestDailyStreak)
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
    ) {
        TopBackHeader("Rankings", onBack)
        Text(
            onlineServices.statusLabel,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(entries) { e ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (e.isPlayer) palette.accent.copy(alpha = 0.14f) else palette.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (e.isPlayer) palette.accent else palette.gridDot.copy(alpha = 0.45f),
                            RoundedCornerShape(18.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("#${e.rank}", style = MaterialTheme.typography.titleLarge, color = palette.accent, modifier = Modifier.width(42.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(e.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(e.subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                        Text("${e.score} XP", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun StatisticsScreen(save: SaveData, onBack: () -> Unit) {
    val palette = LocalWaylinePalette.current
    val st = save.stats
    val accuracy = if (st.totalMoves > 0) ((st.totalMoves - st.totalMistakes).coerceAtLeast(0) * 100 / st.totalMoves) else 100
    val rows = listOf(
        "Levels Completed" to "${st.totalLevelsCompleted}",
        "Perfect Clears (0 mistakes)" to "${st.perfectLevels}",
        "Arrows Cleared" to "${st.totalArrowsCleared}",
        "Move Accuracy" to "$accuracy%",
        "Best Flow Combo" to "×${st.bestCombo}",
        "Daily Challenges Solved" to "${st.dailyCompletedCount}",
        "Best Daily Streak" to "${st.bestDailyStreak} days",
        "Endless Best Round" to "Round ${st.endlessBestRound}",
        "Time Attack Best" to "${st.timeAttackBestScore} pts",
        "Total Play Time" to WaylineViewModel.formatMillis(st.totalPlayMillis)
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
    ) {
        TopBackHeader("Statistics", onBack)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(rows) { (label, value) ->
                WaylineCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        Text(value, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun RewardCenterScreen(
    save: SaveData,
    onBack: () -> Unit,
    onClaimDailyLogin: () -> Unit,
    onClaimMission: (String) -> Unit,
    onBuyHintPack: () -> Unit,
    onRemoveAds: () -> Unit
) {
    val palette = LocalWaylinePalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
    ) {
        TopBackHeader("Reward Center", onBack, trailing = {
            Box(Modifier.padding(end = 10.dp)) { CoinPill(save.coins) }
        })
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item {
                WaylineCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Redeem, contentDescription = null, tint = palette.accent)
                                Spacer(Modifier.width(8.dp))
                                Text("Daily Login · Day ${save.stats.loginStreak}", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            }
                            Text("Free coins + 1 bonus hint every day", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        }
                        Button(
                            onClick = onClaimDailyLogin,
                            enabled = !save.stats.dailyLoginClaimedToday,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                        ) {
                            Text(if (save.stats.dailyLoginClaimedToday) "Claimed" else "Claim", color = Color.White)
                        }
                    }
                }
            }

            item {
                Text("Missions", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, modifier = Modifier.padding(top = 6.dp))
            }

            items(save.missions) { m ->
                val ready = !m.claimed && m.progress >= m.target
                WaylineCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text(
                                    "${if (m.isWeekly) "Weekly" else "Daily"} · ${m.progress}/${m.target} · +${m.rewardCoins}c",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                            when {
                                m.claimed -> Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.success)
                                ready -> Button(onClick = { onClaimMission(m.id) }, shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = palette.success)) {
                                    Text("Claim", color = Color.White)
                                }
                                else -> Text("${(m.progress * 100 / m.target.coerceAtLeast(1))}%", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (m.progress.toFloat() / m.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = if (ready || m.claimed) palette.success else palette.accent,
                            trackColor = palette.gridDot.copy(alpha = 0.4f)
                        )
                    }
                }
            }

            item {
                Text("Extras", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, modifier = Modifier.padding(top = 6.dp))
            }

            item {
                WaylineCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Hint Pack (×3)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text("You have ${save.hintsInventory} hints", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        }
                        Button(onClick = onBuyHintPack, shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = palette.accentSecondary)) {
                            Text("45 Coins", color = Color.White)
                        }
                    }
                }
            }

            item {
                WaylineCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Remove Interstitial Ads", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text("One-time fair upgrade · optional Play Billing hook", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        }
                        Button(
                            onClick = onRemoveAds,
                            enabled = !save.adsRemoved,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                        ) {
                            Text(if (save.adsRemoved) "Active" else "Enable", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    save: SaveData,
    onBack: () -> Unit,
    onSaveName: (String) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Boolean
) {
    val palette = LocalWaylinePalette.current
    val clipboard = LocalClipboardManager.current
    var nameInput by remember(save.playerName) { mutableStateOf(save.playerName) }
    var importText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    val level = ProgressionEngine.playerLevelFromXp(save.xp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
    ) {
        TopBackHeader("Profile & Backup", onBack)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item {
                WaylineCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Level $level · ${save.xp} XP", style = MaterialTheme.typography.titleLarge, color = palette.accent)
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { onSaveName(nameInput); status = "Name saved!" },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                        ) {
                            Text("Save Name", color = Color.White)
                        }
                    }
                }
            }
            item {
                WaylineCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Device Transfer Backup", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text("Transfer your offline save to a new phone anytime — no account required.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        OutlinedSecondaryButton("Copy Save Backup Code", {
                            clipboard.setText(AnnotatedString(onExportJson()))
                            status = "Backup code copied to clipboard!"
                        }, Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = importText,
                            onValueChange = { importText = it },
                            label = { Text("Paste Backup JSON") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val ok = onImportJson(importText)
                                status = if (ok) "Progress restored!" else "Invalid backup JSON"
                            },
                            enabled = importText.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accentSecondary)
                        ) {
                            Text("Restore Backup", color = Color.White)
                        }
                        status?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = palette.accentSecondary) }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    save: SaveData,
    onBack: () -> Unit,
    onUpdateSettings: ((PlayerSettings) -> PlayerSettings) -> Unit
) {
    val palette = LocalWaylinePalette.current
    val s = save.settings
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
    ) {
        TopBackHeader("Settings", onBack)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item {
                WaylineCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Audio & Haptics", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        SettingSwitch("Sound Effects", "Harmonic chimes & tactile clicks", s.sfxEnabled) { v -> onUpdateSettings { it.copy(sfxEnabled = v) } }
                        Slider(value = s.sfxVolume, onValueChange = { v -> onUpdateSettings { it.copy(sfxVolume = v) } }, enabled = s.sfxEnabled)
                        SettingSwitch("Ambient Music", "Never interrupts Spotify/podcasts", s.musicEnabled) { v -> onUpdateSettings { it.copy(musicEnabled = v) } }
                        Slider(value = s.musicVolume, onValueChange = { v -> onUpdateSettings { it.copy(musicVolume = v) } }, enabled = s.musicEnabled)
                        SettingSwitch("Haptic Feedback", "Crisp tactile vibrations", s.hapticsEnabled) { v -> onUpdateSettings { it.copy(hapticsEnabled = v) } }
                    }
                }
            }
            item {
                WaylineCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Gameplay & Accessibility", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        SettingSwitch("Precision Magnifier Loupe", "Hold & slide on dense boards to prevent mis-taps", s.safeTapPreview) { v -> onUpdateSettings { it.copy(safeTapPreview = v) } }
                        SettingSwitch("Show Level Timer", "Display stopwatch & save personal bests", s.showTimer) { v -> onUpdateSettings { it.copy(showTimer = v) } }
                        SettingSwitch("Colorblind High Contrast", "Okabe-Ito maximally distinct arrow palette", s.colorblindContrast) { v -> onUpdateSettings { it.copy(colorblindContrast = v) } }
                        SettingSwitch("Reduced Motion", "Shorter animations & disables confetti/shake", s.reducedMotion) { v -> onUpdateSettings { it.copy(reducedMotion = v) } }
                    }
                }
            }
            item {
                Text(
                    "WAYLINE: Arrow Escape v1.0.0 · 100% Offline Core · Built for 60–120 FPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingSwitch(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = LocalWaylinePalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
