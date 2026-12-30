package com.wayline.arrowescape.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wayline.arrowescape.core.model.Difficulty
import com.wayline.arrowescape.core.model.GameMode
import com.wayline.arrowescape.core.modes.ModesManager
import com.wayline.arrowescape.core.progression.ProgressionEngine
import com.wayline.arrowescape.core.progression.SaveData
import com.wayline.arrowescape.ui.components.CoinPill
import com.wayline.arrowescape.ui.components.WaylineCard
import com.wayline.arrowescape.ui.components.WaylineLogoMark
import com.wayline.arrowescape.ui.theme.LocalWaylinePalette
import com.wayline.arrowescape.viewmodel.WaylineViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val palette = LocalWaylinePalette.current
    var visible by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (visible) 1f else 0.72f, tween(550), label = "splashScale")
    val alpha by animateFloatAsState(if (visible) 1f else 0f, tween(500), label = "splashAlpha")

    LaunchedEffect(Unit) {
        visible = true
        delay(950L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .scale(scale)
                .alpha(alpha)
        ) {
            WaylineLogoMark(size = 92.dp)
            Spacer(Modifier.height(22.dp))
            Text(
                "WAYLINE",
                style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 6.sp),
                color = palette.textPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "ARROW ESCAPE",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 4.sp),
                color = palette.accent
            )
        }
    }
}

private data class OnboardingPage(val icon: ImageVector, val title: String, val body: String)

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val palette = LocalWaylinePalette.current
    val pages = remember {
        listOf(
            OnboardingPage(
                Icons.Rounded.Extension,
                "Clear the Flow",
                "Tap any unobstructed arrow to glide it cleanly off the board. Every puzzle is solver-verified — zero impossible levels."
            ),
            OnboardingPage(
                Icons.Rounded.ZoomIn,
                "Precision Magnifier",
                "Pinch to zoom dense heart & leaf silhouettes, toggle sightline guides (#), and hold any arrow for a crisp magnified preview."
            ),
            OnboardingPage(
                Icons.Rounded.AutoAwesome,
                "6 Modes, Fair Play",
                "Classic, Daily Challenge, Time Attack, Endless, Relax & Events. 100% offline playable with zero forced mid-game ads."
            )
        )
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(
                "Skip",
                style = MaterialTheme.typography.labelLarge,
                color = palette.textSecondary,
                modifier = Modifier
                    .clickable(onClick = onDone)
                    .padding(8.dp)
            )
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            val p = pages[page]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = palette.accent.copy(alpha = 0.14f),
                    modifier = Modifier.size(116.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(p.icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(54.dp))
                    }
                }
                Spacer(Modifier.height(32.dp))
                Text(
                    p.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    p.body,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, lineHeight = 23.sp),
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(pages.size) { i ->
                val selected = pagerState.currentPage == i
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(if (selected) 26.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (selected) palette.accent else palette.gridDot)
                )
            }
        }

        Spacer(Modifier.height(28.dp))

        Button(
            onClick = {
                if (pagerState.currentPage < pages.lastIndex) {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                } else {
                    onDone()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
        ) {
            Text(
                if (pagerState.currentPage < pages.lastIndex) "Next" else "Start Playing",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
        }
    }
}

@Composable
fun MainMenuScreen(
    save: SaveData,
    hasResumableRun: Boolean,
    onResumeRun: () -> Unit,
    onPlayClassic: () -> Unit,
    onOpenModes: () -> Unit,
    onOpenDaily: () -> Unit,
    onOpenEvents: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenLeaderboards: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenRewards: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LocalWaylinePalette.current
    val playerLvl = ProgressionEngine.playerLevelFromXp(save.xp)
    val (xpIn, xpNeed) = ProgressionEngine.xpProgressInCurrentLevel(save.xp)
    val dailySolvedToday = save.stats.lastDailyDate == ModesManager.todayIso()
    val hasClaimableReward = !save.stats.dailyLoginClaimedToday ||
        save.missions.any { !it.claimed && it.progress >= it.target }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp)
    ) {
        // Top header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenProfile)
                    .padding(end = 8.dp, top = 4.dp, bottom = 4.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.accent.copy(alpha = 0.16f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            "$playerLvl",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.accent,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(save.playerName, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                    LinearProgressIndicator(
                        progress = { (xpIn.toFloat() / xpNeed.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .width(64.dp)
                            .height(4.dp)
                            .clip(CircleShape),
                        color = palette.accent,
                        trackColor = palette.gridDot.copy(alpha = 0.4f)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CoinPill(coins = save.coins, onClick = onOpenRewards)
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = palette.textPrimary)
                }
            }
        }

        // Scrollable center menu
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    WaylineLogoMark(size = 76.dp)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "WAYLINE",
                        style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 5.sp),
                        color = palette.textPrimary
                    )
                    Text(
                        "Clear the flow. Master the grid.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }

            if (hasResumableRun) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = palette.accentSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onResumeRun)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("CONTINUE PUZZLE", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                                val run = save.activeRun
                                Text(
                                    "${run?.board?.mode?.displayName ?: "Classic"} · Level ${run?.board?.levelNumber ?: 1}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onPlayClassic,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("PLAY CLASSIC", style = MaterialTheme.typography.titleLarge, color = Color.White)
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WaylineCard(
                        modifier = Modifier.weight(1f),
                        onClick = onOpenDaily
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = palette.accent)
                                if (save.stats.dailyStreak > 0) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFF97316), modifier = Modifier.size(16.dp))
                                        Text("${save.stats.dailyStreak}d", style = MaterialTheme.typography.labelSmall, color = Color(0xFFF97316), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text("Daily", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(
                                if (dailySolvedToday) "Completed ✓" else "Today's seed",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (dailySolvedToday) palette.success else palette.textSecondary
                            )
                        }
                    }

                    WaylineCard(
                        modifier = Modifier.weight(1f),
                        onClick = onOpenModes
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Icon(Icons.Rounded.Extension, contentDescription = null, tint = palette.accentSecondary)
                            Spacer(Modifier.height(10.dp))
                            Text("Game Modes", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text("6 ways to play", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        }
                    }
                }
            }

            item {
                WaylineCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenEvents
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.accent.copy(alpha = 0.14f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.accent)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Seasonal Events", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text("3 limited-time collections active", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                            }
                        }
                        Text("PLAY", style = MaterialTheme.typography.labelLarge, color = palette.accent)
                    }
                }
            }
        }

        // Bottom dock bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp, top = 6.dp),
            shape = RoundedCornerShape(24.dp),
            color = palette.surface,
            shadowElevation = if (palette.isDark) 0.dp else 3.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                DockItem(Icons.Rounded.Redeem, "Rewards", hasClaimableReward, onOpenRewards)
                DockItem(Icons.Rounded.Palette, "Themes", false, onOpenThemes)
                DockItem(Icons.Rounded.EmojiEvents, "Badges", false, onOpenAchievements)
                DockItem(Icons.Rounded.BarChart, "Stats", false, onOpenStats)
                DockItem(Icons.Rounded.Person, "Rank", false, onOpenLeaderboards)
            }
        }
    }
}

@Composable
private fun DockItem(icon: ImageVector, label: String, dot: Boolean, onClick: () -> Unit) {
    val palette = LocalWaylinePalette.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            Icon(icon, contentDescription = label, tint = palette.textPrimary, modifier = Modifier.size(22.dp))
            if (dot) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(palette.accent, CircleShape)
                        .align(Alignment.TopEnd)
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
    }
}

@Composable
fun GameModesScreen(
    save: SaveData,
    onBack: () -> Unit,
    onSelectMode: (GameMode) -> Unit
) {
    val palette = LocalWaylinePalette.current
    val modes = listOf(
        Triple(GameMode.CLASSIC, Icons.Rounded.Extension, "Normal, Hard, Expert & Insane"),
        Triple(GameMode.DAILY, Icons.Rounded.CalendarMonth, "Streak: ${save.stats.dailyStreak} days · Worldwide seed"),
        Triple(GameMode.TIME_ATTACK, Icons.Rounded.Timer, "Best score: ${save.stats.timeAttackBestScore}"),
        Triple(GameMode.ENDLESS, Icons.Rounded.AllInclusive, "Best round: ${save.stats.endlessBestRound}"),
        Triple(GameMode.RELAX, Icons.Rounded.Spa, "No timer · Infinite lives"),
        Triple(GameMode.SPECIAL_EVENT, Icons.Rounded.AutoAwesome, "Limited-time curated sets")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
    ) {
        TopBackHeader("Game Modes", onBack)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(modes) { (mode, icon, detail) ->
                WaylineCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onSelectMode(mode) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.accent.copy(alpha = 0.14f),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(26.dp))
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mode.displayName, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(detail, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        }
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = palette.accent)
                    }
                }
            }
        }
    }
}

@Composable
fun LevelSelectScreen(
    save: SaveData,
    mode: GameMode,
    onBack: () -> Unit,
    onStartLevel: (Difficulty, Int) -> Unit
) {
    val palette = LocalWaylinePalette.current
    var selectedDiff by remember { mutableStateOf(Difficulty.NORMAL) }
    val unlockedMax = if (mode == GameMode.RELAX) 40 else (save.stats.classicUnlocked[selectedDiff.name] ?: 1)
    val levelList = remember(unlockedMax) { (1..maxOf(30, unlockedMax + 6)).toList() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
    ) {
        TopBackHeader(if (mode == GameMode.RELAX) "Relax Mode" else "Select Level", onBack)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Difficulty.entries.forEach { d ->
                val active = d == selectedDiff
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) palette.accent else palette.surfaceElevated)
                        .clickable { selectedDiff = d }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        d.displayName,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = if (active) Color.White else palette.textPrimary,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(levelList) { lvl ->
                val unlocked = lvl <= unlockedMax
                val key = ProgressionEngine.levelKey(selectedDiff, lvl)
                val stars = save.stats.levelStars[key] ?: 0
                val bestMs = save.stats.levelBestMillis[key]

                Surface(
                    modifier = Modifier
                        .aspectRatio(0.95f)
                        .clip(RoundedCornerShape(18.dp))
                        .then(if (unlocked) Modifier.clickable { onStartLevel(selectedDiff, lvl) } else Modifier),
                    shape = RoundedCornerShape(18.dp),
                    color = if (unlocked) palette.surface else palette.surfaceElevated.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(
                                width = if (lvl == unlockedMax) 2.dp else 1.dp,
                                color = if (lvl == unlockedMax) palette.accent else palette.gridDot.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (!unlocked) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = palette.textSecondary.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
                        } else {
                            Text("$lvl", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                            Row(horizontalArrangement = Arrangement.Center) {
                                for (s in 1..3) {
                                    Icon(
                                        imageVector = if (s <= stars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                        contentDescription = null,
                                        tint = if (s <= stars) Color(0xFFF59E0B) else palette.gridDot,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            if (bestMs != null) {
                                Text(
                                    WaylineViewModel.formatMillis(bestMs),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TopBackHeader(
    title: String,
    onBack: () -> Unit,
    trailing: @Composable (() -> Unit)? = null
) {
    val palette = LocalWaylinePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
        }
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 21.sp),
            color = palette.textPrimary,
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}

@Composable
fun OutlinedSecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalWaylinePalette.current
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
    }
}
