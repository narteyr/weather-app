package hu.ait.weatherinfo.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** "Expo out": starts fast, settles very softly. The signature easing of the app. */
val EaseOutExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

/**
 * Becomes true right after the screen's first frame.
 * Pass it to [revealOnEnter] so items animate in once, when the screen opens.
 */
@Composable
fun rememberRevealed(): Boolean {
    val revealed = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed.value = true }
    return revealed.value
}

/**
 * Staggered entrance: fades in, rises 28dp and scales up slightly.
 * Each [index] starts a little later than the one before, so items cascade.
 * Items composed after the screen opened (e.g. scrolled into view) appear instantly.
 */
@Composable
fun Modifier.revealOnEnter(revealed: Boolean, index: Int): Modifier {
    val progress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(
            durationMillis = 750,
            delayMillis = (index * 70).coerceAtMost(560),
            easing = EaseOutExpo
        ),
        label = "reveal"
    )
    return this.graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * 28.dp.toPx()
        val scale = 0.96f + 0.04f * progress
        scaleX = scale
        scaleY = scale
    }
}

/** Springy press feedback: shrinks to 97% while pressed. */
@Composable
fun Modifier.pressScale(interactionSource: InteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "pressScale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Counts up from 0 to [target] when first shown (e.g. the big temperature). */
@Composable
fun animatedCount(target: Int, durationMillis: Int = 1300): Int {
    val value = remember { Animatable(0f) }
    LaunchedEffect(target) {
        value.animateTo(target.toFloat(), tween(durationMillis, easing = EaseOutExpo))
    }
    return value.value.roundToInt()
}


/** Loading placeholder: a soft block whose opacity breathes while data is on its way. */
@Composable
fun Modifier.loadingPulse(color: Color, shape: Shape = RoundedCornerShape(8.dp)): Modifier {
    val alpha by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.10f,
        targetValue = 0.26f,
        animationSpec = infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulseAlpha"
    )
    return this
        .clip(shape)
        .background(color.copy(alpha = alpha))
}
