package dev.lescheck.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

@Composable
fun AmbientMeshBackground(
    modifier: Modifier = Modifier,
    primary: Color,
    tertiary: Color,
    secondary: Color
) {
    val transition = rememberInfiniteTransition(label = "ambient")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(16000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "phase"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(color = Color(0xFF070D11))

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.52f), Color.Transparent),
                center = Offset(w * (0.20f + 0.15f * phase), h * 0.20f),
                radius = w * 0.78f
            ),
            radius = w * 0.78f,
            center = Offset(w * (0.20f + 0.15f * phase), h * 0.20f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tertiary.copy(alpha = 0.46f), Color.Transparent),
                center = Offset(w * (0.85f - 0.12f * phase), h * 0.55f),
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(w * (0.85f - 0.12f * phase), h * 0.55f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondary.copy(alpha = 0.36f), Color.Transparent),
                center = Offset(w * (0.35f + 0.10f * phase), h * 0.88f),
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = Offset(w * (0.35f + 0.10f * phase), h * 0.88f)
        )
    }
}

@Composable
fun GlassCard(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val surface = MaterialTheme.colorScheme.surface
    val primary = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .clip(shape)
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = surface.copy(alpha = 0.16f),
                    tint = HazeTint(surface.copy(alpha = 0.40f)),
                    blurRadius = 26.dp,
                    noiseFactor = 0.08f,
                    fallbackTint = HazeTint(surface.copy(alpha = 0.82f))
                )
            )
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.13f),
                        surface.copy(alpha = 0.20f),
                        primary.copy(alpha = 0.07f)
                    )
                )
            )
    ) {
        Surface(
            shape = shape,
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.55f),
                        primary.copy(alpha = 0.25f),
                        Color.White.copy(alpha = 0.08f)
                    )
                )
            )
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}
