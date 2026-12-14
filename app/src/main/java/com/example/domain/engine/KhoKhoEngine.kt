package com.example.domain.engine

import com.example.domain.model.AiDifficulty
import com.example.domain.model.GameMode
import com.example.domain.model.KhoTeam
import com.example.domain.model.MatchConfig
import com.example.domain.model.TeamPlayer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class KhoKhoEngine(private val config: MatchConfig) {

    private var eventCounter = 1L
    private var foulCooldownTimer = 0f
    private var wrongDirectionHoldTimer = 0f
    private var laneCrossHoldTimer = 0f
    private var aiKhoCooldown = 0f
    private var nextDefenderQueueIdx = 0
    private var defenderSquad: List<TeamPlayer> = emptyList()

    private val aiDifficultyFactor: Float
        get() = when (config.difficulty) {
            AiDifficulty.BEGINNER -> 0.78f
            AiDifficulty.INTERMEDIATE -> 0.95f
            AiDifficulty.ADVANCED -> 1.10f
        }

    fun createInitialState(): KhoKhoMatchState {
        return buildInningsState(
            innings = 1,
            homeScore = 0,
            awayScore = 0,
            innings1Stats = InningsStats(),
            innings2Stats = InningsStats()
        )
    }

    fun startSecondInnings(previous: KhoKhoMatchState): KhoKhoMatchState {
        return buildInningsState(
            innings = 2,
            homeScore = previous.homeScore,
            awayScore = previous.awayScore,
            innings1Stats = previous.innings1Stats,
            innings2Stats = InningsStats()
        )
    }

    private fun buildInningsState(
        innings: Int,
        homeScore: Int,
        awayScore: Int,
        innings1Stats: InningsStats,
        innings2Stats: InningsStats
    ): KhoKhoMatchState {
        foulCooldownTimer = 0f
        wrongDirectionHoldTimer = 0f
        laneCrossHoldTimer = 0f
        aiKhoCooldown = 0.6f

        val homeChases = if (innings == 1) config.playerChasesFirst else !config.playerChasesFirst
        val chasingTeam = if (homeChases) config.homeTeam else config.awayTeam
        val defendingTeam = if (homeChases) config.awayTeam else config.homeTeam

        val playerControlsChaser = when (config.mode) {
            GameMode.PRACTICE_CHASING -> true
            GameMode.PRACTICE_DEFENDING -> false
            else -> homeChases
        }

        val count = config.mode.activePlayersPerTeam
        val chasingLineup = chasingTeam.startingLineup(count)
        defenderSquad = defendingTeam.startingLineup(count)
        nextDefenderQueueIdx = 0

        val seatedCount = (count - 1).coerceAtLeast(4)
        val spanStart = 4.05f
        val spanEnd = 22.95f
        val step = if (seatedCount > 1) (spanEnd - spanStart) / (seatedCount - 1) else 0f

        val seated = (0 until seatedCount).map { idx ->
            SeatedChaserState(
                squareIndex = idx,
                x = spanStart + idx * step,
                y = CourtDimensions.CENTRAL_LANE_Y,
                facingNorth = (idx % 2 == 0),
                player = chasingLineup[idx + 1]
            )
        }

        val starterChaser = ActiveChaserState(
            player = chasingLineup[0],
            x = CourtDimensions.POLE_LEFT_X + 0.35f,
            y = CourtDimensions.CENTRAL_LANE_Y - 1.2f,
            facingAngleRad = 0f,
            stamina = 100f,
            committedSide = CourtHalf.TOP,
            committedDirectionX = 1,
            inFreeZone = false
        )

        val initialDefenders = spawnNextDefenderBatch()

        val state = KhoKhoMatchState(
            mode = config.mode,
            homeTeam = config.homeTeam,
            awayTeam = config.awayTeam,
            currentInnings = innings,
            phase = MatchPhase.PRE_MATCH_COUNTDOWN,
            countdownSeconds = 2.0f,
            timeRemainingSeconds = config.inningsDurationSeconds.toFloat(),
            inningsDurationSeconds = config.inningsDurationSeconds.toFloat(),
            playerControlsChaser = playerControlsChaser,
            homeScore = homeScore,
            awayScore = awayScore,
            innings1Stats = innings1Stats,
            innings2Stats = innings2Stats,
            activeChaser = starterChaser,
            seatedChasers = seated,
            activeDefenders = initialDefenders,
            controlledDefenderIndex = 0,
            defendersRemainingInBatchQueue = defenderSquad.size,
            totalDefendersTaggedInInnings = 0
        )
        state.homeChasesInnings1 = config.playerChasesFirst
        return state
    }

    private fun spawnNextDefenderBatch(): List<DefenderState> {
        val batchSize = 3.coerceAtMost(defenderSquad.size)
        val spawnSpots = listOf(
            Pair(14.0f, 3.2f),
            Pair(19.5f, 12.6f),
            Pair(9.2f, 12.2f)
        )
        val batch = (0 until batchSize).map { slot ->
            val player = defenderSquad[nextDefenderQueueIdx % defenderSquad.size]
            nextDefenderQueueIdx++
            val spot = spawnSpots[slot % spawnSpots.size]
            DefenderState(
                slotIndex = slot,
                player = player,
                x = spot.first,
                y = spot.second,
                facingAngleRad = PI.toFloat(),
                stamina = 100f,
                isOut = false,
                spawnImmunityTimer = 1.0f
            )
        }
        return batch
    }

    fun step(state: KhoKhoMatchState, dtRaw: Float, input: PlayerControlInput): KhoKhoMatchState {
        if (state.isPaused) return state
        val dt = dtRaw.coerceIn(0.001f, 0.05f)

        val soundQueue = mutableListOf<SoundEvent>()
        val agedVisuals = state.visualEvents
            .map { it.copy(ageSeconds = it.ageSeconds + dt) }
            .filter { it.ageSeconds < it.maxAgeSeconds }
            .toMutableList()

        if (foulCooldownTimer > 0f) foulCooldownTimer = (foulCooldownTimer - dt).coerceAtLeast(0f)
        if (aiKhoCooldown > 0f) aiKhoCooldown = (aiKhoCooldown - dt).coerceAtLeast(0f)

        val bannerTimer = (state.bannerTimer - dt).coerceAtLeast(0f)
        val bannerMessage = if (bannerTimer > 0f) state.activeBannerMessage else null

        if (state.phase == MatchPhase.INNINGS_BREAK || state.phase == MatchPhase.MATCH_OVER) {
            return state.copy(
                visualEvents = agedVisuals,
                soundEvents = emptyList(),
                activeBannerMessage = bannerMessage,
                bannerTimer = bannerTimer
            )
        }

        if (state.phase == MatchPhase.PRE_MATCH_COUNTDOWN) {
            val nextCountdown = state.countdownSeconds - dt
            return if (nextCountdown <= 0f) {
                soundQueue.add(SoundEvent(eventCounter++, SoundEventType.WHISTLE_START))
                state.copy(
                    phase = MatchPhase.PLAYING,
                    countdownSeconds = 0f,
                    visualEvents = agedVisuals,
                    soundEvents = soundQueue
                ).also { it.homeChasesInnings1 = state.homeChasesInnings1 }
            } else {
                state.copy(
                    countdownSeconds = nextCountdown,
                    visualEvents = agedVisuals,
                    soundEvents = emptyList()
                ).also { it.homeChasesInnings1 = state.homeChasesInnings1 }
            }
        }

        // Playing phase
        var currentState = state.copy(
            visualEvents = agedVisuals,
            soundEvents = emptyList(),
            activeBannerMessage = bannerMessage,
            bannerTimer = bannerTimer
        ).also { it.homeChasesInnings1 = state.homeChasesInnings1 }

        // Handle Switch Defender request
        var controlledDefIdx = currentState.controlledDefenderIndex
        if (!currentState.playerControlsChaser && input.switchDefenderPressed) {
            val aliveIndices = currentState.activeDefenders.mapIndexedNotNull { idx, d ->
                if (!d.isOut) idx else null
            }
            if (aliveIndices.isNotEmpty()) {
                val pos = aliveIndices.indexOf(controlledDefIdx)
                controlledDefIdx = aliveIndices[(pos + 1) % aliveIndices.size]
            }
        }

        // Compute chaser input (either human or AI)
        val chaserInput = if (currentState.playerControlsChaser) {
            input
        } else {
            computeAiChaserInput(currentState)
        }

        // Step active chaser & check Kho / pole turn / fouls
        val chaserStepResult = stepActiveChaser(
            state = currentState,
            dt = dt,
            input = chaserInput,
            agedVisuals = agedVisuals,
            soundQueue = soundQueue
        )
        var chaser = chaserStepResult.chaser
        var seated = chaserStepResult.seated
        var currentStats = chaserStepResult.stats
        var nextBanner = chaserStepResult.bannerMessage ?: bannerMessage
        var nextBannerIsFoul = if (chaserStepResult.bannerMessage != null) chaserStepResult.bannerIsFoul else currentState.bannerIsFoul
        var nextBannerTimer = if (chaserStepResult.bannerMessage != null) 1.8f else bannerTimer

        // Step defenders (one controlled by human if defending, others AI)
        val updatedDefenders = currentState.activeDefenders.mapIndexed { idx, def ->
            if (def.isOut) {
                def
            } else {
                val defInput = if (!currentState.playerControlsChaser && idx == controlledDefIdx) {
                    input
                } else {
                    computeAiDefenderInput(def, chaser, currentState)
                }
                stepDefender(def, dt, defInput, agedVisuals, soundQueue)
            }
        }.toMutableList()

        // Tag Detection
        var homeScore = currentState.homeScore
        var awayScore = currentState.awayScore
        var totalTagged = currentState.totalDefendersTaggedInInnings

        val tagRadius = if (chaser.isDiving) CourtDimensions.TAG_RADIUS_DIVE else CourtDimensions.TAG_RADIUS_NORMAL
        val chaserLegalToTag = chaser.inFreeZone ||
            chaser.committedSide == null ||
            (chaser.committedSide == CourtHalf.TOP && chaser.y <= CourtDimensions.CENTRAL_LANE_Y + 0.15f) ||
            (chaser.committedSide == CourtHalf.BOTTOM && chaser.y >= CourtDimensions.CENTRAL_LANE_Y - 0.15f)

        if (chaserLegalToTag) {
            for (i in updatedDefenders.indices) {
                val def = updatedDefenders[i]
                if (!def.isOut && def.spawnImmunityTimer <= 0f) {
                    val dist = hypot(chaser.x - def.x, chaser.y - def.y)
                    if (dist <= tagRadius) {
                        updatedDefenders[i] = def.copy(isOut = true, vx = 0f, vy = 0f)
                        totalTagged += 1
                        if (currentState.isHomeChasing) homeScore += 1 else awayScore += 1
                        currentStats = currentStats.copy(
                            points = currentStats.points + 1,
                            diveTags = currentStats.diveTags + if (chaser.isDiving) 1 else 0
                        )
                        agedVisuals.add(
                            VisualEvent(
                                id = eventCounter++,
                                type = VisualEventType.TAG_BURST,
                                x = def.x,
                                y = def.y,
                                label = "+1 OUT!"
                            )
                        )
                        soundQueue.add(SoundEvent(eventCounter++, SoundEventType.TAG_CHEER))
                        nextBanner = "OUT! +1 PT (${def.player.name.substringBefore(' ')})"
                        nextBannerIsFoul = false
                        nextBannerTimer = 1.4f
                    }
                }
            }
        }

        // Check if all 3 active defenders in batch are out -> spawn next batch of 3
        val anyAlive = updatedDefenders.any { !it.isOut }
        val finalDefenders = if (!anyAlive) {
            spawnNextDefenderBatch()
        } else {
            updatedDefenders
        }

        // Ensure controlled defender index points to an alive defender
        if (!currentState.playerControlsChaser && finalDefenders.getOrNull(controlledDefIdx)?.isOut != false) {
            controlledDefIdx = finalDefenders.indexOfFirst { !it.isOut }.coerceAtLeast(0)
        }

        val nearestKhoIdx = findBestKhoTargetIndex(chaser, seated)

        // Clock & Phase transitions
        val nextTime = (currentState.timeRemainingSeconds - dt).coerceAtLeast(0f)
        val nextPhase = if (nextTime <= 0f) {
            soundQueue.add(SoundEvent(eventCounter++, SoundEventType.WHISTLE_END))
            when {
                currentState.mode == GameMode.PRACTICE_CHASING ||
                    currentState.mode == GameMode.PRACTICE_DEFENDING -> MatchPhase.MATCH_OVER
                currentState.currentInnings == 1 -> MatchPhase.INNINGS_BREAK
                else -> MatchPhase.MATCH_OVER
            }
        } else {
            MatchPhase.PLAYING
        }

        val innings1 = if (currentState.currentInnings == 1) currentStats else currentState.innings1Stats
        val innings2 = if (currentState.currentInnings == 2) currentStats else currentState.innings2Stats

        val squadSize = defenderSquad.size.coerceAtLeast(1)
        val remainingInSquad = squadSize - (totalTagged % squadSize)

        return currentState.copy(
            phase = nextPhase,
            timeRemainingSeconds = nextTime,
            homeScore = homeScore,
            awayScore = awayScore,
            innings1Stats = innings1,
            innings2Stats = innings2,
            activeChaser = chaser,
            seatedChasers = seated,
            activeDefenders = finalDefenders,
            controlledDefenderIndex = controlledDefIdx,
            defendersRemainingInBatchQueue = remainingInSquad,
            totalDefendersTaggedInInnings = totalTagged,
            nearestKhoTargetIndex = nearestKhoIdx,
            activeBannerMessage = nextBanner,
            bannerIsFoul = nextBannerIsFoul,
            bannerTimer = nextBannerTimer,
            visualEvents = agedVisuals,
            soundEvents = soundQueue
        ).also { it.homeChasesInnings1 = currentState.homeChasesInnings1 }
    }

    private data class ChaserStepResult(
        val chaser: ActiveChaserState,
        val seated: List<SeatedChaserState>,
        val stats: InningsStats,
        val bannerMessage: String? = null,
        val bannerIsFoul: Boolean = false
    )

    private fun stepActiveChaser(
        state: KhoKhoMatchState,
        dt: Float,
        input: PlayerControlInput,
        agedVisuals: MutableList<VisualEvent>,
        soundQueue: MutableList<SoundEvent>
    ): ChaserStepResult {
        var chaser = state.activeChaser
        var seated = state.seatedChasers
        var stats = if (state.currentInnings == 1) state.innings1Stats else state.innings2Stats
        var bannerMsg: String? = null
        var bannerFoul = false

        // 1. Check KHO action first
        if (input.khoPressed) {
            val targetIdx = findBestKhoTargetIndex(chaser, seated)
            if (targetIdx != null) {
                val targetSeat = seated[targetIdx]
                val oldChaserPlayer = chaser.player
                val newSide = if (targetSeat.facingNorth) CourtHalf.TOP else CourtHalf.BOTTOM
                val newY = if (targetSeat.facingNorth) {
                    CourtDimensions.CENTRAL_LANE_Y - 0.65f
                } else {
                    CourtDimensions.CENTRAL_LANE_Y + 0.65f
                }

                // Swap active chaser and seated teammate
                seated = seated.mapIndexed { idx, seat ->
                    if (idx == targetIdx) seat.copy(player = oldChaserPlayer) else seat
                }
                chaser = ActiveChaserState(
                    player = targetSeat.player,
                    x = targetSeat.x,
                    y = newY,
                    vx = 0f,
                    vy = if (targetSeat.facingNorth) -4.2f else 4.2f,
                    facingAngleRad = if (targetSeat.facingNorth) (-PI / 2).toFloat() else (PI / 2).toFloat(),
                    stamina = 100f,
                    committedSide = newSide,
                    committedDirectionX = 0, // Free to go left or right after Kho!
                    inFreeZone = false,
                    isSprinting = false,
                    isDiving = false,
                    diveTimer = 0f,
                    diveCooldown = 0f,
                    animPhase = 0f
                )
                stats = stats.copy(khoCount = stats.khoCount + 1)
                wrongDirectionHoldTimer = 0f
                laneCrossHoldTimer = 0f
                agedVisuals.add(
                    VisualEvent(
                        id = eventCounter++,
                        type = VisualEventType.KHO_BURST,
                        x = targetSeat.x,
                        y = targetSeat.y,
                        label = "KHO!"
                    )
                )
                soundQueue.add(SoundEvent(eventCounter++, SoundEventType.KHO_CALL))
                return ChaserStepResult(chaser, seated, stats, "KHO!", false)
            } else if (state.playerControlsChaser && foulCooldownTimer <= 0f) {
                bannerMsg = "Move behind a seated teammate to give KHO!"
                bannerFoul = false
                foulCooldownTimer = 1.2f
            }
        }

        // 2. Update Dive timers
        var isDiving = chaser.isDiving
        var diveTimer = (chaser.diveTimer - dt).coerceAtLeast(0f)
        var diveCooldown = (chaser.diveCooldown - dt).coerceAtLeast(0f)
        if (isDiving && diveTimer <= 0f) {
            isDiving = false
        }

        if (input.actionPressed && !isDiving && diveCooldown <= 0f && chaser.stamina >= 18f) {
            isDiving = true
            diveTimer = 0.30f
            diveCooldown = 0.75f
            chaser = chaser.copy(stamina = (chaser.stamina - 20f).coerceAtLeast(0f))
            soundQueue.add(SoundEvent(eventCounter++, SoundEventType.DODGE_WHOOSH))
            agedVisuals.add(
                VisualEvent(
                    id = eventCounter++,
                    type = VisualEventType.DODGE_PUFF,
                    x = chaser.x,
                    y = chaser.y,
                    label = "",
                    maxAgeSeconds = 0.5f
                )
            )
        }

        // 3. Movement & Stamina
        val speedAttr = chaser.player.attributes.speed
        val chaseAttr = chaser.player.attributes.chasing
        val baseMaxSpeed = 6.2f + (speedAttr - 70) * 0.055f + (chaseAttr - 70) * 0.025f
        val wantsSprint = input.sprintPressed && chaser.stamina > 4f
        val effectiveSpeed = when {
            isDiving -> baseMaxSpeed * 1.68f
            wantsSprint -> baseMaxSpeed * 1.28f
            else -> baseMaxSpeed
        }

        val nextStamina = when {
            isDiving -> chaser.stamina
            wantsSprint && (abs(input.moveX) > 0.1f || abs(input.moveY) > 0.1f) ->
                (chaser.stamina - 22f * dt).coerceAtLeast(0f)
            else -> (chaser.stamina + 14f * dt).coerceAtMost(100f)
        }

        var desiredVx: Float
        var desiredVy: Float
        if (isDiving) {
            desiredVx = cos(chaser.facingAngleRad) * effectiveSpeed
            desiredVy = sin(chaser.facingAngleRad) * effectiveSpeed
        } else {
            val mag = hypot(input.moveX, input.moveY)
            val normX = if (mag > 1f) input.moveX / mag else input.moveX
            val normY = if (mag > 1f) input.moveY / mag else input.moveY
            desiredVx = normX * effectiveSpeed
            desiredVy = normY * effectiveSpeed
        }

        // 4. Enforce Kho-Kho Direction Lock (between poles)
        val currentlyInFreeZone = chaser.x < CourtDimensions.POLE_LEFT_X - 0.12f ||
            chaser.x > CourtDimensions.POLE_RIGHT_X + 0.12f

        var committedDirX = chaser.committedDirectionX
        var committedSide = chaser.committedSide

        if (currentlyInFreeZone) {
            // Pole Turn unlocks direction and side!
            if (committedDirX != 0 || !chaser.inFreeZone) {
                if (!chaser.inFreeZone) {
                    stats = stats.copy(poleTurns = stats.poleTurns + 1)
                    agedVisuals.add(
                        VisualEvent(
                            id = eventCounter++,
                            type = VisualEventType.POLE_TURN,
                            x = chaser.x,
                            y = chaser.y,
                            label = "POLE TURN"
                        )
                    )
                    soundQueue.add(SoundEvent(eventCounter++, SoundEventType.POLE_TURN))
                }
            }
            committedDirX = 0
            committedSide = null
            wrongDirectionHoldTimer = 0f
            laneCrossHoldTimer = 0f
        } else {
            // Inside playing poles
            if (committedSide == null) {
                committedSide = if (chaser.y <= CourtDimensions.CENTRAL_LANE_Y) CourtHalf.TOP else CourtHalf.BOTTOM
            }
            if (committedDirX == 0 && abs(desiredVx) > 1.8f) {
                committedDirX = if (desiredVx > 0f) 1 else -1
            } else if (committedDirX != 0) {
                // Trying to reverse horizontal direction between poles?
                val movingWrongWay = (committedDirX == 1 && desiredVx < -1.4f) ||
                    (committedDirX == -1 && desiredVx > 1.4f)
                if (movingWrongWay) {
                    desiredVx = 0f
                    wrongDirectionHoldTimer += dt
                    if (wrongDirectionHoldTimer > 0.35f && foulCooldownTimer <= 0f) {
                        foulCooldownTimer = 2.4f
                        wrongDirectionHoldTimer = 0f
                        stats = stats.copy(foulCount = stats.foulCount + 1)
                        bannerMsg = "FOUL: Wrong direction! Continue toward pole or give KHO."
                        bannerFoul = true
                        agedVisuals.add(
                            VisualEvent(
                                id = eventCounter++,
                                type = VisualEventType.FOUL_ALERT,
                                x = chaser.x,
                                y = chaser.y,
                                label = "FOUL!"
                            )
                        )
                        soundQueue.add(SoundEvent(eventCounter++, SoundEventType.WHISTLE_FOUL))
                    }
                } else {
                    wrongDirectionHoldTimer = 0f
                }
            }
        }

        // Smooth acceleration blending
        val blend = (12f * dt).coerceAtMost(1f)
        val vx = chaser.vx + (desiredVx - chaser.vx) * blend
        var vy = chaser.vy + (desiredVy - chaser.vy) * blend

        var nextX = (chaser.x + vx * dt).coerceIn(0.45f, CourtDimensions.LENGTH - 0.45f)
        var nextY = (chaser.y + vy * dt).coerceIn(0.45f, CourtDimensions.WIDTH - 0.45f)

        // 5. Enforce Central Lane rule (cannot cross Y = 8.0f between poles)
        if (!currentlyInFreeZone && committedSide != null) {
            val laneTopLimit = CourtDimensions.CENTRAL_LANE_Y - 0.22f
            val laneBottomLimit = CourtDimensions.CENTRAL_LANE_Y + 0.22f
            if (committedSide == CourtHalf.TOP && nextY > laneTopLimit) {
                nextY = laneTopLimit
                if (vy > 1.2f) {
                    laneCrossHoldTimer += dt
                    if (laneCrossHoldTimer > 0.35f && foulCooldownTimer <= 0f) {
                        foulCooldownTimer = 2.4f
                        laneCrossHoldTimer = 0f
                        stats = stats.copy(foulCount = stats.foulCount + 1)
                        bannerMsg = "FOUL: No lane crossing! Give KHO or turn a pole."
                        bannerFoul = true
                        agedVisuals.add(
                            VisualEvent(
                                id = eventCounter++,
                                type = VisualEventType.FOUL_ALERT,
                                x = nextX,
                                y = CourtDimensions.CENTRAL_LANE_Y,
                                label = "NO CROSS!"
                            )
                        )
                        soundQueue.add(SoundEvent(eventCounter++, SoundEventType.WHISTLE_FOUL))
                    }
                }
                vy = 0f
            } else if (committedSide == CourtHalf.BOTTOM && nextY < laneBottomLimit) {
                nextY = laneBottomLimit
                if (vy < -1.2f) {
                    laneCrossHoldTimer += dt
                    if (laneCrossHoldTimer > 0.35f && foulCooldownTimer <= 0f) {
                        foulCooldownTimer = 2.4f
                        laneCrossHoldTimer = 0f
                        stats = stats.copy(foulCount = stats.foulCount + 1)
                        bannerMsg = "FOUL: No lane crossing! Give KHO or turn a pole."
                        bannerFoul = true
                        agedVisuals.add(
                            VisualEvent(
                                id = eventCounter++,
                                type = VisualEventType.FOUL_ALERT,
                                x = nextX,
                                y = CourtDimensions.CENTRAL_LANE_Y,
                                label = "NO CROSS!"
                            )
                        )
                        soundQueue.add(SoundEvent(eventCounter++, SoundEventType.WHISTLE_FOUL))
                    }
                }
                vy = 0f
            } else {
                laneCrossHoldTimer = 0f
            }
        }

        // Pole collision avoidance (small wooden pole radius 0.24m)
        val poleCollision = avoidPole(nextX, nextY)
        nextX = poleCollision.first
        nextY = poleCollision.second

        val speedMag = hypot(vx, vy)
        val facing = if (!isDiving && speedMag > 0.4f) atan2(vy, vx) else chaser.facingAngleRad
        val animPhase = (chaser.animPhase + speedMag * dt * 2.2f) % (2f * PI.toFloat())

        val updatedChaser = chaser.copy(
            x = nextX,
            y = nextY,
            vx = vx,
            vy = vy,
            facingAngleRad = facing,
            stamina = nextStamina,
            committedSide = committedSide,
            committedDirectionX = committedDirX,
            inFreeZone = currentlyInFreeZone,
            isSprinting = wantsSprint && speedMag > 2f,
            isDiving = isDiving,
            diveTimer = diveTimer,
            diveCooldown = diveCooldown,
            animPhase = animPhase
        )
        return ChaserStepResult(updatedChaser, seated, stats, bannerMsg, bannerFoul)
    }

    private fun stepDefender(
        def: DefenderState,
        dt: Float,
        input: PlayerControlInput,
        agedVisuals: MutableList<VisualEvent>,
        soundQueue: MutableList<SoundEvent>
    ): DefenderState {
        var isDashing = def.isDashing
        var dashTimer = (def.dashTimer - dt).coerceAtLeast(0f)
        var dashCooldown = (def.dashCooldown - dt).coerceAtLeast(0f)
        if (isDashing && dashTimer <= 0f) {
            isDashing = false
        }

        if (input.actionPressed && !isDashing && dashCooldown <= 0f && def.stamina >= 16f) {
            isDashing = true
            dashTimer = 0.26f
            dashCooldown = 1.15f
            soundQueue.add(SoundEvent(eventCounter++, SoundEventType.DODGE_WHOOSH))
            agedVisuals.add(
                VisualEvent(
                    id = eventCounter++,
                    type = VisualEventType.DODGE_PUFF,
                    x = def.x,
                    y = def.y,
                    label = "",
                    maxAgeSeconds = 0.45f
                )
            )
        }

        val speedAttr = def.player.attributes.speed
        val dodgeAttr = def.player.attributes.dodging
        val baseSpeed = 5.9f + (speedAttr - 70) * 0.048f + (dodgeAttr - 70) * 0.025f
        val wantsSprint = input.sprintPressed && def.stamina > 5f
        val effectiveSpeed = when {
            isDashing -> baseSpeed * 1.72f
            wantsSprint -> baseSpeed * 1.24f
            else -> baseSpeed
        }

        val nextStamina = when {
            isDashing -> (def.stamina - 16f).coerceAtLeast(0f)
            wantsSprint && (abs(input.moveX) > 0.1f || abs(input.moveY) > 0.1f) ->
                (def.stamina - 18f * dt).coerceAtLeast(0f)
            else -> (def.stamina + 15f * dt).coerceAtMost(100f)
        }

        val desiredVx: Float
        val desiredVy: Float
        if (isDashing) {
            desiredVx = cos(def.facingAngleRad) * effectiveSpeed
            desiredVy = sin(def.facingAngleRad) * effectiveSpeed
        } else {
            val mag = hypot(input.moveX, input.moveY)
            val nx = if (mag > 1f) input.moveX / mag else input.moveX
            val ny = if (mag > 1f) input.moveY / mag else input.moveY
            desiredVx = nx * effectiveSpeed
            desiredVy = ny * effectiveSpeed
        }

        val blend = (14f * dt).coerceAtMost(1f)
        val vx = def.vx + (desiredVx - def.vx) * blend
        val vy = def.vy + (desiredVy - def.vy) * blend

        var nextX = (def.x + vx * dt).coerceIn(0.55f, CourtDimensions.LENGTH - 0.55f)
        var nextY = (def.y + vy * dt).coerceIn(0.55f, CourtDimensions.WIDTH - 0.55f)

        val poleFixed = avoidPole(nextX, nextY)
        nextX = poleFixed.first
        nextY = poleFixed.second

        val speedMag = hypot(vx, vy)
        val facing = if (!isDashing && speedMag > 0.35f) atan2(vy, vx) else def.facingAngleRad
        val animPhase = (def.animPhase + speedMag * dt * 2.2f) % (2f * PI.toFloat())

        return def.copy(
            x = nextX,
            y = nextY,
            vx = vx,
            vy = vy,
            facingAngleRad = facing,
            stamina = nextStamina,
            isSprinting = wantsSprint && speedMag > 2f,
            isDashing = isDashing,
            dashTimer = dashTimer,
            dashCooldown = dashCooldown,
            spawnImmunityTimer = (def.spawnImmunityTimer - dt).coerceAtLeast(0f),
            animPhase = animPhase
        )
    }

    private fun avoidPole(x: Float, y: Float): Pair<Float, Float> {
        var rx = x
        var ry = y
        val poleRadius = 0.42f
        listOf(CourtDimensions.POLE_LEFT_X, CourtDimensions.POLE_RIGHT_X).forEach { poleX ->
            val dx = rx - poleX
            val dy = ry - CourtDimensions.CENTRAL_LANE_Y
            val dist = hypot(dx, dy)
            if (dist < poleRadius && dist > 0.001f) {
                rx = poleX + (dx / dist) * poleRadius
                ry = CourtDimensions.CENTRAL_LANE_Y + (dy / dist) * poleRadius
            }
        }
        return rx to ry
    }

    fun findBestKhoTargetIndex(
        chaser: ActiveChaserState,
        seated: List<SeatedChaserState>
    ): Int? {
        if (chaser.inFreeZone) return null
        var bestIdx: Int? = null
        var bestDist = CourtDimensions.KHO_RANGE_METERS
        seated.forEachIndexed { idx, seat ->
            val dist = hypot(chaser.x - seat.x, chaser.y - seat.y)
            if (dist < bestDist) {
                bestDist = dist
                bestIdx = idx
            }
        }
        return bestIdx
    }

    private fun computeAiChaserInput(state: KhoKhoMatchState): PlayerControlInput {
        val chaser = state.activeChaser
        val aliveDefs = state.activeDefenders.filter { !it.isOut }
        if (aliveDefs.isEmpty()) return PlayerControlInput()

        val targetDef = aliveDefs.minByOrNull { hypot(it.x - chaser.x, it.y - chaser.y) }
            ?: return PlayerControlInput()

        val defSide = if (targetDef.y < CourtDimensions.CENTRAL_LANE_Y) CourtHalf.TOP else CourtHalf.BOTTOM
        val sameSide = chaser.committedSide == null || chaser.committedSide == defSide
        val dirXOk = chaser.committedDirectionX == 0 ||
            (chaser.committedDirectionX == 1 && targetDef.x >= chaser.x - 0.6f) ||
            (chaser.committedDirectionX == -1 && targetDef.x <= chaser.x + 0.6f)

        // If on same side and valid horizontal direction, chase directly!
        if (sameSide && dirXOk) {
            val dx = targetDef.x - chaser.x
            val dy = targetDef.y - chaser.y
            val dist = hypot(dx, dy).coerceAtLeast(0.01f)
            val shouldDive = dist < 1.85f && chaser.diveCooldown <= 0f && aiDifficultyFactor >= 0.9f
            return PlayerControlInput(
                moveX = (dx / dist) * aiDifficultyFactor.coerceAtMost(1f),
                moveY = (dy / dist) * aiDifficultyFactor.coerceAtMost(1f),
                sprintPressed = dist < 6.5f && chaser.stamina > 25f,
                actionPressed = shouldDive
            )
        }

        // Otherwise, look for a seated teammate ahead in our committed direction to give Kho!
        val candidateSeat = state.seatedChasers
            .filter { seat ->
                val seatDirOk = chaser.committedDirectionX == 0 ||
                    (chaser.committedDirectionX == 1 && seat.x >= chaser.x - 0.3f) ||
                    (chaser.committedDirectionX == -1 && seat.x <= chaser.x + 0.3f)
                val seatFacesTarget = (seat.facingNorth && defSide == CourtHalf.TOP) ||
                    (!seat.facingNorth && defSide == CourtHalf.BOTTOM)
                seatDirOk && seatFacesTarget
            }
            .minByOrNull { abs(it.x - targetDef.x) + abs(it.x - chaser.x) * 0.4f }

        if (candidateSeat != null && aiKhoCooldown <= 0f) {
            val dx = candidateSeat.x - chaser.x
            val dy = (if (chaser.committedSide == CourtHalf.TOP) CourtDimensions.CENTRAL_LANE_Y - 0.55f else CourtDimensions.CENTRAL_LANE_Y + 0.55f) - chaser.y
            val distToSeat = hypot(chaser.x - candidateSeat.x, chaser.y - candidateSeat.y)
            if (distToSeat < 1.45f) {
                aiKhoCooldown = 0.85f
                return PlayerControlInput(khoPressed = true)
            }
            val mag = hypot(dx, dy).coerceAtLeast(0.01f)
            return PlayerControlInput(
                moveX = dx / mag,
                moveY = dy / mag,
                sprintPressed = chaser.stamina > 30f
            )
        }

        // Else run toward nearest pole in committed direction to perform a Pole Turn!
        val targetPoleX = when (chaser.committedDirectionX) {
            1 -> CourtDimensions.POLE_RIGHT_X + 0.65f
            -1 -> CourtDimensions.POLE_LEFT_X - 0.65f
            else -> if (chaser.x > CourtDimensions.LENGTH / 2f) CourtDimensions.POLE_RIGHT_X + 0.65f else CourtDimensions.POLE_LEFT_X - 0.65f
        }
        val dx = targetPoleX - chaser.x
        val dy = CourtDimensions.CENTRAL_LANE_Y - chaser.y
        val mag = hypot(dx, dy).coerceAtLeast(0.01f)
        return PlayerControlInput(
            moveX = dx / mag,
            moveY = dy / mag,
            sprintPressed = chaser.stamina > 25f
        )
    }

    private fun computeAiDefenderInput(
        def: DefenderState,
        chaser: ActiveChaserState,
        state: KhoKhoMatchState
    ): PlayerControlInput {
        val dx = def.x - chaser.x
        val dy = def.y - chaser.y
        val dist = hypot(dx, dy).coerceAtLeast(0.01f)

        var evadeX = dx / dist
        var evadeY = dy / dist

        // Encourage crossing central lane when chaser gets within 5.0m on the same side
        val chaserOnSameSide = (chaser.y < CourtDimensions.CENTRAL_LANE_Y && def.y < CourtDimensions.CENTRAL_LANE_Y) ||
            (chaser.y > CourtDimensions.CENTRAL_LANE_Y && def.y > CourtDimensions.CENTRAL_LANE_Y)

        if (dist < 5.5f && chaserOnSameSide) {
            // Pull across central lane toward opposite half!
            val targetCrossY = if (def.y < CourtDimensions.CENTRAL_LANE_Y) {
                CourtDimensions.CENTRAL_LANE_Y + 2.8f
            } else {
                CourtDimensions.CENTRAL_LANE_Y - 2.8f
            }
            val cy = targetCrossY - def.y
            evadeY = (evadeY * 0.4f + (cy / abs(cy).coerceAtLeast(0.1f)) * 0.85f)
        }

        // Boundary repulsion so AI defenders stay well inside the court
        if (def.x < 2.2f) evadeX += 0.9f
        if (def.x > CourtDimensions.LENGTH - 2.2f) evadeX -= 0.9f
        if (def.y < 1.8f) evadeY += 0.9f
        if (def.y > CourtDimensions.WIDTH - 1.8f) evadeY -= 0.9f

        // Gentle drift toward center if chaser is far away
        if (dist > 8.5f) {
            val centerDx = (CourtDimensions.LENGTH / 2f + (def.slotIndex - 1) * 4.5f) - def.x
            val centerDy = (if (def.slotIndex % 2 == 0) 4.2f else 11.8f) - def.y
            evadeX = evadeX * 0.35f + (centerDx * 0.12f)
            evadeY = evadeY * 0.35f + (centerDy * 0.12f)
        }

        val mag = hypot(evadeX, evadeY).coerceAtLeast(0.01f)
        val shouldDodge = dist < 2.1f && def.dashCooldown <= 0f && Random.nextFloat() < (0.18f * aiDifficultyFactor)

        return PlayerControlInput(
            moveX = (evadeX / mag) * aiDifficultyFactor.coerceAtMost(1.0f),
            moveY = (evadeY / mag) * aiDifficultyFactor.coerceAtMost(1.0f),
            sprintPressed = dist < 4.5f && def.stamina > 25f,
            actionPressed = shouldDodge
        )
    }
}
