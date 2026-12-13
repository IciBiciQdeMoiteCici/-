package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrandCobaltDeep
import com.example.ui.theme.BrandIndigoSoft
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.VibrantBluePrimary

@Composable
fun AnimatedVibrantPatternBackground(
    modifier: Modifier = Modifier,
    intense: Boolean = true,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val baseBg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            if (intense) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(BrandIndigoSoft, VibrantBluePrimary, BrandCobaltDeep),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )
            } else {
                drawRect(color = baseBg)
            }

            val glowCenter = Offset(x = w * 0.84f, y = h * 0.20f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (intense) Color.White else primary).copy(alpha = if (intense) 0.14f else 0.06f),
                        Color.Transparent
                    ),
                    center = glowCenter,
                    radius = (w * 0.55f).coerceAtLeast(1f)
                ),
                center = glowCenter,
                radius = (w * 0.55f).coerceAtLeast(1f)
            )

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
    loadingText: String = "Зареждане",
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    height: Dp = 52.dp,
    cornerRadius: Dp = 999.dp,
    gradientColors: List<Color> = emptyList()
) {
    val shape = RoundedCornerShape(cornerRadius)
    val activeColors = if (gradientColors.size >= 2) {
        gradientColors
    } else {
        listOf(VibrantBluePrimary, CoralSecondary)
    }
    val brush = if (enabled && !isLoading) {
        Brush.horizontalGradient(activeColors)
    } else {
        Brush.horizontalGradient(activeColors.map { it.copy(alpha = 0.45f) })
    }

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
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
        modifier = modifier.defaultMinSize(minHeight = height)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = height)
                .clip(shape)
                .background(brush)
                .padding(horizontal = 16.dp, vertical = 10.dp),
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
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        textAlign = TextAlign.Center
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
                        textAlign = TextAlign.Center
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

@Composable
fun rememberSkeletonPulseColor(): Color {
    val transition = rememberInfiniteTransition(label = "skeleton_pulse")
    val alphaState = transition.animateFloat(
        initialValue = 0.48f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 850,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    return MaterialTheme.colorScheme.surfaceContainer.copy(alpha = alphaState.value)
}

@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp
) {
    val pulseColor = rememberSkeletonPulseColor()
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(pulseColor)
    )
}

@Composable
fun HeroSkeletonCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SkeletonBox(modifier = Modifier.width(140.dp).height(22.dp), cornerRadius = 999.dp)
            SkeletonBox(modifier = Modifier.fillMaxWidth(0.82f).height(26.dp))
            SkeletonBox(modifier = Modifier.fillMaxWidth(0.95f).height(16.dp))
            SkeletonBox(modifier = Modifier.fillMaxWidth(0.65f).height(16.dp))
            SkeletonBox(modifier = Modifier.fillMaxWidth().height(48.dp), cornerRadius = 14.dp)
        }
    }
}

@Composable
fun CompactRowSkeleton(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(3) {
            SkeletonBox(
                modifier = Modifier
                    .weight(1f)
                    .height(74.dp),
                cornerRadius = 16.dp
            )
        }
    }
}

@Composable
fun ListingCardSkeleton(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkeletonBox(modifier = Modifier.width(156.dp).height(26.dp), cornerRadius = 10.dp)
                SkeletonBox(modifier = Modifier.size(28.dp), cornerRadius = 999.dp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SkeletonBox(modifier = Modifier.width(104.dp).height(22.dp), cornerRadius = 8.dp)
                SkeletonBox(modifier = Modifier.width(120.dp).height(22.dp), cornerRadius = 8.dp)
            }
            SkeletonBox(modifier = Modifier.fillMaxWidth(0.88f).height(20.dp))
            SkeletonBox(modifier = Modifier.fillMaxWidth().height(14.dp))
            SkeletonBox(modifier = Modifier.fillMaxWidth(0.72f).height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SkeletonBox(modifier = Modifier.size(34.dp), cornerRadius = 999.dp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SkeletonBox(modifier = Modifier.width(120.dp).height(14.dp))
                    SkeletonBox(modifier = Modifier.width(170.dp).height(12.dp))
                }
            }
            SkeletonBox(modifier = Modifier.fillMaxWidth().height(36.dp), cornerRadius = 12.dp)
        }
    }
}

@Composable
fun CompactListItemSkeleton(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SkeletonBox(modifier = Modifier.size(44.dp), cornerRadius = 14.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SkeletonBox(modifier = Modifier.fillMaxWidth(0.62f).height(16.dp))
                SkeletonBox(modifier = Modifier.fillMaxWidth(0.90f).height(13.dp))
            }
            SkeletonBox(modifier = Modifier.width(56.dp).height(22.dp), cornerRadius = 999.dp)
        }
    }
}
