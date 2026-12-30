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
    private var cameraOffsetX: Float = 0f
    private var cameraOffsetY: Float = 0f
    private var elapsedTime: Float = 0f
    private var kickGraceTimer: Float = 0f
    private var swapCooldownTimer: Float = 0f
    private var calloutIdSeq: Long = 1L
    private var eventSeq: Long = 0L
    private var lastEvent: MatchEvent = MatchEvent.NONE
    private var passBufferTimer: Float = 0f
    private var aiMarkerDazeTimer: Float = 0f
    private var resultCommitted: Boolean = false

    // 360-degree Joystick input (-1..1)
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
        cameraOffsetX = 0f
        cameraOffsetY = 0f
        elapsedTime = 0f
        kickGraceTimer = 0f
        swapCooldownTimer = 0.45f
        passBufferTimer = 0f
        aiMarkerDazeTimer = 0.75f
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
                heightScale = 1.00f,
                buildScale = 1.00f,
                stamina = 1f,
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
                heightScale = 0.95f,
                buildScale = 0.95f,
                stamina = 1f,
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
                heightScale = 0.96f,
                buildScale = 1.12f,
                stamina = 1f,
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
                heightScale = 1.07f,
                buildScale = 0.90f,
                stamina = 1f,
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
                heightScale = 0.92f,
                buildScale = 0.97f,
                stamina = 1f,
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
                heightScale = 1.06f,
                buildScale = 1.08f,
                stamina = 1f,
                speedRating = 89,
                passRating = 76,
                roleLabel = "Pressing Marker",
            ),
        )

        val user = players.first { it.id == USER_ID }
        ball = BallState(
            x = user.x,
            y = user.y - DRIBBLE_DISTANCE,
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
                0.0f to 0.66f,     // YOU (bottom)
                -0.66f to 0.24f,   // Tino (left-bottom)
                -0.56f to -0.56f,  // Kuda (top-left)
                0.56f to -0.56f,   // Blessing (top-right)
                0.66f to 0.24f,    // Rudo (right-bottom)
            )
            VenueType.IN_THE_NEIGHBOURHOOD -> {
                val r = 0.68f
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
            // Stretch lunge toward ball when YOU are the marker!
            if (user.lungeAnim <= 0.1f) {
                val dx = ball.x - user.x
                val dy = ball.y - user.y
                val len = hypot(dx, dy).coerceAtLeast(0.01f)
                players[userIdx] = user.copy(
                    lungeAnim = 1f,
                    vx = user.vx + (dx / len) * 0.42f,
                    vy = user.vy + (dy / len) * 0.42f,
                    facingX = dx / len,
                    facingY = dy / len,
                )
                spawnDustBurst(user.x, user.y, 7, 0xFFE3B781)
            }
            return
        }

        if (ball.ownerId == USER_ID) {
            performPassFrom(userIdx, chooseBestTeammateForUser(user))
            passBufferTimer = 0f
        } else {
            // Crisp one-touch buffer if ball is arriving
            passBufferTimer = 0.28f
        }
    }

    fun triggerDash(forceTowardBall: Boolean = false) {
        if (status != MatchStatus.PLAYING) return
        val userIdx = players.indexOfFirst { it.id == USER_ID }
        if (userIdx < 0) return
        val user = players[userIdx]
        if (user.dashTimer > 0f || user.stamina < DASH_STAMINA_COST) return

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
        val nx = dx / len
        val ny = dy / len
        players[userIdx] = user.copy(
            vx = user.vx * 0.35f + nx * DASH_BURST_SPEED,
            vy = user.vy * 0.35f + ny * DASH_BURST_SPEED,
            dashTimer = DASH_DURATION,
            dashCooldown = DASH_COOLDOWN,
            stamina = (user.stamina - DASH_STAMINA_COST).coerceIn(0f, 1f),
        )
        spawnDustBurst(user.x - nx * 0.04f, user.y - ny * 0.04f, 12, 0xFFDFB07A)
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

        if (status == MatchStatus.WIN) {
            updateCelebrationPlayers(dt)
            updateConfetti(dt)
            updateDust(dt)
            updateCallouts(dt)
            updateCameraLerp(dt)
            return rebuildSnapshot()
        }

        if (status == MatchStatus.TIME_UP) {
            updateEliminatedWalkOff(dt)
            updateDust(dt)
            updateCallouts(dt)
            updateCameraLerp(dt)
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

        updatePlayers(dt)
        resolvePlayerCollisions()
        updateCallingForBallFlags()
        updateBall(dt)
        checkInterception()
        updateDust(dt)
        updateCallouts(dt)
        updateCameraLerp(dt)

        return rebuildSnapshot()
    }

    private fun updatePlayers(dt: Float) {
        val markerSpeedBase = if (isTrainingMode) 0.42f else 0.51f
        val speedScale = 1f + (markerSpeedLevel - 1) * 0.22f
        val markerAiMaxSpeed = markerSpeedBase * speedScale

        val ballOwner = players.firstOrNull { it.id == ball.ownerId }

        for (i in players.indices) {
            val p = players[i]
            val newCooldown = max(0f, p.dashCooldown - dt)
            val newDash = max(0f, p.dashTimer - dt)
            val newKick = max(0f, p.kickAnim - dt * 4.5f)
            val newLunge = max(0f, p.lungeAnim - dt * 3.4f)
            val newControl = max(0f, p.controlAnim - dt * 3.8f)

            // Smooth stamina regeneration
            val currentSpeed = hypot(p.vx, p.vy)
            val staminaRegen = when {
                newDash > 0f -> 0f
                currentSpeed > 0.45f -> 0.14f
                else -> 0.30f
            }
            val nextStamina = (p.stamina + staminaRegen * dt).coerceIn(0f, 1f)

            var vx = p.vx
            var vy = p.vy
            var holdTimer = p.holdTimer
            var facingX = p.facingX
            var facingY = p.facingY
            var lungeAnim = newLunge
            var dribbleSide = p.dribbleSide

            if (p.isUser) {
                val inputMag = hypot(joyX, joyY)
                val maxSpd = if (p.isMarker) 0.78f else 0.70f
                if (newDash > 0f) {
                    // Maintain burst direction smoothly while dashing
                    val targetX = if (inputMag > 0.12f) joyX / inputMag else facingX
                    val targetY = if (inputMag > 0.12f) joyY / inputMag else facingY
                    val targetVx = targetX * DASH_BURST_SPEED
                    val targetVy = targetY * DASH_BURST_SPEED
                    vx += (targetVx - vx) * (dt * 7.5f).coerceAtMost(1f)
                    vy += (targetVy - vy) * (dt * 7.5f).coerceAtMost(1f)
                } else if (inputMag > 0.06f) {
                    val dirX = joyX / inputMag
                    val dirY = joyY / inputMag

                    // Gradual turn rate: slow down slightly when reversing sharply
                    val velMag = hypot(vx, vy)
                    if (velMag > 0.30f) {
                        val dotCut = (vx / velMag) * dirX + (vy / velMag) * dirY
                        if (dotCut < -0.25f) {
                            // Sharp cut on dirt -> kick up slide dust!
                            spawnDustBurst(p.x, p.y, 4, 0xFFD9AA74)
                        }
                    }

                    val targetVx = dirX * maxSpd * inputMag.coerceIn(0f, 1f)
                    val targetVy = dirY * maxSpd * inputMag.coerceIn(0f, 1f)
                    val accel = 6.2f // smooth acceleration curve
                    vx += (targetVx - vx) * (dt * accel).coerceAtMost(1f)
                    vy += (targetVy - vy) * (dt * accel).coerceAtMost(1f)
                } else {
                    // Smooth stopping with small natural slide on dirt
                    val friction = (1f - dt * 4.8f).coerceAtLeast(0f)
                    vx *= friction
                    vy *= friction
                    if (hypot(vx, vy) < 0.015f) {
                        vx = 0f
                        vy = 0f
                    }
                }

                // Gradual turning toward movement direction (never snaps instantaneously)
                val spdAfter = hypot(vx, vy)
                if (spdAfter > 0.06f) {
                    val turned = turnToward(facingX, facingY, vx / spdAfter, vy / spdAfter, USER_TURN_RATE * dt)
                    facingX = turned.first
                    facingY = turned.second
                } else if (ball.ownerId != p.id) {
                    // Face toward ball smoothly when standing still
                    val bdx = ball.x - p.x
                    val bdy = ball.y - p.y
                    val bl = hypot(bdx, bdy).coerceAtLeast(0.01f)
                    val turned = turnToward(facingX, facingY, bdx / bl, bdy / bl, 5.2f * dt)
                    facingX = turned.first
                    facingY = turned.second
                }
            } else if (p.isMarker) {
                // Marker AI (Tawanda): chases BALL CARRIER (not ball center) when carried, intercepts flight when kicked
                if (aiMarkerDazeTimer <= 0f) {
                    val chaseX: Float
                    val chaseY: Float
                    if (ballOwner != null) {
                        // Chase slightly in front of ball carrier to cut the lane
                        chaseX = ballOwner.x + ballOwner.facingX * 0.05f
                        chaseY = ballOwner.y + ballOwner.facingY * 0.05f
                    } else {
                        // Ball rolling -> sprint toward intercepted path point
                        chaseX = ball.x + ball.vx * 0.16f
                        chaseY = ball.y + ball.vy * 0.16f
                    }

                    val dx = chaseX - p.x
                    val dy = chaseY - p.y
                    val dist = hypot(dx, dy).coerceAtLeast(0.001f)
                    val dirX = dx / dist
                    val dirY = dy / dist

                    // Turn gradually & slow down naturally when needing to turn sharply!
                    val turned = turnToward(facingX, facingY, dirX, dirY, (MARKER_TURN_RATE + markerSpeedLevel * 0.7f) * dt)
                    facingX = turned.first
                    facingY = turned.second

                    val alignDot = (facingX * dirX + facingY * dirY).coerceIn(-1f, 1f)
                    val turnSlowFactor = 0.42f + 0.58f * ((alignDot + 1f) * 0.5f)
                    val desiredSpd = markerAiMaxSpeed * turnSlowFactor

                    val targetVx = dirX * desiredSpd
                    val targetVy = dirY * desiredSpd
                    val prevMag = hypot(vx, vy)
                    if (prevMag > 0.30f && (vx / prevMag) * dirX + (vy / prevMag) * dirY < -0.35f) {
                        spawnDustBurst(p.x, p.y, 4, 0xFFD9AA74)
                    }

                    vx += (targetVx - vx) * (dt * 4.8f).coerceAtMost(1f)
                    vy += (targetVy - vy) * (dt * 4.8f).coerceAtMost(1f)

                    // Stretch leg to intercept when ball comes within lunge range!
                    val ballDist = hypot(ball.x - p.x, ball.y - p.y)
                    if (ballDist < 0.24f && lungeAnim <= 0.05f && kickGraceTimer <= 0f && swapCooldownTimer <= 0f) {
                        lungeAnim = 1f
                        vx += dirX * 0.20f
                        vy += dirY * 0.20f
                        spawnDustBurst(p.x, p.y, 5, 0xFFE3B781)
                    }
                } else {
                    // Brief recovery slide after swap/turnover
                    val friction = (1f - dt * 4.5f).coerceAtLeast(0f)
                    vx *= friction
                    vy *= friction
                }
            } else {
                // Teammates stay around square positions, taking small steps to create open passing angles
                val marker = players.firstOrNull { it.isMarker }
                val tangX = -p.homeY
                val tangY = p.homeX
                val tangLen = hypot(tangX, tangY).coerceAtLeast(0.01f)
                val unitTx = tangX / tangLen
                val unitTy = tangY / tangLen

                // Small intelligent shift away from Tawanda's line to open the angle
                var angleShift = sin(elapsedTime * (0.85f + p.number * 0.05f) + p.number * 1.4f) * 0.11f
                if (marker != null && ballOwner != null && ballOwner.id != p.id) {
                    val mDist = hypot(marker.x - p.x, marker.y - p.y)
                    if (mDist < 0.6f) {
                        val sideSign = ((marker.x - p.x) * unitTx + (marker.y - p.y) * unitTy)
                        angleShift += if (sideSign >= 0f) -0.10f else 0.10f
                    }
                }
                angleShift = angleShift.coerceIn(-0.18f, 0.18f)

                val desiredX = p.homeX + unitTx * angleShift
                val desiredY = p.homeY + unitTy * angleShift
                val dx = desiredX - p.x
                val dy = desiredY - p.y
                val dist = hypot(dx, dy)
                if (dist > 0.02f) {
                    val moveSpd = min(0.36f, dist * 1.9f)
                    val targetVx = (dx / dist) * moveSpd
                    val targetVy = (dy / dist) * moveSpd
                    vx += (targetVx - vx) * (dt * 4.5f).coerceAtMost(1f)
                    vy += (targetVy - vy) * (dt * 4.5f).coerceAtMost(1f)
                } else {
                    vx *= (1f - dt * 5f).coerceAtLeast(0f)
                    vy *= (1f - dt * 5f).coerceAtLeast(0f)
                }

                // Always gradually turn face toward ball
                val bdx = ball.x - p.x
                val bdy = ball.y - p.y
                val bl = hypot(bdx, bdy).coerceAtLeast(0.01f)
                val turned = turnToward(facingX, facingY, bdx / bl, bdy / bl, 6.0f * dt)
                facingX = turned.first
                facingY = turned.second

                // AI passer settles first touch, briefly evaluates, then passes cleanly
                if (ball.ownerId == p.id) {
                    holdTimer += dt
                    val holdLimit = max(0.62f, 0.98f - (markerSpeedLevel - 1) * 0.11f)
                    if (holdTimer >= holdLimit && newControl < 0.35f) {
                        val target = chooseTeammateForAi(p)
                        players[i] = p.copy(
                            vx = vx,
                            vy = vy,
                            facingX = facingX,
                            facingY = facingY,
                            holdTimer = 0f,
                            stamina = nextStamina,
                            dashCooldown = newCooldown,
                            dashTimer = newDash,
                            kickAnim = newKick,
                            lungeAnim = lungeAnim,
                            controlAnim = newControl,
                        )
                        performPassFrom(i, target)
                        continue
                    }
                } else {
                    holdTimer = 0f
                }
            }

            // Integrate position & collide strictly with walls / tyres
            var nx = p.x + vx * dt
            var ny = p.y + vy * dt
            val limit = if (p.isMarker) 0.72f else 0.77f
            val clamped = clampToPitch(nx, ny, limit)
            if (clamped.first != nx) vx *= -0.18f
            if (clamped.second != ny) vy *= -0.18f
            nx = clamped.first
            ny = clamped.second

            val finalSpeed = hypot(vx, vy)
            val prevPhase = p.walkPhase
            val nextWalk = if (finalSpeed > 0.045f) {
                p.walkPhase + dt * (5.2f + finalSpeed * 9.5f)
            } else {
                p.walkPhase + dt * 2.2f // subtle gentle idle rhythm
            }

            // Alternate left/right foot dribble touch when ball is owned and moving
            if (ball.ownerId == p.id && finalSpeed > 0.10f) {
                val prevSin = sin(prevPhase)
                val currSin = sin(nextWalk)
                if (prevSin * currSin <= 0f) {
                    dribbleSide = -dribbleSide
                }
            }

            // Dust puffs under sprinting / dashing / sliding feet
            val dustChance = when {
                newDash > 0f -> 30f
                finalSpeed > 0.50f -> 8.5f
                else -> 0f
            }
            if (dustChance > 0f && random.nextFloat() < dt * dustChance) {
                dust.add(
                    DustParticle(
                        x = nx + (random.nextFloat() - 0.5f) * 0.055f,
                        y = ny + (random.nextFloat() - 0.5f) * 0.045f,
                        z = 0.01f,
                        vx = -vx * 0.22f + (random.nextFloat() - 0.5f) * 0.12f,
                        vy = -vy * 0.22f + (random.nextFloat() - 0.5f) * 0.12f,
                        vz = 0.14f + random.nextFloat() * 0.16f,
                        life = 0f,
                        maxLife = 0.36f + random.nextFloat() * 0.26f,
                        radius = 0.025f + random.nextFloat() * 0.018f,
                        colorHex = 0xFFE3B680,
                    )
                )
            }

            // Compute banking turnLean smoothly from facing cross-product with velocity direction
            val speedForTurn = hypot(vx, vy)
            val targetTurnLean = if (speedForTurn > 0.14f) {
                val cross = (p.facingX * (vy / speedForTurn) - p.facingY * (vx / speedForTurn)).coerceIn(-1f, 1f)
                (cross * (speedForTurn * 1.45f).coerceIn(0f, 1f)).coerceIn(-1f, 1f)
            } else {
                0f
            }
            val nextTurnLean = p.turnLean + (targetTurnLean - p.turnLean) * (dt * 11f).coerceAtMost(1f)
            val nextSlumped = p.isSlumped && swapCooldownTimer > 0.05f

            players[i] = p.copy(
                x = nx,
                y = ny,
                vx = vx,
                vy = vy,
                facingX = facingX,
                facingY = facingY,
                walkPhase = nextWalk,
                kickAnim = newKick,
                lungeAnim = lungeAnim,
                controlAnim = newControl,
                turnLean = nextTurnLean,
                isSlumped = nextSlumped,
                dashTimer = newDash,
                dashCooldown = newCooldown,
                stamina = nextStamina,
                dribbleSide = dribbleSide,
                holdTimer = holdTimer,
            )
        }
    }

    /**
     * Prevents any two players from passing through each other with smooth circle separation.
     */
    private fun resolvePlayerCollisions() {
        val minDist = PLAYER_COLLISION_RADIUS * 2f
        for (i in 0 until players.size) {
            for (j in i + 1 until players.size) {
                val a = players[i]
                val b = players[j]
                val dx = b.x - a.x
                val dy = b.y - a.y
                val dist = hypot(dx, dy)
                if (dist < minDist && dist > 0.0001f) {
                    val overlap = (minDist - dist) * 0.52f
                    val nx = dx / dist
                    val ny = dy / dist
                    val ca = clampToPitch(a.x - nx * overlap, a.y - ny * overlap, 0.77f)
                    val cb = clampToPitch(b.x + nx * overlap, b.y + ny * overlap, 0.77f)

                    // Dampen relative velocity along collision normal
                    val relVn = (b.vx - a.vx) * nx + (b.vy - a.vy) * ny
                    val impulse = if (relVn < 0f) -relVn * 0.45f else 0f

                    players[i] = a.copy(
                        x = ca.first,
                        y = ca.second,
                        vx = a.vx - nx * impulse,
                        vy = a.vy - ny * impulse,
                    )
                    players[j] = b.copy(
                        x = cb.first,
                        y = cb.second,
                        vx = b.vx + nx * impulse,
                        vy = b.vy + ny * impulse,
                    )
                }
            }
        }
    }

    private fun updateCallingForBallFlags() {
        val owner = players.firstOrNull { it.id == ball.ownerId }
        val marker = players.firstOrNull { it.isMarker }
        for (i in players.indices) {
            val p = players[i]
            val shouldCall = !p.isMarker &&
                !p.isUser &&
                owner != null &&
                owner.id != p.id &&
                (marker == null || pointToSegmentDistance(marker.x, marker.y, owner.x, owner.y, p.x, p.y) > 0.22f)
            if (p.callingForBall != shouldCall) {
                players[i] = p.copy(callingForBall = shouldCall)
            }
        }
    }

    private fun performPassFrom(passerIdx: Int, target: PlayerEntity) {
        val passer = players[passerIdx]
        val dx = target.x - passer.x
        val dy = target.y - passer.y
        val dist = hypot(dx, dy).coerceAtLeast(0.05f)
        // Ground pass scaled so friction carries it crisply to the receiver's feet!
        val passSpeed = (1.58f + dist * 0.46f + (markerSpeedLevel - 1) * 0.10f).coerceIn(1.5f, 2.35f)

        players[passerIdx] = passer.copy(
            kickAnim = 1f,
            facingX = dx / dist,
            facingY = dy / dist,
            holdTimer = 0f,
        )

        ball = ball.copy(
            x = passer.x + (dx / dist) * 0.11f,
            y = passer.y + (dy / dist) * 0.11f,
            z = 0.01f,
            vx = (dx / dist) * passSpeed,
            vy = (dy / dist) * passSpeed,
            vz = 0.0f, // clean crisp ground pass!
            ownerId = null,
            lastPasserId = passer.id,
            targetId = target.id,
            inFlight = true,
            trailPoints = listOf(passer.x to passer.y),
        )
        kickGraceTimer = 0.17f
        spawnDustBurst(passer.x + (dx / dist) * 0.10f, passer.y + (dy / dist) * 0.10f, 6, 0xFFE8C696)
        fireEvent(MatchEvent.PASS)
    }

    private fun chooseBestTeammateForUser(user: PlayerEntity): PlayerEntity {
        val candidates = players.filter { !it.isMarker && it.id != user.id }
        val aimMag = hypot(joyX, joyY)
        if (aimMag > 0.30f) {
            val aimNx = joyX / aimMag
            val aimNy = joyY / aimMag
            val aimed = candidates.maxByOrNull { c ->
                val dx = c.x - user.x
                val dy = c.y - user.y
                val len = hypot(dx, dy).coerceAtLeast(0.01f)
                val dot = (dx / len) * aimNx + (dy / len) * aimNy
                dot - len * 0.14f
            }
            if (aimed != null) return aimed
        }
        return candidates.minBy { hypot(it.x - user.x, it.y - user.y) }
    }

    private fun chooseTeammateForAi(passer: PlayerEntity): PlayerEntity {
        val marker = players.firstOrNull { it.isMarker }
        val candidates = players.filter { !it.isMarker && it.id != passer.id }
        return candidates.maxBy { target ->
            val userBonus = if (target.isUser) 0.44f else 0f
            val lineDist = if (marker != null) {
                pointToSegmentDistance(marker.x, marker.y, passer.x, passer.y, target.x, target.y)
            } else {
                0.5f
            }
            lineDist + userBonus + random.nextFloat() * 0.24f
        }
    }

    private fun updateBall(dt: Float) {
        val ownerId = ball.ownerId
        if (ownerId != null) {
            val owner = players.firstOrNull { it.id == ownerId } ?: return
            val speed = hypot(owner.vx, owner.vy)
            // Dribble: ~0.5m (0.115 world units) ahead of feet, alternating subtle left/right foot touches!
            val lateralX = -owner.facingY
            val lateralY = owner.facingX
            val touchWiggle = if (speed > 0.08f) sin(owner.walkPhase) * 0.022f * owner.dribbleSide else 0f
            val firstTouchPop = if (owner.controlAnim > 0.1f) sin(owner.controlAnim * PI.toFloat()) * 0.025f else 0f
            val leadDist = DRIBBLE_DISTANCE + if (speed > 0.3f) 0.018f else 0f
            val leadX = owner.x + owner.facingX * leadDist + lateralX * touchWiggle
            val leadY = owner.y + owner.facingY * leadDist + lateralY * touchWiggle

            ball = ball.copy(
                x = leadX,
                y = leadY,
                z = firstTouchPop,
                vx = owner.vx,
                vy = owner.vy,
                vz = 0f,
                inFlight = false,
                rollAngle = ball.rollAngle + speed * dt * 13f,
                trailPoints = emptyList(),
            )
            return
        }

        // Ground pass physics with realistic dirt friction
        var vx = ball.vx
        var vy = ball.vy
        val speedBefore = hypot(vx, vy)
        if (speedBefore > 0.001f) {
            val drag = max(0f, 1f - GROUND_FRICTION * dt)
            vx *= drag
            vy *= drag
        }

        var nx = ball.x + vx * dt
        var ny = ball.y + vy * dt
        var nz = ball.z + ball.vz * dt
        var nvz = ball.vz - 1.35f * dt
        if (nz <= 0f) {
            nz = 0f
            nvz = 0f
        }

        // Check receiver first touch control
        val target = players.firstOrNull { it.id == ball.targetId && !it.isMarker }
        if (target != null) {
            val dx = target.x - nx
            val dy = target.y - ny
            val dist = hypot(dx, dy)
            if (dist < 0.145f) {
                completePassTo(target)
                return
            }
            // Subtle rolling steering only if ball is close enough so ground passes stay readable
            val spd = hypot(vx, vy)
            if (spd > 0.3f && dist < 0.65f) {
                val blend = (dt * 3.8f).coerceAtMost(1f)
                val desiredVx = (dx / dist) * spd
                val desiredVy = (dy / dist) * spd
                vx += (desiredVx - vx) * blend
                vy += (desiredVy - vy) * blend
            }
        }

        // Ball bounces solidly off walls & tyres!
        val wallLimit = 0.84f
        val clamped = clampToPitch(nx, ny, wallLimit)
        if (clamped.first != nx) {
            vx = -vx * WALL_BOUNCE_RESTITUTION
            spawnDustBurst(clamped.first, clamped.second, 5, 0xFFDAB080)
        }
        if (clamped.second != ny) {
            vy = -vy * WALL_BOUNCE_RESTITUTION
            spawnDustBurst(clamped.first, clamped.second, 5, 0xFFDAB080)
        }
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
            rollAngle = ball.rollAngle + speedMag * dt * 14f,
            trailPoints = newTrail,
        )

        // If a deflected/slowed ball stops near any non-marker player, they pick it up cleanly
        if (speedMag < 0.25f) {
            val closest = players.filter { !it.isMarker }.minByOrNull { hypot(it.x - nx, it.y - ny) }
            if (closest != null && hypot(closest.x - nx, closest.y - ny) < 0.16f) {
                completePassTo(closest)
            }
        }
    }

    private fun completePassTo(receiver: PlayerEntity) {
        val wasPass = ball.lastPasserId != null && ball.lastPasserId != receiver.id
        val recIdx = players.indexOfFirst { it.id == receiver.id }
        if (recIdx >= 0) {
            // First-touch cushion animation!
            players[recIdx] = players[recIdx].copy(controlAnim = 1f)
        }

        ball = ball.copy(
            x = receiver.x + receiver.facingX * DRIBBLE_DISTANCE,
            y = receiver.y + receiver.facingY * DRIBBLE_DISTANCE,
            z = 0.02f,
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

        // Extended reach while stretching leg in lunge!
        val lungeBonus = if (marker.lungeAnim > 0.2f) 0.045f else 0f
        val baseRadius = if (marker.isUser) 0.155f else 0.128f
        val interceptRadius = baseRadius + lungeBonus
        val dist = hypot(marker.x - ball.x, marker.y - ball.y)
        if (dist <= interceptRadius) {
            handleInterception(markerIdx)
        }
    }

    private fun handleInterception(markerIdx: Int) {
        val marker = players[markerIdx]
        swapCooldownTimer = 1.2f
        aiMarkerDazeTimer = 0.85f
        spawnDustBurst(ball.x, ball.y, 16, 0xFFF26419)

        if (!marker.isUser) {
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

            val userIdx = players.indexOfFirst { it.id == USER_ID }
            if (userIdx >= 0) {
                val userOld = players[userIdx]
                players[userIdx] = userOld.copy(
                    isMarker = true,
                    x = 0f,
                    y = 0f,
                    vx = 0f,
                    vy = 0f,
                    homeX = 0f,
                    homeY = 0f,
                    holdTimer = 0f,
                    dashTimer = 0f,
                    lungeAnim = 0f,
                    isSlumped = true,
                )
                players[markerIdx] = marker.copy(
                    isMarker = false,
                    x = userOld.homeX,
                    y = userOld.homeY,
                    vx = 0f,
                    vy = 0f,
                    homeX = userOld.homeX,
                    homeY = userOld.homeY,
                    holdTimer = 0f,
                    lungeAnim = 0f,
                    isSlumped = false,
                )
            }

            val newBallHolder = players.first { !it.isMarker && !it.isUser }
            ball = BallState(
                x = newBallHolder.x,
                y = newBallHolder.y,
                ownerId = newBallHolder.id,
                inFlight = false,
            )
            fireEvent(MatchEvent.INTERCEPT_USER_IN)
        } else {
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
                vx = 0f,
                vy = 0f,
                homeX = userHome.first,
                homeY = userHome.second,
                holdTimer = 0f,
                lungeAnim = 0f,
                isSlumped = false,
            )
            players[aiIdx] = aiOld.copy(
                isMarker = true,
                x = 0f,
                y = 0f,
                vx = 0f,
                vy = 0f,
                homeX = 0f,
                homeY = 0f,
                holdTimer = 0f,
                lungeAnim = 0f,
                isSlumped = true,
            )
            ball = BallState(
                x = userHome.first,
                y = userHome.second - DRIBBLE_DISTANCE,
                ownerId = USER_ID,
                inFlight = false,
            )
            fireEvent(MatchEvent.INTERCEPT_USER_OUT)
        }
    }

    private fun updateCameraLerp(dt: Float) {
        // Gentle isometric follow toward ball with smooth lerp, zero shake!
        val targetCamX = (ball.x * -0.055f).coerceIn(-0.06f, 0.06f)
        val targetCamY = (ball.y * -0.042f).coerceIn(-0.045f, 0.045f)
        val lerp = (dt * 4.2f).coerceAtMost(1f)
        cameraOffsetX += (targetCamX - cameraOffsetX) * lerp
        cameraOffsetY += (targetCamY - cameraOffsetY) * lerp
    }

    private fun finishMatch(won: Boolean) {
        status = if (won) MatchStatus.WIN else MatchStatus.TIME_UP
        lastCoinsEarned = if (won) {
            60 + if (turnoversThisMatch == 0) 25 else 0
        } else {
            bestStreakThisMatch * 2
        }
        if (won) {
            for (i in players.indices) {
                val p = players[i]
                players[i] = p.copy(
                    vx = 0f,
                    vy = 0f,
                    celebrateAnim = if (!p.isMarker) 0.01f else 0f,
                    isSlumped = p.isMarker,
                    callingForBall = false,
                    facingX = 0f,
                    facingY = 1f,
                )
            }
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
        } else {
            for (i in players.indices) {
                val p = players[i]
                players[i] = p.copy(
                    vx = 0f,
                    vy = 0f,
                    callingForBall = false,
                    isSlumped = p.isMarker,
                    eliminatedWalkOff = if (p.isMarker) 0.01f else 0f,
                    celebrateAnim = 0f,
                )
            }
        }
    }

    private fun updateCelebrationPlayers(dt: Float) {
        for (i in players.indices) {
            val p = players[i]
            if (!p.isMarker) {
                players[i] = p.copy(
                    celebrateAnim = p.celebrateAnim + dt,
                    walkPhase = p.walkPhase + dt * 5.2f,
                    turnLean = p.turnLean * (1f - (dt * 6f).coerceAtMost(1f)),
                )
            } else {
                players[i] = p.copy(
                    eliminatedWalkOff = (p.eliminatedWalkOff + dt * 0.24f).coerceAtMost(1f),
                    walkPhase = p.walkPhase + dt * 3.1f,
                    x = (p.x + dt * 0.22f).coerceAtMost(1.15f),
                    facingX = 1f,
                    facingY = 0.15f,
                    isSlumped = true,
                )
            }
        }
    }

    private fun updateEliminatedWalkOff(dt: Float) {
        for (i in players.indices) {
            val p = players[i]
            if (p.isMarker) {
                val nextProgress = (p.eliminatedWalkOff + dt * 0.30f).coerceAtMost(1f)
                players[i] = p.copy(
                    eliminatedWalkOff = nextProgress,
                    x = (p.x + dt * 0.28f).coerceAtMost(1.22f),
                    y = p.y + (0.08f - p.y) * (dt * 0.8f).coerceAtMost(1f),
                    vx = 0.26f,
                    vy = 0f,
                    facingX = 1f,
                    facingY = 0.2f,
                    walkPhase = p.walkPhase + dt * 3.4f,
                    isSlumped = true,
                    turnLean = 0f,
                )
            } else {
                // Passers relax & bounce gently watching the walk-off
                players[i] = p.copy(
                    vx = 0f,
                    vy = 0f,
                    walkPhase = p.walkPhase + dt * 2.0f,
                    turnLean = p.turnLean * (1f - (dt * 6f).coerceAtMost(1f)),
                )
            }
        }
    }

    private fun updateDust(dt: Float) {
        val next = mutableListOf<DustParticle>()
        for (d in dust) {
            val nl = d.life + dt
            if (nl < d.maxLife) {
                next.add(
                    d.copy(
                        x = d.x + d.vx * dt,
                        y = d.y + d.vy * dt,
                        z = max(0f, d.z + d.vz * dt),
                        vz = d.vz - 0.28f * dt,
                        life = nl,
                    )
                )
            }
        }
        dust = next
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

    private fun turnToward(
        curX: Float,
        curY: Float,
        tgtX: Float,
        tgtY: Float,
        maxRadians: Float,
    ): Pair<Float, Float> {
        val curAng = atan2(curY, curX)
        val tgtAng = atan2(tgtY, tgtX)
        var diff = tgtAng - curAng
        while (diff > PI) diff -= (2.0 * PI).toFloat()
        while (diff < -PI) diff += (2.0 * PI).toFloat()
        val step = diff.coerceIn(-maxRadians, maxRadians)
        val next = curAng + step
        return cos(next) to sin(next)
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
            screenShake = 0f, // strictly no camera shaking!
            cameraOffsetX = cameraOffsetX,
            cameraOffsetY = cameraOffsetY,
            userIsMarker = user?.isMarker == true,
            userHasBall = ball.ownerId == USER_ID,
            userStamina = user?.stamina ?: 1f,
            userDashCooldownRatio = if ((user?.stamina ?: 1f) < DASH_STAMINA_COST) 0.55f else 0f,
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
        const val DRIBBLE_DISTANCE = 0.112f // ~0.5m in front of feet
        const val PLAYER_COLLISION_RADIUS = 0.072f
        const val GROUND_FRICTION = 1.45f
        const val WALL_BOUNCE_RESTITUTION = 0.68f
        const val DASH_DURATION = 0.28f
        const val DASH_BURST_SPEED = 1.38f
        const val DASH_COOLDOWN = 0.45f
        const val DASH_STAMINA_COST = 0.42f
        const val USER_TURN_RATE = 9.5f
        const val MARKER_TURN_RATE = 6.2f
    }
}
