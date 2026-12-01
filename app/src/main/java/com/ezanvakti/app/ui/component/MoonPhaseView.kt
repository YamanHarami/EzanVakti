package com.ezanvakti.app.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.ezanvakti.app.R
import kotlin.math.cos

@Composable
fun MoonPhaseView(
    hijriDay: Int,
    modifier: Modifier = Modifier
) {
    // Hijri month is ~29.5 days. 
    val phase = (hijriDay - 1) % 30
    
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Starry Glow / Background
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF4CFFD6).copy(alpha = 0.2f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension / 1.2f
                )
            )
        }

        // The Moon Image
        Image(
            painter = painterResource(id = R.drawable.full_moon),
            contentDescription = "Moon Phase",
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // Simple rotation or effect if needed
                }
        )

        // Shadow Overlay simulating the lunar phase
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val progress = ((hijriDay - 1).coerceIn(0, 29)) / 29.5f
            val shadowColor = Color(0xFF0B0E11).copy(alpha = 0.88f)

            // Waxing: day 1..14 (shadow shrinks from right to left)
            // Full moon: around day 14..15 (progress ~0.46..0.54)
            // Waning: day 16..30 (shadow grows from right to left)
            if (progress < 0.46f || progress > 0.54f) {
                val shift = if (progress < 0.5f) {
                    // 0.0 -> 0f (full cover), 0.25 -> radius, 0.5 -> 2*radius (uncovered)
                    -radius * 2f * (progress * 2f)
                } else {
                    // 0.5 -> 2*radius (uncovered), 1.0 -> 0f (full cover)
                    radius * 2f * (2f - progress * 2f)
                }
                val clipPath = Path().apply {
                    addOval(androidx.compose.ui.geometry.Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
                }
                drawContext.canvas.save()
                drawContext.canvas.clipPath(clipPath)
                drawCircle(
                    color = shadowColor,
                    radius = radius * 1.05f,
                    center = androidx.compose.ui.geometry.Offset(center.x + shift, center.y)
                )
                drawContext.canvas.restore()
            }
        }
    }
}
