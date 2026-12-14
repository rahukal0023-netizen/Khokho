package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.KhoSoundEngine
import com.example.data.SettingsRepository
import com.example.data.TeamCatalog
import com.example.domain.engine.KhoKhoEngine
import com.example.domain.engine.KhoKhoMatchState
import com.example.domain.engine.MatchPhase
import com.example.domain.engine.PlayerControlInput
import com.example.domain.model.AiDifficulty
import com.example.domain.model.AppLanguage
import com.example.domain.model.CameraMode
import com.example.domain.model.GameMode
import com.example.domain.model.KhoTeam
import com.example.domain.model.MatchConfig
import com.example.domain.model.UserSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class KhoKhoViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    private val soundEngine = KhoSoundEngine(application)

    val settings: StateFlow<UserSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    private val _teams = MutableStateFlow(TeamCatalog.defaultTeams)
    val teams: StateFlow<List<KhoTeam>> = _teams.asStateFlow()

    private val _selectedHomeTeamId = MutableStateFlow(TeamCatalog.defaultTeams[0].id)
    val selectedHomeTeamId: StateFlow<String> = _selectedHomeTeamId.asStateFlow()

    private val _selectedAwayTeamId = MutableStateFlow(TeamCatalog.defaultTeams[1].id)
    val selectedAwayTeamId: StateFlow<String> = _selectedAwayTeamId.asStateFlow()

    private val _selectedMode = MutableStateFlow(GameMode.CLASSIC)
    val selectedMode: StateFlow<GameMode> = _selectedMode.asStateFlow()

    private val _inningsDurationSeconds = MutableStateFlow(GameMode.CLASSIC.defaultInningsSeconds)
    val inningsDurationSeconds: StateFlow<Int> = _inningsDurationSeconds.asStateFlow()

    private val _playerChasesFirst = MutableStateFlow(true)
    val playerChasesFirst: StateFlow<Boolean> = _playerChasesFirst.asStateFlow()

    private val _cameraMode = MutableStateFlow(CameraMode.BROADCAST)
    val cameraMode: StateFlow<CameraMode> = _cameraMode.asStateFlow()

    private val _matchState = MutableStateFlow<KhoKhoMatchState?>(null)
    val matchState: StateFlow<KhoKhoMatchState?> = _matchState.asStateFlow()

    private var engine: KhoKhoEngine? = null
    private var gameLoopJob: Job? = null

    // Live control state updated by touch/joystick without triggering recomposition on every frame
    @Volatile
    private var liveMoveX: Float = 0f
    @Volatile
    private var liveMoveY: Float = 0f
    @Volatile
    private var liveSprint: Boolean = false
    @Volatile
    private var queuedKhoPress: Boolean = false
    @Volatile
    private var queuedActionPress: Boolean = false
    @Volatile
    private var queuedSwitchPress: Boolean = false

    fun selectMode(mode: GameMode) {
        _selectedMode.value = mode
        _inningsDurationSeconds.value = mode.defaultInningsSeconds
    }

    fun selectHomeTeam(teamId: String) {
        _selectedHomeTeamId.value = teamId
        if (_selectedAwayTeamId.value == teamId) {
            val fallback = _teams.value.firstOrNull { it.id != teamId }?.id
            if (fallback != null) _selectedAwayTeamId.value = fallback
        }
    }

    fun selectAwayTeam(teamId: String) {
        _selectedAwayTeamId.value = teamId
    }

    fun setInningsDuration(seconds: Int) {
        _inningsDurationSeconds.value = seconds
    }

    fun setPlayerChasesFirst(chasesFirst: Boolean) {
        _playerChasesFirst.value = chasesFirst
    }

    fun cycleCameraMode() {
        val entries = CameraMode.entries
        _cameraMode.value = entries[(entries.indexOf(_cameraMode.value) + 1) % entries.size]
    }

    fun updateTeamCustomization(
        teamId: String,
        newName: String,
        primaryColorHex: Long,
        secondaryColorHex: Long
    ) {
        _teams.update { list ->
            list.map { team ->
                if (team.id == teamId) {
                    val cleanName = newName.trim().take(24).ifEmpty { team.name }
                    val shortCode = cleanName.split(" ")
                        .filter { it.isNotBlank() }
                        .take(3)
                        .joinToString("") { it.first().uppercaseChar().toString() }
                        .ifEmpty { team.shortCode }
                    team.copy(
                        name = cleanName,
                        shortCode = shortCode.take(3),
                        primaryColorHex = primaryColorHex,
                        secondaryColorHex = secondaryColorHex
                    )
                } else team
            }
        }
    }

    fun swapStarterAndSub(teamId: String, starterId: String, subId: String) {
        _teams.update { list ->
            list.map { team ->
                if (team.id == teamId &&
                    team.startingIds.contains(starterId) &&
                    team.substituteIds.contains(subId)
                ) {
                    val newStarters = team.startingIds.map { if (it == starterId) subId else it }
                    val newSubs = team.substituteIds.map { if (it == subId) starterId else it }
                    val newCaptain = if (team.captainId == starterId) subId else team.captainId
                    team.copy(
                        startingIds = newStarters,
                        substituteIds = newSubs,
                        captainId = newCaptain
                    )
                } else team
            }
        }
    }

    fun setTeamCaptain(teamId: String, playerId: String) {
        _teams.update { list ->
            list.map { team ->
                if (team.id == teamId && team.startingIds.contains(playerId)) {
                    team.copy(captainId = playerId)
                } else team
            }
        }
    }

    fun startMatch(modeOverride: GameMode? = null) {
        val activeMode = modeOverride ?: _selectedMode.value
        val home = _teams.value.firstOrNull { it.id == _selectedHomeTeamId.value } ?: _teams.value[0]
        val away = _teams.value.firstOrNull { it.id == _selectedAwayTeamId.value } ?: _teams.value[1]
        val duration = if (modeOverride != null) modeOverride.defaultInningsSeconds else _inningsDurationSeconds.value

        val config = MatchConfig(
            mode = activeMode,
            homeTeam = home,
            awayTeam = away,
            inningsDurationSeconds = duration,
            difficulty = settings.value.difficulty,
            playerChasesFirst = _playerChasesFirst.value
        )

        val newEngine = KhoKhoEngine(config)
        engine = newEngine
        resetControls()
        _matchState.value = newEngine.createInitialState()
        startGameLoop()
    }

    fun startSecondInnings() {
        val current = _matchState.value ?: return
        val eng = engine ?: return
        resetControls()
        _matchState.value = eng.startSecondInnings(current)
    }

    fun togglePause(paused: Boolean? = null) {
        _matchState.update { state ->
            state?.copy(isPaused = paused ?: !state.isPaused)?.also {
                it.homeChasesInnings1 = state.homeChasesInnings1
            }
        }
    }

    fun restartMatch() {
        val current = _matchState.value ?: return
        startMatch(current.mode)
    }

    fun stopMatch() {
        gameLoopJob?.cancel()
        gameLoopJob = null
        engine = null
        _matchState.value = null
        resetControls()
    }

    private fun resetControls() {
        liveMoveX = 0f
        liveMoveY = 0f
        liveSprint = false
        queuedKhoPress = false
        queuedActionPress = false
        queuedSwitchPress = false
    }

    fun updateJoystick(x: Float, y: Float) {
        val sens = settings.value.joystickSensitivity
        liveMoveX = (x * sens).coerceIn(-1f, 1f)
        liveMoveY = (y * sens).coerceIn(-1f, 1f)
    }

    fun setSprint(pressed: Boolean) {
        liveSprint = pressed
    }

    fun triggerKho() {
        queuedKhoPress = true
    }

    fun triggerAction() {
        queuedActionPress = true
    }

    fun triggerSwitchDefender() {
        queuedSwitchPress = true
    }

    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            var lastTimeNs = System.nanoTime()
            while (isActive) {
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastTimeNs) / 1_000_000_000f).coerceIn(0.004f, 0.04f)
                lastTimeNs = nowNs

                val eng = engine
                val cur = _matchState.value
                if (eng != null && cur != null && !cur.isPaused &&
                    (cur.phase == MatchPhase.PRE_MATCH_COUNTDOWN || cur.phase == MatchPhase.PLAYING)
                ) {
                    val input = PlayerControlInput(
                        moveX = liveMoveX,
                        moveY = liveMoveY,
                        sprintPressed = liveSprint,
                        khoPressed = queuedKhoPress,
                        actionPressed = queuedActionPress,
                        switchDefenderPressed = queuedSwitchPress
                    )
                    queuedKhoPress = false
                    queuedActionPress = false
                    queuedSwitchPress = false

                    val next = eng.step(cur, dt, input)
                    _matchState.value = next

                    if (next.soundEvents.isNotEmpty()) {
                        val s = settings.value
                        next.soundEvents.forEach { ev ->
                            soundEngine.playEvent(
                                type = ev.type,
                                sfxVolume = s.sfxVolume,
                                voiceEnabled = s.voiceCalloutsEnabled,
                                hapticsEnabled = s.hapticsEnabled
                            )
                        }
                    }
                }
                delay(16L) // ~60 FPS tick
            }
        }
    }

    // Settings updates
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { settingsRepo.updateSettings { it.copy(language = language) } }
    }

    fun setDifficulty(difficulty: AiDifficulty) {
        viewModelScope.launch { settingsRepo.updateSettings { it.copy(difficulty = difficulty) } }
    }

    fun setJoystickScale(scale: Float) {
        viewModelScope.launch { settingsRepo.updateSettings { it.copy(joystickScale = scale) } }
    }

    fun setJoystickSensitivity(sensitivity: Float) {
        viewModelScope.launch { settingsRepo.updateSettings { it.copy(joystickSensitivity = sensitivity) } }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.updateSettings { it.copy(hapticsEnabled = enabled) } }
    }

    fun setSfxVolume(volume: Float) {
        viewModelScope.launch { settingsRepo.updateSettings { it.copy(sfxVolume = volume) } }
    }

    fun setVoiceCallouts(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.updateSettings { it.copy(voiceCalloutsEnabled = enabled) } }
    }

    fun setHighQualityGraphics(highQuality: Boolean) {
        viewModelScope.launch { settingsRepo.updateSettings { it.copy(highQualityGraphics = highQuality) } }
    }

    override fun onCleared() {
        super.onCleared()
        gameLoopJob?.cancel()
        soundEngine.release()
    }
}
