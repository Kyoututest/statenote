package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.LruCache
import com.example.model.PageContent
import com.example.model.PaperPresets
import com.example.model.PaperTemplate
import com.example.model.ShapeItem
import com.example.model.ShapeKind
import com.example.model.StrokeItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class ImportedPdfPageSpec(
    val pageIndex: Int,
    val width: Float,
    val height: Float
)

data class ImportedPdfResult(
    val title: String,
    val localFilePath: String,
    val pages: List<ImportedPdfPageSpec>
)

data class PickedImageResult(
    val filePath: String,
    val width: Float,
    val height: Float
)

class PdfManager(private val context: Context) {

    private val renderMutex = Mutex()

    private val bitmapCache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private fun pdfDir(): File = File(context.filesDir, "pdfs").apply { mkdirs() }
    private fun imagesDir(): File = File(context.filesDir, "images").apply { mkdirs() }
    private fun exportsDir(): File = File(context.cacheDir, "exports").apply { mkdirs() }

    suspend fun importPdfFromUri(uri: Uri): Result<ImportedPdfResult> = withContext(Dispatchers.IO) {
        runCatching {
            val rawName = queryDisplayName(uri) ?: "Imported_PDF"
            val title = rawName.removeSuffix(".pdf").removeSuffix(".PDF").ifBlank { "Imported PDF" }
            val destFile = File(pdfDir(), "${UUID.randomUUID()}.pdf")

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("PDFファイルを読み込めませんでした")

            val pageSpecs = mutableListOf<ImportedPdfPageSpec>()
            ParcelFileDescriptor.open(destFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = renderer.pageCount
                    if (count <= 0) error("PDFにページが含まれていません")
                    for (i in 0 until count) {
                        renderer.openPage(i).use { page ->
                            val w = page.width.coerceAtLeast(100)
                            val h = page.height.coerceAtLeast(100)
                            val normalizedW = 1200f
                            val normalizedH = (normalizedW * h.toFloat() / w.toFloat()).coerceIn(400f, 3600f)
                            pageSpecs.add(ImportedPdfPageSpec(i, normalizedW, normalizedH))
                        }
                    }
                }
            }

            ImportedPdfResult(
                title = title,
                localFilePath = destFile.absolutePath,
                pages = pageSpecs
            )
        }
    }

    suspend fun renderPdfPageBitmap(
        pdfFilePath: String,
        pdfPageIndex: Int,
        targetWidth: Int = 1200,
        invertColors: Boolean = false
    ): Bitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "$pdfFilePath#$pdfPageIndex#$targetWidth#$invertColors"
        bitmapCache.get(cacheKey)?.let { cached ->
            if (!cached.isRecycled) return@withContext cached
        }

        val file = File(pdfFilePath)
        if (!file.exists()) return@withContext null

        renderMutex.withLock {
            bitmapCache.get(cacheKey)?.let { cached ->
                if (!cached.isRecycled) return@withLock cached
            }

            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (pdfPageIndex !in 0 until renderer.pageCount) return@runCatching null
                        renderer.openPage(pdfPageIndex).use { page ->
                            val aspect = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                            val bmpW = targetWidth.coerceIn(120, 3200)
                            val bmpH = (bmpW * aspect).toInt().coerceIn(120, 6400)
                            val rawBitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                            rawBitmap.eraseColor(Color.WHITE)
                            page.render(rawBitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            val finalBitmap = if (invertColors) {
                                val inverted = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                                val canvas = Canvas(inverted)
                                val paint = Paint().apply {
                                    colorFilter = ColorMatrixColorFilter(
                                        ColorMatrix(
                                            floatArrayOf(
                                                -1f, 0f, 0f, 0f, 255f,
                                                0f, -1f, 0f, 0f, 255f,
                                                0f, 0f, -1f, 0f, 255f,
                                                0f, 0f, 0f, 1f, 0f
                                            )
                                        )
                                    )
                                }
                                canvas.drawBitmap(rawBitmap, 0f, 0f, paint)
                                rawBitmap.recycle()
                                inverted
                            } else {
                                rawBitmap
                            }

                            bitmapCache.put(cacheKey, finalBitmap)
                            finalBitmap
                        }
                    }
                }
            }.getOrNull()
        }
    }

    suspend fun savePickedImageToAppStorage(uri: Uri): Result<PickedImageResult> = withContext(Dispatchers.IO) {
        runCatching {
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: error("画像を読み込めませんでした")

            val maxDim = 1400f
            val scale = min(1f, maxDim / max(rawBitmap.width, rawBitmap.height).toFloat())
            val outBitmap = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    rawBitmap,
                    (rawBitmap.width * scale).toInt().coerceAtLeast(1),
                    (rawBitmap.height * scale).toInt().coerceAtLeast(1),
                    true
                ).also { rawBitmap.recycle() }
            } else {
                rawBitmap
            }

            val destFile = File(imagesDir(), "${UUID.randomUUID()}.jpg")
            FileOutputStream(destFile).use { out ->
                outBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }

            val normW = 420f
            val normH = (normW * outBitmap.height.toFloat() / outBitmap.width.coerceAtLeast(1).toFloat())
                .coerceIn(100f, 900f)
            outBitmap.recycle()

            PickedImageResult(
                filePath = destFile.absolutePath,
                width = normW,
                height = normH
            )
        }
    }

    suspend fun exportPagesToPdf(
        title: String,
        pages: List<PageEntity>,
        includePaperBackground: Boolean,
        invertPdfPages: Boolean,
        destinationUri: Uri? = null
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            if (pages.isEmpty()) error("エクスポートするページがありません")
            val safeName = title.replace(Regex("[^a-zA-Z0-9\\u3040-\\u30FF\\u4E00-\\u9FAF_-]"), "_")
                .ifBlank { "SlateNote_Export" }
            val outFile = File(exportsDir(), "${safeName}_${System.currentTimeMillis()}.pdf")

            val document = PdfDocument()
            try {
                pages.forEachIndexed { idx, page ->
                    val pdfW = 595
                    val pdfH = (pdfW * (page.pageHeight / page.pageWidth.coerceAtLeast(1f))).toInt()
                        .coerceIn(300, 1600)
                    val pageInfo = PdfDocument.PageInfo.Builder(pdfW, pdfH, idx + 1).create()
                    val pdfPage = document.startPage(pageInfo)
                    val canvas = pdfPage.canvas
                    val scale = pdfW.toFloat() / page.pageWidth.coerceAtLeast(1f)

                    // 1. Background (PDF page or Paper Color + Template)
                    if (page.pdfFilePath != null && page.pdfPageIndex >= 0) {
                        val bgBmp = renderPdfPageBitmap(
                            pdfFilePath = page.pdfFilePath,
                            pdfPageIndex = page.pdfPageIndex,
                            targetWidth = 1400,
                            invertColors = invertPdfPages
                        )
                        if (bgBmp != null) {
                            canvas.drawBitmap(bgBmp, null, RectF(0f, 0f, pdfW.toFloat(), pdfH.toFloat()), null)
                        } else {
                            canvas.drawColor(Color.WHITE)
                        }
                    } else if (includePaperBackground) {
                        drawPaperBackgroundToCanvas(
                            canvas = canvas,
                            width = pdfW.toFloat(),
                            height = pdfH.toFloat(),
                            scale = scale,
                            paperColor = page.paperColor,
                            templateName = page.template
                        )
                    } else {
                        canvas.drawColor(Color.WHITE)
                    }

                    canvas.save()
                    canvas.scale(scale, scale)

                    val content = PageContentSerializer.decodePageContent(
                        strokesJson = page.strokesJson,
                        shapesJson = page.shapesJson,
                        textsJson = page.textsJson,
                        imagesJson = page.imagesJson
                    )

                    // 2. Images
                    drawImagesToCanvas(canvas, content)

                    // 3. Highlighters first (underneath pen ink)
                    content.strokes.filter { it.isHighlighter }.forEach { stroke ->
                        drawStrokeToCanvas(canvas, stroke)
                    }

                    // 4. Pen strokes
                    content.strokes.filter { !it.isHighlighter }.forEach { stroke ->
                        drawStrokeToCanvas(canvas, stroke)
                    }

                    // 5. Shapes
                    content.shapes.forEach { shape ->
                        drawShapeToCanvas(canvas, shape)
                    }

                    // 6. Text annotations
                    drawTextsToCanvas(canvas, content)

                    canvas.restore()
                    document.finishPage(pdfPage)
                }

                FileOutputStream(outFile).use { fos ->
                    document.writeTo(fos)
                }

                if (destinationUri != null) {
                    context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                        outFile.inputStream().use { input ->
                            input.copyTo(out)
                        }
                    } ?: error("保存先ファイルを開けませんでした")
                }
            } finally {
                document.close()
            }

            outFile
        }
    }

    private fun drawPaperBackgroundToCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        scale: Float,
        paperColor: Long,
        templateName: String
    ) {
        canvas.drawColor(paperColor.toInt())
        val template = PaperTemplate.entries.firstOrNull { it.name == templateName } ?: PaperTemplate.BLANK
        if (template == PaperTemplate.BLANK) return

        val lineColor = PaperPresets.patternLineColor(paperColor).toInt()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lineColor
            strokeWidth = (1.5f * scale).coerceAtLeast(0.8f)
        }
        val spacing = 44f * scale

        when (template) {
            PaperTemplate.DOTS -> {
                paint.style = Paint.Style.FILL
                val radius = (2.1f * scale).coerceAtLeast(1.1f)
                var y = spacing
                while (y < height - spacing * 0.5f) {
                    var x = spacing
                    while (x < width - spacing * 0.5f) {
                        canvas.drawCircle(x, y, radius, paint)
                        x += spacing
                    }
                    y += spacing
                }
            }
            PaperTemplate.RULED -> {
                paint.style = Paint.Style.STROKE
                var y = spacing * 2f
                while (y < height - spacing) {
                    canvas.drawLine(spacing, y, width - spacing, y, paint)
                    y += spacing
                }
            }
            PaperTemplate.GRID -> {
                paint.style = Paint.Style.STROKE
                var x = spacing
                while (x < width) {
                    canvas.drawLine(x, 0f, x, height, paint)
                    x += spacing
                }
                var y = spacing
                while (y < height) {
                    canvas.drawLine(0f, y, width, y, paint)
                    y += spacing
                }
            }
            PaperTemplate.CORNELL -> {
                paint.style = Paint.Style.STROKE
                val headerY = height * 0.13f
                val cueX = width * 0.28f
                val summaryY = height * 0.82f
                val accentPaint = Paint(paint).apply { strokeWidth = paint.strokeWidth * 1.6f }
                canvas.drawLine(0f, headerY, width, headerY, accentPaint)
                canvas.drawLine(cueX, headerY, cueX, summaryY, accentPaint)
                canvas.drawLine(0f, summaryY, width, summaryY, accentPaint)
                var y = headerY + spacing
                while (y < summaryY - spacing * 0.4f) {
                    canvas.drawLine(cueX + spacing * 0.4f, y, width - spacing * 0.6f, y, paint)
                    y += spacing
                }
            }
            PaperTemplate.BLANK -> Unit
        }
    }

    private fun drawImagesToCanvas(canvas: Canvas, content: PageContent) {
        for (img in content.images) {
            val file = File(img.filePath)
            if (!file.exists()) continue
            val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: continue
            canvas.drawBitmap(bmp, null, RectF(img.x, img.y, img.x + img.width, img.y + img.height), null)
            bmp.recycle()
        }
    }

    private fun drawStrokeToCanvas(canvas: Canvas, stroke: StrokeItem) {
        if (stroke.points.isEmpty()) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stroke.colorHex.toInt()
            alpha = (stroke.alpha.coerceIn(0.05f, 1f) * 255).toInt()
            strokeWidth = stroke.strokeWidth
            style = Paint.Style.STROKE
            strokeCap = if (stroke.isHighlighter) Paint.Cap.SQUARE else Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        if (stroke.points.size == 1) {
            val p = stroke.points.first()
            paint.style = Paint.Style.FILL
            canvas.drawCircle(p.x, p.y, stroke.strokeWidth * 0.5f, paint)
            return
        }

        val path = Path()
        val pts = stroke.points
        path.moveTo(pts[0].x, pts[0].y)
        for (i in 1 until pts.size - 1) {
            val midX = (pts[i].x + pts[i + 1].x) * 0.5f
            val midY = (pts[i].y + pts[i + 1].y) * 0.5f
            path.quadTo(pts[i].x, pts[i].y, midX, midY)
        }
        val last = pts.last()
        path.lineTo(last.x, last.y)
        canvas.drawPath(path, paint)
    }

    private fun drawShapeToCanvas(canvas: Canvas, shape: ShapeItem) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = shape.colorHex.toInt()
            strokeWidth = shape.strokeWidth
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val left = min(shape.startX, shape.endX)
        val top = min(shape.startY, shape.endY)
        val right = max(shape.startX, shape.endX)
        val bottom = max(shape.startY, shape.endY)

        when (shape.kind) {
            ShapeKind.LINE -> canvas.drawLine(shape.startX, shape.startY, shape.endX, shape.endY, paint)
            ShapeKind.ARROW -> {
                canvas.drawLine(shape.startX, shape.startY, shape.endX, shape.endY, paint)
                val angle = atan2((shape.endY - shape.startY).toDouble(), (shape.endX - shape.startX).toDouble())
                val headLen = (shape.strokeWidth * 4.5f).coerceIn(18f, 46f)
                val a1 = angle - Math.PI / 6
                val a2 = angle + Math.PI / 6
                canvas.drawLine(
                    shape.endX,
                    shape.endY,
                    (shape.endX - headLen * cos(a1)).toFloat(),
                    (shape.endY - headLen * sin(a1)).toFloat(),
                    paint
                )
                canvas.drawLine(
                    shape.endX,
                    shape.endY,
                    (shape.endX - headLen * cos(a2)).toFloat(),
                    (shape.endY - headLen * sin(a2)).toFloat(),
                    paint
                )
            }
            ShapeKind.RECTANGLE -> canvas.drawRect(left, top, right, bottom, paint)
            ShapeKind.OVAL -> canvas.drawOval(RectF(left, top, right, bottom), paint)
            ShapeKind.TRIANGLE -> {
                val path = Path().apply {
                    moveTo((left + right) * 0.5f, top)
                    lineTo(right, bottom)
                    lineTo(left, bottom)
                    close()
                }
                canvas.drawPath(path, paint)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun drawTextsToCanvas(canvas: Canvas, content: PageContent) {
        for (t in content.texts) {
            if (t.text.isBlank()) continue
            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = t.colorHex.toInt()
                textSize = t.fontSize
            }
            val layout = StaticLayout.Builder
                .obtain(t.text, 0, t.text.length, textPaint, t.width.toInt().coerceAtLeast(100))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .build()
            canvas.save()
            canvas.translate(t.x, t.y)
            layout.draw(canvas)
            canvas.restore()
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
    }

    fun deleteFileIfLocal(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }
}
