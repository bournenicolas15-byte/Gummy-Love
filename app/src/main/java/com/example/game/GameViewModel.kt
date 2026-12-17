package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ArcadeSoundPlayer
import com.example.data.GamePreferencesRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GamePreferencesRepository(application.applicationContext)
    private val engine = GameEngine()
    private val soundPlayer = ArcadeSoundPlayer()

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val _hapticEvents = Channel<GameEvent>(Channel.BUFFERED)
    val hapticEvents = _hapticEvents.receiveAsFlow()

    private var currentStreak = 0

    init {
        viewModelScope.launch {
            repository.preferencesFlow.collect { prefs ->
                soundPlayer.enabled = prefs.soundEnabled
                _uiState.update { state ->
                    state.copy(
                        bestLucky = prefs.bestLucky,
                        bestHeels = prefs.bestHeels,
                        bestFlight = prefs.bestFlight,
                        soundEnabled = prefs.soundEnabled,
                        hapticsEnabled = prefs.hapticsEnabled
                    )
                }
            }
        }
    }

    fun startGame(mode: GameMode) {
        soundPlayer.playMenuTap()
        currentStreak = 0
        val initialWorld = engine.start(mode)
        _uiState.update { state ->
            state.copy(
                screen = GameScreenState.Playing(mode),
                world = initialWorld
            )
        }
    }

    fun restartGame() {
        val activeMode = when (val s = _uiState.value.screen) {
            is GameScreenState.Playing -> s.mode
            is GameScreenState.Paused -> s.mode
            is GameScreenState.GameOver -> s.mode
            GameScreenState.Menu -> GameMode.LUCKY
        }
        startGame(activeMode)
    }

    fun pauseGame() {
        val current = _uiState.value.screen
        if (current is GameScreenState.Playing) {
            soundPlayer.playMenuTap()
            _uiState.update { it.copy(screen = GameScreenState.Paused(current.mode)) }
        }
    }

    fun resumeGame() {
        val current = _uiState.value.screen
        if (current is GameScreenState.Paused) {
            soundPlayer.playMenuTap()
            _uiState.update { it.copy(screen = GameScreenState.Playing(current.mode)) }
        }
    }

    fun returnToMenu() {
        soundPlayer.playMenuTap()
        _uiState.update { it.copy(screen = GameScreenState.Menu) }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        soundPlayer.enabled = next
        if (next) soundPlayer.playMenuTap()
        viewModelScope.launch {
            repository.setSoundEnabled(next)
        }
    }

    fun toggleHaptics() {
        val next = !_uiState.value.hapticsEnabled
        soundPlayer.playMenuTap()
        viewModelScope.launch {
            repository.setHapticsEnabled(next)
        }
    }

    fun onPointerMoved(logicalX: Float, logicalY: Float) {
        if (_uiState.value.screen is GameScreenState.Playing) {
            engine.setPointer(logicalX, logicalY)
        }
    }

    fun onKeyNudge(dx: Float, dy: Float) {
        if (_uiState.value.screen is GameScreenState.Playing) {
            engine.nudgePointer(dx, dy)
        }
    }

    fun onFrameTick(deltaNanos: Long) {
        val currentScreen = _uiState.value.screen
        if (currentScreen !is GameScreenState.Playing) return

        val result = engine.step(deltaNanos)
        val hapticsOn = _uiState.value.hapticsEnabled

        for (event in result.events) {
            when (event) {
                GameEvent.HEART_COLLECTED -> {
                    currentStreak++
                    soundPlayer.playHeartCatch(currentStreak)
                    if (hapticsOn) _hapticEvents.trySend(event)
                }
                GameEvent.BOUNCED -> {
                    soundPlayer.playBounce()
                    if (hapticsOn) _hapticEvents.trySend(event)
                }
                GameEvent.GAME_OVER -> {
                    soundPlayer.playGameOver()
                    if (hapticsOn) _hapticEvents.trySend(event)
                }
            }
        }

        val endReason = result.gameOverReason
        if (endReason != null) {
            val mode = currentScreen.mode
            val finalScore = result.snapshot.score
            val previousBest = _uiState.value.bestFor(mode)
            val isNewBest = finalScore > previousBest && finalScore > 0

            _uiState.update { state ->
                state.copy(
                    world = result.snapshot,
                    screen = GameScreenState.GameOver(
                        mode = mode,
                        score = finalScore,
                        isNewBest = isNewBest,
                        reason = endReason
                    )
                )
            }
            viewModelScope.launch {
                repository.saveHighScoreIfBeaten(mode, finalScore)
            }
        } else {
            _uiState.update { it.copy(world = result.snapshot) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundPlayer.release()
    }
}
