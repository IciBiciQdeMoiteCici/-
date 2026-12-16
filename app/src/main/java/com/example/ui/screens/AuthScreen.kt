package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.R
import com.example.data.safety.LegalLinks
import com.example.ui.components.AppButton
import com.example.ui.components.CraftStreetArt
import com.example.ui.components.InlineMessage
import com.example.ui.components.LegalLinkButtons
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Navy100
import com.example.ui.theme.Navy800
import com.example.ui.theme.Radius
import com.example.ui.theme.extended

@Composable
fun AuthScreen(
    isLoading: Boolean,
    errorMessage: String?,
    onGoogleSignInClick: () -> Unit,
    modifier: Modifier = Modifier,
    legalLinks: LegalLinks = LegalLinks.CURRENT
) {
    LightStatusBarIcons()
    val reduced = LocalReducedMotion.current
    // One short entrance for the brand block and the sheet; nothing loops.
    val entrance = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduced) entrance.animateTo(1f, tween(Motion.SLOW, easing = Motion.EmphasizedDecelerate))
    }

    // Keeps the last error readable while it animates out.
    val lastError = remember { mutableStateOf("") }
    SideEffect { errorMessage?.takeIf { it.isNotBlank() }?.let { lastError.value = it } }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Navy800)
    ) {
        val compact = maxHeight < 640.dp
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Centred when it fits; scrolls instead of clipping at large font sizes.
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
            val viewport = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewport)
                    .padding(horizontal = 32.dp, vertical = 24.dp)
                    .graphicsLayer {
                        alpha = entrance.value
                        translationY = (1f - entrance.value) * 24.dp.toPx()
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    modifier = Modifier.size(if (compact) 64.dp else 76.dp),
                    shape = RoundedCornerShape(Radius.lg),
                    color = MaterialTheme.colorScheme.primary,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_uslugi_logo_v2_1796672089897),
                        contentDescription = "Лого на УслугиБГ",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "УслугиБГ",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Намери специалист или предложи своите услуги.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Navy100,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 420.dp)
                )
                if (!compact) {
                    Spacer(modifier = Modifier.height(28.dp))
                    CraftStreetArt(
                        modifier = Modifier
                            .width(232.dp)
                            .height(195.dp)
                    )
                }
            }
            }

            Surface(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = (1f - entrance.value) * 48.dp.toPx()
                    },
                shape = RoundedCornerShape(topStart = Radius.xl, topEnd = Radius.xl),
                color = MaterialTheme.colorScheme.surfaceContainerLowest
            ) {
                // A long message or the links have to be reachable on a small phone with large letters too.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Вход или регистрация",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "Влезте с Google акаунта си, за да продължите.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (!compact) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            AuthFeatureRow(Icons.Rounded.Search, "Търсете услуги по категория и град")
                            AuthFeatureRow(Icons.AutoMirrored.Rounded.Chat, "Пишете и звънете директно на изпълнителя")
                            AuthFeatureRow(Icons.Rounded.Star, "Отзиви и оценки в профилите")
                        }
                    }

                    AppButton(
                        text = "Продължи с Google",
                        onClick = onGoogleSignInClick,
                        enabled = !isLoading,
                        loading = isLoading,
                        loadingText = "Свързване…",
                        leadingIcon = Icons.Rounded.AccountCircle,
                        height = 54.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_google_signin_btn")
                    )

                    AnimatedVisibility(
                        visible = !errorMessage.isNullOrBlank(),
                        enter = fadeIn(tween(Motion.FAST)) + expandVertically(tween(Motion.STANDARD)),
                        exit = fadeOut(tween(Motion.FAST)) + shrinkVertically(tween(Motion.FAST))
                    ) {
                        InlineMessage(
                            text = errorMessage?.takeIf { it.isNotBlank() } ?: lastError.value,
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }

                    LegalLinkButtons(links = legalLinks, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun AuthFeatureRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(MaterialTheme.extended.offerContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** The hero is navy, so the status bar icons turn light while this screen is shown. */
@Composable
private fun LightStatusBarIcons() {
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previous = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            if (controller != null && previous != null) controller.isAppearanceLightStatusBars = previous
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
