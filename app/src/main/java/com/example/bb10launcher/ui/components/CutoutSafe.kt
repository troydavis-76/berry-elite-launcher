package com.example.bb10launcher.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp

/**
 * L'écran reste en pleine hauteur (le fond passe derrière la caméra) ;
 * seul l'élément qui porte ce modificateur (un en-tête) s'écarte de la caméra selfie :
 * sur le côté si la caméra est à gauche ou à droite, en dessous si elle est au centre.
 */
fun Modifier.cutoutSafe(): Modifier = composed {
    val view = LocalView.current
    val density = LocalDensity.current
    val cutoutTop = WindowInsets.displayCutout.getTop(density)
    var rect by remember { mutableStateOf<android.graphics.Rect?>(null) }
    LaunchedEffect(cutoutTop) {
        withFrameNanos { }
        rect = view.rootWindowInsets?.displayCutout?.boundingRects
            ?.filter { it.top <= 10 }
            ?.minByOrNull { it.top }
    }
    val r = rect ?: return@composed this
    val width = view.rootView.width.takeIf { it > 0 } ?: view.resources.displayMetrics.widthPixels
    with(density) {
        val margin = 6.dp
        when {
            r.right < width * 0.4f -> this@composed.padding(start = r.right.toDp() + margin)
            r.left > width * 0.6f -> this@composed.padding(end = (width - r.left).toDp() + margin)
            else -> this@composed.padding(top = r.bottom.toDp())
        }
    }
}
