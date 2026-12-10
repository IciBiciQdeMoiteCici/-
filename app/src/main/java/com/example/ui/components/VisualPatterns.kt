package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrandCobaltDeep
import com.example.ui.theme.BrandIndigoSoft
import com.example.ui.theme.VibrantBluePrimary
import com.example.ui.theme.VioletTertiary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AnimatedVibrantPatternBackground(
    modifier: Modifier = Modifier,
    intense: Boolean = true,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val infinite = rememberInfiniteTransition(label = "bg_pattern")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift"
    )
    val baseBg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            if (intense) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(BrandIndigoSoft, BrandCobaltDeep, VibrantBluePrimary),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )
            } else {
                drawRect(color = baseBg)
            }

            val glowCenter = Offset(
                x = w * (0.82f + 0.04f * cos(drift)),
                y = h * (0.20f + 0.04f * sin(drift))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (intense) Color.White else primary).copy(alpha = if (intense) 0.14f else 0.07f),
                        Color.Transparent
                    ),
                    center = glowCenter,
                    radius = (w * 0.55f).coerceAtLeast(1f)
                ),
                center = glowCenter,
                radius = (w * 0.55f).coerceAtLeast(1f)
            )

            // Minimal refined concentric rings
            val ringAlpha = if (intense) 0.10f else 0.05f
            val ringColor = if (intense) Color.White else primary
            val ringCenter = Offset(w * 0.88f, h * 0.18f)
            drawCircle(
                color = ringColor.copy(alpha = ringAlpha),
                radius = 72.dp.toPx(),
                center = ringCenter,
                style = Stroke(width = 1.2.dp.toPx())
            )
            drawCircle(
                color = ringColor.copy(alpha = ringAlpha * 0.65f),
                radius = 112.dp.toPx(),
                center = ringCenter,
                style = Stroke(width = 1.dp.toPx())
            )
        }
        content()
    }
}

@Composable
fun CategoryPatternBackdrop(
    accentColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawRect(color = surfaceColor)
            drawCircle(
                color = accentColor.copy(alpha = 0.08f),
                radius = h * 0.85f,
                center = Offset(w * 0.90f, h * 0.20f)
            )
        }
        content()
    }
}

@Composable
fun VibrantGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    loadingText: String = "Зареждане...",
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    height: Dp = 52.dp,
    cornerRadius: Dp = 999.dp,
    gradientColors: List<Color> = emptyList()
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !isLoading) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "btn_press_scale"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val activeColors = if (gradientColors.size >= 2) {
        gradientColors
    } else {
        listOf(VibrantBluePrimary, VioletTertiary)
    }
    val brush = if (enabled && !isLoading) {
        Brush.horizontalGradient(activeColors)
    } else {
        Brush.horizontalGradient(activeColors.map { it.copy(alpha = 0.45f) })
    }

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        interactionSource = interactionSource,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = if (enabled && !isLoading) 3.dp else 0.dp,
            pressedElevation = 1.dp,
            disabledElevation = 0.dp
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .scale(scale)
            .height(height)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(brush)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = loadingText,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                } else {
                    if (leadingIcon != null) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1
                    )
                    if (trailingIcon != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = trailingIcon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
