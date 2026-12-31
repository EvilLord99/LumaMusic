package com.luma.music.hybrid.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.luma.music.hybrid.ui.theme.LocalLiquidGlass
import kotlin.math.cos
import kotlin.math.sin

/**
 * Core iOS-inspired Liquid Glass surface container with directional specular rim,
 * subtle diagonal reflection sheen, and adaptive dark/light depth.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    strong: Boolean = false,
    elevation: Dp = 14.dp,
    surfaceOverride: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val g = LocalLiquidGlass.current
    val fill = surfaceOverride ?: if (strong) g.glassSurfaceStrong else g.glassSurface

    val borderBrush = Brush.verticalGradient(
        0.0f to g.specularTop,
        0.48f to g.specularMid,
        1.0f to g.specularBottom
    )
    val sheenBrush = Brush.linearGradient(
        0.0f to Color.White.copy(alpha = if (g.isDark) 0.16f else 0.32f),
        0.38f to Color.White.copy(alpha = 0.02f),
        0.65f to Color.Transparent,
        1.0f to Color.White.copy(alpha = if (g.isDark) 0.05f else 0.14f)
    )

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (g.isDark) 0.45f else 0.12f),
                spotColor = Color.Black.copy(alpha = if (g.isDark) 0.50f else 0.12f)
            )
            .clip(shape)
            .background(fill)
            .background(sheenBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape),
        content = content
    )
}

/**
 * Animated three-blob living artwork mesh background synced to the active cover art palette.
 */
@Composable
fun LivingArtworkBackground(
    palette: List<Color>,
    modifier: Modifier = Modifier
) {
    val g = LocalLiquidGlass.current
    val target0 = palette.getOrElse(0) { Color(0xFF7C3AED) }
    val target1 = palette.getOrElse(1) { Color(0xFF0EA5E9) }
    val target2 = palette.getOrElse(2) { Color(0xFFEC4899) }

    val c0 by animateColorAsState(target0, tween(900), label = "mesh0")
    val c1 by animateColorAsState(target1, tween(900), label = "mesh1")
    val c2 by animateColorAsState(target2, tween(900), label = "mesh2")

    val infinite = rememberInfiniteTransition(label = "livingMesh")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val blobAlpha = if (g.isDark) 0.56f else 0.34f

    Box(modifier = modifier.fillMaxSize().background(g.background)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val p0 = Offset(w * (0.24f + 0.12f * cos(phase)), h * (0.16f + 0.08f * sin(phase)))
            val p1 = Offset(w * (0.82f + 0.10f * sin(phase * 1.1f)), h * (0.42f + 0.10f * cos(phase * 0.9f)))
            val p2 = Offset(w * (0.36f + 0.15f * sin(phase * 0.8f)), h * (0.84f + 0.07f * cos(phase * 1.2f)))

            drawCircle(
                brush = Brush.radialGradient(listOf(c0.copy(alpha = blobAlpha), Color.Transparent), p0, w * 0.85f),
                radius = w * 0.85f,
                center = p0
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(c1.copy(alpha = blobAlpha * 0.9f), Color.Transparent), p1, w * 0.78f),
                radius = w * 0.78f,
                center = p1
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(c2.copy(alpha = blobAlpha * 0.85f), Color.Transparent), p2, w * 0.82f),
                radius = w * 0.82f,
                center = p2
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to g.scrimTop,
                        0.65f to g.scrimBottom.copy(alpha = if (g.isDark) 0.58f else 0.72f),
                        1.0f to g.scrimBottom
                    )
                )
        )
    }
}

/**
 * Loads real embedded album art via Coil. When unavailable, displays a single minimalist
 * aesthetic vinyl-ring music emblem over a unique per-song liquid gradient (no text/letters).
 */
@Composable
fun ArtworkTile(
    artUri: String?,
    palette: List<Color>,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    badge: String? = null,
    largeFallback: Boolean = false
) {
    val shape = RoundedCornerShape(cornerRadius)
    val c0 = palette.getOrElse(0) { Color(0xFF4F46E5) }
    val c1 = palette.getOrElse(1) { Color(0xFF9333EA) }
    val c2 = palette.getOrElse(2) { Color(0xFFEC4899) }

    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.linearGradient(colors = listOf(c0, c1, c2)))
            .border(1.dp, Color.White.copy(alpha = 0.24f), shape)
    ) {
        if (!artUri.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(artUri)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = { AestheticFallbackArt(c0, c1, c2, largeFallback) },
                loading = { AestheticFallbackArt(c0, c1, c2, largeFallback) }
            )
        } else {
            AestheticFallbackArt(c0, c1, c2, largeFallback)
        }

        if (badge != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.44f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badge,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun AestheticFallbackArt(
    c0: Color,
    c1: Color,
    c2: Color,
    large: Boolean
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            // Layered soft frosted light orbs
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(size.width * 0.22f, size.height * 0.18f),
                    radius = minDim * 0.65f
                ),
                radius = minDim * 0.65f,
                center = Offset(size.width * 0.22f, size.height * 0.18f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(c2.copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.86f),
                    radius = minDim * 0.68f
                ),
                radius = minDim * 0.68f,
                center = Offset(size.width * 0.85f, size.height * 0.86f)
            )
            // Subtle concentric glass vinyl rings
            drawCircle(
                color = Color.White.copy(alpha = 0.16f),
                radius = minDim * 0.34f,
                style = Stroke(width = if (large) 2.5f else 1.5f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.24f),
                radius = minDim * 0.21f
            )
        }
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.padding(if (large) 0.dp else 2.dp)
                .then(
                    if (large) Modifier.fillMaxSize(0.32f)
                    else Modifier.fillMaxSize(0.42f)
                )
        )
    }
}

@Composable
fun GlassBadge(
    text: String,
    modifier: Modifier = Modifier,
    color: Color? = null
) {
    val g = LocalLiquidGlass.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color ?: g.chipBackground)
            .border(1.dp, g.specularMid, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = g.textPrimary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1_000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}
