package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.domain.engine.ActiveChaserState
import com.example.domain.engine.CourtDimensions
import com.example.domain.engine.DefenderState
import com.example.domain.engine.KhoKhoMatchState
import com.example.domain.engine.SeatedChaserState
import com.example.domain.engine.VisualEventType
import com.example.domain.model.CameraMode
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ClayDark
import com.example.ui.theme.ClayTerracotta
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FoulCrimson
import com.example.ui.theme.SaffronBright
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.StadiumIndigo
import com.example.ui.theme.TurfDeep
import com.example.ui.theme.TurfEmerald
import com.example.ui.theme.VictoryGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StadiumCanvas(
    state: KhoKhoMatchState,
    cameraMode: CameraMode,
    highQualityGraphics: Boolean,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    val chasingTeam = if (state.isHomeChasing) state.homeTeam else state.awayTeam
    val defendingTeam = if (state.isHomeChasing) state.awayTeam else state.homeTeam
    val chasingPrimary = Color(chasingTeam.primaryColorHex)
    val chasingSecondary = Color(chasingTeam.secondaryColorHex)
    val defendingPrimary = Color(defendingTeam.primaryColorHex)
    val defendingSecondary = Color(defendingTeam.secondaryColorHex)

    Canvas(modifier = modifier.fillMaxSize()) {
        val canvasW = size.width
        val canvasH = size.height

        // Stadium twilight backdrop
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF070B18), StadiumIndigo, Color(0xFF0F172A))
            )
        )

        // Compute camera zoom and focus in court meters
        val zoom = when (cameraMode) {
            CameraMode.BROADCAST -> 1.0f
            CameraMode.ACTION -> 1.24f
            CameraMode.FOLLOW -> 1.48f
        }

        val controlledX: Float
        val controlledY: Float
        if (state.playerControlsChaser) {
            controlledX = state.activeChaser.x
            controlledY = state.activeChaser.y
        } else {
            val def = state.activeDefenders.getOrNull(state.controlledDefenderIndex)
                ?: state.activeDefenders.firstOrNull()
            controlledX = def?.x ?: (CourtDimensions.LENGTH / 2f)
            controlledY = def?.y ?: (CourtDimensions.WIDTH / 2f)
        }

        val baseScale = minOf(
            (canvasW * 0.88f) / CourtDimensions.LENGTH,
            (canvasH * 0.72f) / CourtDimensions.WIDTH
        )
        val pxPerMeter = baseScale * zoom

        val courtCenterX = CourtDimensions.LENGTH / 2f
        val courtCenterY = CourtDimensions.WIDTH / 2f

        val focusX = when (cameraMode) {
            CameraMode.BROADCAST -> courtCenterX + (controlledX - courtCenterX) * 0.14f
            CameraMode.ACTION -> (state.activeChaser.x + controlledX) * 0.5f
            CameraMode.FOLLOW -> controlledX
        }
        val focusY = when (cameraMode) {
            CameraMode.BROADCAST -> courtCenterY + (controlledY - courtCenterY) * 0.12f
            CameraMode.ACTION -> (state.activeChaser.y + controlledY) * 0.5f
            CameraMode.FOLLOW -> controlledY
        }

        fun toScreenX(mx: Float): Float = canvasW * 0.5f + (mx - focusX) * pxPerMeter
        fun toScreenY(my: Float): Float = canvasH * 0.53f + (my - focusY) * pxPerMeter

        val leftPx = toScreenX(0f)
        val topPx = toScreenY(0f)
        val courtW = CourtDimensions.LENGTH * pxPerMeter
        val courtH = CourtDimensions.WIDTH * pxPerMeter

        // 1. Spectator stands along top and bottom borders
        drawSpectatorStands(
            leftPx = leftPx,
            topPx = topPx,
            courtW = courtW,
            courtH = courtH,
            pxPerMeter = pxPerMeter,
            highQuality = highQualityGraphics
        )

        // 2. Outer terracotta apron & turf field
        val apronPad = 0.85f * pxPerMeter
        drawRoundRect(
            color = ClayDark,
            topLeft = Offset(leftPx - apronPad, topPx - apronPad),
            size = Size(courtW + apronPad * 2, courtH + apronPad * 2),
            cornerRadius = CornerRadius(14f, 14f)
        )

        // Mowed turf stripes across the court
        drawRect(
            color = TurfDeep,
            topLeft = Offset(leftPx, topPx),
            size = Size(courtW, courtH)
        )
        val stripeCount = 9
        val stripeW = courtW / stripeCount
        for (i in 0 until stripeCount step 2) {
            drawRect(
                color = TurfEmerald.copy(alpha = 0.55f),
                topLeft = Offset(leftPx + i * stripeW, topPx),
                size = Size(stripeW, courtH)
            )
        }

        // 3. Free zones behind poles (terracotta clay tint)
        val poleLeftPx = toScreenX(CourtDimensions.POLE_LEFT_X)
        val poleRightPx = toScreenX(CourtDimensions.POLE_RIGHT_X)
        drawRect(
            color = ClayTerracotta.copy(alpha = 0.72f),
            topLeft = Offset(leftPx, topPx),
            size = Size(poleLeftPx - leftPx, courtH)
        )
        drawRect(
            color = ClayTerracotta.copy(alpha = 0.72f),
            topLeft = Offset(poleRightPx, topPx),
            size = Size((leftPx + courtW) - poleRightPx, courtH)
        )

        // 4. Central Lane (Terracotta clay strip between poles)
        val laneTopPx = toScreenY(CourtDimensions.CENTRAL_LANE_Y - CourtDimensions.CENTRAL_LANE_HALF_WIDTH)
        val laneH = CourtDimensions.CENTRAL_LANE_HALF_WIDTH * 2f * pxPerMeter
        drawRect(
            color = ClayTerracotta,
            topLeft = Offset(poleLeftPx, laneTopPx),
            size = Size(poleRightPx - poleLeftPx, laneH)
        )

        // 5. Crisp white chalk lines
        val chalkStroke = Stroke(width = (0.08f * pxPerMeter).coerceAtLeast(2f))
        drawRect(
            color = ChalkWhite.copy(alpha = 0.92f),
            topLeft = Offset(leftPx, topPx),
            size = Size(courtW, courtH),
            style = chalkStroke
        )
        // Pole lines
        drawLine(
            color = ChalkWhite.copy(alpha = 0.85f),
            start = Offset(poleLeftPx, topPx),
            end = Offset(poleLeftPx, topPx + courtH),
            strokeWidth = (0.06f * pxPerMeter).coerceAtLeast(1.8f)
        )
        drawLine(
            color = ChalkWhite.copy(alpha = 0.85f),
            start = Offset(poleRightPx, topPx),
            end = Offset(poleRightPx, topPx + courtH),
            strokeWidth = (0.06f * pxPerMeter).coerceAtLeast(1.8f)
        )
        // Central lane chalk borders
        drawRect(
            color = ChalkWhite.copy(alpha = 0.85f),
            topLeft = Offset(poleLeftPx, laneTopPx),
            size = Size(poleRightPx - poleLeftPx, laneH),
            style = Stroke(width = (0.05f * pxPerMeter).coerceAtLeast(1.5f))
        )

        // 6. Sitting squares & seated chasers
        state.seatedChasers.forEach { seat ->
            val sx = toScreenX(seat.x)
            val sy = toScreenY(seat.y)
            val isNearestKho = state.playerControlsChaser && state.nearestKhoTargetIndex == seat.squareIndex

            drawSittingSquare(
                cx = sx,
                cy = sy,
                pxPerMeter = pxPerMeter,
                facingNorth = seat.facingNorth,
                isKhoHighlighted = isNearestKho
            )
            drawSeatedAthlete(
                seat = seat,
                cx = sx,
                cy = sy,
                pxPerMeter = pxPerMeter,
                jerseyPrimary = chasingPrimary,
                jerseySecondary = chasingSecondary,
                isKhoHighlighted = isNearestKho
            )
        }

        // 7. Wooden Poles with 2.5D vertical cylinder & shadow
        val poleY = toScreenY(CourtDimensions.CENTRAL_LANE_Y)
        drawWoodenPole(poleLeftPx, poleY, pxPerMeter)
        drawWoodenPole(poleRightPx, poleY, pxPerMeter)

        // 8. Defenders
        state.activeDefenders.forEachIndexed { idx, def ->
            if (!def.isOut) {
                val dx = toScreenX(def.x)
                val dy = toScreenY(def.y)
                val isHuman = !state.playerControlsChaser && idx == state.controlledDefenderIndex
                drawRunningAthlete(
                    cx = dx,
                    cy = dy,
                    pxPerMeter = pxPerMeter,
                    facingAngleRad = def.facingAngleRad,
                    animPhase = def.animPhase,
                    isDivingOrDashing = def.isDashing,
                    isSprinting = def.isSprinting,
                    jerseyPrimary = defendingPrimary,
                    jerseySecondary = defendingSecondary,
                    skinTone = Color(def.player.skinToneHex),
                    jerseyNumber = def.player.jerseyNumber,
                    isHumanControlled = isHuman,
                    isChaser = false,
                    committedDirX = 0,
                    spawnImmune = def.spawnImmunityTimer > 0f,
                    textMeasurer = textMeasurer
                )
            }
        }

        // 9. Active Chaser
        val chaser = state.activeChaser
        drawRunningAthlete(
            cx = toScreenX(chaser.x),
            cy = toScreenY(chaser.y),
            pxPerMeter = pxPerMeter,
            facingAngleRad = chaser.facingAngleRad,
            animPhase = chaser.animPhase,
            isDivingOrDashing = chaser.isDiving,
            isSprinting = chaser.isSprinting,
            jerseyPrimary = chasingPrimary,
            jerseySecondary = chasingSecondary,
            skinTone = Color(chaser.player.skinToneHex),
            jerseyNumber = chaser.player.jerseyNumber,
            isHumanControlled = state.playerControlsChaser,
            isChaser = true,
            committedDirX = chaser.committedDirectionX,
            spawnImmune = false,
            textMeasurer = textMeasurer
        )

        // 10. Visual particle & callout events (KHO!, OUT!, POLE TURN, FOUL!)
        state.visualEvents.forEach { ev ->
            val progress = (ev.ageSeconds / ev.maxAgeSeconds).coerceIn(0f, 1f)
            val ex = toScreenX(ev.x)
            val ey = toScreenY(ev.y) - progress * 26f
            val alpha = (1f - progress).coerceIn(0f, 1f)
            val ringColor = when (ev.type) {
                VisualEventType.KHO_BURST -> SaffronGold
                VisualEventType.TAG_BURST -> VictoryGold
                VisualEventType.POLE_TURN -> ElectricCyan
                VisualEventType.FOUL_ALERT -> FoulCrimson
                VisualEventType.DODGE_PUFF -> ChalkWhite
            }
            val radius = (0.4f + progress * 1.4f) * pxPerMeter
            drawCircle(
                color = ringColor.copy(alpha = alpha * 0.7f),
                radius = radius,
                center = Offset(toScreenX(ev.x), toScreenY(ev.y)),
                style = Stroke(width = 4f * (1f - progress * 0.5f))
            )
            if (ev.label.isNotEmpty()) {
                drawText(
                    textMeasurer = textMeasurer,
                    text = ev.label,
                    topLeft = Offset(ex - 28f, ey - 18f),
                    style = TextStyle(
                        color = ringColor.copy(alpha = alpha),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                )
            }
        }

        // 11. Floodlight atmospheric vignette (when High Quality enabled)
        if (highQualityGraphics) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(SaffronBright.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(canvasW * 0.1f, 0f),
                    radius = canvasW * 0.55f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(SaffronBright.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(canvasW * 0.9f, 0f),
                    radius = canvasW * 0.55f
                )
            )
        }
    }
}

private fun DrawScope.drawSpectatorStands(
    leftPx: Float,
    topPx: Float,
    courtW: Float,
    courtH: Float,
    pxPerMeter: Float,
    highQuality: Boolean
) {
    val standDepth = 1.6f * pxPerMeter
    val topStandY = topPx - 1.1f * pxPerMeter - standDepth
    val bottomStandY = topPx + courtH + 1.1f * pxPerMeter

    drawRect(
        color = Color(0xFF162040),
        topLeft = Offset(leftPx - pxPerMeter, topStandY),
        size = Size(courtW + 2f * pxPerMeter, standDepth)
    )
    drawRect(
        color = Color(0xFF162040),
        topLeft = Offset(leftPx - pxPerMeter, bottomStandY),
        size = Size(courtW + 2f * pxPerMeter, standDepth)
    )

    if (highQuality) {
        val crowdColors = listOf(SaffronGold, ElectricCyan, ChalkWhite, Color(0xFFF472B6), TurfEmerald)
        val cols = 28
        val stepX = (courtW + pxPerMeter) / cols
        for (c in 0 until cols) {
            val dotColor = crowdColors[(c * 7) % crowdColors.size].copy(alpha = 0.55f)
            val cx = leftPx - 0.5f * pxPerMeter + c * stepX
            drawCircle(color = dotColor, radius = 0.14f * pxPerMeter, center = Offset(cx, topStandY + standDepth * 0.35f))
            drawCircle(color = dotColor, radius = 0.14f * pxPerMeter, center = Offset(cx + stepX * 0.4f, topStandY + standDepth * 0.7f))
            drawCircle(color = dotColor, radius = 0.14f * pxPerMeter, center = Offset(cx, bottomStandY + standDepth * 0.35f))
            drawCircle(color = dotColor, radius = 0.14f * pxPerMeter, center = Offset(cx + stepX * 0.4f, bottomStandY + standDepth * 0.7f))
        }
    }
}

private fun DrawScope.drawSittingSquare(
    cx: Float,
    cy: Float,
    pxPerMeter: Float,
    facingNorth: Boolean,
    isKhoHighlighted: Boolean
) {
    val boxSize = 0.56f * pxPerMeter
    drawRect(
        color = if (isKhoHighlighted) SaffronGold.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.25f),
        topLeft = Offset(cx - boxSize / 2f, cy - boxSize / 2f),
        size = Size(boxSize, boxSize)
    )
    drawRect(
        color = if (isKhoHighlighted) VictoryGold else ChalkWhite.copy(alpha = 0.85f),
        topLeft = Offset(cx - boxSize / 2f, cy - boxSize / 2f),
        size = Size(boxSize, boxSize),
        style = Stroke(width = if (isKhoHighlighted) 3.5f else 1.8f)
    )

    // Direction arrow showing which half-court this seated teammate launches into on KHO!
    val dirSign = if (facingNorth) -1f else 1f
    val arrowY = cy + dirSign * (0.48f * pxPerMeter)
    val arrowColor = if (isKhoHighlighted) VictoryGold else ChalkWhite.copy(alpha = 0.38f)
    val path = Path().apply {
        moveTo(cx, arrowY + dirSign * 0.22f * pxPerMeter)
        lineTo(cx - 0.16f * pxPerMeter, arrowY)
        lineTo(cx + 0.16f * pxPerMeter, arrowY)
        close()
    }
    drawPath(path, color = arrowColor)
}

private fun DrawScope.drawSeatedAthlete(
    seat: SeatedChaserState,
    cx: Float,
    cy: Float,
    pxPerMeter: Float,
    jerseyPrimary: Color,
    jerseySecondary: Color,
    isKhoHighlighted: Boolean
) {
    val r = 0.26f * pxPerMeter
    if (isKhoHighlighted) {
        drawCircle(
            color = VictoryGold.copy(alpha = 0.35f),
            radius = r * 2.3f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = VictoryGold,
            radius = r * 2.1f,
            center = Offset(cx, cy),
            style = Stroke(width = 3f)
        )
    }
    // Shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.35f),
        topLeft = Offset(cx - r * 1.1f, cy - r * 0.5f),
        size = Size(r * 2.2f, r * 1.4f)
    )
    // Torso
    drawCircle(color = jerseyPrimary, radius = r, center = Offset(cx, cy))
    drawCircle(color = jerseySecondary, radius = r, center = Offset(cx, cy), style = Stroke(width = 2f))
    // Head shifted slightly toward facing direction
    val headShiftY = if (seat.facingNorth) -r * 0.45f else r * 0.45f
    drawCircle(color = Color(seat.player.skinToneHex), radius = r * 0.58f, center = Offset(cx, cy + headShiftY))
    drawCircle(color = Color(0xFF1E1B18), radius = r * 0.45f, center = Offset(cx, cy + headShiftY * 1.1f))
}

private fun DrawScope.drawWoodenPole(
    cx: Float,
    cy: Float,
    pxPerMeter: Float
) {
    // Cast shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.4f),
        topLeft = Offset(cx - 0.1f * pxPerMeter, cy - 0.12f * pxPerMeter),
        size = Size(0.85f * pxPerMeter, 0.26f * pxPerMeter)
    )
    // Pole base
    drawCircle(color = ChalkWhite, radius = 0.20f * pxPerMeter, center = Offset(cx, cy))
    // 2.5D upright wooden post
    val postH = 1.05f * pxPerMeter
    val postW = 0.24f * pxPerMeter
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF78350F), Color(0xFFD97706), Color(0xFF451A03)),
            startX = cx - postW / 2f,
            endX = cx + postW / 2f
        ),
        topLeft = Offset(cx - postW / 2f, cy - postH),
        size = Size(postW, postH),
        cornerRadius = CornerRadius(6f, 6f)
    )
    // Golden cap
    drawCircle(
        color = VictoryGold,
        radius = postW * 0.55f,
        center = Offset(cx, cy - postH)
    )
}

private fun DrawScope.drawRunningAthlete(
    cx: Float,
    cy: Float,
    pxPerMeter: Float,
    facingAngleRad: Float,
    animPhase: Float,
    isDivingOrDashing: Boolean,
    isSprinting: Boolean,
    jerseyPrimary: Color,
    jerseySecondary: Color,
    skinTone: Color,
    jerseyNumber: Int,
    isHumanControlled: Boolean,
    isChaser: Boolean,
    committedDirX: Int,
    spawnImmune: Boolean,
    textMeasurer: TextMeasurer
) {
    val bodyR = 0.30f * pxPerMeter
    val alphaMod = if (spawnImmune) 0.6f else 1f

    // Player selection / role ring on the ground
    if (isHumanControlled) {
        drawCircle(
            color = (if (isChaser) VictoryGold else ElectricCyan).copy(alpha = 0.28f),
            radius = bodyR * 1.95f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = if (isChaser) VictoryGold else ElectricCyan,
            radius = bodyR * 1.85f,
            center = Offset(cx, cy),
            style = Stroke(width = 3f)
        )
    } else if (isChaser) {
        drawCircle(
            color = SaffronBright.copy(alpha = 0.8f),
            radius = bodyR * 1.65f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.2f)
        )
    }

    // Committed horizontal direction indicator for Chaser
    if (isChaser && committedDirX != 0) {
        val dirX = committedDirX.toFloat()
        val arrowTipX = cx + dirX * bodyR * 2.4f
        drawLine(
            color = VictoryGold.copy(alpha = 0.9f),
            start = Offset(cx + dirX * bodyR * 1.5f, cy),
            end = Offset(arrowTipX, cy),
            strokeWidth = 3f
        )
    }

    // Ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.38f),
        topLeft = Offset(cx - bodyR * 1.05f, cy - bodyR * 0.3f),
        size = Size(bodyR * 2.1f, bodyR * 1.35f)
    )

    val deg = (facingAngleRad * 180f / PI.toFloat())
    val stride = sin(animPhase) * bodyR * (if (isDivingOrDashing) 1.5f else 0.9f)

    rotate(degrees = deg, pivot = Offset(cx, cy)) {
        // Motion blur streaks when sprinting or diving
        if (isDivingOrDashing || isSprinting) {
            drawLine(
                color = (if (isDivingOrDashing) VictoryGold else ChalkWhite).copy(alpha = 0.55f),
                start = Offset(cx - bodyR * 1.2f, cy - bodyR * 0.5f),
                end = Offset(cx - bodyR * 2.6f, cy - bodyR * 0.5f),
                strokeWidth = 3f
            )
            drawLine(
                color = (if (isDivingOrDashing) VictoryGold else ChalkWhite).copy(alpha = 0.55f),
                start = Offset(cx - bodyR * 1.2f, cy + bodyR * 0.5f),
                end = Offset(cx - bodyR * 2.6f, cy + bodyR * 0.5f),
                strokeWidth = 3f
            )
        }

        // Animated legs
        drawLine(
            color = jerseySecondary.copy(alpha = alphaMod),
            start = Offset(cx, cy - bodyR * 0.45f),
            end = Offset(cx + stride, cy - bodyR * 0.55f),
            strokeWidth = bodyR * 0.42f
        )
        drawLine(
            color = jerseySecondary.copy(alpha = alphaMod),
            start = Offset(cx, cy + bodyR * 0.45f),
            end = Offset(cx - stride, cy + bodyR * 0.55f),
            strokeWidth = bodyR * 0.42f
        )

        // Animated arms
        drawLine(
            color = skinTone.copy(alpha = alphaMod),
            start = Offset(cx + bodyR * 0.2f, cy - bodyR * 0.75f),
            end = Offset(cx + bodyR * 0.55f - stride * 0.8f, cy - bodyR * 0.95f),
            strokeWidth = bodyR * 0.34f
        )
        drawLine(
            color = skinTone.copy(alpha = alphaMod),
            start = Offset(cx + bodyR * 0.2f, cy + bodyR * 0.75f),
            end = Offset(cx + bodyR * 0.55f + stride * 0.8f, cy + bodyR * 0.95f),
            strokeWidth = bodyR * 0.34f
        )

        // Torso / Shoulders
        drawOval(
            color = jerseyPrimary.copy(alpha = alphaMod),
            topLeft = Offset(cx - bodyR * 0.75f, cy - bodyR * 0.95f),
            size = Size(bodyR * 1.5f, bodyR * 1.9f)
        )
        drawOval(
            color = jerseySecondary.copy(alpha = alphaMod),
            topLeft = Offset(cx - bodyR * 0.75f, cy - bodyR * 0.95f),
            size = Size(bodyR * 1.5f, bodyR * 1.9f),
            style = Stroke(width = 2.2f)
        )

        // Head
        val headOffsetX = if (isDivingOrDashing) bodyR * 0.6f else bodyR * 0.32f
        drawCircle(
            color = skinTone.copy(alpha = alphaMod),
            radius = bodyR * 0.58f,
            center = Offset(cx + headOffsetX, cy)
        )
        drawCircle(
            color = Color(0xFF181412).copy(alpha = alphaMod),
            radius = bodyR * 0.46f,
            center = Offset(cx + headOffsetX * 0.78f, cy)
        )
    }

    // Crisp jersey number label above athlete
    drawText(
        textMeasurer = textMeasurer,
        text = "#$jerseyNumber",
        topLeft = Offset(cx - 12f, cy - bodyR * 2.15f),
        style = TextStyle(
            color = ChalkWhite.copy(alpha = 0.9f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    )
}
