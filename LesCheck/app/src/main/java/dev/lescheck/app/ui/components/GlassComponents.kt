package dev.lescheck.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Frosted-glass surface using translucent gradients + crisp highlight border.
 * Keeps pure-Compose compatibility across API 24+ and avoids backdrop-blur cost.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val surfaceColor = MaterialTheme.colorScheme.surface
    val primary = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        surfaceColor.copy(alpha = 0.78f),
                        surfaceColor.copy(alpha = 0.50f)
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
                        Color.White.copy(alpha = 0.45f),
                        primary.copy(alpha = 0.20f),
                        Color.White.copy(alpha = 0.08f)
                    )
                )
            ),
            modifier = Modifier
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

/** Ambient background gradient blobs to give the frosted surfaces something to refract. */
fun Modifier.ambientGlassBackground(primary: Color, tertiary: Color): Modifier =
    this.background(
        Brush.radialGradient(
            colors = listOf(
                primary.copy(alpha = 0.28f),
                Color.Transparent
            ),
            radius = 900f
        )
    ).background(
        Brush.radialGradient(
            colors = listOf(
                tertiary.copy(alpha = 0.20f),
                Color.Transparent
            ),
            radius = 700f
        )
    )
