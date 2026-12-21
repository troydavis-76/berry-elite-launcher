package com.example.bb10launcher

import android.app.Notification
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bb10launcher.ui.components.BbGlyph
import com.example.bb10launcher.ui.components.Glyph
import com.example.bb10launcher.ui.components.bb10Backdrop
import com.example.bb10launcher.ui.components.rememberClock
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val AnswerGreen = Color(0xFF18C463)
private val DeclineRed = Color(0xFFF23B30)
private val Bar = Color(0xFF2B2B2B)
private val Accent = Color(0xFFD08CF0)

/** Glisser au moins de ça puis relâcher décroche ou refuse. Le rond change de couleur dès que c'est bon. */
private val TriggerDistance = 44.dp

/** Écran d'appel entrant : le contact en grand, le rond à glisser en bas. */
@Composable
fun CallScreen(
    info: CallInfo,
    replies: List<String>,
    canSendSms: Boolean,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onSilence: () -> Unit,
    onReply: (String) -> Unit,
    onCustomReply: () -> Unit,
    onHide: () -> Unit
) {
    var showReplies by remember { mutableStateOf(false) }
    // Ce que dit l'appli Téléphone elle-même (SIM, appel indésirable…)
    val items by HubStore.items.collectAsStateWithLifecycle()
    val notice = items.firstOrNull { it.packageName == info.dialer && it.category == Notification.CATEGORY_CALL }
    val number = remember(info.number) { CallOverlay.displayNumber(info.number) }
    val title = info.name.ifEmpty { notice?.title.orEmpty() }.ifEmpty { number }.ifEmpty { tr("Numéro inconnu") }
    val detail = listOf(
        notice?.text?.takeIf { it.isNotBlank() } ?: tr("Appel entrant"),
        number.takeIf { it.isNotEmpty() && it != title }
    ).filterNotNull().joinToString("  ·  ")

    Box(modifier = Modifier.fillMaxSize().bb10Backdrop()) {
        info.photo?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.45f),
                    0.2f to Color.Transparent,
                    0.45f to Color.Transparent,
                    0.78f to Color.Black.copy(alpha = 0.88f),
                    1f to Color.Black
                )
            )
        )
        if (info.photo == null && !showReplies) {
            BbGlyph(
                Glyph.PHONE, Color.White.copy(alpha = 0.22f), 110.dp,
                Modifier.align(Alignment.TopCenter).padding(top = 90.dp)
            )
        }
        Text(
            text = rememberClock("HH:mm"),
            color = Color.White,
            fontSize = 17.sp,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp)
        )
        // Toujours une sortie vers l'écran de l'appli Téléphone
        Text(
            text = tr("Masquer"),
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 14.sp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .clickable(onClick = onHide)
                .padding(horizontal = 18.dp, vertical = 15.dp)
        )

        Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 22.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                if (showReplies) {
                    ReplyList(replies, Modifier.weight(1f), onReply, onCustomReply)
                } else {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = Color.White,
                            fontSize = 32.sp,
                            lineHeight = 37.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = detail,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (canSendSms && info.number.isNotEmpty()) {
                        RoundButton(tr("Répondre par message"), showReplies, { showReplies = !showReplies }) {
                            BbGlyph(Glyph.SMS, Color.White, 24.dp)
                        }
                    }
                    RoundButton(tr("Couper la sonnerie"), info.silenced, onSilence) { MutedNote() }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            CallSlider(info.busy, onAnswer, onDecline)
        }
    }
}

@Composable
private fun ReplyList(replies: List<String>, modifier: Modifier, onReply: (String) -> Unit, onCustom: () -> Unit) {
    val custom = tr("Message personnalisé…")
    Column(modifier = modifier.clip(RoundedCornerShape(4.dp)).background(Color(0xE6121212))) {
        Text(
            text = tr("Refuser et envoyer un message :"),
            color = Accent,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
        replies.forEach { reply -> ReplyRow(reply) { onReply(reply) } }
        ReplyRow(custom, onCustom)
    }
}

@Composable
private fun ReplyRow(text: String, onClick: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.25f)))
    Text(
        text = text,
        color = Color.White,
        fontSize = 17.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp)
    )
}

@Composable
private fun RoundButton(label: String, active: Boolean, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(if (active) Color(0xFF7B2AA8) else Color.Black.copy(alpha = 0.7f))
            .border(1.5.dp, if (active) Accent else Color.White.copy(alpha = 0.45f), CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) { icon() }
}

/** Note de musique barrée (dessin maison). */
@Composable
private fun MutedNote() {
    Canvas(modifier = Modifier.size(26.dp)) {
        val w = size.width
        fun line(x1: Float, y1: Float, x2: Float, y2: Float, t: Float, c: Color = Color.White) =
            drawLine(c, Offset(w * x1, w * y1), Offset(w * x2, w * y2), w * t, StrokeCap.Round)
        drawOval(Color.White, Offset(w * 0.12f, w * 0.66f), Size(w * 0.26f, w * 0.2f))
        drawOval(Color.White, Offset(w * 0.56f, w * 0.58f), Size(w * 0.26f, w * 0.2f))
        line(0.36f, 0.74f, 0.36f, 0.24f, 0.06f)
        line(0.80f, 0.66f, 0.80f, 0.16f, 0.06f)
        line(0.36f, 0.24f, 0.80f, 0.16f, 0.13f)
        line(0.1f, 0.96f, 0.94f, 0.06f, 0.14f, Color.Black)
        line(0.1f, 0.96f, 0.94f, 0.06f, 0.06f)
    }
}

/**
 * Le rond : à gauche décrocher, à droite refuser. Un simple appui ne fait rien (poche, sac).
 * Le geste peut partir de n'importe où sur la barre et dévier vers le haut ou le bas.
 */
@Composable
private fun CallSlider(busy: Boolean, onAnswer: () -> Unit, onDecline: () -> Unit) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val trigger = with(density) { TriggerDistance.toPx() }
    var x by remember { mutableFloatStateOf(0f) }
    val answer by rememberUpdatedState(onAnswer)
    val decline by rememberUpdatedState(onDecline)
    BoxWithConstraints(
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .height(84.dp)
            .clip(CircleShape)
            .background(Bar.copy(alpha = 0.92f))
            .pointerInput(busy) {
                if (busy) return@pointerInput
                val claimPx = 6.dp.toPx()
                val limit = size.width / 2 - 42.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var claimed = false
                    var released = false
                    var dx = 0f
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        dx = change.position.x - down.position.x
                        if (abs(dx) > claimPx) claimed = true
                        if (claimed) {
                            x = dx.coerceIn(-limit, limit)
                            change.consume()
                        }
                        if (!change.pressed) {
                            released = true
                            break
                        }
                    }
                    if (!claimed) return@awaitEachGesture
                    val done = released && abs(dx) > trigger
                    val end = if (!done) 0f else if (dx < 0) -limit else limit
                    // L'action n'attend pas l'animation
                    if (done) if (dx < 0) answer() else decline()
                    scope.launch { animate(x, end, animationSpec = tween(120)) { v, _ -> x = v } }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val reach = with(density) { (maxWidth / 2 - 42.dp).toPx() }
        val progress = (x / reach).coerceIn(-1f, 1f)
        val pulse by rememberInfiniteTransition(label = "chevrons").animateFloat(
            initialValue = 0f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(tween(1_300, easing = LinearEasing)),
            label = "chevrons"
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Teinte du côté visé
            val knob = size.width / 2 + x
            if (progress < 0) {
                drawRect(AnswerGreen.copy(alpha = -progress * 0.35f), size = Size(knob, size.height))
            } else if (progress > 0) {
                drawRect(DeclineRed.copy(alpha = progress * 0.35f), Offset(knob, 0f), Size(size.width - knob, size.height))
            }
            val stroke = 3.dp.toPx()
            val d = size.height - stroke
            val arc = Size(d, d)
            drawArc(AnswerGreen, 90f, 180f, false, Offset(stroke / 2, stroke / 2), arc, style = Stroke(stroke))
            drawArc(DeclineRed, -90f, 180f, false, Offset(size.width - d - stroke / 2, stroke / 2), arc, style = Stroke(stroke))
            if (abs(progress) < 0.05f) {
                val h = 7.dp.toPx()
                for (side in listOf(-1f, 1f)) for (i in 0..2) {
                    val near = 1f - abs(pulse - i - 0.5f).coerceIn(0f, 1f)
                    val cx = size.width / 2 + side * (52.dp.toPx() + i * 13.dp.toPx())
                    val color = (if (side < 0) AnswerGreen else DeclineRed).copy(alpha = 0.3f + 0.7f * near)
                    val chevron = Path().apply {
                        moveTo(cx, center.y - h)
                        lineTo(cx + side * h * 0.8f, center.y)
                        lineTo(cx, center.y + h)
                    }
                    drawPath(chevron, color, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
                }
            }
        }
        // Lecteur d'écran : ces deux icônes s'activent sans glisser
        val answerLabel = tr("Décrocher")
        val declineLabel = tr("Refuser")
        BbGlyph(
            Glyph.PHONE, AnswerGreen, 34.dp,
            Modifier.align(Alignment.CenterStart).padding(start = 28.dp).semantics {
                contentDescription = answerLabel
                onClick(answerLabel) { onAnswer(); true }
            }
        )
        BbGlyph(
            Glyph.PHONE, DeclineRed, 34.dp,
            Modifier.align(Alignment.CenterEnd).padding(end = 28.dp).rotate(135f).semantics {
                contentDescription = declineLabel
                onClick(declineLabel) { onDecline(); true }
            }
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(x.roundToInt(), 0) }
                .size(76.dp)
                .padding(5.dp)
                .border(3.dp, Color.White, CircleShape)
                .padding(7.dp)
                .clip(CircleShape)
                .background(
                    when {
                        x < -trigger -> AnswerGreen
                        x > trigger -> DeclineRed
                        else -> Color(0xFFBDBDBD)
                    }
                )
        )
    }
}
