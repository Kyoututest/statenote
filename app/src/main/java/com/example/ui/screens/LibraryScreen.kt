package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FolderEntity
import com.example.data.NotebookSummary
import com.example.model.AppThemeMode
import com.example.model.CoverStyle
import com.example.model.LibraryFilter
import com.example.model.LibrarySort
import com.example.model.PaperPresets
import com.example.ui.components.NewFolderDialog
import com.example.ui.components.NewNotebookDialog
import com.example.ui.viewmodel.LibraryUiState
import com.example.ui.viewmodel.LibraryViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LibraryTab {
    DOCUMENTS,
    FAVORITES,
    SETTINGS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    uiState: LibraryUiState,
    viewModel: LibraryViewModel,
    onOpenNotebook: (String) -> Unit
) {
    var activeTab by remember { mutableStateOf(LibraryTab.DOCUMENTS) }
    var showNewNotebookDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<NotebookSummary?>(null) }
    var deleteTarget by remember { mutableStateOf<NotebookSummary?>(null) }
    var moveTarget by remember { mutableStateOf<NotebookSummary?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.message) {
        val msg = uiState.message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importPdf(uri) { notebookId ->
                onOpenNotebook(notebookId)
            }
        }
    }

    if (showNewNotebookDialog) {
        NewNotebookDialog(
            defaultPaperColor = uiState.preferences.defaultPaperColor,
            defaultTemplate = uiState.preferences.defaultTemplate,
            onDismiss = { showNewNotebookDialog = false },
            onCreate = { title, cover, paperColor, template ->
                showNewNotebookDialog = false
                viewModel.createNotebook(title, cover, paperColor, template) { newId ->
                    onOpenNotebook(newId)
                }
            }
        )
    }

    if (showNewFolderDialog) {
        NewFolderDialog(
            onDismiss = { showNewFolderDialog = false },
            onConfirm = { name, colorHex ->
                showNewFolderDialog = false
                viewModel.createFolder(name, colorHex)
            }
        )
    }

    renameTarget?.let { target ->
        var text by remember(target.notebook.id) { mutableStateOf(target.notebook.title) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("ノートの名前を変更") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text("タイトル") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameNotebook(target.notebook.id, text)
                    renameTarget = null
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("キャンセル") }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("ノートを削除しますか？") },
            text = { Text("「${target.notebook.title}」とすべてのページ・手書きデータは完全に削除されます。") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteNotebook(target.notebook.id)
                    deleteTarget = null
                }) { Text("削除") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("キャンセル") }
            }
        )
    }

    moveTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { moveTarget = null },
            title = { Text("フォルダへ移動") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                viewModel.moveNotebookToFolder(target.notebook.id, null)
                                moveTarget = null
                            },
                        tonalElevation = 2.dp
                    ) {
                        Text(
                            "ルート（フォルダなし）",
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    uiState.folders.forEach { folder ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    viewModel.moveNotebookToFolder(target.notebook.id, folder.id)
                                    moveTarget = null
                                },
                            tonalElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Folder, contentDescription = null, tint = Color(folder.colorHex))
                                Text(folder.name, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { moveTarget = null }) { Text("閉じる") }
            }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    navigationIcon = {
                        if (activeTab == LibraryTab.DOCUMENTS && uiState.currentFolder != null) {
                            IconButton(
                                onClick = { viewModel.selectFolder(null) },
                                modifier = Modifier.testTag("back_from_folder_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                            }
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = when (activeTab) {
                                    LibraryTab.DOCUMENTS -> uiState.currentFolder?.name ?: stringResource(R.string.app_name)
                                    LibraryTab.FAVORITES -> stringResource(R.string.nav_favorites)
                                    LibraryTab.SETTINGS -> stringResource(R.string.settings_title)
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (activeTab == LibraryTab.DOCUMENTS && uiState.currentFolder == null) {
                                Text(
                                    text = "黒紙・白ペン標準デジタルノート",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        if (activeTab != LibraryTab.SETTINGS) {
                            IconButton(
                                onClick = { viewModel.toggleSort() },
                                modifier = Modifier.testTag("sort_toggle_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = if (uiState.sort == LibrarySort.RECENT) "更新順" else "名前順"
                                )
                            }
                            IconButton(
                                onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                                modifier = Modifier.testTag("topbar_import_pdf_button")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = stringResource(R.string.action_import_pdf))
                            }
                        }
                        IconButton(
                            onClick = {
                                val next = if (uiState.preferences.themeMode == AppThemeMode.DARK) {
                                    AppThemeMode.LIGHT
                                } else {
                                    AppThemeMode.DARK
                                }
                                viewModel.setThemeMode(next)
                            },
                            modifier = Modifier.testTag("quick_theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (uiState.preferences.themeMode == AppThemeMode.LIGHT) {
                                    Icons.Default.DarkMode
                                } else {
                                    Icons.Default.LightMode
                                },
                                contentDescription = "テーマ切替"
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = activeTab == LibraryTab.DOCUMENTS,
                            onClick = {
                                activeTab = LibraryTab.DOCUMENTS
                                viewModel.setFilter(LibraryFilter.ALL)
                            },
                            icon = {
                                Icon(
                                    if (activeTab == LibraryTab.DOCUMENTS) Icons.Filled.Description else Icons.Outlined.Description,
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(R.string.nav_documents)) },
                            modifier = Modifier.testTag("nav_documents")
                        )
                        NavigationBarItem(
                            selected = activeTab == LibraryTab.FAVORITES,
                            onClick = {
                                activeTab = LibraryTab.FAVORITES
                                viewModel.setFilter(LibraryFilter.FAVORITES)
                            },
                            icon = {
                                Icon(
                                    if (activeTab == LibraryTab.FAVORITES) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(R.string.nav_favorites)) },
                            modifier = Modifier.testTag("nav_favorites")
                        )
                        NavigationBarItem(
                            selected = activeTab == LibraryTab.SETTINGS,
                            onClick = { activeTab = LibraryTab.SETTINGS },
                            icon = {
                                Icon(
                                    if (activeTab == LibraryTab.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(R.string.nav_settings)) },
                            modifier = Modifier.testTag("nav_settings")
                        )
                    }
                }
            },
            floatingActionButton = {
                if (activeTab == LibraryTab.DOCUMENTS) {
                    ExtendedFloatingActionButton(
                        onClick = { showNewNotebookDialog = true },
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text(stringResource(R.string.action_new_notebook)) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_new_notebook")
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(Modifier.height(12.dp))
                        NavigationRailItem(
                            selected = activeTab == LibraryTab.DOCUMENTS,
                            onClick = {
                                activeTab = LibraryTab.DOCUMENTS
                                viewModel.setFilter(LibraryFilter.ALL)
                            },
                            icon = { Icon(Icons.Default.Description, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_documents)) }
                        )
                        NavigationRailItem(
                            selected = activeTab == LibraryTab.FAVORITES,
                            onClick = {
                                activeTab = LibraryTab.FAVORITES
                                viewModel.setFilter(LibraryFilter.FAVORITES)
                            },
                            icon = { Icon(Icons.Default.Star, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_favorites)) }
                        )
                        NavigationRailItem(
                            selected = activeTab == LibraryTab.SETTINGS,
                            onClick = { activeTab = LibraryTab.SETTINGS },
                            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_settings)) }
                        )
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    if (activeTab == LibraryTab.SETTINGS) {
                        SettingsScreen(
                            preferences = uiState.preferences,
                            viewModel = viewModel
                        )
                    } else {
                        DocumentShelfContent(
                            uiState = uiState,
                            activeTab = activeTab,
                            onSearchChange = viewModel::setSearchQuery,
                            onQuickNote = {
                                viewModel.createQuickNote(onOpenNotebook)
                            },
                            onNewNotebook = { showNewNotebookDialog = true },
                            onImportPdf = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                            onNewFolder = { showNewFolderDialog = true },
                            onSelectFolder = viewModel::selectFolder,
                            onDeleteFolder = viewModel::deleteFolder,
                            onOpenNotebook = onOpenNotebook,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onRename = { renameTarget = it },
                            onDuplicate = { viewModel.duplicateNotebook(it.notebook.id) },
                            onMove = { moveTarget = it },
                            onDelete = { deleteTarget = it }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DocumentShelfContent(
    uiState: LibraryUiState,
    activeTab: LibraryTab,
    onSearchChange: (String) -> Unit,
    onQuickNote: () -> Unit,
    onNewNotebook: () -> Unit,
    onImportPdf: () -> Unit,
    onNewFolder: () -> Unit,
    onSelectFolder: (String?) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onOpenNotebook: (String) -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    onRename: (NotebookSummary) -> Unit,
    onDuplicate: (NotebookSummary) -> Unit,
    onMove: (NotebookSummary) -> Unit,
    onDelete: (NotebookSummary) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = uiState.isImportingPdf) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        // Search & Quick Action Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = stringResource(R.string.cd_search)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_search_input")
            )

            if (activeTab == LibraryTab.DOCUMENTS) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilledTonalButton(
                            onClick = onQuickNote,
                            modifier = Modifier.testTag("quick_note_button")
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_quick_note))
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = onImportPdf,
                            modifier = Modifier.testTag("shelf_import_pdf_button")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_import_pdf))
                        }
                    }
                    if (uiState.currentFolder == null) {
                        item {
                            OutlinedButton(
                                onClick = onNewFolder,
                                modifier = Modifier.testTag("new_folder_button")
                            ) {
                                Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_new_folder))
                            }
                        }
                    }
                }
            }
        }

        if (uiState.folders.isEmpty() && uiState.notebooks.isEmpty()) {
            EmptyShelfView(
                isFavorites = activeTab == LibraryTab.FAVORITES,
                onNewNotebook = onNewNotebook,
                onImportPdf = onImportPdf
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (uiState.folders.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            "フォルダ",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(uiState.folders, key = { "folder_${it.id}" }) { folder ->
                        FolderGridCard(
                            folder = folder,
                            onClick = { onSelectFolder(folder.id) },
                            onDelete = { onDeleteFolder(folder.id) }
                        )
                    }
                }

                if (uiState.notebooks.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            if (activeTab == LibraryTab.FAVORITES) "お気に入りノート" else "ノート・PDF (${uiState.notebooks.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(uiState.notebooks, key = { "nb_${it.notebook.id}" }) { summary ->
                        NotebookGridCard(
                            summary = summary,
                            onClick = { onOpenNotebook(summary.notebook.id) },
                            onToggleFavorite = { onToggleFavorite(summary.notebook.id, summary.notebook.isFavorite) },
                            onRename = { onRename(summary) },
                            onDuplicate = { onDuplicate(summary) },
                            onMove = { onMove(summary) },
                            onDelete = { onDelete(summary) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderGridCard(
    folder: FolderEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("folder_card_${folder.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Folder,
                contentDescription = null,
                tint = Color(folder.colorHex),
                modifier = Modifier.size(32.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = folder.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.cd_more_options))
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("フォルダを削除") },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun NotebookGridCard(
    summary: NotebookSummary,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit
) {
    val nb = summary.notebook
    val coverStyle = CoverStyle.entries.firstOrNull { it.name == nb.coverStyle } ?: CoverStyle.OBSIDIAN
    var menuExpanded by remember { mutableStateOf(false) }
    val dateLabel = remember(nb.updatedAt) {
        SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()).format(Date(nb.updatedAt))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("notebook_card_${nb.id}")
    ) {
        // Tactile 3:4 Notebook Cover
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.75f)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(coverStyle.primaryHex),
                            Color(coverStyle.primaryHex).copy(alpha = 0.85f)
                        )
                    )
                )
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    RoundedCornerShape(14.dp)
                )
        ) {
            if (coverStyle == CoverStyle.OBSIDIAN) {
                Image(
                    painter = painterResource(R.drawable.img_cover_obsidian),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    alpha = 0.55f
                )
            } else if (coverStyle == CoverStyle.AURORA) {
                Image(
                    painter = painterResource(R.drawable.img_cover_aurora),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    alpha = 0.65f
                )
            }

            // Left Spine Accent
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(10.dp)
                    .background(Color(coverStyle.accentHex).copy(alpha = 0.78f))
            )

            // Top Badges
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 6.dp, top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (nb.isPdfDocument) {
                    Surface(
                        color = Color(0xFF1D4ED8).copy(alpha = 0.9f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            "PDF",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                } else {
                    val isDarkSheet = PaperPresets.isDarkPaper(nb.defaultPaperColor)
                    Surface(
                        color = Color(nb.defaultPaperColor),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(20.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (isDarkSheet) Color.White else Color.Black)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (nb.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = stringResource(R.string.cd_favorite),
                        tint = if (nb.isFavorite) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            // Cover Title Label
            Surface(
                color = Color.Black.copy(alpha = 0.45f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 18.dp, end = 12.dp, bottom = 14.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Text(
                        text = nb.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${summary.pageCount} ページ",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = nb.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.cd_more_options))
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.rename)) },
                        onClick = { menuExpanded = false; onRename() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.duplicate)) },
                        onClick = { menuExpanded = false; onDuplicate() }
                    )
                    DropdownMenuItem(
                        text = { Text("フォルダへ移動") },
                        onClick = { menuExpanded = false; onMove() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) },
                        onClick = { menuExpanded = false; onDelete() }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyShelfView(
    isFavorites: Boolean,
    onNewNotebook: () -> Unit,
    onImportPdf: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.img_empty_shelf),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = if (isFavorites) {
                    stringResource(R.string.empty_favorites_title)
                } else {
                    stringResource(R.string.empty_shelf_title)
                },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (isFavorites) {
                    stringResource(R.string.empty_favorites_subtitle)
                } else {
                    stringResource(R.string.empty_shelf_subtitle)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!isFavorites) {
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onNewNotebook,
                        modifier = Modifier.testTag("empty_new_notebook_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_new_notebook))
                    }
                    OutlinedButton(
                        onClick = onImportPdf,
                        modifier = Modifier.testTag("empty_import_pdf_button")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_import_pdf))
                    }
                }
            }
        }
    }
}
