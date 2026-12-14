package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AmberSpark
import com.example.ui.theme.CleanWhite
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EnergyGreen
import com.example.ui.theme.MutedGrey
import com.example.ui.theme.SecondaryNavy
import com.example.ui.theme.UrduScriptFontFamily
import kotlin.math.cos
import kotlin.math.sin

/**
 * Flagship Bijli Hisab vector mark:
 * Bold hexagonal energy shield in Electric Cyan -> Energy Green, enclosing a
 * crisp Clean White faceted lightning bolt and subtle Amber solar spark.
 */
@Composable
fun BijliHisabLogo(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val hexRadius = minOf(w, h) * 0.44f

        // Hexagonal power shield vertices (pointy top)
        val hexPath = Path().apply {
            for (i in 0 until 6) {
                val angle = Math.toRadians((60.0 * i) - 90.0)
                val x = (cx + hexRadius * cos(angle)).toFloat()
                val y = (cy + hexRadius * sin(angle)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }

        // Deep navy inner fill with subtle ambient cyan glow
        drawPath(
            path = hexPath,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF0E2A4A), Color(0xFF06162D)),
                center = Offset(cx, cy),
                radius = hexRadius * 1.15f
            )
        )

        // Outer luminous gradient border (Cyan -> Energy Green)
        drawPath(
            path = hexPath,
            brush = Brush.linearGradient(
                colors = listOf(ElectricCyan, EnergyGreen),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            style = Stroke(
                width = (minOf(w, h) * 0.088f).coerceAtLeast(2.2f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Bold faceted Clean White lightning bolt
        val bolt = Path().apply {
            moveTo(cx + w * 0.055f, cy - h * 0.25f)
            lineTo(cx - w * 0.17f, cy + h * 0.045f)
            lineTo(cx - w * 0.015f, cy + h * 0.045f)
            lineTo(cx - w * 0.075f, cy + h * 0.28f)
            lineTo(cx + w * 0.17f, cy - h * 0.03f)
            lineTo(cx + w * 0.015f, cy - h * 0.03f)
            close()
        }
        drawPath(
            path = bolt,
            brush = Brush.verticalGradient(
                colors = listOf(CleanWhite, Color(0xFFD6F3FC))
            )
        )

        // Subtle Amber solar prism spark above the upper bolt crest
        val spark = Path().apply {
            moveTo(cx + w * 0.115f, cy - h * 0.35f)
            lineTo(cx + w * 0.045f, cy - h * 0.27f)
            lineTo(cx + w * 0.09f, cy - h * 0.245f)
            close()
        }
        drawPath(
            path = spark,
            color = AmberSpark
        )
    }
}

@Composable
fun StackedBilingualBrandTitle(
    modifier: Modifier = Modifier,
    showTagline: Boolean = true
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "بجلی حساب",
            style = MaterialTheme.typography.displayLarge.copy(
                fontFamily = UrduScriptFontFamily,
                fontSize = 36.sp,
                lineHeight = 44.sp
            ),
            fontWeight = FontWeight.Bold,
            color = CleanWhite,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Bijli Hisab",
            style = MaterialTheme.typography.headlineLarge.copy(
                letterSpacing = 1.4.sp,
                fontSize = 26.sp
            ),
            fontWeight = FontWeight.Bold,
            color = ElectricCyan,
            textAlign = TextAlign.Center
        )
        if (showTagline) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "آپ کی بجلی، آپ کا حساب، سب کچھ ایک جگہ۔",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = UrduScriptFontFamily),
                color = EnergyGreen,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Pakistan's Smart Electricity & Solar Companion",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedGrey,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun BijliSplashOverlay(
    modifier: Modifier = Modifier
) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }

    val scale by animateFloatAsState(
        targetValue = if (started) 1f else 0.88f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "splash_scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 380),
        label = "splash_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DeepNavy),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_pakistan_electricity_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.28f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            DeepNavy.copy(alpha = 0.78f),
                            SecondaryNavy.copy(alpha = 0.90f),
                            DeepNavy.copy(alpha = 0.97f)
                        )
                    )
                )
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .scale(scale)
                .alpha(alpha)
        ) {
            BijliHisabLogo(size = 116.dp)
            Spacer(modifier = Modifier.height(22.dp))
            StackedBilingualBrandTitle(showTagline = true)
        }
    }
}
