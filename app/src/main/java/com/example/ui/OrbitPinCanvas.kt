package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.game.GameConstants
import com.example.game.GamePhase
import com.example.game.GameUiState
import com.example.game.PinSkin
import com.example.game.PinTint
import com.example.ui.theme.LocalOrbitPalette
import com.example.ui.theme.OrbitPalette
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

private val LightShowColors = listOf(
    Color(0xFFFF6B1A), // Electric Orange
    Color(0xFFFF2E88), // Hot Pink
    Color(0xFF00D4FF), // Electric Cyan-Blue
    Color(0xFFFFD600), // Solar Yellow
    Color(0xFFFF2942), // Vivid Red
    Color(0xFFA838FF), // Neon Violet
    Color(0xFF00F5A0), // Mint Neon
)

@Composable
fun OrbitPinCanvas(
    state: GameUiState,
    modifier: Modifier = Modifier,
    wheelCenterYFraction: Float = 0.36f,
) {
    val textMeasurer = rememberTextMeasurer()
    val palette = LocalOrbitPalette.current

    // Smooth continuous clock looping across 7 vibrant colors (1 color per second!)
    val infiniteTransition = rememberInfiniteTransition(label = "light_show_clock")
    val lightTimeSec by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = LightShowColors.size.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = LightShowColors.size * 1000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "light_show_seconds"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Full-bleed theme background fill
        drawRect(color = palette.background)

        // Responsive world unit so the wheel + queue never clip on any aspect ratio
        val unit = min(w * 0.148f, h * 0.092f)
        val shakeX = state.screenShakeX * unit
        val shakeY = state.screenShakeY * unit
        val center = Offset(
            x = w * 0.5f + shakeX,
            y = h * wheelCenterYFraction + (state.wheelRecoilY * unit) + shakeY
        )

        val coreRadius = GameConstants.CORE_RADIUS * unit * state.wheelScale
        val pinLen = GameConstants.PIN_LENGTH * unit
        val orbitRadius = GameConstants.ORBIT_RADIUS * unit
        val headRadius = GameConstants.PIN_HEAD_RADIUS * unit

        // Shared 1-second neon color synced between the circle rim and player-shot pins
        val lightCount = LightShowColors.size
        val lightIdx = floor(lightTimeSec).toInt().mod(lightCount)
        val lightNextIdx = (lightIdx + 1).mod(lightCount)
        val lightFrac = lightTimeSec - floor(lightTimeSec)
        val lightBlend = ((lightFrac - 0.75f) / 0.25f).coerceIn(0f, 1f)
        val activeLightColor = lerp(LightShowColors[lightIdx], LightShowColors[lightNextIdx], lightBlend)

        // 1. Ambient orbit guides & halo
        drawBackgroundGuides(
            palette = palette,
            center = center,
            orbitRadius = orbitRadius,
            coreRadius = coreRadius,
            wheelAngleDeg = state.wheelAngleDeg,
            reversePulseAlpha = state.reversePulseAlpha,
            stageClearBlast = state.stageClearBlastProgress,
        )

        // 2. Dotted firing guide lane below the wheel during active play
        if (state.phase == GamePhase.PLAYING || state.phase == GamePhase.GAME_OVER) {
            val guideStart = Offset(center.x, center.y + orbitRadius + headRadius * 1.4f)
            val guideEnd = Offset(center.x, center.y + GameConstants.LAUNCH_DISTANCE * unit - headRadius)
            if (guideEnd.y > guideStart.y) {
                drawLine(
                    color = palette.guideLine,
                    start = guideStart,
                    end = guideEnd,
                    strokeWidth = (unit * 0.032f).coerceAtLeast(1.5f),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(unit * 0.10f, unit * 0.12f))
                )
            }
        }

        // 3. Shockwave rings
        state.shockwaves.forEach { wave ->
            val waveColor = indexToAccent(palette, wave.colorIndex)
            drawCircle(
                color = waveColor.copy(alpha = wave.alpha.coerceIn(0f, 1f)),
                radius = wave.radius * unit,
                center = Offset(center.x + wave.x * unit, center.y + wave.y * unit),
                style = Stroke(width = (wave.strokeWidth * unit).coerceAtLeast(2f))
            )
        }

        // 4. Bonus diamond nodes orbiting on the rim
        val blastExpand = if (state.phase == GamePhase.STAGE_CLEAR) {
            state.stageClearBlastProgress * unit * 3.8f
        } else 0f

        state.bonusNodes.forEach { node ->
            if (!node.collected) {
                val worldDeg = state.wheelAngleDeg + node.angleDeg
                val rad = worldDeg * (PI / 180.0)
                val pulse = 1f + 0.16f * sin(node.pulsePhase)
                val r = orbitRadius + blastExpand
                val pos = Offset(
                    x = center.x + (cos(rad) * r).toFloat(),
                    y = center.y + (sin(rad) * r).toFloat()
                )
                drawDiamondNode(
                    center = pos,
                    radius = headRadius * 0.92f * pulse,
                    fill = palette.secondary,
                    halo = palette.secondary.copy(alpha = 0.28f),
                    coreDot = palette.onSecondary
                )
            }
        }

        // 5. Attached pins radiating from the central wheel
        state.attachedPins.forEach { pin ->
            val worldDeg = state.wheelAngleDeg + pin.angleDeg
            val rad = worldDeg * (PI / 180.0)
            val cosA = cos(rad).toFloat()
            val sinA = sin(rad).toFloat()

            val stemStartDist = coreRadius * 0.90f + blastExpand
            val stemEndDist = orbitRadius + blastExpand
            val startPt = Offset(center.x + cosA * stemStartDist, center.y + sinA * stemStartDist)
            val headCenter = Offset(center.x + cosA * stemEndDist, center.y + sinA * stemEndDist)

            val popScale = if (pin.popProgress < 1f) {
                val t = pin.popProgress
                1f + 0.36f * sin(t * PI.toFloat())
            } else 1f

            // Player-shot pins (pin.number != null) dance in sync with the 1-second color cycle;
            // pre-planted starter obstacles keep palette.starterPin for instant readability.
            val isPlayerPin = pin.number != null && pin.tint != PinTint.STARTER_BLACK
            val pinColor = if (isPlayerPin) activeLightColor else tintToColor(palette, pin.tint)
            val pinTextColor = if (isPlayerPin) contrastTextFor(pinColor) else tintToTextColor(palette, pin.tint)
            val stemStroke = (unit * 0.052f).coerceAtLeast(2.5f)
            val fadeAlpha = if (state.phase == GamePhase.STAGE_CLEAR) {
                (1f - state.stageClearBlastProgress * 0.85f).coerceIn(0f, 1f)
            } else 1f

            // Subtle grounded drop shadow
            drawLine(
                color = Color.Black.copy(alpha = 0.12f * fadeAlpha),
                start = startPt + Offset(0f, unit * 0.04f),
                end = headCenter + Offset(0f, unit * 0.04f),
                strokeWidth = stemStroke,
                cap = StrokeCap.Round
            )

            // Stem
            drawLine(
                color = pinColor.copy(alpha = fadeAlpha),
                start = startPt,
                end = headCenter,
                strokeWidth = stemStroke,
                cap = StrokeCap.Round
            )

            // Head shadow
            drawCircle(
                color = Color.Black.copy(alpha = 0.14f * fadeAlpha),
                radius = headRadius * popScale,
                center = headCenter + Offset(0f, unit * 0.045f)
            )

            // Clutch outer glow ring
            if (pin.isClutch && state.phase != GamePhase.STAGE_CLEAR) {
                drawCircle(
                    color = palette.secondary.copy(alpha = 0.34f),
                    radius = headRadius * popScale * 1.38f,
                    center = headCenter
                )
            }

            // Pin head body
            drawCircle(
                color = pinColor.copy(alpha = fadeAlpha),
                radius = headRadius * popScale,
                center = headCenter
            )

            // Crisp specular mini highlight dot
            drawCircle(
                color = PureWhite.copy(alpha = 0.32f * fadeAlpha),
                radius = headRadius * popScale * 0.25f,
                center = headCenter + Offset(-headRadius * 0.28f, -headRadius * 0.28f)
            )

            if (pin.number != null && fadeAlpha > 0.25f) {
                drawPinNumber(
                    textMeasurer = textMeasurer,
                    number = pin.number,
                    center = headCenter,
                    radius = headRadius * popScale,
                    color = pinTextColor,
                    alpha = fadeAlpha
                )
            }
        }

        // 6. Flying pins shooting upward (synced to the 1-second color cycle!)
        state.flyingPins.forEach { pin ->
            val y = center.y + pin.distanceFromCenter * unit
            val x = center.x
            val pinColor = activeLightColor
            val pinTextColor = contrastTextFor(pinColor)

            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(pinColor.copy(alpha = 0.85f), pinColor.copy(alpha = 0f)),
                    startY = y,
                    endY = y + unit * 0.95f
                ),
                start = Offset(x, y),
                end = Offset(x, y + unit * 0.95f),
                strokeWidth = headRadius * 0.72f,
                cap = StrokeCap.Round
            )

            drawLine(
                color = pinColor,
                start = Offset(x, y - pinLen * 0.55f),
                end = Offset(x, y),
                strokeWidth = (unit * 0.052f).coerceAtLeast(2.5f),
                cap = StrokeCap.Round
            )
            drawCircle(color = pinColor, radius = headRadius, center = Offset(x, y))
            drawPinNumber(textMeasurer, pin.number, Offset(x, y), headRadius, pinTextColor, 1f)
        }

        // 7. Detached spinning bounce-off pin on collision
        state.detachedPins.forEach { pin ->
            val px = center.x + pin.x * unit
            val py = center.y + pin.y * unit
            val color = tintToColor(palette, pin.tint).copy(alpha = pin.alpha.coerceIn(0f, 1f))
            rotate(degrees = pin.angleDeg, pivot = Offset(px, py)) {
                drawLine(
                    color = color,
                    start = Offset(px - pinLen * 0.55f, py),
                    end = Offset(px, py),
                    strokeWidth = (unit * 0.052f).coerceAtLeast(2.5f),
                    cap = StrokeCap.Round
                )
                drawCircle(color = color, radius = headRadius, center = Offset(px, py))
            }
        }

        // 8. Central wheel core + progress ring + bold stage number
        drawCentralWheel(
            palette = palette,
            textMeasurer = textMeasurer,
            center = center,
            coreRadius = coreRadius,
            state = state,
            unit = unit
        )

        // 8.5 Sleek neon light-show ring strictly hugging the big circle outline (changes color every 1 second!)
        drawLightShowRing(
            center = center,
            coreRadius = coreRadius,
            unit = unit,
            timeSec = lightTimeSec,
        )

        // 9. Incoming pin queue below the firing line (during active play)
        if (state.phase == GamePhase.PLAYING) {
            val queueCount = min(5, state.pinsRemaining)
            val startY = center.y + GameConstants.LAUNCH_DISTANCE * unit
            val spacing = headRadius * 2.55f

            for (i in 0 until queueCount) {
                val pinNumber = state.nextPinNumber - i
                val qScale = (1f - i * 0.08f).coerceAtLeast(0.68f)
                val qAlpha = (1f - i * 0.16f).coerceAtLeast(0.32f)
                val y = startY + i * spacing
                if (y > h - headRadius * 1.4f) break

                val color = activeLightColor
                val numColor = contrastTextFor(color)

                if (i == 0) {
                    drawCircle(
                        color = activeLightColor.copy(alpha = 0.24f),
                        radius = headRadius * 1.52f,
                        center = Offset(center.x, y)
                    )
                    drawCircle(
                        color = activeLightColor.copy(alpha = 0.62f),
                        radius = headRadius * 1.52f,
                        center = Offset(center.x, y),
                        style = Stroke(width = (unit * 0.03f).coerceAtLeast(1.5f))
                    )
                }

                drawCircle(
                    color = color.copy(alpha = qAlpha),
                    radius = headRadius * qScale,
                    center = Offset(center.x, y)
                )

                if (pinNumber > 0) {
                    drawPinNumber(
                        textMeasurer = textMeasurer,
                        number = pinNumber,
                        center = Offset(center.x, y),
                        radius = headRadius * qScale,
                        color = numColor,
                        alpha = qAlpha
                    )
                }
            }
        }

        // 10. Particles
        state.particles.forEach { p ->
            val t = (p.life / p.maxLife).coerceIn(0f, 1f)
            val color = indexToAccent(palette, p.colorIndex).copy(alpha = t)
            val pos = Offset(center.x + p.x * unit, center.y + p.y * unit)
            val rad = (p.radius * unit * (0.4f + 0.6f * t)).coerceAtLeast(2f)
            if (p.isDiamond) {
                val path = Path().apply {
                    moveTo(pos.x, pos.y - rad * 1.3f)
                    lineTo(pos.x + rad, pos.y)
                    lineTo(pos.x, pos.y + rad * 1.3f)
                    lineTo(pos.x - rad, pos.y)
                    close()
                }
                drawPath(path = path, color = color)
            } else {
                drawCircle(color = color, radius = rad, center = pos)
            }
        }

        // 11. Floating callout popups (CLUTCH!, +5, FLIP)
        state.callouts.forEach { c ->
            val alpha = (c.life / c.maxLife).coerceIn(0f, 1f)
            val color = indexToAccent(palette, c.colorIndex).copy(alpha = alpha)
            val calloutSize = (unit * 0.32f).toSp()
            val layout = textMeasurer.measure(
                text = c.text,
                style = TextStyle(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = calloutSize,
                    letterSpacing = 0.8.sp,
                    color = color
                )
            )
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(
                    x = center.x + c.x * unit - layout.size.width / 2f,
                    y = center.y + c.y * unit - layout.size.height / 2f
                )
            )
        }

        // 12. Collision / Clutch screen flash overlay
        if (state.flashAlpha > 0.01f) {
            drawRect(
                color = (if (state.flashIsPink) palette.secondary else palette.primary)
                    .copy(alpha = state.flashAlpha.coerceIn(0f, 0.45f))
            )
        }
    }
}

private fun DrawScope.drawLightShowRing(
    center: Offset,
    coreRadius: Float,
    unit: Float,
    timeSec: Float,
) {
    val count = LightShowColors.size
    val idx = floor(timeSec).toInt().mod(count)
    val nextIdx = (idx + 1).mod(count)
    val frac = timeSec - floor(timeSec) // 0.0 -> 1.0 every exact second!

    // Smooth quick color morph at the end of each second
    val blend = ((frac - 0.75f) / 0.25f).coerceIn(0f, 1f)
    val activeColor = lerp(LightShowColors[idx], LightShowColors[nextIdx], blend)
    val accentColor = LightShowColors[(idx + 2).mod(count)]

    // Subtle crisp pulse right as each second turns
    val beat = (1f - frac).pow(2.4f)
    val rimRadius = coreRadius * 1.015f
    val spinDeg = timeSec * 190f

    // Tight soft neon edge glow directly on the circle outline
    drawCircle(
        color = activeColor.copy(alpha = 0.26f + 0.16f * beat),
        radius = rimRadius,
        center = center,
        style = Stroke(width = (unit * (0.14f + 0.04f * beat)).coerceAtLeast(6f))
    )

    // Solid color base line hugging the big circle edge
    drawCircle(
        color = activeColor.copy(alpha = 0.85f),
        radius = rimRadius,
        center = center,
        style = Stroke(width = (unit * 0.055f).coerceAtLeast(2.8f))
    )

    // Crisp rotating chasing light highlight strictly along the circle border line
    rotate(degrees = spinDeg, pivot = center) {
        drawCircle(
            brush = Brush.sweepGradient(
                0.0f to Color.Transparent,
                0.22f to activeColor,
                0.48f to PureWhite,
                0.70f to accentColor,
                1.0f to Color.Transparent,
                center = center
            ),
            radius = rimRadius,
            center = center,
            style = Stroke(
                width = (unit * (0.068f + 0.02f * beat)).coerceAtLeast(3.2f),
                cap = StrokeCap.Round
            )
        )
    }
}

private fun DrawScope.drawBackgroundGuides(
    palette: OrbitPalette,
    center: Offset,
    orbitRadius: Float,
    coreRadius: Float,
    wheelAngleDeg: Float,
    reversePulseAlpha: Float,
    stageClearBlast: Float,
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                if (reversePulseAlpha > 0.05f) {
                    palette.secondary.copy(alpha = 0.25f * reversePulseAlpha)
                } else {
                    palette.haloColor
                },
                palette.background.copy(alpha = 0f)
            ),
            center = center,
            radius = orbitRadius * 1.48f
        ),
        radius = orbitRadius * 1.48f,
        center = center
    )

    drawCircle(
        color = palette.guideLine.copy(alpha = (1f - stageClearBlast * 0.6f).coerceIn(0f, 1f)),
        radius = orbitRadius,
        center = center,
        style = Stroke(width = 2.4f)
    )

    rotate(degrees = -wheelAngleDeg * 0.35f, pivot = center) {
        drawCircle(
            color = palette.guideLine,
            radius = orbitRadius * 1.18f,
            center = center,
            style = Stroke(
                width = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 20f))
            )
        )
    }

    val tickCount = 12
    for (i in 0 until tickCount) {
        val deg = wheelAngleDeg + i * (360f / tickCount)
        val rad = deg * (PI / 180.0)
        val inner = coreRadius * 1.09f
        val outer = coreRadius * 1.17f
        drawLine(
            color = if (i % 3 == 0) palette.primary.copy(alpha = 0.62f) else palette.guideLine,
            start = Offset(center.x + (cos(rad) * inner).toFloat(), center.y + (sin(rad) * inner).toFloat()),
            end = Offset(center.x + (cos(rad) * outer).toFloat(), center.y + (sin(rad) * outer).toFloat()),
            strokeWidth = if (i % 3 == 0) 3.4f else 1.8f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawCentralWheel(
    palette: OrbitPalette,
    textMeasurer: TextMeasurer,
    center: Offset,
    coreRadius: Float,
    state: GameUiState,
    unit: Float,
) {
    drawCircle(
        color = Color.Black.copy(alpha = 0.22f),
        radius = coreRadius * 1.01f,
        center = center + Offset(0f, unit * 0.12f)
    )

    drawCircle(
        color = palette.wheelCore,
        radius = coreRadius,
        center = center
    )

    rotate(degrees = state.wheelAngleDeg, pivot = center) {
        drawArc(
            color = palette.wheelText.copy(alpha = 0.14f),
            startAngle = -35f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(center.x - coreRadius * 0.78f, center.y - coreRadius * 0.78f),
            size = Size(coreRadius * 1.56f, coreRadius * 1.56f),
            style = Stroke(width = (unit * 0.045f).coerceAtLeast(2f), cap = StrokeCap.Round)
        )
        drawArc(
            color = palette.secondary.copy(alpha = 0.35f),
            startAngle = 145f,
            sweepAngle = 45f,
            useCenter = false,
            topLeft = Offset(center.x - coreRadius * 0.78f, center.y - coreRadius * 0.78f),
            size = Size(coreRadius * 1.56f, coreRadius * 1.56f),
            style = Stroke(width = (unit * 0.045f).coerceAtLeast(2f), cap = StrokeCap.Round)
        )
    }

    val total = state.totalPinsToFire.coerceAtLeast(1)
    val planted = (total - state.pinsRemaining - state.flyingPins.size).coerceIn(0, total)
    val progressSweep = if (state.phase == GamePhase.HOME) 110f else (planted.toFloat() / total.toFloat()) * 360f

    val ringStroke = (unit * 0.085f).coerceAtLeast(4f)
    val arcInset = coreRadius * 0.91f
    val arcTopLeft = Offset(center.x - arcInset, center.y - arcInset)
    val arcSize = Size(arcInset * 2f, arcInset * 2f)

    if (progressSweep > 0.5f) {
        val ringColor = when {
            state.phase == GamePhase.GAME_OVER -> palette.secondary
            state.phase == GamePhase.STAGE_CLEAR -> palette.primary
            state.pinsRemaining <= 2 && state.phase == GamePhase.PLAYING -> palette.secondary
            else -> palette.primary
        }
        drawArc(
            color = ringColor,
            startAngle = -90f,
            sweepAngle = progressSweep,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = ringStroke, cap = StrokeCap.Round)
        )
    }

    val centerText = when (state.phase) {
        GamePhase.HOME -> "aa"
        GamePhase.STAGE_CLEAR -> "★"
        GamePhase.GAME_OVER -> "!"
        GamePhase.PLAYING -> state.stage.toString()
    }
    val textColor = when (state.phase) {
        GamePhase.STAGE_CLEAR -> palette.primary
        GamePhase.GAME_OVER -> palette.secondary
        else -> palette.wheelText
    }
    val fontSizeSp = (coreRadius * 0.72f).toSp()
    val measured = textMeasurer.measure(
        text = centerText,
        style = TextStyle(
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = fontSizeSp,
            color = textColor
        )
    )
    drawText(
        textLayoutResult = measured,
        topLeft = Offset(
            x = center.x - measured.size.width / 2f,
            y = center.y - measured.size.height / 2f
        )
    )
}

private fun DrawScope.drawDiamondNode(
    center: Offset,
    radius: Float,
    fill: Color,
    halo: Color,
    coreDot: Color,
) {
    drawCircle(color = halo, radius = radius * 1.45f, center = center)
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }
    drawPath(path = path, color = fill)
    drawCircle(color = coreDot, radius = radius * 0.25f, center = center)
}

private fun DrawScope.drawPinNumber(
    textMeasurer: TextMeasurer,
    number: Int,
    center: Offset,
    radius: Float,
    color: Color,
    alpha: Float,
) {
    val sp = (radius * 1.05f).toSp()
    val layout = textMeasurer.measure(
        text = number.toString(),
        style = TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = sp,
            color = color.copy(alpha = alpha)
        )
    )
    drawText(
        textLayoutResult = layout,
        topLeft = Offset(
            x = center.x - layout.size.width / 2f,
            y = center.y - layout.size.height / 2f
        )
    )
}

private fun tintToColor(palette: OrbitPalette, tint: PinTint): Color = when (tint) {
    PinTint.STARTER_BLACK -> palette.starterPin
    PinTint.PLAYER_BLACK -> palette.starterPin
    PinTint.PLAYER_ORANGE -> palette.primary
    PinTint.PLAYER_PINK -> palette.secondary
}

private fun tintToTextColor(palette: OrbitPalette, tint: PinTint): Color = when (tint) {
    PinTint.STARTER_BLACK -> palette.wheelText
    PinTint.PLAYER_BLACK -> palette.wheelText
    PinTint.PLAYER_ORANGE -> palette.onPrimary
    PinTint.PLAYER_PINK -> palette.onSecondary
}

private fun contrastTextFor(bg: Color): Color =
    if (bg.luminance() > 0.55f) Color(0xFF0E0E10) else PureWhite

private fun indexToAccent(palette: OrbitPalette, colorIndex: Int): Color = when (colorIndex) {
    0 -> palette.primary
    1 -> palette.secondary
    else -> palette.wheelCore
}
