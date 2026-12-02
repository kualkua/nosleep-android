package com.example.nosleep

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check

/** Базовый экран: прокручиваемое содержимое и закреплённая внизу область кнопок. */
@Composable
fun Page(
    bg: Color = C.bg,
    bottom: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(bg)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp)
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = 20.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
        if (bottom != null) {
            Column(
                Modifier.padding(top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = bottom,
            )
        }
    }
}

@Composable
fun H1(text: String) {
    Text(text, color = C.text, fontSize = 30.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp)
}

@Composable
fun Body(text: String, color: Color = C.muted) {
    Text(text, color = color, fontSize = 16.sp, lineHeight = 23.sp)
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    container: Color = C.green,
    content: Color = C.onGreen,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
    ) {
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun OutlineButton(text: String, onClick: () -> Unit, color: Color = C.muted) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, C.border),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

/** Карточка с рамкой. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    bg: Color = C.surface,
    border: Color = C.border,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
fun CheckRow(text: String, color: Color = C.green, icon: ImageVector = Icons.Default.Check) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(text, color = C.text, fontSize = 15.sp, lineHeight = 20.sp)
    }
}

/** Контур лица для наведения камеры. */
@Composable
fun FaceGuide(modifier: Modifier = Modifier, color: Color = C.green) {
    Canvas(modifier) {
        val dash = PathEffect.dashPathEffect(floatArrayOf(24f, 24f))
        drawOval(color, style = Stroke(width = 3.dp.toPx(), pathEffect = dash))
        val ey = size.height * 0.42f
        val ew = size.width * 0.17f
        for (cx in listOf(size.width * 0.33f, size.width * 0.67f)) {
            val p = Path().apply {
                moveTo(cx - ew, ey)
                quadraticBezierTo(cx, ey - ew * 0.8f, cx + ew, ey)
                quadraticBezierTo(cx, ey + ew * 0.8f, cx - ew, ey)
                close()
            }
            drawPath(p, color, style = Stroke(width = 3.dp.toPx(), join = StrokeJoin.Round))
        }
    }
}

/** Иллюстрация глаза на экране приветствия. */
@Composable
fun EyeArt(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val cx = size.width / 2
        val cy = size.height / 2
        val ew = size.width * 0.34f
        val eh = size.height * 0.32f
        val stroke = 5.dp.toPx()
        val p = Path().apply {
            moveTo(cx - ew, cy)
            quadraticBezierTo(cx, cy - eh * 2f, cx + ew, cy)
            quadraticBezierTo(cx, cy + eh * 2f, cx - ew, cy)
            close()
        }
        drawPath(p, C.green, style = Stroke(width = stroke, join = StrokeJoin.Round))
        drawCircle(C.green, radius = size.height * 0.15f, center = Offset(cx, cy), style = Stroke(stroke))
        drawCircle(C.green, radius = size.height * 0.06f, center = Offset(cx, cy))
    }
}

/** Схема: водитель и телефон на уровне глаз. */
@Composable
fun PlacementArt(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(C.muted, topLeft = Offset(w * 0.03f, h * 0.78f), size = androidx.compose.ui.geometry.Size(w * 0.94f, h * 0.18f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f), style = stroke)
        drawCircle(C.muted, radius = h * 0.13f, center = Offset(w * 0.22f, h * 0.3f), style = stroke)
        val body = Path().apply {
            moveTo(w * 0.12f, h * 0.78f)
            quadraticBezierTo(w * 0.22f, h * 0.5f, w * 0.32f, h * 0.78f)
        }
        drawPath(body, C.muted, style = stroke)
        drawRoundRect(C.green, topLeft = Offset(w * 0.6f, h * 0.2f), size = androidx.compose.ui.geometry.Size(w * 0.28f, h * 0.22f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f), style = stroke)
        drawLine(C.muted, Offset(w * 0.74f, h * 0.42f), Offset(w * 0.74f, h * 0.78f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        val dash = PathEffect.dashPathEffect(floatArrayOf(20f, 20f))
        drawLine(C.green, Offset(w * 0.55f, h * 0.31f), Offset(w * 0.36f, h * 0.31f), strokeWidth = 2.5.dp.toPx(), pathEffect = dash)
    }
}
