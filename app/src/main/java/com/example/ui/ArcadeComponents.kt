package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalGummyPalette

enum class CandyButtonStyle {
    PINK,
    GREEN
}

@Composable
fun CandyArcadeButton(
    text: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badgeText: String? = null,
    leadingIcon: ImageVector? = null,
    style: CandyButtonStyle = CandyButtonStyle.PINK
) {
    val palette = LocalGummyPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressOffset by animateDpAsState(
        targetValue = if (isPressed) 4.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "candy_btn_press"
    )

    val topColor = if (style == CandyButtonStyle.GREEN) palette.greenBtnTop else palette.pinkBtnTop
    val bottomColor = if (style == CandyButtonStyle.GREEN) palette.greenBtnBottom else palette.pinkBtnBottom
    val shadowColor = if (style == CandyButtonStyle.GREEN) palette.greenBtnShadow else palette.pinkBtnShadow
    val pillShape = RoundedCornerShape(30.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .padding(bottom = 5.dp)
    ) {
        // Chunky 3D candy shadow lip
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = 5.dp)
                .clip(pillShape)
                .background(shadowColor)
        )
        // Main tactile candy button surface
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .offset(y = pressOffset)
                .clip(pillShape)
                .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
                .border(width = 3.dp, color = Color.White, shape = pillShape)
                .testTag(testTag)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = Color.White),
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(horizontal = 18.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (leadingIcon == null && subtitle == null && badgeText == null) {
                        Arrangement.Center
                    } else {
                        Arrangement.Start
                    }
                ) {
                    if (leadingIcon != null) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.24f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = leadingIcon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Column(
                        horizontalAlignment = if (leadingIcon == null && subtitle == null && badgeText == null) {
                            Alignment.CenterHorizontally
                        } else {
                            Alignment.Start
                        }
                    ) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                shadow = Shadow(
                                    color = shadowColor.copy(alpha = 0.85f),
                                    offset = Offset(1.5f, 2.5f),
                                    blurRadius = 2f
                                )
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color.White.copy(alpha = 0.92f)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (badgeText != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = stringResource(R.string.cd_trophy_icon),
                                tint = palette.sunnyYellow,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelMedium.copy(color = Color.White)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GummyTitleLogo(
    modifier: Modifier = Modifier
) {
    val palette = LocalGummyPalette.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.26f),
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f))
        ) {
            Text(
                text = stringResource(R.string.badge_lost_media),
                style = MaterialTheme.typography.labelMedium.copy(
                    color = Color.White,
                    letterSpacing = 0.8.sp
                ),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.title_gummibar),
            style = MaterialTheme.typography.displayLarge.copy(
                color = palette.gummyLimeBright,
                shadow = Shadow(
                    color = palette.gummyLimeDeep,
                    offset = Offset(4f, 6f),
                    blurRadius = 3f
                )
            ),
            textAlign = TextAlign.Center
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = palette.heartRed,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = stringResource(R.string.subtitle_i_love_you),
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = palette.sunnyYellow,
                    shadow = Shadow(
                        color = palette.heartDark,
                        offset = Offset(3f, 4f),
                        blurRadius = 2f
                    )
                ),
                textAlign = TextAlign.Center
            )
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = palette.heartRed,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun GameplayHudBar(
    score: Int,
    bestScore: Int,
    modeLabel: String,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onPause: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGummyPalette.current
    val popScale = remember { Animatable(1f) }
    LaunchedEffect(score) {
        if (score > 0) {
            popScale.snapTo(1.22f)
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Heart Score Pill
        Surface(
            shape = RoundedCornerShape(50),
            color = palette.scrimDark.copy(alpha = 0.72f),
            border = BorderStroke(2.dp, Color.White.copy(alpha = 0.85f)),
            modifier = Modifier
                .scale(popScale.value)
                .testTag("hud_score_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = stringResource(R.string.cd_heart_icon),
                    tint = palette.heartRed,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.hud_score_format, score),
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        // Mode & Best center badge
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = modeLabel,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = Color.White,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.55f),
                        offset = Offset(1.5f, 2f),
                        blurRadius = 3f
                    )
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (bestScore > 0) {
                Text(
                    text = stringResource(R.string.hud_best_short, bestScore),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = palette.sunnyYellow,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.6f),
                            offset = Offset(1f, 1.5f),
                            blurRadius = 2f
                        )
                    )
                )
            }
        }

        // Action icons with full 48.dp touch targets
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onToggleSound,
                modifier = Modifier.testTag("hud_sound_button")
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.scrimDark.copy(alpha = 0.65f),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                            contentDescription = stringResource(
                                if (soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off
                            ),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            IconButton(
                onClick = onPause,
                modifier = Modifier.testTag("hud_pause_button")
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.pinkBtnTop,
                    border = BorderStroke(2.dp, Color.White),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = stringResource(R.string.cd_pause_game),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            IconButton(
                onClick = onMenu,
                modifier = Modifier.testTag("hud_menu_button")
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.pinkBtnBottom,
                    border = BorderStroke(2.dp, Color.White),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Home,
                            contentDescription = stringResource(R.string.cd_return_menu),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
