package com.example

import com.example.data.TeamCatalog
import com.example.domain.engine.CourtDimensions
import com.example.domain.engine.CourtHalf
import com.example.domain.engine.KhoKhoEngine
import com.example.domain.engine.MatchPhase
import com.example.domain.engine.PlayerControlInput
import com.example.domain.model.AiDifficulty
import com.example.domain.model.GameMode
import com.example.domain.model.MatchConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KhoKhoEngineTest {

    private fun newClassicEngine(durationSec: Int = 60): KhoKhoEngine {
        val home = TeamCatalog.defaultTeams[0]
        val away = TeamCatalog.defaultTeams[1]
        return KhoKhoEngine(
            MatchConfig(
                mode = GameMode.CLASSIC,
                homeTeam = home,
                awayTeam = away,
                inningsDurationSeconds = durationSec,
                difficulty = AiDifficulty.INTERMEDIATE,
                playerChasesFirst = true
            )
        )
    }

    @Test
    fun `classic mode initializes 8 seated chasers 1 active chaser and 3 active defenders`() {
        val engine = newClassicEngine()
        val state = engine.createInitialState()
        assertEquals(8, state.seatedChasers.size)
        assertEquals(3, state.activeDefenders.size)
        assertEquals(9, state.defendersRemainingInBatchQueue)
        assertEquals(1, state.currentInnings)
        assertTrue(state.playerControlsChaser)
    }

    @Test
    fun `kho transfer swaps active chaser and updates committed half`() {
        val engine = newClassicEngine()
        var state = engine.createInitialState().copy(
            phase = MatchPhase.PLAYING,
            countdownSeconds = 0f
        ).also { it.homeChasesInnings1 = true }

        // Seat index 1 faces South (facingNorth = false -> BOTTOM half)
        val targetSeat = state.seatedChasers[1]
        val oldChaserId = state.activeChaser.player.id
        state = state.copy(
            activeChaser = state.activeChaser.copy(
                x = targetSeat.x,
                y = CourtDimensions.CENTRAL_LANE_Y - 0.5f,
                committedSide = CourtHalf.TOP,
                committedDirectionX = 1
            )
        ).also { it.homeChasesInnings1 = true }

        val afterKho = engine.step(state, 0.016f, PlayerControlInput(khoPressed = true))
        assertEquals(targetSeat.player.id, afterKho.activeChaser.player.id)
        assertEquals(oldChaserId, afterKho.seatedChasers[1].player.id)
        assertEquals(CourtHalf.BOTTOM, afterKho.activeChaser.committedSide)
        assertEquals(0, afterKho.activeChaser.committedDirectionX)
        assertEquals(1, afterKho.innings1Stats.khoCount)
    }

    @Test
    fun `chaser cannot cross central lane between poles`() {
        val engine = newClassicEngine()
        var state = engine.createInitialState().copy(
            phase = MatchPhase.PLAYING,
            countdownSeconds = 0f
        ).also { it.homeChasesInnings1 = true }

        state = state.copy(
            activeChaser = state.activeChaser.copy(
                x = 12.0f,
                y = CourtDimensions.CENTRAL_LANE_Y - 0.35f,
                committedSide = CourtHalf.TOP,
                committedDirectionX = 1
            )
        ).also { it.homeChasesInnings1 = true }

        repeat(20) {
            state = engine.step(state, 0.03f, PlayerControlInput(moveX = 0f, moveY = 1f))
        }

        assertTrue(state.activeChaser.y <= CourtDimensions.CENTRAL_LANE_Y - 0.20f)
        assertNotEquals(CourtHalf.BOTTOM, state.activeChaser.committedSide)
    }

    @Test
    fun `pole turn in free zone unlocks direction and increments counter`() {
        val engine = newClassicEngine()
        var state = engine.createInitialState().copy(
            phase = MatchPhase.PLAYING,
            countdownSeconds = 0f
        ).also { it.homeChasesInnings1 = true }

        state = state.copy(
            activeChaser = state.activeChaser.copy(
                x = CourtDimensions.POLE_RIGHT_X - 0.1f,
                y = 5.0f,
                committedSide = CourtHalf.TOP,
                committedDirectionX = 1,
                inFreeZone = false
            )
        ).also { it.homeChasesInnings1 = true }

        repeat(15) {
            state = engine.step(state, 0.03f, PlayerControlInput(moveX = 1f, moveY = 0f))
        }

        assertTrue(state.activeChaser.inFreeZone)
        assertEquals(0, state.activeChaser.committedDirectionX)
        assertTrue(state.innings1Stats.poleTurns >= 1)
    }

    @Test
    fun `tagging defender awards point and innings transitions cleanly`() {
        val engine = newClassicEngine(durationSec = 2)
        var state = engine.createInitialState().copy(
            phase = MatchPhase.PLAYING,
            countdownSeconds = 0f
        ).also { it.homeChasesInnings1 = true }

        // Place defender 0 right in front of active chaser with zero spawn immunity
        val def0 = state.activeDefenders[0].copy(
            x = state.activeChaser.x + 0.3f,
            y = state.activeChaser.y,
            spawnImmunityTimer = 0f
        )
        state = state.copy(
            activeDefenders = listOf(def0, state.activeDefenders[1], state.activeDefenders[2])
        ).also { it.homeChasesInnings1 = true }

        state = engine.step(state, 0.02f, PlayerControlInput())
        assertEquals(1, state.homeScore)
        assertEquals(1, state.innings1Stats.points)

        // Advance clock to trigger innings break
        repeat(120) {
            state = engine.step(state, 0.03f, PlayerControlInput())
        }
        assertEquals(MatchPhase.INNINGS_BREAK, state.phase)

        val innings2 = engine.startSecondInnings(state)
        assertEquals(2, innings2.currentInnings)
        assertEquals(false, innings2.playerControlsChaser)
    }
}
