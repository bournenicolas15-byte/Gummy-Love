package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.game.GameEndReason
import com.example.game.GameEvent
import com.example.game.GameMode
import com.example.game.GameScreenState
import com.example.game.GameUiState
import com.example.game.GameViewModel
import com.example.ui.theme.LocalGummyPalette

@Composable
fun GummyLoveApp(
    viewModel: GameViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val palette = LocalGummyPalette.current

    // Trigger tactile haptics on game events
    LaunchedEffect(viewModel) {
        viewModel.hapticEvents.collect { event ->
            when (event) {
                GameEvent.HEART_COLLECTED, GameEvent.BOUNCED -> {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                GameEvent.GAME_OVER -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }
        }
    }

    // 60fps+ frame ticker while actively playing
    LaunchedEffect(uiState.screen) {
        if (uiState.screen is GameScreenState.Playing) {
            var lastNanos = 0L
            while (true) {
                withFrameNanos { frameNanos ->
                    if (lastNanos != 0L) {
                        viewModel.onFrameTick(frameNanos - lastNanos)
                    }
                    lastNanos = frameNanos
                }
            }
        }
    }

    // Back button behavior for all non-menu screens
    BackHandler(enabled = uiState.screen !is GameScreenState.Menu) {
        when (uiState.screen) {
            is GameScreenState.Playing -> viewModel.pauseGame()
            is GameScreenState.Paused -> viewModel.resumeGame()
            is GameScreenState.GameOver -> viewModel.returnToMenu()
            GameScreenState.Menu -> Unit
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.menuGradientTop,
                        palette.menuGradientMid,
                        palette.menuGradientBottom
                    )
                )
            )
    ) {
        val isWideScreen = maxWidth >= 600.dp

        if (isWideScreen) {
            // Canonical Supporting Pane layout for tablets, foldables, and ChromeOS
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArcadeStageContainer(
                    uiState = uiState,
                    isFramed = true,
                    onStartMode = viewModel::startGame,
                    onRestart = viewModel::restartGame,
                    onPause = viewModel::pauseGame,
                    onResume = viewModel::resumeGame,
                    onReturnToMenu = viewModel::returnToMenu,
                    onToggleSound = viewModel::toggleSound,
                    onToggleHaptics = viewModel::toggleHaptics,
                    onPointerMoved = viewModel::onPointerMoved,
                    onKeyNudge = viewModel::onKeyNudge,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .widthIn(min = 340.dp, max = 460.dp)
                        .fillMaxHeight()
                )

                ArcadeSupportingPane(
                    uiState = uiState,
                    onToggleSound = viewModel::toggleSound,
                    onToggleHaptics = viewModel::toggleHaptics,
                    modifier = Modifier
                        .widthIn(min = 240.dp, max = 320.dp)
                        .fillMaxHeight()
                )
            }
        } else {
            // Full-bleed edge-to-edge phone layout
            ArcadeStageContainer(
                uiState = uiState,
                isFramed = false,
                onStartMode = viewModel::startGame,
                onRestart = viewModel::restartGame,
                onPause = viewModel::pauseGame,
                onResume = viewModel::resumeGame,
                onReturnToMenu = viewModel::returnToMenu,
                onToggleSound = viewModel::toggleSound,
                onToggleHaptics = viewModel::toggleHaptics,
                onPointerMoved = viewModel::onPointerMoved,
                onKeyNudge = viewModel::onKeyNudge,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun ArcadeStageContainer(
    uiState: GameUiState,
    isFramed: Boolean,
    onStartMode: (GameMode) -> Unit,
    onRestart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onReturnToMenu: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onPointerMoved: (Float, Float) -> Unit,
    onKeyNudge: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var stageSize by remember { mutableStateOf(IntSize.Zero) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(uiState.screen) {
        if (uiState.screen is GameScreenState.Playing) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val containerShape = if (isFramed) RoundedCornerShape(30.dp) else RoundedCornerShape(0.dp)
    val frameModifier = if (isFramed) {
        modifier
            .shadow(18.dp, containerShape)
            .clip(containerShape)
            .border(5.dp, Color.White, containerShape)
    } else {
        modifier
    }

    Box(
        modifier = frameModifier
            .onSizeChanged { stageSize = it }
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (uiState.screen !is GameScreenState.Playing || keyEvent.type != KeyEventType.KeyDown) {
                    return@onPreviewKeyEvent false
                }
                when (keyEvent.key) {
                    Key.DirectionLeft, Key.A -> {
                        onKeyNudge(-35f, 0f); true
                    }
                    Key.DirectionRight, Key.D -> {
                        onKeyNudge(35f, 0f); true
                    }
                    Key.DirectionUp, Key.W -> {
                        onKeyNudge(0f, -35f); true
                    }
                    Key.DirectionDown, Key.S -> {
                        onKeyNudge(0f, 35f); true
                    }
                    else -> false
                }
            }
            .pointerInput(uiState.screen, stageSize) {
                if (uiState.screen is GameScreenState.Playing && stageSize.width > 0 && stageSize.height > 0) {
                    val transform = computeStageTransform(
                        stageSize.width.toFloat(),
                        stageSize.height.toFloat()
                    )
                    detectDragGestures(
                        onDragStart = { pos ->
                            val logical = transform.screenToLogical(pos.x, pos.y)
                            onPointerMoved(logical.x, logical.y)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val logical = transform.screenToLogical(change.position.x, change.position.y)
                            onPointerMoved(logical.x, logical.y)
                        }
                    )
                }
            }
            .pointerInput(uiState.screen, stageSize) {
                if (uiState.screen is GameScreenState.Playing && stageSize.width > 0 && stageSize.height > 0) {
                    val transform = computeStageTransform(
                        stageSize.width.toFloat(),
                        stageSize.height.toFloat()
                    )
                    detectTapGestures { pos ->
                        val logical = transform.screenToLogical(pos.x, pos.y)
                        onPointerMoved(logical.x, logical.y)
                    }
                }
            }
    ) {
        // Live Gameplay Canvas
        ArcadeGameCanvas(
            world = uiState.world,
            modifier = Modifier
                .fillMaxSize()
                .testTag("arcade_game_canvas")
        )

        // HUD during active play / pause
        val activeMode = when (val s = uiState.screen) {
            is GameScreenState.Playing -> s.mode
            is GameScreenState.Paused -> s.mode
            else -> null
        }
        if (activeMode != null) {
            GameplayHudBar(
                score = uiState.world.score,
                bestScore = uiState.bestFor(activeMode),
                modeLabel = modeShortTitle(activeMode),
                soundEnabled = uiState.soundEnabled,
                onToggleSound = onToggleSound,
                onPause = onPause,
                onMenu = onReturnToMenu,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .then(if (!isFramed) Modifier.statusBarsPadding() else Modifier.padding(top = 4.dp))
            )
        }

        // Main Menu Overlay
        AnimatedVisibility(
            visible = uiState.screen is GameScreenState.Menu,
            enter = fadeIn() + scaleIn(initialScale = 0.96f),
            exit = fadeOut() + scaleOut(targetScale = 1.03f)
        ) {
            MainMenuOverlay(
                uiState = uiState,
                applySystemInsets = !isFramed,
                onStartMode = onStartMode,
                onToggleSound = onToggleSound,
                onToggleHaptics = onToggleHaptics
            )
        }

        // Pause Overlay
        val pausedScreen = uiState.screen as? GameScreenState.Paused
        AnimatedVisibility(
            visible = pausedScreen != null,
            enter = fadeIn() + scaleIn(
                initialScale = 0.9f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
            ),
            exit = fadeOut()
        ) {
            PauseOverlay(
                onResume = onResume,
                onRestart = onRestart,
                onReturnToMenu = onReturnToMenu
            )
        }

        // Game Over Overlay
        val gameOverScreen = uiState.screen as? GameScreenState.GameOver
        AnimatedVisibility(
            visible = gameOverScreen != null,
            enter = fadeIn() + scaleIn(
                initialScale = 0.88f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
            ),
            exit = fadeOut()
        ) {
            if (gameOverScreen != null) {
                GameOverOverlay(
                    gameOver = gameOverScreen,
                    bestScore = uiState.bestFor(gameOverScreen.mode),
                    onPlayAgain = onRestart,
                    onMainMenu = onReturnToMenu
                )
            }
        }
    }
}

@Composable
private fun MainMenuOverlay(
    uiState: GameUiState,
    applySystemInsets: Boolean,
    onStartMode: (GameMode) -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit
) {
    val palette = LocalGummyPalette.current
    var idleTime by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    idleTime += ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                }
                lastNanos = now
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Generated pastel candy sky illustration
        Image(
            painter = painterResource(id = R.drawable.img_menu_sky_bg_1797537578246),
            contentDescription = stringResource(R.string.cd_menu_background),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle rosy arcade scrim for crisp text legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.scrimPink.copy(alpha = 0.56f),
                            palette.pinkBtnBottom.copy(alpha = 0.48f),
                            palette.scrimPink.copy(alpha = 0.68f)
                        )
                    )
                )
        )

        // Top-right sound & vibration settings with 48.dp touch targets
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .then(if (applySystemInsets) Modifier.statusBarsPadding() else Modifier)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onToggleSound,
                modifier = Modifier.testTag("menu_sound_toggle")
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.28f),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (uiState.soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                            contentDescription = stringResource(
                                if (uiState.soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off
                            ),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            IconButton(
                onClick = onToggleHaptics,
                modifier = Modifier.testTag("menu_haptics_toggle")
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.28f),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (uiState.hapticsEnabled) Icons.Filled.Vibration else Icons.Outlined.Vibration,
                            contentDescription = stringResource(
                                if (uiState.hapticsEnabled) R.string.cd_haptics_on else R.string.cd_haptics_off
                            ),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Scroll-safe centered main menu content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (applySystemInsets) {
                        Modifier
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    } else {
                        Modifier
                    }
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Animated Gummibär Mascot Medallion
            val mascotCd = stringResource(R.string.cd_gummy_mascot)
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.26f),
                border = BorderStroke(3.dp, Color.White),
                modifier = Modifier
                    .size(96.dp)
                    .semantics { contentDescription = mascotCd }
            ) {
                GummibarMascotPreview(
                    timeSec = idleTime,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            GummyTitleLogo()

            Spacer(modifier = Modifier.height(22.dp))

            Column(
                modifier = Modifier.widthIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CandyArcadeButton(
                    text = stringResource(R.string.mode_lucky_title),
                    subtitle = stringResource(R.string.mode_lucky_desc),
                    badgeText = if (uiState.bestLucky > 0) uiState.bestLucky.toString() else null,
                    leadingIcon = Icons.Filled.Favorite,
                    style = CandyButtonStyle.PINK,
                    testTag = "start_mode_lucky",
                    onClick = { onStartMode(GameMode.LUCKY) }
                )

                CandyArcadeButton(
                    text = stringResource(R.string.mode_heels_title),
                    subtitle = stringResource(R.string.mode_heels_desc),
                    badgeText = if (uiState.bestHeels > 0) uiState.bestHeels.toString() else null,
                    leadingIcon = Icons.Filled.RocketLaunch,
                    style = CandyButtonStyle.PINK,
                    testTag = "start_mode_heels",
                    onClick = { onStartMode(GameMode.HEELS) }
                )

                CandyArcadeButton(
                    text = stringResource(R.string.mode_flight_title),
                    subtitle = stringResource(R.string.mode_flight_desc),
                    badgeText = if (uiState.bestFlight > 0) uiState.bestFlight.toString() else null,
                    leadingIcon = Icons.Filled.Flight,
                    style = CandyButtonStyle.PINK,
                    testTag = "start_mode_flight",
                    onClick = { onStartMode(GameMode.FLIGHT) }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Black.copy(alpha = 0.28f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.TouchApp,
                        contentDescription = null,
                        tint = palette.sunnyYellow,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.controls_hint),
                        style = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun PauseOverlay(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onReturnToMenu: () -> Unit
) {
    val palette = LocalGummyPalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.scrimDark.copy(alpha = 0.72f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = palette.scrimPink.copy(alpha = 0.96f),
            border = BorderStroke(4.dp, Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 340.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.paused_title),
                    style = MaterialTheme.typography.displayMedium.copy(
                        color = palette.gummyLimeBright,
                        shadow = Shadow(
                            color = palette.gummyLimeDeep,
                            offset = Offset(3f, 4f),
                            blurRadius = 2f
                        )
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.paused_subtitle),
                    style = MaterialTheme.typography.bodyLarge.copy(color = Color.White)
                )
                Spacer(modifier = Modifier.height(22.dp))
                CandyArcadeButton(
                    text = stringResource(R.string.btn_resume),
                    leadingIcon = Icons.Filled.PlayArrow,
                    style = CandyButtonStyle.GREEN,
                    testTag = "pause_resume_button",
                    onClick = onResume
                )
                Spacer(modifier = Modifier.height(10.dp))
                CandyArcadeButton(
                    text = stringResource(R.string.btn_restart),
                    leadingIcon = Icons.Filled.Refresh,
                    style = CandyButtonStyle.PINK,
                    testTag = "pause_restart_button",
                    onClick = onRestart
                )
                Spacer(modifier = Modifier.height(10.dp))
                CandyArcadeButton(
                    text = stringResource(R.string.btn_main_menu),
                    leadingIcon = Icons.Outlined.Home,
                    style = CandyButtonStyle.PINK,
                    testTag = "pause_menu_button",
                    onClick = onReturnToMenu
                )
            }
        }
    }
}

@Composable
private fun GameOverOverlay(
    gameOver: GameScreenState.GameOver,
    bestScore: Int,
    onPlayAgain: () -> Unit,
    onMainMenu: () -> Unit
) {
    val palette = LocalGummyPalette.current
    val reasonText = when (gameOver.reason) {
        GameEndReason.HIT_ENEMY -> stringResource(R.string.gameover_reason_enemy)
        GameEndReason.FELL_DOWN -> stringResource(R.string.gameover_reason_fell)
        GameEndReason.MISSED_HEART -> stringResource(R.string.gameover_reason_missed_heart)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.scrimPink.copy(alpha = 0.88f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = palette.pinkBtnBottom.copy(alpha = 0.88f),
            border = BorderStroke(4.dp, Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 350.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.gameover_title),
                    style = MaterialTheme.typography.displayMedium.copy(
                        color = palette.gummyLimeBright,
                        shadow = Shadow(
                            color = palette.gummyLimeDeep,
                            offset = Offset(3f, 5f),
                            blurRadius = 3f
                        )
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = reasonText,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = Color.White.copy(alpha = 0.94f)
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Black.copy(alpha = 0.25f),
                    border = BorderStroke(2.dp, Color.White.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (gameOver.isNewBest) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.sunnyYellow
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEvents,
                                        contentDescription = null,
                                        tint = palette.heartDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.gameover_new_best),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = palette.heartDark
                                        )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = stringResource(R.string.cd_heart_icon),
                                tint = palette.heartRed,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = stringResource(R.string.gameover_hearts_collected, gameOver.score),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    color = palette.sunnyYellow,
                                    shadow = Shadow(
                                        color = palette.heartDark,
                                        offset = Offset(2f, 3f),
                                        blurRadius = 2f
                                    )
                                ),
                                modifier = Modifier.testTag("gameover_score_text")
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.best_score_format, maxOf(bestScore, gameOver.score)),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                CandyArcadeButton(
                    text = stringResource(R.string.btn_play_again),
                    leadingIcon = Icons.Filled.Refresh,
                    style = CandyButtonStyle.GREEN,
                    testTag = "gameover_play_again_button",
                    onClick = onPlayAgain
                )

                Spacer(modifier = Modifier.height(10.dp))

                CandyArcadeButton(
                    text = stringResource(R.string.btn_main_menu),
                    leadingIcon = Icons.Outlined.Home,
                    style = CandyButtonStyle.PINK,
                    testTag = "gameover_main_menu_button",
                    onClick = onMainMenu
                )
            }
        }
    }
}

@Composable
private fun ArcadeSupportingPane(
    uiState: GameUiState,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGummyPalette.current
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
        ),
        border = BorderStroke(3.dp, Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.side_panel_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = stringResource(R.string.cd_trophy_icon),
                        tint = palette.pinkBtnBottom,
                        modifier = Modifier.size(28.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.side_panel_total_best),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = uiState.totalBestHearts.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.pinkBtnBottom
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ScoreRow(stringResource(R.string.mode_lucky_short), uiState.bestLucky)
                ScoreRow(stringResource(R.string.mode_heels_short), uiState.bestHeels)
                ScoreRow(stringResource(R.string.mode_flight_short), uiState.bestFlight)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.primaryContainer)

            Text(
                text = stringResource(R.string.side_panel_how_to_play),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.controls_hint_tablet),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier.testTag("panel_sound_toggle")
                ) {
                    Icon(
                        imageVector = if (uiState.soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                        contentDescription = stringResource(
                            if (uiState.soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off
                        ),
                        tint = palette.pinkBtnBottom,
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(
                    onClick = onToggleHaptics,
                    modifier = Modifier.testTag("panel_haptics_toggle")
                ) {
                    Icon(
                        imageVector = if (uiState.hapticsEnabled) Icons.Filled.Vibration else Icons.Outlined.Vibration,
                        contentDescription = stringResource(
                            if (uiState.hapticsEnabled) R.string.cd_haptics_on else R.string.cd_haptics_off
                        ),
                        tint = palette.pinkBtnBottom,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreRow(label: String, best: Int) {
    val palette = LocalGummyPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = palette.heartRed,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = best.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = palette.pinkBtnBottom
            )
        }
    }
}

@Composable
private fun modeShortTitle(mode: GameMode): String = when (mode) {
    GameMode.LUCKY -> stringResource(R.string.mode_lucky_short)
    GameMode.HEELS -> stringResource(R.string.mode_heels_short)
    GameMode.FLIGHT -> stringResource(R.string.mode_flight_short)
}
