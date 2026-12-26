package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FloorGainTokens

/**
 * Animated biomechanical form guide for all 8 FloorGain 155 exercises.
 * Syncs smoothly with the active week's eccentric tempo (e.g., 3s lowering in Week 4).
 */
@Composable
fun ExerciseFormGuideCanvas(
    animationKey: String,
    eccentricSeconds: Int,
    modifier: Modifier = Modifier
) {
    val ext = FloorGainTokens.colors
    val primary = MaterialTheme.colorScheme.primary
    val sky = ext.sky
    val amber = ext.amber
    val bodyInk = MaterialTheme.colorScheme.onSurface
    val floorColor = ext.emeraldGlow.copy(alpha = 0.55f)

    val cycleMs = (eccentricSeconds.coerceIn(2, 4) * 1000)
    val transition = rememberInfiniteTransition(label = "form_$animationKey")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = cycleMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "phase"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ext.cardSubtle)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FgEyebrow("Animated Form Guide", color = sky)
            Text(
                text = if (animationKey == "hollow") "Isometric Hold"
                else "${eccentricSeconds}s Down · Control Up",
                style = MaterialTheme.typography.labelMedium,
                color = amber
            )
        }
        Spacer(Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val floorY = h * 0.84f
                val limbW = 4.5.dp.toPx()
                val torsoW = 6.dp.toPx()
                val headR = 7.dp.toPx()

                // Floor mat line
                drawLine(
                    color = floorColor,
                    start = Offset(w * 0.08f, floorY),
                    end = Offset(w * 0.92f, floorY),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )

                fun joint(p: Offset, color: Color = primary) =
                    drawCircle(color = color, radius = 3.8.dp.toPx(), center = p)

                fun seg(a: Offset, b: Offset, color: Color = bodyInk, width: Float = limbW) =
                    drawLine(color = color, start = a, end = b, strokeWidth = width, cap = StrokeCap.Round)

                when (animationKey) {
                    "pushup", "diamond" -> {
                        val drop = phase * (h * 0.24f)
                        val foot = Offset(w * 0.20f, floorY - 3.dp.toPx())
                        val hand = Offset(w * (if (animationKey == "diamond") 0.66f else 0.70f), floorY - 3.dp.toPx())
                        val shoulder = Offset(w * 0.67f, floorY - h * 0.42f + drop)
                        val hip = Offset(w * 0.43f, floorY - h * 0.22f + drop * 0.55f)
                        val elbow = Offset(
                            w * (if (animationKey == "diamond") 0.63f else 0.60f),
                            (hand.y + shoulder.y) / 2f + 2.dp.toPx()
                        )
                        val head = Offset(shoulder.x + 15.dp.toPx(), shoulder.y - 6.dp.toPx())

                        seg(foot, hip)
                        seg(hip, shoulder, bodyInk, torsoW)
                        seg(shoulder, elbow, sky)
                        seg(elbow, hand, sky)
                        drawCircle(bodyInk, headR, head)
                        joint(hip); joint(shoulder); joint(elbow, sky)
                        if (animationKey == "diamond") {
                            drawCircle(amber.copy(alpha = 0.7f), 6.dp.toPx(), hand)
                        }
                    }

                    "pike" -> {
                        val drop = phase * (h * 0.16f)
                        val foot = Offset(w * 0.22f, floorY - 3.dp.toPx())
                        val hip = Offset(w * 0.48f, floorY - h * 0.66f + drop * 0.2f)
                        val hand = Offset(w * 0.74f, floorY - 3.dp.toPx())
                        val shoulder = Offset(w * 0.66f, floorY - h * 0.36f + drop)
                        val elbow = Offset(w * 0.76f, (shoulder.y + hand.y) / 2f)
                        val head = Offset(shoulder.x + 9.dp.toPx(), shoulder.y + 12.dp.toPx())

                        seg(foot, hip)
                        seg(hip, shoulder, bodyInk, torsoW)
                        seg(shoulder, elbow, sky)
                        seg(elbow, hand, sky)
                        drawCircle(bodyInk, headR, head)
                        joint(hip, amber); joint(shoulder); joint(elbow, sky)
                    }

                    "nordic" -> {
                        val lean = phase * 0.55f
                        val ankle = Offset(w * 0.28f, floorY - 4.dp.toPx())
                        val knee = Offset(w * 0.46f, floorY - 4.dp.toPx())
                        val hip = Offset(
                            knee.x - (lean * w * 0.12f),
                            knee.y - h * 0.30f + (lean * h * 0.08f)
                        )
                        val shoulder = Offset(
                            hip.x - (lean * w * 0.13f),
                            hip.y - h * 0.30f + (lean * h * 0.12f)
                        )
                        val head = Offset(shoulder.x - (lean * 8.dp.toPx()), shoulder.y - 12.dp.toPx())

                        seg(ankle, knee)
                        seg(knee, hip, sky)
                        seg(hip, shoulder, bodyInk, torsoW)
                        drawCircle(bodyInk, headR, head)
                        joint(knee, amber); joint(hip); joint(shoulder)
                    }

                    "superman" -> {
                        val lift = phase * (h * 0.20f)
                        val hip = Offset(w * 0.48f, floorY - 6.dp.toPx())
                        val chest = Offset(w * 0.68f, floorY - 8.dp.toPx() - lift)
                        val knee = Offset(w * 0.32f, floorY - 6.dp.toPx() - lift * 0.6f)
                        val ankle = Offset(w * 0.18f, floorY - 8.dp.toPx() - lift)
                        val elbow = Offset(w * (0.78f - phase * 0.15f), chest.y - 10.dp.toPx())
                        val hand = Offset(elbow.x + 12.dp.toPx(), elbow.y - 4.dp.toPx())
                        val head = Offset(chest.x + 14.dp.toPx(), chest.y - 5.dp.toPx())

                        seg(ankle, knee); seg(knee, hip)
                        seg(hip, chest, bodyInk, torsoW)
                        seg(chest, elbow, sky); seg(elbow, hand, sky)
                        drawCircle(bodyInk, headR, head)
                        joint(hip); joint(chest, amber); joint(elbow, sky)
                    }

                    "walkout" -> {
                        val walk = phase * (w * 0.18f)
                        val shoulder = Offset(w * 0.28f, floorY - 7.dp.toPx())
                        val head = Offset(w * 0.18f, floorY - 12.dp.toPx())
                        val hip = Offset(w * 0.50f, floorY - h * 0.34f + (phase * h * 0.08f))
                        val knee = Offset(w * 0.66f + walk * 0.45f, floorY - h * 0.26f + (phase * h * 0.14f))
                        val heel = Offset(w * 0.70f + walk, floorY - 3.dp.toPx())

                        seg(shoulder, hip, bodyInk, torsoW)
                        seg(hip, knee, sky)
                        seg(knee, heel, sky)
                        drawCircle(bodyInk, headR, head)
                        joint(hip, amber); joint(knee); joint(heel, primary)
                    }

                    "sl_bridge" -> {
                        val lift = phase * (h * 0.34f)
                        val shoulder = Offset(w * 0.26f, floorY - 7.dp.toPx())
                        val head = Offset(w * 0.17f, floorY - 12.dp.toPx())
                        val hip = Offset(w * 0.48f, floorY - 10.dp.toPx() - lift)
                        val knee = Offset(w * 0.66f, floorY - h * 0.34f - lift * 0.3f)
                        val foot = Offset(w * 0.72f, floorY - 3.dp.toPx())
                        val raisedFoot = Offset(w * 0.80f, hip.y - h * 0.22f - lift * 0.2f)

                        seg(shoulder, hip, bodyInk, torsoW)
                        seg(hip, knee); seg(knee, foot)
                        seg(hip, raisedFoot, sky)
                        drawCircle(bodyInk, headR, head)
                        joint(hip, amber); joint(raisedFoot, sky)
                    }

                    else -> { // hollow hold
                        val tremor = phase * 3.dp.toPx()
                        val lowBack = Offset(w * 0.48f, floorY - 5.dp.toPx())
                        val shoulder = Offset(w * 0.32f, floorY - 18.dp.toPx() - tremor)
                        val head = Offset(w * 0.25f, floorY - 26.dp.toPx() - tremor)
                        val arm = Offset(w * 0.12f, floorY - 30.dp.toPx() - tremor)
                        val feet = Offset(w * 0.84f, floorY - 24.dp.toPx() - tremor)

                        seg(arm, shoulder, sky)
                        seg(shoulder, lowBack, bodyInk, torsoW)
                        seg(lowBack, feet, sky)
                        drawCircle(bodyInk, headR, head)
                        joint(lowBack, primary)
                    }
                }
            }
        }

        // Tempo progress bar synced directly to eccentric phase
        FgProgressBar(
            progress = phase,
            brush = Brush.horizontalGradient(listOf(primary, sky, amber)),
            heightDp = 5
        )
    }
}
