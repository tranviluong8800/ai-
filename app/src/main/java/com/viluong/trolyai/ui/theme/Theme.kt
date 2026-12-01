package com.viluong.trolyai.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val LiquidBgBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF4338CA),
        Color(0xFF6D28D9),
        Color(0xFF4C1D95)
    )
)

private val DarkLiquidScheme = darkColorScheme(
    primary = Color(0xFFA78BFA),
    secondary = Color(0xFF38BDF8),
    background = Color(0xFF31105F),
    surface = Color(0x33FFFFFF),
    onPrimary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White
)

@Composable
fun LiquidGlassTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkLiquidScheme,
        content = content
    )
}

fun Modifier.liquidGlassCard(cornerRadius: Dp = 22.dp): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .background(
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0x38FFFFFF),
                Color(0x14FFFFFF)
            )
        )
    )
    .border(
        width = 1.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0x88FFFFFF),
                Color(0x22FFFFFF)
            )
        ),
        shape = RoundedCornerShape(cornerRadius)
    )
    
