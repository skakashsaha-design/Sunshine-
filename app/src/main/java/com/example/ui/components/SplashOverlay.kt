package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AnimationLevel
import com.example.ui.theme.SkyCobalt
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SkyDeepNavy
import kotlinx.coroutines.delay

@Composable
fun SplashOverlay(animationLevel: AnimationLevel) {
    var visible by remember {
        mutableStateOf(animationLevel != AnimationLevel.OFF)
    }
    LaunchedEffect(Unit) {
        if (visible) {
            val waitMs = when (animationLevel) {
                AnimationLevel.OFF -> 0L
                AnimationLevel.MINIMAL -> 480L
                AnimationLevel.REDUCED -> 650L
                AnimationLevel.FULL -> 950L
            }
            delay(waitMs)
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

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(260))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF0F2D59), SkyDeepNavy, Color(0xFF040B1A))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier.size(136.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = SkyCyan.copy(alpha = ringAlpha),
                            radius = (size.minDimension / 2f) * ringScale * 0.82f,
                            style = Stroke(width = 3.dp.toPx())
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
                    text = "Aerospace Meteorology · Google Maps Radar · BMD & BWOT · AI",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFBAE6FD)
                )
            }
        }
    }
}
