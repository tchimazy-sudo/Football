package com.example.game

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.model.BallState
import com.example.model.MatchSnapshot
import com.example.model.PlayerEntity
import com.example.model.ShopItem
import com.example.model.VenueType
import com.example.ui.theme.BrickRed
import com.example.ui.theme.BrickShadow
import com.example.ui.theme.ChalkCream
import com.example.ui.theme.GrassDry
import com.example.ui.theme.MarkerRed
import com.example.ui.theme.MarkerRedLight
import com.example.ui.theme.RoofRust
import com.example.ui.theme.SunGold
import com.example.ui.theme.TyreCharcoal
import com.example.ui.theme.TyreHighlight
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private class IsoProjector(
    val width: Float,
    val height: Float,
    val camOffsetX: Float,
    val camOffsetY: Float,
) {
    val isLandscape = width > height
    // 45-degree isometric camera, wide-view adjusted for landscape so whole yard fits cleanly
    val centerX = width * 0.5f + camOffsetX
    val centerY = (if (isLandscape) height * 0.60f else height * 0.56f) + camOffsetY
    val pitchHalfW = if (isLandscape) width * 0.34f else width * 0.45f
    val pitchHalfH = if (isLandscape) height * 0.30f else height * 0.275f

    fun project(wx: Float, wy: Float, wz: Float = 0f): Offset {
        val perspective = 1f + wy * (if (isLandscape) 0.16f else 0.19f)
        val sx = centerX + wx * pitchHalfW * perspective
        val sy = centerY + wy * pitchHalfH * (0.93f + wy * 0.08f) - wz * pitchHalfH * 1.15f
        return Offset(sx, sy)
    }

    fun scaleAt(wy: Float): Float {
        val base = if (isLandscape) (height / 420f).coerceIn(0.68f, 1.10f) else (width / 412f).coerceIn(0.82f, 1.38f)
        return (0.86f + wy * 0.18f) * base
    }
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

// Cached photographic dirt grain texture (created once, zero per-frame allocations)
private var cachedDirtTexture: ImageBitmap? = null

private fun getOrCreateDirtTexture(): ImageBitmap {
    cachedDirtTexture?.let { return it }
    val w = 320
    val h = 320
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val rng = Random(4207)

    // Smooth low-frequency dust patches using value-noise grid
    val grid = 16
    val noise = FloatArray(grid * grid) { rng.nextFloat() }
    val fineGrid = 32
    val fineNoise = FloatArray(fineGrid * fineGrid) { rng.nextFloat() }

    fun sample(arr: FloatArray, g: Int, u: Float, v: Float): Float {
        val gx = u * g
        val gy = v * g
        val x0 = gx.toInt() % g
        val y0 = gy.toInt() % g
        val x1 = (x0 + 1) % g
        val y1 = (y0 + 1) % g
        val fx = gx - gx.toInt()
        val fy = gy - gy.toInt()
        val sx = fx * fx * (3f - 2f * fx)
        val sy = fy * fy * (3f - 2f * fy)
        val a = arr[y0 * g + x0]
        val b = arr[y0 * g + x1]
        val c = arr[y1 * g + x0]
        val d = arr[y1 * g + x1]
        return (a + (b - a) * sx) + ((c + (d - c) * sx) - (a + (b - a) * sx)) * sy
    }

    val pixels = IntArray(w * h)
    for (y in 0 until h) {
        val v = y.toFloat() / h
        for (x in 0 until w) {
            val u = x.toFloat() / w
            val n1 = sample(noise, grid, u, v)
            val n2 = sample(fineNoise, fineGrid, u, v)
            val grit = (rng.nextFloat() - 0.5f) * 0.14f
            val shade = (n1 * 0.55f + n2 * 0.45f + grit).coerceIn(0f, 1f)

            // Warm dusty brown earth range: deep reddish earth -> sunlit ochre sand
            val r = (142 + shade * 68).toInt().coerceIn(0, 255)
            val g = (88 + shade * 56).toInt().coerceIn(0, 255)
            val b = (49 + shade * 38).toInt().coerceIn(0, 255)
            pixels[y * w + x] = android.graphics.Color.rgb(r, g, b)
        }
    }
    bmp.setPixels(pixels, 0, w, 0, 0, w, h)
    val image = bmp.asImageBitmap()
    cachedDirtTexture = image
    return image
}

private enum class HairStyle {
    SHORT_CUT,
    DREADLOCKS,
    BALD,
    CAP,
    HIGH_FADE,
}

private data class StreetOutfit(
    val shirtColor: Color,
    val shirtShade: Color,
    val shirtHighlight: Color,
    val shortsColor: Color,
    val shortsShade: Color,
    val skinColor: Color,
    val skinShade: Color,
    val skinHighlight: Color,
    val bootColor: Color,
    val bootAccent: Color,
    val sockColor: Color,
    val hairStyle: HairStyle,
    val hairColor: Color,
    val isVest: Boolean = false,
    val capColor: Color = Color(0xFF2B2D42),
)

private fun streetOutfitFor(p: PlayerEntity): StreetOutfit {
    return when {
        p.id == RondoGameEngine.USER_ID -> StreetOutfit(
            // YOU: blue t-shirt, white shorts, short cut, white/gold boots
            shirtColor = Color(0xFF1F74CF),
            shirtShade = Color(0xFF114685),
            shirtHighlight = Color(0xFF5CA8FF),
            shortsColor = Color(0xFFF3EEE5),
            shortsShade = Color(0xFFC5BBA8),
            skinColor = Color(0xFF7B4A2E),
            skinShade = Color(0xFF4F2B18),
            skinHighlight = Color(0xFFA96F4A),
            bootColor = Color(0xFFF7F4EE),
            bootAccent = Color(0xFFF29E2E),
            sockColor = Color(0xFF1B1B1D),
            hairStyle = HairStyle.SHORT_CUT,
            hairColor = Color(0xFF1B130E),
        )
        p.id == RondoGameEngine.MARKER_AI_ID -> StreetOutfit(
            // Tawanda: red t-shirt, black shorts, dreadlocks, neon/red boots
            shirtColor = Color(0xFFD62E2E),
            shirtShade = Color(0xFF8C1414),
            shirtHighlight = Color(0xFFFF6B6B),
            shortsColor = Color(0xFF222020),
            shortsShade = Color(0xFF0E0D0D),
            skinColor = Color(0xFF5C321C),
            skinShade = Color(0xFF391C0E),
            skinHighlight = Color(0xFF855033),
            bootColor = Color(0xFF1E1D1B),
            bootAccent = Color(0xFFFF4D4D),
            sockColor = Color(0xFFD62E2E),
            hairStyle = HairStyle.DREADLOCKS,
            hairColor = Color(0xFF1A110C),
        )
        p.id == "tino" -> StreetOutfit(
            // Tino: green t-shirt, dark grey shorts, cap, lime sneakers
            shirtColor = Color(0xFF2B8A4E),
            shirtShade = Color(0xFF18552F),
            shirtHighlight = Color(0xFF55BA78),
            shortsColor = Color(0xFF3B3F46),
            shortsShade = Color(0xFF22252A),
            skinColor = Color(0xFF8E5A3A),
            skinShade = Color(0xFF5F3821),
            skinHighlight = Color(0xFFBE835E),
            bootColor = Color(0xFF9EF01A),
            bootAccent = Color(0xFF1A2A10),
            sockColor = Color(0xFFECE8DF),
            hairStyle = HairStyle.CAP,
            hairColor = Color(0xFF1A120D),
            capColor = Color(0xFF262930),
        )
        p.id == "kuda" -> StreetOutfit(
            // Kuda: yellow t-shirt, navy shorts, bald, royal blue boots
            shirtColor = Color(0xFFF2BE22),
            shirtShade = Color(0xFFB5860A),
            shirtHighlight = Color(0xFFFFE066),
            shortsColor = Color(0xFF24344D),
            shortsShade = Color(0xFF131D2D),
            skinColor = Color(0xFF6B3D24),
            skinShade = Color(0xFF422212),
            skinHighlight = Color(0xFF986040),
            bootColor = Color(0xFF2563EB),
            bootAccent = Color(0xFFFACC15),
            sockColor = Color(0xFF1E1E22),
            hairStyle = HairStyle.BALD,
            hairColor = Color(0xFF1A120D),
        )
        p.id == "blessing" -> StreetOutfit(
            // Blessing: white vest (tank top), olive/khaki shorts, dreadlocks, orange sneakers
            shirtColor = Color(0xFFF4EFE6),
            shirtShade = Color(0xFFC4BAAB),
            shirtHighlight = Color(0xFFFFFFFF),
            shortsColor = Color(0xFF6B654B),
            shortsShade = Color(0xFF433E2D),
            skinColor = Color(0xFF9C6949),
            skinShade = Color(0xFF6D442B),
            skinHighlight = Color(0xFFC99470),
            bootColor = Color(0xFFF26419),
            bootAccent = Color(0xFFFFFFFF),
            sockColor = Color(0xFFF4EFE6),
            hairStyle = HairStyle.DREADLOCKS,
            hairColor = Color(0xFF231710),
            isVest = true,
        )
        else -> StreetOutfit(
            // Rudo: orange shirt, charcoal shorts, high-fade short cut, cyan/white boots
            shirtColor = Color(0xFFE86A24),
            shirtShade = Color(0xFF9E3E0B),
            shirtHighlight = Color(0xFFFF9B5E),
            shortsColor = Color(0xFF2F2D2E),
            shortsShade = Color(0xFF191718),
            skinColor = Color(0xFF75472C),
            skinShade = Color(0xFF482816),
            skinHighlight = Color(0xFFA16949),
            bootColor = Color(0xFF0EA5E9),
            bootAccent = Color(0xFFF8FAFC),
            sockColor = Color(0xFF2B2826),
            hairStyle = HairStyle.HIGH_FADE,
            hairColor = Color(0xFF1B130E),
        )
    }
}

fun DrawScope.drawStreetRondoScene(
    snapshot: MatchSnapshot,
    @Suppress("UNUSED_PARAMETER") equippedKit: ShopItem,
    equippedBall: ShopItem,
) {
    // Smooth ball-following lerp camera, strictly zero shake
    val camOffsetX = snapshot.cameraOffsetX * size.width
    val camOffsetY = snapshot.cameraOffsetY * size.height
    val proj = IsoProjector(size.width, size.height, camOffsetX, camOffsetY)

    // 1. Rich textured dusty dirt ground (NOT flat, NOT green)
    drawTexturedDirtGround(proj, snapshot.venue)

    // 2. Venue architecture, uneven chalk lines, footprints, tyres, plastic chair, bucket, washing line
    when (snapshot.venue) {
        VenueType.BEHIND_THE_HOUSE -> drawBehindTheHouseEnvironment(proj, snapshot.elapsedTime)
        VenueType.IN_THE_NEIGHBOURHOOD -> drawNeighbourhoodEnvironment(proj, snapshot.elapsedTime)
    }

    // 3. Dust particles
    drawDustParticles(proj, snapshot)

    // 4. Subtle ball pass trail
    drawBallTrail(proj, snapshot.ball, equippedBall)

    // 5. Depth-sorted proportional 3D street players + rolling ball
    val entities = mutableListOf<Pair<Float, () -> Unit>>()
    for (p in snapshot.players) {
        entities.add(p.y to {
            drawStreetPlayerDLS(proj, p, snapshot.ball.ownerId == p.id, snapshot.elapsedTime)
        })
    }
    entities.add((snapshot.ball.y + 0.015f) to {
        drawBall3D(proj, snapshot.ball, equippedBall)
    })
    entities.sortBy { it.first }
    entities.forEach { it.second() }

    // 6. Foreground border tyres so bottom players sit cleanly inside the yard/ring
    when (snapshot.venue) {
        VenueType.BEHIND_THE_HOUSE -> drawHouseForegroundProps(proj)
        VenueType.IN_THE_NEIGHBOURHOOD -> drawNeighbourhoodForegroundTyres(proj)
    }

    // 7. Warm golden afternoon sunbeam haze + floating dust motes
    drawWarmSunGlaze(snapshot.elapsedTime)

    // 8. Slight DLS-style cinematic vignette at screen edges
    drawScreenVignette()

    // 9. Floating world callouts
    drawCallouts(proj, snapshot)

    // 10. Celebration confetti on Win
    if (snapshot.confetti.isNotEmpty()) {
        drawConfetti(snapshot)
    }
}

private fun DrawScope.drawTexturedDirtGround(proj: IsoProjector, venue: VenueType) {
    val tex = getOrCreateDirtTexture()
    // Draw tiled procedural dirt texture across the entire play canvas
    val tileW = (size.width * 0.72f).roundToInt().coerceAtLeast(1)
    val tileH = (size.height * 0.36f).roundToInt().coerceAtLeast(1)
    var y = 0
    while (y < size.height.toInt()) {
        var x = 0
        while (x < size.width.toInt()) {
            drawImage(
                image = tex,
                dstOffset = IntOffset(x, y),
                dstSize = IntSize(tileW, tileH),
            )
            x += tileW
        }
        y += tileH
    }

    // Warm golden-afternoon directional light wash (bright top-left, warmer deep brown bottom-right)
    drawRect(
        brush = Brush.linearGradient(
            colors = if (venue == VenueType.BEHIND_THE_HOUSE) {
                listOf(
                    Color(0xFFFFD180).copy(alpha = 0.22f),
                    Color(0xFFCC8649).copy(alpha = 0.14f),
                    Color(0xFF6B3719).copy(alpha = 0.36f),
                )
            } else {
                listOf(
                    Color(0xFFFFD57D).copy(alpha = 0.28f),
                    Color(0xFFD18A4A).copy(alpha = 0.12f),
                    Color(0xFF5F3015).copy(alpha = 0.38f),
                )
            },
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height),
        )
    )

    // Mottled darker & lighter dusty earth patches across the yard
    val patches = listOf(
        Triple(-0.56f, -0.42f, 0.34f),
        Triple(0.48f, -0.26f, 0.38f),
        Triple(-0.34f, 0.44f, 0.36f),
        Triple(0.54f, 0.38f, 0.30f),
        Triple(0.02f, -0.04f, 0.42f),
        Triple(-0.72f, 0.08f, 0.26f),
        Triple(0.24f, 0.62f, 0.24f),
        Triple(-0.08f, -0.58f, 0.28f),
    )
    patches.forEachIndexed { idx, (px, py, r) ->
        val c = proj.project(px, py)
        val col = when (idx % 3) {
            0 -> Color(0xFF5F3317).copy(alpha = 0.22f)
            1 -> Color(0xFFE7B87B).copy(alpha = 0.20f)
            else -> Color(0xFF7B4421).copy(alpha = 0.16f)
        }
        drawOval(
            brush = Brush.radialGradient(
                listOf(col, col.copy(alpha = 0f)),
                center = c,
                radius = r * proj.pitchHalfW,
            ),
            topLeft = Offset(c.x - r * proj.pitchHalfW, c.y - r * proj.pitchHalfH * 0.72f),
            size = Size(r * proj.pitchHalfW * 2f, r * proj.pitchHalfH * 1.44f),
        )
    }

    // Darker worn playing area inside the square / circle where feet scuff the dirt
    val center = proj.project(0f, 0.02f)
    drawOval(
        brush = Brush.radialGradient(
            listOf(
                Color(0xFF4F2A13).copy(alpha = 0.32f),
                Color(0xFF6B3A1B).copy(alpha = 0.18f),
                Color.Transparent,
            ),
            center = center,
            radius = proj.pitchHalfW * 0.92f,
        ),
        topLeft = Offset(center.x - proj.pitchHalfW * 0.95f, center.y - proj.pitchHalfH * 0.85f),
        size = Size(proj.pitchHalfW * 1.9f, proj.pitchHalfH * 1.7f),
    )

    // Footprints & scuffed boot marks across the dusty square
    val rng = Random(771)
    for (i in 0 until 48) {
        val fx = (rng.nextFloat() - 0.5f) * 1.56f
        val fy = (rng.nextFloat() - 0.5f) * 1.42f
        val pos = proj.project(fx, fy)
        val sc = proj.scaleAt(fy)
        val ang = rng.nextFloat() * 360f
        rotate(ang, pivot = pos) {
            // Heel + sole imprint
            drawOval(
                color = Color(0xFF3E1F0D).copy(alpha = 0.22f),
                topLeft = Offset(pos.x - 4.5f * sc, pos.y - 2.1f * sc),
                size = Size(6.5f * sc, 4.2f * sc),
            )
            drawOval(
                color = Color(0xFF3E1F0D).copy(alpha = 0.18f),
                topLeft = Offset(pos.x + 1.5f * sc, pos.y - 1.6f * sc),
                size = Size(3.6f * sc, 3.2f * sc),
            )
        }
    }

    // Small scattered stones & pebbles with micro cast shadows
    val stoneRng = Random(918)
    for (i in 0 until 34) {
        val sx = (stoneRng.nextFloat() - 0.5f) * 1.92f
        val sy = (stoneRng.nextFloat() - 0.5f) * 1.78f
        val p = proj.project(sx, sy)
        val sz = (2.0f + stoneRng.nextFloat() * 3.4f) * proj.scaleAt(sy)
        drawOval(
            color = Color(0xFF281207).copy(alpha = 0.42f),
            topLeft = Offset(p.x + 2.2f, p.y + 1.5f),
            size = Size(sz * 1.75f, sz * 0.9f),
        )
        drawOval(
            color = when (i % 3) {
                0 -> Color(0xFF9C7A60)
                1 -> Color(0xFFCBB094)
                else -> Color(0xFF6B4E3B)
            },
            topLeft = Offset(p.x, p.y),
            size = Size(sz * 1.55f, sz * 0.85f),
        )
        // Sun highlight speck
        drawCircle(
            color = Color(0xFFFFE7C2).copy(alpha = 0.35f),
            radius = sz * 0.25f,
            center = Offset(p.x + sz * 0.45f, p.y + sz * 0.28f),
        )
    }
}

private fun DrawScope.drawBehindTheHouseEnvironment(proj: IsoProjector, elapsed: Float) {
    val tl = proj.project(-0.98f, -0.94f)
    val tr = proj.project(0.98f, -0.94f)
    val bl = proj.project(-0.98f, 0.92f)

    // Subtle darker worn square floor pad
    val sqTL = proj.project(-0.74f, -0.68f)
    val sqTR = proj.project(0.74f, -0.68f)
    val sqBL = proj.project(-0.74f, 0.72f)
    val sqBR = proj.project(0.74f, 0.72f)
    val wornSquare = Path().apply {
        moveTo(sqTL.x, sqTL.y)
        lineTo(sqTR.x, sqTR.y)
        lineTo(sqBR.x, sqBR.y)
        lineTo(sqBL.x, sqBL.y)
        close()
    }
    drawPath(wornSquare, color = Color(0xFF4B2712).copy(alpha = 0.14f))

    // Uneven, dusty, hand-drawn white chalk square lines (like real lime chalk on dirt!)
    drawChalkLine(sqTL, sqTR, seed = 11)
    drawChalkLine(sqTR, sqBR, seed = 23)
    drawChalkLine(sqBR, sqBL, seed = 37)
    drawChalkLine(sqBL, sqTL, seed = 53)

    // Slightly faded center chalk ring
    val center = proj.project(0f, 0f)
    drawChalkOval(center, 46f * proj.scaleAt(0f), 26f * proj.scaleAt(0f), seed = 71)

    // Long soft shadow cast across the dirt by the back brick house wall & zinc roof
    val wallShadow = Path().apply {
        moveTo(0f, tl.y - 4f)
        lineTo(size.width, tr.y - 4f)
        lineTo(size.width, tr.y + 78f)
        lineTo(size.width * 0.65f, tr.y + 92f)
        lineTo(size.width * 0.18f, tl.y + 108f)
        lineTo(0f, tl.y + 118f)
        close()
    }
    drawPath(
        wallShadow,
        brush = Brush.verticalGradient(
            listOf(Color(0xFF240F06).copy(alpha = 0.36f), Color(0xFF240F06).copy(alpha = 0.0f)),
            startY = tl.y - 4f,
            endY = tl.y + 118f,
        ),
    )

    // Soft side shadow from left yard wall
    val leftWallShadow = Path().apply {
        moveTo(tl.x, tl.y)
        lineTo(bl.x, bl.y)
        lineTo(bl.x + 68f, bl.y + 16f)
        lineTo(tl.x + 86f, tl.y + 38f)
        close()
    }
    drawPath(
        leftWallShadow,
        brush = Brush.horizontalGradient(
            listOf(Color(0xFF240F06).copy(alpha = 0.30f), Color.Transparent),
            startX = tl.x,
            endX = tl.x + 92f,
        ),
    )

    // Brick house wall behind the yard (full width for immersive 45° backdrop)
    drawBrickHouseWallWithZincRoof(
        width = size.width,
        baseY = tl.y - 6f,
    )

    // Washing line strung on the right side behind the chalk line
    val poleL = Offset(proj.centerX + proj.pitchHalfW * 0.38f, tl.y - 2f)
    val poleR = Offset(proj.centerX + proj.pitchHalfW * 0.90f, tl.y + 24f)
    // Pole shadows
    drawLine(Color(0xFF240F06).copy(alpha = 0.28f), poleL, Offset(poleL.x + 42f, poleL.y + 18f), strokeWidth = 5f)
    drawLine(Color(0xFF240F06).copy(alpha = 0.28f), poleR, Offset(poleR.x + 42f, poleR.y + 18f), strokeWidth = 5f)
    drawLine(Color(0xFF4F3420), poleL, Offset(poleL.x, poleL.y - 72f), strokeWidth = 6f, cap = StrokeCap.Round)
    drawLine(Color(0xFF4F3420), poleR, Offset(poleR.x, poleR.y - 68f), strokeWidth = 6f, cap = StrokeCap.Round)

    val lineL = Offset(poleL.x, poleL.y - 66f)
    val lineR = Offset(poleR.x, poleR.y - 62f)
    drawLine(ChalkCream.copy(alpha = 0.72f), lineL, lineR, strokeWidth = 1.8f)

    val laundry = listOf(
        Color(0xFFF26419) to true,
        Color(0xFF2B7CD3) to false,
        Color(0xFFF6B73C) to false,
        Color(0xFFF5EFE6) to true,
    )
    laundry.forEachIndexed { idx, (col, isTowel) ->
        val t = (idx + 0.55f) / 4.2f
        val ax = lineL.x + (lineR.x - lineL.x) * t
        val ay = lineL.y + (lineR.y - lineL.y) * t + sin(t * PI).toFloat() * 7f
        val sway = sin(elapsed * 2.1f + idx * 1.15f) * 3.8f
        val h = if (isTowel) 26f else 22f
        val cloth = Path().apply {
            moveTo(ax - 9f, ay)
            lineTo(ax + 9f, ay)
            lineTo(ax + 10.5f + sway, ay + h)
            lineTo(ax - 7.5f + sway, ay + h)
            close()
        }
        drawPath(cloth, color = col)
        drawPath(cloth, color = Color(0xFF1F120A).copy(alpha = 0.2f), style = Stroke(width = 1f))
        // Clothespins
        drawCircle(Color(0xFF5A3B23), radius = 1.8f, center = Offset(ax - 5.5f, ay))
        drawCircle(Color(0xFF5A3B23), radius = 1.8f, center = Offset(ax + 5.5f, ay))
    }

    // Old black car tyres along the back & sides of the yard
    listOf(-0.84f, -0.56f, -0.28f, 0.0f, 0.28f, 0.56f).forEach { tx ->
        drawTyre3D(proj.project(tx, -0.90f), proj.scaleAt(-0.90f) * 1.05f, halfBuried = true)
    }
    listOf(-0.58f, -0.24f, 0.14f, 0.52f).forEach { ty ->
        drawTyre3D(proj.project(-0.93f, ty), proj.scaleAt(ty) * 0.96f, halfBuried = false)
        drawTyre3D(proj.project(0.93f, ty), proj.scaleAt(ty) * 0.96f, halfBuried = false)
    }

    // Yard life props: White moulded plastic chair & ribbed blue bucket near the wall!
    drawPlasticChair(proj.project(-0.74f, -0.78f), proj.scaleAt(-0.78f))
    drawYardBucket(proj.project(0.76f, -0.76f), proj.scaleAt(-0.76f))
    drawAloePlant(proj.project(-0.92f, -0.76f), proj.scaleAt(-0.76f))
}

private fun DrawScope.drawHouseForegroundProps(proj: IsoProjector) {
    // Bottom edge old tyres framing the dirt yard
    listOf(-0.82f, -0.52f, -0.22f, 0.22f, 0.52f, 0.82f).forEach { tx ->
        drawTyre3D(proj.project(tx, 0.95f), proj.scaleAt(0.95f) * 1.05f, halfBuried = true)
    }
}

private fun DrawScope.drawNeighbourhoodEnvironment(proj: IsoProjector, elapsed: Float) {
    val center = proj.project(0f, 0f)

    // Darker worn area inside the circular tyre court
    drawOval(
        color = Color(0xFF4F2A13).copy(alpha = 0.20f),
        topLeft = Offset(center.x - proj.pitchHalfW * 0.88f, center.y - proj.pitchHalfH * 0.84f),
        size = Size(proj.pitchHalfW * 1.76f, proj.pitchHalfH * 1.68f),
    )

    // Slightly uneven faded chalk ring
    drawChalkOval(center, proj.pitchHalfW * 0.78f, proj.pitchHalfH * 0.75f, seed = 41)
    drawChalkOval(center, 46f * proj.scaleAt(0f), 26f * proj.scaleAt(0f), seed = 88)

    // Brick township houses + zinc roofs around the upper street edge
    val topBase = proj.project(0f, -0.95f).y - 20f
    drawBrickHouseCompact(proj.centerX - proj.pitchHalfW * 0.72f, topBase, proj.pitchHalfW * 0.72f, 80f, Color(0xFF4F8A8B))
    drawBrickHouseCompact(proj.centerX - proj.pitchHalfW * 0.02f, topBase - 14f, proj.pitchHalfW * 0.78f, 92f, Color(0xFFE09F4D))
    drawBrickHouseCompact(proj.centerX + proj.pitchHalfW * 0.68f, topBase - 4f, proj.pitchHalfW * 0.72f, 78f, Color(0xFFC45B38))

    // Shade acacia trees & sideline props (chair + bucket)
    drawAcaciaTree(Offset(proj.centerX - proj.pitchHalfW * 0.92f, topBase + 54f), proj.scaleAt(-0.7f), sin(elapsed * 1.4f) * 2.4f)
    drawAcaciaTree(Offset(proj.centerX + proj.pitchHalfW * 0.94f, topBase + 62f), proj.scaleAt(-0.7f) * 0.95f, cos(elapsed * 1.2f) * 2.4f)
    drawPlasticChair(proj.project(-0.88f, -0.60f), proj.scaleAt(-0.6f) * 0.9f)
    drawYardBucket(proj.project(0.88f, -0.58f), proj.scaleAt(-0.58f) * 0.9f)

    // Back half of the circle pitch made of tyres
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

private fun DrawScope.drawChalkLine(start: Offset, end: Offset, seed: Int) {
    val rng = Random(seed)
    val steps = 22
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len

    // Soft dusty chalk halo underneath
    drawLine(
        color = ChalkCream.copy(alpha = 0.14f),
        start = start,
        end = end,
        strokeWidth = 9.5f,
        cap = StrokeCap.Round,
    )

    // Broken, uneven hand-poured white chalk segments
    for (i in 0 until steps) {
        val t0 = i.toFloat() / steps
        val t1 = (i + 0.92f) / steps
        val jitter0 = (rng.nextFloat() - 0.5f) * 3.8f
        val jitter1 = (rng.nextFloat() - 0.5f) * 3.8f
        val p0 = Offset(start.x + dx * t0 + nx * jitter0, start.y + dy * t0 + ny * jitter0)
        val p1 = Offset(start.x + dx * t1 + nx * jitter1, start.y + dy * t1 + ny * jitter1)
        val alpha = 0.30f + rng.nextFloat() * 0.34f
        val width = 3.2f + rng.nextFloat() * 2.8f
        if (rng.nextFloat() > 0.08f) {
            drawLine(
                color = ChalkCream.copy(alpha = alpha),
                start = p0,
                end = p1,
                strokeWidth = width,
                cap = StrokeCap.Round,
            )
        }
    }
}

private fun DrawScope.drawChalkOval(center: Offset, rx: Float, ry: Float, seed: Int) {
    val rng = Random(seed)
    val segs = 36
    for (i in 0 until segs) {
        val a0 = (i.toFloat() / segs) * (2f * PI.toFloat())
        val a1 = ((i + 0.88f) / segs) * (2f * PI.toFloat())
        val j0 = 1f + (rng.nextFloat() - 0.5f) * 0.05f
        val j1 = 1f + (rng.nextFloat() - 0.5f) * 0.05f
        val p0 = Offset(center.x + cos(a0) * rx * j0, center.y + sin(a0) * ry * j0)
        val p1 = Offset(center.x + cos(a1) * rx * j1, center.y + sin(a1) * ry * j1)
        val alpha = 0.25f + rng.nextFloat() * 0.32f
        drawLine(
            color = ChalkCream.copy(alpha = alpha),
            start = p0,
            end = p1,
            strokeWidth = 3.0f + rng.nextFloat() * 2.4f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawBrickHouseWallWithZincRoof(width: Float, baseY: Float) {
    val wallH = 128f
    val wallTop = baseY - wallH

    // Brick wall body with warm vertical sunlight shading
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFBC5A3A), BrickRed, Color(0xFF81311C), BrickShadow),
            startY = wallTop,
            endY = baseY,
        ),
        topLeft = Offset(0f, wallTop),
        size = Size(width, wallH),
    )

    // Textured staggered brick courses with per-brick shade variation
    val rng = Random(303)
    val rows = 9
    val rowH = wallH / rows
    val brickW = 36f
    for (r in 0 until rows) {
        val y = wallTop + r * rowH
        val xOff = if (r % 2 == 0) 0f else -brickW * 0.5f
        var x = xOff
        while (x < width) {
            val shade = rng.nextFloat()
            val brickColor = when {
                shade < 0.25f -> Color(0xFF933923).copy(alpha = 0.55f)
                shade > 0.78f -> Color(0xFFC96844).copy(alpha = 0.45f)
                else -> BrickRed.copy(alpha = 0.22f)
            }
            drawRect(
                color = brickColor,
                topLeft = Offset(x + 1.5f, y + 1.5f),
                size = Size(brickW - 3f, rowH - 3f),
            )
            // Mortar grooves
            drawRect(
                color = Color(0xFF532316).copy(alpha = 0.48f),
                topLeft = Offset(x, y),
                size = Size(brickW, rowH),
                style = Stroke(width = 1.6f),
            )
            x += brickW
        }
    }

    // House recessed wooden door & window right in the brick wall
    val doorW = 62f
    val doorH = 88f
    val doorX = width * 0.22f
    drawRect(Color(0xFF341C11), Offset(doorX - 4f, baseY - doorH - 4f), Size(doorW + 8f, doorH + 4f))
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF6B4127), Color(0xFF472816))),
        topLeft = Offset(doorX, baseY - doorH),
        size = Size(doorW, doorH),
    )
    // Door panels & handle
    drawRect(Color(0xFF381F11), Offset(doorX + 8f, baseY - doorH + 10f), Size(doorW - 16f, 28f), style = Stroke(width = 2f))
    drawRect(Color(0xFF381F11), Offset(doorX + 8f, baseY - 36f), Size(doorW - 16f, 26f), style = Stroke(width = 2f))
    drawCircle(SunGold, radius = 3.2f, center = Offset(doorX + doorW - 12f, baseY - 40f))

    // Recessed township window with steel burglar bars & warm reflection
    val winW = 70f
    val winH = 52f
    val winX = width * 0.56f
    val winY = baseY - 92f
    drawRect(Color(0xFFCCB296), Offset(winX - 5f, winY + winH), Size(winW + 10f, 8f)) // concrete sill
    drawRect(Color(0xFF281912), Offset(winX, winY), Size(winW, winH))
    drawRect(
        brush = Brush.linearGradient(
            listOf(Color(0xFFFFD88A).copy(alpha = 0.26f), Color(0xFF2D211C)),
            start = Offset(winX, winY),
            end = Offset(winX + winW, winY + winH),
        ),
        topLeft = Offset(winX + 4f, winY + 4f),
        size = Size(winW - 8f, winH - 8f),
    )
    // Window bars & muntins
    drawLine(Color(0xFF1E140F), Offset(winX + winW * 0.5f, winY), Offset(winX + winW * 0.5f, winY + winH), 3f)
    drawLine(Color(0xFF1E140F), Offset(winX, winY + winH * 0.5f), Offset(winX + winW, winY + winH * 0.5f), 3f)

    // Concrete base plinth / damp line near dirt
    drawRect(Color(0xFF5D3A26).copy(alpha = 0.55f), Offset(0f, baseY - 12f), Size(width, 12f))

    // Overhanging galvanized zinc corrugated roof edge casting crisp shadow on brick
    val roofH = 54f
    val roofBottom = wallTop + 14f
    val roofTop = roofBottom - roofH
    drawRect(Color(0xFF240F06).copy(alpha = 0.48f), Offset(0f, roofBottom), Size(width, 12f))
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFC2BDB5), Color(0xFF9C968E), Color(0xFF6E6861)),
            startY = roofTop,
            endY = roofBottom,
        ),
        topLeft = Offset(0f, roofTop),
        size = Size(width, roofH),
    )
    // Corrugated zinc metal ribs with alternating sunlit sheen & rust patina
    var rx = 0f
    while (rx < width) {
        drawRect(
            color = Color(0xFFFFFFFF).copy(alpha = 0.22f),
            topLeft = Offset(rx, roofTop),
            size = Size(5f, roofH),
        )
        drawRect(
            color = Color(0xFF2C2622).copy(alpha = 0.26f),
            topLeft = Offset(rx + 6f, roofTop),
            size = Size(5f, roofH),
        )
        if ((rx.toInt() / 14) % 5 == 0) {
            drawRect(
                color = RoofRust.copy(alpha = 0.28f),
                topLeft = Offset(rx + 1f, roofTop + 18f),
                size = Size(9f, roofH - 18f),
            )
        }
        rx += 14f
    }
    // Crisp zinc drip edge highlight
    drawLine(Color(0xFFECE6DA).copy(alpha = 0.65f), Offset(0f, roofBottom - 1f), Offset(width, roofBottom - 1f), 2.5f)
}

private fun DrawScope.drawBrickHouseCompact(
    centerX: Float,
    baseY: Float,
    houseW: Float,
    houseH: Float,
    wallColor: Color,
) {
    val left = centerX - houseW * 0.5f
    val top = baseY - houseH
    drawRect(
        brush = Brush.horizontalGradient(listOf(wallColor, wallColor.copy(alpha = 0.85f), Color(0xFF61361F))),
        topLeft = Offset(left, top),
        size = Size(houseW, houseH),
    )
    val doorW = houseW * 0.17f
    val doorH = houseH * 0.56f
    drawRect(Color(0xFF3E2416), Offset(centerX - doorW * 0.5f, baseY - doorH), Size(doorW, doorH))
    val winS = houseH * 0.28f
    drawRect(Color(0xFF2D1C14), Offset(left + houseW * 0.15f, top + houseH * 0.3f), Size(winS, winS * 0.85f))
    drawRect(Color(0xFF2D1C14), Offset(left + houseW * 0.68f, top + houseH * 0.3f), Size(winS, winS * 0.85f))
    // Zinc roof edge
    val roofPath = Path().apply {
        moveTo(left - 12f, top + 6f)
        lineTo(left + 8f, top - 28f)
        lineTo(left + houseW - 8f, top - 28f)
        lineTo(left + houseW + 12f, top + 6f)
        close()
    }
    drawPath(roofPath, brush = Brush.verticalGradient(listOf(Color(0xFFB5ADA4), Color(0xFF7D746B), Color(0xFF473E36))))
    var rx = left
    while (rx < left + houseW) {
        drawLine(ChalkCream.copy(alpha = 0.18f), Offset(rx, top + 5f), Offset(rx + 5f, top - 26f), 2f)
        rx += 12f
    }
}

private fun DrawScope.drawPlasticChair(pos: Offset, scale: Float) {
    // Soft afternoon cast shadow
    drawOval(
        color = Color(0xFF210E06).copy(alpha = 0.38f),
        topLeft = Offset(pos.x - 10f * scale, pos.y - 3f * scale),
        size = Size(38f * scale, 16f * scale),
    )
    val whitePlastic = Color(0xFFECE6DA)
    val plasticShade = Color(0xFFB9AFA0)
    // Back legs
    drawLine(plasticShade, Offset(pos.x - 8f * scale, pos.y - 12f * scale), Offset(pos.x - 10f * scale, pos.y + 4f * scale), 3.2f * scale, StrokeCap.Round)
    drawLine(plasticShade, Offset(pos.x + 8f * scale, pos.y - 12f * scale), Offset(pos.x + 10f * scale, pos.y + 4f * scale), 3.2f * scale, StrokeCap.Round)
    // Curved backrest
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(whitePlastic, plasticShade)),
        topLeft = Offset(pos.x - 12f * scale, pos.y - 34f * scale),
        size = Size(24f * scale, 21f * scale),
        cornerRadius = CornerRadius(6f * scale),
    )
    // Moulded backrest vent slits
    listOf(-5f, 0f, 5f).forEach { dx ->
        drawLine(Color(0xFF7B6F5F).copy(alpha = 0.65f), Offset(pos.x + dx * scale, pos.y - 29f * scale), Offset(pos.x + dx * scale, pos.y - 19f * scale), 1.6f * scale)
    }
    // Seat pan
    drawOval(
        color = whitePlastic,
        topLeft = Offset(pos.x - 14f * scale, pos.y - 16f * scale),
        size = Size(28f * scale, 10f * scale),
    )
    // Armrests
    drawLine(whitePlastic, Offset(pos.x - 12f * scale, pos.y - 21f * scale), Offset(pos.x - 14f * scale, pos.y - 13f * scale), 3.2f * scale, StrokeCap.Round)
    drawLine(whitePlastic, Offset(pos.x + 12f * scale, pos.y - 21f * scale), Offset(pos.x + 14f * scale, pos.y - 13f * scale), 3.2f * scale, StrokeCap.Round)
    // Front legs
    drawLine(whitePlastic, Offset(pos.x - 11f * scale, pos.y - 11f * scale), Offset(pos.x - 12f * scale, pos.y + 7f * scale), 3.4f * scale, StrokeCap.Round)
    drawLine(whitePlastic, Offset(pos.x + 11f * scale, pos.y - 11f * scale), Offset(pos.x + 12f * scale, pos.y + 7f * scale), 3.4f * scale, StrokeCap.Round)
}

private fun DrawScope.drawYardBucket(pos: Offset, scale: Float) {
    // Cast shadow
    drawOval(
        color = Color(0xFF210E06).copy(alpha = 0.38f),
        topLeft = Offset(pos.x - 8f * scale, pos.y - 2f * scale),
        size = Size(30f * scale, 12f * scale),
    )
    // Tapered blue ribbed plastic bucket
    val body = Path().apply {
        moveTo(pos.x - 11f * scale, pos.y - 21f * scale)
        lineTo(pos.x + 11f * scale, pos.y - 21f * scale)
        lineTo(pos.x + 8.5f * scale, pos.y + 2f * scale)
        lineTo(pos.x - 8.5f * scale, pos.y + 2f * scale)
        close()
    }
    drawPath(
        body,
        brush = Brush.horizontalGradient(listOf(Color(0xFF3E92D6), Color(0xFF1D62A1), Color(0xFF123F6B))),
    )
    // Rim & water sheen inside
    drawOval(Color(0xFF69B3EC), Offset(pos.x - 11.5f * scale, pos.y - 24.5f * scale), Size(23f * scale, 7f * scale))
    drawOval(Color(0xFF244F75), Offset(pos.x - 9f * scale, pos.y - 23f * scale), Size(18f * scale, 4.5f * scale))
    // Wire handle
    drawArc(
        color = Color(0xFFD8D6D0),
        startAngle = 190f,
        sweepAngle = 160f,
        useCenter = false,
        topLeft = Offset(pos.x - 11f * scale, pos.y - 31f * scale),
        size = Size(22f * scale, 14f * scale),
        style = Stroke(width = 1.6f * scale),
    )
}

private fun DrawScope.drawTyre3D(pos: Offset, scale: Float, halfBuried: Boolean) {
    val w = 36f * scale
    val h = (if (halfBuried) 21f else 18f) * scale

    // Soft elongated afternoon shadow
    drawOval(
        color = Color(0xFF1F0C05).copy(alpha = 0.40f),
        topLeft = Offset(pos.x - w * 0.42f + 11f * scale, pos.y - h * 0.16f + 6f * scale),
        size = Size(w * 1.2f, h * 0.85f),
    )

    if (halfBuried) {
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
            sweepAngle = 128f,
            useCenter = false,
            topLeft = Offset(pos.x - w * 0.46f, pos.y - h * 0.78f),
            size = Size(w * 0.92f, h * 1.56f),
            style = Stroke(width = 4.2f * scale),
        )
        // Dust coating at base of tyre
        drawArc(
            color = Color(0xFF8B5832).copy(alpha = 0.42f),
            startAngle = 180f,
            sweepAngle = 22f,
            useCenter = false,
            topLeft = Offset(pos.x - w * 0.48f, pos.y - h * 0.82f),
            size = Size(w * 0.96f, h * 1.62f),
            style = Stroke(width = 3.5f * scale),
        )
        drawArc(
            color = Color(0xFF120E0D),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(pos.x - w * 0.25f, pos.y - h * 0.38f),
            size = Size(w * 0.5f, h * 0.76f),
        )
    } else {
        drawOval(TyreCharcoal, Offset(pos.x - w * 0.5f, pos.y - h * 0.35f), Size(w, h * 0.9f))
        drawOval(TyreHighlight, Offset(pos.x - w * 0.5f, pos.y - h * 0.55f), Size(w, h * 0.8f))
        drawOval(TyreCharcoal, Offset(pos.x - w * 0.42f, pos.y - h * 0.48f), Size(w * 0.84f, h * 0.66f))
        drawOval(Color(0xFF120F0E), Offset(pos.x - w * 0.22f, pos.y - h * 0.34f), Size(w * 0.44f, h * 0.36f))
    }
}

private fun DrawScope.drawAloePlant(pos: Offset, scale: Float) {
    drawOval(Color(0xFF281208).copy(alpha = 0.35f), Offset(pos.x - 10f * scale, pos.y + 4f * scale), Size(28f * scale, 10f * scale))
    drawRoundRect(
        color = Color(0xFFA84A28),
        topLeft = Offset(pos.x - 11f * scale, pos.y - 10f * scale),
        size = Size(22f * scale, 18f * scale),
        cornerRadius = CornerRadius(4f * scale),
    )
    listOf(-0.6f, -0.25f, 0.1f, 0.45f, 0.75f).forEach { tilt ->
        val leaf = Path().apply {
            moveTo(pos.x, pos.y - 9f * scale)
            lineTo(pos.x + tilt * 22f * scale, pos.y - 30f * scale + abs(tilt) * 8f * scale)
            lineTo(pos.x + tilt * 7f * scale + 3f * scale, pos.y - 8f * scale)
            close()
        }
        drawPath(leaf, color = GrassDry)
    }
}

private fun DrawScope.drawAcaciaTree(base: Offset, scale: Float, sway: Float) {
    drawOval(Color(0xFF281208).copy(alpha = 0.26f), Offset(base.x - 10f * scale, base.y + 6f * scale), Size(92f * scale, 28f * scale))
    drawLine(Color(0xFF4D3121), base, Offset(base.x + sway * 0.4f, base.y - 72f * scale), 10f * scale, StrokeCap.Round)
    val c = Offset(base.x + sway, base.y - 78f * scale)
    drawOval(Color(0xFF4F6128), Offset(c.x - 56f * scale, c.y - 18f * scale), Size(112f * scale, 34f * scale))
    drawOval(Color(0xFF7B8E38), Offset(c.x - 44f * scale, c.y - 26f * scale), Size(84f * scale, 26f * scale))
}

/**
 * Dream League Soccer–style proportional 3D-shaded human street player.
 * Each player wears distinct street clothes, unique hair style, skin tone, and boot color.
 */
private fun DrawScope.drawStreetPlayerDLS(
    proj: IsoProjector,
    p: PlayerEntity,
    hasBall: Boolean,
    elapsed: Float,
) {
    val foot = proj.project(p.x, p.y)
    val baseScale = proj.scaleAt(p.y) * 1.12f
    val s = baseScale * p.heightScale
    val wScale = baseScale * p.buildScale
    val outfit = streetOutfitFor(p)

    // 1. Soft multi-layered shadow moving smoothly under player + long afternoon cast shadow
    val longShadow = Path().apply {
        moveTo(foot.x - 11f * wScale, foot.y + 1f * s)
        lineTo(foot.x + 11f * wScale, foot.y + 1f * s)
        lineTo(foot.x + 56f * s, foot.y + 20f * s)
        lineTo(foot.x + 28f * s, foot.y + 26f * s)
        close()
    }
    drawPath(
        longShadow,
        brush = Brush.linearGradient(
            listOf(Color(0xFF1F0C05).copy(alpha = 0.34f), Color(0xFF1F0C05).copy(alpha = 0.0f)),
            start = foot,
            end = Offset(foot.x + 54f * s, foot.y + 24f * s),
        ),
    )
    drawOval(
        brush = Brush.radialGradient(
            listOf(Color(0xFF1A0A04).copy(alpha = 0.45f), Color.Transparent),
            center = foot,
            radius = 22f * wScale,
        ),
        topLeft = Offset(foot.x - 22f * wScale, foot.y - 10f * s),
        size = Size(44f * wScale, 20f * s),
    )

    // 2. Crisp white selection ring under YOU (or subtle crimson marker ring if someone else is in the middle)
    if (p.isUser) {
        val pulse = 1f + sin(elapsed * 4.5f) * 0.045f
        val rw = 48f * wScale * pulse
        val rh = 24f * baseScale * pulse
        drawOval(
            color = if (p.isMarker) MarkerRedLight else Color.White,
            topLeft = Offset(foot.x - rw * 0.5f, foot.y - rh * 0.5f),
            size = Size(rw, rh),
            style = Stroke(width = 3.6f * baseScale),
        )
        drawOval(
            color = (if (p.isMarker) MarkerRed else Color.White).copy(alpha = 0.16f),
            topLeft = Offset(foot.x - rw * 0.5f, foot.y - rh * 0.5f),
            size = Size(rw, rh),
        )
    } else if (p.isMarker) {
        val rw = 38f * wScale
        val rh = 19f * baseScale
        drawOval(
            color = MarkerRedLight.copy(alpha = 0.72f),
            topLeft = Offset(foot.x - rw * 0.5f, foot.y - rh * 0.5f),
            size = Size(rw, rh),
            style = Stroke(width = 2.4f * baseScale),
        )
    } else if (hasBall) {
        drawOval(
            color = SunGold.copy(alpha = 0.58f),
            topLeft = Offset(foot.x - 20f * wScale, foot.y - 10f * baseScale),
            size = Size(40f * wScale, 20f * baseScale),
            style = Stroke(width = 2.2f * baseScale),
        )
    }

    // Animation kinematics (idle bounce, run cycle, turn bank, pass kick, control touch, dash lean, lunge, celebration, walk-off)
    val speed = kotlin.math.hypot(p.vx, p.vy)
    val isCelebrating = p.celebrateAnim > 0f
    val moveAmp = when {
        p.isSlumped && p.eliminatedWalkOff > 0f -> 0.58f
        else -> (speed * 1.45f).coerceIn(0f, 1f)
    }
    val idleBounce = if (!isCelebrating && moveAmp < 0.15f) sin(elapsed * 3.8f + p.number) * 1.8f * s else 0f
    val celebrateJump = if (isCelebrating) abs(sin(p.celebrateAnim * 6.5f + p.number * 0.8f)) * 18f * s else 0f
    val strideScale = if (p.isSlumped) 0.72f else 1.0f
    val stride = sin(p.walkPhase) * 11.5f * s * moveAmp * strideScale
    val kickForward = sin(p.kickAnim * PI.toFloat()) * 14f * s
    val lungeReach = sin(p.lungeAnim * PI.toFloat()) * 18f * s
    val controlDip = sin(p.controlAnim * PI.toFloat()) * 3.5f * s
    val slumpDrop = if (p.isSlumped) 4.2f * s else 0f
    val bob = abs(cos(p.walkPhase)) * 3.2f * s * moveAmp + idleBounce + celebrateJump - controlDip

    // Body leans forward when sprinting, leans even more during Dash, droops when slumped
    val leanFactor = when {
        p.dashTimer > 0f -> 9.2f
        p.isSlumped -> 4.6f
        moveAmp > 0.55f -> 5.8f
        else -> 2.4f
    }
    val leanX = p.facingX * leanFactor * s * moveAmp.coerceAtLeast(if (p.dashTimer > 0f || p.isSlumped) 0.85f else 0f)
    val leanY = p.facingY * (leanFactor * 0.35f) * s * moveAmp

    val hipY = foot.y - 31f * s - bob + slumpDrop * 0.35f
    val shoulderY = foot.y - 54f * s - bob + leanY + slumpDrop
    val neckY = foot.y - 57f * s - bob + leanY + slumpDrop * 1.1f
    val headCenter = Offset(foot.x + leanX * 0.95f, foot.y - 66f * s - bob + leanY * 1.1f + slumpDrop * 1.45f)

    // Smooth banking tilt when cutting or turning sharply
    withTransform({
        rotate(degrees = (p.turnLean * 7.5f).coerceIn(-8f, 8f), pivot = foot)
    }) {
        // Left / Right leg joints (hip -> knee -> ankle -> boot)
        val hipHalf = 5.5f * wScale
        val lHip = Offset(foot.x - hipHalf, hipY)
        val rHip = Offset(foot.x + hipHalf, hipY)
        val lFoot = Offset(foot.x - (6.2f * wScale) + stride * 0.34f, foot.y - bob * 0.15f - celebrateJump * 0.72f + stride * 0.48f)
        val rFoot = Offset(
            foot.x + (6.2f * wScale) - stride * 0.34f + p.facingX * (kickForward * 0.72f + lungeReach * 0.95f),
            foot.y - bob * 0.15f - celebrateJump * 0.72f - stride * 0.48f - kickForward * 0.45f + p.facingY * lungeReach * 0.52f,
        )
        val lKnee = Offset((lHip.x + lFoot.x) * 0.5f - 1.0f * s, (lHip.y + lFoot.y) * 0.5f - abs(stride) * 0.15f)
        val rKnee = Offset(
            (rHip.x + rFoot.x) * 0.5f + 1.0f * s + p.facingX * (kickForward + lungeReach) * 0.25f,
            (rHip.y + rFoot.y) * 0.5f - abs(stride) * 0.15f - kickForward * 0.22f,
        )

        // 3. Legs (sculpted thigh, knee, calf, sock, and detailed colored boot/sneaker)
        drawAthleticLeg(lHip, lKnee, lFoot, outfit, s, facingX = p.facingX)
        drawAthleticLeg(rHip, rKnee, rFoot, outfit, s, facingX = p.facingX)

        // 4. Tailored shorts (two distinct pant legs + waist band shadow)
        val shortsPath = Path().apply {
            moveTo(foot.x - 10.5f * wScale + leanX * 0.18f, hipY - 4f * s)
            lineTo(foot.x + 10.5f * wScale + leanX * 0.18f, hipY - 4f * s)
            lineTo(foot.x + 12f * wScale, hipY + 9.5f * s)
            lineTo(foot.x + 1.2f * wScale, hipY + 9.5f * s)
            lineTo(foot.x, hipY + 4.5f * s)
            lineTo(foot.x - 1.2f * wScale, hipY + 9.5f * s)
            lineTo(foot.x - 12f * wScale, hipY + 9.5f * s)
            close()
        }
        drawPath(
            shortsPath,
            brush = Brush.horizontalGradient(
                listOf(outfit.shortsColor, outfit.shortsColor, outfit.shortsShade),
                startX = foot.x - 12f * wScale,
                endX = foot.x + 12f * wScale,
            ),
        )
        drawPath(shortsPath, color = Color(0xFF120B07).copy(alpha = 0.25f), style = Stroke(width = 1.0f * s))

        // 5. Back arm (raises high in celebration V, droops when slumped, swings opposite to legs while running)
        val armSwing = stride * (if (p.isSlumped) 0.45f else 0.95f)
        if (isCelebrating) {
            val pump = sin(p.celebrateAnim * 10f + p.number) * 5.0f * s
            drawAthleticArm(
                shoulder = Offset(foot.x - 12.2f * wScale + leanX * 0.45f, shoulderY + 2f * s),
                elbow = Offset(foot.x - 19.5f * wScale, shoulderY - 9f * s + pump * 0.4f),
                hand = Offset(foot.x - 22.5f * wScale, shoulderY - 24f * s + pump),
                outfit = outfit,
                s = s,
                isSunlitSide = true,
            )
        } else {
            drawAthleticArm(
                shoulder = Offset(foot.x - 12.2f * wScale + leanX * 0.5f, shoulderY + 2f * s),
                elbow = Offset(foot.x - 15.2f * wScale + leanX * 0.35f - armSwing * 0.30f, shoulderY + (if (p.isSlumped) 14f else 12f) * s + armSwing * 0.28f),
                hand = Offset(foot.x - 13.8f * wScale + leanX * 0.2f - armSwing * 0.50f, shoulderY + (if (p.isSlumped) 24f else 21f) * s + armSwing * 0.48f),
                outfit = outfit,
                s = s,
                isSunlitSide = true,
            )
        }

        // 6. Athletic contoured torso (scaled per player buildScale!)
        val torsoPath = Path().apply {
            moveTo(foot.x - 13.5f * wScale + leanX * 0.65f, shoulderY + 1.5f * s)
            quadraticTo(foot.x + leanX * 0.72f, shoulderY - 3.5f * s, foot.x + 13.5f * wScale + leanX * 0.65f, shoulderY + 1.5f * s)
            lineTo(foot.x + 10.2f * wScale + leanX * 0.15f, hipY - 2f * s)
            lineTo(foot.x - 10.2f * wScale + leanX * 0.15f, hipY - 2f * s)
            close()
        }
        drawPath(
            torsoPath,
            brush = Brush.horizontalGradient(
                listOf(outfit.shirtHighlight, outfit.shirtColor, outfit.shirtShade),
                startX = foot.x - 14f * wScale + leanX * 0.3f,
                endX = foot.x + 14f * wScale + leanX * 0.3f,
            ),
        )
        drawLine(
            color = Color(0xFF1A0D07).copy(alpha = 0.2f),
            start = Offset(foot.x - 8f * wScale + leanX * 0.15f, hipY - 3f * s),
            end = Offset(foot.x + 8f * wScale + leanX * 0.15f, hipY - 3f * s),
            strokeWidth = 1.6f * s,
        )
        if (outfit.isVest) {
            drawArc(
                color = outfit.skinColor,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(foot.x - 6.2f * wScale + leanX * 0.62f, shoulderY - 2f * s),
                size = Size(12.4f * wScale, 9f * s),
            )
        } else {
            drawArc(
                color = outfit.shirtShade,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(foot.x - 5.2f * wScale + leanX * 0.62f, shoulderY - 2.2f * s),
                size = Size(10.4f * wScale, 6f * s),
                style = Stroke(width = 1.8f * s),
            )
        }

        // 7. Front arm: celebrates high in V, waves for ball, droops when slumped, or swings opposite to legs
        if (isCelebrating) {
            val pump = sin(p.celebrateAnim * 10f + p.number + 0.6f) * 5.0f * s
            drawAthleticArm(
                shoulder = Offset(foot.x + 12.2f * wScale + leanX * 0.45f, shoulderY + 2f * s),
                elbow = Offset(foot.x + 19.5f * wScale, shoulderY - 9f * s + pump * 0.4f),
                hand = Offset(foot.x + 22.5f * wScale, shoulderY - 24f * s + pump),
                outfit = outfit,
                s = s,
                isSunlitSide = false,
            )
        } else if (p.callingForBall) {
            val wave = sin(elapsed * 8.5f + p.number) * 4.5f * s
            drawAthleticArm(
                shoulder = Offset(foot.x + 12.2f * wScale + leanX * 0.5f, shoulderY + 2f * s),
                elbow = Offset(foot.x + 17.5f * wScale + wave * 0.4f, shoulderY - 10f * s),
                hand = Offset(foot.x + 15.2f * wScale + wave, shoulderY - 22f * s),
                outfit = outfit,
                s = s,
                isSunlitSide = false,
            )
        } else {
            drawAthleticArm(
                shoulder = Offset(foot.x + 12.2f * wScale + leanX * 0.5f, shoulderY + 2f * s),
                elbow = Offset(foot.x + 15.2f * wScale + leanX * 0.35f + armSwing * 0.30f, shoulderY + (if (p.isSlumped) 14f else 12f) * s - armSwing * 0.28f),
                hand = Offset(foot.x + 13.8f * wScale + leanX * 0.2f + armSwing * 0.50f, shoulderY + (if (p.isSlumped) 24f else 21f) * s - armSwing * 0.48f),
                outfit = outfit,
                s = s,
                isSunlitSide = false,
            )
        }

        // Dash burst ring
        if (p.dashTimer > 0f) {
            drawOval(
                color = SunGold.copy(alpha = 0.48f),
                topLeft = Offset(foot.x - 21f * wScale, foot.y - 54f * s),
                size = Size(42f * wScale, 50f * s),
                style = Stroke(width = 3f * s),
            )
        }

        // 8. Neck
        drawRect(
            brush = Brush.horizontalGradient(listOf(outfit.skinHighlight, outfit.skinColor, outfit.skinShade)),
            topLeft = Offset(headCenter.x - 3.6f * wScale, neckY - 3f * s),
            size = Size(7.2f * wScale, 8f * s),
        )

        // 9. Head with 3D sunlit skin shading, ears, expressive face & unique hairstyle!
        drawDetailedHeadAndHair(
            headCenter = headCenter,
            outfit = outfit,
            facingX = p.facingX,
            facingY = p.facingY,
            elapsed = elapsed,
            s = s,
            isCelebrating = isCelebrating,
            isSlumped = p.isSlumped,
            isLunging = p.lungeAnim > 0.1f,
        )
    }

    // 10. Small readable floating name tag above head (tuned for both portrait & landscape)
    val label = p.name
    val badgeY = headCenter.y - 17.5f * s
    drawContext.canvas.nativeCanvas.apply {
        labelTextPaint.textSize = (if (proj.isLandscape) 12.5f * s else 10.8f * s).coerceIn(21f, 30f)
        val textW = labelTextPaint.measureText(label)
        val padH = 8.0f * s
        val pillH = (if (proj.isLandscape) 17.5f else 15.5f) * s
        val pillTop = badgeY - pillH * 0.72f
        val pillBottom = pillTop + pillH

        labelBgPaint.color = when {
            p.isMarker -> 0xE0B91C1C.toInt()
            p.isUser -> 0xD8111827.toInt()
            else -> 0xB819100B.toInt()
        }
        drawRoundRect(
            headCenter.x - textW * 0.5f - padH,
            pillTop,
            headCenter.x + textW * 0.5f + padH,
            pillBottom,
            pillH * 0.5f,
            pillH * 0.5f,
            labelBgPaint,
        )

        labelTextPaint.color = if (p.isMarker) 0xFFFFF1F2.toInt() else 0xFFFBF5EA.toInt()
        drawText(label, headCenter.x, pillBottom - pillH * 0.27f, labelTextPaint)
    }
}

private fun DrawScope.drawAthleticLeg(
    hip: Offset,
    knee: Offset,
    ankle: Offset,
    outfit: StreetOutfit,
    s: Float,
    facingX: Float,
) {
    // Thigh
    drawLine(outfit.skinColor, hip, knee, 6.4f * s, StrokeCap.Round)
    // Lower leg / calf
    drawLine(outfit.skinShade, knee, ankle, 5.2f * s, StrokeCap.Round)
    // Short athletic sock
    val sockStart = Offset(knee.x + (ankle.x - knee.x) * 0.52f, knee.y + (ankle.y - knee.y) * 0.52f)
    drawLine(outfit.sockColor, sockStart, ankle, 5.6f * s, StrokeCap.Butt)

    // Proper football boot / sneaker pointing along facing direction
    val toeDir = if (facingX >= 0f) 1f else -1f
    val bootCenter = Offset(ankle.x + toeDir * 2.5f * s, ankle.y + 1.0f * s)
    // Sole
    drawOval(Color(0xFF1A1614), Offset(bootCenter.x - 5.8f * s, bootCenter.y - 1.2f * s), Size(11.6f * s, 4.6f * s))
    // Upper boot
    drawOval(outfit.bootColor, Offset(bootCenter.x - 5.5f * s, bootCenter.y - 3.2f * s), Size(11.0f * s, 5.2f * s))
    // Boot stripe accent
    drawLine(
        outfit.bootAccent,
        Offset(bootCenter.x - 2.5f * s, bootCenter.y - 1.0f * s),
        Offset(bootCenter.x + 2.8f * s * toeDir, bootCenter.y - 0.5f * s),
        1.8f * s,
        StrokeCap.Round,
    )
}

private fun DrawScope.drawAthleticArm(
    shoulder: Offset,
    elbow: Offset,
    hand: Offset,
    outfit: StreetOutfit,
    s: Float,
    isSunlitSide: Boolean,
) {
    // Short sleeve only if t-shirt (not vest)
    val armSkin = if (isSunlitSide) outfit.skinColor else outfit.skinShade
    drawLine(armSkin, shoulder, elbow, 5.0f * s, StrokeCap.Round)
    drawLine(armSkin, elbow, hand, 4.2f * s, StrokeCap.Round)
    // Palm + thumb hand silhouette
    drawOval(armSkin, Offset(hand.x - 2.6f * s, hand.y - 2.9f * s), Size(5.2f * s, 5.8f * s))
    drawCircle(
        color = if (isSunlitSide) outfit.skinHighlight else outfit.skinColor,
        radius = 1.35f * s,
        center = Offset(hand.x + (if (isSunlitSide) 2.0f else -2.0f) * s, hand.y - 0.5f * s),
    )

    if (!outfit.isVest) {
        val sleeveEnd = Offset(shoulder.x + (elbow.x - shoulder.x) * 0.55f, shoulder.y + (elbow.y - shoulder.y) * 0.55f)
        drawLine(
            color = if (isSunlitSide) outfit.shirtHighlight else outfit.shirtShade,
            start = shoulder,
            end = sleeveEnd,
            strokeWidth = 7.2f * s,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawDetailedHeadAndHair(
    headCenter: Offset,
    outfit: StreetOutfit,
    facingX: Float,
    facingY: Float,
    elapsed: Float,
    s: Float,
    isCelebrating: Boolean = false,
    isSlumped: Boolean = false,
    isLunging: Boolean = false,
) {
    val headR = 9.0f * s

    // Ears
    drawCircle(outfit.skinShade, radius = 2.2f * s, center = Offset(headCenter.x - headR * 0.92f, headCenter.y + 0.5f * s))
    drawCircle(outfit.skinShade, radius = 2.2f * s, center = Offset(headCenter.x + headR * 0.92f, headCenter.y + 0.5f * s))

    // 3D-shaded spherical head
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(outfit.skinHighlight, outfit.skinColor, outfit.skinShade),
            center = Offset(headCenter.x - headR * 0.35f, headCenter.y - headR * 0.3f),
            radius = headR * 1.45f,
        ),
        radius = headR,
        center = headCenter,
    )

    // Expressive face features when player faces side/toward camera
    if (facingY > -0.40f) {
        val eyeShiftX = (facingX * 2.2f).coerceIn(-2.2f, 2.2f) * s
        val eyeY = headCenter.y + (if (isSlumped) 1.5f else 0.7f) * s
        // Subtle eyebrows (furrowed on lunge, raised on celebrate, drooped when slumped)
        val browTilt = when {
            isLunging -> 0.8f * s
            isSlumped -> -0.7f * s
            else -> 0f
        }
        drawLine(
            outfit.hairColor,
            Offset(headCenter.x - 4.3f * s + eyeShiftX, eyeY - 2.3f * s - browTilt),
            Offset(headCenter.x - 1.5f * s + eyeShiftX, eyeY - 2.3f * s + browTilt),
            1.1f * s,
            StrokeCap.Round,
        )
        drawLine(
            outfit.hairColor,
            Offset(headCenter.x + 1.5f * s + eyeShiftX, eyeY - 2.3f * s + browTilt),
            Offset(headCenter.x + 4.3f * s + eyeShiftX, eyeY - 2.3f * s - browTilt),
            1.1f * s,
            StrokeCap.Round,
        )
        // Eyes
        drawCircle(Color(0xFF1A100B), radius = 1.15f * s, center = Offset(headCenter.x - 2.9f * s + eyeShiftX, eyeY))
        drawCircle(Color(0xFF1A100B), radius = 1.15f * s, center = Offset(headCenter.x + 2.9f * s + eyeShiftX, eyeY))
        // Nose shadow
        drawLine(outfit.skinShade, Offset(headCenter.x + eyeShiftX, eyeY + 0.5f * s), Offset(headCenter.x + eyeShiftX, eyeY + 2.7f * s), 1.0f * s)
        // Mouth expression
        val mouthY = eyeY + 4.2f * s
        if (isCelebrating) {
            drawArc(
                color = Color(0xFFFFF8F0),
                startAngle = 10f,
                sweepAngle = 160f,
                useCenter = true,
                topLeft = Offset(headCenter.x - 2.8f * s + eyeShiftX, mouthY - 1.6f * s),
                size = Size(5.6f * s, 3.4f * s),
            )
        } else if (isSlumped) {
            drawArc(
                color = Color(0xFF3E1C11),
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(headCenter.x - 2.2f * s + eyeShiftX, mouthY - 0.5f * s),
                size = Size(4.4f * s, 2.2f * s),
                style = Stroke(width = 1.1f * s, cap = StrokeCap.Round),
            )
        } else {
            drawLine(
                color = Color(0xFF3E1C11).copy(alpha = 0.72f),
                start = Offset(headCenter.x - 1.8f * s + eyeShiftX, mouthY),
                end = Offset(headCenter.x + 1.8f * s + eyeShiftX, mouthY),
                strokeWidth = 1.0f * s,
                cap = StrokeCap.Round,
            )
        }
    }

    // Distinct hairstyle per street player!
    when (outfit.hairStyle) {
        HairStyle.SHORT_CUT -> {
            drawArc(
                color = outfit.hairColor,
                startAngle = 175f,
                sweepAngle = 190f,
                useCenter = true,
                topLeft = Offset(headCenter.x - headR * 1.02f, headCenter.y - headR * 1.05f),
                size = Size(headR * 2.04f, headR * 1.35f),
            )
        }
        HairStyle.HIGH_FADE -> {
            drawArc(
                color = outfit.hairColor,
                startAngle = 185f,
                sweepAngle = 170f,
                useCenter = true,
                topLeft = Offset(headCenter.x - headR * 0.96f, headCenter.y - headR * 1.25f),
                size = Size(headR * 1.92f, headR * 1.45f),
            )
            // Razor fade highlight rim
            drawArc(
                color = Color(0xFF3E2D24).copy(alpha = 0.5f),
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(headCenter.x - headR * 0.9f, headCenter.y - headR * 1.15f),
                size = Size(headR * 1.8f, headR * 1.2f),
                style = Stroke(width = 1.4f * s),
            )
        }
        HairStyle.DREADLOCKS -> {
            // Crown locs + flowing swaying dreads down the sides/back
            val sway = sin(elapsed * 5f + headCenter.x * 0.04f) * 1.8f * s
            for (i in -3..3) {
                val dx = i * 2.5f * s
                val len = (7.5f + (3 - abs(i)) * 1.2f) * s
                drawLine(
                    color = outfit.hairColor,
                    start = Offset(headCenter.x + dx, headCenter.y - headR * 0.65f),
                    end = Offset(headCenter.x + dx * 1.25f + sway, headCenter.y - headR * 0.2f + len),
                    strokeWidth = 2.4f * s,
                    cap = StrokeCap.Round,
                )
            }
            drawArc(
                color = outfit.hairColor,
                startAngle = 175f,
                sweepAngle = 190f,
                useCenter = true,
                topLeft = Offset(headCenter.x - headR * 1.04f, headCenter.y - headR * 1.12f),
                size = Size(headR * 2.08f, headR * 1.4f),
            )
        }
        HairStyle.BALD -> {
            // Realistic sunlit scalp specular highlight
            drawOval(
                color = Color(0xFFFFE1BC).copy(alpha = 0.42f),
                topLeft = Offset(headCenter.x - headR * 0.55f, headCenter.y - headR * 0.82f),
                size = Size(headR * 0.72f, headR * 0.48f),
            )
        }
        HairStyle.CAP -> {
            // Baseball cap dome + curved visor brim
            drawArc(
                color = outfit.capColor,
                startAngle = 172f,
                sweepAngle = 196f,
                useCenter = true,
                topLeft = Offset(headCenter.x - headR * 1.08f, headCenter.y - headR * 1.16f),
                size = Size(headR * 2.16f, headR * 1.55f),
            )
            // Visor brim pointing toward facing direction
            val brimDir = if (facingX >= 0f) 1f else -1f
            drawOval(
                color = Color(0xFF17181C),
                topLeft = Offset(headCenter.x - headR * 0.65f + brimDir * 4.2f * s, headCenter.y - headR * 0.38f),
                size = Size(headR * 1.45f, headR * 0.44f),
            )
            drawCircle(SunGold, radius = 1.3f * s, center = Offset(headCenter.x, headCenter.y - headR * 1.08f))
        }
    }
}

private fun DrawScope.drawBallTrail(proj: IsoProjector, ball: BallState, equippedBall: ShopItem) {
    if (ball.trailPoints.size < 2) return
    ball.trailPoints.forEachIndexed { idx, (tx, ty) ->
        val alpha = (idx.toFloat() / ball.trailPoints.size) * 0.36f
        val pos = proj.project(tx, ty)
        drawCircle(
            color = equippedBall.accentColor.copy(alpha = alpha),
            radius = (3.8f + idx * 0.6f) * proj.scaleAt(ty),
            center = pos,
        )
    }
}

private fun DrawScope.drawBall3D(proj: IsoProjector, ball: BallState, equippedBall: ShopItem) {
    val ground = proj.project(ball.x, ball.y, 0f)
    val pos = proj.project(ball.x, ball.y, ball.z)
    val s = proj.scaleAt(ball.y)
    val radius = 10.2f * s

    val shadowScale = (1f - ball.z * 0.9f).coerceIn(0.45f, 1f)
    drawOval(
        brush = Brush.radialGradient(
            listOf(Color(0xFF1A0A04).copy(alpha = 0.52f * shadowScale), Color.Transparent),
            center = Offset(ground.x + 5f * s, ground.y + 3f * s),
            radius = radius * 1.45f * shadowScale,
        ),
        topLeft = Offset(ground.x - radius * 1.1f * shadowScale + 5f * s, ground.y - radius * 0.5f * shadowScale + 3f * s),
        size = Size(radius * 2.2f * shadowScale, radius * 1.0f * shadowScale),
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.96f), equippedBall.accentColor, equippedBall.secondaryColor.copy(alpha = 0.78f)),
            center = Offset(pos.x - radius * 0.35f, pos.y - radius * 0.35f),
            radius = radius * 1.32f,
        ),
        radius = radius,
        center = pos,
    )

    rotate(degrees = (ball.rollAngle * 57.3f), pivot = pos) {
        drawCircle(equippedBall.secondaryColor, radius * 0.38f, pos)
        for (i in 0 until 5) {
            val a = i * (2f * PI.toFloat() / 5f)
            drawCircle(
                equippedBall.secondaryColor,
                radius * 0.24f,
                Offset(pos.x + cos(a) * radius * 0.68f, pos.y + sin(a) * radius * 0.68f),
            )
        }
    }

    drawCircle(Color(0xFF1A120E).copy(alpha = 0.42f), radius, pos, style = Stroke(width = 1.4f))
}

private fun DrawScope.drawDustParticles(proj: IsoProjector, snapshot: MatchSnapshot) {
    for (d in snapshot.dust) {
        val ratio = 1f - (d.life / d.maxLife)
        val pos = proj.project(d.x, d.y, d.z)
        drawCircle(
            color = Color(d.colorHex).copy(alpha = ratio * 0.5f),
            radius = (d.radius * 260f * (1.25f - ratio * 0.4f)) * proj.scaleAt(d.y),
            center = pos,
        )
    }
}

private fun DrawScope.drawWarmSunGlaze(elapsed: Float) {
    val beam = Path().apply {
        moveTo(0f, 0f)
        lineTo(size.width * 0.42f, 0f)
        lineTo(size.width * 0.94f, size.height * 0.74f)
        lineTo(size.width * 0.14f, size.height * 0.74f)
        close()
    }
    drawPath(
        beam,
        brush = Brush.verticalGradient(
            listOf(Color(0xFFFFD88A).copy(alpha = 0.16f), Color.Transparent),
        ),
    )

    for (i in 0 until 16) {
        val mx = ((i * 73f + elapsed * (9f + (i % 4) * 3f)) % size.width)
        val my = ((i * 119f + sin(elapsed * 0.9f + i) * 26f) % (size.height * 0.88f))
        val alpha = 0.14f + 0.12f * sin(elapsed * 2f + i)
        drawCircle(Color(0xFFFFE1A8).copy(alpha = alpha), radius = 1.8f + (i % 3), center = Offset(mx, my))
    }
}

private fun DrawScope.drawScreenVignette() {
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                Color.Transparent,
                Color(0xFF140804).copy(alpha = 0.28f),
                Color(0xFF0E0502).copy(alpha = 0.58f),
            ),
            center = Offset(size.width * 0.5f, size.height * 0.52f),
            radius = maxOf(size.width, size.height) * 0.68f,
        ),
    )
}

private fun DrawScope.drawCallouts(proj: IsoProjector, snapshot: MatchSnapshot) {
    drawContext.canvas.nativeCanvas.apply {
        for (c in snapshot.callouts) {
            val pos = proj.project(c.x, c.y, 0.28f)
            val progress = c.age / c.maxAge
            val alpha = ((1f - progress) * 255).toInt().coerceIn(0, 255)
            calloutPaint.textSize = if (c.isAlert) 48f else 36f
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
