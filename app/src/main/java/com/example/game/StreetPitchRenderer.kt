package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import com.example.model.BallState
import com.example.model.MatchSnapshot
import com.example.model.PlayerEntity
import com.example.model.ShopItem
import com.example.model.VenueType
import com.example.ui.theme.BrickRed
import com.example.ui.theme.BrickShadow
import com.example.ui.theme.ChalkCream
import com.example.ui.theme.DirtOchreDark
import com.example.ui.theme.DirtOchreLight
import com.example.ui.theme.DirtOchreMid
import com.example.ui.theme.GrassDry
import com.example.ui.theme.MarkerRed
import com.example.ui.theme.MarkerRedLight
import com.example.ui.theme.RoofRust
import com.example.ui.theme.SunGold
import com.example.ui.theme.TyreCharcoal
import com.example.ui.theme.TyreHighlight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private class IsoProjector(
    val width: Float,
    val height: Float,
    val shakeX: Float,
    val shakeY: Float,
) {
    val centerX = width * 0.5f + shakeX
    val centerY = height * 0.55f + shakeY
    val pitchHalfW = width * 0.44f
    val pitchHalfH = height * 0.255f

    fun project(wx: Float, wy: Float, wz: Float = 0f): Offset {
        val perspective = 1f + wy * 0.16f
        val sx = centerX + wx * pitchHalfW * perspective
        val sy = centerY + wy * pitchHalfH * (0.94f + wy * 0.08f) - wz * pitchHalfH * 1.1f
        return Offset(sx, sy)
    }

    fun scaleAt(wy: Float): Float = (0.86f + wy * 0.18f) * (width / 412f).coerceIn(0.8f, 1.35f)
}

private val labelTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    textAlign = Paint.Align.CENTER
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
}

private val labelBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
private val calloutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    textAlign = Paint.Align.CENTER
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    setShadowLayer(6f, 0f, 3f, 0xCC1A0C06.toInt())
}

fun DrawScope.drawStreetRondoScene(
    snapshot: MatchSnapshot,
    equippedKit: ShopItem,
    equippedBall: ShopItem,
) {
    val shakeAmt = snapshot.screenShake * 10f
    val shakeX = if (shakeAmt > 0.1f) sin(snapshot.elapsedTime * 55f) * shakeAmt else 0f
    val shakeY = if (shakeAmt > 0.1f) cos(snapshot.elapsedTime * 48f) * shakeAmt * 0.7f else 0f
    val proj = IsoProjector(size.width, size.height, shakeX, shakeY)

    // 1. Warm afternoon township ground & golden sun sky
    drawWarmBackdrop(proj, snapshot.venue)

    // 2. Venue architecture & props behind the pitch
    when (snapshot.venue) {
        VenueType.BEHIND_THE_HOUSE -> drawBehindTheHouseEnvironment(proj, snapshot.elapsedTime)
        VenueType.IN_THE_NEIGHBOURHOOD -> drawNeighbourhoodEnvironment(proj, snapshot.elapsedTime)
    }

    // 3. Dust particles on ground
    drawDustParticles(proj, snapshot)

    // 4. Ball flight trail
    drawBallTrail(proj, snapshot.ball, equippedBall)

    // 5. Depth-sorted players + ball so characters naturally overlap in 3D space
    val entities = mutableListOf<Pair<Float, () -> Unit>>()
    for (p in snapshot.players) {
        entities.add(p.y to {
            drawPlayer3D(proj, p, equippedKit, snapshot.ball.ownerId == p.id, snapshot.elapsedTime)
        })
    }
    entities.add((snapshot.ball.y + 0.015f) to {
        drawBall3D(proj, snapshot.ball, equippedBall)
    })
    entities.sortBy { it.first }
    entities.forEach { it.second() }

    // 6. Foreground border tyres so bottom players sit convincingly inside the ring/yard
    when (snapshot.venue) {
        VenueType.BEHIND_THE_HOUSE -> drawHouseForegroundTyres(proj)
        VenueType.IN_THE_NEIGHBOURHOOD -> drawNeighbourhoodForegroundTyres(proj)
    }

    // 7. Floating sunlit dust motes + warm afternoon sunbeam glaze
    drawWarmSunGlaze(proj, snapshot.elapsedTime)

    // 8. Floating world callouts (+1, INTERCEPTED!, etc.)
    drawCallouts(proj, snapshot)

    // 9. Win celebration confetti overlay
    if (snapshot.confetti.isNotEmpty()) {
        drawConfetti(snapshot)
    }
}

private fun DrawScope.drawWarmBackdrop(proj: IsoProjector, venue: VenueType) {
    // Rich sunlit dirt horizon gradient (NO green stadium!)
    drawRect(
        brush = Brush.verticalGradient(
            colors = if (venue == VenueType.BEHIND_THE_HOUSE) {
                listOf(
                    Color(0xFF7B3F22),
                    Color(0xFFA96134),
                    Color(0xFFCA8347),
                    Color(0xFFBD763C),
                    Color(0xFF8C4E27),
                )
            } else {
                listOf(
                    Color(0xFFD99A4E),
                    Color(0xFFBE7437),
                    Color(0xFFC98345),
                    Color(0xFFB36C34),
                    Color(0xFF7A421E),
                )
            }
        )
    )

    // Upper golden sunlight band
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFD166).copy(alpha = 0.28f), Color.Transparent),
            startY = 0f,
            endY = size.height * 0.34f,
        )
    )

    // Textured compacted dirt ground with soft radial warm glow in play zone
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFE7B276).copy(alpha = 0.65f),
                DirtOchreLight.copy(alpha = 0.45f),
                DirtOchreDark.copy(alpha = 0.0f),
            ),
            center = Offset(proj.centerX, proj.centerY),
            radius = proj.pitchHalfW * 1.45f,
        ),
        topLeft = Offset(proj.centerX - proj.pitchHalfW * 1.5f, proj.centerY - proj.pitchHalfH * 1.5f),
        size = Size(proj.pitchHalfW * 3.0f, proj.pitchHalfH * 3.0f),
    )

    // Subtle organic earth patches & worn ruts so the ground looks real, not flat
    val patches = listOf(
        Triple(-0.45f, -0.25f, 0.26f),
        Triple(0.38f, -0.18f, 0.32f),
        Triple(-0.22f, 0.42f, 0.28f),
        Triple(0.45f, 0.38f, 0.22f),
        Triple(0.05f, 0.05f, 0.35f),
        Triple(-0.62f, 0.15f, 0.20f),
    )
    patches.forEachIndexed { idx, (px, py, r) ->
        val c = proj.project(px, py)
        drawOval(
            color = if (idx % 2 == 0) DirtOchreDark.copy(alpha = 0.16f) else Color(0xFFF0C78E).copy(alpha = 0.15f),
            topLeft = Offset(c.x - r * proj.pitchHalfW, c.y - r * proj.pitchHalfH * 0.65f),
            size = Size(r * proj.pitchHalfW * 2f, r * proj.pitchHalfH * 1.3f),
        )
    }

    // Scattered small gravel pebbles
    val pebbles = listOf(
        -0.78f to -0.35f, -0.3f to -0.7f, 0.22f to -0.76f, 0.72f to -0.28f,
        -0.68f to 0.56f, 0.18f to 0.62f, 0.66f to 0.5f, -0.12f to -0.38f,
        0.52f to 0.08f, -0.52f to 0.02f, 0.31f to -0.45f, -0.42f to 0.48f,
    )
    pebbles.forEachIndexed { idx, (px, py) ->
        val p = proj.project(px, py)
        val s = (2.5f + (idx % 3) * 1.3f) * proj.scaleAt(py)
        drawOval(
            color = Color(0xFF4A2C1B).copy(alpha = 0.35f),
            topLeft = Offset(p.x + 2f, p.y + 1.5f),
            size = Size(s * 1.8f, s),
        )
        drawOval(
            color = if (idx % 2 == 0) Color(0xFF8C6952) else Color(0xFFBFA082),
            topLeft = Offset(p.x, p.y),
            size = Size(s * 1.6f, s * 0.9f),
        )
    }
}

private fun DrawScope.drawBehindTheHouseEnvironment(proj: IsoProjector, elapsed: Float) {
    val tl = proj.project(-0.98f, -0.96f)
    val tr = proj.project(0.98f, -0.96f)
    val bl = proj.project(-0.98f, 0.92f)
    val br = proj.project(0.98f, 0.92f)

    // Warm compacted pitch pad inside the yard
    val pitchPath = Path().apply {
        moveTo(tl.x, tl.y)
        lineTo(tr.x, tr.y)
        lineTo(br.x, br.y)
        lineTo(bl.x, bl.y)
        close()
    }
    drawPath(pitchPath, color = DirtOchreMid.copy(alpha = 0.55f))

    // Chalked square rondo box
    val ctl = proj.project(-0.74f, -0.68f)
    val ctr = proj.project(0.74f, -0.68f)
    val cbl = proj.project(-0.74f, 0.72f)
    val cbr = proj.project(0.74f, 0.72f)
    val chalk = Path().apply {
        moveTo(ctl.x, ctl.y)
        lineTo(ctr.x, ctr.y)
        lineTo(cbr.x, cbr.y)
        lineTo(cbl.x, cbl.y)
        close()
    }
    drawPath(chalk, color = ChalkCream.copy(alpha = 0.48f), style = Stroke(width = 4.5f))

    // Center rondo spot ring
    val center = proj.project(0f, 0f)
    drawOval(
        color = ChalkCream.copy(alpha = 0.34f),
        topLeft = Offset(center.x - 42f, center.y - 24f),
        size = Size(84f, 48f),
        style = Stroke(width = 3.5f),
    )

    // Long diagonal shadow cast by the house & brick wall from top-left afternoon sun
    val wallShadow = Path().apply {
        moveTo(tl.x, tl.y)
        lineTo(tr.x, tr.y)
        lineTo(tr.x + 110f, tr.y + 82f)
        lineTo(tl.x + 65f, tl.y + 112f)
        close()
    }
    drawPath(wallShadow, color = Color(0xFF2D1409).copy(alpha = 0.30f))

    // Left brick wall shadow
    val leftWallShadow = Path().apply {
        moveTo(tl.x, tl.y)
        lineTo(bl.x, bl.y)
        lineTo(bl.x + 62f, bl.y + 20f)
        lineTo(tl.x + 76f, tl.y + 34f)
        close()
    }
    drawPath(leftWallShadow, color = Color(0xFF2D1409).copy(alpha = 0.28f))

    // Back brick garden wall
    drawBrickWall(
        startX = proj.centerX - proj.pitchHalfW * 1.15f,
        endX = proj.centerX + proj.pitchHalfW * 1.15f,
        baseY = tl.y - 8f,
        wallHeight = 76f,
    )

    // African township house sitting behind the brick wall
    drawTownshipHouse(
        centerX = proj.centerX - proj.pitchHalfW * 0.14f,
        baseY = tl.y - 68f,
        houseW = proj.pitchHalfW * 1.16f,
        houseH = 92f,
    )

    // Side shed / neighbour roof on far right
    drawTownshipHouse(
        centerX = proj.centerX + proj.pitchHalfW * 0.88f,
        baseY = tl.y - 54f,
        houseW = proj.pitchHalfW * 0.65f,
        houseH = 68f,
        wallColor = Color(0xFFD9B08C),
        roofColor = Color(0xFF6B5344),
    )

    // Washing line strung on the right side of the yard with gently swaying clothes
    val poleL = Offset(proj.centerX + proj.pitchHalfW * 0.44f, tl.y - 10f)
    val poleR = Offset(proj.centerX + proj.pitchHalfW * 0.86f, tl.y + 18f)
    drawLine(Color(0xFF4A2E1A), poleL, Offset(poleL.x, poleL.y - 64f), strokeWidth = 5f)
    drawLine(Color(0xFF4A2E1A), poleR, Offset(poleR.x, poleR.y - 62f), strokeWidth = 5f)
    val lineTopL = Offset(poleL.x, poleL.y - 58f)
    val lineTopR = Offset(poleR.x, poleR.y - 56f)
    drawLine(ChalkCream.copy(alpha = 0.7f), lineTopL, lineTopR, strokeWidth = 2f)
    val clothColors = listOf(Color(0xFFF26419), Color(0xFF2B7CD3), Color(0xFFF6B73C), Color(0xFFF5EFE6))
    clothColors.forEachIndexed { idx, col ->
        val t = (idx + 0.6f) / 4.4f
        val ax = lineTopL.x + (lineTopR.x - lineTopL.x) * t
        val ay = lineTopL.y + (lineTopR.y - lineTopL.y) * t + sin(t * PI).toFloat() * 6f
        val sway = sin(elapsed * 2.2f + idx * 1.1f) * 3.5f
        val cloth = Path().apply {
            moveTo(ax - 8f, ay)
            lineTo(ax + 8f, ay)
            lineTo(ax + 10f + sway, ay + 24f)
            lineTo(ax - 7f + sway, ay + 24f)
            close()
        }
        drawPath(cloth, color = col)
    }

    // Back row of old car tyres framing the yard
    val backTyreXs = listOf(-0.84f, -0.56f, -0.28f, 0.0f, 0.28f, 0.56f, 0.84f)
    backTyreXs.forEach { tx ->
        drawTyre3D(proj.project(tx, -0.92f), proj.scaleAt(-0.92f) * 1.05f, halfBuried = true)
    }

    // Left and right side tyres
    val sideTyreYs = listOf(-0.62f, -0.32f, 0.0f, 0.32f, 0.62f)
    sideTyreYs.forEach { ty ->
        drawTyre3D(proj.project(-0.92f, ty), proj.scaleAt(ty), halfBuried = false)
        drawTyre3D(proj.project(0.92f, ty), proj.scaleAt(ty), halfBuried = false)
    }

    // Potted aloe accents near brick wall
    drawAloePlant(proj.project(-0.90f, -0.80f), proj.scaleAt(-0.80f))
    drawAloePlant(proj.project(0.88f, -0.78f), proj.scaleAt(-0.78f))
}

private fun DrawScope.drawHouseForegroundTyres(proj: IsoProjector) {
    val fgTyreXs = listOf(-0.78f, -0.48f, -0.18f, 0.18f, 0.48f, 0.78f)
    fgTyreXs.forEach { tx ->
        drawTyre3D(proj.project(tx, 0.94f), proj.scaleAt(0.94f) * 1.08f, halfBuried = true)
    }
}

private fun DrawScope.drawNeighbourhoodEnvironment(proj: IsoProjector, elapsed: Float) {
    // Circular packed dirt court inside the tyre ring
    val center = proj.project(0f, 0f)
    drawOval(
        color = DirtOchreLight.copy(alpha = 0.55f),
        topLeft = Offset(center.x - proj.pitchHalfW * 0.94f, center.y - proj.pitchHalfH * 0.92f),
        size = Size(proj.pitchHalfW * 1.88f, proj.pitchHalfH * 1.84f),
    )

    // Chalked circle markings inside the tyre arena
    drawOval(
        color = ChalkCream.copy(alpha = 0.48f),
        topLeft = Offset(center.x - proj.pitchHalfW * 0.78f, center.y - proj.pitchHalfH * 0.76f),
        size = Size(proj.pitchHalfW * 1.56f, proj.pitchHalfH * 1.52f),
        style = Stroke(width = 4.5f),
    )
    drawOval(
        color = ChalkCream.copy(alpha = 0.32f),
        topLeft = Offset(center.x - 46f, center.y - 26f),
        size = Size(92f, 52f),
        style = Stroke(width = 3f),
    )

    // Colourful low township houses framing the upper street circle
    val topBase = proj.project(0f, -0.96f).y - 22f
    drawTownshipHouse(
        centerX = proj.centerX - proj.pitchHalfW * 0.72f,
        baseY = topBase,
        houseW = proj.pitchHalfW * 0.72f,
        houseH = 82f,
        wallColor = Color(0xFF4F8A8B),
        roofColor = Color(0xFF8C4E32),
    )
    drawTownshipHouse(
        centerX = proj.centerX - proj.pitchHalfW * 0.04f,
        baseY = topBase - 14f,
        houseW = proj.pitchHalfW * 0.76f,
        houseH = 92f,
        wallColor = Color(0xFFE5A44E),
        roofColor = Color(0xFF6A4A3A),
    )
    drawTownshipHouse(
        centerX = proj.centerX + proj.pitchHalfW * 0.68f,
        baseY = topBase - 4f,
        houseW = proj.pitchHalfW * 0.70f,
        houseH = 78f,
        wallColor = Color(0xFFC95C3A),
        roofColor = Color(0xFF5A524B),
    )

    // Shade acacia trees casting dappled shadows on the street
    drawAcaciaTree(
        base = Offset(proj.centerX - proj.pitchHalfW * 0.92f, topBase + 56f),
        scale = proj.scaleAt(-0.7f),
        sway = sin(elapsed * 1.4f) * 2.5f,
    )
    drawAcaciaTree(
        base = Offset(proj.centerX + proj.pitchHalfW * 0.94f, topBase + 66f),
        scale = proj.scaleAt(-0.7f) * 0.95f,
        sway = cos(elapsed * 1.2f) * 2.5f,
    )

    // Back half of the circle pitch made of tyres (angles PI .. 2*PI)
    val count = 28
    for (i in 0 until count) {
        val angle = (i.toFloat() / count) * (2f * PI.toFloat())
        val wy = sin(angle) * 0.89f
        if (wy <= 0.15f) {
            val wx = cos(angle) * 0.89f
            drawTyre3D(proj.project(wx, wy), proj.scaleAt(wy) * 0.92f, halfBuried = true)
        }
    }
}

private fun DrawScope.drawNeighbourhoodForegroundTyres(proj: IsoProjector) {
    val count = 28
    for (i in 0 until count) {
        val angle = (i.toFloat() / count) * (2f * PI.toFloat())
        val wy = sin(angle) * 0.89f
        if (wy > 0.15f) {
            val wx = cos(angle) * 0.89f
            drawTyre3D(proj.project(wx, wy), proj.scaleAt(wy) * 0.96f, halfBuried = true)
        }
    }
}

private fun DrawScope.drawBrickWall(
    startX: Float,
    endX: Float,
    baseY: Float,
    wallHeight: Float,
) {
    // Wall shadow strip at base
    drawRect(
        color = Color(0xFF2B1208).copy(alpha = 0.42f),
        topLeft = Offset(startX, baseY - 2f),
        size = Size(endX - startX, 16f),
    )

    // Main brick body
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFB55132), BrickRed, BrickShadow),
            startY = baseY - wallHeight,
            endY = baseY,
        ),
        topLeft = Offset(startX, baseY - wallHeight),
        size = Size(endX - startX, wallHeight),
    )

    // Staggered brick courses
    val rows = 5
    val rowH = wallHeight / rows
    val brickW = 34f
    for (r in 0 until rows) {
        val y = baseY - wallHeight + r * rowH
        drawLine(
            color = BrickShadow.copy(alpha = 0.55f),
            start = Offset(startX, y),
            end = Offset(endX, y),
            strokeWidth = 2f,
        )
        val offsetX = if (r % 2 == 0) 0f else brickW / 2f
        var x = startX + offsetX
        while (x < endX) {
            drawLine(
                color = BrickShadow.copy(alpha = 0.45f),
                start = Offset(x, y),
                end = Offset(x, y + rowH),
                strokeWidth = 1.8f,
            )
            x += brickW
        }
    }

    // Concrete coping cap catching warm sunlight
    drawRect(
        color = Color(0xFFE3C9AD),
        topLeft = Offset(startX - 4f, baseY - wallHeight - 9f),
        size = Size(endX - startX + 8f, 10f),
    )
    drawRect(
        color = Color(0xFF8C6E58),
        topLeft = Offset(startX - 4f, baseY - wallHeight + 1f),
        size = Size(endX - startX + 8f, 4f),
    )
}

private fun DrawScope.drawTownshipHouse(
    centerX: Float,
    baseY: Float,
    houseW: Float,
    houseH: Float,
    wallColor: Color = Color(0xFFE4A262),
    roofColor: Color = RoofRust,
) {
    val left = centerX - houseW * 0.5f
    val top = baseY - houseH

    // Front sunlit facade
    drawRect(
        brush = Brush.horizontalGradient(
            listOf(wallColor, wallColor.copy(alpha = 0.85f), Color(0xFF8C4E2A)),
            startX = left,
            endX = left + houseW,
        ),
        topLeft = Offset(left, top),
        size = Size(houseW, houseH),
    )

    // Door & recessed windows
    val doorW = houseW * 0.16f
    val doorH = houseH * 0.58f
    drawRect(
        color = Color(0xFF422719),
        topLeft = Offset(centerX - doorW * 0.5f, baseY - doorH),
        size = Size(doorW, doorH),
    )
    drawRect(
        color = Color(0xFF693B22),
        topLeft = Offset(centerX - doorW * 0.42f, baseY - doorH + 5f),
        size = Size(doorW * 0.84f, doorH - 6f),
    )

    val winSize = houseH * 0.30f
    listOf(left + houseW * 0.14f, left + houseW * 0.68f).forEach { wx ->
        drawRect(
            color = Color(0xFF332018),
            topLeft = Offset(wx, top + houseH * 0.28f),
            size = Size(winSize, winSize * 0.85f),
        )
        drawRect(
            color = Color(0xFFF6D08A).copy(alpha = 0.35f),
            topLeft = Offset(wx + 3f, top + houseH * 0.28f + 3f),
            size = Size(winSize * 0.42f, winSize * 0.72f),
        )
    }

    // Corrugated tin sloped roof overhanging the wall
    val roofPath = Path().apply {
        moveTo(left - 16f, top + 6f)
        lineTo(left + 8f, top - 34f)
        lineTo(left + houseW - 8f, top - 34f)
        lineTo(left + houseW + 16f, top + 6f)
        close()
    }
    drawPath(
        roofPath,
        brush = Brush.verticalGradient(
            listOf(Color(0xFFA7795B), roofColor, Color(0xFF452E22)),
            startY = top - 34f,
            endY = top + 6f,
        ),
    )
    // Corrugated ridges
    var rx = left - 6f
    while (rx < left + houseW + 6f) {
        drawLine(
            color = ChalkCream.copy(alpha = 0.16f),
            start = Offset(rx, top + 4f),
            end = Offset(rx + 6f, top - 32f),
            strokeWidth = 2f,
        )
        rx += 14f
    }
}

private fun DrawScope.drawTyre3D(pos: Offset, scale: Float, halfBuried: Boolean) {
    val w = 34f * scale
    val h = (if (halfBuried) 20f else 17f) * scale

    // Long afternoon cast shadow
    drawOval(
        color = Color(0xFF210F07).copy(alpha = 0.42f),
        topLeft = Offset(pos.x - w * 0.42f + 10f * scale, pos.y - h * 0.18f + 6f * scale),
        size = Size(w * 1.15f, h * 0.8f),
    )

    if (halfBuried) {
        // Curved upright tyre arch like real African township pitches
        drawArc(
            color = TyreCharcoal,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(pos.x - w * 0.5f, pos.y - h * 0.85f),
            size = Size(w, h * 1.7f),
        )
        drawArc(
            color = TyreHighlight,
            startAngle = 195f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(pos.x - w * 0.46f, pos.y - h * 0.78f),
            size = Size(w * 0.92f, h * 1.56f),
            style = Stroke(width = 4f * scale),
        )
        // Hollow dark rim arch
        drawArc(
            color = Color(0xFF141110),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(pos.x - w * 0.25f, pos.y - h * 0.38f),
            size = Size(w * 0.5f, h * 0.76f),
        )
    } else {
        // Flat-laid tyre stack silhouette
        drawOval(
            color = TyreCharcoal,
            topLeft = Offset(pos.x - w * 0.5f, pos.y - h * 0.35f),
            size = Size(w, h * 0.9f),
        )
        drawOval(
            color = TyreHighlight,
            topLeft = Offset(pos.x - w * 0.5f, pos.y - h * 0.55f),
            size = Size(w, h * 0.8f),
        )
        drawOval(
            color = TyreCharcoal,
            topLeft = Offset(pos.x - w * 0.42f, pos.y - h * 0.48f),
            size = Size(w * 0.84f, h * 0.66f),
        )
        drawOval(
            color = Color(0xFF120F0E),
            topLeft = Offset(pos.x - w * 0.22f, pos.y - h * 0.34f),
            size = Size(w * 0.44f, h * 0.36f),
        )
    }
}

private fun DrawScope.drawAloePlant(pos: Offset, scale: Float) {
    // Terracotta pot
    drawOval(
        color = Color(0xFF281208).copy(alpha = 0.35f),
        topLeft = Offset(pos.x - 10f * scale, pos.y + 4f * scale),
        size = Size(28f * scale, 10f * scale),
    )
    drawRoundRect(
        color = Color(0xFFA84A28),
        topLeft = Offset(pos.x - 11f * scale, pos.y - 10f * scale),
        size = Size(22f * scale, 18f * scale),
        cornerRadius = CornerRadius(4f * scale),
    )
    // Spiky aloe leaves
    listOf(-0.6f, -0.25f, 0.1f, 0.45f, 0.75f).forEach { tilt ->
        val leaf = Path().apply {
            moveTo(pos.x, pos.y - 9f * scale)
            lineTo(pos.x + tilt * 22f * scale, pos.y - 30f * scale + kotlin.math.abs(tilt) * 8f * scale)
            lineTo(pos.x + tilt * 7f * scale + 3f * scale, pos.y - 8f * scale)
            close()
        }
        drawPath(leaf, color = GrassDry)
    }
}

private fun DrawScope.drawAcaciaTree(base: Offset, scale: Float, sway: Float) {
    // Shadow canopy on ground
    drawOval(
        color = Color(0xFF281208).copy(alpha = 0.24f),
        topLeft = Offset(base.x - 10f * scale, base.y + 6f * scale),
        size = Size(92f * scale, 28f * scale),
    )
    // Trunk
    drawLine(
        color = Color(0xFF4D3121),
        start = base,
        end = Offset(base.x + sway * 0.4f, base.y - 72f * scale),
        strokeWidth = 10f * scale,
        cap = StrokeCap.Round,
    )
    // Flat-topped sunlit acacia canopy
    val canopyCenter = Offset(base.x + sway, base.y - 78f * scale)
    drawOval(
        color = Color(0xFF4F6128),
        topLeft = Offset(canopyCenter.x - 56f * scale, canopyCenter.y - 18f * scale),
        size = Size(112f * scale, 34f * scale),
    )
    drawOval(
        color = Color(0xFF7B8E38),
        topLeft = Offset(canopyCenter.x - 44f * scale, canopyCenter.y - 26f * scale),
        size = Size(84f * scale, 26f * scale),
    )
}

private fun DrawScope.drawPlayer3D(
    proj: IsoProjector,
    p: PlayerEntity,
    equippedKit: ShopItem,
    hasBall: Boolean,
    elapsed: Float,
) {
    val foot = proj.project(p.x, p.y)
    val s = proj.scaleAt(p.y) * 1.06f

    // 1. Long directional late-afternoon cast shadow
    val shadowPath = Path().apply {
        moveTo(foot.x - 12f * s, foot.y + 2f * s)
        lineTo(foot.x + 12f * s, foot.y + 2f * s)
        lineTo(foot.x + 42f * s, foot.y + 18f * s)
        lineTo(foot.x + 16f * s, foot.y + 22f * s)
        close()
    }
    drawPath(shadowPath, color = Color(0xFF281108).copy(alpha = 0.34f))
    drawOval(
        color = Color(0xFF200D05).copy(alpha = 0.38f),
        topLeft = Offset(foot.x - 16f * s, foot.y - 7f * s),
        size = Size(32f * s, 14f * s),
    )

    // 2. Crisp white selection ring under YOU (requested!)
    if (p.isUser) {
        val pulse = 1f + sin(elapsed * 5f) * 0.06f
        val rw = 46f * s * pulse
        val rh = 24f * s * pulse
        drawOval(
            color = if (p.isMarker) MarkerRedLight else ChalkCream,
            topLeft = Offset(foot.x - rw * 0.5f, foot.y - rh * 0.5f),
            size = Size(rw, rh),
            style = Stroke(width = 4.2f * s),
        )
        drawOval(
            color = (if (p.isMarker) MarkerRed else ChalkCream).copy(alpha = 0.22f),
            topLeft = Offset(foot.x - rw * 0.5f, foot.y - rh * 0.5f),
            size = Size(rw, rh),
        )
    } else if (hasBall) {
        // Subtle sun-gold ring under ball carrier teammate
        drawOval(
            color = SunGold.copy(alpha = 0.65f),
            topLeft = Offset(foot.x - 20f * s, foot.y - 10f * s),
            size = Size(40f * s, 20f * s),
            style = Stroke(width = 2.6f * s),
        )
    }

    val jerseyColor = if (p.isMarker) MarkerRed else equippedKit.accentColor
    val jerseyTrim = if (p.isMarker) Color(0xFFFFD1D1) else equippedKit.secondaryColor
    val shortsColor = if (p.isMarker) Color(0xFF2B1818) else Color(0xFF14273E)
    val skinColor = Color(p.skinColorHex)

    val stride = sin(p.walkPhase) * 8.5f * s
    val kickForward = sin(p.kickAnim * PI.toFloat()) * 11f * s
    val bob = kotlin.math.abs(cos(p.walkPhase)) * 2.5f * s

    // 3. Animated legs with boots & socks
    val leftFootY = foot.y - bob + stride * 0.55f
    val rightFootY = foot.y - bob - stride * 0.55f - kickForward * 0.35f
    val leftFootX = foot.x - 6f * s + stride * 0.28f
    val rightFootX = foot.x + 6f * s - stride * 0.28f + p.facingX * kickForward * 0.55f

    // Left leg
    drawLine(skinColor, Offset(foot.x - 5.5f * s, foot.y - 22f * s - bob), Offset(leftFootX, leftFootY), 5.5f * s, StrokeCap.Round)
    drawOval(Color(0xFF1B1614), Offset(leftFootX - 4.5f * s, leftFootY - 2.5f * s), Size(9f * s, 5.5f * s))
    // Right leg
    drawLine(skinColor, Offset(foot.x + 5.5f * s, foot.y - 22f * s - bob), Offset(rightFootX, rightFootY), 5.5f * s, StrokeCap.Round)
    drawOval(Color(0xFF1B1614), Offset(rightFootX - 4.5f * s, rightFootY - 2.5f * s), Size(9f * s, 5.5f * s))

    // 4. Shorts
    drawRoundRect(
        color = shortsColor,
        topLeft = Offset(foot.x - 10.5f * s, foot.y - 29f * s - bob),
        size = Size(21f * s, 11.5f * s),
        cornerRadius = CornerRadius(4f * s),
    )

    // 5. Swinging arms
    val armSwing = stride * 0.7f
    drawLine(
        color = skinColor,
        start = Offset(foot.x - 12f * s, foot.y - 44f * s - bob),
        end = Offset(foot.x - 15f * s - armSwing * 0.3f, foot.y - 28f * s - bob + armSwing * 0.45f),
        strokeWidth = 5f * s,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = skinColor,
        start = Offset(foot.x + 12f * s, foot.y - 44f * s - bob),
        end = Offset(foot.x + 15f * s + armSwing * 0.3f, foot.y - 28f * s - bob - armSwing * 0.45f),
        strokeWidth = 5f * s,
        cap = StrokeCap.Round,
    )

    // 6. 3D-shaded torso jersey
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(jerseyColor.copy(alpha = 0.96f), jerseyColor, Color(0xFF1A1212).copy(alpha = 0.45f)),
            startX = foot.x - 12f * s,
            endX = foot.x + 16f * s,
        ),
        topLeft = Offset(foot.x - 12f * s, foot.y - 48f * s - bob),
        size = Size(24f * s, 21f * s),
        cornerRadius = CornerRadius(7f * s),
    )
    // Trim stripe on jersey
    drawLine(
        color = jerseyTrim,
        start = Offset(foot.x - 11f * s, foot.y - 34f * s - bob),
        end = Offset(foot.x + 11f * s, foot.y - 34f * s - bob),
        strokeWidth = 2.5f * s,
    )

    // Dash speed streak aura
    if (p.dashTimer > 0f) {
        drawOval(
            color = SunGold.copy(alpha = 0.42f),
            topLeft = Offset(foot.x - 20f * s, foot.y - 46f * s),
            size = Size(40f * s, 44f * s),
            style = Stroke(width = 3f * s),
        )
    }

    // 7. Head with warm sun rim highlight
    val headCenter = Offset(foot.x, foot.y - 56f * s - bob)
    drawCircle(color = skinColor, radius = 9.5f * s, center = headCenter)
    drawArc(
        color = Color(0xFF1D130E),
        startAngle = 175f,
        sweepAngle = 190f,
        useCenter = true,
        topLeft = Offset(headCenter.x - 9.8f * s, headCenter.y - 10f * s),
        size = Size(19.6f * s, 14f * s),
    )
    // Tiny rim highlight from golden afternoon sun
    drawCircle(
        color = Color(0xFFFFD89B).copy(alpha = 0.35f),
        radius = 3.2f * s,
        center = Offset(headCenter.x - 3.6f * s, headCenter.y - 1.5f * s),
    )

    // 8. Floating crisp name tag above head (TAWANDA / marker in bold red!)
    val label = p.name
    val badgeY = foot.y - 78f * s - bob
    drawContext.canvas.nativeCanvas.apply {
        labelTextPaint.textSize = (12.5f * s).coerceIn(22f, 36f)
        val textW = labelTextPaint.measureText(label)
        val padH = 11f * s
        val pillH = 20f * s
        val pillTop = badgeY - pillH * 0.72f
        val pillBottom = pillTop + pillH

        labelBgPaint.color = when {
            p.isMarker -> 0xE6C62222.toInt()
            p.isUser -> 0xE6142A45.toInt()
            else -> 0xCC1E120C.toInt()
        }
        drawRoundRect(
            foot.x - textW * 0.5f - padH,
            pillTop,
            foot.x + textW * 0.5f + padH,
            pillBottom,
            pillH * 0.5f,
            pillH * 0.5f,
            labelBgPaint,
        )

        if (p.isUser || p.isMarker) {
            labelBgPaint.style = Paint.Style.STROKE
            labelBgPaint.strokeWidth = 2.2f
            labelBgPaint.color = if (p.isMarker) 0xFFFF8888.toInt() else 0xFFFFFFFF.toInt()
            drawRoundRect(
                foot.x - textW * 0.5f - padH,
                pillTop,
                foot.x + textW * 0.5f + padH,
                pillBottom,
                pillH * 0.5f,
                pillH * 0.5f,
                labelBgPaint,
            )
            labelBgPaint.style = Paint.Style.FILL
        }

        labelTextPaint.color = if (p.isMarker) 0xFFFFF5F5.toInt() else 0xFFFBF3E4.toInt()
        drawText(label, foot.x, pillBottom - pillH * 0.25f, labelTextPaint)
    }
}

private fun DrawScope.drawBallTrail(proj: IsoProjector, ball: BallState, equippedBall: ShopItem) {
    if (ball.trailPoints.size < 2) return
    ball.trailPoints.forEachIndexed { idx, (tx, ty) ->
        val alpha = (idx.toFloat() / ball.trailPoints.size) * 0.42f
        val pos = proj.project(tx, ty)
        drawCircle(
            color = equippedBall.accentColor.copy(alpha = alpha),
            radius = (4f + idx * 0.7f) * proj.scaleAt(ty),
            center = pos,
        )
    }
}

private fun DrawScope.drawBall3D(proj: IsoProjector, ball: BallState, equippedBall: ShopItem) {
    val ground = proj.project(ball.x, ball.y, 0f)
    val pos = proj.project(ball.x, ball.y, ball.z)
    val s = proj.scaleAt(ball.y)
    val radius = 10.5f * s

    // Ground shadow stays on dirt and shrinks slightly when ball bounces
    val shadowScale = (1f - ball.z * 0.9f).coerceIn(0.45f, 1f)
    drawOval(
        color = Color(0xFF1D0B04).copy(alpha = 0.45f * shadowScale),
        topLeft = Offset(ground.x - radius * 1.05f * shadowScale + 4f * s, ground.y - radius * 0.45f * shadowScale + 3f * s),
        size = Size(radius * 2.1f * shadowScale, radius * 0.95f * shadowScale),
    )

    // 3D sphere shading
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.95f), equippedBall.accentColor, equippedBall.secondaryColor.copy(alpha = 0.75f)),
            center = Offset(pos.x - radius * 0.35f, pos.y - radius * 0.35f),
            radius = radius * 1.3f,
        ),
        radius = radius,
        center = pos,
    )

    // Rotating classic street football panels
    rotate(degrees = (ball.rollAngle * 57.3f), pivot = pos) {
        drawCircle(
            color = equippedBall.secondaryColor,
            radius = radius * 0.38f,
            center = pos,
        )
        for (i in 0 until 5) {
            val a = i * (2f * PI.toFloat() / 5f)
            val px = pos.x + cos(a) * radius * 0.68f
            val py = pos.y + sin(a) * radius * 0.68f
            drawCircle(
                color = equippedBall.secondaryColor,
                radius = radius * 0.24f,
                center = Offset(px, py),
            )
        }
    }

    drawCircle(
        color = Color(0xFF1A120E).copy(alpha = 0.4f),
        radius = radius,
        center = pos,
        style = Stroke(width = 1.4f),
    )
}

private fun DrawScope.drawDustParticles(proj: IsoProjector, snapshot: MatchSnapshot) {
    for (d in snapshot.dust) {
        val ratio = 1f - (d.life / d.maxLife)
        val pos = proj.project(d.x, d.y, d.z)
        drawCircle(
            color = Color(d.colorHex).copy(alpha = ratio * 0.55f),
            radius = (d.radius * 260f * (1.25f - ratio * 0.4f)) * proj.scaleAt(d.y),
            center = pos,
        )
    }
}

private fun DrawScope.drawWarmSunGlaze(proj: IsoProjector, elapsed: Float) {
    // Subtle sunbeam from top-left corner
    val beam = Path().apply {
        moveTo(0f, 0f)
        lineTo(size.width * 0.45f, 0f)
        lineTo(size.width * 0.92f, size.height * 0.72f)
        lineTo(size.width * 0.16f, size.height * 0.72f)
        close()
    }
    drawPath(
        beam,
        brush = Brush.verticalGradient(
            listOf(Color(0xFFFFD88A).copy(alpha = 0.14f), Color.Transparent)
        ),
    )

    // Floating sunlit dust motes
    for (i in 0 until 14) {
        val mx = ((i * 73f + elapsed * (10f + (i % 4) * 3f)) % size.width)
        val my = ((i * 119f + sin(elapsed * 0.9f + i) * 28f) % (size.height * 0.85f))
        val alpha = 0.16f + 0.12f * sin(elapsed * 2f + i)
        drawCircle(color = Color(0xFFFFE1A8).copy(alpha = alpha), radius = 2f + (i % 3), center = Offset(mx, my))
    }
}

private fun DrawScope.drawCallouts(proj: IsoProjector, snapshot: MatchSnapshot) {
    drawContext.canvas.nativeCanvas.apply {
        for (c in snapshot.callouts) {
            val pos = proj.project(c.x, c.y, 0.25f)
            val progress = c.age / c.maxAge
            val alpha = ((1f - progress) * 255).toInt().coerceIn(0, 255)
            calloutPaint.textSize = if (c.isAlert) 48f else 38f
            calloutPaint.color = when {
                c.isAlert -> android.graphics.Color.argb(alpha, 255, 92, 92)
                c.isGold -> android.graphics.Color.argb(alpha, 255, 214, 96)
                else -> android.graphics.Color.argb(alpha, 255, 245, 224)
            }
            drawText(c.text, pos.x, pos.y, calloutPaint)
        }
    }
}

private fun DrawScope.drawConfetti(snapshot: MatchSnapshot) {
    for (c in snapshot.confetti) {
        val px = c.x * size.width
        val py = c.y * size.height
        withTransform({ rotate(c.rotation, pivot = Offset(px, py)) }) {
            drawRect(
                color = Color(c.colorHex),
                topLeft = Offset(px - c.size, py - c.size * 0.5f),
                size = Size(c.size * 2f, c.size),
            )
        }
    }
}
