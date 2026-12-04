package ru.shpargalka.grade8.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild
import ru.shpargalka.grade8.ui.theme.GraphiteCardBase

val YouStudyCardShape = RoundedCornerShape(22.dp)
val YouStudyCardSpacing = 8.dp

/**
 * Tactile Telegram/iOS-style press squish down to 0.97f with spring physics and subtle haptic tick.
 */
fun Modifier.squishClickable(
    enabled: Boolean = true,
    targetScale: Float = 0.97f,
    hapticOnClick: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) targetScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.74f,
            stiffness = 460f
        ),
        label = "squish_scale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled
        ) {
            if (hapticOnClick) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onClick()
        }
}

/**
 * Matte dark-graphite card with subtle Material You tint (surfaceContainerLow at 0.85f over #1C1C1F)
 * and springy tactile press squish when clickable.
 */
@Composable
fun GraphiteCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val haptic = LocalHapticFeedback.current
        val scale by animateFloatAsState(
            targetValue = if (pressed) 0.97f else 1f,
            animationSpec = spring(
                dampingRatio = 0.74f,
                stiffness = 460f
            ),
            label = "card_squish"
        )

        Card(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            interactionSource = interactionSource,
            shape = YouStudyCardShape,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(0.5.dp, borderColor),
            modifier = modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(YouStudyCardShape)
                .background(GraphiteCardBase)
        ) {
            content()
        }
    } else {
        Card(
            shape = YouStudyCardShape,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(0.5.dp, borderColor),
            modifier = modifier
                .clip(YouStudyCardShape)
                .background(GraphiteCardBase)
        ) {
            content()
        }
    }
}

/**
 * Frosted glass surface backed by Chris Banes' Haze live scroll blur:
 * alpha = 0.72f over deep graphite with a crisp 0.5.dp outlineVariant glass border.
 */
@Composable
fun FrostedGlassContainer(
    hazeState: HazeState,
    shape: Shape,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 22.dp,
    tintAlpha: Float = 0.72f,
    drawBorder: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val glassBaseColor = MaterialTheme.colorScheme.surfaceContainerLow
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
    val hazeStyle = remember(glassBaseColor, tintAlpha, blurRadius) {
        HazeStyle(
            backgroundColor = glassBaseColor,
            tint = HazeTint(glassBaseColor.copy(alpha = tintAlpha)),
            blurRadius = blurRadius,
            noiseFactor = 0.04f
        )
    }

    var finalModifier = modifier
        .clip(shape)
        .hazeChild(
            state = hazeState,
            style = hazeStyle
        )

    if (drawBorder) {
        finalModifier = finalModifier.border(
            width = 0.5.dp,
            color = borderColor,
            shape = shape
        )
    }

    if (onClick != null) {
        finalModifier = finalModifier.squishClickable(onClick = onClick)
    }

    Box(modifier = finalModifier, content = content)
}
