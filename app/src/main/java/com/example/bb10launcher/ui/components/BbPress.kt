package com.example.bb10launcher.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/** Léger enfoncement avec rebond quand on appuie sur une carte ou une icône. */
@Composable
fun Modifier.bbPressEffect(interactionSource: MutableInteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    if (!com.example.bb10launcher.data.BbUiFlags.pressBounce) return this
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bbPressScale"
    )
    val dim by animateFloatAsState(
        targetValue = if (pressed) 0.78f else 1f,
        label = "bbPressDim"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        alpha = dim
    }
}
