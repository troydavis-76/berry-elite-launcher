package com.example.bb10launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun BbPhoneIcon(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(w * 0.25f, h * 0.16f)
            lineTo(w * 0.39f, h * 0.16f)
            lineTo(w * 0.44f, h * 0.34f)
            lineTo(w * 0.35f, h * 0.43f)
            cubicTo(w * 0.41f, h * 0.56f, w * 0.46f, h * 0.61f, w * 0.58f, h * 0.66f)
            lineTo(w * 0.67f, h * 0.57f)
            lineTo(w * 0.84f, h * 0.62f)
            lineTo(w * 0.84f, h * 0.77f)
            cubicTo(w * 0.84f, h * 0.84f, w * 0.76f, h * 0.87f, w * 0.68f, h * 0.85f)
            cubicTo(w * 0.36f, h * 0.77f, w * 0.23f, h * 0.62f, w * 0.16f, h * 0.31f)
            cubicTo(w * 0.14f, h * 0.23f, w * 0.18f, h * 0.16f, w * 0.25f, h * 0.16f)
            close()
        }
        drawPath(path = path, color = color, style = stroke)
    }
}

@Composable
fun BbSearchIcon(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = w * 0.11f
        val radius = w * 0.28f
        val center = Offset(w * 0.43f, h * 0.43f)
        drawCircle(
            color = color,
            radius = radius,
            center = center,
            style = Stroke(width = strokeWidth)
        )
        drawLine(
            color = color,
            start = Offset(center.x + radius * 0.72f, center.y + radius * 0.72f),
            end = Offset(w * 0.86f, h * 0.86f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun BbCameraIcon(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = w * 0.095f
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.12f, h * 0.28f),
            size = Size(w * 0.76f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            style = Stroke(width = strokeWidth)
        )
        val topBump = Path().apply {
            moveTo(w * 0.33f, h * 0.28f)
            lineTo(w * 0.40f, h * 0.17f)
            lineTo(w * 0.60f, h * 0.17f)
            lineTo(w * 0.67f, h * 0.28f)
        }
        drawPath(
            path = topBump,
            color = color,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(
            color = color,
            radius = w * 0.14f,
            center = Offset(w * 0.5f, h * 0.55f),
            style = Stroke(width = strokeWidth)
        )
    }
}

@Composable
fun BbKeyboardIcon(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = w * 0.09f
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.08f, h * 0.24f),
            size = Size(w * 0.84f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.1f, w * 0.1f),
            style = Stroke(width = strokeWidth)
        )
        val keySize = Size(w * 0.09f, h * 0.09f)
        for (row in 0..1) {
            val y = h * (0.37f + row * 0.14f)
            for (col in 0..3) {
                val x = w * (0.20f + col * 0.17f)
                drawRect(color = color, topLeft = Offset(x, y), size = keySize)
            }
        }
        drawLine(
            color = color,
            start = Offset(w * 0.28f, h * 0.65f),
            end = Offset(w * 0.72f, h * 0.65f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun BbCloseIcon(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.15f
        drawLine(color, Offset(w * 0.22f, h * 0.22f), Offset(w * 0.78f, h * 0.78f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.78f, h * 0.22f), Offset(w * 0.22f, h * 0.78f), stroke, StrokeCap.Round)
    }
}

@Composable
fun BbSettingsIcon(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val stroke = w * 0.09f
        // Trois curseurs horizontaux, style réglages
        for (i in 0..2) {
            val y = w * (0.25f + i * 0.25f)
            drawLine(color, Offset(w * 0.12f, y), Offset(w * 0.88f, y), strokeWidth = stroke, cap = StrokeCap.Round)
            val kx = w * listOf(0.65f, 0.35f, 0.55f)[i]
            drawCircle(color = color, radius = w * 0.09f, center = Offset(kx, y))
        }
    }
}
