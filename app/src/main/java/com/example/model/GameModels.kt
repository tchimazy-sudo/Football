package com.example.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.PitchBlue
import com.example.ui.theme.PitchTeal
import com.example.ui.theme.SunGold

enum class AppScreen {
    HOME,
    VENUE_SELECT,
    GAMEPLAY,
    TRAINING,
    TEAM,
    SHOP,
    EXTRAS,
}

enum class VenueType(
    val id: String,
    val title: String,
    val subtitle: String,
    val tagline: String,
) {
    BEHIND_THE_HOUSE(
        id = "house",
        title = "Behind the house",
        subtitle = "Dirt yard, brick wall & old tyres",
        tagline = "SQUARE YARD • WARM SUN",
    ),
    IN_THE_NEIGHBOURHOOD(
        id = "neighbourhood",
        title = "In the neighbourhood",
        subtitle = "Circle pitch made of tyres",
        tagline = "TYRE RING • GOLDEN STREET",
    ),
}

enum class MatchStatus {
    PLAYING,
    PAUSED,
    WIN,
    TIME_UP,
}

@Immutable
data class PlayerEntity(
    val id: String,
    val name: String,
    val number: Int,
    val isUser: Boolean,
    val isMarker: Boolean,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val facingX: Float = 0f,
    val facingY: Float = -1f,
    val homeX: Float,
    val homeY: Float,
    val skinColorHex: Long,
    val hairStyle: Int,
    val walkPhase: Float = 0f,
    val kickAnim: Float = 0f,
    val lungeAnim: Float = 0f,
    val controlAnim: Float = 0f,
    val turnLean: Float = 0f,
    val celebrateAnim: Float = 0f,
    val eliminatedWalkOff: Float = 0f,
    val isSlumped: Boolean = false,
    val heightScale: Float = 1f,
    val buildScale: Float = 1f,
    val dashTimer: Float = 0f,
    val dashCooldown: Float = 0f,
    val stamina: Float = 1f,
    val callingForBall: Boolean = false,
    val dribbleSide: Float = 1f,
    val holdTimer: Float = 0f,
    val speedRating: Int = 80,
    val passRating: Int = 80,
    val roleLabel: String = "Winger",
)

@Immutable
data class BallState(
    val x: Float,
    val y: Float,
    val z: Float = 0f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val vz: Float = 0f,
    val ownerId: String? = "user",
    val lastPasserId: String? = null,
    val targetId: String? = null,
    val inFlight: Boolean = false,
    val rollAngle: Float = 0f,
    val trailPoints: List<Pair<Float, Float>> = emptyList(),
)

@Immutable
data class DustParticle(
    val x: Float,
    val y: Float,
    val z: Float,
    val vx: Float,
    val vy: Float,
    val vz: Float,
    val life: Float,
    val maxLife: Float,
    val radius: Float,
    val colorHex: Long,
)

@Immutable
data class FloatingCallout(
    val id: Long,
    val text: String,
    val x: Float,
    val y: Float,
    val age: Float,
    val maxAge: Float,
    val isAlert: Boolean = false,
    val isGold: Boolean = false,
)

@Immutable
data class ConfettiPiece(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val rotation: Float,
    val rotSpeed: Float,
    val size: Float,
    val colorHex: Long,
)

@Immutable
data class MatchSnapshot(
    val status: MatchStatus = MatchStatus.PLAYING,
    val venue: VenueType = VenueType.BEHIND_THE_HOUSE,
    val isTrainingMode: Boolean = false,
    val players: List<PlayerEntity> = emptyList(),
    val ball: BallState = BallState(0f, 0.62f),
    val passes: Int = 0,
    val targetPasses: Int = 15,
    val timeRemainingSeconds: Float = 169f,
    val markerSpeedLevel: Int = 1,
    val bestStreakThisMatch: Int = 0,
    val turnoversThisMatch: Int = 0,
    val lastCoinsEarned: Int = 0,
    val dust: List<DustParticle> = emptyList(),
    val callouts: List<FloatingCallout> = emptyList(),
    val confetti: List<ConfettiPiece> = emptyList(),
    val bannerText: String? = null,
    val bannerTimer: Float = 0f,
    val screenShake: Float = 0f,
    val cameraOffsetX: Float = 0f,
    val cameraOffsetY: Float = 0f,
    val userIsMarker: Boolean = false,
    val userHasBall: Boolean = true,
    val userStamina: Float = 1f,
    val userDashCooldownRatio: Float = 0f,
    val elapsedTime: Float = 0f,
    val eventSeq: Long = 0L,
    val lastEvent: MatchEvent = MatchEvent.NONE,
)

enum class MatchEvent {
    NONE,
    PASS,
    DASH,
    INTERCEPT_USER_IN,
    INTERCEPT_USER_OUT,
    WIN,
    SPEED_UP,
}

enum class ShopCategory { BALL, KIT }

@Immutable
data class ShopItem(
    val id: String,
    val name: String,
    val description: String,
    val category: ShopCategory,
    val price: Int,
    val accentColor: Color,
    val secondaryColor: Color,
)

val SHOP_CATALOG: List<ShopItem> = listOf(
    ShopItem(
        id = "kit_royal_blue",
        name = "Township Blue",
        description = "Classic yard rondo blue jersey",
        category = ShopCategory.KIT,
        price = 0,
        accentColor = PitchBlue,
        secondaryColor = Color(0xFFFFFFFF),
    ),
    ShopItem(
        id = "kit_teal_street",
        name = "Harare Teal",
        description = "Vibrant teal strip with gold trim",
        category = ShopCategory.KIT,
        price = 100,
        accentColor = PitchTeal,
        secondaryColor = SunGold,
    ),
    ShopItem(
        id = "kit_sky_captain",
        name = "Sky Captain",
        description = "Cool sky jersey with chalk stripes",
        category = ShopCategory.KIT,
        price = 150,
        accentColor = Color(0xFF38BDF8),
        secondaryColor = Color(0xFF0F172A),
    ),
    ShopItem(
        id = "ball_classic",
        name = "Yard Classic",
        description = "Scuffed black & white leather ball",
        category = ShopCategory.BALL,
        price = 0,
        accentColor = Color(0xFFF5EFE6),
        secondaryColor = Color(0xFF1F1D1B),
    ),
    ShopItem(
        id = "ball_gold_tape",
        name = "Golden Tape",
        description = "Weighted sun-gold street special",
        category = ShopCategory.BALL,
        price = 120,
        accentColor = SunGold,
        secondaryColor = Color(0xFF43281B),
    ),
    ShopItem(
        id = "ball_sunset_flame",
        name = "Sunset Flame",
        description = "High-visibility burnt orange ball",
        category = ShopCategory.BALL,
        price = 180,
        accentColor = Color(0xFFF26419),
        secondaryColor = Color(0xFFFFE1A8),
    ),
)

@Immutable
data class PlayerProfile(
    val playerName: String = "Player",
    val coins: Int = 200,
    val selectedVenue: VenueType = VenueType.BEHIND_THE_HOUSE,
    val wins: Int = 0,
    val bestStreak: Int = 0,
    val totalPasses: Int = 0,
    val ownedItemIds: Set<String> = setOf("kit_royal_blue", "ball_classic"),
    val equippedKitId: String = "kit_royal_blue",
    val equippedBallId: String = "ball_classic",
    val hapticsEnabled: Boolean = true,
) {
    val equippedKit: ShopItem
        get() = SHOP_CATALOG.firstOrNull { it.id == equippedKitId } ?: SHOP_CATALOG.first()

    val equippedBall: ShopItem
        get() = SHOP_CATALOG.firstOrNull { it.id == equippedBallId }
            ?: SHOP_CATALOG.first { it.category == ShopCategory.BALL }
}
