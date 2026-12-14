package com.example

import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.Localization
import com.example.domain.model.GameMode
import com.example.ui.KhoKhoViewModel
import com.example.ui.screens.LiveMatchScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MatchSetupScreen
import com.example.ui.screens.PracticeAndRulesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TeamCustomizerScreen
import com.example.ui.theme.KhoKhoTheme

object Routes {
    const val SPLASH = "splash"
    const val MENU = "menu"
    const val MATCH_SETUP = "match_setup"
    const val TEAM_CUSTOMIZER = "team_customizer"
    const val PRACTICE_DRILLS = "practice_drills"
    const val RULES = "rules"
    const val SETTINGS = "settings"
    const val LIVE_MATCH = "live_match"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            KhoKhoTheme {
                KhoKhoApp()
            }
        }
    }
}

@Composable
fun KhoKhoApp(vm: KhoKhoViewModel = viewModel()) {
    val navController = rememberNavController()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val teams by vm.teams.collectAsStateWithLifecycle()
    val homeTeamId by vm.selectedHomeTeamId.collectAsStateWithLifecycle()
    val awayTeamId by vm.selectedAwayTeamId.collectAsStateWithLifecycle()
    val selectedMode by vm.selectedMode.collectAsStateWithLifecycle()
    val durationSec by vm.inningsDurationSeconds.collectAsStateWithLifecycle()
    val playerChasesFirst by vm.playerChasesFirst.collectAsStateWithLifecycle()
    val cameraMode by vm.cameraMode.collectAsStateWithLifecycle()
    val matchState by vm.matchState.collectAsStateWithLifecycle()

    val strings = remember(settings.language) { Localization.strings(settings.language) }

    NavHost(
        navController = navController,
        startDestination = Routes.SPLASH
    ) {
        composable(Routes.SPLASH) {
            SplashScreen(
                strings = strings,
                onFinished = {
                    navController.navigate(Routes.MENU) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.MENU) {
            LockOrientationEffect(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
            MainMenuScreen(
                strings = strings,
                currentLanguage = settings.language,
                onSelectLanguage = vm::setLanguage,
                onPlayClassic = {
                    vm.selectMode(GameMode.CLASSIC)
                    navController.navigate(Routes.MATCH_SETUP)
                },
                onPlayQuick = {
                    vm.selectMode(GameMode.QUICK)
                    navController.navigate(Routes.MATCH_SETUP)
                },
                onOpenPractice = { navController.navigate(Routes.PRACTICE_DRILLS) },
                onOpenTeamBuilder = { navController.navigate(Routes.TEAM_CUSTOMIZER) },
                onOpenRules = { navController.navigate(Routes.RULES) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }

        composable(Routes.MATCH_SETUP) {
            LockOrientationEffect(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
            MatchSetupScreen(
                strings = strings,
                mode = selectedMode,
                teams = teams,
                selectedHomeTeamId = homeTeamId,
                selectedAwayTeamId = awayTeamId,
                inningsDurationSeconds = durationSec,
                difficulty = settings.difficulty,
                playerChasesFirst = playerChasesFirst,
                onSelectHomeTeam = vm::selectHomeTeam,
                onSelectAwayTeam = vm::selectAwayTeam,
                onSelectDuration = vm::setInningsDuration,
                onSelectDifficulty = vm::setDifficulty,
                onSelectChaseFirst = vm::setPlayerChasesFirst,
                onStartMatch = {
                    vm.startMatch()
                    navController.navigate(Routes.LIVE_MATCH)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.TEAM_CUSTOMIZER) {
            LockOrientationEffect(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
            TeamCustomizerScreen(
                strings = strings,
                teams = teams,
                selectedTeamId = homeTeamId,
                onSelectTeam = vm::selectHomeTeam,
                onUpdateTeam = vm::updateTeamCustomization,
                onSwapStarterAndSub = vm::swapStarterAndSub,
                onSetCaptain = vm::setTeamCaptain,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.PRACTICE_DRILLS) {
            LockOrientationEffect(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
            PracticeAndRulesScreen(
                strings = strings,
                showDrillsFirst = true,
                onStartChasingDrill = {
                    vm.startMatch(GameMode.PRACTICE_CHASING)
                    navController.navigate(Routes.LIVE_MATCH)
                },
                onStartDefendingDrill = {
                    vm.startMatch(GameMode.PRACTICE_DEFENDING)
                    navController.navigate(Routes.LIVE_MATCH)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.RULES) {
            LockOrientationEffect(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
            PracticeAndRulesScreen(
                strings = strings,
                showDrillsFirst = false,
                onStartChasingDrill = {
                    vm.startMatch(GameMode.PRACTICE_CHASING)
                    navController.navigate(Routes.LIVE_MATCH)
                },
                onStartDefendingDrill = {
                    vm.startMatch(GameMode.PRACTICE_DEFENDING)
                    navController.navigate(Routes.LIVE_MATCH)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS) {
            LockOrientationEffect(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
            SettingsScreen(
                strings = strings,
                settings = settings,
                onSelectLanguage = vm::setLanguage,
                onSelectDifficulty = vm::setDifficulty,
                onJoystickScaleChange = vm::setJoystickScale,
                onSensitivityChange = vm::setJoystickSensitivity,
                onHapticsChange = vm::setHaptics,
                onSfxVolumeChange = vm::setSfxVolume,
                onVoiceCalloutsChange = vm::setVoiceCallouts,
                onGraphicsQualityChange = vm::setHighQualityGraphics,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.LIVE_MATCH) {
            LockOrientationEffect(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE)
            val liveState = matchState
            if (liveState != null) {
                LiveMatchScreen(
                    strings = strings,
                    state = liveState,
                    settings = settings,
                    cameraMode = cameraMode,
                    onJoystickMove = vm::updateJoystick,
                    onSprintChange = vm::setSprint,
                    onKhoTap = vm::triggerKho,
                    onActionTap = vm::triggerAction,
                    onSwitchDefenderTap = vm::triggerSwitchDefender,
                    onCycleCamera = vm::cycleCameraMode,
                    onTogglePause = { vm.togglePause() },
                    onStartSecondInnings = vm::startSecondInnings,
                    onRestartMatch = vm::restartMatch,
                    onExitToMenu = {
                        vm.stopMatch()
                        navController.popBackStack(Routes.MENU, inclusive = false)
                    }
                )
            }
        }
    }
}

@Composable
private fun LockOrientationEffect(orientation: Int) {
    val context = LocalContext.current
    DisposableEffect(orientation) {
        val activity = context as? Activity
        activity?.requestedOrientation = orientation
        onDispose { }
    }
}
