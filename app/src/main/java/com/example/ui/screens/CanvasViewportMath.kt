package com.example.ui.screens

import androidx.compose.ui.geometry.Offset
import com.example.model.StrokePoint

object CanvasViewportMath {
    const val MIN_ZOOM = 0.5f
    const val MAX_ZOOM = 10.0f

    fun clampPanOffset(
        rawPan: Offset,
        zoom: Float,
        basePageWidth: Float,
        basePageHeight: Float,
        viewportWidth: Float,
        viewportHeight: Float
    ): Offset {
        if (viewportWidth <= 0f || viewportHeight <= 0f) return Offset.Zero
        val maxPanX = ((basePageWidth * zoom - viewportWidth) * 0.5f).coerceAtLeast(0f)
        val maxPanY = ((basePageHeight * zoom - viewportHeight) * 0.5f).coerceAtLeast(0f)
        return Offset(
            x = rawPan.x.coerceIn(-maxPanX, maxPanX),
            y = rawPan.y.coerceIn(-maxPanY, maxPanY)
        )
    }

    fun screenToPagePoint(
        containerPos: Offset,
        zoom: Float,
        panOffset: Offset,
        containerWidth: Float,
        containerHeight: Float,
        basePageWidth: Float,
        basePageHeight: Float,
        fitScale: Float,
        pageWidth: Float,
        pageHeight: Float
    ): StrokePoint {
        val safeZoom = zoom.coerceAtLeast(0.01f)
        val safeScale = fitScale.coerceAtLeast(0.0001f)
        val centerX = containerWidth * 0.5f
        val centerY = containerHeight * 0.5f
        val unzoomedX = (containerPos.x - centerX - panOffset.x) / safeZoom + basePageWidth * 0.5f
        val unzoomedY = (containerPos.y - centerY - panOffset.y) / safeZoom + basePageHeight * 0.5f
        val px = (unzoomedX / safeScale).coerceIn(0f, pageWidth)
        val py = (unzoomedY / safeScale).coerceIn(0f, pageHeight)
        return StrokePoint(px, py)
    }
}
