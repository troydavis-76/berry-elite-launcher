package com.example.bb10launcher.ui.screens

import com.example.bb10launcher.Lang
import com.example.bb10launcher.tr
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bb10launcher.ui.components.BatteryBadge
import com.example.bb10launcher.ui.theme.BbBlue
import com.example.bb10launcher.ui.theme.BbHubRed
import com.example.bb10launcher.ui.theme.BbTextMuted
import com.example.bb10launcher.ui.theme.BbTextPrimary
import com.example.bb10launcher.ui.theme.BbTextSecondary
import kotlinx.coroutines.delay
import java.util.Date

@Composable
fun HomeScreen(
    hubUnreadCount: Int,
    onOpenDrawer: () -> Unit,
    onOpenHub: () -> Unit,
    onOpenSearch: () -> Unit,
    onSwipeDown: (() -> Unit)? = null,
    showBattery: Boolean = true,
    /** Rouge plus clair sur le fond violet, pour rester lisible. */
    hubLineColor: androidx.compose.ui.graphics.Color = BbHubRed.copy(alpha = 0.9f)
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val timeStr = remember(nowMillis / 60_000L, com.example.bb10launcher.Lang.code) {
        Lang.dateFormat("HH:mm").format(Date(nowMillis))
    }
    val dateStr = remember(nowMillis / 60_000L, com.example.bb10launcher.Lang.code) {
        Lang.dateFormat("EEEE d MMMM").format(Date(nowMillis)).uppercase(Lang.locale)
    }

    var dragY by remember { mutableFloatStateOf(0f) }
    val pulse = rememberInfiniteTransition(label = "drawerHint")
    val hintAlpha by pulse.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Reverse),
        label = "drawerHintAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            // Glisser vers le haut : toutes les applis
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragY = 0f },
                    onDragEnd = {
                        if (dragY < -120f) onOpenDrawer()
                        else if (dragY > 150f) onSwipeDown?.invoke()
                        dragY = 0f
                    },
                    onDragCancel = { dragY = 0f },
                    onVerticalDrag = { change, amount ->
                        change.consume()
                        dragY += amount
                    }
                )
            }
            .padding(horizontal = 24.dp, vertical = 14.dp)
    ) {
        if (showBattery) BatteryBadge(modifier = Modifier.align(Alignment.TopEnd))
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = timeStr,
                color = BbTextPrimary,
                fontSize = 72.sp,
                fontWeight = FontWeight.Thin,
                letterSpacing = (-2).sp,
                lineHeight = 76.sp
            )
            Text(
                text = dateStr,
                color = BbTextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(2.dp)
                    .background(BbBlue)
            )
            if (hubUnreadCount > 0) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = tr(if (hubUnreadCount > 1) "‹  %s non lus dans le Hub" else "‹  %s non lu dans le Hub", hubUnreadCount),
                    color = hubLineColor,
                    fontSize = 12.sp,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(2.dp))
                        .clickable(onClick = onOpenHub)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Column(
            modifier = Modifier.align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .alpha(hintAlpha)
                    .clip(RoundedCornerShape(2.dp))
                    .clickable(onClick = onOpenDrawer)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "︿", color = BbTextPrimary, fontSize = 16.sp)
                Text(
                    text = tr("TOUTES LES APPLIS"),
                    color = BbTextMuted,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp
                )
            }
            Text(
                text = if (com.example.bb10launcher.ui.components.hasHardwareKeyboard()) {
                    tr("Tapez au clavier pour rechercher")
                } else {
                    tr("Touchez ici pour rechercher")
                },
                color = BbTextMuted,
                fontSize = 11.sp,
                letterSpacing = 0.3.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(2.dp))
                    .clickable(onClick = onOpenSearch)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}
