package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.NotebookEntity
import com.example.data.NotebookRepository
import com.example.data.PageContentSerializer
import com.example.data.PageEntity
import com.example.data.PdfManager
import com.example.data.PreferencesRepository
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
import com.example.model.ToolMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.abs
import kotlin.math.hypot

data class LassoSelection(
    val strokeIds: Set<String> = emptySet(),
    val shapeIds: Set<String> = emptySet(),
    val textIds: Set<String> = emptySet(),
    val imageIds: Set<String> = emptySet()
) {
    val isEmpty: Boolean
        get() = strokeIds.isEmpty() && shapeIds.isEmpty() && textIds.isEmpty() && imageIds.isEmpty()
}

data class EditorUiState(
    val notebook: NotebookEntity? = null,
    val pages: List<PageEntity> = emptyList(),
    val currentPageIndex: Int = 0,
    val activeContent: PageContent = PageContent(),
    val toolMode: ToolMode = ToolMode.PEN,
    val penStyle: PenStyle = PenStyle.FOUNTAIN,
    val penColorHex: Long = PaperPresets.DEFAULT_WHITE_PEN,
    val penWidth: Float = 5f,
    val highlighterColorHex: Long = 0xFFFDE047L,
    val highlighterWidth: Float = 28f,
    val shapeKind: ShapeKind = ShapeKind.RECTANGLE,
    val invertPdfColors: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val selection: LassoSelection = LassoSelection(),
    val isExporting: Boolean = false,
    val exportedPdfFile: File? = null,
    val statusMessage: String? = null,
    val isLoading: Boolean = true
) {
    val currentPage: PageEntity?
        get() = pages.getOrNull(currentPageIndex)
}

class EditorViewModel(
    private val notebookId: String,
    private val repository: NotebookRepository,
    val pdfManager: PdfManager,
    private val prefsRepo: PreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val undoStacks = mutableMapOf<String, ArrayDeque<PageContent>>()
    private val redoStacks = mutableMapOf<String, ArrayDeque<PageContent>>()
    private var saveJob: Job? = null
    private var dirtyPageId: String? = null

    init {
        viewModelScope.launch {
            val prefs = prefsRepo.preferences.first()
            _uiState.update {
                it.copy(
                    penColorHex = prefs.defaultPenColor,
                    penWidth = prefs.defaultPenWidth,
                    penStyle = prefs.defaultPenStyle,
                    invertPdfColors = prefs.invertPdfInDarkSheet
                )
            }
        }

        viewModelScope.launch {
            repository.observeNotebook(notebookId).collect { nb ->
                val isFirstLoad = _uiState.value.notebook == null && nb != null
                _uiState.update { state ->
                    state.copy(
                        notebook = nb,
                        currentPageIndex = if (isFirstLoad) nb!!.lastOpenedPageIndex else state.currentPageIndex
                    )
                }
            }
        }

        viewModelScope.launch {
            repository.observePages(notebookId).collect { pages ->
                val currentState = _uiState.value
                val safeIndex = if (pages.isEmpty()) 0 else currentState.currentPageIndex.coerceIn(0, pages.lastIndex)
                val activePage = pages.getOrNull(safeIndex)
                val shouldDecode = activePage != null && (
                    currentState.isLoading ||
                        currentState.currentPage?.id != activePage.id ||
                        dirtyPageId != activePage.id
                    )

                val content = if (shouldDecode && activePage != null) {
                    PageContentSerializer.decodePageContent(
                        activePage.strokesJson,
                        activePage.shapesJson,
                        activePage.textsJson,
                        activePage.imagesJson
                    )
                } else {
                    currentState.activeContent
                }

                _uiState.update {
                    it.copy(
                        pages = pages,
                        currentPageIndex = safeIndex,
                        activeContent = content,
                        canUndo = activePage?.let { p -> undoStacks[p.id]?.isNotEmpty() == true } ?: false,
                        canRedo = activePage?.let { p -> redoStacks[p.id]?.isNotEmpty() == true } ?: false,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun selectTool(tool: ToolMode) {
        _uiState.update {
            it.copy(
                toolMode = tool,
                selection = if (tool == ToolMode.LASSO) it.selection else LassoSelection()
            )
        }
    }

    fun selectPenStyle(style: PenStyle) {
        _uiState.update { it.copy(penStyle = style, toolMode = ToolMode.PEN) }
    }

    fun selectColor(colorHex: Long) {
        _uiState.update { state ->
            when (state.toolMode) {
                ToolMode.HIGHLIGHTER -> state.copy(highlighterColorHex = colorHex)
                else -> state.copy(penColorHex = colorHex)
            }
        }
    }

    fun setStrokeWidth(width: Float) {
        _uiState.update { state ->
            when (state.toolMode) {
                ToolMode.HIGHLIGHTER -> state.copy(highlighterWidth = width.coerceIn(10f, 72f))
                else -> state.copy(penWidth = width.coerceIn(1.5f, 32f))
            }
        }
    }

    fun selectShapeKind(kind: ShapeKind) {
        _uiState.update { it.copy(shapeKind = kind, toolMode = ToolMode.SHAPE) }
    }

    fun toggleInvertPdfColors() {
        val next = !_uiState.value.invertPdfColors
        _uiState.update { it.copy(invertPdfColors = next) }
        viewModelScope.launch { prefsRepo.setInvertPdfInDarkSheet(next) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun clearExportedFile() {
        _uiState.update { it.copy(exportedPdfFile = null) }
    }

    fun renameNotebook(newTitle: String) {
        viewModelScope.launch {
            repository.renameNotebook(notebookId, newTitle)
        }
    }

    fun goToPage(index: Int) {
        val pages = _uiState.value.pages
        if (pages.isEmpty()) return
        val targetIdx = index.coerceIn(0, pages.lastIndex)
        if (targetIdx == _uiState.value.currentPageIndex) return

        flushSaveSync()
        val targetPage = pages[targetIdx]
        val decoded = PageContentSerializer.decodePageContent(
            targetPage.strokesJson,
            targetPage.shapesJson,
            targetPage.textsJson,
            targetPage.imagesJson
        )
        _uiState.update {
            it.copy(
                currentPageIndex = targetIdx,
                activeContent = decoded,
                selection = LassoSelection(),
                canUndo = undoStacks[targetPage.id]?.isNotEmpty() == true,
                canRedo = redoStacks[targetPage.id]?.isNotEmpty() == true
            )
        }
        viewModelScope.launch {
            repository.updateLastOpenedPage(notebookId, targetIdx)
        }
    }

    fun addStroke(stroke: StrokeItem) {
        if (stroke.points.isEmpty()) return
        mutateActiveContent { content ->
            content.copy(strokes = content.strokes + stroke)
        }
    }

    fun addShape(shape: ShapeItem) {
        if (hypot((shape.endX - shape.startX).toDouble(), (shape.endY - shape.startY).toDouble()) < 8.0) return
        mutateActiveContent { content ->
            content.copy(shapes = content.shapes + shape)
        }
    }

    fun addOrUpdateTextBox(textBox: TextBoxItem) {
        if (textBox.text.isBlank()) {
            deleteTextBox(textBox.id)
            return
        }
        mutateActiveContent { content ->
            val exists = content.texts.any { it.id == textBox.id }
            val updated = if (exists) {
                content.texts.map { if (it.id == textBox.id) textBox else it }
            } else {
                content.texts + textBox
            }
            content.copy(texts = updated)
        }
    }

    fun deleteTextBox(id: String) {
        mutateActiveContent { content ->
            content.copy(texts = content.texts.filterNot { it.id == id })
        }
    }

    fun insertPickedImage(uri: Uri) {
        val page = _uiState.value.currentPage ?: return
        viewModelScope.launch {
            pdfManager.savePickedImageToAppStorage(uri).onSuccess { img ->
                val x = ((page.pageWidth - img.width) * 0.5f).coerceAtLeast(40f)
                val y = ((page.pageHeight - img.height) * 0.5f).coerceAtLeast(60f)
                val item = ImageItem(
                    id = UUID.randomUUID().toString(),
                    filePath = img.filePath,
                    x = x,
                    y = y,
                    width = img.width,
                    height = img.height
                )
                mutateActiveContent { content ->
                    content.copy(images = content.images + item)
                }
            }.onFailure { err ->
                _uiState.update { it.copy(statusMessage = err.localizedMessage ?: "画像の挿入に失敗しました") }
            }
        }
    }

    fun eraseAtPoints(eraserPoints: List<StrokePoint>, radius: Float = 26f) {
        if (eraserPoints.isEmpty()) return
        val current = _uiState.value.activeContent
        val remainingStrokes = current.strokes.filterNot { stroke ->
            strokeHitsEraser(stroke, eraserPoints, radius + stroke.strokeWidth * 0.5f)
        }
        val remainingShapes = current.shapes.filterNot { shape ->
            shapeHitsEraser(shape, eraserPoints, radius + shape.strokeWidth)
        }
        if (remainingStrokes.size != current.strokes.size || remainingShapes.size != current.shapes.size) {
            mutateActiveContent { content ->
                content.copy(strokes = remainingStrokes, shapes = remainingShapes)
            }
        }
    }

    fun selectByLassoPolygon(polygon: List<StrokePoint>) {
        if (polygon.size < 3) {
            _uiState.update { it.copy(selection = LassoSelection()) }
            return
        }
        val content = _uiState.value.activeContent
        val strokeIds = content.strokes.filter { stroke ->
            stroke.points.any { pt -> pointInPolygon(pt.x, pt.y, polygon) }
        }.map { it.id }.toSet()

        val shapeIds = content.shapes.filter { sh ->
            val cx = (sh.startX + sh.endX) * 0.5f
            val cy = (sh.startY + sh.endY) * 0.5f
            pointInPolygon(cx, cy, polygon) || pointInPolygon(sh.startX, sh.startY, polygon)
        }.map { it.id }.toSet()

        val textIds = content.texts.filter { t ->
            pointInPolygon(t.x + t.width * 0.3f, t.y + t.fontSize * 0.6f, polygon)
        }.map { it.id }.toSet()

        val imageIds = content.images.filter { img ->
            pointInPolygon(img.x + img.width * 0.5f, img.y + img.height * 0.5f, polygon)
        }.map { it.id }.toSet()

        _uiState.update {
            it.copy(selection = LassoSelection(strokeIds, shapeIds, textIds, imageIds))
        }
    }

    fun translateSelection(dx: Float, dy: Float, pushUndo: Boolean) {
        val sel = _uiState.value.selection
        if (sel.isEmpty) return

        val updater: (PageContent) -> PageContent = { content ->
            content.copy(
                strokes = content.strokes.map { s ->
                    if (s.id in sel.strokeIds) {
                        s.copy(points = s.points.map { p -> p.copy(x = p.x + dx, y = p.y + dy) })
                    } else s
                },
                shapes = content.shapes.map { sh ->
                    if (sh.id in sel.shapeIds) {
                        sh.copy(
                            startX = sh.startX + dx,
                            startY = sh.startY + dy,
                            endX = sh.endX + dx,
                            endY = sh.endY + dy
                        )
                    } else sh
                },
                texts = content.texts.map { t ->
                    if (t.id in sel.textIds) t.copy(x = t.x + dx, y = t.y + dy) else t
                },
                images = content.images.map { img ->
                    if (img.id in sel.imageIds) img.copy(x = img.x + dx, y = img.y + dy) else img
                }
            )
        }

        if (pushUndo) {
            mutateActiveContent(updater)
        } else {
            val page = _uiState.value.currentPage ?: return
            val next = updater(_uiState.value.activeContent)
            _uiState.update { it.copy(activeContent = next) }
            scheduleSave(page, next)
        }
    }

    fun snapshotForSelectionDrag() {
        val page = _uiState.value.currentPage ?: return
        val stack = undoStacks.getOrPut(page.id) { ArrayDeque() }
        stack.addLast(_uiState.value.activeContent)
        if (stack.size > 40) stack.removeFirst()
        redoStacks[page.id]?.clear()
        _uiState.update { it.copy(canUndo = true, canRedo = false) }
    }

    fun deleteSelectedItems() {
        val sel = _uiState.value.selection
        if (sel.isEmpty) return
        mutateActiveContent { content ->
            content.copy(
                strokes = content.strokes.filterNot { it.id in sel.strokeIds },
                shapes = content.shapes.filterNot { it.id in sel.shapeIds },
                texts = content.texts.filterNot { it.id in sel.textIds },
                images = content.images.filterNot { it.id in sel.imageIds }
            )
        }
        _uiState.update { it.copy(selection = LassoSelection()) }
    }

    fun recolorSelectedItems(colorHex: Long) {
        val sel = _uiState.value.selection
        if (sel.isEmpty) return
        mutateActiveContent { content ->
            content.copy(
                strokes = content.strokes.map { if (it.id in sel.strokeIds) it.copy(colorHex = colorHex) else it },
                shapes = content.shapes.map { if (it.id in sel.shapeIds) it.copy(colorHex = colorHex) else it },
                texts = content.texts.map { if (it.id in sel.textIds) it.copy(colorHex = colorHex) else it }
            )
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selection = LassoSelection()) }
    }

    fun clearCurrentPage() {
        val current = _uiState.value.activeContent
        if (current.strokes.isEmpty() && current.shapes.isEmpty() && current.texts.isEmpty() && current.images.isEmpty()) {
            return
        }
        mutateActiveContent { PageContent() }
        _uiState.update { it.copy(selection = LassoSelection()) }
    }

    fun undo() {
        val page = _uiState.value.currentPage ?: return
        val undoStack = undoStacks[page.id] ?: return
        if (undoStack.isEmpty()) return
        val redoStack = redoStacks.getOrPut(page.id) { ArrayDeque() }
        redoStack.addLast(_uiState.value.activeContent)
        val prev = undoStack.removeLast()
        _uiState.update {
            it.copy(
                activeContent = prev,
                selection = LassoSelection(),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        scheduleSave(page, prev)
    }

    fun redo() {
        val page = _uiState.value.currentPage ?: return
        val redoStack = redoStacks[page.id] ?: return
        if (redoStack.isEmpty()) return
        val undoStack = undoStacks.getOrPut(page.id) { ArrayDeque() }
        undoStack.addLast(_uiState.value.activeContent)
        val next = redoStack.removeLast()
        _uiState.update {
            it.copy(
                activeContent = next,
                selection = LassoSelection(),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        scheduleSave(page, next)
    }

    fun toggleBookmark() {
        val page = _uiState.value.currentPage ?: return
        viewModelScope.launch {
            repository.togglePageBookmark(page)
        }
    }

    fun updatePageAppearance(paperColor: Long, template: PaperTemplate, applyToAll: Boolean) {
        val page = _uiState.value.currentPage ?: return
        flushSaveSync()
        viewModelScope.launch {
            repository.updatePageAppearance(page, paperColor, template, applyToAll)
        }
    }

    fun addPageAfterCurrent(paperColor: Long? = null, template: PaperTemplate? = null) {
        val nb = _uiState.value.notebook ?: return
        val curPage = _uiState.value.currentPage
        val targetColor = paperColor ?: curPage?.paperColor ?: nb.defaultPaperColor
        val targetTemplate = template ?: PaperTemplate.entries.firstOrNull { it.name == nb.defaultTemplate } ?: PaperTemplate.DOTS
        flushSaveSync()
        viewModelScope.launch {
            val newIndex = repository.insertPageAfter(
                notebookId = notebookId,
                afterIndex = _uiState.value.currentPageIndex,
                paperColor = targetColor,
                template = targetTemplate
            )
            _uiState.update { it.copy(currentPageIndex = newIndex) }
            repository.updateLastOpenedPage(notebookId, newIndex)
        }
    }

    fun duplicatePage(index: Int = _uiState.value.currentPageIndex) {
        flushSaveSync()
        viewModelScope.launch {
            val newIndex = repository.duplicatePage(notebookId, index)
            _uiState.update { it.copy(currentPageIndex = newIndex) }
        }
    }

    fun movePage(fromIndex: Int, toIndex: Int) {
        flushSaveSync()
        viewModelScope.launch {
            repository.movePage(notebookId, fromIndex, toIndex)
            if (_uiState.value.currentPageIndex == fromIndex) {
                _uiState.update { it.copy(currentPageIndex = toIndex) }
            }
        }
    }

    fun deletePage(pageId: String) {
        val pages = _uiState.value.pages
        if (pages.size <= 1) {
            _uiState.update { it.copy(statusMessage = "最後の1ページは削除できません") }
            return
        }
        flushSaveSync()
        viewModelScope.launch {
            repository.deletePage(notebookId, pageId)
        }
    }

    fun exportPdf(
        onlyCurrentPage: Boolean,
        includePaperBackground: Boolean,
        destinationUri: Uri? = null
    ) {
        flushSaveSync()
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val result = repository.exportNotebookToPdf(
                notebookId = notebookId,
                onlyPageIndex = if (onlyCurrentPage) state.currentPageIndex else null,
                includePaperBackground = includePaperBackground,
                invertPdfPages = state.invertPdfColors,
                destinationUri = destinationUri
            )
            result.onSuccess { file ->
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        exportedPdfFile = if (destinationUri == null) file else null,
                        statusMessage = if (destinationUri != null) "PDFを保存しました" else null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        statusMessage = err.localizedMessage ?: "PDFエクスポートに失敗しました"
                    )
                }
            }
        }
    }

    private fun mutateActiveContent(transform: (PageContent) -> PageContent) {
        val page = _uiState.value.currentPage ?: return
        val prev = _uiState.value.activeContent
        val next = transform(prev)
        val undoStack = undoStacks.getOrPut(page.id) { ArrayDeque() }
        undoStack.addLast(prev)
        if (undoStack.size > 40) undoStack.removeFirst()
        redoStacks[page.id]?.clear()

        _uiState.update {
            it.copy(
                activeContent = next,
                canUndo = undoStack.isNotEmpty(),
                canRedo = false
            )
        }
        scheduleSave(page, next)
    }

    private fun scheduleSave(page: PageEntity, content: PageContent) {
        dirtyPageId = page.id
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(320L)
            repository.savePageContent(page, content)
            if (dirtyPageId == page.id) dirtyPageId = null
        }
    }

    fun flushSaveSync() {
        val page = _uiState.value.currentPage ?: return
        val content = _uiState.value.activeContent
        saveJob?.cancel()
        dirtyPageId = null
        viewModelScope.launch {
            withContext(NonCancellable) {
                repository.savePageContent(page, content)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        flushSaveSync()
    }

    private fun strokeHitsEraser(stroke: StrokeItem, eraser: List<StrokePoint>, threshold: Float): Boolean {
        for (ep in eraser) {
            for (sp in stroke.points) {
                if (abs(ep.x - sp.x) <= threshold && abs(ep.y - sp.y) <= threshold) {
                    if (hypot((ep.x - sp.x).toDouble(), (ep.y - sp.y).toDouble()) <= threshold) {
                        return true
                    }
                }
            }
        }
        return false
    }

    private fun shapeHitsEraser(shape: ShapeItem, eraser: List<StrokePoint>, threshold: Float): Boolean {
        val minX = minOf(shape.startX, shape.endX) - threshold
        val maxX = maxOf(shape.startX, shape.endX) + threshold
        val minY = minOf(shape.startY, shape.endY) - threshold
        val maxY = maxOf(shape.startY, shape.endY) + threshold
        return eraser.any { ep ->
            if (ep.x !in minX..maxX || ep.y !in minY..maxY) return@any false
            val onEdge = when (shape.kind) {
                ShapeKind.LINE, ShapeKind.ARROW -> distToSegment(ep.x, ep.y, shape.startX, shape.startY, shape.endX, shape.endY) <= threshold
                else -> {
                    val l = minOf(shape.startX, shape.endX)
                    val r = maxOf(shape.startX, shape.endX)
                    val t = minOf(shape.startY, shape.endY)
                    val b = maxOf(shape.startY, shape.endY)
                    abs(ep.x - l) <= threshold || abs(ep.x - r) <= threshold ||
                        abs(ep.y - t) <= threshold || abs(ep.y - b) <= threshold
                }
            }
            onEdge
        }
    }

    private fun distToSegment(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Double {
        val dx = (x2 - x1).toDouble()
        val dy = (y2 - y1).toDouble()
        val lenSq = dx * dx + dy * dy
        if (lenSq == 0.0) return hypot((px - x1).toDouble(), (py - y1).toDouble())
        val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0.0, 1.0)
        return hypot(px - (x1 + t * dx), py - (y1 + t * dy))
    }

    private fun pointInPolygon(x: Float, y: Float, poly: List<StrokePoint>): Boolean {
        var inside = false
        var j = poly.lastIndex
        for (i in poly.indices) {
            val xi = poly[i].x
            val yi = poly[i].y
            val xj = poly[j].x
            val yj = poly[j].y
            val intersect = ((yi > y) != (yj > y)) &&
                (x < (xj - xi) * (y - yi) / ((yj - yi).takeIf { it != 0f } ?: 0.0001f) + xi)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }
}
