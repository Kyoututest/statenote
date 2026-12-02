package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.CoverStyle
import com.example.model.PaperPresets
import com.example.model.PaperTemplate

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: Long = 0xFF60A5FAL,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "notebooks",
    indices = [Index(value = ["folderId"])]
)
data class NotebookEntity(
    @PrimaryKey val id: String,
    val folderId: String? = null,
    val title: String,
    val coverStyle: String = CoverStyle.OBSIDIAN.name,
    val defaultPaperColor: Long = PaperPresets.DEFAULT_BLACK_PAPER,
    val defaultTemplate: String = PaperTemplate.DOTS.name,
    val isFavorite: Boolean = false,
    val isPdfDocument: Boolean = false,
    val sourcePdfPath: String? = null,
    val lastOpenedPageIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "pages",
    foreignKeys = [
        ForeignKey(
            entity = NotebookEntity::class,
            parentColumns = ["id"],
            childColumns = ["notebookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["notebookId", "pageIndex"])]
)
data class PageEntity(
    @PrimaryKey val id: String,
    val notebookId: String,
    val pageIndex: Int,
    val paperColor: Long = PaperPresets.DEFAULT_BLACK_PAPER,
    val template: String = PaperTemplate.DOTS.name,
    val pdfFilePath: String? = null,
    val pdfPageIndex: Int = -1,
    val pageWidth: Float = 1200f,
    val pageHeight: Float = 1697f,
    val isBookmarked: Boolean = false,
    val strokesJson: String = "[]",
    val shapesJson: String = "[]",
    val textsJson: String = "[]",
    val imagesJson: String = "[]",
    val updatedAt: Long = System.currentTimeMillis()
)

data class NotebookSummary(
    val notebook: NotebookEntity,
    val pageCount: Int
)
