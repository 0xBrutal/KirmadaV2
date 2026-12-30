package com.xbrutal.kirmada.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xbrutal.kirmada.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.random.Random

/**
 * Easter egg: "eyes in the dark" — two slanted ember eyes that blink and glance
 * around. Drawn procedurally so they stay crisp at any size and need no bitmaps.
 *
 * Used in empty states ("Even Kirmada found nothing here.") and as a loader accent.
 */
@Composable
fun KirmadaEyes(
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    eyeTop: Color = Color(0xFFFFE7A8),
    eyeMid: Color = Color(0xFFFF9B36),
    eyeBottom: Color = Color(0xFFFF5A1F),
) {
    // Read only inside the Canvas draw lambda, so animation causes redraws (not recompositions).
    var blink by remember { mutableFloatStateOf(1f) }
    var gaze by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(animated) {
        if (!animated) return@LaunchedEffect
        val anim = Animatable(1f)
        val look = Animatable(0f)
        while (true) {
            delay(Random.nextLong(1700, 3400))
            anim.snapTo(1f)
            anim.animateTo(0.06f, tween(85)) { blink = value }
            anim.animateTo(1f, tween(130)) { blink = value }
            if (Random.nextFloat() < 0.7f) {
                val target = listOf(-1f, 0f, 1f, 0f).random()
                look.animateTo(target, tween(420)) { gaze = value }
                delay(Random.nextLong(450, 1000))
            }
        }
    }

    Canvas(modifier = modifier) {
        // Viewbox: artwork spans x 27..81 (54 wide) and y 40..60, centred on (54, 50).
        val k = min(size.width / 60f, size.height / 26f)
        val cx = size.width / 2f
        val cy = size.height / 2f

        fun xOf(v: Float, left: Boolean, extraShift: Float = 0f): Float {
            val mirrored = if (left) v else 108f - v
            return cx + (mirrored - 54f + gaze * 2.2f + extraShift) * k
        }

        fun yOf(v: Float): Float = cy + (51f + (v - 51f) * blink - 50f) * k

        // Ember halo
        val haloCentre = Offset(cx + gaze * 2.2f * k, cy)
        val haloRadius = 24f * k
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(eyeBottom.copy(alpha = 0.34f), eyeBottom.copy(alpha = 0.10f), Color.Transparent),
                center = haloCentre,
                radius = haloRadius
            ),
            radius = haloRadius,
            center = haloCentre
        )

        val eyeBrush = Brush.verticalGradient(
            colors = listOf(eyeTop, eyeMid, eyeBottom),
            startY = cy - 9f * k,
            endY = cy + 9f * k
        )

        for (left in listOf(true, false)) {
            // Left eye: M 31 51 Q 40.5 41 50.5 53 Q 41.5 58.8 31 51 Z (right eye is mirrored)
            val path = Path().apply {
                moveTo(xOf(31f, left), yOf(51f))
                quadraticBezierTo(xOf(40.5f, left), yOf(41f), xOf(50.5f, left), yOf(53f))
                quadraticBezierTo(xOf(41.5f, left), yOf(58.8f), xOf(31f, left), yOf(51f))
                close()
            }
            drawPath(path, eyeBrush)
        }

        // Slit pupils
        val pupilRx = 1.5f * k
        val pupilRy = 3.1f * blink * k
        for (left in listOf(true, false)) {
            val pcx = xOf(41.6f, left, extraShift = gaze * 1.3f)
            val pcy = cy + (51.6f - 50f) * blink * k
            if (pupilRy > 0.2f) {
                drawOval(
                    color = Color(0xFF1A0A1E),
                    topLeft = Offset(pcx - pupilRx, pcy - pupilRy),
                    size = Size(pupilRx * 2f, pupilRy * 2f)
                )
            }
        }
    }
}

/**
 * In-app Kirmada logo (rounded ink tile + hooded shadow + ember eyes).
 *
 * Long-pressing triggers a haptic tick, an "eyes flare" animation and [onLongPress]
 * (used in the About dialog to make Kirmada laugh).
 */
@Composable
fun KirmadaAnimatedLogo(
    modifier: Modifier = Modifier,
    logoSize: Dp = 112.dp,
    onLongPress: (() -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val interaction = remember { MutableInteractionSource() }
    val flare = remember { Animatable(0f) }
    val logoTile = painterResource(R.drawable.ic_kirmada_logo)
    val eyesOverlay = painterResource(R.drawable.ic_kirmada_eyes)

    Box(
        modifier = modifier
            .size(logoSize)
            .then(
                if (onLongPress != null) {
                    Modifier.combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = {},
                        onLongClickLabel = "Kirmada",
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongPress()
                            scope.launch {
                                flare.snapTo(1f)
                                flare.animateTo(0f, animationSpec = tween(durationMillis = 1400))
                            }
                        }
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        // Ember aura pulsing behind the tile while flaring.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val g = flare.value
                    if (g > 0.01f) {
                        val r = this.size.maxDimension * 0.72f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFFF5A1F).copy(alpha = 0.55f * g), Color.Transparent),
                                center = center,
                                radius = r
                            ),
                            radius = r,
                            center = center
                        )
                    }
                }
        )
        Image(
            painter = logoTile,
            contentDescription = "Kirmada logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
        // Eyes flare layer, aligned with the tile because both share the 108x108 viewport.
        Image(
            painter = eyesOverlay,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 0.18f + 0.82f * flare.value }
        )
    }
}
