package com.wayline.arrowescape.ui.navigation

import android.app.Activity
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.wayline.arrowescape.core.model.Difficulty
import com.wayline.arrowescape.core.model.GameMode
import com.wayline.arrowescape.ui.screens.AchievementsScreen
import com.wayline.arrowescape.ui.screens.DailyChallengeScreen
import com.wayline.arrowescape.ui.screens.EventModeScreen
import com.wayline.arrowescape.ui.screens.GameModesScreen
import com.wayline.arrowescape.ui.screens.GameplayScreen
import com.wayline.arrowescape.ui.screens.LeaderboardsScreen
import com.wayline.arrowescape.ui.screens.LevelSelectScreen
import com.wayline.arrowescape.ui.screens.MainMenuScreen
import com.wayline.arrowescape.ui.screens.OnboardingScreen
import com.wayline.arrowescape.ui.screens.ProfileScreen
import com.wayline.arrowescape.ui.screens.RewardCenterScreen
import com.wayline.arrowescape.ui.screens.SettingsScreen
import com.wayline.arrowescape.ui.screens.SplashScreen
import com.wayline.arrowescape.ui.screens.StatisticsScreen
import com.wayline.arrowescape.ui.screens.ThemesScreen
import com.wayline.arrowescape.ui.theme.LocalWaylinePalette
import com.wayline.arrowescape.viewmodel.WaylineViewModel
import kotlinx.coroutines.delay

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val MENU = "menu"
    const val MODES = "modes"
    const val LEVEL_SELECT = "levels/{mode}"
    const val GAMEPLAY = "gameplay"
    const val DAILY = "daily"
    const val EVENTS = "events"
    const val THEMES = "themes"
    const val ACHIEVEMENTS = "achievements"
    const val LEADERBOARDS = "leaderboards"
    const val STATS = "stats"
    const val REWARDS = "rewards"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"

    fun levelSelect(mode: GameMode) = "levels/${mode.name}"
}

@Composable
fun WaylineNavHost(viewModel: WaylineViewModel) {
    val navController = rememberNavController()
    val save by viewModel.save.collectAsState()
    val game by viewModel.game.collectAsState()
    val context = LocalContext.current
    val activity = context as? Activity
    val palette = LocalWaylinePalette.current

    LaunchedEffect(game.toastMessage) {
        if (game.toastMessage != null) {
            delay(2200L)
            viewModel.consumeToast()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            enterTransition = { fadeIn(tween(220)) },
            exitTransition = { fadeOut(tween(180)) }
        ) {
            composable(Routes.SPLASH) {
                SplashScreen(
                    onFinished = {
                        val dest = if (save.onboardingCompleted) Routes.MENU else Routes.ONBOARDING
                        navController.navigate(dest) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.ONBOARDING) {
                OnboardingScreen(
                    onDone = {
                        viewModel.completeOnboarding()
                        navController.navigate(Routes.MENU) {
                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.MENU) {
                MainMenuScreen(
                    save = save,
                    hasResumableRun = viewModel.hasResumableRun(),
                    onResumeRun = {
                        if (viewModel.resumeActiveRun()) {
                            navController.navigate(Routes.GAMEPLAY)
                        }
                    },
                    onPlayClassic = {
                        navController.navigate(Routes.levelSelect(GameMode.CLASSIC))
                    },
                    onOpenModes = { navController.navigate(Routes.MODES) },
                    onOpenDaily = { navController.navigate(Routes.DAILY) },
                    onOpenEvents = { navController.navigate(Routes.EVENTS) },
                    onOpenThemes = { navController.navigate(Routes.THEMES) },
                    onOpenAchievements = { navController.navigate(Routes.ACHIEVEMENTS) },
                    onOpenLeaderboards = { navController.navigate(Routes.LEADERBOARDS) },
                    onOpenStats = { navController.navigate(Routes.STATS) },
                    onOpenRewards = { navController.navigate(Routes.REWARDS) },
                    onOpenProfile = { navController.navigate(Routes.PROFILE) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                )
            }

            composable(Routes.MODES) {
                GameModesScreen(
                    save = save,
                    onBack = { navController.popBackStack() },
                    onSelectMode = { mode ->
                        when (mode) {
                            GameMode.CLASSIC -> navController.navigate(Routes.levelSelect(GameMode.CLASSIC))
                            GameMode.RELAX -> navController.navigate(Routes.levelSelect(GameMode.RELAX))
                            GameMode.DAILY -> navController.navigate(Routes.DAILY)
                            GameMode.SPECIAL_EVENT -> navController.navigate(Routes.EVENTS)
                            GameMode.TIME_ATTACK -> {
                                viewModel.startGame(GameMode.TIME_ATTACK, Difficulty.NORMAL, 1)
                                navController.navigate(Routes.GAMEPLAY)
                            }
                            GameMode.ENDLESS -> {
                                viewModel.startGame(GameMode.ENDLESS, Difficulty.NORMAL, 1)
                                navController.navigate(Routes.GAMEPLAY)
                            }
                        }
                    }
                )
            }

            composable(
                Routes.LEVEL_SELECT,
                arguments = listOf(navArgument("mode") { type = NavType.StringType })
            ) { entry ->
                val modeName = entry.arguments?.getString("mode") ?: GameMode.CLASSIC.name
                val mode = runCatching { GameMode.valueOf(modeName) }.getOrDefault(GameMode.CLASSIC)
                LevelSelectScreen(
                    save = save,
                    mode = mode,
                    onBack = { navController.popBackStack() },
                    onStartLevel = { diff, lvl ->
                        viewModel.startGame(mode, diff, lvl)
                        navController.navigate(Routes.GAMEPLAY)
                    }
                )
            }

            composable(Routes.GAMEPLAY) {
                GameplayScreen(
                    game = game,
                    save = save,
                    escapingAnims = viewModel.escapingAnims,
                    onArrowTap = viewModel::onArrowTap,
                    onArrowHover = viewModel::onArrowHover,
                    onAnimationTickFinished = viewModel::onAnimationTickFinished,
                    onUndo = viewModel::undoMove,
                    onRestart = viewModel::restartLevel,
                    onToggleGuides = viewModel::toggleGuides,
                    onResetZoom = viewModel::resetZoom,
                    onPause = viewModel::togglePause,
                    onUseHint = viewModel::useHint,
                    onWatchAdForHint = viewModel::grantHintFromAd,
                    onWatchAdForLife = viewModel::grantExtraLifeFromAd,
                    onNextLevel = {
                        viewModel.maybeShowPostLevelInterstitial(activity) {
                            viewModel.startNextLevel()
                        }
                    },
                    onShare = { viewModel.shareCurrentResult(context) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onExitToMenu = {
                        navController.popBackStack(Routes.MENU, inclusive = false)
                    },
                    onTryRelax = {
                        viewModel.startGame(GameMode.RELAX, Difficulty.NORMAL, 1)
                    },
                    onConsumeToast = viewModel::consumeToast
                )
            }

            composable(Routes.DAILY) {
                DailyChallengeScreen(
                    save = save,
                    onBack = { navController.popBackStack() },
                    onPlayToday = {
                        viewModel.startGame(GameMode.DAILY, Difficulty.HARD, com.wayline.arrowescape.core.modes.ModesManager.dayNumber())
                        navController.navigate(Routes.GAMEPLAY)
                    }
                )
            }

            composable(Routes.EVENTS) {
                EventModeScreen(
                    save = save,
                    onBack = { navController.popBackStack() },
                    onStartEventStage = { eventId, diff, stage ->
                        viewModel.startGame(GameMode.SPECIAL_EVENT, diff, stage, eventId = eventId)
                        navController.navigate(Routes.GAMEPLAY)
                    }
                )
            }

            composable(Routes.THEMES) {
                ThemesScreen(
                    save = save,
                    onBack = { navController.popBackStack() },
                    onSelectTheme = viewModel::selectOrUnlockTheme
                )
            }

            composable(Routes.ACHIEVEMENTS) {
                AchievementsScreen(save = save, onBack = { navController.popBackStack() })
            }

            composable(Routes.LEADERBOARDS) {
                LeaderboardsScreen(
                    save = save,
                    onlineServices = viewModel.onlineServices,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.STATS) {
                StatisticsScreen(save = save, onBack = { navController.popBackStack() })
            }

            composable(Routes.REWARDS) {
                RewardCenterScreen(
                    save = save,
                    onBack = { navController.popBackStack() },
                    onClaimDailyLogin = viewModel::claimDailyLoginReward,
                    onClaimMission = viewModel::claimMission,
                    onBuyHintPack = viewModel::buyHintPack,
                    onRemoveAds = viewModel::purchaseRemoveAdsMock
                )
            }

            composable(Routes.PROFILE) {
                ProfileScreen(
                    save = save,
                    onBack = { navController.popBackStack() },
                    onSaveName = viewModel::updatePlayerName,
                    onExportJson = viewModel::exportSave,
                    onImportJson = viewModel::importSave
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    save = save,
                    onBack = { navController.popBackStack() },
                    onUpdateSettings = viewModel::updateSettings
                )
            }
        }

        // Global subtle toast when outside gameplay
        val currentRoute = navController.currentBackStackEntry?.destination?.route
        if (currentRoute != Routes.GAMEPLAY && game.toastMessage != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.textPrimary,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 96.dp)
            ) {
                Text(
                    game.toastMessage.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.background,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    }
}
