package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.FileProvider
import com.example.R
import com.example.model.PaperPresets
import com.example.model.PaperTemplate
import com.example.model.PenStyle
import com.example.model.ShapeItem
import com.example.model.ShapeKind
import com.example.model.StrokeItem
import com.example.model.StrokePoint
import com.example.model.TextBoxItem
import com.example.model.ToolMode
import com.example.ui.components.CustomColorPickerDialog
import com.example.ui.components.ExportPdfDialog
import com.example.ui.components.LaserPoint
import com.example.ui.components.PageCanvasContent
import com.example.ui.components.PageOverviewSheet
import com.example.ui.components.PaperSettingsBottomSheet
import com.example.ui.viewmodel.EditorUiState
import com.example.ui.viewmodel.EditorViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun EditorScreen(
    uiState: EditorUiState,
    viewModel: EditorViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showPageGrid by remember { mutableStateOf(false) }
    var showPaperSettings by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showPenOptions by remember { mutableStateOf(false) }
    var showShapeOptions by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    // Pending Text Box Dialog State
    var editingTextBox by remember { mutableStateOf<TextBoxItem?>(null) }

    // Pending SAF Export options
    var pendingExportOnlyCurrent by remember { mutableStateOf(false) }
    var pendingExportIncludeBg by remember { mutableStateOf(true) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destUri ->
        if (destUri != null) {
            showExportDialog = false
            viewModel.exportPdf(
                onlyCurrentPage = pendingExportOnlyCurrent,
                includePaperBackground = pendingExportIncludeBg,
                destinationUri = destUri
            )
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.insertPickedImage(uri)
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(uiState.exportedPdfFile) {
        val file = uiState.exportedPdfFile
        if (file != null) {
            showExportDialog = false
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "PDFを共有 / 開く"))
            viewModel.clearExportedFile()
        }
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.flushSaveSync() }
    }

    val currentPage = uiState.currentPage
    val notebook = uiState.notebook

    // Zoom & Pan state (reset softly on page change or tap zoom reset)
    var zoom by remember(currentPage?.id) { mutableFloatStateOf(1f) }
    var panOffset by remember(currentPage?.id) { mutableStateOf(Offset.Zero) }
    var zoomAnimJob by remember(currentPage?.id) { mutableStateOf<Job?>(null) }

    val highResPdfRequested by remember(currentPage?.id) {
        derivedStateOf { zoom >= 2.5f }
    }

    // Render cached PDF background bitmap if the current page is an imported PDF page
    var currentPdfBitmap by remember(currentPage?.id, uiState.invertPdfColors) {
        mutableStateOf<Bitmap?>(null)
    }
    LaunchedEffect(
        currentPage?.pdfFilePath,
        currentPage?.pdfPageIndex,
        uiState.invertPdfColors,
        highResPdfRequested
    ) {
        val path = currentPage?.pdfFilePath
        val pdfIdx = currentPage?.pdfPageIndex ?: -1
        currentPdfBitmap = if (path != null && pdfIdx >= 0) {
            viewModel.pdfManager.renderPdfPageBitmap(
                pdfFilePath = path,
                pdfPageIndex = pdfIdx,
                targetWidth = if (highResPdfRequested) 2800 else 1400,
                invertColors = uiState.invertPdfColors
            )
        } else {
            null
        }
    }

    // Active drawing transient state
    var activeStroke by remember(currentPage?.id) { mutableStateOf<StrokeItem?>(null) }
    var activeShape by remember(currentPage?.id) { mutableStateOf<ShapeItem?>(null) }
    var lassoLoop by remember(currentPage?.id) { mutableStateOf<List<StrokePoint>>(emptyList()) }
    val laserPoints = remember(currentPage?.id) { mutableStateListOf<LaserPoint>() }
    var laserNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(laserPoints.size) {
        while (laserPoints.isNotEmpty()) {
            val now = System.currentTimeMillis()
            laserNowMs = now
            laserPoints.removeAll { now - it.timestampMs > 1400L }
            delay(32L)
        }
    }

    // Dialogs & Sheets
    if (showRenameDialog && notebook != null) {
        var titleInput by remember(notebook.id) { mutableStateOf(notebook.title) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("タイトル編集") },
            text = {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameNotebook(titleInput)
                    showRenameDialog = false
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("キャンセル") }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("このページを消去しますか？") },
            text = { Text("現在のページ上の手書き・図形・テキストをすべて削除します（元に戻すで復元できます）。") },
            confirmButton = {
                Button(onClick = {
                    viewModel.clearCurrentPage()
                    showClearConfirm = false
                }) { Text("消去") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("キャンセル") }
            }
        )
    }

    if (showColorPicker) {
        val activeColor = if (uiState.toolMode == ToolMode.HIGHLIGHTER) {
            uiState.highlighterColorHex
        } else {
            uiState.penColorHex
        }
        val presets = if (uiState.toolMode == ToolMode.HIGHLIGHTER) {
            PaperPresets.highlighterColors
        } else {
            PaperPresets.penColors
        }
        CustomColorPickerDialog(
            initialColorHex = activeColor,
            presets = presets,
            title = if (uiState.toolMode == ToolMode.HIGHLIGHTER) "蛍光ペンカラー" else "ペンカラー選択",
            onDismiss = { showColorPicker = false },
            onSelectColor = { hex ->
                viewModel.selectColor(hex)
                if (!uiState.selection.isEmpty) {
                    viewModel.recolorSelectedItems(hex)
                }
                showColorPicker = false
            }
        )
    }

    editingTextBox?.let { target ->
        var textValue by remember(target.id) { mutableStateOf(target.text) }
        var fontSize by remember(target.id) { mutableFloatStateOf(target.fontSize) }
        AlertDialog(
            onDismissRequest = { editingTextBox = null },
            title = { Text("テキスト注釈") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = textValue,
                        onValueChange = { textValue = it },
                        label = { Text("テキスト内容") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("text_annotation_input")
                    )
                    Text("文字サイズ: ${fontSize.toInt()} pt", style = MaterialTheme.typography.labelMedium)
                    Slider(value = fontSize, onValueChange = { fontSize = it }, valueRange = 18f..64f)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addOrUpdateTextBox(
                            target.copy(
                                text = textValue,
                                fontSize = fontSize,
                                colorHex = uiState.penColorHex
                            )
                        )
                        editingTextBox = null
                    },
                    modifier = Modifier.testTag("confirm_text_annotation_button")
                ) { Text("適用") }
            },
            dismissButton = {
                Row {
                    if (target.text.isNotBlank()) {
                        TextButton(onClick = {
                            viewModel.deleteTextBox(target.id)
                            editingTextBox = null
                        }) {
                            Text("削除", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    TextButton(onClick = { editingTextBox = null }) { Text("キャンセル") }
                }
            }
        )
    }

    if (showPaperSettings && currentPage != null) {
        val currentTemplate = PaperTemplate.entries.firstOrNull { it.name == currentPage.template }
            ?: PaperTemplate.DOTS
        PaperSettingsBottomSheet(
            currentPaperColor = currentPage.paperColor,
            currentTemplate = currentTemplate,
            isPdfPage = currentPage.pdfFilePath != null && currentPage.pdfPageIndex >= 0,
            invertPdfColors = uiState.invertPdfColors,
            onToggleInvertPdf = viewModel::toggleInvertPdfColors,
            onDismiss = { showPaperSettings = false },
            onApply = { color, template, applyToAll ->
                viewModel.updatePageAppearance(color, template, applyToAll)
            }
        )
    }

    if (showPageGrid && currentPage != null) {
        PageOverviewSheet(
            pages = uiState.pages,
            currentPageIndex = uiState.currentPageIndex,
            pdfManager = viewModel.pdfManager,
            invertPdfColors = uiState.invertPdfColors,
            onSelectPage = viewModel::goToPage,
            onAddPageAfter = { idx ->
                viewModel.goToPage(idx)
                viewModel.addPageAfterCurrent()
            },
            onDuplicatePage = { idx -> viewModel.duplicatePage(idx) },
            onMovePage = viewModel::movePage,
            onDeletePage = viewModel::deletePage,
            onDismiss = { showPageGrid = false }
        )
    }

    if (showExportDialog && notebook != null) {
        ExportPdfDialog(
            notebookTitle = notebook.title,
            currentPageNumber = uiState.currentPageIndex + 1,
            totalPages = uiState.pages.size,
            isExporting = uiState.isExporting,
            onDismiss = { showExportDialog = false },
            onSaveToDevice = { onlyCurrent, includeBg ->
                pendingExportOnlyCurrent = onlyCurrent
                pendingExportIncludeBg = includeBg
                val safeTitle = notebook.title.ifBlank { "SlateNote" }
                savePdfLauncher.launch("$safeTitle.pdf")
            },
            onSharePdf = { onlyCurrent, includeBg ->
                viewModel.exportPdf(onlyCurrent, includeBg, destinationUri = null)
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // 1. GoodNotes Top Header Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                viewModel.flushSaveSync()
                                onNavigateBack()
                            },
                            modifier = Modifier.testTag("editor_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showRenameDialog = true }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = notebook?.title ?: "...",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "ページ ${uiState.currentPageIndex + 1} / ${uiState.pages.size.coerceAtLeast(1)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = viewModel::toggleBookmark,
                            modifier = Modifier.testTag("editor_bookmark_button")
                        ) {
                            Icon(
                                imageVector = if (currentPage?.isBookmarked == true) {
                                    Icons.Default.Bookmark
                                } else {
                                    Icons.Default.BookmarkBorder
                                },
                                contentDescription = stringResource(R.string.cd_bookmark_page),
                                tint = if (currentPage?.isBookmarked == true) Color(0xFFFBBF24) else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        IconButton(
                            onClick = { showPageGrid = true },
                            modifier = Modifier.testTag("editor_page_grid_button")
                        ) {
                            Icon(Icons.Default.GridView, contentDescription = stringResource(R.string.cd_page_grid))
                        }

                        IconButton(
                            onClick = { viewModel.addPageAfterCurrent() },
                            modifier = Modifier.testTag("editor_add_page_button")
                        ) {
                            Icon(Icons.Default.NoteAdd, contentDescription = stringResource(R.string.cd_add_page))
                        }

                        IconButton(
                            onClick = { showExportDialog = true },
                            modifier = Modifier.testTag("editor_export_pdf_button")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = stringResource(R.string.cd_export_pdf))
                        }

                        IconButton(
                            onClick = { showPaperSettings = true },
                            modifier = Modifier.testTag("editor_paper_settings_button")
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = stringResource(R.string.cd_paper_settings))
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                    // 2. GoodNotes Signature Floating Tool Dock
                    EditorToolDock(
                        uiState = uiState,
                        onUndo = viewModel::undo,
                        onRedo = viewModel::redo,
                        onSelectTool = { tool ->
                            when {
                                tool == ToolMode.PEN && uiState.toolMode == ToolMode.PEN -> {
                                    showPenOptions = !showPenOptions
                                    showShapeOptions = false
                                }
                                tool == ToolMode.SHAPE && uiState.toolMode == ToolMode.SHAPE -> {
                                    showShapeOptions = !showShapeOptions
                                    showPenOptions = false
                                }
                                tool == ToolMode.ERASER && uiState.toolMode == ToolMode.ERASER -> {
                                    showClearConfirm = true
                                }
                                else -> {
                                    showPenOptions = false
                                    showShapeOptions = false
                                    viewModel.selectTool(tool)
                                }
                            }
                        },
                        onPickImage = {
                            imagePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onSelectColor = { hex ->
                            viewModel.selectColor(hex)
                            if (!uiState.selection.isEmpty) {
                                viewModel.recolorSelectedItems(hex)
                            }
                        },
                        onOpenColorPicker = { showColorPicker = true },
                        onSelectWidth = viewModel::setStrokeWidth
                    )
                }
            }

            // 3. Main Interactive Sheet Canvas Area (kept at constant size even when popovers open)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                if (uiState.isLoading || currentPage == null) {
                    CircularProgressIndicator()
                } else {
                    val density = LocalDensity.current
                    val availW = with(density) { (maxWidth - 24.dp).toPx() }.coerceAtLeast(100f)
                    val availH = with(density) { (maxHeight - 24.dp).toPx() }.coerceAtLeast(100f)
                    val fitScale = min(
                        availW / currentPage.pageWidth.coerceAtLeast(1f),
                        availH / currentPage.pageHeight.coerceAtLeast(1f)
                    )
                    val basePageWdp = with(density) { (currentPage.pageWidth * fitScale).toDp() }
                    val basePageHdp = with(density) { (currentPage.pageHeight * fitScale).toDp() }
                    val basePageW = with(density) { basePageWdp.toPx() }
                    val basePageH = with(density) { basePageHdp.toPx() }

                    var canvasContainerSize by remember { mutableStateOf(IntSize.Zero) }

                    // Latest state holders so pointerInput never restarts on penWidth/color/tool/size changes
                    val latestPage by rememberUpdatedState(currentPage)
                    val latestToolMode by rememberUpdatedState(uiState.toolMode)
                    val latestPenColor by rememberUpdatedState(uiState.penColorHex)
                    val latestPenWidth by rememberUpdatedState(uiState.penWidth)
                    val latestPenStyle by rememberUpdatedState(uiState.penStyle)
                    val latestHlColor by rememberUpdatedState(uiState.highlighterColorHex)
                    val latestHlWidth by rememberUpdatedState(uiState.highlighterWidth)
                    val latestShapeKind by rememberUpdatedState(uiState.shapeKind)
                    val latestSelection by rememberUpdatedState(uiState.selection)
                    val latestTexts by rememberUpdatedState(uiState.activeContent.texts)
                    val latestFitScale by rememberUpdatedState(fitScale)
                    val latestBasePageW by rememberUpdatedState(basePageW)
                    val latestBasePageH by rememberUpdatedState(basePageH)
                    val latestContainerSize by rememberUpdatedState(canvasContainerSize)

                    fun currentContainerW(): Float =
                        if (latestContainerSize.width > 0) latestContainerSize.width.toFloat()
                        else with(density) { maxWidth.toPx() }

                    fun currentContainerH(): Float =
                        if (latestContainerSize.height > 0) latestContainerSize.height.toFloat()
                        else with(density) { maxHeight.toPx() }

                    fun toPagePoint(containerPos: Offset): StrokePoint {
                        return CanvasViewportMath.screenToPagePoint(
                            containerPos = containerPos,
                            zoom = zoom,
                            panOffset = panOffset,
                            containerWidth = currentContainerW(),
                            containerHeight = currentContainerH(),
                            basePageWidth = latestBasePageW,
                            basePageHeight = latestBasePageH,
                            fitScale = latestFitScale,
                            pageWidth = latestPage.pageWidth,
                            pageHeight = latestPage.pageHeight
                        )
                    }

                    fun applyPinchAndPan(zoomChange: Float, panChange: Offset, centroid: Offset) {
                        if (zoomChange.isNaN() || zoomChange <= 0f ||
                            panChange.x.isNaN() || panChange.y.isNaN() ||
                            centroid.x.isNaN() || centroid.y.isNaN()
                        ) return
                        val cw = currentContainerW()
                        val ch = currentContainerH()
                        val center = Offset(cw * 0.5f, ch * 0.5f)
                        val oldZoom = zoom
                        val nextZoom = (oldZoom * zoomChange).coerceIn(
                            CanvasViewportMath.MIN_ZOOM,
                            CanvasViewportMath.MAX_ZOOM
                        )
                        val zoomRatio = if (oldZoom > 0f) nextZoom / oldZoom else 1f
                        val rawPan = panOffset + panChange + (centroid - center - panOffset) * (1f - zoomRatio)
                        panOffset = CanvasViewportMath.clampPanOffset(
                            rawPan = rawPan,
                            zoom = nextZoom,
                            basePageWidth = latestBasePageW,
                            basePageHeight = latestBasePageH,
                            viewportWidth = cw,
                            viewportHeight = ch
                        )
                        zoom = nextZoom
                    }

                    suspend fun AwaitPointerEventScope.runPinchZoomLoop() {
                        while (true) {
                            val ev = awaitPointerEvent()
                            if (ev.changes.none { it.pressed }) break
                            if (ev.changes.count { it.pressed } >= 2) {
                                applyPinchAndPan(
                                    zoomChange = ev.calculateZoom(),
                                    panChange = ev.calculatePan(),
                                    centroid = ev.calculateCentroid(useCurrent = false)
                                )
                                ev.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        }
                    }

                    fun animateZoomTo(targetZoom: Float, resetPan: Boolean = false) {
                        zoomAnimJob?.cancel()
                        val startZoom = zoom
                        val startPan = panOffset
                        val clampedTarget = targetZoom.coerceIn(
                            CanvasViewportMath.MIN_ZOOM,
                            CanvasViewportMath.MAX_ZOOM
                        )
                        val cw = currentContainerW()
                        val ch = currentContainerH()
                        val targetPan = if (resetPan) {
                            Offset.Zero
                        } else {
                            val ratio = if (startZoom > 0f) clampedTarget / startZoom else 1f
                            CanvasViewportMath.clampPanOffset(
                                rawPan = startPan * ratio,
                                zoom = clampedTarget,
                                basePageWidth = latestBasePageW,
                                basePageHeight = latestBasePageH,
                                viewportWidth = cw,
                                viewportHeight = ch
                            )
                        }
                        zoomAnimJob = coroutineScope.launch {
                            animate(
                                initialValue = 0f,
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                            ) { fraction, _ ->
                                val z = startZoom + (clampedTarget - startZoom) * fraction
                                val rawP = Offset(
                                    x = startPan.x + (targetPan.x - startPan.x) * fraction,
                                    y = startPan.y + (targetPan.y - startPan.y) * fraction
                                )
                                zoom = z
                                panOffset = CanvasViewportMath.clampPanOffset(
                                    rawPan = rawP,
                                    zoom = z,
                                    basePageWidth = latestBasePageW,
                                    basePageHeight = latestBasePageH,
                                    viewportWidth = cw,
                                    viewportHeight = ch
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .onSizeChanged { canvasContainerSize = it }
                            .pointerInput(currentPage.id) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val firstEvent = awaitPointerEvent()
                                        val pressed = firstEvent.changes.filter { it.pressed }
                                        if (pressed.isEmpty()) continue

                                        zoomAnimJob?.cancel()

                                        if (pressed.size >= 2) {
                                            activeStroke = null
                                            activeShape = null
                                            lassoLoop = emptyList()
                                            applyPinchAndPan(
                                                zoomChange = firstEvent.calculateZoom(),
                                                panChange = firstEvent.calculatePan(),
                                                centroid = firstEvent.calculateCentroid(useCurrent = false)
                                            )
                                            firstEvent.changes.forEach { if (it.positionChanged()) it.consume() }
                                            runPinchZoomLoop()
                                            continue
                                        }

                                        val startPos = pressed.first().position
                                        val startPt = toPagePoint(startPos)
                                        var multiTouchInterrupted = false
                                        var didDragSelection = false
                                        var lastDragPt = startPt
                                        var totalMovePx = 0f

                                        when (latestToolMode) {
                                            ToolMode.PAN -> {
                                                while (true) {
                                                    val ev = awaitPointerEvent()
                                                    if (ev.changes.none { it.pressed }) break
                                                    if (ev.changes.count { it.pressed } >= 2) {
                                                        applyPinchAndPan(
                                                            zoomChange = ev.calculateZoom(),
                                                            panChange = ev.calculatePan(),
                                                            centroid = ev.calculateCentroid(useCurrent = false)
                                                        )
                                                    } else {
                                                        val p = ev.calculatePan()
                                                        panOffset = CanvasViewportMath.clampPanOffset(
                                                            rawPan = panOffset + p,
                                                            zoom = zoom,
                                                            basePageWidth = latestBasePageW,
                                                            basePageHeight = latestBasePageH,
                                                            viewportWidth = currentContainerW(),
                                                            viewportHeight = currentContainerH()
                                                        )
                                                    }
                                                    ev.changes.forEach { if (it.positionChanged()) it.consume() }
                                                }
                                            }

                                            ToolMode.TEXT -> {
                                                while (true) {
                                                    val ev = awaitPointerEvent()
                                                    if (ev.changes.count { it.pressed } >= 2) {
                                                        multiTouchInterrupted = true
                                                        runPinchZoomLoop()
                                                        break
                                                    }
                                                    if (ev.changes.none { it.pressed }) break
                                                    val cur = ev.changes.firstOrNull()?.position ?: startPos
                                                    totalMovePx += hypot(
                                                        (cur.x - startPos.x).toDouble(),
                                                        (cur.y - startPos.y).toDouble()
                                                    ).toFloat()
                                                }
                                                if (!multiTouchInterrupted && totalMovePx < 24f) {
                                                    val hit = latestTexts.lastOrNull { tb ->
                                                        startPt.x in (tb.x - 20f)..(tb.x + tb.width + 20f) &&
                                                            startPt.y in (tb.y - 20f)..(tb.y + tb.fontSize * 3.5f)
                                                    }
                                                    editingTextBox = hit ?: TextBoxItem(
                                                        id = UUID.randomUUID().toString(),
                                                        text = "",
                                                        x = startPt.x.coerceIn(40f, (latestPage.pageWidth - 360f).coerceAtLeast(40f)),
                                                        y = startPt.y.coerceIn(40f, (latestPage.pageHeight - 120f).coerceAtLeast(40f)),
                                                        colorHex = latestPenColor
                                                    )
                                                }
                                            }

                                            ToolMode.PEN, ToolMode.HIGHLIGHTER -> {
                                                val isHl = latestToolMode == ToolMode.HIGHLIGHTER
                                                val strokeColor = if (isHl) latestHlColor else latestPenColor
                                                val strokeW = if (isHl) latestHlWidth else latestPenWidth
                                                val strokeAlpha = if (isHl) 0.36f else 1f
                                                val points = mutableListOf(startPt)
                                                activeStroke = StrokeItem(
                                                    isHighlighter = isHl,
                                                    penStyle = latestPenStyle,
                                                    colorHex = strokeColor,
                                                    strokeWidth = strokeW,
                                                    alpha = strokeAlpha,
                                                    points = points.toList()
                                                )

                                                while (true) {
                                                    val ev = awaitPointerEvent()
                                                    val activeCount = ev.changes.count { it.pressed }
                                                    if (activeCount >= 2) {
                                                        multiTouchInterrupted = true
                                                        activeStroke = null
                                                        applyPinchAndPan(
                                                            zoomChange = ev.calculateZoom(),
                                                            panChange = ev.calculatePan(),
                                                            centroid = ev.calculateCentroid(useCurrent = false)
                                                        )
                                                        ev.changes.forEach { if (it.positionChanged()) it.consume() }
                                                        runPinchZoomLoop()
                                                        break
                                                    }
                                                    val change = ev.changes.firstOrNull { it.pressed } ?: break
                                                    val pt = toPagePoint(change.position)
                                                    val last = points.last()
                                                    val minStep = (1.6 / zoom.coerceAtLeast(1f)).coerceAtLeast(0.25)
                                                    if (hypot((pt.x - last.x).toDouble(), (pt.y - last.y).toDouble()) >= minStep) {
                                                        points.add(pt)
                                                        activeStroke = activeStroke?.copy(points = points.toList())
                                                    }
                                                    change.consume()
                                                }
                                                if (!multiTouchInterrupted) {
                                                    activeStroke?.let { viewModel.addStroke(it) }
                                                }
                                                activeStroke = null
                                            }

                                            ToolMode.ERASER -> {
                                                viewModel.eraseAtPoints(listOf(startPt))
                                                while (true) {
                                                    val ev = awaitPointerEvent()
                                                    if (ev.changes.count { it.pressed } >= 2) {
                                                        runPinchZoomLoop()
                                                        break
                                                    }
                                                    val change = ev.changes.firstOrNull { it.pressed } ?: break
                                                    val pt = toPagePoint(change.position)
                                                    viewModel.eraseAtPoints(listOf(pt))
                                                    change.consume()
                                                }
                                            }

                                            ToolMode.SHAPE -> {
                                                activeShape = ShapeItem(
                                                    kind = latestShapeKind,
                                                    startX = startPt.x,
                                                    startY = startPt.y,
                                                    endX = startPt.x,
                                                    endY = startPt.y,
                                                    colorHex = latestPenColor,
                                                    strokeWidth = latestPenWidth
                                                )
                                                while (true) {
                                                    val ev = awaitPointerEvent()
                                                    if (ev.changes.count { it.pressed } >= 2) {
                                                        multiTouchInterrupted = true
                                                        activeShape = null
                                                        runPinchZoomLoop()
                                                        break
                                                    }
                                                    val change = ev.changes.firstOrNull { it.pressed } ?: break
                                                    val pt = toPagePoint(change.position)
                                                    activeShape = activeShape?.copy(endX = pt.x, endY = pt.y)
                                                    change.consume()
                                                }
                                                if (!multiTouchInterrupted) {
                                                    activeShape?.let { viewModel.addShape(it) }
                                                }
                                                activeShape = null
                                            }

                                            ToolMode.LASSO -> {
                                                val hasSelection = !latestSelection.isEmpty
                                                if (hasSelection) {
                                                    var snapTaken = false
                                                    while (true) {
                                                        val ev = awaitPointerEvent()
                                                        if (ev.changes.count { it.pressed } >= 2) {
                                                            runPinchZoomLoop()
                                                            break
                                                        }
                                                        val change = ev.changes.firstOrNull { it.pressed } ?: break
                                                        val pt = toPagePoint(change.position)
                                                        val dx = pt.x - lastDragPt.x
                                                        val dy = pt.y - lastDragPt.y
                                                        if (abs(dx) > 0.5f || abs(dy) > 0.5f) {
                                                            if (!snapTaken) {
                                                                viewModel.snapshotForSelectionDrag()
                                                                snapTaken = true
                                                            }
                                                            didDragSelection = true
                                                            viewModel.translateSelection(dx, dy, pushUndo = false)
                                                            lastDragPt = pt
                                                        }
                                                        change.consume()
                                                    }
                                                    if (!didDragSelection) {
                                                        viewModel.clearSelection()
                                                    }
                                                } else {
                                                    val loop = mutableListOf(startPt)
                                                    lassoLoop = loop.toList()
                                                    while (true) {
                                                        val ev = awaitPointerEvent()
                                                        if (ev.changes.count { it.pressed } >= 2) {
                                                            multiTouchInterrupted = true
                                                            lassoLoop = emptyList()
                                                            runPinchZoomLoop()
                                                            break
                                                        }
                                                        val change = ev.changes.firstOrNull { it.pressed } ?: break
                                                        val pt = toPagePoint(change.position)
                                                        loop.add(pt)
                                                        lassoLoop = loop.toList()
                                                        change.consume()
                                                    }
                                                    if (!multiTouchInterrupted) {
                                                        viewModel.selectByLassoPolygon(loop)
                                                    }
                                                    lassoLoop = emptyList()
                                                }
                                            }

                                            ToolMode.LASER -> {
                                                laserPoints.add(LaserPoint(startPt.x, startPt.y, System.currentTimeMillis()))
                                                while (true) {
                                                    val ev = awaitPointerEvent()
                                                    if (ev.changes.count { it.pressed } >= 2) {
                                                        runPinchZoomLoop()
                                                        break
                                                    }
                                                    val change = ev.changes.firstOrNull { it.pressed } ?: break
                                                    val pt = toPagePoint(change.position)
                                                    laserPoints.add(LaserPoint(pt.x, pt.y, System.currentTimeMillis()))
                                                    change.consume()
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = basePageWdp, height = basePageHdp)
                                .graphicsLayer {
                                    val z = zoom
                                    val p = panOffset
                                    scaleX = z
                                    scaleY = z
                                    translationX = p.x
                                    translationY = p.y
                                }
                                .shadow(12.dp, RoundedCornerShape(4.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        ) {
                            PageCanvasContent(
                                pageWidth = currentPage.pageWidth,
                                pageHeight = currentPage.pageHeight,
                                paperColorHex = currentPage.paperColor,
                                templateName = currentPage.template,
                                pdfBitmap = currentPdfBitmap,
                                content = uiState.activeContent,
                                activeStroke = activeStroke,
                                activeShape = activeShape,
                                lassoPath = lassoLoop,
                                selection = uiState.selection,
                                laserPoints = laserPoints,
                                laserNowMs = laserNowMs,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // Floating Popover Overlays (Pen Style / Shape Kind / Lasso Actions)
                    // Placed inside the canvas Box so opening/closing never shifts or resizes the page
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .zIndex(2f)
                    ) {
                        AnimatedVisibility(
                            visible = showPenOptions,
                            enter = fadeIn() + slideInVertically { -it / 2 },
                            exit = fadeOut() + slideOutVertically { -it / 2 }
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.96f),
                                tonalElevation = 6.dp,
                                shadowElevation = 8.dp,
                                shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("ペン種別:", style = MaterialTheme.typography.labelLarge)
                                        PenStyle.entries.forEach { style ->
                                            FilterChip(
                                                selected = uiState.penStyle == style,
                                                onClick = { viewModel.selectPenStyle(style) },
                                                label = { Text(style.label) }
                                            )
                                        }
                                        Spacer(Modifier.weight(1f))
                                        IconButton(
                                            onClick = { showPenOptions = false },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "閉じる", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("太さ ${uiState.penWidth.toInt()}px", style = MaterialTheme.typography.labelMedium)
                                        Spacer(Modifier.width(12.dp))
                                        Slider(
                                            value = uiState.penWidth,
                                            onValueChange = viewModel::setStrokeWidth,
                                            valueRange = 1.5f..28f,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = showShapeOptions,
                            enter = fadeIn() + slideInVertically { -it / 2 },
                            exit = fadeOut() + slideOutVertically { -it / 2 }
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.96f),
                                tonalElevation = 6.dp,
                                shadowElevation = 8.dp,
                                shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("図形:", style = MaterialTheme.typography.labelLarge)
                                    ShapeKind.entries.forEach { kind ->
                                        FilterChip(
                                            selected = uiState.shapeKind == kind,
                                            onClick = {
                                                viewModel.selectShapeKind(kind)
                                                showShapeOptions = false
                                            },
                                            label = { Text(kind.label) }
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = !uiState.selection.isEmpty,
                            enter = fadeIn() + slideInVertically { -it / 2 },
                            exit = fadeOut() + slideOutVertically { -it / 2 }
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.96f),
                                shadowElevation = 6.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("選択中: ドラッグで移動できます", style = MaterialTheme.typography.labelLarge)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { showColorPicker = true }) {
                                            Icon(Icons.Default.ColorLens, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("色変更")
                                        }
                                        TextButton(onClick = viewModel::deleteSelectedItems) {
                                            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("削除", color = MaterialTheme.colorScheme.error)
                                        }
                                        IconButton(onClick = viewModel::clearSelection) {
                                            Icon(Icons.Default.Close, contentDescription = "選択解除")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Floating Page Stepper & Zoom Reset HUD
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(24.dp),
                            tonalElevation = 4.dp,
                            shadowElevation = 6.dp
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                IconButton(
                                    onClick = { viewModel.goToPage(uiState.currentPageIndex - 1) },
                                    enabled = uiState.currentPageIndex > 0,
                                    modifier = Modifier.testTag("prev_page_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "前のページ")
                                }
                                Text(
                                    text = "${uiState.currentPageIndex + 1} / ${uiState.pages.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                IconButton(
                                    onClick = { viewModel.goToPage(uiState.currentPageIndex + 1) },
                                    enabled = uiState.currentPageIndex < uiState.pages.lastIndex,
                                    modifier = Modifier.testTag("next_page_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "次のページ")
                                }
                            }
                        }

                        ZoomControlPill(
                            zoomProvider = { zoom },
                            onZoomOut = {
                                animateZoomTo((zoom / 1.35f).coerceAtLeast(CanvasViewportMath.MIN_ZOOM))
                            },
                            onResetZoom = {
                                animateZoomTo(1f, resetPan = true)
                            },
                            onZoomIn = {
                                val target = if (zoom >= 7.8f) CanvasViewportMath.MAX_ZOOM else zoom * 1.35f
                                animateZoomTo(target.coerceAtMost(CanvasViewportMath.MAX_ZOOM))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomControlPill(
    zoomProvider: () -> Float,
    onZoomOut: () -> Unit,
    onResetZoom: () -> Unit,
    onZoomIn: () -> Unit
) {
    val currentZoom = zoomProvider()
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 4.dp,
        shadowElevation = 6.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            IconButton(
                onClick = onZoomOut,
                enabled = currentZoom > CanvasViewportMath.MIN_ZOOM + 0.01f,
                modifier = Modifier.testTag("zoom_out_button")
            ) {
                Icon(Icons.Default.ZoomOut, contentDescription = "縮小")
            }
            Text(
                text = "${(currentZoom * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onResetZoom)
                    .padding(horizontal = 8.dp, vertical = 10.dp)
                    .testTag("reset_zoom_button")
            )
            IconButton(
                onClick = onZoomIn,
                enabled = currentZoom < CanvasViewportMath.MAX_ZOOM - 0.01f,
                modifier = Modifier.testTag("zoom_in_button")
            ) {
                Icon(Icons.Default.ZoomIn, contentDescription = "拡大")
            }
        }
    }
}

@Composable
private fun EditorToolDock(
    uiState: EditorUiState,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSelectTool: (ToolMode) -> Unit,
    onPickImage: () -> Unit,
    onSelectColor: (Long) -> Unit,
    onOpenColorPicker: () -> Unit,
    onSelectWidth: (Float) -> Unit
) {
    val activeColor = if (uiState.toolMode == ToolMode.HIGHLIGHTER) {
        uiState.highlighterColorHex
    } else {
        uiState.penColorHex
    }
    val quickColors = if (uiState.toolMode == ToolMode.HIGHLIGHTER) {
        PaperPresets.highlighterColors
    } else {
        listOf(0xFFFFFFFFL, 0xFF38BDF8L, 0xFFFBBF24L, 0xFFFB7185L, 0xFF111827L)
    }
    val quickWidths = if (uiState.toolMode == ToolMode.HIGHLIGHTER) {
        listOf(18f, 28f, 44f)
    } else {
        listOf(3f, 6f, 12f)
    }
    val currentWidth = if (uiState.toolMode == ToolMode.HIGHLIGHTER) uiState.highlighterWidth else uiState.penWidth

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IconButton(
            onClick = onUndo,
            enabled = uiState.canUndo,
            modifier = Modifier.testTag("tool_undo_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = stringResource(R.string.cd_undo))
        }
        IconButton(
            onClick = onRedo,
            enabled = uiState.canRedo,
            modifier = Modifier.testTag("tool_redo_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = stringResource(R.string.cd_redo))
        }

        DockDivider()

        ToolDockIconButton(
            icon = Icons.Default.Edit,
            label = "ペン",
            selected = uiState.toolMode == ToolMode.PEN,
            onClick = { onSelectTool(ToolMode.PEN) },
            testTag = "tool_pen"
        )
        ToolDockIconButton(
            icon = Icons.Default.BorderColor,
            label = "蛍光",
            selected = uiState.toolMode == ToolMode.HIGHLIGHTER,
            onClick = { onSelectTool(ToolMode.HIGHLIGHTER) },
            testTag = "tool_highlighter"
        )
        ToolDockIconButton(
            icon = Icons.Default.CleaningServices,
            label = "消去",
            selected = uiState.toolMode == ToolMode.ERASER,
            onClick = { onSelectTool(ToolMode.ERASER) },
            testTag = "tool_eraser"
        )
        ToolDockIconButton(
            icon = Icons.Default.Category,
            label = "図形",
            selected = uiState.toolMode == ToolMode.SHAPE,
            onClick = { onSelectTool(ToolMode.SHAPE) },
            testTag = "tool_shape"
        )
        ToolDockIconButton(
            icon = Icons.Default.Gesture,
            label = "選択",
            selected = uiState.toolMode == ToolMode.LASSO,
            onClick = { onSelectTool(ToolMode.LASSO) },
            testTag = "tool_lasso"
        )
        ToolDockIconButton(
            icon = Icons.Default.Title,
            label = "文字",
            selected = uiState.toolMode == ToolMode.TEXT,
            onClick = { onSelectTool(ToolMode.TEXT) },
            testTag = "tool_text"
        )
        IconButton(
            onClick = onPickImage,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("tool_insert_image")
        ) {
            Icon(Icons.Default.AddPhotoAlternate, contentDescription = "画像挿入")
        }
        ToolDockIconButton(
            icon = Icons.Default.Flare,
            label = "レーザー",
            selected = uiState.toolMode == ToolMode.LASER,
            onClick = { onSelectTool(ToolMode.LASER) },
            testTag = "tool_laser"
        )
        ToolDockIconButton(
            icon = Icons.Default.PanTool,
            label = "閲覧",
            selected = uiState.toolMode == ToolMode.PAN,
            onClick = { onSelectTool(ToolMode.PAN) },
            testTag = "tool_pan"
        )

        DockDivider()

        // Quick Ink Color Swatches
        quickColors.forEach { hex ->
            val isSelected = activeColor == hex
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    )
                    .clickable { onSelectColor(hex) }
                    .testTag("swatch_${hex.toString(16)}")
            )
        }
        IconButton(
            onClick = onOpenColorPicker,
            modifier = Modifier.testTag("tool_color_picker")
        ) {
            Icon(Icons.Default.Palette, contentDescription = "カラーパレット")
        }

        DockDivider()

        // Quick Stroke Widths
        quickWidths.forEachIndexed { idx, widthVal ->
            val isSelected = abs(currentWidth - widthVal) < 2.2f
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                    )
                    .clickable { onSelectWidth(widthVal) }
                    .testTag("stroke_width_$idx"),
                contentAlignment = Alignment.Center
            ) {
                val dotSize = (6 + idx * 4).dp
                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface)
                )
            }
        }
    }
}

@Composable
private fun ToolDockIconButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun DockDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .width(1.dp)
            .height(24.dp)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    )
}
