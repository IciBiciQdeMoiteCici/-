package com.example.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Spacing scale (4 dp grid). Screens use [Space.screen] as their horizontal gutter. */
object Space {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 40.dp
    val screen = 20.dp
    val section = 28.dp
}

/** Corner radii. Cards are [Radius.lg]; inputs and chips [Radius.md]/[Radius.pill]. */
object Radius {
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 28.dp
    val pill = 999.dp
}

/**
 * Control heights. Every button in the app uses one of these three, so a row of actions always
 * lines up: [large] for the main action of a screen or bar, [medium] for actions inside cards
 * and dialogs, [small] for inline chips and compact toggles (their touch target stays 48 dp).
 */
object ControlHeight {
    val large = 52.dp
    val medium = 44.dp
    val small = 36.dp
}

/** Icon sizes: [sm] inside chips and meta rows, [md] in buttons and list rows, [lg] in bars. */
object IconSize {
    val xs = 14.dp
    val sm = 16.dp
    val md = 20.dp
    val lg = 24.dp
}

/** Media aspect ratios. One ratio for every listing cover, so photos crop the same everywhere. */
object MediaRatio {
    const val COVER = 16f / 9f
    const val SQUARE = 1f
}

/** Shadow elevations. Flat surfaces rely on hairline borders; shadows mean "floating". */
object Elevation {
    val none = 0.dp
    val raised = 2.dp
    val floating = 8.dp
    val overlay = 14.dp
}

/**
 * Motion tokens. Durations stay in the 140–320 ms band so the app never makes people
 * wait for choreography; easing curves follow Material's emphasized set.
 */
object Motion {
    const val INSTANT = 90
    const val FAST = 140
    const val STANDARD = 220
    const val EMPHASIZED = 320
    const val SLOW = 450

    val Standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    val OutExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
}

/** Colours the Material scheme has no role for: status, highlights, offer/request coding. */
@Immutable
data class ExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val highlight: Color,
    val highlightContainer: Color,
    val onHighlightContainer: Color,
    val star: Color,
    val offer: Color,
    val offerContainer: Color,
    val onOfferContainer: Color,
    val request: Color,
    val requestContainer: Color,
    val onRequestContainer: Color,
    val cardBorder: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color,
    val navBar: Color
)

val LightExtendedColors = ExtendedColors(
    success = Success700,
    onSuccess = CardWhite,
    successContainer = Success100,
    onSuccessContainer = Success700,
    warning = Warning700,
    warningContainer = Warning100,
    onWarningContainer = Warning700,
    highlight = Orange500,
    highlightContainer = Orange100,
    onHighlightContainer = Orange900,
    star = Star,
    offer = Navy700,
    offerContainer = Navy100,
    onOfferContainer = Navy900,
    request = Teal700,
    requestContainer = Teal100,
    onRequestContainer = Teal900,
    cardBorder = Hairline,
    shimmerBase = Sand100,
    shimmerHighlight = Sand50,
    navBar = CardWhite
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

/** True when the person turned animations off (Settings › Remove animations). */
val LocalReducedMotion = staticCompositionLocalOf { false }

val MaterialTheme.extended: ExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendedColors.current

@Composable
fun rememberSystemReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}
