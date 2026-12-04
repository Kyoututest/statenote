package com.example

import androidx.compose.ui.geometry.Offset
import com.example.ui.screens.CanvasViewportMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `clampPanOffset keeps page centered when scaled page fits inside viewport`() {
        val clampedAt1x = CanvasViewportMath.clampPanOffset(
            rawPan = Offset(250f, -300f),
            zoom = 1.0f,
            basePageWidth = 800f,
            basePageHeight = 1100f,
            viewportWidth = 1080f,
            viewportHeight = 1600f
        )
        assertEquals(0f, clampedAt1x.x, 0.01f)
        assertEquals(0f, clampedAt1x.y, 0.01f)

        val clampedAtHalf = CanvasViewportMath.clampPanOffset(
            rawPan = Offset(-120f, 180f),
            zoom = CanvasViewportMath.MIN_ZOOM,
            basePageWidth = 800f,
            basePageHeight = 1100f,
            viewportWidth = 1080f,
            viewportHeight = 1600f
        )
        assertEquals(0f, clampedAtHalf.x, 0.01f)
        assertEquals(0f, clampedAtHalf.y, 0.01f)
    }

    @Test
    fun `clampPanOffset stops strictly at all four page corners when zoomed`() {
        val baseW = 800f
        val baseH = 1100f
        val viewW = 1080f
        val viewH = 1600f

        for (zoom in listOf(2.5f, 4.0f, CanvasViewportMath.MAX_ZOOM)) {
            val expectedMaxX = (baseW * zoom - viewW) * 0.5f
            val expectedMaxY = (baseH * zoom - viewH) * 0.5f
            assertTrue(expectedMaxX > 0f)
            assertTrue(expectedMaxY > 0f)

            val topLeft = CanvasViewportMath.clampPanOffset(
                rawPan = Offset(99999f, 99999f),
                zoom = zoom,
                basePageWidth = baseW,
                basePageHeight = baseH,
                viewportWidth = viewW,
                viewportHeight = viewH
            )
            assertEquals(expectedMaxX, topLeft.x, 0.01f)
            assertEquals(expectedMaxY, topLeft.y, 0.01f)

            val bottomRight = CanvasViewportMath.clampPanOffset(
                rawPan = Offset(-99999f, -99999f),
                zoom = zoom,
                basePageWidth = baseW,
                basePageHeight = baseH,
                viewportWidth = viewW,
                viewportHeight = viewH
            )
            assertEquals(-expectedMaxX, bottomRight.x, 0.01f)
            assertEquals(-expectedMaxY, bottomRight.y, 0.01f)

            // Verify actual scaled page edges touch viewport edges at limit
            val scaledLeftAtTopLeft = viewW * 0.5f + topLeft.x - (baseW * zoom) * 0.5f
            val scaledTopAtTopLeft = viewH * 0.5f + topLeft.y - (baseH * zoom) * 0.5f
            assertEquals(0f, scaledLeftAtTopLeft, 0.01f)
            assertEquals(0f, scaledTopAtTopLeft, 0.01f)

            val scaledRightAtBottomRight = viewW * 0.5f + bottomRight.x + (baseW * zoom) * 0.5f
            val scaledBottomAtBottomRight = viewH * 0.5f + bottomRight.y + (baseH * zoom) * 0.5f
            assertEquals(viewW, scaledRightAtBottomRight, 0.01f)
            assertEquals(viewH, scaledBottomAtBottomRight, 0.01f)
        }
    }

    @Test
    fun `clampPanOffset locks X when only height exceeds viewport`() {
        val clamped = CanvasViewportMath.clampPanOffset(
            rawPan = Offset(400f, 500f),
            zoom = 1.3f,
            basePageWidth = 700f,   // 700 * 1.3 = 910 < 1080 -> maxPanX = 0
            basePageHeight = 1400f, // 1400 * 1.3 = 1820 > 1600 -> maxPanY = 110
            viewportWidth = 1080f,
            viewportHeight = 1600f
        )
        assertEquals(0f, clamped.x, 0.01f)
        assertEquals(110f, clamped.y, 0.01f)
    }

    @Test
    fun `screenToPagePoint maps container coordinates accurately across zoom and pan`() {
        val pageW = 1200f
        val pageH = 1600f
        val fitScale = 0.75f
        val baseW = pageW * fitScale // 900f
        val baseH = pageH * fitScale // 1200f
        val viewW = 1080f
        val viewH = 1600f

        // At 1x zoom with zero pan, container center maps to page center
        val center1x = CanvasViewportMath.screenToPagePoint(
            containerPos = Offset(viewW * 0.5f, viewH * 0.5f),
            zoom = 1f,
            panOffset = Offset.Zero,
            containerWidth = viewW,
            containerHeight = viewH,
            basePageWidth = baseW,
            basePageHeight = baseH,
            fitScale = fitScale,
            pageWidth = pageW,
            pageHeight = pageH
        )
        assertEquals(600f, center1x.x, 0.01f)
        assertEquals(800f, center1x.y, 0.01f)

        // At 10x zoom panned to the top-left corner limit, (0, 0) on screen maps to (0, 0) on page
        val zoom = CanvasViewportMath.MAX_ZOOM
        val topLeftPan = CanvasViewportMath.clampPanOffset(
            rawPan = Offset(99999f, 99999f),
            zoom = zoom,
            basePageWidth = baseW,
            basePageHeight = baseH,
            viewportWidth = viewW,
            viewportHeight = viewH
        )
        val topLeftPagePt = CanvasViewportMath.screenToPagePoint(
            containerPos = Offset.Zero,
            zoom = zoom,
            panOffset = topLeftPan,
            containerWidth = viewW,
            containerHeight = viewH,
            basePageWidth = baseW,
            basePageHeight = baseH,
            fitScale = fitScale,
            pageWidth = pageW,
            pageHeight = pageH
        )
        assertEquals(0f, topLeftPagePt.x, 0.05f)
        assertEquals(0f, topLeftPagePt.y, 0.05f)
    }
}

