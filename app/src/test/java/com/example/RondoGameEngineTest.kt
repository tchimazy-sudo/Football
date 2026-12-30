package com.example

import com.example.game.RondoGameEngine
import com.example.model.MatchEvent
import com.example.model.MatchStatus
import com.example.model.VenueType
import kotlin.math.hypot
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RondoGameEngineTest {

    @Test
    fun `initial match behind the house spawns 6 distinct street players with ball at YOU`() {
        val engine = RondoGameEngine(Random(42))
        val snap = engine.startNewMatch(VenueType.BEHIND_THE_HOUSE, trainingMode = false)

        assertEquals(MatchStatus.PLAYING, snap.status)
        assertEquals(VenueType.BEHIND_THE_HOUSE, snap.venue)
        assertEquals(6, snap.players.size)
        assertEquals(0, snap.passes)
        assertEquals(15, snap.targetPasses)

        val user = snap.players.first { it.isUser }
        val tawanda = snap.players.first { it.id == RondoGameEngine.MARKER_AI_ID }
        assertEquals("YOU", user.name)
        assertFalse(user.isMarker)
        assertTrue(tawanda.isMarker)
        assertEquals("TAWANDA", tawanda.name)
        assertEquals(user.id, snap.ball.ownerId)

        // Confirm distinct heights and body builds across players
        val distinctHeights = snap.players.map { it.heightScale }.toSet()
        val distinctBuilds = snap.players.map { it.buildScale }.toSet()
        assertTrue("Expected distinct player heights", distinctHeights.size >= 4)
        assertTrue("Expected distinct player builds", distinctBuilds.size >= 4)
    }

    @Test
    fun `joystick movement, turn banking, and dash stamina all work smoothly`() {
        val engine = RondoGameEngine(Random(7))
        val initial = engine.startNewMatch(VenueType.BEHIND_THE_HOUSE, trainingMode = true)
        val userStart = initial.players.first { it.isUser }

        // Move sharply right so turnLean responds
        engine.setJoystick(1f, 0f)
        var snap = initial
        repeat(18) {
            snap = engine.step(0.016f)
        }
        val movedUser = snap.players.first { it.isUser }
        assertTrue("Expected YOU to move right", movedUser.x > userStart.x + 0.05f)
        assertTrue("Expected turn banking while cutting", kotlin.math.abs(movedUser.turnLean) > 0.01f)

        // Trigger Dash and verify stamina drops + dust spawns + dashTimer activates
        val staminaBefore = movedUser.stamina
        engine.triggerDash()
        snap = engine.step(0.016f)
        val dashedUser = snap.players.first { it.isUser }
        assertEquals(MatchEvent.DASH, snap.lastEvent)
        assertTrue("Expected dash timer active", dashedUser.dashTimer > 0f)
        assertTrue("Expected stamina consumed", dashedUser.stamina < staminaBefore)
        assertTrue("Expected dust particles from dash", snap.dust.isNotEmpty())
    }

    @Test
    fun `passing launches ground ball, updates kick animation, and increments passes`() {
        val engine = RondoGameEngine(Random(99))
        engine.startNewMatch(VenueType.BEHIND_THE_HOUSE, trainingMode = false)

        engine.triggerPass()
        var snap = engine.step(0.016f)
        val passer = snap.players.first { it.isUser }
        assertEquals(MatchEvent.PASS, snap.lastEvent)
        assertTrue("Expected kick animation active", passer.kickAnim > 0f)
        assertTrue("Expected ball in flight", snap.ball.inFlight)

        // Advance simulation until a teammate receives the pass
        var received = false
        for (frame in 0 until 150) {
            snap = engine.step(0.016f)
            if (snap.passes >= 1) {
                received = true
                break
            }
        }
        assertTrue("Expected pass to complete and increment counter", received)
    }

    @Test
    fun `players stay separated without overlapping and camera stays shake-free`() {
        val engine = RondoGameEngine(Random(12))
        var snap = engine.startNewMatch(VenueType.BEHIND_THE_HOUSE, trainingMode = false)

        engine.setJoystick(0f, -1f)
        repeat(90) {
            snap = engine.step(0.016f)
            assertEquals("Camera must never shake", 0f, snap.screenShake, 0.0001f)
        }

        for (i in 0 until snap.players.size) {
            for (j in i + 1 until snap.players.size) {
                val a = snap.players[i]
                val b = snap.players[j]
                val dist = hypot(b.x - a.x, b.y - a.y)
                assertTrue(
                    "Players ${a.name} and ${b.name} overlapped (dist=$dist)",
                    dist >= RondoGameEngine.PLAYER_COLLISION_RADIUS * 1.6f,
                )
            }
        }
    }

    @Test
    fun `match conclusion triggers celebration and eliminated marker walk-off animation`() {
        val engine = RondoGameEngine(Random(21))
        var snap = engine.startNewMatch(VenueType.BEHIND_THE_HOUSE, trainingMode = false)

        // Advance simulation until the match concludes naturally (WIN or TIME_UP)
        for (i in 0 until 4000) {
            snap = engine.step(0.05f)
            if (snap.status == MatchStatus.WIN || snap.status == MatchStatus.TIME_UP) break
        }
        assertTrue(
            "Expected match to conclude (WIN or TIME_UP), got ${snap.status}",
            snap.status == MatchStatus.WIN || snap.status == MatchStatus.TIME_UP,
        )

        val markerAtEnd = snap.players.first { it.isMarker }
        assertTrue("Eliminated marker should be slumped", markerAtEnd.isSlumped)
        val startX = markerAtEnd.x

        // Advance post-match animation frames
        repeat(45) {
            snap = engine.step(0.02f)
        }
        val markerWalkingOff = snap.players.first { it.isMarker }
        assertTrue(
            "Eliminated marker should physically walk off toward the exit",
            markerWalkingOff.x > startX + 0.1f && markerWalkingOff.eliminatedWalkOff > 0.1f,
        )

        if (snap.status == MatchStatus.WIN) {
            assertTrue("Expected confetti burst on WIN", snap.confetti.isNotEmpty())
            val celebratingPassers = snap.players.filter { !it.isMarker }
            assertTrue(
                "Expected passers to animate celebration on WIN",
                celebratingPassers.all { it.celebrateAnim > 0.5f },
            )
        }
    }

    @Test
    fun `pause freezes simulation and resume continues cleanly`() {
        val engine = RondoGameEngine(Random(5))
        engine.startNewMatch(VenueType.IN_THE_NEIGHBOURHOOD, trainingMode = false)
        val paused = engine.togglePause()
        assertEquals(MatchStatus.PAUSED, paused.status)

        val afterWait = engine.step(0.05f)
        assertEquals(paused.timeRemainingSeconds, afterWait.timeRemainingSeconds, 0.0001f)

        val resumed = engine.togglePause()
        assertEquals(MatchStatus.PLAYING, resumed.status)
    }
}
