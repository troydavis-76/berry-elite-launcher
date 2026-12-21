package com.example.bb10launcher

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bb10launcher.data.AppRepository
import com.example.bb10launcher.ui.screens.openHubItem
import com.example.bb10launcher.ui.theme.Bb10launcherTheme
import com.example.bb10launcher.ui.theme.BbBackground
import com.example.bb10launcher.ui.theme.BbBackgroundTop
import com.example.bb10launcher.ui.theme.BbBlack
import com.example.bb10launcher.ui.theme.BbBlue
import com.example.bb10launcher.ui.theme.BbHubRed
import com.example.bb10launcher.ui.theme.BbSurface
import com.example.bb10launcher.ui.theme.BbTextMuted
import com.example.bb10launcher.ui.theme.BbTextPrimary
import com.example.bb10launcher.ui.theme.BbTextSecondary
import com.example.bb10launcher.ui.components.BbGlyph
import com.example.bb10launcher.ui.components.Glyph
import com.example.bb10launcher.ui.components.bb10Backdrop
import com.example.bb10launcher.ui.components.newMark
import com.example.bb10launcher.ui.components.rememberClock
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Date

/** Contenu de l'écran de verrouillage style BB10 (affiché par LockOverlayService). */
@Composable
internal fun WakeScreen(
    wakeTick: Int,
    clockVertical: Int,
    clockHorizontal: Int,
    swipeToClear: Boolean,
    bb10Look: Boolean,
    purple: Boolean,
    newMark: Boolean,
    onUnlock: () -> Unit,
    onOpenGroup: (UnreadGroup) -> Unit,
    onCamera: () -> Unit
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(wakeTick) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(5_000L)
        }
    }
    val timeStr = remember(nowMillis / 60_000L, com.example.bb10launcher.Lang.code) {
        Lang.dateFormat("HH:mm").format(Date(nowMillis))
    }
    val dateStr = remember(nowMillis / 60_000L, com.example.bb10launcher.Lang.code) {
        Lang.dateFormat("EEEE d MMMM").format(Date(nowMillis)).uppercase(Lang.locale)
    }

    val items by HubStore.items.collectAsStateWithLifecycle()
    val readKeys by HubStore.readKeys.collectAsStateWithLifecycle()
    val mutedIds = com.example.bb10launcher.data.HubExtras.muted.value
    val groups = remember(items, readKeys, mutedIds, Lang.code) {
        groupUnread(
            com.example.bb10launcher.data.HubExtras.filterForHub(items, false)
                .filter { !it.isOngoing && it.key !in readKeys }
        )
    }

    val pendingClear by HubStore.pendingClear.collectAsStateWithLifecycle()

    var dragY by remember { mutableFloatStateOf(0f) }
    val pulse = rememberInfiniteTransition(label = "hint")
    val hintAlpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "hintAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (bb10Look && purple) {
                    Modifier.bb10Backdrop()
                } else {
                    Modifier.background(
                        Brush.verticalGradient(
                            0f to BbBackgroundTop,
                            0.4f to BbBackground,
                            1f to BbBlack
                        )
                    )
                }
            )
            .pointerInput(Unit) {
                val claimPx = 14.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var claimed = false
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        // Une ligne d'appli a pris le geste (glissement sur le côté)
                        if (!claimed && change.positionChanged() && change.isConsumed) break
                        val total = change.position - down.position
                        if (!claimed && kotlin.math.abs(total.y) > claimPx &&
                            kotlin.math.abs(total.y) > kotlin.math.abs(total.x) * 1.2f
                        ) claimed = true
                        if (claimed) {
                            dragY = total.y.coerceAtMost(0f)
                            change.consume()
                        }
                        if (!change.pressed) {
                            if (claimed && dragY < -size.height * 0.12f) onUnlock()
                            break
                        }
                    }
                    dragY = 0f
                }
            }
            .navigationBarsPadding()
    ) {
        com.example.bb10launcher.ui.components.BatteryBadge(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 18.dp, end = 22.dp)
        )
        if (bb10Look) {
            CountersAndClock(
                items = groups.flatMap { it.items },
                wakeTick = wakeTick,
                newMark = newMark,
                time = timeStr,
                clockVertical = clockVertical,
                clockHorizontal = clockHorizontal,
                swipeToClear = swipeToClear,
                onOpenGroup = onOpenGroup,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = dragY * 0.5f
                        alpha = 1f + (dragY / 900f).coerceIn(-0.6f, 0f)
                    }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = dragY * 0.5f
                        alpha = 1f + (dragY / 900f).coerceIn(-0.6f, 0f)
                    }
                    .padding(start = 22.dp, end = 22.dp, top = 64.dp, bottom = 70.dp),
                verticalArrangement = when (clockVertical) {
                    0 -> Arrangement.Top
                    2 -> Arrangement.Bottom
                    else -> Arrangement.Center
                },
                horizontalAlignment = when (clockHorizontal) {
                    0 -> Alignment.Start
                    2 -> Alignment.End
                    else -> Alignment.CenterHorizontally
                }
            ) {
                Text(
                    text = timeStr,
                    color = BbTextPrimary,
                    fontSize = 84.sp,
                    fontWeight = FontWeight.Thin,
                    letterSpacing = (-3).sp,
                    lineHeight = 88.sp
                )
                Text(
                    text = dateStr,
                    color = BbTextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.height(28.dp))

                if (groups.isNotEmpty()) {
                    val total = groups.sumOf { it.count }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(14.dp)
                                .background(BbHubRed)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr(if (total > 1) "%s NON LUS" else "%s NON LU", total),
                            color = BbTextSecondary,
                            fontSize = 11.sp,
                            letterSpacing = 2.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    // Une ligne par appli : 5 au plus pour rester au-dessus du bas de l'écran
                    val shown = if (groups.size > MAX_ROWS) groups.take(MAX_ROWS - 1) else groups
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        shown.forEach { group ->
                            androidx.compose.runtime.key(group.packageName) {
                                GroupRow(group, swipeToClear, onOpen = { onOpenGroup(group) })
                            }
                        }
                    }
                    val hidden = groups.size - shown.size
                    if (hidden > 0) {
                        Text(
                            text = tr("+ %s autres applis", hidden),
                            color = BbTextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(start = 4.dp, top = 8.dp)
                        )
                    }
                }
            }
        }

        if (pendingClear.isNotEmpty()) {
            UndoBar(
                cleared = pendingClear,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 22.dp, end = 22.dp, bottom = 18.dp)
            )
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
                    .alpha(hintAlpha),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "︿", color = BbTextPrimary, fontSize = 18.sp)
                Text(
                    text = if (bb10Look) tr("Empreinte, ou glisser vers le haut") else tr("EMPREINTE, OU GLISSEZ VERS LE HAUT"),
                    color = BbTextSecondary,
                    fontSize = if (bb10Look) 13.sp else 10.sp,
                    letterSpacing = if (bb10Look) 0.sp else 2.sp
                )
            }
            if (bb10Look) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp, bottom = 10.dp)
                        .size(60.dp)
                        .clickable(onClickLabel = tr("Appareil photo"), onClick = onCamera),
                    contentAlignment = Alignment.Center
                ) { BbGlyph(Glyph.CAMERA, Color.White, 32.dp) }
            }
        }
    }
}

/** Style BB10 : compteurs à gauche (toucher : les applis concernées ; glisser : effacer), grosse heure à côté. */
@Composable
private fun CountersAndClock(
    items: List<HubItem>,
    wakeTick: Int,
    newMark: Boolean,
    time: String,
    clockVertical: Int,
    clockHorizontal: Int,
    swipeToClear: Boolean,
    onOpenGroup: (UnreadGroup) -> Unit,
    modifier: Modifier
) {
    val kinds = remember(items) { groupByKind(items) }
    // Refermé à chaque allumage
    var openKind by remember(wakeTick) { androidx.compose.runtime.mutableStateOf<HubKind?>(null) }
    val open = kinds.firstOrNull { it.kind == openKind }
    val date = rememberClock("EEE d MMM")
    Box(modifier = modifier) {
        // Commence sous la caméra selfie
        Column(
            modifier = Modifier.width(84.dp).padding(top = 84.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            kinds.forEach { g ->
                androidx.compose.runtime.key(g.kind) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .swipeToClear(swipeToClear, g.items)
                            .background(if (open?.kind == g.kind) Color.White.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable(onClickLabel = g.kind.label) { openKind = if (openKind == g.kind) null else g.kind }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        BbGlyph(g.kind.glyph, Color.White, 29.dp, Modifier.newMark(newMark))
                        Text(text = "${g.count}", color = Color.White, fontSize = 15.sp)
                    }
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Centré sur tout l'écran ; à gauche, l'heure se décale pour laisser la place aux compteurs
                .padding(start = if (clockHorizontal == 0) 96.dp else 22.dp, end = 22.dp, top = 70.dp, bottom = 70.dp),
            verticalArrangement = when (clockVertical) {
                0 -> Arrangement.Top
                2 -> Arrangement.Bottom
                else -> Arrangement.Center
            },
            horizontalAlignment = when (clockHorizontal) {
                0 -> Alignment.Start
                2 -> Alignment.End
                else -> Alignment.CenterHorizontally
            }
        ) {
            Text(
                text = time,
                color = Color.White,
                fontSize = if (open == null) 108.sp else 56.sp,
                lineHeight = if (open == null) 114.sp else 60.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-3).sp,
                maxLines = 1
            )
            Text(text = date, color = Color.White, fontSize = if (open == null) 24.sp else 16.sp, fontWeight = FontWeight.Light)
            if (open != null) {
                val rows = remember(open, Lang.code) { groupUnread(open.items) }
                Spacer(modifier = Modifier.height(14.dp))
                Column(
                    modifier = Modifier.padding(start = if (clockHorizontal == 0) 0.dp else 74.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    val shown = if (rows.size > MAX_ROWS) rows.take(MAX_ROWS - 1) else rows
                    shown.forEach { group ->
                        androidx.compose.runtime.key(group.packageName) {
                            GroupRow(group, swipeToClear, onOpen = { onOpenGroup(group) })
                        }
                    }
                    if (rows.size > shown.size) {
                        Text(text = tr("+ %s autres applis", rows.size - shown.size), color = Color.White, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

/** Glisser sur le côté efface ces notifications (avec « Annuler ») ; le glissement vertical reste au parent. */
private fun Modifier.swipeToClear(enabled: Boolean, items: List<HubItem>): Modifier = composed {
    var offsetX by remember { mutableFloatStateOf(0f) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val currentItems by androidx.compose.runtime.rememberUpdatedState(items)
    var width by remember { mutableFloatStateOf(1f) }
    this
        .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            val claimPx = 6.dp.toPx()
            val clearPx = 24.dp.toPx()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var claimed = false
                var dx = 0f
                var released = false
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    val total = change.position - down.position
                    dx = total.x
                    if (!claimed && kotlin.math.abs(dx) > claimPx &&
                        kotlin.math.abs(dx) > kotlin.math.abs(total.y) * 0.8f
                    ) claimed = true
                    if (claimed) {
                        offsetX = dx
                        change.consume()
                    }
                    if (!change.pressed) {
                        released = true
                        break
                    }
                }
                if (!claimed) return@awaitEachGesture
                val clear = released && kotlin.math.abs(dx) > clearPx
                // Seulement ce qui était affiché au moment du geste
                val target = currentItems
                scope.launch {
                    try {
                        val end = if (!clear) 0f else if (dx > 0) width * 1.1f else -width * 1.1f
                        androidx.compose.animation.core.animate(offsetX, end, animationSpec = tween(140)) { v, _ ->
                            offsetX = v
                        }
                    } finally {
                        // L'effacement ne dépend pas de l'animation
                        if (clear) HubStore.clearItems(target)
                        offsetX = 0f
                    }
                }
            }
        }
        .graphicsLayer {
            translationX = offsetX
            alpha = 1f - (kotlin.math.abs(offsetX) / width).coerceIn(0f, 1f) * 0.7f
        }
}

/** Ligne d'une appli. Glissée sur le côté, elle efface ses notifications ; le glissement vertical reste au parent. */
@Composable
private fun GroupRow(group: UnreadGroup, swipeToClear: Boolean, onOpen: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .swipeToClear(swipeToClear, group.items)
            .clip(RoundedCornerShape(2.dp))
            .background(BbSurface.copy(alpha = 0.75f))
            .clickable { onOpen() }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(30.dp)
                .background(BbBlue)
        )
        Spacer(modifier = Modifier.width(10.dp))
        PackageIcon(group.packageName, Modifier.size(32.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = group.appLabel,
            color = BbTextPrimary,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = group.countLabel, color = BbBlue, fontSize = 14.sp, maxLines = 1)
    }
}

@Composable
private fun UndoBar(cleared: List<HubItem>, modifier: Modifier) {
    val apps = cleared.map { it.appLabel }.distinct()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(2.dp))
            .background(BbSurface)
            .padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (apps.size == 1) tr("%s : effacé", apps.first()) else tr("Notifications effacées"),
            color = BbTextPrimary,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = tr("ANNULER"),
            color = BbBlue,
            fontSize = 13.sp,
            letterSpacing = 1.sp,
            modifier = Modifier
                .clickable { HubStore.undoClearAll() }
                .padding(horizontal = 18.dp, vertical = 12.dp)
        )
    }
}

/** Icône de l'appli, chargée hors du fil principal et gardée en mémoire entre deux allumages. */
@Composable
internal fun PackageIcon(packageName: String, modifier: Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val icon by androidx.compose.runtime.produceState(lockIconCache[packageName], packageName) {
        if (value == null) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    context.packageManager.getApplicationIcon(packageName)
                        .toBitmap(96, 96)
                        .asImageBitmap()
                        .also { lockIconCache[packageName] = it }
                } catch (_: Exception) {
                    null
                }
            }
        }
    }
    Box(modifier = modifier) {
        icon?.let {
            androidx.compose.foundation.Image(
                bitmap = it,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(7.dp))
            )
        }
    }
}

private val lockIconCache =
    java.util.concurrent.ConcurrentHashMap<String, androidx.compose.ui.graphics.ImageBitmap>()

private const val MAX_ROWS = 5

/** Les non lus d'une appli, regroupés sur une seule ligne : « Thunderbird · 4 mails ». */
internal data class UnreadGroup(
    val packageName: String,
    val appLabel: String,
    val items: List<HubItem>,
    val count: Int,
    val countLabel: String
)

private val MAIL_PACKAGES = setOf(
    "net.thunderbird.android",
    "com.fsck.k9",
    "com.google.android.gm",
    "com.microsoft.office.outlook"
)

internal fun HubItem.isMail() =
    category == android.app.Notification.CATEGORY_EMAIL || packageName in MAIL_PACKAGES

internal fun HubItem.isChat() =
    !isMail() && (category == android.app.Notification.CATEGORY_MESSAGE || replyAction != null)

/** Nombre de messages reçus depuis votre dernière réponse ; 1 pour un mail ou une notification simple. */
internal fun HubItem.unreadCount(): Int =
    if (isChat() && messages.isNotEmpty()) messages.takeLastWhile { !isOwnMessage(it) }.size else 1

internal fun groupUnread(unread: List<HubItem>): List<UnreadGroup> =
    unread.groupBy { it.packageName }
        .mapNotNull { (pkg, list) ->
            val count = list.sumOf { it.unreadCount() }
            if (count == 0) return@mapNotNull null
            val noun = when {
                list.all { it.isMail() } -> if (count > 1) "%s mails" else "%s mail"
                list.all { it.isChat() } -> if (count > 1) "%s messages" else "%s message"
                else -> if (count > 1) "%s notifications" else "%s notification"
            }
            UnreadGroup(
                packageName = pkg,
                appLabel = list.first().appLabel,
                items = list.sortedByDescending { it.timestamp },
                count = count,
                countLabel = tr(noun, count)
            )
        }
        .sortedByDescending { it.items.first().timestamp }
