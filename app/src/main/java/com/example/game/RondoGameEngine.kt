package com.example.game

import com.example.model.BallState
import com.example.model.ConfettiPiece
import com.example.model.DustParticle
import com.example.model.FloatingCallout
import com.example.model.MatchEvent
import com.example.model.MatchSnapshot
import com.example.model.MatchStatus
import com.example.model.PlayerEntity
import com.example.model.VenueType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class RondoGameEngine(
    private val random: Random = Random.Default,
) {
    private var players = mutableListOf<PlayerEntity>()
    private var ball = BallState(0f, 0.62f)
    private var dust = mutableListOf<DustParticle>()
    private var callouts = mutableListOf<FloatingCallout>()
    private var confetti = mutableListOf<ConfettiPiece>()

    private var venue: VenueType = VenueType.BEHIND_THE_HOUSE
    private var isTrainingMode: Boolean = false
    private var status: MatchStatus = MatchStatus.PLAYING
    private var passes: Int = 0
    private val targetPasses: Int = 15
    private var timeRemaining: Float = INITIAL_TIME_SECONDS
    private var bestStreakThisMatch: Int = 0
    private var turnoversThisMatch: Int = 0
    private var lastCoinsEarned: Int = 0
    private var markerSpeedLevel: Int = 1
    private var bannerText: String? = null
    private var bannerTimer: Float = 0f
    private var screenShake: Float = 0f
    private var elapsedTime: Float = 0f
    private var kickGraceTimer: Float = 0f
    private var swapCooldownTimer: Float = 0f
    private var calloutIdSeq: Long = 1L
    private var eventSeq: Long = 0L
    private var lastEvent: MatchEvent = MatchEvent.NONE
    private var passBufferTimer: Float = 0f
    private var aiMarkerDazeTimer: Float = 0f
    private var resultCommitted: Boolean = false

    // Joystick input (-1..1)
    private var joyX: Float = 0f
    private var joyY: Float = 0f

    private var snapshotCache: MatchSnapshot = MatchSnapshot()

    init {
        startNewMatch(VenueType.BEHIND_THE_HOUSE, false)
    }

    fun startNewMatch(selectedVenue: VenueType, trainingMode: Boolean): MatchSnapshot {
        venue = selectedVenue
        isTrainingMode = trainingMode
        status = MatchStatus.PLAYING
        passes = 0
        timeRemaining = INITIAL_TIME_SECONDS
        bestStreakThisMatch = 0
        turnoversThisMatch = 0
        lastCoinsEarned = 0
        markerSpeedLevel = 1
        bannerText = if (trainingMode) "DRILL MODE • NO TIMER" else "KEEP IT OFF TAWANDA!"
        bannerTimer = 2.0f
        screenShake = 0f
        elapsedTime = 0f
        kickGraceTimer = 0f
        swapCooldownTimer = 0.4f
        passBufferTimer = 0f
        aiMarkerDazeTimer = 0.7f
        resultCommitted = false
        dust.clear()
        callouts.clear()
        confetti.clear()
        lastEvent = MatchEvent.NONE

        val anchors = perimeterAnchors(selectedVenue)
        players = mutableListOf(
            PlayerEntity(
                id = USER_ID,
                name = "YOU",
                number = 10,
                isUser = true,
                isMarker = false,
                x = anchors[0].first,
                y = anchors[0].second,
                homeX = anchors[0].first,
                homeY = anchors[0].second,
                facingX = 0f,
                facingY = -1f,
                skinColorHex = 0xFF7B4A2E,
                hairStyle = 0,
                speedRating = 88,
                passRating = 90,
                roleLabel = "Playmaker",
            ),
            PlayerEntity(
                id = "tino",
                name = "Tino",
                number = 7,
                isUser = false,
                isMarker = false,
                x = anchors[1].first,
                y = anchors[1].second,
                homeX = anchors[1].first,
                homeY = anchors[1].second,
                facingX = 0.7f,
                facingY = 0.6f,
                skinColorHex = 0xFF8C5A3B,
                hairStyle = 1,
                speedRating = 84,
                passRating = 82,
                roleLabel = "Winger",
            ),
            PlayerEntity(
                id = "kuda",
                name = "Kuda",
                number = 11,
                isUser = false,
                isMarker = false,
                x = anchors[2].first,
                y = anchors[2].second,
                homeX = anchors[2].first,
                homeY = anchors[2].second,
                facingX = 0.1f,
                facingY = 0.9f,
                skinColorHex = 0xFF6B3E26,
                hairStyle = 2,
                speedRating = 81,
                passRating = 86,
                roleLabel = "Maestro",
            ),
            PlayerEntity(
                id = "blessing",
                name = "Blessing",
                number = 4,
                isUser = false,
                isMarker = false,
                x = anchors[3].first,
                y = anchors[3].second,
                homeX = anchors[3].first,
                homeY = anchors[3].second,
                facingX = -0.7f,
                facingY = 0.6f,
                skinColorHex = 0xFF9A6848,
                hairStyle = 0,
                speedRating = 79,
                passRating = 85,
                roleLabel = "Anchor",
            ),
            PlayerEntity(
                id = "rudo",
                name = "Rudo",
                number = 8,
                isUser = false,
                isMarker = false,
                x = anchors[4].first,
                y = anchors[4].second,
                homeX = anchors[4].first,
                homeY = anchors[4].second,
                facingX = -0.8f,
                facingY = -0.4f,
                skinColorHex = 0xFF7D4E32,
                hairStyle = 1,
                speedRating = 87,
                passRating = 84,
                roleLabel = "Link-Up",
            ),
            PlayerEntity(
                id = MARKER_AI_ID,
                name = "TAWANDA",
                number = 9,
                isUser = false,
                isMarker = true,
                x = 0f,
                y = -0.02f,
                homeX = 0f,
                homeY = -0.02f,
                facingX = 0f,
                facingY = 1f,
                skinColorHex = 0xFF633720,
                hairStyle = 2,
                speedRating = 89,
                passRating = 76,
                roleLabel = "Pressing Marker",
            ),
        )

        val user = players.first { it.id == USER_ID }
        ball = BallState(
            x = user.x,
            y = user.y - 0.08f,
            z = 0f,
            ownerId = USER_ID,
            lastPasserId = null,
            targetId = null,
            inFlight = false,
            rollAngle = 0f,
            trailPoints = emptyList(),
        )
        return rebuildSnapshot()
    }

    private fun perimeterAnchors(venueType: VenueType): List<Pair<Float, Float>> {
        return when (venueType) {
            VenueType.BEHIND_THE_HOUSE -> listOf(
                0.0f to 0.68f,     // YOU (bottom)
                -0.66f to 0.24f,   // Tino (left-bottom)
                -0.56f to -0.58f,  // Kuda (top-left)
                0.56f to -0.58f,   // Blessing (top-right)
                0.66f to 0.24f,    // Rudo (right-bottom)
            )
            VenueType.IN_THE_NEIGHBOURHOOD -> {
                val r = 0.69f
                // 5 evenly spaced spots starting at bottom (PI/2)
                (0 until 5).map { i ->
                    val angle = (PI / 2.0) + i * (2.0 * PI / 5.0)
                    (cos(angle) * r).toFloat() to (sin(angle) * r).toFloat()
                }
            }
        }
    }

    fun setJoystick(x: Float, y: Float) {
        val len = hypot(x, y)
        if (len > 1f) {
            joyX = x / len
            joyY = y / len
        } else {
            joyX = x
            joyY = y
        }
    }

    fun togglePause(): MatchSnapshot {
        status = when (status) {
            MatchStatus.PLAYING -> MatchStatus.PAUSED
            MatchStatus.PAUSED -> MatchStatus.PLAYING
            else -> status
        }
        return rebuildSnapshot()
    }

    fun setPaused(paused: Boolean): MatchSnapshot {
        if (paused && status == MatchStatus.PLAYING) {
            status = MatchStatus.PAUSED
        } else if (!paused && status == MatchStatus.PAUSED) {
            status = MatchStatus.PLAYING
        }
        return rebuildSnapshot()
    }

    fun triggerPass() {
        if (status != MatchStatus.PLAYING) return
        val userIdx = players.indexOfFirst { it.id == USER_ID }
        if (userIdx < 0) return
        val user = players[userIdx]

        if (user.isMarker) {
            // If user is currently the red marker, Pass button acts as a quick lunge toward the ball
            triggerDash(forceTowardBall = true)
            return
        }

        if (ball.ownerId == USER_ID) {
            performPassFrom(userIdx, chooseBestTeammateForUser(user))
            passBufferTimer = 0f
        } else {
            // Allow crisp one-touch buffer if ball is on its way to YOU
            passBufferTimer = 0.25f
        }
    }

    fun triggerDash(forceTowardBall: Boolean = false) {
        if (status != MatchStatus.PLAYING) return
        val userIdx = players.indexOfFirst { it.id == USER_ID }
        if (userIdx < 0) return
        val user = players[userIdx]
        if (user.dashCooldown > 0f) return

        var dx = joyX
        var dy = joyY
        if (forceTowardBall || hypot(dx, dy) < 0.15f) {
            if (user.isMarker) {
                dx = ball.x - user.x
                dy = ball.y - user.y
            } else {
                dx = user.facingX
                dy = user.facingY
            }
        }
        val len = hypot(dx, dy).coerceAtLeast(0.001f)
        players[userIdx] = user.copy(
            facingX = dx / len,
            facingY = dy / len,
            dashTimer = DASH_DURATION,
            dashCooldown = DASH_COOLDOWN,
        )
        spawnDustBurst(user.x, user.y, 10, 0xFFE3B781)
        fireEvent(MatchEvent.DASH)
    }

    fun hasUncommittedResult(): Boolean =
        (status == MatchStatus.WIN || status == MatchStatus.TIME_UP) && !resultCommitted

    fun markResultCommitted() {
        resultCommitted = true
    }

    fun step(rawDt: Float): MatchSnapshot {
        val dt = rawDt.coerceIn(0f, 0.05f)
        elapsedTime += dt

        // Still animate confetti on win screen!
        if (status == MatchStatus.WIN) {
            updateConfetti(dt)
            updateDust(dt)
            updateCallouts(dt)
            return rebuildSnapshot()
        }

        if (status != MatchStatus.PLAYING) {
            return rebuildSnapshot()
        }

        if (!isTrainingMode) {
            timeRemaining = max(0f, timeRemaining - dt)
            if (timeRemaining <= 0f) {
                finishMatch(won = false)
                return rebuildSnapshot()
            }
        }

        if (kickGraceTimer > 0f) kickGraceTimer = max(0f, kickGraceTimer - dt)
        if (swapCooldownTimer > 0f) swapCooldownTimer = max(0f, swapCooldownTimer - dt)
        if (passBufferTimer > 0f) passBufferTimer = max(0f, passBufferTimer - dt)
        if (aiMarkerDazeTimer > 0f) aiMarkerDazeTimer = max(0f, aiMarkerDazeTimer - dt)
        if (bannerTimer > 0f) {
            bannerTimer = max(0f, bannerTimer - dt)
            if (bannerTimer == 0f) bannerText = null
        }
        if (screenShake > 0f) screenShake = max(0f, screenShake - dt * 3.8f)

        updatePlayers(dt)
        updateBall(dt)
        checkInterception()
        updateDust(dt)
        updateCallouts(dt)

        return rebuildSnapshot()
    }

    private fun updatePlayers(dt: Float) {
        val markerSpeedBase = if (isTrainingMode) 0.39f else 0.48f
        val speedScale = 1f + (markerSpeedLevel - 1) * 0.24f
        val markerAiSpeed = markerSpeedBase * speedScale

        for (i in players.indices) {
            val p = players[i]
            val newCooldown = max(0f, p.dashCooldown - dt)
            val newDash = max(0f, p.dashTimer - dt)
            val newKick = max(0f, p.kickAnim - dt * 4.2f)

            var vx = 0f
            var vy = 0f
            var holdTimer = p.holdTimer

            if (p.isUser) {
                val baseSpeed = if (p.isMarker) 0.80f else 0.72f
                val dashBoost = if (newDash > 0f) 2.15f else 1f
                if (newDash > 0f && hypot(joyX, joyY) < 0.15f) {
                    vx = p.facingX * baseSpeed * dashBoost
                    vy = p.facingY * baseSpeed * dashBoost
                } else {
                    vx = joyX * baseSpeed * dashBoost
                    vy = joyY * baseSpeed * dashBoost
                }
            } else if (p.isMarker) {
                // AI Marker (Tawanda) chases the ball aggressively, slightly predicting flight
                if (aiMarkerDazeTimer <= 0f) {
                    val targetX = if (ball.inFlight) ball.x + ball.vx * 0.14f else ball.x
                    val targetY = if (ball.inFlight) ball.y + ball.vy * 0.14f else ball.y
                    val dx = targetX - p.x
                    val dy = targetY - p.y
                    val dist = hypot(dx, dy)
                    if (dist > 0.03f) {
                        vx = (dx / dist) * markerAiSpeed
                        vy = (dy / dist) * markerAiSpeed
                    }
                }
            } else {
                // Blue AI passer subtly shifts along its anchor area to open passing angles
                val orbitPhase = elapsedTime * (0.75f + p.number * 0.06f) + p.number * 1.3f
                val tangX = -p.homeY
                val tangY = p.homeX
                val tangLen = hypot(tangX, tangY).coerceAtLeast(0.01f)
                val shift = sin(orbitPhase) * 0.14f
                val desiredX = p.homeX + (tangX / tangLen) * shift
                val desiredY = p.homeY + (tangY / tangLen) * shift
                val dx = desiredX - p.x
                val dy = desiredY - p.y
                val dist = hypot(dx, dy)
                if (dist > 0.02f) {
                    val moveSpd = min(0.42f, dist * 2.2f)
                    vx = (dx / dist) * moveSpd
                    vy = (dy / dist) * moveSpd
                }

                // AI passer holds the ball briefly then passes cleanly
                if (ball.ownerId == p.id) {
                    holdTimer += dt
                    val holdLimit = max(0.55f, 0.92f - (markerSpeedLevel - 1) * 0.12f)
                    if (holdTimer >= holdLimit) {
                        val target = chooseTeammateForAi(p)
                        players[i] = p.copy(
                            vx = vx,
                            vy = vy,
                            holdTimer = 0f,
                            dashCooldown = newCooldown,
                            dashTimer = newDash,
                            kickAnim = newKick,
                        )
                        performPassFrom(i, target)
                        continue
                    }
                } else {
                    holdTimer = 0f
                }
            }

            var nx = p.x + vx * dt
            var ny = p.y + vy * dt
            val clamped = clampToPitch(nx, ny, if (p.isMarker) 0.72f else 0.78f)
            nx = clamped.first
            ny = clamped.second

            val speedMag = hypot(vx, vy)
            val facingX: Float
            val facingY: Float
            if (speedMag > 0.04f) {
                facingX = vx / speedMag
                facingY = vy / speedMag
            } else if (ball.ownerId == p.id) {
                val bdx = -p.x
                val bdy = -p.y
                val bl = hypot(bdx, bdy).coerceAtLeast(0.01f)
                facingX = bdx / bl
                facingY = bdy / bl
            } else {
                val bdx = ball.x - p.x
                val bdy = ball.y - p.y
                val bl = hypot(bdx, bdy).coerceAtLeast(0.01f)
                facingX = bdx / bl
                facingY = bdy / bl
            }

            val nextWalk = if (speedMag > 0.04f) p.walkPhase + dt * (5.5f + speedMag * 8f) else 0f

            // Occasional dust puffs under sprinting feet
            if ((speedMag > 0.55f || newDash > 0f) && random.nextFloat() < dt * (if (newDash > 0f) 24f else 6f)) {
                dust.add(
                    DustParticle(
                        x = nx + (random.nextFloat() - 0.5f) * 0.05f,
                        y = ny + (random.nextFloat() - 0.5f) * 0.04f,
                        z = 0.01f,
                        vx = -vx * 0.18f + (random.nextFloat() - 0.5f) * 0.1f,
                        vy = -vy * 0.18f + (random.nextFloat() - 0.5f) * 0.1f,
                        vz = 0.14f + random.nextFloat() * 0.14f,
                        life = 0f,
                        maxLife = 0.35f + random.nextFloat() * 0.25f,
                        radius = 0.024f + random.nextFloat() * 0.018f,
                        colorHex = 0xFFE3B680,
                    )
                )
            }

            players[i] = p.copy(
                x = nx,
                y = ny,
                vx = vx,
                vy = vy,
                facingX = facingX,
                facingY = facingY,
                walkPhase = nextWalk,
                kickAnim = newKick,
                dashTimer = newDash,
                dashCooldown = newCooldown,
                holdTimer = holdTimer,
            )
        }
    }

    private fun performPassFrom(passerIdx: Int, target: PlayerEntity) {
        val passer = players[passerIdx]
        val dx = target.x - passer.x
        val dy = target.y - passer.y
        val dist = hypot(dx, dy).coerceAtLeast(0.05f)
        val passSpeed = 1.68f + (markerSpeedLevel - 1) * 0.12f

        players[passerIdx] = passer.copy(
            kickAnim = 1f,
            facingX = dx / dist,
            facingY = dy / dist,
            holdTimer = 0f,
        )

        ball = ball.copy(
            x = passer.x + (dx / dist) * 0.09f,
            y = passer.y + (dy / dist) * 0.09f,
            z = 0.02f,
            vx = (dx / dist) * passSpeed,
            vy = (dy / dist) * passSpeed,
            vz = 0.24f,
            ownerId = null,
            lastPasserId = passer.id,
            targetId = target.id,
            inFlight = true,
            trailPoints = listOf(passer.x to passer.y),
        )
        kickGraceTimer = 0.16f
        spawnDustBurst(passer.x + (dx / dist) * 0.08f, passer.y + (dy / dist) * 0.08f, 6, 0xFFE8C696)
        fireEvent(MatchEvent.PASS)
    }

    private fun chooseBestTeammateForUser(user: PlayerEntity): PlayerEntity {
        val candidates = players.filter { !it.isMarker && it.id != user.id }
        val aimMag = hypot(joyX, joyY)
        if (aimMag > 0.35f) {
            val aimNx = joyX / aimMag
            val aimNy = joyY / aimMag
            val aimed = candidates.maxByOrNull { c ->
                val dx = c.x - user.x
                val dy = c.y - user.y
                val len = hypot(dx, dy).coerceAtLeast(0.01f)
                val dot = (dx / len) * aimNx + (dy / len) * aimNy
                dot - len * 0.15f
            }
            if (aimed != null) return aimed
        }
        // Default: nearest blue teammate
        return candidates.minBy { hypot(it.x - user.x, it.y - user.y) }
    }

    private fun chooseTeammateForAi(passer: PlayerEntity): PlayerEntity {
        val marker = players.firstOrNull { it.isMarker }
        val candidates = players.filter { !it.isMarker && it.id != passer.id }
        val scored = candidates.sortedByDescending { target ->
            // Prefer giving YOU frequent passes when open!
            val userBonus = if (target.isUser) 0.42f else 0f
            val lineDistToMarker = if (marker != null) {
                pointToSegmentDistance(marker.x, marker.y, passer.x, passer.y, target.x, target.y)
            } else {
                0.5f
            }
            val randomness = random.nextFloat() * 0.28f
            lineDistToMarker + userBonus + randomness
        }
        return scored.first()
    }

    private fun updateBall(dt: Float) {
        val ownerId = ball.ownerId
        if (ownerId != null) {
            val owner = players.firstOrNull { it.id == ownerId } ?: return
            val leadX = owner.x + owner.facingX * 0.085f
            val leadY = owner.y + owner.facingY * 0.085f
            val speed = hypot(owner.vx, owner.vy)
            ball = ball.copy(
                x = leadX,
                y = leadY,
                z = 0f,
                vx = owner.vx,
                vy = owner.vy,
                vz = 0f,
                inFlight = false,
                rollAngle = ball.rollAngle + speed * dt * 11f,
                trailPoints = emptyList(),
            )
            return
        }

        // In-flight ball physics
        var nx = ball.x + ball.vx * dt
        var ny = ball.y + ball.vy * dt
        var nz = ball.z + ball.vz * dt
        var nvz = ball.vz - 1.35f * dt
        if (nz <= 0f) {
            nz = 0f
            nvz = if (abs(nvz) > 0.14f) -nvz * 0.35f else 0f
        }

        // Gentle homing assist toward target teammate so passes feel crisp & responsive
        val target = players.firstOrNull { it.id == ball.targetId && !it.isMarker }
        var vx = ball.vx
        var vy = ball.vy
        if (target != null) {
            val dx = target.x - nx
            val dy = target.y - ny
            val dist = hypot(dx, dy)
            val spd = hypot(vx, vy).coerceAtLeast(1.25f)
            if (dist < 0.14f) {
                // Pass successfully completed!
                completePassTo(target)
                return
            }
            val desiredVx = (dx / dist) * spd
            val desiredVy = (dy / dist) * spd
            val blend = (dt * 7.5f).coerceAtMost(1f)
            vx += (desiredVx - vx) * blend
            vy += (desiredVy - vy) * blend
        }

        // Clamp/bounce off tyre border just in case
        val clamped = clampToPitch(nx, ny, 0.84f)
        if (clamped.first != nx) vx *= -0.7f
        if (clamped.second != ny) vy *= -0.7f
        nx = clamped.first
        ny = clamped.second

        val speedMag = hypot(vx, vy)
        val newTrail = (ball.trailPoints + (nx to ny)).takeLast(9)
        ball = ball.copy(
            x = nx,
            y = ny,
            z = nz,
            vx = vx,
            vy = vy,
            vz = nvz,
            rollAngle = ball.rollAngle + speedMag * dt * 12f,
            trailPoints = newTrail,
        )
    }

    private fun completePassTo(receiver: PlayerEntity) {
        val wasPass = ball.lastPasserId != null && ball.lastPasserId != receiver.id
        ball = ball.copy(
            x = receiver.x + receiver.facingX * 0.085f,
            y = receiver.y + receiver.facingY * 0.085f,
            z = 0f,
            vx = 0f,
            vy = 0f,
            vz = 0f,
            ownerId = receiver.id,
            targetId = null,
            inFlight = false,
            trailPoints = emptyList(),
        )

        if (wasPass) {
            passes += 1
            if (passes > bestStreakThisMatch) bestStreakThisMatch = passes
            val isMilestone = passes % 5 == 0 && passes < targetPasses
            callouts.add(
                FloatingCallout(
                    id = calloutIdSeq++,
                    text = if (isMilestone) "+1  FAST!" else "+1",
                    x = receiver.x,
                    y = receiver.y - 0.14f,
                    age = 0f,
                    maxAge = 0.85f,
                    isGold = isMilestone || receiver.isUser,
                )
            )
            spawnDustBurst(receiver.x, receiver.y, 4, 0xFFF5D8A8)

            // Every 5 passes, marker speeds up!
            val nextLevel = (passes / 5) + 1
            if (nextLevel > markerSpeedLevel && passes < targetPasses) {
                markerSpeedLevel = nextLevel
                bannerText = if (nextLevel == 2) "FASTER MARKER! LVL 2" else "MAX SPEED! LVL 3"
                bannerTimer = 1.6f
                fireEvent(MatchEvent.SPEED_UP)
            }

            if (passes >= targetPasses && !isTrainingMode) {
                finishMatch(won = true)
                return
            } else if (passes >= targetPasses && isTrainingMode) {
                bannerText = "15 PASSES! KEEP GOING!"
                bannerTimer = 1.8f
                passes = 0
                markerSpeedLevel = 1
            }
        }

        // One-touch buffer if player tapped Pass right before receiving
        if (receiver.isUser && passBufferTimer > 0f && !receiver.isMarker) {
            val userIdx = players.indexOfFirst { it.id == USER_ID }
            if (userIdx >= 0) {
                performPassFrom(userIdx, chooseBestTeammateForUser(receiver))
                passBufferTimer = 0f
            }
        }
    }

    private fun checkInterception() {
        if (swapCooldownTimer > 0f || kickGraceTimer > 0f) return
        val markerIdx = players.indexOfFirst { it.isMarker }
        if (markerIdx < 0) return
        val marker = players[markerIdx]

        // Marker can intercept a rolling pass or tackle the ball holder directly
        val interceptRadius = if (marker.isUser) 0.165f else 0.132f
        val dist = hypot(marker.x - ball.x, marker.y - ball.y)
        if (dist <= interceptRadius && ball.z < 0.16f) {
            handleInterception(markerIdx)
        }
    }

    private fun handleInterception(markerIdx: Int) {
        val marker = players[markerIdx]
        screenShake = 1.0f
        swapCooldownTimer = 1.15f
        aiMarkerDazeTimer = 0.8f
        spawnDustBurst(ball.x, ball.y, 16, 0xFFF26419)

        if (!marker.isUser) {
            // Tawanda touched it -> YOU GO IN!
            turnoversThisMatch += 1
            passes = 0
            markerSpeedLevel = 1
            bannerText = "YOU GO IN!"
            bannerTimer = 2.0f
            callouts.add(
                FloatingCallout(
                    id = calloutIdSeq++,
                    text = "INTERCEPTED!",
                    x = marker.x,
                    y = marker.y - 0.16f,
                    age = 0f,
                    maxAge = 1.1f,
                    isAlert = true,
                )
            )

            // Swap USER into red marker in center, former marker joins blue passers at user's home spot
            val userIdx = players.indexOfFirst { it.id == USER_ID }
            if (userIdx >= 0) {
                val userOld = players[userIdx]
                players[userIdx] = userOld.copy(
                    isMarker = true,
                    x = 0f,
                    y = 0f,
                    homeX = 0f,
                    homeY = 0f,
                    holdTimer = 0f,
                    dashTimer = 0f,
                )
                players[markerIdx] = marker.copy(
                    isMarker = false,
                    x = userOld.homeX,
                    y = userOld.homeY,
                    homeX = userOld.homeX,
                    homeY = userOld.homeY,
                    holdTimer = 0f,
                )
            }

            // Give ball to an AI blue passer opposite the user
            val newBallHolder = players.first { !it.isMarker && !it.isUser }
            ball = BallState(
                x = newBallHolder.x,
                y = newBallHolder.y,
                ownerId = newBallHolder.id,
                inFlight = false,
            )
            fireEvent(MatchEvent.INTERCEPT_USER_IN)
        } else {
            // USER won the ball back -> BACK OUT in blue!
            bannerText = "OUT OF THE MIDDLE!"
            bannerTimer = 1.8f
            callouts.add(
                FloatingCallout(
                    id = calloutIdSeq++,
                    text = "WIN IT BACK!",
                    x = marker.x,
                    y = marker.y - 0.16f,
                    age = 0f,
                    maxAge = 1.0f,
                    isGold = true,
                )
            )

            val aiId = players.firstOrNull { !it.isUser && it.id == MARKER_AI_ID }?.id
                ?: players.first { !it.isUser }.id
            val aiIdx = players.indexOfFirst { it.id == aiId }
            val userOld = players[markerIdx]
            val aiOld = players[aiIdx]
            val userHome = perimeterAnchors(venue)[0]

            players[markerIdx] = userOld.copy(
                isMarker = false,
                x = userHome.first,
                y = userHome.second,
                homeX = userHome.first,
                homeY = userHome.second,
                holdTimer = 0f,
            )
            players[aiIdx] = aiOld.copy(
                isMarker = true,
                x = 0f,
                y = 0f,
                homeX = 0f,
                homeY = 0f,
                holdTimer = 0f,
            )
            ball = BallState(
                x = userHome.first,
                y = userHome.second - 0.08f,
                ownerId = USER_ID,
                inFlight = false,
            )
            fireEvent(MatchEvent.INTERCEPT_USER_OUT)
        }
    }

    private fun finishMatch(won: Boolean) {
        status = if (won) MatchStatus.WIN else MatchStatus.TIME_UP
        lastCoinsEarned = if (won) {
            60 + if (turnoversThisMatch == 0) 25 else 0
        } else {
            bestStreakThisMatch * 2
        }
        if (won) {
            fireEvent(MatchEvent.WIN)
            val palette = listOf(0xFFF26419, 0xFFF6B73C, 0xFF1E78D6, 0xFFFBF3E4, 0xFF2FB36D)
            confetti = (0 until 72).map {
                ConfettiPiece(
                    x = random.nextFloat(),
                    y = -random.nextFloat() * 0.4f,
                    vx = (random.nextFloat() - 0.5f) * 0.25f,
                    vy = 0.28f + random.nextFloat() * 0.38f,
                    rotation = random.nextFloat() * 360f,
                    rotSpeed = (random.nextFloat() - 0.5f) * 320f,
                    size = 6f + random.nextFloat() * 7f,
                    colorHex = palette[it % palette.size],
                )
            }.toMutableList()
        }
    }

    private fun updateDust(dt: Float) {
        val iterator = dust.iterator()
        while (iterator.hasNext()) {
            val d = iterator.next()
            val nextLife = d.life + dt
            if (nextLife >= d.maxLife) {
                iterator.remove()
            } else {
                dust[dust.indexOf(d)] = d.copy(
                    x = d.x + d.vx * dt,
                    y = d.y + d.vy * dt,
                    z = max(0f, d.z + d.vz * dt),
                    vz = d.vz - 0.28f * dt,
                    life = nextLife,
                )
            }
        }
    }

    private fun updateCallouts(dt: Float) {
        val nextList = mutableListOf<FloatingCallout>()
        for (c in callouts) {
            val age = c.age + dt
            if (age < c.maxAge) {
                nextList.add(c.copy(age = age, y = c.y - dt * 0.22f))
            }
        }
        callouts = nextList
    }

    private fun updateConfetti(dt: Float) {
        for (i in confetti.indices) {
            val c = confetti[i]
            var ny = c.y + c.vy * dt
            var nx = c.x + (c.vx + sin(elapsedTime * 3f + i) * 0.05f) * dt
            if (ny > 1.15f) {
                ny = -0.1f
                nx = random.nextFloat()
            }
            confetti[i] = c.copy(x = nx, y = ny, rotation = c.rotation + c.rotSpeed * dt)
        }
    }

    private fun spawnDustBurst(x: Float, y: Float, count: Int, colorHex: Long) {
        repeat(count) {
            val angle = random.nextFloat() * (2f * PI.toFloat())
            val spd = 0.14f + random.nextFloat() * 0.34f
            dust.add(
                DustParticle(
                    x = x,
                    y = y,
                    z = 0.02f,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd,
                    vz = 0.18f + random.nextFloat() * 0.22f,
                    life = 0f,
                    maxLife = 0.42f + random.nextFloat() * 0.28f,
                    radius = 0.028f + random.nextFloat() * 0.024f,
                    colorHex = colorHex,
                )
            )
        }
    }

    private fun clampToPitch(x: Float, y: Float, limit: Float): Pair<Float, Float> {
        return when (venue) {
            VenueType.BEHIND_THE_HOUSE -> x.coerceIn(-limit, limit) to y.coerceIn(-limit, limit)
            VenueType.IN_THE_NEIGHBOURHOOD -> {
                val r = hypot(x, y)
                if (r > limit) {
                    (x / r) * limit to (y / r) * limit
                } else {
                    x to y
                }
            }
        }
    }

    private fun pointToSegmentDistance(
        px: Float,
        py: Float,
        ax: Float,
        ay: Float,
        bx: Float,
        by: Float,
    ): Float {
        val abx = bx - ax
        val aby = by - ay
        val lenSq = abx * abx + aby * aby
        if (lenSq < 0.0001f) return hypot(px - ax, py - ay)
        val t = (((px - ax) * abx + (py - ay) * aby) / lenSq).coerceIn(0f, 1f)
        val cx = ax + t * abx
        val cy = ay + t * aby
        return hypot(px - cx, py - cy)
    }

    private fun fireEvent(event: MatchEvent) {
        eventSeq += 1L
        lastEvent = event
    }

    private fun rebuildSnapshot(): MatchSnapshot {
        val user = players.firstOrNull { it.id == USER_ID }
        snapshotCache = MatchSnapshot(
            status = status,
            venue = venue,
            isTrainingMode = isTrainingMode,
            players = players.toList(),
            ball = ball,
            passes = passes,
            targetPasses = targetPasses,
            timeRemainingSeconds = timeRemaining,
            markerSpeedLevel = markerSpeedLevel,
            bestStreakThisMatch = bestStreakThisMatch,
            turnoversThisMatch = turnoversThisMatch,
            lastCoinsEarned = lastCoinsEarned,
            dust = dust.toList(),
            callouts = callouts.toList(),
            confetti = confetti.toList(),
            bannerText = bannerText,
            bannerTimer = bannerTimer,
            screenShake = screenShake,
            userIsMarker = user?.isMarker == true,
            userHasBall = ball.ownerId == USER_ID,
            userDashCooldownRatio = ((user?.dashCooldown ?: 0f) / DASH_COOLDOWN).coerceIn(0f, 1f),
            elapsedTime = elapsedTime,
            eventSeq = eventSeq,
            lastEvent = lastEvent,
        )
        return snapshotCache
    }

    companion object {
        const val USER_ID = "user"
        const val MARKER_AI_ID = "tawanda"
        const val INITIAL_TIME_SECONDS = 169f // 2:49
        const val DASH_DURATION = 0.24f
        const val DASH_COOLDOWN = 2.0f
    }
}
