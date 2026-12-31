package com.example.game

import android.app.Application
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import com.example.ui.theme.AppThemeId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = GamePreferences(application)
    private val sound = SoundEngine()
    private val rng = Random(System.currentTimeMillis())

    private val vibrator: Vibrator? = run {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = application.getSystemService(VibratorManager::class.java)
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            application.getSystemService(Vibrator::class.java)
        }
    }

    private var stageConfig: StageConfig = StageGenerator.generate(1)
    private var stageElapsedSec: Float = 0f
    private var hitstopTimerSec: Float = 0f
    private var shakeTimerSec: Float = 0f
    private var shakeMagnitude: Float = 0f
    private var nextEntityId: Int = 100
    private var prevWheelDirection: Float = 1f
    private var stageStartScore: Int = 0
    private var pinLaunchCooldownSec: Float = 0f

    private val _uiState = MutableStateFlow(
        GameUiState(
            bestScore = prefs.bestScore,
            highestStage = prefs.highestStage,
            bestCombo = prefs.bestCombo,
            soundEnabled = prefs.soundEnabled,
            hapticsEnabled = prefs.hapticsEnabled,
            selectedSkin = prefs.selectedSkin,
            selectedTheme = prefs.selectedTheme,
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        loadStage(stageNumber = 1, targetPhase = GamePhase.HOME, resetScore = true)
    }

    fun startFromHome() {
        sound.playUiClick(_uiState.value.soundEnabled)
        hapticTick(light = true)
        loadStage(stageNumber = _uiState.value.stage.coerceAtLeast(1), targetPhase = GamePhase.PLAYING, resetScore = true)
    }

    fun startStage(stageNumber: Int) {
        val target = stageNumber.coerceIn(1, _uiState.value.highestStage.coerceAtLeast(1))
        sound.playUiClick(_uiState.value.soundEnabled)
        hapticTick(light = true)
        loadStage(stageNumber = target, targetPhase = GamePhase.PLAYING, resetScore = true)
    }

    fun retryStage() {
        sound.playUiClick(_uiState.value.soundEnabled)
        hapticTick(light = true)
        loadStage(stageNumber = _uiState.value.stage.coerceAtLeast(1), targetPhase = GamePhase.PLAYING, resetScore = true)
    }

    fun restartCurrentStage() {
        sound.playUiClick(_uiState.value.soundEnabled)
        hapticTick(light = true)
        val stage = _uiState.value.stage
        val restoredScore = stageStartScore
        loadStage(stageNumber = stage, targetPhase = GamePhase.PLAYING, resetScore = false)
        _uiState.update { it.copy(score = restoredScore) }
    }

    fun nextStage() {
        sound.playUiClick(_uiState.value.soundEnabled)
        hapticTick(light = true)
        val next = _uiState.value.stage + 1
        loadStage(stageNumber = next, targetPhase = GamePhase.PLAYING, resetScore = false)
    }

    fun goHome() {
        sound.playUiClick(_uiState.value.soundEnabled)
        loadStage(stageNumber = 1, targetPhase = GamePhase.HOME, resetScore = true)
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        prefs.soundEnabled = next
        _uiState.update { it.copy(soundEnabled = next) }
        if (next) sound.playUiClick(true)
    }

    fun toggleHaptics() {
        val next = !_uiState.value.hapticsEnabled
        prefs.hapticsEnabled = next
        _uiState.update { it.copy(hapticsEnabled = next) }
        if (next) hapticTick(light = true)
    }

    fun selectSkin(skin: PinSkin) {
        if (_uiState.value.highestStage < skin.unlockStage) {
            sound.playUiClick(_uiState.value.soundEnabled)
            hapticTick(light = false)
            return
        }
        prefs.selectedSkin = skin
        _uiState.update { state ->
            val updatedPins = state.attachedPins.mapIndexed { idx, pin ->
                if (pin.tint == PinTint.STARTER_BLACK) pin
                else pin.copy(tint = resolvePlayerPinTint(skin, pin.number ?: idx))
            }
            state.copy(selectedSkin = skin, attachedPins = updatedPins)
        }
        sound.playUiClick(_uiState.value.soundEnabled)
        hapticTick(light = true)
    }

    fun selectTheme(theme: AppThemeId) {
        prefs.selectedTheme = theme
        _uiState.update { it.copy(selectedTheme = theme) }
        sound.playUiClick(_uiState.value.soundEnabled)
        hapticTick(light = true)
    }

    fun onBoardTap() {
        val state = _uiState.value
        when (state.phase) {
            GamePhase.HOME -> {
                startFromHome()
                return
            }
            GamePhase.STAGE_CLEAR -> {
                if (state.stageClearBlastProgress >= 0.45f) {
                    nextStage()
                }
                return
            }
            GamePhase.GAME_OVER -> return
            GamePhase.PLAYING -> Unit
        }

        if (state.pinsRemaining <= 0 || pinLaunchCooldownSec > 0f) return
        pinLaunchCooldownSec = 0.055f // ultra fast rapid-fire tapping allowed!

        val pinNumber = state.nextPinNumber
        val tint = resolvePlayerPinTint(state.selectedSkin, pinNumber)
        val launched = FlyingPin(
            id = nextEntityId++,
            number = pinNumber,
            distanceFromCenter = GameConstants.LAUNCH_DISTANCE,
            tint = tint
        )

        sound.playPinLaunch(state.soundEnabled)
        hapticTick(light = true)

        _uiState.update { s ->
            s.copy(
                pinsRemaining = (s.pinsRemaining - 1).coerceAtLeast(0),
                nextPinNumber = (s.nextPinNumber - 1).coerceAtLeast(0),
                flyingPins = s.flyingPins + launched,
            )
        }
    }

    fun stepFrame(rawDtSeconds: Float) {
        val dt = rawDtSeconds.coerceIn(0f, 0.045f)
        if (dt <= 0f) return

        if (pinLaunchCooldownSec > 0f) {
            pinLaunchCooldownSec = (pinLaunchCooldownSec - dt).coerceAtLeast(0f)
        }

        val current = _uiState.value

        // Hitstop freezes wheel/pins briefly for visceral arcade impact
        if (hitstopTimerSec > 0f) {
            hitstopTimerSec = (hitstopTimerSec - dt).coerceAtLeast(0f)
            updateShakeAndFlash(dt)
            return
        }

        stageElapsedSec += dt

        when (current.phase) {
            GamePhase.HOME -> {
                val speed = 34f
                val nextAngle = StageGenerator.normalizeAngle(current.wheelAngleDeg + speed * dt)
                val updatedBonuses = current.bonusNodes.map {
                    it.copy(pulsePhase = it.pulsePhase + dt * 3.5f)
                }
                _uiState.update { s ->
                    s.copy(
                        wheelAngleDeg = nextAngle,
                        bonusNodes = updatedBonuses,
                        frameTick = s.frameTick + 1L
                    )
                }
            }

            GamePhase.PLAYING -> {
                stepPlaying(dt)
            }

            GamePhase.STAGE_CLEAR -> {
                val nextBlast = (current.stageClearBlastProgress + dt * 1.45f).coerceAtMost(1.2f)
                val spinBoost = 240f * (1f + nextBlast * 2.2f)
                val nextAngle = StageGenerator.normalizeAngle(
                    current.wheelAngleDeg + spinBoost * current.wheelDirection * dt
                )
                val nextParticles = stepParticles(current.particles, dt)
                val nextWaves = stepShockwaves(current.shockwaves, dt)
                val nextCallouts = stepCallouts(current.callouts, dt)
                val nextFlash = (current.flashAlpha - dt * 2.2f).coerceAtLeast(0f)
                val nextScale = lerp(current.wheelScale, 1f + nextBlast * 0.14f, dt * 8f)
                _uiState.update { s ->
                    s.copy(
                        wheelAngleDeg = nextAngle,
                        stageClearBlastProgress = nextBlast,
                        wheelScale = nextScale,
                        particles = nextParticles,
                        shockwaves = nextWaves,
                        callouts = nextCallouts,
                        flashAlpha = nextFlash,
                        frameTick = s.frameTick + 1L
                    )
                }
                updateShakeAndFlash(dt, updateFlash = false)
            }

            GamePhase.GAME_OVER -> {
                val nextDetached = current.detachedPins.mapNotNull { p ->
                    val nextAlpha = p.alpha - dt * 0.55f
                    if (nextAlpha <= 0f) null
                    else p.copy(
                        x = p.x + p.vx * dt,
                        y = p.y + p.vy * dt,
                        vy = p.vy + 7.5f * dt,
                        angleDeg = p.angleDeg + p.angularVelDeg * dt,
                        alpha = nextAlpha
                    )
                }
                val nextParticles = stepParticles(current.particles, dt)
                val nextWaves = stepShockwaves(current.shockwaves, dt)
                val nextCallouts = stepCallouts(current.callouts, dt)
                val nextFlash = (current.flashAlpha - dt * 2.6f).coerceAtLeast(0f)
                val (sx, sy) = computeShakeOffset(dt)
                _uiState.update { s ->
                    s.copy(
                        detachedPins = nextDetached,
                        particles = nextParticles,
                        shockwaves = nextWaves,
                        callouts = nextCallouts,
                        flashAlpha = nextFlash,
                        screenShakeX = sx,
                        screenShakeY = sy,
                        frameTick = s.frameTick + 1L
                    )
                }
            }
        }
    }

    private fun stepPlaying(dt: Float) {
        val state = _uiState.value
        val (signedVel, dir) = StageGenerator.computeVelocity(stageConfig, stageElapsedSec)
        val reversedNow = dir != prevWheelDirection
        prevWheelDirection = dir

        val nextWheelAngle = StageGenerator.normalizeAngle(state.wheelAngleDeg + signedVel * dt)

        // Smooth wheel spring back from recoil / pop
        val nextRecoil = lerp(state.wheelRecoilY, 0f, dt * 16f)
        val nextWheelScale = lerp(state.wheelScale, 1f, dt * 14f)
        val nextReversePulse = if (reversedNow) 1f else (state.reversePulseAlpha - dt * 2.0f).coerceAtLeast(0f)

        val updatedAttached = state.attachedPins.map { p ->
            if (p.popProgress < 1f) p.copy(popProgress = (p.popProgress + dt * 7.5f).coerceAtMost(1f))
            else p
        }.toMutableList()

        val updatedBonuses = state.bonusNodes.map {
            it.copy(pulsePhase = it.pulsePhase + dt * 4.2f)
        }.toMutableList()

        val particles = stepParticles(state.particles, dt).toMutableList()
        val waves = stepShockwaves(state.shockwaves, dt).toMutableList()
        val callouts = stepCallouts(state.callouts, dt).toMutableList()

        var score = state.score
        var combo = state.currentCombo
        var bestCombo = state.bestCombo
        var bestScore = state.bestScore
        var recoil = nextRecoil
        var wheelScale = nextWheelScale
        var flashAlpha = (state.flashAlpha - dt * 3.0f).coerceAtLeast(0f)
        var flashIsPink = state.flashIsPink
        var collided = false
        var collisionAngle: Float? = null
        val detached = state.detachedPins.toMutableList()
        val stillFlying = mutableListOf<FlyingPin>()
        var clutchBanner = state.showClutchBanner

        if (reversedNow) {
            waves.add(
                Shockwave(
                    x = 0f,
                    y = 0f,
                    radius = GameConstants.CORE_RADIUS * 1.05f,
                    maxRadius = GameConstants.ORBIT_RADIUS * 1.25f,
                    alpha = 0.72f,
                    colorIndex = 1, // hot pink reversal pulse
                    strokeWidth = 0.06f
                )
            )
            callouts.add(
                FloatingCallout(
                    id = nextEntityId++,
                    text = "FLIP",
                    x = 0f,
                    y = -GameConstants.CORE_RADIUS * 1.45f,
                    vy = -0.75f,
                    life = 0.75f,
                    maxLife = 0.75f,
                    colorIndex = 1
                )
            )
        }

        // Advance flying pins toward wheel orbit radius
        for (pin in state.flyingPins) {
            val nextDist = pin.distanceFromCenter - GameConstants.PIN_LAUNCH_SPEED * dt
            if (nextDist <= GameConstants.ORBIT_RADIUS && !collided) {
                // Convert bottom world angle (90°) into wheel local coordinate frame
                val localImpactAngle = StageGenerator.normalizeAngle(
                    GameConstants.BOTTOM_ANGLE_DEG - nextWheelAngle
                )

                val minPinDist = updatedAttached.minOfOrNull { existing ->
                    StageGenerator.angularDistance(existing.angleDeg, localImpactAngle)
                } ?: 360f

                if (minPinDist < GameConstants.COLLISION_ANGLE_DEG) {
                    // COLLISION!
                    collided = true
                    collisionAngle = localImpactAngle
                    hitstopTimerSec = 0.07f
                    shakeTimerSec = 0.34f
                    shakeMagnitude = 0.24f
                    flashAlpha = 0.55f
                    flashIsPink = true

                    sound.playCollision(state.soundEnabled)
                    hapticCollision()

                    val impactY = GameConstants.ORBIT_RADIUS
                    waves.add(
                        Shockwave(
                            x = 0f,
                            y = impactY,
                            radius = 0.12f,
                            maxRadius = 1.65f,
                            alpha = 1f,
                            colorIndex = 1,
                            strokeWidth = 0.09f
                        )
                    )
                    waves.add(
                        Shockwave(
                            x = 0f,
                            y = impactY,
                            radius = 0.06f,
                            maxRadius = 1.0f,
                            alpha = 0.9f,
                            colorIndex = 0,
                            strokeWidth = 0.06f
                        )
                    )
                    spawnBurst(particles, 0f, impactY, count = 24, speed = 4.6f, pinkHeavy = true)
                    detached.add(
                        DetachedPin(
                            x = 0f,
                            y = impactY,
                            vx = if (rng.nextBoolean()) 2.6f else -2.6f,
                            vy = 2.8f,
                            angleDeg = GameConstants.BOTTOM_ANGLE_DEG,
                            angularVelDeg = if (rng.nextBoolean()) 520f else -520f,
                            tint = pin.tint
                        )
                    )
                } else {
                    // CLEAN STICK!
                    val isClutch = minPinDist <= GameConstants.CLUTCH_ANGLE_DEG
                    combo = if (isClutch) combo + 1 else 1
                    if (combo > bestCombo) bestCombo = combo

                    val basePts = 1
                    val clutchPts = if (isClutch) combo * 2 else 0
                    score += basePts + clutchPts
                    clutchBanner = isClutch

                    val stickTint = if (isClutch) PinTint.PLAYER_PINK else pin.tint
                    updatedAttached.add(
                        AttachedPin(
                            id = pin.id,
                            angleDeg = localImpactAngle,
                            number = pin.number,
                            tint = stickTint,
                            popProgress = 0f,
                            isClutch = isClutch
                        )
                    )

                    recoil = -0.10f
                    wheelScale = 1.055f

                    val impactY = GameConstants.ORBIT_RADIUS
                    sound.playPinStick(state.soundEnabled, combo - 1, isClutch)
                    hapticStick(isClutch)

                    waves.add(
                        Shockwave(
                            x = 0f,
                            y = impactY,
                            radius = 0.14f,
                            maxRadius = if (isClutch) 0.95f else 0.56f,
                            alpha = if (isClutch) 0.95f else 0.65f,
                            colorIndex = if (isClutch) 1 else 0,
                            strokeWidth = if (isClutch) 0.06f else 0.04f
                        )
                    )
                    spawnBurst(
                        particles = particles,
                        x = 0f,
                        y = impactY,
                        count = if (isClutch) 14 else 7,
                        speed = if (isClutch) 3.4f else 2.2f,
                        pinkHeavy = isClutch
                    )

                    if (isClutch) {
                        flashAlpha = 0.18f
                        flashIsPink = true
                        callouts.add(
                            FloatingCallout(
                                id = nextEntityId++,
                                text = if (combo >= 2) "CLUTCH x$combo" else "CLUTCH!",
                                x = 0f,
                                y = impactY - 0.35f,
                                vy = -1.25f,
                                life = 0.72f,
                                maxLife = 0.72f,
                                colorIndex = 1
                            )
                        )
                    }

                    // Check pink star bonus nodes!
                    for (idx in updatedBonuses.indices) {
                        val node = updatedBonuses[idx]
                        if (!node.collected &&
                            StageGenerator.angularDistance(node.angleDeg, localImpactAngle) <= GameConstants.BONUS_HIT_ANGLE_DEG
                        ) {
                            updatedBonuses[idx] = node.copy(collected = true)
                            score += 5
                            sound.playBonusCollect(state.soundEnabled)
                            spawnBurst(particles, 0f, impactY, count = 18, speed = 4.2f, pinkHeavy = true)
                            callouts.add(
                                FloatingCallout(
                                    id = nextEntityId++,
                                    text = "+5",
                                    x = 0.42f,
                                    y = impactY - 0.55f,
                                    vy = -1.5f,
                                    life = 0.85f,
                                    maxLife = 0.85f,
                                    colorIndex = 1
                                )
                            )
                        }
                    }

                    if (score > bestScore) {
                        bestScore = score
                    }
                }
            } else if (!collided) {
                stillFlying.add(pin.copy(distanceFromCenter = nextDist))
            }
        }

        val (sx, sy) = computeShakeOffset(dt)

        if (collided) {
            val newBest = score > prefs.bestScore
            val finalBestScore = max(prefs.bestScore, score)
            val finalBestStage = max(prefs.highestStage, state.stage)
            val finalBestCombo = max(prefs.bestCombo, bestCombo)
            prefs.bestScore = finalBestScore
            prefs.highestStage = finalBestStage
            prefs.bestCombo = finalBestCombo

            _uiState.update { s ->
                s.copy(
                    phase = GamePhase.GAME_OVER,
                    score = score,
                    bestScore = finalBestScore,
                    highestStage = finalBestStage,
                    bestCombo = finalBestCombo,
                    lastRunNewBest = newBest,
                    wheelAngleDeg = nextWheelAngle,
                    wheelDirection = dir,
                    attachedPins = updatedAttached,
                    bonusNodes = updatedBonuses,
                    flyingPins = emptyList(),
                    detachedPins = detached,
                    particles = particles,
                    shockwaves = waves,
                    callouts = callouts,
                    screenShakeX = sx,
                    screenShakeY = sy,
                    flashAlpha = flashAlpha,
                    flashIsPink = flashIsPink,
                    collisionHighlightAngleDeg = collisionAngle,
                    frameTick = s.frameTick + 1L
                )
            }
            return
        }

        // Check Stage Clear
        val allCleared = state.pinsRemaining == 0 && stillFlying.isEmpty() && state.totalPinsToFire > 0
        if (allCleared) {
            val stageBonus = state.stage * 2
            score += stageBonus
            val newBest = score > prefs.bestScore
            val finalBestScore = max(prefs.bestScore, score)
            val nextHighest = max(prefs.highestStage, state.stage + 1)
            val finalBestCombo = max(prefs.bestCombo, bestCombo)
            prefs.bestScore = finalBestScore
            prefs.highestStage = nextHighest
            prefs.bestCombo = finalBestCombo

            sound.playStageClear(state.soundEnabled)
            hapticStageClear()

            spawnBurst(particles, 0f, 0f, count = 34, speed = 5.2f, pinkHeavy = false)
            waves.add(
                Shockwave(
                    x = 0f,
                    y = 0f,
                    radius = GameConstants.CORE_RADIUS,
                    maxRadius = GameConstants.ORBIT_RADIUS * 1.9f,
                    alpha = 0.95f,
                    colorIndex = 0,
                    strokeWidth = 0.085f
                )
            )
            waves.add(
                Shockwave(
                    x = 0f,
                    y = 0f,
                    radius = GameConstants.CORE_RADIUS * 0.7f,
                    maxRadius = GameConstants.ORBIT_RADIUS * 1.55f,
                    alpha = 0.85f,
                    colorIndex = 1,
                    strokeWidth = 0.06f
                )
            )
            callouts.add(
                FloatingCallout(
                    id = nextEntityId++,
                    text = "+$stageBonus",
                    x = 0f,
                    y = -GameConstants.CORE_RADIUS * 1.4f,
                    vy = -1.2f,
                    life = 1.0f,
                    maxLife = 1.0f,
                    colorIndex = 0
                )
            )

            _uiState.update { s ->
                s.copy(
                    phase = GamePhase.STAGE_CLEAR,
                    score = score,
                    bestScore = finalBestScore,
                    highestStage = nextHighest,
                    bestCombo = finalBestCombo,
                    lastRunNewBest = newBest || s.lastRunNewBest,
                    wheelAngleDeg = nextWheelAngle,
                    wheelDirection = dir,
                    wheelRecoilY = recoil,
                    wheelScale = 1.1f,
                    attachedPins = updatedAttached,
                    bonusNodes = updatedBonuses,
                    flyingPins = emptyList(),
                    particles = particles,
                    shockwaves = waves,
                    callouts = callouts,
                    flashAlpha = 0.34f,
                    flashIsPink = false,
                    stageClearBlastProgress = 0f,
                    frameTick = s.frameTick + 1L
                )
            }
            return
        }

        _uiState.update { s ->
            s.copy(
                score = score,
                bestScore = bestScore,
                currentCombo = combo,
                bestCombo = bestCombo,
                wheelAngleDeg = nextWheelAngle,
                wheelDirection = dir,
                wheelRecoilY = recoil,
                wheelScale = wheelScale,
                attachedPins = updatedAttached,
                bonusNodes = updatedBonuses,
                flyingPins = stillFlying,
                particles = particles,
                shockwaves = waves,
                callouts = callouts,
                screenShakeX = sx,
                screenShakeY = sy,
                flashAlpha = flashAlpha,
                flashIsPink = flashIsPink,
                reversePulseAlpha = nextReversePulse,
                showClutchBanner = clutchBanner,
                frameTick = s.frameTick + 1L
            )
        }
    }

    private fun loadStage(stageNumber: Int, targetPhase: GamePhase, resetScore: Boolean) {
        val config = StageGenerator.generate(stageNumber)
        stageConfig = config
        stageElapsedSec = 0f
        hitstopTimerSec = 0f
        shakeTimerSec = 0f
        pinLaunchCooldownSec = 0f
        prevWheelDirection = config.direction

        val currentScore = if (resetScore) 0 else _uiState.value.score
        stageStartScore = currentScore

        val starterPins = config.starterAnglesDeg.map { angle ->
            AttachedPin(
                id = nextEntityId++,
                angleDeg = angle,
                number = null,
                tint = PinTint.STARTER_BLACK,
                popProgress = 1f
            )
        }

        val bonusNodes = config.bonusNodeAnglesDeg.mapIndexed { idx, angle ->
            BonusNode(
                id = nextEntityId++,
                angleDeg = angle,
                collected = false,
                pulsePhase = idx * 1.1f
            )
        }

        val skin = _uiState.value.selectedSkin
        val homePreviewPins = if (targetPhase == GamePhase.HOME) {
            listOf(
                AttachedPin(nextEntityId++, 0f, null, PinTint.STARTER_BLACK),
                AttachedPin(nextEntityId++, 72f, null, PinTint.PLAYER_ORANGE),
                AttachedPin(nextEntityId++, 144f, null, PinTint.STARTER_BLACK),
                AttachedPin(nextEntityId++, 216f, null, PinTint.PLAYER_PINK),
                AttachedPin(nextEntityId++, 288f, null, PinTint.PLAYER_ORANGE),
            )
        } else {
            starterPins
        }

        _uiState.update { s ->
            s.copy(
                phase = targetPhase,
                stage = config.stageNumber,
                score = currentScore,
                currentCombo = if (resetScore) 0 else s.currentCombo,
                lastRunNewBest = if (resetScore) false else s.lastRunNewBest,
                pattern = config.pattern,
                wheelAngleDeg = 0f,
                wheelDirection = config.direction,
                wheelRecoilY = 0f,
                wheelScale = 1f,
                pinsRemaining = config.pinsToFire,
                totalPinsToFire = config.pinsToFire,
                nextPinNumber = config.pinsToFire,
                attachedPins = homePreviewPins,
                bonusNodes = if (targetPhase == GamePhase.HOME) {
                    listOf(
                        BonusNode(nextEntityId++, 36f, false, 0f),
                        BonusNode(nextEntityId++, 180f, false, 1.5f),
                    )
                } else bonusNodes,
                flyingPins = emptyList(),
                detachedPins = emptyList(),
                particles = emptyList(),
                shockwaves = emptyList(),
                callouts = emptyList(),
                screenShakeX = 0f,
                screenShakeY = 0f,
                flashAlpha = 0f,
                reversePulseAlpha = 0f,
                stageClearBlastProgress = 0f,
                collisionHighlightAngleDeg = null,
                showClutchBanner = false,
                selectedSkin = skin,
            )
        }
    }

    private fun resolvePlayerPinTint(skin: PinSkin, pinNumber: Int): PinTint =
        when (skin) {
            PinSkin.CLASSIC -> if (pinNumber % 2 == 0) PinTint.PLAYER_ORANGE else PinTint.PLAYER_BLACK
            PinSkin.BLAZE -> PinTint.PLAYER_ORANGE
            PinSkin.PULSE -> if (pinNumber % 2 == 0) PinTint.PLAYER_PINK else PinTint.PLAYER_ORANGE
        }

    private fun spawnBurst(
        particles: MutableList<Particle>,
        x: Float,
        y: Float,
        count: Int,
        speed: Float,
        pinkHeavy: Boolean,
    ) {
        repeat(count) {
            val angle = rng.nextFloat() * 2f * Math.PI.toFloat()
            val mag = speed * (0.45f + rng.nextFloat() * 0.75f)
            val colorIndex = if (pinkHeavy) {
                when (rng.nextInt(5)) {
                    0, 1, 2 -> 1 // pink
                    3 -> 0 // orange
                    else -> 2 // black
                }
            } else {
                rng.nextInt(3)
            }
            val maxLife = 0.36f + rng.nextFloat() * 0.34f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle) * mag,
                    vy = sin(angle) * mag,
                    radius = 0.045f + rng.nextFloat() * 0.055f,
                    life = maxLife,
                    maxLife = maxLife,
                    colorIndex = colorIndex,
                    isDiamond = rng.nextBoolean()
                )
            )
        }
    }

    private fun stepParticles(list: List<Particle>, dt: Float): List<Particle> =
        list.mapNotNull { p ->
            val nextLife = p.life - dt
            if (nextLife <= 0f) null
            else p.copy(
                x = p.x + p.vx * dt,
                y = p.y + p.vy * dt,
                vx = p.vx * (1f - dt * 2.8f),
                vy = p.vy * (1f - dt * 2.8f) + 2.4f * dt,
                life = nextLife
            )
        }

    private fun stepShockwaves(list: List<Shockwave>, dt: Float): List<Shockwave> =
        list.mapNotNull { w ->
            val nextAlpha = w.alpha - dt * 2.3f
            if (nextAlpha <= 0f) null
            else w.copy(
                radius = lerp(w.radius, w.maxRadius, dt * 8.5f),
                alpha = nextAlpha
            )
        }

    private fun stepCallouts(list: List<FloatingCallout>, dt: Float): List<FloatingCallout> =
        list.mapNotNull { c ->
            val nextLife = c.life - dt
            if (nextLife <= 0f) null
            else c.copy(
                y = c.y + c.vy * dt,
                life = nextLife
            )
        }

    private fun updateShakeAndFlash(dt: Float, updateFlash: Boolean = true) {
        val (sx, sy) = computeShakeOffset(dt)
        _uiState.update { s ->
            s.copy(
                screenShakeX = sx,
                screenShakeY = sy,
                flashAlpha = if (updateFlash) (s.flashAlpha - dt * 2.8f).coerceAtLeast(0f) else s.flashAlpha,
                frameTick = s.frameTick + 1L
            )
        }
    }

    private fun computeShakeOffset(dt: Float): Pair<Float, Float> {
        if (shakeTimerSec <= 0f) return 0f to 0f
        shakeTimerSec = (shakeTimerSec - dt).coerceAtLeast(0f)
        val fade = (shakeTimerSec / 0.34f).coerceIn(0f, 1f)
        val amp = shakeMagnitude * fade
        return ((rng.nextFloat() * 2f - 1f) * amp) to ((rng.nextFloat() * 2f - 1f) * amp)
    }

    private fun hapticTick(light: Boolean) {
        if (!_uiState.value.hapticsEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createOneShot(
                        if (light) 12L else 28L,
                        if (light) 80 else 150
                    )
                )
            }
        } catch (_: Throwable) {
        }
    }

    private fun hapticStick(isClutch: Boolean) {
        if (!_uiState.value.hapticsEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createOneShot(
                        if (isClutch) 30L else 18L,
                        if (isClutch) 210 else 120
                    )
                )
            }
        } catch (_: Throwable) {
        }
    }

    private fun hapticCollision() {
        if (!_uiState.value.hapticsEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0L, 60L, 35L, 90L), -1)
                )
            }
        } catch (_: Throwable) {
        }
    }

    private fun hapticStageClear() {
        if (!_uiState.value.hapticsEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0L, 25L, 30L, 45L), -1)
                )
            }
        } catch (_: Throwable) {
        }
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

    override fun onCleared() {
        sound.release()
        super.onCleared()
    }
}
