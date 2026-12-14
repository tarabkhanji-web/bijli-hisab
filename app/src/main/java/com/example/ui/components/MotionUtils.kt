package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BijliTheme

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f
            )
            scale == 0f
        }.getOrDefault(false)
    }
}

@Composable
fun rememberAnimatedCounter(targetValue: Int, label: String = "counter"): Int {
    val reduced = rememberReducedMotion()
    if (reduced) return targetValue
    val animated by animateIntAsState(
        targetValue = targetValue,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = label
    )
    return animated
}

@Composable
fun RevealSection(
    delayMillis: Int = 0,
    content: @Composable () -> Unit
) {
    val reduced = rememberReducedMotion()
    if (reduced) {
        content()
        return
    }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(durationMillis = 260, delayMillis = delayMillis)) +
            slideInVertically(
                initialOffsetY = { it / 12 },
                animationSpec = tween(durationMillis = 280, delayMillis = delayMillis, easing = FastOutSlowInEasing)
            )
    ) {
        content()
    }
}

/**
 * Lightweight animated electric-pulse line that respects reduced-motion settings.
 */
@Composable
fun AnimatedEnergyLine(modifier: Modifier = Modifier) {
    val reduced = rememberReducedMotion()
    val ext = BijliTheme.extended
    val baseColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    if (reduced) {
        Canvas(modifier = modifier.fillMaxWidth().height(3.dp)) {
            drawLine(
                brush = Brush.horizontalGradient(listOf(ext.cyan, ext.green)),
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 2.dp.toPx()
            )
        }
        return
    }

    val transition = rememberInfiniteTransition(label = "energy_pulse_line")
    val progress by transition.animateFloat(
        initialValue = -0.25f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_x"
    )

    Canvas(modifier = modifier.fillMaxWidth().height(3.dp)) {
        val y = size.height / 2f
        drawLine(
            color = baseColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.5.dp.toPx()
        )
        val startX = ((progress - 0.22f).coerceIn(0f, 1f)) * size.width
        val endX = ((progress + 0.22f).coerceIn(0f, 1f)) * size.width
        if (endX > startX) {
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, ext.cyan, ext.green, Color.Transparent),
                    startX = startX,
                    endX = endX
                ),
                start = Offset(startX, y),
                end = Offset(endX, y),
                strokeWidth = 2.5.dp.toPx()
            )
        }
    }
}
