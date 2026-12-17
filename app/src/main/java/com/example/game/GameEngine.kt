package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin 60fps-normalized arcade engine faithfully recreating the three Gummibär I Love You
 * lost-media mini-games (Lucky in Love, Head Over Heels, Flight of Fancy) in a 380x640 playfield.
 */
class GameEngine(private val random: Random = Random.Default) {

    data class StepResult(
        val snapshot: GameWorldSnapshot,
        val events: List<GameEvent>,
        val gameOverReason: GameEndReason? = null
    )

    private var mode: GameMode = GameMode.LUCKY
    private var score: Int = 0
    private var timeSec: Float = 0f
    private var spawnAccumulator: Float = 0f
    private var nextId: Long = 1L

    private var pointerX: Float = WORLD_WIDTH / 2f
    private var pointerY: Float = WORLD_HEIGHT / 2f

    private var player = PlayerState()
    private val items = mutableListOf<ArcadeItem>()
    private val platforms = mutableListOf<TrampolinePlatform>()
    private val particles = mutableListOf<Particle>()
    private val popups = mutableListOf<ScorePopup>()
    private val clouds = mutableListOf<CloudDecor>()

    init {
        seedClouds()
    }

    fun start(newMode: GameMode): GameWorldSnapshot {
        mode = newMode
        score = 0
        timeSec = 0f
        spawnAccumulator = 0f
        items.clear()
        platforms.clear()
        particles.clear()
        popups.clear()
        seedClouds()

        when (newMode) {
            GameMode.LUCKY -> {
                pointerX = WORLD_WIDTH / 2f
                pointerY = 540f
                player = PlayerState(x = WORLD_WIDTH / 2f, y = 540f)
            }
            GameMode.HEELS -> {
                pointerX = WORLD_WIDTH / 2f
                pointerY = 450f
                player = PlayerState(x = WORLD_WIDTH / 2f, y = 450f, vy = -12f)
                for (i in 0 until 7) {
                    val px = if (i == 0) {
                        WORLD_WIDTH / 2f
                    } else {
                        random.nextFloat() * 290f + 45f
                    }
                    platforms.add(
                        TrampolinePlatform(
                            id = nextId++,
                            x = px,
                            y = 600f - i * 95f,
                            width = 70f,
                            height = 14f
                        )
                    )
                }
            }
            GameMode.FLIGHT -> {
                pointerX = 70f
                pointerY = 300f
                player = PlayerState(x = 70f, y = 300f, vy = 0f)
            }
        }
        return buildSnapshot(dangerPulse = 0f)
    }

    fun setPointer(x: Float, y: Float) {
        pointerX = x.coerceIn(26f, WORLD_WIDTH - 26f)
        pointerY = y.coerceIn(42f, WORLD_HEIGHT - 42f)
    }

    fun nudgePointer(dx: Float, dy: Float) {
        setPointer(pointerX + dx, pointerY + dy)
    }

    fun step(deltaNanos: Long): StepResult {
        val dtSec = (deltaNanos / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        val dtScale = (dtSec * 60f).coerceIn(0.15f, 2.2f)
        timeSec += dtSec
        spawnAccumulator += dtScale

        val events = mutableListOf<GameEvent>()
        var endReason: GameEndReason? = null

        // Recover squash/stretch and happy timer smoothly
        val recover = 1f - (1f - 0.16f).pow(dtScale)
        player = player.copy(
            squashX = player.squashX + (1f - player.squashX) * recover,
            squashY = player.squashY + (1f - player.squashY) * recover,
            happyTimer = (player.happyTimer - dtSec).coerceAtLeast(0f),
            wingPhase = player.wingPhase + dtSec * 14f
        )

        updateClouds(dtScale)
        updateParticlesAndPopups(dtSec, dtScale)

        var dangerPulse = 0f

        when (mode) {
            GameMode.LUCKY -> {
                endReason = stepLuckyInLove(dtScale, events)
            }
            GameMode.HEELS -> {
                endReason = stepHeadOverHeels(dtScale, events)
            }
            GameMode.FLIGHT -> {
                val (reason, pulse) = stepFlightOfFancy(dtScale, events)
                endReason = reason
                dangerPulse = pulse
            }
        }

        if (endReason != null) {
            events.add(GameEvent.GAME_OVER)
            spawnBurst(player.x, player.y, isHeart = false, count = 16)
        }

        return StepResult(
            snapshot = buildSnapshot(dangerPulse = dangerPulse),
            events = events,
            gameOverReason = endReason
        )
    }

    private fun stepLuckyInLove(dtScale: Float, events: MutableList<GameEvent>): GameEndReason? {
        val prevX = player.x
        val smooth = 1f - (1f - 0.20f).pow(dtScale)
        val newX = (player.x + (pointerX - player.x) * smooth).coerceIn(24f, WORLD_WIDTH - 24f)
        val vx = (newX - prevX) / dtScale
        val targetTilt = (vx * 1.4f).coerceIn(-16f, 16f)
        player = player.copy(
            x = newX,
            vx = vx,
            tiltDeg = player.tiltDeg + (targetTilt - player.tiltDeg) * 0.25f
        )

        if (spawnAccumulator >= 35f) {
            spawnAccumulator -= 35f
            val isEnemy = random.nextFloat() < 0.30f
            items.add(
                ArcadeItem(
                    id = nextId++,
                    x = random.nextFloat() * 330f + 25f,
                    y = -20f,
                    type = if (isEnemy) ItemType.ENEMY else ItemType.HEART,
                    speed = 4f + min(score * 0.1f, 5f),
                    phase = random.nextFloat() * (PI * 2f).toFloat()
                )
            )
        }

        for (i in items.lastIndex downTo 0) {
            val it = items[i]
            val nextY = it.y + it.speed * dtScale
            val updated = it.copy(y = nextY)
            items[i] = updated

            if (hypot(player.x - updated.x, player.y - updated.y) < 34f) {
                if (updated.type == ItemType.ENEMY) {
                    return GameEndReason.HIT_ENEMY
                }
                score++
                items.removeAt(i)
                onHeartCollected(updated.x, updated.y, events)
            } else if (updated.y > WORLD_HEIGHT + 16f) {
                items.removeAt(i)
            }
        }
        return null
    }

    private fun stepHeadOverHeels(dtScale: Float, events: MutableList<GameEvent>): GameEndReason? {
        val prevX = player.x
        val prevY = player.y
        val smooth = 1f - (1f - 0.18f).pow(dtScale)
        val newX = (player.x + (pointerX - player.x) * smooth).coerceIn(22f, WORLD_WIDTH - 22f)
        val newVy = player.vy + 0.42f * dtScale
        var newY = player.y + newVy * dtScale
        val vx = (newX - prevX) / dtScale

        player = player.copy(
            x = newX,
            y = newY,
            vx = vx,
            vy = newVy,
            tiltDeg = (vx * 1.2f).coerceIn(-18f, 18f)
        )

        // Relax platform bounce compression
        for (i in platforms.indices) {
            val p = platforms[i]
            if (p.bounceCompression > 0.01f) {
                platforms[i] = p.copy(bounceCompression = (p.bounceCompression - 0.10f * dtScale).coerceAtLeast(0f))
            }
        }

        // Trampoline bounce check when descending
        if (player.vy > 0f) {
            val prevFeet = prevY + 22f
            val currFeet = player.y + 22f
            for (i in platforms.indices) {
                val p = platforms[i]
                val withinX = player.x > p.x - 45f && player.x < p.x + 45f
                val crossedTop = (abs(currFeet - p.y) < 14f) || (prevFeet <= p.y + 6f && currFeet >= p.y - 6f)
                if (withinX && crossedTop) {
                    player = player.copy(
                        vy = -13.5f,
                        squashX = 1.24f,
                        squashY = 0.78f
                    )
                    platforms[i] = p.copy(bounceCompression = 1f)
                    events.add(GameEvent.BOUNCED)
                    spawnBurst(player.x, p.y, isHeart = false, count = 6)
                    break
                }
            }
        }

        // Scroll camera upward as player rises above y = 260
        if (player.y < 260f) {
            val diff = 260f - player.y
            newY = 260f
            player = player.copy(y = newY)

            for (i in platforms.indices) {
                val p = platforms[i]
                val shiftedY = p.y + diff
                if (shiftedY > WORLD_HEIGHT) {
                    val newPx = random.nextFloat() * 290f + 45f
                    platforms[i] = p.copy(
                        x = newPx,
                        y = shiftedY - WORLD_HEIGHT,
                        bounceCompression = 0f
                    )
                    if (random.nextFloat() < 0.60f) {
                        items.add(
                            ArcadeItem(
                                id = nextId++,
                                x = newPx,
                                y = (shiftedY - WORLD_HEIGHT) - 25f,
                                type = ItemType.HEART,
                                phase = random.nextFloat() * (PI * 2f).toFloat()
                            )
                        )
                    }
                } else {
                    platforms[i] = p.copy(y = shiftedY)
                }
            }

            for (i in items.indices) {
                items[i] = items[i].copy(y = items[i].y + diff)
            }
            for (i in clouds.indices) {
                val c = clouds[i]
                val cy = c.y + diff * 0.35f
                clouds[i] = c.copy(y = if (cy > WORLD_HEIGHT + 40f) -35f else cy)
            }
        }

        for (i in items.lastIndex downTo 0) {
            val it = items[i]
            if (hypot(player.x - it.x, player.y - it.y) < 35f) {
                score++
                items.removeAt(i)
                onHeartCollected(it.x, it.y, events)
            } else if (it.y > WORLD_HEIGHT + 16f) {
                items.removeAt(i)
            }
        }

        if (player.y > WORLD_HEIGHT + 14f) {
            return GameEndReason.FELL_DOWN
        }
        return null
    }

    private fun stepFlightOfFancy(
        dtScale: Float,
        events: MutableList<GameEvent>
    ): Pair<GameEndReason?, Float> {
        val prevY = player.y
        val smooth = 1f - (1f - 0.15f).pow(dtScale)
        val newY = (player.y + (pointerY - player.y) * smooth).coerceIn(36f, WORLD_HEIGHT - 36f)
        val vy = (newY - prevY) / dtScale
        player = player.copy(
            x = 70f,
            y = newY,
            vy = vy,
            tiltDeg = (vy * 1.6f).coerceIn(-20f, 20f)
        )

        if (spawnAccumulator >= 45f) {
            spawnAccumulator -= 45f
            val isEnemy = random.nextFloat() < 0.28f
            items.add(
                ArcadeItem(
                    id = nextId++,
                    x = WORLD_WIDTH + 20f,
                    y = random.nextFloat() * 520f + 60f,
                    type = if (isEnemy) ItemType.ENEMY else ItemType.HEART,
                    speed = 4.5f,
                    phase = random.nextFloat() * (PI * 2f).toFloat()
                )
            )
        }

        var maxDanger = 0f
        for (i in items.lastIndex downTo 0) {
            val it = items[i]
            val nextX = it.x - it.speed * dtScale
            val updated = it.copy(x = nextX)
            items[i] = updated

            if (updated.type == ItemType.HEART && updated.x < 105f && updated.x > -20f) {
                val closeness = ((105f - updated.x) / 125f).coerceIn(0f, 1f)
                if (closeness > maxDanger) maxDanger = closeness
            }

            if (hypot(player.x - updated.x, player.y - updated.y) < 35f) {
                if (updated.type == ItemType.ENEMY) {
                    return GameEndReason.HIT_ENEMY to maxDanger
                }
                score++
                items.removeAt(i)
                onHeartCollected(updated.x, updated.y, events)
            } else if (updated.x < -20f) {
                if (updated.type == ItemType.HEART) {
                    return GameEndReason.MISSED_HEART to 1f
                }
                items.removeAt(i)
            }
        }
        return null to maxDanger
    }

    private fun onHeartCollected(x: Float, y: Float, events: MutableList<GameEvent>) {
        player = player.copy(
            squashX = 1.18f,
            squashY = 0.86f,
            happyTimer = 0.42f
        )
        events.add(GameEvent.HEART_COLLECTED)
        spawnBurst(x, y, isHeart = true, count = 9)
        popups.add(
            ScorePopup(
                x = x,
                y = y - 10f,
                text = "+1",
                life = 0.65f,
                maxLife = 0.65f
            )
        )
    }

    private fun spawnBurst(x: Float, y: Float, isHeart: Boolean, count: Int) {
        repeat(count) { idx ->
            val angle = (idx.toFloat() / count) * (PI * 2.0) + random.nextDouble(-0.25, 0.25)
            val speed = 1.6f + random.nextFloat() * 3.4f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle).toFloat() * speed,
                    vy = sin(angle).toFloat() * speed - 1.0f,
                    life = 0.45f + random.nextFloat() * 0.25f,
                    maxLife = 0.7f,
                    size = 4.5f + random.nextFloat() * 4.5f,
                    isHeart = isHeart && idx % 2 == 0,
                    colorIndex = idx % 3
                )
            )
        }
    }

    private fun updateParticlesAndPopups(dtSec: Float, dtScale: Float) {
        for (i in particles.lastIndex downTo 0) {
            val p = particles[i]
            val nextLife = p.life - dtSec
            if (nextLife <= 0f) {
                particles.removeAt(i)
            } else {
                particles[i] = p.copy(
                    x = p.x + p.vx * dtScale,
                    y = p.y + p.vy * dtScale,
                    vy = p.vy + 0.12f * dtScale,
                    life = nextLife
                )
            }
        }
        for (i in popups.lastIndex downTo 0) {
            val pop = popups[i]
            val nextLife = pop.life - dtSec
            if (nextLife <= 0f) {
                popups.removeAt(i)
            } else {
                popups[i] = pop.copy(
                    y = pop.y - 1.1f * dtScale,
                    life = nextLife
                )
            }
        }
    }

    private fun seedClouds() {
        clouds.clear()
        clouds.addAll(
            listOf(
                CloudDecor(x = 65f, y = 95f, scale = 0.95f, speed = 0.28f),
                CloudDecor(x = 290f, y = 165f, scale = 1.15f, speed = 0.22f),
                CloudDecor(x = 165f, y = 275f, scale = 0.8f, speed = 0.34f),
                CloudDecor(x = 325f, y = 410f, scale = 1.0f, speed = 0.25f)
            )
        )
    }

    private fun updateClouds(dtScale: Float) {
        val dir = if (mode == GameMode.FLIGHT) -2.2f else -1f
        for (i in clouds.indices) {
            val c = clouds[i]
            var nextX = c.x + c.speed * dir * dtScale
            if (nextX < -65f) nextX = WORLD_WIDTH + 65f
            clouds[i] = c.copy(x = nextX)
        }
    }

    private fun buildSnapshot(dangerPulse: Float): GameWorldSnapshot = GameWorldSnapshot(
        mode = mode,
        score = score,
        timeSec = timeSec,
        player = player,
        items = items.toList(),
        platforms = platforms.toList(),
        particles = particles.toList(),
        popups = popups.toList(),
        clouds = clouds.toList(),
        dangerPulse = dangerPulse
    )
}
