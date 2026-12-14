package com.example.domain.engine

import com.example.domain.model.GameMode
import com.example.domain.model.KhoTeam
import com.example.domain.model.TeamPlayer

object CourtDimensions {
    const val LENGTH = 27.0f
    const val WIDTH = 16.0f
    const val POLE_LEFT_X = 1.5f
    const val POLE_RIGHT_X = 25.5f
    const val CENTRAL_LANE_Y = 8.0f
    const val CENTRAL_LANE_HALF_WIDTH = 0.30f
    const val FREE_ZONE_MARGIN = 0.35f
    const val KHO_RANGE_METERS = 1.85f
    const val TAG_RADIUS_NORMAL = 0.82f
    const val TAG_RADIUS_DIVE = 1.12f
}

enum class CourtHalf {
    TOP,    // y < 8.0f (North)
    BOTTOM  // y > 8.0f (South)
}

enum class MatchPhase {
    PRE_MATCH_COUNTDOWN,
    PLAYING,
    INNINGS_BREAK,
    MATCH_OVER
}

enum class VisualEventType {
    KHO_BURST,
    TAG_BURST,
    POLE_TURN,
    FOUL_ALERT,
    DODGE_PUFF
}

data class VisualEvent(
    val id: Long,
    val type: VisualEventType,
    val x: Float,
    val y: Float,
    val label: String,
    val ageSeconds: Float = 0f,
    val maxAgeSeconds: Float = 1.1f
)

data class SoundEvent(
    val id: Long,
    val type: SoundEventType
)

enum class SoundEventType {
    WHISTLE_START,
    WHISTLE_END,
    WHISTLE_FOUL,
    KHO_CALL,
    TAG_CHEER,
    POLE_TURN,
    DODGE_WHOOSH
}

data class SeatedChaserState(
    val squareIndex: Int,
    val x: Float,
    val y: Float,
    val facingNorth: Boolean,
    val player: TeamPlayer
)

data class ActiveChaserState(
    val player: TeamPlayer,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val facingAngleRad: Float = 0f,
    val stamina: Float = 100f,
    val committedSide: CourtHalf? = CourtHalf.TOP,
    val committedDirectionX: Int = 0, // -1 left, +1 right, 0 unlocked
    val inFreeZone: Boolean = false,
    val isSprinting: Boolean = false,
    val isDiving: Boolean = false,
    val diveTimer: Float = 0f,
    val diveCooldown: Float = 0f,
    val animPhase: Float = 0f
)

data class DefenderState(
    val slotIndex: Int,
    val player: TeamPlayer,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val facingAngleRad: Float = 3.14159f,
    val stamina: Float = 100f,
    val isSprinting: Boolean = false,
    val isDashing: Boolean = false,
    val dashTimer: Float = 0f,
    val dashCooldown: Float = 0f,
    val isOut: Boolean = false,
    val spawnImmunityTimer: Float = 0f,
    val animPhase: Float = 0f
)

data class InningsStats(
    val points: Int = 0,
    val khoCount: Int = 0,
    val foulCount: Int = 0,
    val poleTurns: Int = 0,
    val diveTags: Int = 0
)

data class PlayerControlInput(
    val moveX: Float = 0f, // -1f..1f
    val moveY: Float = 0f, // -1f..1f
    val sprintPressed: Boolean = false,
    val khoPressed: Boolean = false,
    val actionPressed: Boolean = false, // Dive as chaser, Dodge as defender
    val switchDefenderPressed: Boolean = false
)

data class KhoKhoMatchState(
    val mode: GameMode,
    val homeTeam: KhoTeam,
    val awayTeam: KhoTeam,
    val currentInnings: Int = 1, // 1 or 2
    val phase: MatchPhase = MatchPhase.PRE_MATCH_COUNTDOWN,
    val countdownSeconds: Float = 2.5f,
    val timeRemainingSeconds: Float = 180f,
    val inningsDurationSeconds: Float = 180f,
    val playerControlsChaser: Boolean = true,
    val homeScore: Int = 0,
    val awayScore: Int = 0,
    val innings1Stats: InningsStats = InningsStats(),
    val innings2Stats: InningsStats = InningsStats(),
    val activeChaser: ActiveChaserState,
    val seatedChasers: List<SeatedChaserState>,
    val activeDefenders: List<DefenderState>,
    val controlledDefenderIndex: Int = 0,
    val defendersRemainingInBatchQueue: Int = 9,
    val totalDefendersTaggedInInnings: Int = 0,
    val nearestKhoTargetIndex: Int? = null,
    val activeBannerMessage: String? = null,
    val bannerIsFoul: Boolean = false,
    val bannerTimer: Float = 0f,
    val visualEvents: List<VisualEvent> = emptyList(),
    val soundEvents: List<SoundEvent> = emptyList(),
    val isPaused: Boolean = false
) {
    val chasingTeam: KhoTeam
        get() = if ((currentInnings == 1 && playerControlsChaser) ||
            (currentInnings == 2 && !playerControlsChaser)
        ) {
            if (isHomeChasing) homeTeam else awayTeam
        } else {
            if (isHomeChasing) homeTeam else awayTeam
        }

    // Track explicitly via helper based on MatchConfig playerChasesFirst
    val isHomeChasing: Boolean
        get() = homeChasesInnings1 == (currentInnings == 1)

    // Store initial preference inside state via a field? Let's keep it explicit!
    var homeChasesInnings1: Boolean = true
}
