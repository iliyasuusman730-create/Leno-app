package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.ui.components.lesson.WhiteboardEraserSize
import com.example.ui.components.lesson.WhiteboardPenColors
import com.example.ui.components.lesson.WhiteboardPenSize
import com.example.ui.components.lesson.WhiteboardPenStabilizer
import com.example.ui.components.lesson.buildSmoothComposePath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WhiteboardSmoothingTest {

    @Test
    fun penColorsAndSizesMatchSchoolWhiteboardSpec() {
        assertEquals(
            listOf("Black", "Red", "Blue", "Green", "Yellow"),
            WhiteboardPenColors.map { it.name }
        )
        assertEquals(Color.Black, WhiteboardPenColors.first().color)

        assertTrue(WhiteboardPenSize.SMALL.widthDp < WhiteboardPenSize.MEDIUM.widthDp)
        assertTrue(WhiteboardPenSize.MEDIUM.widthDp < WhiteboardPenSize.BIG.widthDp)
        assertTrue(WhiteboardPenSize.BIG.widthDp >= 12f)

        assertTrue(WhiteboardEraserSize.SMALL.widthDp < WhiteboardEraserSize.BIG.widthDp)
    }

    @Test
    fun stabilizerSuppressesMicroHandshakeAndSmoothsDeviation() {
        val stabilizer = WhiteboardPenStabilizer(
            startPoint = Offset(100f, 100f),
            minInputStepPx = 5f,
            minEmitStepPx = 2f
        )

        // Handshake jitter < 5px should be ignored completely
        assertFalse(stabilizer.addRawPoint(Offset(102f, 101f)))
        assertFalse(stabilizer.addRawPoint(Offset(98f, 99f)))
        assertEquals(1, stabilizer.snapshot().size)

        // Genuine stroke downward with slight horizontal wobble
        assertTrue(stabilizer.addRawPoint(Offset(106f, 120f)))
        assertTrue(stabilizer.addRawPoint(Offset(94f, 140f)))
        assertTrue(stabilizer.addRawPoint(Offset(104f, 160f)))

        val completed = stabilizer.finish(Offset(100f, 180f))
        assertTrue(completed.size >= 4)

        // Verify EMA damped the ±6px horizontal wobble
        val middlePoints = completed.drop(1).dropLast(1)
        assertTrue(middlePoints.all { kotlin.math.abs(it.x - 100f) < 5.5f })
    }

    @Test
    fun buildSmoothPathsHandleEdgeCasesSafely() {
        org.junit.Assert.assertNotNull(buildSmoothComposePath(emptyList()))
        org.junit.Assert.assertNotNull(buildSmoothComposePath(listOf(Offset(10f, 10f))))
        org.junit.Assert.assertNotNull(buildSmoothComposePath(listOf(Offset(0f, 0f), Offset(20f, 20f))))
        org.junit.Assert.assertNotNull(
            buildSmoothComposePath(
                listOf(
                    Offset(0f, 0f),
                    Offset(20f, 40f),
                    Offset(45f, 15f),
                    Offset(80f, 60f)
                )
            )
        )
        org.junit.Assert.assertNotNull(
            com.example.ui.components.lesson.buildSmoothAndroidPath(
                listOf(Offset(0f, 0f), Offset(25f, 50f), Offset(60f, 20f)),
                scaleX = 2f,
                scaleY = 2f
            )
        )
    }
}
