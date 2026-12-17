package com.example.game

import androidx.compose.runtime.Immutable

const val WORLD_WIDTH = 380f
const val WORLD_HEIGHT = 640f

enum class GameMode(val testTagSuffix: String) {
    LUCKY("lucky"),
    HEELS("heels"),
    FLIGHT("flight")
}

enum class ItemType {
    HEART,
    ENEMY
}

enum class GameEndReason {
    HIT_ENEMY,
    FELL_DOWN,
    MISSED_HEART
}

enum class GameEvent {
    HEART_COLLECTED,
    BOUNCED,
    GAME_OVER
}

@Immutable
data class PlayerState(
    val x: Float = WORLD_WIDTH / 2f,
    val y: Float = 540f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val squashX: Float = 1f,
    val squashY: Float = 1f,
    val tiltDeg: Float = 0f,
    val happyTimer: Float = 0f,
    val wingPhase: Float = 0f
)

@Immutable
data class ArcadeItem(
    val id: Long,
    val x: Float,
    val y: Float,
    val type: ItemType,
    val speed: Float = 4f,
    val phase: Float = 0f
)

@Immutable
data class TrampolinePlatform(
    val id: Long,
    val x: Float,
    val y: Float,
    val width: Float = 70f,
    val height: Float = 14f,
    val bounceCompression: Float = 0f
)

@Immutable
data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val size: Float,
    val isHeart: Boolean,
    val colorIndex: Int
)

@Immutable
data class ScorePopup(
    val x: Float,
    val y: Float,
    val text: String,
    val life: Float,
    val maxLife: Float
)

@Immutable
data class CloudDecor(
    val x: Float,
    val y: Float,
    val scale: Float,
    val speed: Float
)

@Immutable
data class GameWorldSnapshot(
    val mode: GameMode = GameMode.LUCKY,
    val score: Int = 0,
    val timeSec: Float = 0f,
    val player: PlayerState = PlayerState(),
    val items: List<ArcadeItem> = emptyList(),
    val platforms: List<TrampolinePlatform> = emptyList(),
    val particles: List<Particle> = emptyList(),
    val popups: List<ScorePopup> = emptyList(),
    val clouds: List<CloudDecor> = emptyList(),
    val dangerPulse: Float = 0f
)

sealed interface GameScreenState {
    data object Menu : GameScreenState
    data class Playing(val mode: GameMode) : GameScreenState
    data class Paused(val mode: GameMode) : GameScreenState
    data class GameOver(
        val mode: GameMode,
        val score: Int,
        val isNewBest: Boolean,
        val reason: GameEndReason
    ) : GameScreenState
}

@Immutable
data class GameUiState(
    val screen: GameScreenState = GameScreenState.Menu,
    val world: GameWorldSnapshot = GameWorldSnapshot(),
    val bestLucky: Int = 0,
    val bestHeels: Int = 0,
    val bestFlight: Int = 0,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
) {
    fun bestFor(mode: GameMode): Int = when (mode) {
        GameMode.LUCKY -> bestLucky
        GameMode.HEELS -> bestHeels
        GameMode.FLIGHT -> bestFlight
    }

    val totalBestHearts: Int
        get() = bestLucky + bestHeels + bestFlight
}
