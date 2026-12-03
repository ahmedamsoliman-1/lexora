package com.lexora.app.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexora.app.core.designsystem.LocalLexoraColors

@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = LocalLexoraColors.current
    CompositionLocalProvider(LocalContentColor provides colors.foreground) {
        Box(modifier.fillMaxSize().background(colors.background)) {
            Canvas(Modifier.matchParentSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(colors.aurora1.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(size.width * 0.1f, 0f),
                    radius = size.width * 0.95f,
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(colors.aurora2.copy(alpha = 0.4f), Color.Transparent),
                    center = Offset(size.width * 0.9f, size.height),
                    radius = size.width * 0.85f,
                ),
            )
            }
            content()
        }
    }
}

@Composable
fun LexoraMark(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    Canvas(modifier.size(size)) {
        val radius = CornerRadius(this.size.minDimension * 0.3f)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF8B5CF6), Color(0xFF22D3EE)),
                start = Offset.Zero,
                end = Offset(this.size.width, this.size.height),
            ),
            cornerRadius = radius,
        )
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.11f
        drawLine(
            color = Color.White,
            start = Offset(w * 0.3f, h * 0.24f),
            end = Offset(w * 0.3f, h * 0.78f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color.White,
            start = Offset(w * 0.3f, h * 0.78f),
            end = Offset(w * 0.72f, h * 0.78f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color.White.copy(alpha = 0.72f),
            start = Offset(w * 0.42f, h * 0.62f),
            end = Offset(w * 0.7f, h * 0.34f),
            strokeWidth = stroke * 0.66f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun LexoraWordmark(modifier: Modifier = Modifier, markSize: Dp = 36.dp) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        LexoraMark(size = markSize)
        Column(Modifier.padding(start = 10.dp)) {
            Text(
                text = "Lexora",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                color = LocalLexoraColors.current.foreground,
            )
        }
    }
}
