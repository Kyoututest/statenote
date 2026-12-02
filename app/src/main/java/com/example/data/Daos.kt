package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY name ASC")
    fun observeAllFolders(): Flow<List<FolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity)

    @Update
    suspend fun updateFolder(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: String)
}

@Dao
interface NotebookDao {
    @Query("SELECT * FROM notebooks ORDER BY updatedAt DESC")
    fun observeAllNotebooks(): Flow<List<NotebookEntity>>

    @Query("SELECT * FROM notebooks WHERE isFavorite = 1 ORDER BY updatedAt DESC")
    fun observeFavoriteNotebooks(): Flow<List<NotebookEntity>>

    @Query("SELECT * FROM notebooks WHERE id = :notebookId")
    fun observeNotebook(notebookId: String): Flow<NotebookEntity?>

    @Query("SELECT * FROM notebooks WHERE id = :notebookId")
    suspend fun getNotebookById(notebookId: String): NotebookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotebook(notebook: NotebookEntity)

    @Update
    suspend fun updateNotebook(notebook: NotebookEntity)

    @Query("UPDATE notebooks SET isFavorite = :favorite, updatedAt = :updatedAt WHERE id = :notebookId")
    suspend fun setFavorite(notebookId: String, favorite: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE notebooks SET title = :title, updatedAt = :updatedAt WHERE id = :notebookId")
    suspend fun renameNotebook(notebookId: String, title: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE notebooks SET folderId = :folderId, updatedAt = :updatedAt WHERE id = :notebookId")
    suspend fun moveToFolder(notebookId: String, folderId: String?, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE notebooks SET lastOpenedPageIndex = :pageIndex WHERE id = :notebookId")
    suspend fun updateLastOpenedPage(notebookId: String, pageIndex: Int)

    @Query("UPDATE notebooks SET updatedAt = :updatedAt WHERE id = :notebookId")
    suspend fun touchNotebook(notebookId: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM notebooks WHERE id = :notebookId")
    suspend fun deleteNotebook(notebookId: String)

    @Query("UPDATE notebooks SET folderId = NULL WHERE folderId = :folderId")
    suspend fun clearFolderFromNotebooks(folderId: String)
}

@Dao
interface PageDao {
    @Query("SELECT * FROM pages WHERE notebookId = :notebookId ORDER BY pageIndex ASC")
    fun observePagesForNotebook(notebookId: String): Flow<List<PageEntity>>

    @Query("SELECT * FROM pages WHERE notebookId = :notebookId ORDER BY pageIndex ASC")
    suspend fun getPagesForNotebook(notebookId: String): List<PageEntity>

    @Query("SELECT notebookId, COUNT(*) as pageCount FROM pages GROUP BY notebookId")
    fun observePageCounts(): Flow<List<NotebookPageCount>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPages(pages: List<PageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPage(page: PageEntity)

    @Update
    suspend fun updatePage(page: PageEntity)

    @Update
    suspend fun updatePages(pages: List<PageEntity>)

    @Query("DELETE FROM pages WHERE id = :pageId")
    suspend fun deletePage(pageId: String)
}

data class NotebookPageCount(
    val notebookId: String,
    val pageCount: Int
)
