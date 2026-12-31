package com.example.game

import androidx.compose.runtime.Immutable
import com.example.ui.theme.AppThemeId

enum class GamePhase {
    HOME,
    PLAYING,
    STAGE_CLEAR,
    GAME_OVER
}

enum class RotationPattern {
    STEADY,
    PULSE,
    REVERSE,
    STUTTER,
    SWING,
    BURST
}

enum class PinSkin(
    val id: String,
    val unlockStage: Int,
) {
    CLASSIC("classic", 1),
    BLAZE("blaze", 3),
    PULSE("pulse", 5);

    companion object {
        fun fromId(id: String?): PinSkin = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

enum class PinTint {
    STARTER_BLACK,
    PLAYER_ORANGE,
    PLAYER_PINK,
    PLAYER_BLACK
}

@Immutable
data class StageConfig(
    val stageNumber: Int,
    val pinsToFire: Int,
    val starterAnglesDeg: List<Float>,
    val bonusNodeAnglesDeg: List<Float>,
    val baseSpeedDegPerSec: Float,
    val direction: Float,
    val pattern: RotationPattern,
    val patternPeriodSec: Float,
    val patternAmplitude: Float,
)

@Immutable
data class AttachedPin(
    val id: Int,
    val angleDeg: Float, // angle in wheel local frame; 90f = straight down
    val number: Int?,    // null for pre-planted starter pins
    val tint: PinTint,
    val popProgress: Float = 1f, // 0 -> 1 elastic scale animation on stick
    val isClutch: Boolean = false,
)

@Immutable
data class BonusNode(
    val id: Int,
    val angleDeg: Float,
    val collected: Boolean = false,
    val pulsePhase: Float = 0f,
)

@Immutable
data class FlyingPin(
    val id: Int,
    val number: Int,
    val distanceFromCenter: Float, // starts below wheel, flies up toward ORBIT_RADIUS
    val tint: PinTint,
)

@Immutable
data class DetachedPin(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val angleDeg: Float,
    val angularVelDeg: Float,
    val tint: PinTint,
    val alpha: Float = 1f,
)

@Immutable
data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val life: Float,
    val maxLife: Float,
    val colorIndex: Int, // 0 = orange, 1 = pink, 2 = black
    val isDiamond: Boolean = false,
)

@Immutable
data class Shockwave(
    val x: Float,
    val y: Float,
    val radius: Float,
    val maxRadius: Float,
    val alpha: Float,
    val colorIndex: Int, // 0 = orange, 1 = pink, 2 = black
    val strokeWidth: Float,
)

@Immutable
data class FloatingCallout(
    val id: Int,
    val text: String,
    val x: Float,
    val y: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val colorIndex: Int, // 0 = orange, 1 = pink, 2 = black
)

@Immutable
data class GameUiState(
    val phase: GamePhase = GamePhase.HOME,
    val stage: Int = 1,
    val score: Int = 0,
    val bestScore: Int = 0,
    val highestStage: Int = 1,
    val bestCombo: Int = 0,
    val currentCombo: Int = 0,
    val lastRunNewBest: Boolean = false,
    val pattern: RotationPattern = RotationPattern.STEADY,
    val wheelAngleDeg: Float = 0f,
    val wheelDirection: Float = 1f,
    val wheelRecoilY: Float = 0f,
    val wheelScale: Float = 1f,
    val pinsRemaining: Int = 0,
    val totalPinsToFire: Int = 0,
    val nextPinNumber: Int = 0,
    val attachedPins: List<AttachedPin> = emptyList(),
    val bonusNodes: List<BonusNode> = emptyList(),
    val flyingPins: List<FlyingPin> = emptyList(),
    val detachedPins: List<DetachedPin> = emptyList(),
    val particles: List<Particle> = emptyList(),
    val shockwaves: List<Shockwave> = emptyList(),
    val callouts: List<FloatingCallout> = emptyList(),
    val screenShakeX: Float = 0f,
    val screenShakeY: Float = 0f,
    val flashAlpha: Float = 0f,
    val flashIsPink: Boolean = true,
    val reversePulseAlpha: Float = 0f,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val selectedSkin: PinSkin = PinSkin.CLASSIC,
    val selectedTheme: AppThemeId = AppThemeId.WHITE,
    val stageClearBlastProgress: Float = 0f,
    val collisionHighlightAngleDeg: Float? = null,
    val showClutchBanner: Boolean = false,
    val frameTick: Long = 0L,
)

object GameConstants {
    // Normalized world space relative to core radius = 1.0f
    const val CORE_RADIUS = 1.0f
    const val PIN_LENGTH = 1.15f
    const val ORBIT_RADIUS = CORE_RADIUS + PIN_LENGTH // 2.15f
    const val PIN_HEAD_RADIUS = 0.145f
    const val LAUNCH_DISTANCE = 3.55f
    const val PIN_LAUNCH_SPEED = 11.8f // world units / sec (ultra snappy!)

    // Angular collision & clutch thresholds (degrees on orbit circumference)
    // Two heads visually touch at ~7.73°; 9.1° feels super fair and crisp.
    const val COLLISION_ANGLE_DEG = 9.1f
    const val CLUTCH_ANGLE_DEG = 16.5f
    const val BONUS_HIT_ANGLE_DEG = 13.5f
    const val BOTTOM_ANGLE_DEG = 90f
}
