package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.model.ImageItem
import com.example.model.PageContent
import com.example.model.PaperPresets
import com.example.model.PaperTemplate
import com.example.model.PenStyle
import com.example.model.ShapeItem
import com.example.model.ShapeKind
import com.example.model.StrokeItem
import com.example.model.StrokePoint
import com.example.model.TextBoxItem
import com.example.ui.viewmodel.LassoSelection
import java.io.File
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

data class LaserPoint(
    val x: Float,
    val y: Float,
    val timestampMs: Long
)

@Composable
fun PageCanvasContent(
    pageWidth: Float,
    pageHeight: Float,
    paperColorHex: Long,
    templateName: String,
    pdfBitmap: Bitmap?,
    content: PageContent,
    activeStroke: StrokeItem? = null,
    activeShape: ShapeItem? = null,
    lassoPath: List<StrokePoint> = emptyList(),
    selection: LassoSelection = LassoSelection(),
    laserPoints: List<LaserPoint> = emptyList(),
    laserNowMs: Long = 0L,
    modifier: Modifier = Modifier
) {
    val imageBitmaps = remember(content.images) {
        content.images.associate { img ->
            img.id to runCatching {
                val f = File(img.filePath)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
            }.getOrNull()
        }
    }

    val pdfImageBitmap = remember(pdfBitmap) {
        pdfBitmap?.asImageBitmap()
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val sx = size.width / pageWidth.coerceAtLeast(1f)
        val sy = size.height / pageHeight.coerceAtLeast(1f)

        // 1. Background: PDF page or Paper color + template
        if (pdfImageBitmap != null) {
            drawImage(
                image = pdfImageBitmap,
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))
            )
        } else {
            drawRect(color = Color(paperColorHex))
            drawPaperTemplate(
                width = size.width,
                height = size.height,
                scale = sx,
                paperColorHex = paperColorHex,
                templateName = templateName
            )
        }

        // 2. Inserted Images
        for (img in content.images) {
            val bmp = imageBitmaps[img.id]
            if (bmp != null) {
                drawImage(
                    image = bmp,
                    dstOffset = IntOffset((img.x * sx).roundToInt(), (img.y * sy).roundToInt()),
                    dstSize = IntSize(
                        (img.width * sx).roundToInt().coerceAtLeast(1),
                        (img.height * sy).roundToInt().coerceAtLeast(1)
                    )
                )
            }
            if (img.id in selection.imageIds) {
                drawSelectionBox(img.x * sx, img.y * sy, img.width * sx, img.height * sy)
            }
        }

        // 3. Highlighter strokes (drawn beneath pen ink)
        for (stroke in content.strokes) {
            if (stroke.isHighlighter) {
                drawVectorStroke(stroke, sx, sy, isSelected = stroke.id in selection.strokeIds)
            }
        }
        if (activeStroke != null && activeStroke.isHighlighter) {
            drawVectorStroke(activeStroke, sx, sy, isSelected = false)
        }

        // 4. Pen strokes
        for (stroke in content.strokes) {
            if (!stroke.isHighlighter) {
                drawVectorStroke(stroke, sx, sy, isSelected = stroke.id in selection.strokeIds)
            }
        }
        if (activeStroke != null && !activeStroke.isHighlighter) {
            drawVectorStroke(activeStroke, sx, sy, isSelected = false)
        }

        // 5. Shapes
        for (shape in content.shapes) {
            drawVectorShape(shape, sx, sy, isSelected = shape.id in selection.shapeIds)
        }
        if (activeShape != null) {
            drawVectorShape(activeShape, sx, sy, isSelected = false)
        }

        // 6. Text annotations
        for (tb in content.texts) {
            drawTextBox(tb, sx, sy, isSelected = tb.id in selection.textIds)
        }

        // 7. Active Lasso Loop
        if (lassoPath.size >= 2) {
            val path = Path().apply {
                moveTo(lassoPath[0].x * sx, lassoPath[0].y * sy)
                for (i in 1 until lassoPath.size) {
                    lineTo(lassoPath[i].x * sx, lassoPath[i].y * sy)
                }
            }
            drawPath(
                path = path,
                color = Color(0xFF60A5FA),
                style = Stroke(
                    width = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
            )
        }

        // 8. Laser Pointer Trail
        if (laserPoints.size >= 2) {
            for (i in 1 until laserPoints.size) {
                val p1 = laserPoints[i - 1]
                val p2 = laserPoints[i]
                val age = (laserNowMs - p2.timestampMs).coerceAtLeast(0L)
                val alpha = (1f - age / 1400f).coerceIn(0f, 1f)
                if (alpha > 0.02f) {
                    drawLine(
                        color = Color(0xFFFB7185).copy(alpha = alpha * 0.45f),
                        start = Offset(p1.x * sx, p1.y * sy),
                        end = Offset(p2.x * sx, p2.y * sy),
                        strokeWidth = 18f * sx.coerceIn(0.4f, 2f),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color.White.copy(alpha = alpha),
                        start = Offset(p1.x * sx, p1.y * sy),
                        end = Offset(p2.x * sx, p2.y * sy),
                        strokeWidth = 6f * sx.coerceIn(0.4f, 2f),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawPaperTemplate(
    width: Float,
    height: Float,
    scale: Float,
    paperColorHex: Long,
    templateName: String
) {
    val template = PaperTemplate.entries.firstOrNull { it.name == templateName } ?: PaperTemplate.BLANK
    if (template == PaperTemplate.BLANK) return

    val lineColor = Color(PaperPresets.patternLineColor(paperColorHex))
    val spacing = (44f * scale).coerceAtLeast(4f)
    val strokeW = (1.3f * scale).coerceAtLeast(0.7f)

    when (template) {
        PaperTemplate.DOTS -> {
            val r = (2.1f * scale).coerceAtLeast(0.9f)
            var y = spacing
            while (y < height - spacing * 0.4f) {
                var x = spacing
                while (x < width - spacing * 0.4f) {
                    drawCircle(color = lineColor, radius = r, center = Offset(x, y))
                    x += spacing
                }
                y += spacing
            }
        }
        PaperTemplate.RULED -> {
            var y = spacing * 2f
            while (y < height - spacing * 0.5f) {
                drawLine(
                    color = lineColor,
                    start = Offset(spacing, y),
                    end = Offset(width - spacing, y),
                    strokeWidth = strokeW
                )
                y += spacing
            }
        }
        PaperTemplate.GRID -> {
            var x = spacing
            while (x < width) {
                drawLine(color = lineColor, start = Offset(x, 0f), end = Offset(x, height), strokeWidth = strokeW)
                x += spacing
            }
            var y = spacing
            while (y < height) {
                drawLine(color = lineColor, start = Offset(0f, y), end = Offset(width, y), strokeWidth = strokeW)
                y += spacing
            }
        }
        PaperTemplate.CORNELL -> {
            val headerY = height * 0.13f
            val cueX = width * 0.28f
            val summaryY = height * 0.82f
            val dividerW = strokeW * 1.8f
            val accentColor = if (PaperPresets.isDarkPaper(paperColorHex)) {
                Color(0xFF3B4760)
            } else {
                Color(0xFF94A3B8)
            }
            drawLine(accentColor, Offset(0f, headerY), Offset(width, headerY), strokeWidth = dividerW)
            drawLine(accentColor, Offset(cueX, headerY), Offset(cueX, summaryY), strokeWidth = dividerW)
            drawLine(accentColor, Offset(0f, summaryY), Offset(width, summaryY), strokeWidth = dividerW)
            var y = headerY + spacing
            while (y < summaryY - spacing * 0.4f) {
                drawLine(
                    color = lineColor,
                    start = Offset(cueX + spacing * 0.4f, y),
                    end = Offset(width - spacing * 0.6f, y),
                    strokeWidth = strokeW
                )
                y += spacing
            }
        }
        PaperTemplate.BLANK -> Unit
    }
}

private fun DrawScope.drawVectorStroke(
    stroke: StrokeItem,
    sx: Float,
    sy: Float,
    isSelected: Boolean
) {
    if (stroke.points.isEmpty()) return
    val baseColor = Color(stroke.colorHex).copy(alpha = stroke.alpha.coerceIn(0.05f, 1f))
    val widthPx = (stroke.strokeWidth * sx).coerceAtLeast(1.2f)
    val effectiveWidth = when {
        stroke.isHighlighter -> widthPx
        stroke.penStyle == PenStyle.BRUSH -> widthPx * 1.25f
        else -> widthPx
    }

    if (stroke.points.size == 1) {
        val p = stroke.points.first()
        drawCircle(
            color = baseColor,
            radius = effectiveWidth * 0.5f,
            center = Offset(p.x * sx, p.y * sy)
        )
        return
    }

    val path = Path().apply {
        val pts = stroke.points
        moveTo(pts[0].x * sx, pts[0].y * sy)
        for (i in 1 until pts.size - 1) {
            val midX = (pts[i].x + pts[i + 1].x) * 0.5f * sx
            val midY = (pts[i].y + pts[i + 1].y) * 0.5f * sy
            quadraticTo(pts[i].x * sx, pts[i].y * sy, midX, midY)
        }
        val last = pts.last()
        lineTo(last.x * sx, last.y * sy)
    }

    if (isSelected) {
        drawPath(
            path = path,
            color = Color(0xFF60A5FA).copy(alpha = 0.45f),
            style = Stroke(
                width = effectiveWidth + 10f * sx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }

    drawPath(
        path = path,
        color = baseColor,
        style = Stroke(
            width = effectiveWidth,
            cap = if (stroke.isHighlighter) StrokeCap.Square else StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

private fun DrawScope.drawVectorShape(
    shape: ShapeItem,
    sx: Float,
    sy: Float,
    isSelected: Boolean
) {
    val color = Color(shape.colorHex)
    val strokeW = (shape.strokeWidth * sx).coerceAtLeast(1.5f)
    val x1 = shape.startX * sx
    val y1 = shape.startY * sy
    val x2 = shape.endX * sx
    val y2 = shape.endY * sy
    val left = min(x1, x2)
    val top = min(y1, y2)
    val right = max(x1, x2)
    val bottom = max(y1, y2)

    if (isSelected) {
        drawSelectionBox(left - 6f, top - 6f, (right - left) + 12f, (bottom - top) + 12f)
    }

    when (shape.kind) {
        ShapeKind.LINE -> drawLine(color, Offset(x1, y1), Offset(x2, y2), strokeWidth = strokeW, cap = StrokeCap.Round)
        ShapeKind.ARROW -> {
            drawLine(color, Offset(x1, y1), Offset(x2, y2), strokeWidth = strokeW, cap = StrokeCap.Round)
            val angle = atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())
            val headLen = (strokeW * 4.2f).coerceIn(14f, 44f)
            val a1 = angle - Math.PI / 6
            val a2 = angle + Math.PI / 6
            drawLine(
                color,
                Offset(x2, y2),
                Offset((x2 - headLen * cos(a1)).toFloat(), (y2 - headLen * sin(a1)).toFloat()),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
            drawLine(
                color,
                Offset(x2, y2),
                Offset((x2 - headLen * cos(a2)).toFloat(), (y2 - headLen * sin(a2)).toFloat()),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
        ShapeKind.RECTANGLE -> {
            drawRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size((right - left).coerceAtLeast(1f), (bottom - top).coerceAtLeast(1f)),
                style = Stroke(width = strokeW, join = StrokeJoin.Round)
            )
        }
        ShapeKind.OVAL -> {
            drawOval(
                color = color,
                topLeft = Offset(left, top),
                size = Size((right - left).coerceAtLeast(1f), (bottom - top).coerceAtLeast(1f)),
                style = Stroke(width = strokeW)
            )
        }
        ShapeKind.TRIANGLE -> {
            val path = Path().apply {
                moveTo((left + right) * 0.5f, top)
                lineTo(right, bottom)
                lineTo(left, bottom)
                close()
            }
            drawPath(path, color = color, style = Stroke(width = strokeW, join = StrokeJoin.Round))
        }
    }
}

@Suppress("DEPRECATION")
private fun DrawScope.drawTextBox(
    tb: TextBoxItem,
    sx: Float,
    sy: Float,
    isSelected: Boolean
) {
    if (tb.text.isBlank()) return
    drawIntoCanvas { canvas ->
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tb.colorHex.toInt()
            textSize = (tb.fontSize * sx).coerceAtLeast(6f)
            typeface = Typeface.DEFAULT
        }
        val boxW = (tb.width * sx).toInt().coerceAtLeast(40)
        val layout = StaticLayout.Builder
            .obtain(tb.text, 0, tb.text.length, textPaint, boxW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .build()
        canvas.nativeCanvas.save()
        canvas.nativeCanvas.translate(tb.x * sx, tb.y * sy)
        layout.draw(canvas.nativeCanvas)
        canvas.nativeCanvas.restore()

        if (isSelected) {
            drawSelectionBox(tb.x * sx, tb.y * sy, boxW.toFloat(), layout.height.toFloat())
        }
    }
}

private fun DrawScope.drawSelectionBox(x: Float, y: Float, w: Float, h: Float) {
    drawRect(
        color = Color(0xFF60A5FA),
        topLeft = Offset(x, y),
        size = Size(w.coerceAtLeast(12f), h.coerceAtLeast(12f)),
        style = Stroke(
            width = 2.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
        )
    )
}
