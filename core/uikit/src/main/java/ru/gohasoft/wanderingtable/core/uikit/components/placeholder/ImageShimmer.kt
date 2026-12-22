package ru.gohasoft.wanderingtable.core.uikit.components.placeholder

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush

@Composable
fun ImageShimmer(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "Image loading")
    val progress by transition.animateFloat(
        initialValue = -0.65f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1150, easing = LinearEasing)),
        label = "Highlight position",
    )
    val color = MaterialTheme.colorScheme.onSurface
    val base = color.copy(alpha = 0.08f)
    val colors = listOf(base, color.copy(alpha = 0.17f), base)
    Spacer(
        modifier.drawBehind {
            val x = size.width * progress
            drawRect(
                Brush.linearGradient(
                    colors = colors,
                    start = Offset(x, 0f),
                    end = Offset(x + size.width * 0.55f, size.height * 0.25f),
                )
            )
        }
    )
}
