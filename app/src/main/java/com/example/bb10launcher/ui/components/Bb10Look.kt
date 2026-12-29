package com.example.bb10launcher.ui.components

import com.example.bb10launcher.Lang
import com.example.bb10launcher.tr
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Date

/** Hauteur de la barre du bas (dock et barre du Hub). */
val Bb10DockHeight = 56.dp

/** Hauteur de la fine barre heure + batterie. */
val Bb10TopBarHeight = 30.dp

// ---------- Fond violet dessiné par le launcher (le fond d'écran Android n'est pas modifié) ----------

private object BackdropCache {
    private var cached: ImageBitmap? = null

    @Synchronized
    fun get(w: Int, h: Int): ImageBitmap {
        cached?.let { if (it.width == w && it.height == h) return it }
        return render(w, h).asImageBitmap().also { cached = it }
    }

    private fun render(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        val fw = w.toFloat()
        val fh = h.toFloat()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
        paint.shader = RadialGradient(
            fw * 0.85f, fh * 0.35f, fh * 0.95f,
            intArrayOf(0xFFBB35D2.toInt(), 0xFF7D20A0.toInt(), 0xFF3D1159.toInt(), 0xFF170620.toInt()),
            floatArrayOf(0f, 0.32f, 0.66f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, fw, fh, paint)
        paint.shader = LinearGradient(
            0f, fh * 0.6f, 0f, fh, 0x00000000, 0xB0000000.toInt(), Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, fw, fh, paint)
        paint.shader = null
        paint.style = Paint.Style.STROKE
        fun arc(x0: Float, y0: Float, cx: Float, cy: Float, x1: Float, y1: Float, width: Float, color: Int) {
            paint.strokeWidth = width
            paint.color = color
            c.drawPath(android.graphics.Path().apply {
                moveTo(fw * x0, fh * y0)
                quadTo(fw * cx, fh * cy, fw * x1, fh * y1)
            }, paint)
        }
        arc(0f, 0.87f, 0.42f, 0.42f, 1f, 0.24f, 3f, 0x50F0B8FF)
        arc(0f, 0.92f, 0.46f, 0.50f, 1f, 0.30f, 2f, 0x40F0B8FF)
        arc(0.12f, 1f, 0.50f, 0.56f, 1f, 0.38f, 6f, 0x24F0B8FF)
        return bmp
    }
}

fun Modifier.bb10Backdrop(): Modifier = drawBehind {
    val w = size.width.toInt()
    val h = size.height.toInt()
    if (w > 0 && h > 0) drawImage(BackdropCache.get(w, h))
}

// ---------- Barre du haut : heure au centre, batterie à droite (la caméra est à gauche) ----------

@Composable
fun rememberClock(pattern: String): String {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(10_000L)
        }
    }
    return remember(now / 60_000L, pattern, Lang.code) { Lang.dateFormat(pattern).format(Date(now)) }
}

@Composable
fun Bb10TopBar(modifier: Modifier = Modifier, background: Color = Color.Transparent) {
    val time = rememberClock("HH:mm")
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(Bb10TopBarHeight)
            .background(background)
    ) {
        Text(text = time, color = Color.White, fontSize = 14.sp, modifier = Modifier.align(Alignment.Center))
        BatteryBadge(modifier = Modifier.align(Alignment.CenterEnd).padding(end = 14.dp))
    }
}

// ---------- Symboles génériques dessinés maison ----------

enum class Glyph { MENU, GRID, MAIL, MAIL_OPEN, CHAT, SMS, PHONE, BELL, CALENDAR, CAMERA, SEARCH, COMPOSE, MORE, HOME, STAR, GEAR }

@Composable
fun BbGlyph(glyph: Glyph, color: Color, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) { drawGlyph(glyph, color) }
}

private fun DrawScope.drawGlyph(glyph: Glyph, color: Color) {
    val w = size.width
    val shade = Color.Black.copy(alpha = 0.45f)
    fun path(vararg p: Float) = Path().apply {
        moveTo(w * p[0], w * p[1])
        for (i in 2 until p.size step 2) lineTo(w * p[i], w * p[i + 1])
    }
    val line = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (glyph) {
        Glyph.MENU -> listOf(0.24f, 0.5f, 0.76f).forEach {
            drawLine(color, Offset(w * 0.12f, w * it), Offset(w * 0.88f, w * it), w * 0.11f)
        }
        Glyph.GRID -> for (x in 0..1) for (y in 0..1) {
            drawRect(color, Offset(w * (0.12f + x * 0.42f), w * (0.12f + y * 0.42f)), Size(w * 0.34f, w * 0.34f))
        }
        Glyph.MAIL -> {
            drawRoundRect(color, Offset(w * 0.05f, w * 0.2f), Size(w * 0.9f, w * 0.62f), CornerRadius(w * 0.04f))
            drawPath(path(0.07f, 0.24f, 0.5f, 0.56f, 0.93f, 0.24f), shade, style = line)
        }
        Glyph.MAIL_OPEN -> {
            drawPath(path(0.05f, 0.4f, 0.5f, 0.1f, 0.95f, 0.4f, 0.95f, 0.84f, 0.05f, 0.84f), color)
            drawPath(path(0.07f, 0.43f, 0.5f, 0.68f, 0.93f, 0.43f), shade, style = line)
        }
        Glyph.CHAT -> {
            drawCircle(color, w * 0.38f, Offset(w * 0.5f, w * 0.45f))
            drawPath(path(0.2f, 0.62f, 0.14f, 0.93f, 0.48f, 0.8f), color)
        }
        Glyph.SMS -> {
            drawRoundRect(color, Offset(w * 0.06f, w * 0.14f), Size(w * 0.88f, w * 0.56f), CornerRadius(w * 0.05f))
            drawPath(path(0.2f, 0.66f, 0.2f, 0.92f, 0.46f, 0.66f), color)
        }
        Glyph.PHONE -> drawPath(
            Path().apply {
                moveTo(w * 0.10f, w * 0.16f)
                lineTo(w * 0.28f, w * 0.06f)
                lineTo(w * 0.44f, w * 0.28f)
                lineTo(w * 0.34f, w * 0.40f)
                quadraticTo(w * 0.44f, w * 0.60f, w * 0.60f, w * 0.68f)
                lineTo(w * 0.74f, w * 0.58f)
                lineTo(w * 0.95f, w * 0.75f)
                lineTo(w * 0.84f, w * 0.93f)
                quadraticTo(w * 0.52f, w * 0.96f, w * 0.28f, w * 0.68f)
                quadraticTo(w * 0.08f, w * 0.44f, w * 0.10f, w * 0.16f)
                close()
            },
            color
        )
        Glyph.BELL -> {
            drawPath(
                Path().apply {
                    moveTo(w * 0.2f, w * 0.66f)
                    lineTo(w * 0.2f, w * 0.42f)
                    cubicTo(w * 0.2f, w * 0.0f, w * 0.8f, w * 0.0f, w * 0.8f, w * 0.42f)
                    lineTo(w * 0.8f, w * 0.66f)
                    lineTo(w * 0.92f, w * 0.78f)
                    lineTo(w * 0.08f, w * 0.78f)
                    close()
                },
                color
            )
            drawCircle(color, w * 0.08f, Offset(w * 0.5f, w * 0.9f))
        }
        Glyph.CALENDAR -> {
            drawRoundRect(color, Offset(w * 0.1f, w * 0.12f), Size(w * 0.8f, w * 0.76f), CornerRadius(w * 0.06f))
            drawRect(shade, Offset(w * 0.1f, w * 0.16f), Size(w * 0.8f, w * 0.15f))
        }
        Glyph.CAMERA -> {
            drawPath(path(0.02f, 0.28f, 0.3f, 0.28f, 0.38f, 0.14f, 0.62f, 0.14f, 0.7f, 0.28f, 0.98f, 0.28f, 0.98f, 0.86f, 0.02f, 0.86f), color)
            drawCircle(Color.Black.copy(alpha = 0.55f), w * 0.19f, Offset(w * 0.5f, w * 0.56f))
        }
        Glyph.SEARCH -> {
            drawCircle(color, w * 0.29f, Offset(w * 0.42f, w * 0.42f), style = Stroke(w * 0.1f))
            drawLine(color, Offset(w * 0.64f, w * 0.64f), Offset(w * 0.9f, w * 0.9f), w * 0.12f, StrokeCap.Round)
        }
        Glyph.COMPOSE -> {
            drawPath(path(0.6f, 0.16f, 0.12f, 0.16f, 0.12f, 0.88f, 0.84f, 0.88f, 0.84f, 0.46f), color, style = line)
            drawLine(color, Offset(w * 0.46f, w * 0.56f), Offset(w * 0.9f, w * 0.12f), w * 0.11f, StrokeCap.Round)
        }
        Glyph.MORE -> listOf(0.2f, 0.5f, 0.8f).forEach { drawCircle(color, w * 0.085f, Offset(w * 0.5f, w * it)) }
        Glyph.HOME -> drawPath(
            path(0.5f, 0.1f, 0.95f, 0.5f, 0.82f, 0.5f, 0.82f, 0.88f, 0.6f, 0.88f, 0.6f, 0.62f, 0.4f, 0.62f, 0.4f, 0.88f, 0.18f, 0.88f, 0.18f, 0.5f, 0.05f, 0.5f),
            color
        )
        Glyph.STAR -> drawPath(
            path(0.5f, 0.06f, 0.62f, 0.38f, 0.96f, 0.4f, 0.69f, 0.61f, 0.78f, 0.94f, 0.5f, 0.75f, 0.22f, 0.94f, 0.31f, 0.61f, 0.04f, 0.4f, 0.38f, 0.38f),
            color
        )
        Glyph.GEAR -> listOf(0.25f to 0.66f, 0.5f to 0.34f, 0.75f to 0.56f).forEach { (y, x) ->
            drawLine(color, Offset(w * 0.1f, w * y), Offset(w * 0.9f, w * y), w * 0.08f, StrokeCap.Round)
            drawCircle(color, w * 0.11f, Offset(w * x, w * y))
        }
    }
}

/** Astérisque rouge « nouveau » en haut à droite d'une icône (dessin maison, liseré sombre pour rester visible). */
fun Modifier.newMark(visible: Boolean): Modifier = if (!visible) this else drawWithContent {
    drawContent()
    val arm = 5.dp.toPx()
    val center = Offset(size.width - 1.dp.toPx(), 2.dp.toPx())
    fun star(width: Float, length: Float, color: Color) = repeat(3) { i ->
        val a = Math.toRadians(90.0 + i * 60)
        val d = Offset((Math.cos(a) * length).toFloat(), (Math.sin(a) * length).toFloat())
        drawLine(color, center - d, center + d, width, StrokeCap.Round)
    }
    star(6.2.dp.toPx(), arm, Color(0xFF3A0508))
    star(3.8.dp.toPx(), arm, Color(0xFFFF2D2D))
}

// ---------- Barre du bas : téléphone, pages, appareil photo ----------

/** Un repère de page au centre du dock. */
data class DockMark(
    val description: String,
    val selected: Boolean,
    val glyph: Glyph? = null,
    val number: Int? = null,
    val onLongClick: (() -> Unit)? = null,
    val onClick: () -> Unit
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Bb10Dock(
    marks: List<DockMark>,
    onDialer: () -> Unit,
    onSearch: () -> Unit,
    onOptions: () -> Unit,
    onCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(Bb10DockHeight)
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))))
            .padding(horizontal = 8.dp)
    ) {
    // Écran étroit (moins de 360 dp) : boutons un peu plus serrés pour que tout tienne
    val buttonWidth = if (maxWidth >= 344.dp) 50.dp else (maxWidth * 0.14f).coerceAtLeast(40.dp)
    val marksRoom = maxWidth - buttonWidth * 4
    val markWidth = minOf(if (marks.size > 8) 24.dp else 36.dp, marksRoom / marks.size.coerceAtLeast(1))
    Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        DockButton(Glyph.PHONE, tr("Téléphone"), 27.dp, onDialer, buttonWidth)
        DockButton(Glyph.SEARCH, tr("Rechercher"), 19.dp, onSearch, buttonWidth)
        Row(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            marks.forEach { mark ->
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(markWidth)
                        .combinedClickable(
                            onClickLabel = mark.description,
                            onLongClick = mark.onLongClick,
                            onClick = mark.onClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val tint = if (mark.selected) Color.White else Color.White.copy(alpha = 0.6f)
                    when {
                        mark.glyph != null -> BbGlyph(mark.glyph, tint, if (mark.selected) 18.dp else 15.dp)
                        mark.selected -> Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            mark.number?.let {
                                Text(text = "$it", color = Color.Black, fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        else -> Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(tint))
                    }
                }
            }
        }
        DockButton(Glyph.GEAR, tr("Options"), 19.dp, onOptions, buttonWidth)
        DockButton(Glyph.CAMERA, tr("Appareil photo"), 28.dp, onCamera, buttonWidth)
    }
    }
}

@Composable
private fun DockButton(glyph: Glyph, label: String, size: Dp, onClick: () -> Unit, width: Dp = 50.dp) {
    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .clickable(onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { BbGlyph(glyph, Color.White, size) }
}
