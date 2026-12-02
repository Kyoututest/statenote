package com.example.data

import android.net.Uri
import com.example.model.CoverStyle
import com.example.model.PageContent
import com.example.model.PaperPresets
import com.example.model.PaperTemplate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.io.File
import java.util.UUID

class NotebookRepository(
    private val db: SlateNoteDatabase,
    private val pdfManager: PdfManager
) {
    private val folderDao = db.folderDao()
    private val notebookDao = db.notebookDao()
    private val pageDao = db.pageDao()

    val folders: Flow<List<FolderEntity>> = folderDao.observeAllFolders()

    val notebookSummaries: Flow<List<NotebookSummary>> = combine(
        notebookDao.observeAllNotebooks(),
        pageDao.observePageCounts()
    ) { notebooks, counts ->
        val countMap = counts.associate { it.notebookId to it.pageCount }
        notebooks.map { nb -> NotebookSummary(nb, countMap[nb.id] ?: 0) }
    }

    fun observeNotebook(notebookId: String): Flow<NotebookEntity?> =
        notebookDao.observeNotebook(notebookId)

    fun observePages(notebookId: String): Flow<List<PageEntity>> =
        pageDao.observePagesForNotebook(notebookId)

    suspend fun getPages(notebookId: String): List<PageEntity> =
        pageDao.getPagesForNotebook(notebookId)

    suspend fun createFolder(name: String, colorHex: Long): FolderEntity {
        val now = System.currentTimeMillis()
        val folder = FolderEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "新しいフォルダ" },
            colorHex = colorHex,
            createdAt = now,
            updatedAt = now
        )
        folderDao.insertFolder(folder)
        return folder
    }

    suspend fun renameFolder(folder: FolderEntity, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        folderDao.updateFolder(folder.copy(name = clean, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteFolder(folderId: String) {
        notebookDao.clearFolderFromNotebooks(folderId)
        folderDao.deleteFolder(folderId)
    }

    suspend fun createNotebook(
        title: String,
        folderId: String?,
        coverStyle: CoverStyle,
        paperColor: Long,
        template: PaperTemplate
    ): String {
        val now = System.currentTimeMillis()
        val notebookId = UUID.randomUUID().toString()
        val notebook = NotebookEntity(
            id = notebookId,
            folderId = folderId,
            title = title.trim().ifBlank { "無題のノート" },
            coverStyle = coverStyle.name,
            defaultPaperColor = paperColor,
            defaultTemplate = template.name,
            createdAt = now,
            updatedAt = now
        )
        val firstPage = PageEntity(
            id = UUID.randomUUID().toString(),
            notebookId = notebookId,
            pageIndex = 0,
            paperColor = paperColor,
            template = template.name,
            updatedAt = now
        )
        notebookDao.insertNotebook(notebook)
        pageDao.insertPage(firstPage)
        return notebookId
    }

    suspend fun importPdfAsNotebook(
        uri: Uri,
        folderId: String?,
        defaultPaperColor: Long = PaperPresets.DEFAULT_BLACK_PAPER,
        defaultTemplate: PaperTemplate = PaperTemplate.DOTS
    ): Result<String> {
        val imported = pdfManager.importPdfFromUri(uri).getOrElse { return Result.failure(it) }
        val now = System.currentTimeMillis()
        val notebookId = UUID.randomUUID().toString()
        val notebook = NotebookEntity(
            id = notebookId,
            folderId = folderId,
            title = imported.title,
            coverStyle = CoverStyle.PDF_COVER.name,
            defaultPaperColor = defaultPaperColor,
            defaultTemplate = defaultTemplate.name,
            isPdfDocument = true,
            sourcePdfPath = imported.localFilePath,
            createdAt = now,
            updatedAt = now
        )
        val pages = imported.pages.mapIndexed { idx, spec ->
            PageEntity(
                id = UUID.randomUUID().toString(),
                notebookId = notebookId,
                pageIndex = idx,
                paperColor = defaultPaperColor,
                template = "PDF",
                pdfFilePath = imported.localFilePath,
                pdfPageIndex = spec.pageIndex,
                pageWidth = spec.width,
                pageHeight = spec.height,
                updatedAt = now
            )
        }
        notebookDao.insertNotebook(notebook)
        pageDao.insertPages(pages)
        return Result.success(notebookId)
    }

    suspend fun setFavorite(notebookId: String, favorite: Boolean) {
        notebookDao.setFavorite(notebookId, favorite)
    }

    suspend fun renameNotebook(notebookId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        notebookDao.renameNotebook(notebookId, clean)
    }

    suspend fun moveNotebookToFolder(notebookId: String, folderId: String?) {
        notebookDao.moveToFolder(notebookId, folderId)
    }

    suspend fun duplicateNotebook(notebookId: String): String? {
        val original = notebookDao.getNotebookById(notebookId) ?: return null
        val originalPages = pageDao.getPagesForNotebook(notebookId)
        val now = System.currentTimeMillis()
        val newId = UUID.randomUUID().toString()
        val copyNotebook = original.copy(
            id = newId,
            title = "${original.title} (コピー)",
            isFavorite = false,
            lastOpenedPageIndex = 0,
            createdAt = now,
            updatedAt = now
        )
        val copyPages = originalPages.map { p ->
            p.copy(
                id = UUID.randomUUID().toString(),
                notebookId = newId,
                updatedAt = now
            )
        }
        notebookDao.insertNotebook(copyNotebook)
        pageDao.insertPages(copyPages)
        return newId
    }

    suspend fun deleteNotebook(notebookId: String) {
        val nb = notebookDao.getNotebookById(notebookId)
        notebookDao.deleteNotebook(notebookId)
        // Only remove sourcePdfPath if no other duplicated notebook references it
        if (nb?.sourcePdfPath != null) {
            pdfManager.deleteFileIfLocal(nb.sourcePdfPath)
        }
    }

    suspend fun updateLastOpenedPage(notebookId: String, pageIndex: Int) {
        notebookDao.updateLastOpenedPage(notebookId, pageIndex)
    }

    suspend fun savePageContent(page: PageEntity, content: PageContent) {
        val now = System.currentTimeMillis()
        val updated = page.copy(
            strokesJson = PageContentSerializer.encodeStrokes(content.strokes),
            shapesJson = PageContentSerializer.encodeShapes(content.shapes),
            textsJson = PageContentSerializer.encodeTexts(content.texts),
            imagesJson = PageContentSerializer.encodeImages(content.images),
            updatedAt = now
        )
        pageDao.updatePage(updated)
        notebookDao.touchNotebook(page.notebookId, now)
    }

    suspend fun updatePageAppearance(
        page: PageEntity,
        paperColor: Long,
        template: PaperTemplate,
        applyToAllPages: Boolean
    ) {
        val now = System.currentTimeMillis()
        if (applyToAllPages) {
            val allPages = pageDao.getPagesForNotebook(page.notebookId).map { p ->
                if (p.pdfFilePath != null) {
                    p.copy(paperColor = paperColor, updatedAt = now)
                } else {
                    p.copy(paperColor = paperColor, template = template.name, updatedAt = now)
                }
            }
            pageDao.updatePages(allPages)
            notebookDao.getNotebookById(page.notebookId)?.let { nb ->
                notebookDao.updateNotebook(
                    nb.copy(
                        defaultPaperColor = paperColor,
                        defaultTemplate = template.name,
                        updatedAt = now
                    )
                )
            }
        } else {
            val nextTemplate = if (page.pdfFilePath != null) page.template else template.name
            pageDao.updatePage(page.copy(paperColor = paperColor, template = nextTemplate, updatedAt = now))
            notebookDao.touchNotebook(page.notebookId, now)
        }
    }

    suspend fun togglePageBookmark(page: PageEntity) {
        pageDao.updatePage(page.copy(isBookmarked = !page.isBookmarked, updatedAt = System.currentTimeMillis()))
    }

    suspend fun insertPageAfter(
        notebookId: String,
        afterIndex: Int,
        paperColor: Long,
        template: PaperTemplate
    ): Int {
        val currentPages = pageDao.getPagesForNotebook(notebookId).sortedBy { it.pageIndex }
        val insertAt = (afterIndex + 1).coerceIn(0, currentPages.size)
        val now = System.currentTimeMillis()
        val newPage = PageEntity(
            id = UUID.randomUUID().toString(),
            notebookId = notebookId,
            pageIndex = insertAt,
            paperColor = paperColor,
            template = template.name,
            updatedAt = now
        )
        val mutable = currentPages.toMutableList()
        mutable.add(insertAt, newPage)
        val reindexed = mutable.mapIndexed { index, p -> p.copy(pageIndex = index) }
        pageDao.insertPages(reindexed)
        notebookDao.touchNotebook(notebookId, now)
        return insertAt
    }

    suspend fun duplicatePage(notebookId: String, pageIndex: Int): Int {
        val currentPages = pageDao.getPagesForNotebook(notebookId).sortedBy { it.pageIndex }
        val target = currentPages.getOrNull(pageIndex) ?: return pageIndex
        val insertAt = pageIndex + 1
        val now = System.currentTimeMillis()
        val copy = target.copy(
            id = UUID.randomUUID().toString(),
            pageIndex = insertAt,
            updatedAt = now
        )
        val mutable = currentPages.toMutableList()
        mutable.add(insertAt, copy)
        val reindexed = mutable.mapIndexed { index, p -> p.copy(pageIndex = index) }
        pageDao.insertPages(reindexed)
        notebookDao.touchNotebook(notebookId, now)
        return insertAt
    }

    suspend fun movePage(notebookId: String, fromIndex: Int, toIndex: Int) {
        val currentPages = pageDao.getPagesForNotebook(notebookId).sortedBy { it.pageIndex }
        if (fromIndex !in currentPages.indices || toIndex !in currentPages.indices || fromIndex == toIndex) return
        val mutable = currentPages.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        val reindexed = mutable.mapIndexed { index, p -> p.copy(pageIndex = index) }
        pageDao.updatePages(reindexed)
        notebookDao.touchNotebook(notebookId)
    }

    suspend fun deletePage(notebookId: String, pageId: String) {
        val currentPages = pageDao.getPagesForNotebook(notebookId).sortedBy { it.pageIndex }
        if (currentPages.size <= 1) return
        pageDao.deletePage(pageId)
        val remaining = currentPages.filterNot { it.id == pageId }
            .mapIndexed { index, p -> p.copy(pageIndex = index) }
        pageDao.updatePages(remaining)
        notebookDao.touchNotebook(notebookId)
    }

    suspend fun exportNotebookToPdf(
        notebookId: String,
        onlyPageIndex: Int? = null,
        includePaperBackground: Boolean = true,
        invertPdfPages: Boolean = false,
        destinationUri: Uri? = null
    ): Result<File> {
        val nb = notebookDao.getNotebookById(notebookId)
            ?: return Result.failure(IllegalStateException("ノートが見つかりません"))
        val pages = pageDao.getPagesForNotebook(notebookId).sortedBy { it.pageIndex }
        val targetPages = if (onlyPageIndex != null) {
            listOfNotNull(pages.getOrNull(onlyPageIndex))
        } else {
            pages
        }
        return pdfManager.exportPagesToPdf(
            title = nb.title,
            pages = targetPages,
            includePaperBackground = includePaperBackground,
            invertPdfPages = invertPdfPages,
            destinationUri = destinationUri
        )
    }
}
