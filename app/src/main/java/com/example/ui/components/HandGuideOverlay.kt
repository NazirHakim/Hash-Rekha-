package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import com.example.data.model.PalmSide

/**
 * Draws an anatomical open-palm outline guide over the camera viewfinder.
 * For RIGHT palm facing the camera, thumb is on the left.
 * For LEFT palm facing the camera, thumb is on the right (mirrored).
 */
@Composable
fun HandGuideOverlay(
    palmSide: PalmSide,
    guideColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Dim outer vignette subtly outside the palm region
        drawRect(color = Color.Black.copy(alpha = 0.24f))

        val mirrorX = if (palmSide == PalmSide.LEFT) -1f else 1f
        val pivot = Offset(w / 2f, h / 2f)

        scale(scaleX = mirrorX, scaleY = 1f, pivot = pivot) {
            val handPath = Path().apply {
                // Start at left wrist
                moveTo(w * 0.36f, h * 0.88f)
                lineTo(w * 0.34f, h * 0.72f)
                // Thumb extending to the left
                cubicTo(
                    w * 0.25f, h * 0.64f,
                    w * 0.14f, h * 0.54f,
                    w * 0.15f, h * 0.45f
                )
                cubicTo(
                    w * 0.16f, h * 0.40f,
                    w * 0.23f, h * 0.41f,
                    w * 0.28f, h * 0.48f
                )
                lineTo(w * 0.34f, h * 0.53f)
                // Index finger
                lineTo(w * 0.33f, h * 0.23f)
                cubicTo(
                    w * 0.33f, h * 0.17f,
                    w * 0.41f, h * 0.17f,
                    w * 0.41f, h * 0.23f
                )
                lineTo(w * 0.42f, h * 0.41f)
                // Middle finger
                lineTo(w * 0.44f, h * 0.17f)
                cubicTo(
                    w * 0.44f, h * 0.11f,
                    w * 0.53f, h * 0.11f,
                    w * 0.53f, h * 0.17f
                )
                lineTo(w * 0.53f, h * 0.40f)
                // Ring finger
                lineTo(w * 0.56f, h * 0.20f)
                cubicTo(
                    w * 0.56f, h * 0.14f,
                    w * 0.64f, h * 0.14f,
                    w * 0.64f, h * 0.20f
                )
                lineTo(w * 0.63f, h * 0.43f)
                // Pinky finger
                lineTo(w * 0.67f, h * 0.29f)
                cubicTo(
                    w * 0.67f, h * 0.24f,
                    w * 0.75f, h * 0.24f,
                    w * 0.74f, h * 0.30f
                )
                lineTo(w * 0.71f, h * 0.58f)
                // Outer percussion edge down to wrist
                cubicTo(
                    w * 0.72f, h * 0.70f,
                    w * 0.66f, h * 0.77f,
                    w * 0.64f, h * 0.88f
                )
            }

            drawPath(
                path = handPath,
                color = guideColor,
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                )
            )
        }
    }
}
