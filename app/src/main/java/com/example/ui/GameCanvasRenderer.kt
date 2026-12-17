package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.game.ArcadeItem
import com.example.game.CloudDecor
import com.example.game.GameMode
import com.example.game.GameWorldSnapshot
import com.example.game.ItemType
import com.example.game.Particle
import com.example.game.PlayerState
import com.example.game.ScorePopup
import com.example.game.TrampolinePlatform
import com.example.game.WORLD_HEIGHT
import com.example.game.WORLD_WIDTH
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GummyArcadePalette
import com.example.ui.theme.LocalGummyPalette
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

data class StageTransform(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float
) {
    fun screenToLogical(x: Float, y: Float): Offset {
        if (scale <= 0f) return Offset(WORLD_WIDTH / 2f, WORLD_HEIGHT / 2f)
        return Offset(
            x = (x - offsetX) / scale,
            y = (y - offsetY) / scale
        )
    }
}

fun computeStageTransform(canvasWidth: Float, canvasHeight: Float): StageTransform {
    val scale = min(canvasWidth / WORLD_WIDTH, canvasHeight / WORLD_HEIGHT).coerceAtLeast(0.1f)
    val offsetX = (canvasWidth - WORLD_WIDTH * scale) / 2f
    val offsetY = (canvasHeight - WORLD_HEIGHT * scale) / 2f
    return StageTransform(scale = scale, offsetX = offsetX, offsetY = offsetY)
}

@Composable
fun ArcadeGameCanvas(
    world: GameWorldSnapshot,
    modifier: Modifier = Modifier
) {
    val palette = LocalGummyPalette.current
    val textMeasurer = rememberTextMeasurer()
    val popupStyle = remember {
        TextStyle(
            fontFamily = FredokaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = Color.White
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val transform = computeStageTransform(size.width, size.height)

        // 1. Full-bleed atmospheric sky per mode
        val skyBrush = when (world.mode) {
            GameMode.LUCKY -> Brush.verticalGradient(
                listOf(palette.luckySkyTop, palette.luckySkyBottom)
            )
            GameMode.HEELS -> Brush.verticalGradient(
                listOf(palette.heelsSkyTop, palette.heelsSkyBottom)
            )
            GameMode.FLIGHT -> Brush.verticalGradient(
                listOf(palette.flightSkyTop, palette.flightSkyBottom)
            )
        }
        drawRect(brush = skyBrush, size = size)

        // Full-bleed grass meadow extension in Lucky in Love
        if (world.mode == GameMode.LUCKY) {
            val meadowTopY = transform.offsetY + 576f * transform.scale
            if (meadowTopY < size.height) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(palette.meadowTop, palette.meadowBottom),
                        startY = meadowTopY,
                        endY = size.height
                    ),
                    topLeft = Offset(0f, meadowTopY),
                    size = Size(size.width, size.height - meadowTopY)
                )
            }
        }

        // Danger left-edge warning glow in Flight of Fancy when a heart is about to escape
        if (world.mode == GameMode.FLIGHT && world.dangerPulse > 0.05f) {
            val glowWidth = size.width * 0.22f
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        palette.heartRed.copy(alpha = 0.42f * world.dangerPulse),
                        Color.Transparent
                    ),
                    startX = 0f,
                    endX = glowWidth
                ),
                size = Size(glowWidth, size.height)
            )
        }

        // 2. Transform into logical 380x640 playfield coordinates
        translate(left = transform.offsetX, top = transform.offsetY) {
            scale(scaleX = transform.scale, scaleY = transform.scale, pivot = Offset.Zero) {
                // Drifting clouds
                world.clouds.forEach { cloud ->
                    drawCandyCloud(cloud, palette)
                }

                // Meadow hill details & little flowers in Lucky in Love
                if (world.mode == GameMode.LUCKY) {
                    drawMeadowDetails(palette, world.player.x)
                }

                // Trampoline platforms in Head Over Heels
                if (world.mode == GameMode.HEELS) {
                    world.platforms.forEach { platform ->
                        drawTrampoline(platform, palette)
                    }
                }

                // Collectibles & enemies
                world.items.forEach { item ->
                    when (item.type) {
                        ItemType.HEART -> drawGlossyHeartItem(item, world.timeSec, world.mode, palette)
                        ItemType.ENEMY -> drawPurpleVillain(item, world.timeSec, palette)
                    }
                }

                // Gummibär character
                drawGummibarCharacter(
                    player = world.player,
                    timeSec = world.timeSec,
                    isFlying = world.mode == GameMode.FLIGHT,
                    palette = palette
                )

                // Particle bursts
                world.particles.forEach { particle ->
                    drawParticle(particle, palette)
                }

                // Score popups
                world.popups.forEach { popup ->
                    drawScorePopup(popup, textMeasurer, popupStyle, palette)
                }
            }
        }
    }
}

@Composable
fun GummibarMascotPreview(
    timeSec: Float,
    modifier: Modifier = Modifier
) {
    val palette = LocalGummyPalette.current
    Canvas(modifier = modifier) {
        val bobY = sin(timeSec * 3.8f) * 3.5f
        val scaleFactor = min(size.width, size.height) / 92f
        val mascotState = PlayerState(
            x = 0f,
            y = bobY,
            tiltDeg = sin(timeSec * 2.2f) * 5f,
            happyTimer = if (sin(timeSec * 1.4f) > 0.65f) 0.3f else 0f,
            wingPhase = timeSec * 10f
        )
        translate(left = size.width / 2f, top = size.height / 2f + 4f * scaleFactor) {
            scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero) {
                drawGummibarCharacter(
                    player = mascotState,
                    timeSec = timeSec,
                    isFlying = false,
                    palette = palette
                )
            }
        }
    }
}

private fun DrawScope.drawCandyCloud(cloud: CloudDecor, palette: GummyArcadePalette) {
    translate(left = cloud.x, top = cloud.y) {
        scale(scaleX = cloud.scale, scaleY = cloud.scale, pivot = Offset.Zero) {
            val c = palette.cloudWhite
            drawCircle(color = c, radius = 16f, center = Offset(-18f, 4f))
            drawCircle(color = c, radius = 21f, center = Offset(0f, -4f))
            drawCircle(color = c, radius = 15f, center = Offset(20f, 5f))
            drawRoundRect(
                color = c,
                topLeft = Offset(-24f, 0f),
                size = Size(50f, 18f),
                cornerRadius = CornerRadius(10f, 10f)
            )
        }
    }
}

private fun DrawScope.drawMeadowDetails(palette: GummyArcadePalette, playerX: Float) {
    // Soft rounded grass edge
    drawRoundRect(
        color = palette.meadowTop,
        topLeft = Offset(-40f, 574f),
        size = Size(WORLD_WIDTH + 80f, 22f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    // Player shadow on grass
    drawOval(
        color = palette.gummyLimeDeep.copy(alpha = 0.22f),
        topLeft = Offset(playerX - 20f, 579f),
        size = Size(40f, 10f)
    )
    // Decorative little meadow flowers
    val flowerSpots = listOf(42f to 596f, 128f to 612f, 244f to 598f, 336f to 614f)
    flowerSpots.forEachIndexed { index, (fx, fy) ->
        val petalColor = if (index % 2 == 0) palette.underwearPink else palette.sunnyYellow
        drawCircle(color = petalColor, radius = 4.2f, center = Offset(fx, fy))
        drawCircle(color = Color.White, radius = 1.8f, center = Offset(fx, fy))
    }
}

private fun DrawScope.drawTrampoline(platform: TrampolinePlatform, palette: GummyArcadePalette) {
    val dip = platform.bounceCompression * 5f
    val left = platform.x - platform.width / 2f
    val top = platform.y + dip

    // Shadow lip
    drawRoundRect(
        color = palette.pinkBtnShadow.copy(alpha = 0.7f),
        topLeft = Offset(left, top + 4f),
        size = Size(platform.width, platform.height),
        cornerRadius = CornerRadius(9f, 9f)
    )
    // Glossy candy pad
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(palette.pinkBtnTop, palette.pinkBtnBottom),
            startY = top,
            endY = top + platform.height
        ),
        topLeft = Offset(left, top),
        size = Size(platform.width, platform.height),
        cornerRadius = CornerRadius(9f, 9f)
    )
    // Crisp white border
    drawRoundRect(
        color = Color.White.copy(alpha = 0.9f),
        topLeft = Offset(left, top),
        size = Size(platform.width, platform.height),
        cornerRadius = CornerRadius(9f, 9f),
        style = Stroke(width = 2f)
    )
    // Candy shine highlight
    drawRoundRect(
        color = Color.White.copy(alpha = 0.45f),
        topLeft = Offset(left + 9f, top + 2.5f),
        size = Size(platform.width - 18f, 3.5f),
        cornerRadius = CornerRadius(3f, 3f)
    )
}

private fun DrawScope.drawGummibarCharacter(
    player: PlayerState,
    timeSec: Float,
    isFlying: Boolean,
    palette: GummyArcadePalette
) {
    translate(left = player.x, top = player.y) {
        rotate(degrees = player.tiltDeg, pivot = Offset.Zero) {
            scale(scaleX = player.squashX, scaleY = player.squashY, pivot = Offset(0f, 16f)) {
                // Cute fluttering wings in Flight of Fancy
                if (isFlying) {
                    val flap = sin(player.wingPhase) * 26f
                    rotate(degrees = -18f + flap, pivot = Offset(-14f, 0f)) {
                        drawOval(
                            color = Color.White.copy(alpha = 0.92f),
                            topLeft = Offset(-36f, -10f),
                            size = Size(24f, 13f)
                        )
                    }
                    rotate(degrees = 18f - flap, pivot = Offset(14f, 0f)) {
                        drawOval(
                            color = Color.White.copy(alpha = 0.92f),
                            topLeft = Offset(12f, -10f),
                            size = Size(24f, 13f)
                        )
                    }
                }

                // Little rounded gummy feet
                drawOval(
                    color = palette.gummyLime,
                    topLeft = Offset(-16f, 21f),
                    size = Size(13f, 9f)
                )
                drawOval(
                    color = palette.gummyLime,
                    topLeft = Offset(3f, 21f),
                    size = Size(13f, 9f)
                )

                // Ears (left & right with translucent inner ear)
                drawCircle(color = palette.gummyLime, radius = 8.5f, center = Offset(-15f, -22f))
                drawCircle(color = palette.gummyLimeHighlight, radius = 4.2f, center = Offset(-15f, -22f))
                drawCircle(color = palette.gummyLime, radius = 8.5f, center = Offset(15f, -22f))
                drawCircle(color = palette.gummyLimeHighlight, radius = 4.2f, center = Offset(15f, -22f))

                // Chubby gummy body
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.gummyLimeBright, palette.gummyLime),
                        center = Offset(-5f, 0f),
                        radius = 28f
                    ),
                    topLeft = Offset(-20f, -16f),
                    size = Size(40f, 44f)
                )

                // Cute gummy arms
                drawOval(
                    color = palette.gummyLime,
                    topLeft = Offset(-25f, -2f),
                    size = Size(10f, 15f)
                )
                drawOval(
                    color = palette.gummyLime,
                    topLeft = Offset(15f, -2f),
                    size = Size(10f, 15f)
                )

                // Iconic Pink Underwear from the 2011 app!
                drawRoundRect(
                    color = palette.underwearPink,
                    topLeft = Offset(-17.5f, 9.5f),
                    size = Size(35f, 13f),
                    cornerRadius = CornerRadius(5f, 5f)
                )
                // Waistband detail
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(-16.5f, 12f),
                    end = Offset(16.5f, 12f),
                    strokeWidth = 2f,
                    cap = StrokeCap.Round
                )

                // Head
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.gummyLimeBright, palette.gummyLime),
                        center = Offset(-6f, -18f),
                        radius = 24f
                    ),
                    radius = 18.5f,
                    center = Offset(0f, -12f)
                )

                // Glossy jelly highlight on forehead
                drawOval(
                    color = Color.White.copy(alpha = 0.38f),
                    topLeft = Offset(-10f, -26f),
                    size = Size(11f, 5.5f)
                )

                // Eyes (happy curved arcs when catching hearts, expressive pupils otherwise)
                val isBlinking = (timeSec % 4.2f) > 4.08f
                if (player.happyTimer > 0f || isBlinking) {
                    val eyeStroke = Stroke(width = 2.4f, cap = StrokeCap.Round)
                    drawArc(
                        color = palette.gummyLimeDeep,
                        startAngle = 200f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(-10f, -19f),
                        size = Size(8f, 6f),
                        style = eyeStroke
                    )
                    drawArc(
                        color = palette.gummyLimeDeep,
                        startAngle = 200f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(2f, -19f),
                        size = Size(8f, 6f),
                        style = eyeStroke
                    )
                } else {
                    val lookX = (player.vx * 0.25f).coerceIn(-1.4f, 1.4f)
                    drawCircle(color = Color.White, radius = 4.4f, center = Offset(-6f, -15f))
                    drawCircle(color = Color.White, radius = 4.4f, center = Offset(6f, -15f))
                    drawCircle(color = Color(0xFF1A1A1A), radius = 2.2f, center = Offset(-6f + lookX, -15f))
                    drawCircle(color = Color(0xFF1A1A1A), radius = 2.2f, center = Offset(6f + lookX, -15f))
                    drawCircle(color = Color.White, radius = 0.9f, center = Offset(-6.8f + lookX, -16f))
                    drawCircle(color = Color.White, radius = 0.9f, center = Offset(5.2f + lookX, -16f))
                }

                // Bright lime snout & cute smile
                drawOval(
                    color = palette.gummyLimeSnout,
                    topLeft = Offset(-8.5f, -12.5f),
                    size = Size(17f, 10.5f)
                )
                // Little gummy nose
                drawOval(
                    color = palette.gummyLimeDeep,
                    topLeft = Offset(-2.6f, -11.2f),
                    size = Size(5.2f, 3.2f)
                )
                // Playful smile arc
                drawArc(
                    color = palette.gummyLimeDeep,
                    startAngle = 18f,
                    sweepAngle = 144f,
                    useCenter = false,
                    topLeft = Offset(-5f, -9f),
                    size = Size(10f, 5.5f),
                    style = Stroke(width = 1.8f, cap = StrokeCap.Round)
                )
            }
        }
    }
}

private fun DrawScope.drawGlossyHeartItem(
    item: ArcadeItem,
    timeSec: Float,
    mode: GameMode,
    palette: GummyArcadePalette
) {
    val pulse = 1f + sin(timeSec * 6.5f + item.phase) * 0.08f
    val isUrgent = mode == GameMode.FLIGHT && item.x < 120f

    translate(left = item.x, top = item.y) {
        if (isUrgent) {
            val haloAlpha = (0.35f + 0.35f * sin(timeSec * 18f)).coerceIn(0f, 0.7f)
            drawCircle(
                color = palette.sunnyYellow.copy(alpha = haloAlpha),
                radius = 22f,
                center = Offset(0f, 6f)
            )
        }
        scale(scaleX = pulse, scaleY = pulse, pivot = Offset(0f, 6f)) {
            drawHeartShape(
                size = 15f,
                fillColor = palette.heartRed,
                highlightColor = palette.heartGlow
            )
        }
    }
}

private fun DrawScope.drawHeartShape(
    size: Float,
    fillColor: Color,
    highlightColor: Color
) {
    val path = Path().apply {
        moveTo(0f, size * 0.3f)
        cubicTo(
            -size, -size * 0.6f,
            -size * 1.6f, size * 0.4f,
            0f, size * 1.4f
        )
        cubicTo(
            size * 1.6f, size * 0.4f,
            size, -size * 0.6f,
            0f, size * 0.3f
        )
        close()
    }
    drawPath(path = path, color = fillColor)
    drawPath(
        path = path,
        color = Color.White.copy(alpha = 0.55f),
        style = Stroke(width = 1.6f)
    )
    // Glossy candy reflection
    drawOval(
        color = highlightColor.copy(alpha = 0.75f),
        topLeft = Offset(-size * 0.75f, size * 0.05f),
        size = Size(size * 0.42f, size * 0.25f)
    )
}

private fun DrawScope.drawPurpleVillain(
    item: ArcadeItem,
    timeSec: Float,
    palette: GummyArcadePalette
) {
    val wobble = sin(timeSec * 7f + item.phase) * 9f
    translate(left = item.x, top = item.y) {
        rotate(degrees = wobble, pivot = Offset.Zero) {
            // Outer purple gummy aura
            drawCircle(
                color = palette.villainPurpleDark.copy(alpha = 0.3f),
                radius = 20.5f
            )
            // Body sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.villainPurpleLight, palette.villainPurple),
                    center = Offset(-5f, -6f),
                    radius = 22f
                ),
                radius = 18f
            )
            // Little devilish gummy ears
            drawCircle(color = palette.villainPurple, radius = 5.5f, center = Offset(-13f, -13f))
            drawCircle(color = palette.villainPurple, radius = 5.5f, center = Offset(13f, -13f))
            // Crisp white outline for contrast on all skies
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = 18f,
                style = Stroke(width = 1.5f)
            )
            // Angry glowing yellow eyes
            drawRoundRect(
                color = palette.sunnyYellow,
                topLeft = Offset(-9.5f, -5.5f),
                size = Size(6.5f, 4.5f),
                cornerRadius = CornerRadius(2f, 2f)
            )
            drawRoundRect(
                color = palette.sunnyYellow,
                topLeft = Offset(3f, -5.5f),
                size = Size(6.5f, 4.5f),
                cornerRadius = CornerRadius(2f, 2f)
            )
            // Angry slanted brows
            drawLine(
                color = palette.villainPurpleDark,
                start = Offset(-11f, -8f),
                end = Offset(-2f, -5f),
                strokeWidth = 2.4f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = palette.villainPurpleDark,
                start = Offset(11f, -8f),
                end = Offset(2f, -5f),
                strokeWidth = 2.4f,
                cap = StrokeCap.Round
            )
            // Grumpy frown
            drawArc(
                color = palette.villainPurpleDark,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(-6f, 4f),
                size = Size(12f, 7f),
                style = Stroke(width = 2.2f, cap = StrokeCap.Round)
            )
        }
    }
}

private fun DrawScope.drawParticle(particle: Particle, palette: GummyArcadePalette) {
    val alpha = (particle.life / particle.maxLife).coerceIn(0f, 1f)
    val color = when (particle.colorIndex) {
        0 -> palette.heartRed.copy(alpha = alpha)
        1 -> palette.sunnyYellow.copy(alpha = alpha)
        else -> palette.gummyLimeBright.copy(alpha = alpha)
    }
    translate(left = particle.x, top = particle.y) {
        if (particle.isHeart) {
            drawHeartShape(
                size = particle.size * 0.7f,
                fillColor = color,
                highlightColor = Color.White.copy(alpha = alpha * 0.5f)
            )
        } else {
            drawCircle(color = color, radius = particle.size * 0.5f)
        }
    }
}

private fun DrawScope.drawScorePopup(
    popup: ScorePopup,
    textMeasurer: TextMeasurer,
    style: TextStyle,
    palette: GummyArcadePalette
) {
    val alpha = (popup.life / popup.maxLife).coerceIn(0f, 1f)
    val measuredShadow = textMeasurer.measure(
        text = popup.text,
        style = style.copy(color = palette.heartDark.copy(alpha = alpha))
    )
    val measuredMain = textMeasurer.measure(
        text = popup.text,
        style = style.copy(color = palette.sunnyYellow.copy(alpha = alpha))
    )
    val topLeft = Offset(
        x = popup.x - measuredMain.size.width / 2f,
        y = popup.y - measuredMain.size.height / 2f
    )
    drawText(textLayoutResult = measuredShadow, topLeft = topLeft + Offset(1.5f, 2f))
    drawText(textLayoutResult = measuredMain, topLeft = topLeft)
}
