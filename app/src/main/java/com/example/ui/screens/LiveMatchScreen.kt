package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppStrings
import com.example.domain.engine.KhoKhoMatchState
import com.example.domain.engine.MatchPhase
import com.example.domain.model.CameraMode
import com.example.domain.model.UserSettings
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FoulCrimson
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.StadiumIndigo
import com.example.ui.theme.StaminaAmber
import com.example.ui.theme.TurfEmerald
import com.example.ui.theme.VictoryGold
import kotlin.math.ceil
import kotlin.math.hypot

@Composable
fun LiveMatchScreen(
    strings: AppStrings,
    state: KhoKhoMatchState,
    settings: UserSettings,
    cameraMode: CameraMode,
    onJoystickMove: (Float, Float) -> Unit,
    onSprintChange: (Boolean) -> Unit,
    onKhoTap: () -> Unit,
    onActionTap: () -> Unit,
    onSwitchDefenderTap: () -> Unit,
    onCycleCamera: () -> Unit,
    onTogglePause: () -> Unit,
    onStartSecondInnings: () -> Unit,
    onRestartMatch: () -> Unit,
    onExitToMenu: () -> Unit
) {
    BackHandler {
        if (state.phase == MatchPhase.PLAYING) {
            onTogglePause()
        } else {
            onExitToMenu()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumIndigo)
            .testTag("live_match_screen")
    ) {
        // 1. Live 60FPS Stadium Canvas
        StadiumCanvas(
            state = state,
            cameraMode = cameraMode,
            highQualityGraphics = settings.highQualityGraphics,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Non-Obstructive Broadcast Top HUD
        MatchTopHud(
            strings = strings,
            state = state,
            cameraMode = cameraMode,
            onCycleCamera = onCycleCamera,
            onTogglePause = onTogglePause,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )

        // 3. Transient Event / Foul Banner
        AnimatedVisibility(
            visible = state.activeBannerMessage != null && state.phase == MatchPhase.PLAYING,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        ) {
            Surface(
                color = if (state.bannerIsFoul) FoulCrimson.copy(alpha = 0.92f) else StadiumIndigo.copy(alpha = 0.88f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.5.dp, if (state.bannerIsFoul) ChalkWhite else SaffronGold)
            ) {
                Text(
                    text = state.activeBannerMessage.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    color = ChalkWhite,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }
        }

        // 4. Left Virtual Joystick + Right Action Cluster (only while actively playing)
        if (state.phase == MatchPhase.PLAYING && !state.isPaused) {
            val joystickSizeDp = (128f * settings.joystickScale).dp
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .padding(start = 22.dp, bottom = 18.dp)
            ) {
                VirtualJoystick(
                    sizeDp = joystickSizeDp,
                    onMove = onJoystickMove
                )
            }

            // Right Side Action Buttons
            val controlledStamina = if (state.playerControlsChaser) {
                state.activeChaser.stamina
            } else {
                state.activeDefenders.getOrNull(state.controlledDefenderIndex)?.stamina ?: 100f
            }
            val khoReady = state.playerControlsChaser && state.nearestKhoTargetIndex != null
            val actionCooldownActive = if (state.playerControlsChaser) {
                state.activeChaser.diveCooldown > 0f
            } else {
                (state.activeDefenders.getOrNull(state.controlledDefenderIndex)?.dashCooldown ?: 0f) > 0f
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 22.dp, bottom = 18.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.playerControlsChaser) {
                    // SPRINT hold button
                    HoldControlButton(
                        label = strings.sprint,
                        accentColor = StaminaAmber,
                        staminaProgress = controlledStamina / 100f,
                        sizeDp = 68.dp,
                        testTag = "btn_sprint",
                        onHoldChange = onSprintChange
                    )

                    // DIVE tap button
                    TapControlButton(
                        label = strings.diveAction,
                        accentColor = if (actionCooldownActive) MutedSlate else ElectricCyan,
                        enabled = !actionCooldownActive,
                        sizeDp = 72.dp,
                        testTag = "btn_dive",
                        onTap = onActionTap
                    )

                    // Primary KHO! button
                    TapControlButton(
                        label = strings.khoAction,
                        accentColor = if (khoReady) VictoryGold else SaffronGold.copy(alpha = 0.55f),
                        enabled = true,
                        highlighted = khoReady,
                        sizeDp = 88.dp,
                        testTag = "btn_kho",
                        onTap = onKhoTap
                    )
                } else {
                    // Defending Controls: SWITCH, SPRINT, DODGE
                    TapControlButton(
                        label = strings.switchDefender,
                        accentColor = ChalkWhite,
                        enabled = true,
                        sizeDp = 62.dp,
                        testTag = "btn_switch_defender",
                        onTap = onSwitchDefenderTap
                    )
                    HoldControlButton(
                        label = strings.sprint,
                        accentColor = StaminaAmber,
                        staminaProgress = controlledStamina / 100f,
                        sizeDp = 68.dp,
                        testTag = "btn_sprint",
                        onHoldChange = onSprintChange
                    )
                    TapControlButton(
                        label = strings.dodgeAction,
                        accentColor = if (actionCooldownActive) MutedSlate else ElectricCyan,
                        enabled = !actionCooldownActive,
                        highlighted = !actionCooldownActive,
                        sizeDp = 84.dp,
                        testTag = "btn_dodge",
                        onTap = onActionTap
                    )
                }
            }
        }

        // 5. Pre-Match Countdown Overlay
        if (state.phase == MatchPhase.PRE_MATCH_COUNTDOWN) {
            val sec = ceil(state.countdownSeconds).toInt().coerceAtLeast(1)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(StadiumIndigo.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (state.playerControlsChaser) strings.chasing else strings.defending,
                        style = MaterialTheme.typography.headlineLarge,
                        color = SaffronGold
                    )
                    Text(
                        text = sec.toString(),
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 76.sp),
                        color = ChalkWhite
                    )
                }
            }
        }

        // 6. Pause Menu Overlay
        if (state.isPaused && state.phase == MatchPhase.PLAYING) {
            PauseOverlay(
                strings = strings,
                onResume = onTogglePause,
                onRestart = onRestartMatch,
                onExit = onExitToMenu
            )
        }

        // 7. Innings Break Overlay
        if (state.phase == MatchPhase.INNINGS_BREAK) {
            InningsBreakOverlay(
                strings = strings,
                state = state,
                onStartSecondInnings = onStartSecondInnings
            )
        }

        // 8. Final Match Result Overlay
        if (state.phase == MatchPhase.MATCH_OVER) {
            MatchResultOverlay(
                strings = strings,
                state = state,
                onPlayAgain = onRestartMatch,
                onExitToMenu = onExitToMenu
            )
        }
    }
}

@Composable
private fun MatchTopHud(
    strings: AppStrings,
    state: KhoKhoMatchState,
    cameraMode: CameraMode,
    onCycleCamera: () -> Unit,
    onTogglePause: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalSec = ceil(state.timeRemainingSeconds).toInt().coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    val timerStr = "%02d:%02d".format(mins, secs)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Role & Defenders Counter & Stamina
        Surface(
            color = StadiumIndigo.copy(alpha = 0.84f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ArenaOutline)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = if (state.playerControlsChaser) SaffronGold else ElectricCyan,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (state.playerControlsChaser) strings.chasing else strings.defending,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = StadiumIndigo,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "${strings.defendersLeft}: ${state.defendersRemainingInBatchQueue}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ChalkWhite
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                val stamina = if (state.playerControlsChaser) {
                    state.activeChaser.stamina
                } else {
                    state.activeDefenders.getOrNull(state.controlledDefenderIndex)?.stamina ?: 100f
                }
                LinearProgressIndicator(
                    progress = { (stamina / 100f).coerceIn(0f, 1f) },
                    color = if (stamina > 30f) TurfEmerald else FoulCrimson,
                    trackColor = ArenaSurface,
                    modifier = Modifier
                        .width(136.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
        }

        // Center: Scoreboard + Clock
        Surface(
            color = StadiumIndigo.copy(alpha = 0.88f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, SaffronGold.copy(alpha = 0.7f)),
            modifier = Modifier.testTag("match_scoreboard")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ScoreChip(
                    code = state.homeTeam.shortCode,
                    score = state.homeScore,
                    teamColor = Color(state.homeTeam.primaryColorHex)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${strings.inningsLabel} ${state.currentInnings}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SaffronGold
                    )
                    Text(
                        text = timerStr,
                        style = MaterialTheme.typography.titleLarge,
                        color = ChalkWhite,
                        modifier = Modifier.testTag("match_timer")
                    )
                }
                ScoreChip(
                    code = state.awayTeam.shortCode,
                    score = state.awayScore,
                    teamColor = Color(state.awayTeam.primaryColorHex)
                )
            }
        }

        // Right: Camera Switch + Pause
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                onClick = onCycleCamera,
                color = StadiumIndigo.copy(alpha = 0.84f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ArenaOutline),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("btn_camera_mode")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Camera Angle",
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (cameraMode) {
                            CameraMode.BROADCAST -> strings.cameraBroadcast
                            CameraMode.FOLLOW -> strings.cameraFollow
                            CameraMode.ACTION -> strings.cameraAction
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ChalkWhite
                    )
                }
            }

            Surface(
                color = StadiumIndigo.copy(alpha = 0.84f),
                shape = CircleShape,
                border = BorderStroke(1.dp, ArenaOutline),
                modifier = Modifier.size(48.dp)
            ) {
                IconButton(
                    onClick = onTogglePause,
                    modifier = Modifier.testTag("btn_pause")
                ) {
                    Icon(
                        imageVector = Icons.Default.Pause,
                        contentDescription = strings.pause,
                        tint = ChalkWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreChip(code: String, score: Int, teamColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(color = teamColor, shape = RoundedCornerShape(6.dp)) {
            Text(
                text = code,
                style = MaterialTheme.typography.labelLarge,
                color = ChalkWhite,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
            )
        }
        Text(
            text = score.toString(),
            style = MaterialTheme.typography.headlineMedium,
            color = ChalkWhite
        )
    }
}

@Composable
private fun VirtualJoystick(
    sizeDp: Dp,
    onMove: (Float, Float) -> Unit
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .size(sizeDp)
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = (size.width / 2f) * 0.72f

                    fun updateFromPos(pos: Offset) {
                        val dx = pos.x - center.x
                        val dy = pos.y - center.y
                        val dist = hypot(dx, dy)
                        val clampedDist = dist.coerceAtMost(maxRadius)
                        val scale = if (dist > 0.001f) clampedDist / dist else 0f
                        val cx = dx * scale
                        val cy = dy * scale
                        knobOffset = Offset(cx, cy)
                        onMove((cx / maxRadius).coerceIn(-1f, 1f), (cy / maxRadius).coerceIn(-1f, 1f))
                    }

                    updateFromPos(down.position)
                    while (true) {
                        val event = awaitPointerEvent()
                        val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!pointer.pressed) {
                            break
                        }
                        pointer.consume()
                        updateFromPos(pointer.position)
                    }
                    knobOffset = Offset.Zero
                    onMove(0f, 0f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension / 2f
            drawCircle(
                color = StadiumIndigo.copy(alpha = 0.55f),
                radius = outerR,
                center = center
            )
            drawCircle(
                color = ChalkWhite.copy(alpha = 0.35f),
                radius = outerR - 2f,
                center = center,
                style = Stroke(width = 2.5f)
            )
            val knobCenter = center + knobOffset
            drawCircle(
                color = SaffronGold.copy(alpha = 0.88f),
                radius = outerR * 0.36f,
                center = knobCenter
            )
            drawCircle(
                color = ChalkWhite.copy(alpha = 0.7f),
                radius = outerR * 0.36f,
                center = knobCenter,
                style = Stroke(width = 2f)
            )
        }
    }
}

@Composable
private fun HoldControlButton(
    label: String,
    accentColor: Color,
    staminaProgress: Float,
    sizeDp: Dp,
    testTag: String,
    onHoldChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp)
            .testTag(testTag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onHoldChange(true)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                    }
                    pressed = false
                    onHoldChange(false)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = if (pressed) accentColor else StadiumIndigo.copy(alpha = 0.78f)
            )
            drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = 360f * staminaProgress.coerceIn(0f, 1f),
                useCenter = false,
                style = Stroke(width = 5f)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (pressed) StadiumIndigo else ChalkWhite
        )
    }
}

@Composable
private fun TapControlButton(
    label: String,
    accentColor: Color,
    enabled: Boolean,
    highlighted: Boolean = false,
    sizeDp: Dp,
    testTag: String,
    onTap: () -> Unit
) {
    Surface(
        onClick = { if (enabled) onTap() },
        enabled = enabled,
        color = if (highlighted) accentColor else StadiumIndigo.copy(alpha = 0.85f),
        shape = CircleShape,
        border = BorderStroke(if (highlighted) 3.dp else 2.dp, accentColor),
        modifier = Modifier
            .size(sizeDp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = if (sizeDp >= 80.dp) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = if (highlighted) StadiumIndigo else accentColor
            )
        }
    }
}

@Composable
private fun PauseOverlay(
    strings: AppStrings,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumIndigo.copy(alpha = 0.78f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = ArenaSurface),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, SaffronGold),
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(strings.pause, style = MaterialTheme.typography.headlineLarge, color = ChalkWhite)
                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = StadiumIndigo),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.resume, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onRestart,
                    border = BorderStroke(1.dp, ElectricCyan),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = ElectricCyan)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.restartMatch, color = ElectricCyan)
                }
                OutlinedButton(
                    onClick = onExit,
                    border = BorderStroke(1.dp, FoulCrimson),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(strings.exitToMenu, color = FoulCrimson)
                }
            }
        }
    }
}

@Composable
private fun InningsBreakOverlay(
    strings: AppStrings,
    state: KhoKhoMatchState,
    onStartSecondInnings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumIndigo.copy(alpha = 0.82f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = ArenaSurface),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(2.dp, SaffronGold),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(strings.inningsBreakTitle, style = MaterialTheme.typography.headlineLarge, color = SaffronGold)
                Text(
                    text = "${state.homeTeam.shortCode} ${state.homeScore}  —  ${state.awayScore} ${state.awayTeam.shortCode}",
                    style = MaterialTheme.typography.displayMedium,
                    color = ChalkWhite
                )
                Text(
                    text = strings.switchSidesPrompt,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ElectricCyan
                )
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onStartSecondInnings,
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = StadiumIndigo),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("btn_start_innings_2")
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.startSecondInnings, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun MatchResultOverlay(
    strings: AppStrings,
    state: KhoKhoMatchState,
    onPlayAgain: () -> Unit,
    onExitToMenu: () -> Unit
) {
    val winnerText = when {
        state.homeScore > state.awayScore -> "${state.homeTeam.name} • ${strings.winnerLabel}"
        state.awayScore > state.homeScore -> "${state.awayTeam.name} • ${strings.winnerLabel}"
        else -> strings.drawLabel
    }
    val totalTags = state.innings1Stats.points + state.innings2Stats.points
    val totalKhos = state.innings1Stats.khoCount + state.innings2Stats.khoCount
    val totalTurns = state.innings1Stats.poleTurns + state.innings2Stats.poleTurns
    val totalFouls = state.innings1Stats.foulCount + state.innings2Stats.foulCount

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumIndigo.copy(alpha = 0.85f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = ArenaSurface),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(2.dp, VictoryGold),
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth()
                .padding(20.dp)
                .testTag("match_result_card")
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(strings.matchResultTitle, style = MaterialTheme.typography.titleMedium, color = SaffronGold)
                Text(winnerText, style = MaterialTheme.typography.headlineLarge, color = VictoryGold)
                Text(
                    text = "${state.homeTeam.shortCode} ${state.homeScore}  —  ${state.awayScore} ${state.awayTeam.shortCode}",
                    style = MaterialTheme.typography.displayMedium,
                    color = ChalkWhite
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatColumn(strings.tagsLabel, totalTags.toString())
                    StatColumn(strings.khoCountLabel, totalKhos.toString())
                    StatColumn(strings.poleTurnsLabel, totalTurns.toString())
                    StatColumn(strings.foulsLabel, totalFouls.toString())
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onExitToMenu,
                        border = BorderStroke(1.dp, ArenaOutline),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(strings.exitToMenu, color = ChalkWhite)
                    }
                    Button(
                        onClick = onPlayAgain,
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = StadiumIndigo),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(strings.playAgain, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = ElectricCyan)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
    }
}
