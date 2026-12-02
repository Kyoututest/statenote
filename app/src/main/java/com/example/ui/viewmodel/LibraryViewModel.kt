package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FolderEntity
import com.example.data.NotebookRepository
import com.example.data.NotebookSummary
import com.example.data.PreferencesRepository
import com.example.model.AppThemeMode
import com.example.model.CoverStyle
import com.example.model.LibraryFilter
import com.example.model.LibrarySort
import com.example.model.PaperTemplate
import com.example.model.PenStyle
import com.example.model.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LibraryUiState(
    val folders: List<FolderEntity> = emptyList(),
    val notebooks: List<NotebookSummary> = emptyList(),
    val currentFolder: FolderEntity? = null,
    val searchQuery: String = "",
    val filter: LibraryFilter = LibraryFilter.ALL,
    val sort: LibrarySort = LibrarySort.RECENT,
    val isImportingPdf: Boolean = false,
    val message: String? = null,
    val preferences: UserPreferences = UserPreferences()
)

class LibraryViewModel(
    private val repository: NotebookRepository,
    private val prefsRepo: PreferencesRepository
) : ViewModel() {

    private val selectedFolderId = MutableStateFlow<String?>(null)
    private val searchQuery = MutableStateFlow("")
    private val filter = MutableStateFlow(LibraryFilter.ALL)
    private val sort = MutableStateFlow(LibrarySort.RECENT)
    private val isImportingPdf = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    private val filtersFlow = combine(
        selectedFolderId,
        searchQuery,
        filter,
        sort
    ) { folderId, query, libFilter, libSort ->
        FilterParams(folderId, query, libFilter, libSort)
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        repository.folders,
        repository.notebookSummaries,
        prefsRepo.preferences,
        filtersFlow,
        combine(isImportingPdf, message) { importing, msg -> importing to msg }
    ) { folders, summaries, prefs, params, status ->
        val currentFolder = params.folderId?.let { id -> folders.firstOrNull { it.id == id } }
        val q = params.query.trim().lowercase()

        val filtered = summaries.filter { item ->
            val nb = item.notebook
            val matchesFilter = when (params.filter) {
                LibraryFilter.ALL -> {
                    if (q.isNotBlank()) true
                    else if (params.folderId != null) nb.folderId == params.folderId
                    else nb.folderId == null
                }
                LibraryFilter.FAVORITES -> nb.isFavorite
            }
            val matchesQuery = q.isBlank() || nb.title.lowercase().contains(q)
            matchesFilter && matchesQuery
        }.let { list ->
            when (params.sort) {
                LibrarySort.RECENT -> list.sortedByDescending { it.notebook.updatedAt }
                LibrarySort.TITLE -> list.sortedBy { it.notebook.title.lowercase() }
            }
        }

        val visibleFolders = if (params.filter == LibraryFilter.ALL && params.folderId == null && q.isBlank()) {
            folders
        } else if (params.filter == LibraryFilter.ALL && q.isNotBlank()) {
            folders.filter { it.name.lowercase().contains(q) }
        } else {
            emptyList()
        }

        LibraryUiState(
            folders = visibleFolders,
            notebooks = filtered,
            currentFolder = currentFolder,
            searchQuery = params.query,
            filter = params.filter,
            sort = params.sort,
            isImportingPdf = status.first,
            message = status.second,
            preferences = prefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = LibraryUiState()
    )

    fun selectFolder(folderId: String?) {
        selectedFolderId.value = folderId
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setFilter(newFilter: LibraryFilter) {
        filter.value = newFilter
        if (newFilter == LibraryFilter.FAVORITES) {
            selectedFolderId.value = null
        }
    }

    fun toggleSort() {
        sort.update { if (it == LibrarySort.RECENT) LibrarySort.TITLE else LibrarySort.RECENT }
    }

    fun clearMessage() {
        message.value = null
    }

    fun createFolder(name: String, colorHex: Long) {
        viewModelScope.launch {
            repository.createFolder(name, colorHex)
        }
    }

    fun renameFolder(folder: FolderEntity, newName: String) {
        viewModelScope.launch {
            repository.renameFolder(folder, newName)
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            if (selectedFolderId.value == folderId) {
                selectedFolderId.value = null
            }
            repository.deleteFolder(folderId)
        }
    }

    fun createNotebook(
        title: String,
        coverStyle: CoverStyle,
        paperColor: Long,
        template: PaperTemplate,
        folderId: String? = selectedFolderId.value,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val id = repository.createNotebook(
                title = title,
                folderId = folderId,
                coverStyle = coverStyle,
                paperColor = paperColor,
                template = template
            )
            onCreated(id)
        }
    }

    fun createQuickNote(onCreated: (String) -> Unit) {
        val prefs = uiState.value.preferences
        viewModelScope.launch {
            val id = repository.createNotebook(
                title = "クイックノート",
                folderId = selectedFolderId.value,
                coverStyle = CoverStyle.OBSIDIAN,
                paperColor = prefs.defaultPaperColor,
                template = prefs.defaultTemplate
            )
            onCreated(id)
        }
    }

    fun importPdf(uri: Uri, onImported: (String) -> Unit) {
        val prefs = uiState.value.preferences
        viewModelScope.launch {
            isImportingPdf.value = true
            val result = repository.importPdfAsNotebook(
                uri = uri,
                folderId = selectedFolderId.value,
                defaultPaperColor = prefs.defaultPaperColor,
                defaultTemplate = prefs.defaultTemplate
            )
            isImportingPdf.value = false
            result.onSuccess { notebookId ->
                message.value = "PDFをインポートしました"
                onImported(notebookId)
            }.onFailure { err ->
                message.value = err.localizedMessage ?: "PDFのインポートに失敗しました"
            }
        }
    }

    fun toggleFavorite(notebookId: String, currentFavorite: Boolean) {
        viewModelScope.launch {
            repository.setFavorite(notebookId, !currentFavorite)
        }
    }

    fun renameNotebook(notebookId: String, newTitle: String) {
        viewModelScope.launch {
            repository.renameNotebook(notebookId, newTitle)
        }
    }

    fun moveNotebookToFolder(notebookId: String, folderId: String?) {
        viewModelScope.launch {
            repository.moveNotebookToFolder(notebookId, folderId)
        }
    }

    fun duplicateNotebook(notebookId: String) {
        viewModelScope.launch {
            repository.duplicateNotebook(notebookId)
            message.value = "ノートを複製しました"
        }
    }

    fun deleteNotebook(notebookId: String) {
        viewModelScope.launch {
            repository.deleteNotebook(notebookId)
            message.value = "ノートを削除しました"
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setDefaultPaperColor(colorHex: Long) {
        viewModelScope.launch { prefsRepo.setDefaultPaperColor(colorHex) }
    }

    fun setDefaultTemplate(template: PaperTemplate) {
        viewModelScope.launch { prefsRepo.setDefaultTemplate(template) }
    }

    fun setDefaultPenColor(colorHex: Long) {
        viewModelScope.launch { prefsRepo.setDefaultPenColor(colorHex) }
    }

    fun setDefaultPenWidth(width: Float) {
        viewModelScope.launch { prefsRepo.setDefaultPenWidth(width) }
    }

    fun setDefaultPenStyle(style: PenStyle) {
        viewModelScope.launch { prefsRepo.setDefaultPenStyle(style) }
    }

    fun setInvertPdfInDarkSheet(invert: Boolean) {
        viewModelScope.launch { prefsRepo.setInvertPdfInDarkSheet(invert) }
    }

    private data class FilterParams(
        val folderId: String?,
        val query: String,
        val filter: LibraryFilter,
        val sort: LibrarySort
    )
}
