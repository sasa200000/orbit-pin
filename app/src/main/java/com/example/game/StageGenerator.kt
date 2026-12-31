package com.example.game

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

object StageGenerator {

    const val HANDCRAFTED_STAGE_COUNT = 30

    fun generate(stage: Int): StageConfig {
        val s = stage.coerceAtLeast(1)
        return when (s) {
            1 -> StageConfig(1, 6, listOf(0f, 180f), listOf(270f), 58f, 1f, RotationPattern.STEADY, 4.0f, 0f)
            2 -> StageConfig(2, 8, evenAngles(4, 0f), listOf(45f, 225f), 68f, -1f, RotationPattern.STEADY, 4.0f, 0f)
            3 -> StageConfig(3, 9, evenAngles(3, 30f), listOf(150f, 330f), 76f, 1f, RotationPattern.PULSE, 3.2f, 0.48f)
            4 -> StageConfig(4, 10, evenAngles(5, 15f), listOf(51f, 195f), 78f, 1f, RotationPattern.REVERSE, 3.4f, 0.25f)
            5 -> StageConfig(5, 11, listOf(0f, 22f, 120f, 142f, 240f, 262f), listOf(72f, 192f, 312f), 82f, -1f, RotationPattern.STEADY, 3.5f, 0f)
            6 -> StageConfig(6, 11, evenAngles(6, 0f), listOf(30f, 150f, 270f), 88f, 1f, RotationPattern.STUTTER, 2.1f, 0.90f)
            7 -> StageConfig(7, 12, evenAngles(6, 15f), listOf(90f, 210f), 94f, -1f, RotationPattern.SWING, 2.8f, 0.85f)
            8 -> StageConfig(8, 13, listOf(0f, 24f, 48f, 180f, 204f, 228f), listOf(114f, 294f), 92f, 1f, RotationPattern.REVERSE, 2.8f, 0.30f)
            9 -> StageConfig(9, 13, evenAngles(7, 12f), listOf(38f, 192f), 96f, -1f, RotationPattern.BURST, 2.2f, 0.85f)
            10 -> StageConfig(10, 14, evenAngles(8, 0f), listOf(22.5f, 112.5f, 202.5f, 292.5f), 100f, 1f, RotationPattern.PULSE, 2.1f, 0.65f)

            // Stages 11–20: Escalating rhythms & tight cluster pockets
            11 -> StageConfig(11, 10, listOf(0f, 20f, 40f, 180f, 200f), listOf(105f, 285f), 108f, -1f, RotationPattern.STEADY, 3.0f, 0f)
            12 -> StageConfig(12, 12, evenAngles(4, 45f), listOf(0f, 90f, 180f, 270f), 102f, 1f, RotationPattern.SWING, 2.4f, 0.92f)
            13 -> StageConfig(13, 13, listOf(0f, 26f, 120f, 146f, 240f, 266f), listOf(72f, 192f, 312f), 98f, -1f, RotationPattern.BURST, 2.0f, 0.90f)
            14 -> StageConfig(14, 14, evenAngles(7, 0f), listOf(25f, 128f, 231f), 102f, 1f, RotationPattern.REVERSE, 2.5f, 0.30f)
            15 -> StageConfig(15, 11, listOf(0f, 18f, 36f, 54f, 180f, 198f, 216f), listOf(112f, 292f), 88f, 1f, RotationPattern.STUTTER, 1.95f, 0.92f)
            16 -> StageConfig(16, 14, evenAngles(6, 30f), listOf(60f, 180f, 300f), 108f, -1f, RotationPattern.PULSE, 2.0f, 0.72f)
            17 -> StageConfig(17, 13, listOf(0f, 24f, 96f, 120f, 192f, 216f, 288f), listOf(60f, 156f, 252f), 104f, 1f, RotationPattern.SWING, 2.25f, 0.95f)
            18 -> StageConfig(18, 15, evenAngles(5, 10f), listOf(46f, 118f, 262f), 110f, -1f, RotationPattern.REVERSE, 2.3f, 0.30f)
            19 -> StageConfig(19, 13, listOf(0f, 22f, 44f, 140f, 162f, 260f, 282f), listOf(92f, 212f, 322f), 108f, 1f, RotationPattern.BURST, 1.85f, 0.92f)
            20 -> StageConfig(20, 15, evenAngles(8, 22.5f), listOf(0f, 90f, 180f, 270f), 116f, -1f, RotationPattern.PULSE, 1.9f, 0.70f)

            // Stages 21–30: Pro arcade mastery gauntlet
            21 -> StageConfig(21, 12, listOf(0f, 20f, 40f, 120f, 140f, 220f, 240f, 320f), listOf(80f, 180f, 280f), 118f, 1f, RotationPattern.STEADY, 2.6f, 0f)
            22 -> StageConfig(22, 14, evenAngles(6, 0f), listOf(30f, 150f, 270f), 114f, -1f, RotationPattern.SWING, 2.1f, 0.98f)
            23 -> StageConfig(23, 13, listOf(0f, 22f, 44f, 150f, 172f, 194f, 300f), listOf(96f, 248f), 112f, 1f, RotationPattern.STUTTER, 1.75f, 0.95f)
            24 -> StageConfig(24, 15, evenAngles(7, 25f), listOf(50f, 155f, 260f), 116f, -1f, RotationPattern.REVERSE, 2.15f, 0.30f)
            25 -> StageConfig(25, 14, listOf(0f, 19f, 38f, 118f, 137f, 220f, 239f, 315f), listOf(78f, 178f, 278f), 118f, 1f, RotationPattern.BURST, 1.75f, 0.95f)
            26 -> StageConfig(26, 15, evenAngles(8, 0f), listOf(22.5f, 112.5f, 202.5f, 292.5f), 120f, -1f, RotationPattern.PULSE, 1.75f, 0.72f)
            27 -> StageConfig(27, 14, listOf(0f, 24f, 48f, 135f, 159f, 225f, 249f, 315f), listOf(92f, 192f, 282f), 116f, 1f, RotationPattern.SWING, 2.0f, 1.0f)
            28 -> StageConfig(28, 15, evenAngles(9, 10f), listOf(30f, 150f, 270f), 122f, -1f, RotationPattern.REVERSE, 2.05f, 0.30f)
            29 -> StageConfig(29, 14, listOf(0f, 18f, 36f, 120f, 138f, 156f, 240f, 258f, 276f), listOf(78f, 198f, 318f), 118f, 1f, RotationPattern.STUTTER, 1.68f, 0.95f)
            30 -> StageConfig(30, 16, evenAngles(8, 0f), listOf(22.5f, 67.5f, 157.5f, 247.5f), 124f, -1f, RotationPattern.BURST, 1.65f, 0.95f)

            else -> generateProcedural(s)
        }
    }

    private fun generateProcedural(stage: Int): StageConfig {
        val rng = Random(stage * 7919 + 42)
        val starterCount = min(10, 6 + ((stage - 30) / 5)).coerceAtLeast(6)
        val maxTotalPins = 26
        val pinsToFire = min(maxTotalPins - starterCount, 12 + (stage / 6)).coerceIn(11, 16)

        val pattern = when (stage % 6) {
            0 -> RotationPattern.BURST
            1 -> RotationPattern.STEADY
            2 -> RotationPattern.SWING
            3 -> RotationPattern.REVERSE
            4 -> RotationPattern.PULSE
            else -> RotationPattern.STUTTER
        }

        val starters = if (rng.nextBoolean()) {
            evenAngles(starterCount, offset = rng.nextInt(0, 360).toFloat())
        } else {
            val clusters = if (starterCount >= 6 && rng.nextBoolean()) 3 else 2
            val perCluster = starterCount / clusters
            val gap = 22f
            buildList {
                for (c in 0 until clusters) {
                    val base = (360f / clusters) * c + rng.nextInt(0, 20)
                    for (k in 0 until perCluster) {
                        add(normalizeAngle(base + k * gap))
                    }
                }
                val rem = starterCount - size
                if (rem > 0) {
                    add(normalizeAngle(180f / clusters + rng.nextInt(-10, 11)))
                }
            }.sorted()
        }

        val bonusCount = if (stage % 3 == 0) 3 else 2
        val bonusAngles = mutableListOf<Float>()
        var attempts = 0
        while (bonusAngles.size < bonusCount && attempts < 60) {
            attempts++
            val candidate = rng.nextInt(0, 360).toFloat()
            val farFromStarters = starters.all { angularDistance(it, candidate) >= 20f }
            val farFromBonuses = bonusAngles.all { angularDistance(it, candidate) >= 60f }
            if (farFromStarters && farFromBonuses) {
                bonusAngles.add(candidate)
            }
        }

        val baseSpeed = (118f + (stage - 30) * 2.2f).coerceAtMost(148f)
        val direction = if (stage % 2 == 0) -1f else 1f
        val period = (2.1f - (stage - 30) * 0.02f).coerceIn(1.5f, 2.5f)
        val amplitude = when (pattern) {
            RotationPattern.STEADY -> 0f
            RotationPattern.PULSE -> 0.70f
            RotationPattern.REVERSE -> 0.30f
            RotationPattern.STUTTER -> 0.94f
            RotationPattern.SWING -> 1.0f
            RotationPattern.BURST -> 0.94f
        }

        return StageConfig(
            stageNumber = stage,
            pinsToFire = pinsToFire,
            starterAnglesDeg = starters,
            bonusNodeAnglesDeg = bonusAngles,
            baseSpeedDegPerSec = baseSpeed,
            direction = direction,
            pattern = pattern,
            patternPeriodSec = period,
            patternAmplitude = amplitude
        )
    }

    private fun evenAngles(count: Int, offset: Float = 0f): List<Float> =
        List(count) { i -> normalizeAngle(offset + (360f / count) * i) }

    fun normalizeAngle(angleDeg: Float): Float {
        var a = angleDeg % 360f
        if (a < 0f) a += 360f
        return a
    }

    fun angularDistance(aDeg: Float, bDeg: Float): Float {
        val diff = abs(normalizeAngle(aDeg) - normalizeAngle(bDeg))
        return min(diff, 360f - diff)
    }

    /** Compute smooth wheel angular velocity (deg/sec) for the current elapsed stage time. */
    fun computeVelocity(
        config: StageConfig,
        elapsedSec: Float,
    ): Pair<Float, Float> {
        val base = config.baseSpeedDegPerSec
        return when (config.pattern) {
            RotationPattern.STEADY -> {
                (base * config.direction) to config.direction
            }
            RotationPattern.PULSE -> {
                val wave = sin(elapsedSec * (2.0 * Math.PI / config.patternPeriodSec)).toFloat()
                val factor = 1f + config.patternAmplitude * wave
                (base * factor * config.direction) to config.direction
            }
            RotationPattern.REVERSE -> {
                val cycle = (elapsedSec / config.patternPeriodSec) % 2f
                val dir = if (cycle < 1f) config.direction else -config.direction
                val localPhase = cycle % 1f
                val ramp = when {
                    localPhase < 0.14f -> 0.25f + 0.75f * (localPhase / 0.14f)
                    localPhase > 0.86f -> 0.25f + 0.75f * ((1f - localPhase) / 0.14f)
                    else -> 1f
                }
                (base * ramp * dir) to dir
            }
            RotationPattern.STUTTER -> {
                val wave = cos(elapsedSec * (2.0 * Math.PI / config.patternPeriodSec)).toFloat()
                val factor = ((wave + 0.35f) / 1.35f).coerceIn(0.08f, 1.35f)
                (base * (1f + (factor - 0.55f) * config.patternAmplitude) * config.direction) to config.direction
            }
            RotationPattern.SWING -> {
                // Smooth pendulum oscillation reversing smoothly back and forth
                val wave = sin(elapsedSec * (2.0 * Math.PI / config.patternPeriodSec)).toFloat()
                val signed = base * 1.18f * config.patternAmplitude * wave * config.direction
                val dir = if (signed >= 0f) 1f else -1f
                signed to dir
            }
            RotationPattern.BURST -> {
                // Quick whip acceleration followed by crisp slow-motion aiming window
                val cycle = (elapsedSec % config.patternPeriodSec) / config.patternPeriodSec
                val mult = when {
                    cycle < 0.28f -> 1.85f
                    cycle < 0.42f -> 1.85f - ((cycle - 0.28f) / 0.14f) * 1.45f
                    cycle < 0.84f -> 0.40f
                    else -> 0.40f + ((cycle - 0.84f) / 0.16f) * 1.45f
                }
                (base * mult * config.direction) to config.direction
            }
        }
    }
}
