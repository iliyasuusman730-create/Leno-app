package com.example.ui.components.lesson

import android.graphics.Path as AndroidPath
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import kotlin.math.hypot

enum class WhiteboardPenSize(val label: String, val widthDp: Float) {
    SMALL("Small", 3.5f),
    MEDIUM("Medium", 7.5f),
    BIG("Big", 13.5f)
}

enum class WhiteboardEraserSize(val label: String, val widthDp: Float) {
    SMALL("Small", 16f),
    BIG("Big", 36f)
}

data class WhiteboardColorOption(
    val name: String,
    val color: Color
)

val WhiteboardPenColors = listOf(
    WhiteboardColorOption("Black", Color.Black),
    WhiteboardColorOption("Red", Color(0xFFDC2626)),
    WhiteboardColorOption("Blue", Color(0xFF2563EB)),
    WhiteboardColorOption("Green", Color(0xFF16A34A)),
    WhiteboardColorOption("Yellow", Color(0xFFEAB308))
)

/**
 * Adaptive Exponential Moving Average (EMA) pen stabilizer that filters hand tremor
 * and micro-jitter while preserving responsive tracking for fast letter strokes.
 */
class WhiteboardPenStabilizer(
    startPoint: Offset,
    private val minInputStepPx: Float = 4.5f,
    private val minEmitStepPx: Float = 2.5f
) {
    private val recordedPoints = mutableListOf(startPoint)
    private var stabilizedPoint: Offset = startPoint
    private var hasMovedSignificantly: Boolean = false

    fun addRawPoint(rawPoint: Offset): Boolean {
        val dist = hypot(
            (rawPoint.x - stabilizedPoint.x).toDouble(),
            (rawPoint.y - stabilizedPoint.y).toDouble()
        ).toFloat()

        if (dist < minInputStepPx) {
            return false
        }

        hasMovedSignificantly = true
        val alpha = when {
            dist > 32f -> 0.68f
            dist > 14f -> 0.50f
            else -> 0.36f
        }

        val nextStabilized = Offset(
            x = stabilizedPoint.x + (rawPoint.x - stabilizedPoint.x) * alpha,
            y = stabilizedPoint.y + (rawPoint.y - stabilizedPoint.y) * alpha
        )
        stabilizedPoint = nextStabilized

        val lastRecorded = recordedPoints.last()
        val emitDist = hypot(
            (nextStabilized.x - lastRecorded.x).toDouble(),
            (nextStabilized.y - lastRecorded.y).toDouble()
        ).toFloat()

        if (emitDist >= minEmitStepPx) {
            recordedPoints.add(nextStabilized)
            return true
        }
        return false
    }

    fun finish(endPoint: Offset): List<Offset> {
        if (hasMovedSignificantly) {
            val tailDist = hypot(
                (endPoint.x - stabilizedPoint.x).toDouble(),
                (endPoint.y - stabilizedPoint.y).toDouble()
            ).toFloat()
            if (tailDist > 2f) {
                val smoothEnd = Offset(
                    x = stabilizedPoint.x * 0.35f + endPoint.x * 0.65f,
                    y = stabilizedPoint.y * 0.35f + endPoint.y * 0.65f
                )
                val lastRecorded = recordedPoints.last()
                val emitDist = hypot(
                    (smoothEnd.x - lastRecorded.x).toDouble(),
                    (smoothEnd.y - lastRecorded.y).toDouble()
                ).toFloat()
                if (emitDist >= 1.5f) {
                    recordedPoints.add(smoothEnd)
                }
            }
        }
        return recordedPoints.toList()
    }

    fun snapshot(): List<Offset> = recordedPoints.toList()
}

/**
 * Builds a C1-continuous quadratic Bezier spline for Compose Canvas rendering.
 */
fun buildSmoothComposePath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points[0].x, points[0].y)
    if (points.size == 2) {
        path.lineTo(points[1].x, points[1].y)
        return path
    }
    for (i in 1 until points.size - 1) {
        val current = points[i]
        val next = points[i + 1]
        val midX = (current.x + next.x) / 2f
        val midY = (current.y + next.y) / 2f
        path.quadraticTo(current.x, current.y, midX, midY)
    }
    val last = points.last()
    path.lineTo(last.x, last.y)
    return path
}

/**
 * Builds an identical scaled quadratic Bezier spline for Android Bitmap export.
 */
fun buildSmoothAndroidPath(
    points: List<Offset>,
    scaleX: Float,
    scaleY: Float
): AndroidPath {
    val path = AndroidPath()
    if (points.isEmpty()) return path
    path.moveTo(points[0].x * scaleX, points[0].y * scaleY)
    if (points.size == 2) {
        path.lineTo(points[1].x * scaleX, points[1].y * scaleY)
        return path
    }
    for (i in 1 until points.size - 1) {
        val currentX = points[i].x * scaleX
        val currentY = points[i].y * scaleY
        val nextX = points[i + 1].x * scaleX
        val nextY = points[i + 1].y * scaleY
        val midX = (currentX + nextX) / 2f
        val midY = (currentY + nextY) / 2f
        path.quadTo(currentX, currentY, midX, midY)
    }
    val last = points.last()
    path.lineTo(last.x * scaleX, last.y * scaleY)
    return path
}
