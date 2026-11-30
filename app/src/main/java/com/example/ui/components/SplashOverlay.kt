package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AnimationLevel
import com.example.ui.theme.SkyAmber
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SkyDeepNavy
import kotlinx.coroutines.delay

@Composable
fun SplashOverlay(animationLevel: AnimationLevel) {
    var visible by remember {
        mutableStateOf(animationLevel != AnimationLevel.OFF)
    }
    var progress by remember { mutableFloatStateOf(0.22f) }

    LaunchedEffect(Unit) {
        if (visible) {
            val waitMs = when (animationLevel) {
                AnimationLevel.OFF -> 0L
                AnimationLevel.MINIMAL -> 350L
                AnimationLevel.REDUCED -> 620L
                AnimationLevel.FULL -> 950L
            }
            val steps = 4
            val stepDelay = (waitMs / steps).coerceAtLeast(60L)
            for (s in 1..steps) {
                delay(stepDelay)
                progress = (0.22f + 0.78f * (s / steps.toFloat())).coerceAtMost(1f)
            }
            visible = false
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "splash_radar")
    val ringScale by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.32f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_scale"
    )
    val ringAlpha by pulseTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_alpha"
    )
    val orbitDeg by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_deg"
    )

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(240))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF0F2D59), SkyDeepNavy, Color(0xFF040B1A))
                    )
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { visible = false }
                .testTag("splash_screen_root"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(horizontal = 32.dp)
            ) {
                Box(
                    modifier = Modifier.size(148.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val minDim = size.minDimension
                        drawCircle(
                            color = SkyCyan.copy(alpha = ringAlpha),
                            radius = (minDim / 2f) * ringScale * 0.82f,
                            style = Stroke(width = 3.dp.toPx())
                        )
                        drawArc(
                            color = SkyCyan.copy(alpha = 0.72f),
                            startAngle = orbitDeg,
                            sweepAngle = 82f,
                            useCenter = false,
                            topLeft = Offset(w * 0.08f, h * 0.08f),
                            size = Size(w * 0.84f, h * 0.84f),
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = SkyAmber.copy(alpha = 0.65f),
                            startAngle = -orbitDeg + 120f,
                            sweepAngle = 64f,
                            useCenter = false,
                            topLeft = Offset(w * 0.02f, h * 0.02f),
                            size = Size(w * 0.96f, h * 0.96f),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Surface(
                        modifier = Modifier.size(104.dp),
                        shape = RoundedCornerShape(28.dp),
                        color = Color(0xFF0A2140),
                        tonalElevation = 8.dp
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.skypulse_app_icon),
                            contentDescription = "SkyPulse Emblem",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(28.dp))
                        )
                    }
                }

                Text(
                    text = "SkyPulse",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = "Verified Meteorology · Maps & Radar · Astronomy · AI",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFBAE6FD)
                )
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .width(180.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .testTag("splash_progress"),
                    color = SkyCyan,
                    trackColor = Color.White.copy(alpha = 0.16f)
                )
                Text(
                    text = "Tap anywhere to continue",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8)
                )
            }
        }
    }
}

