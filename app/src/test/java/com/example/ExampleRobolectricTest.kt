package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.NotebookRepository
import com.example.data.PageContentSerializer
import com.example.data.PdfManager
import com.example.data.PreferencesRepository
import com.example.data.SlateNoteDatabase
import com.example.model.AppThemeMode
import com.example.model.CoverStyle
import com.example.model.PageContent
import com.example.model.PaperPresets
import com.example.model.PaperTemplate
import com.example.model.PenStyle
import com.example.model.ShapeItem
import com.example.model.ShapeKind
import com.example.model.StrokeItem
import com.example.model.StrokePoint
import com.example.model.TextBoxItem
import com.example.model.UserPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @Test
    fun `app name and defaults match specification`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("SlateNote", appName)

        val defaults = UserPreferences()
        assertEquals(AppThemeMode.DARK, defaults.themeMode)
        assertEquals(PaperPresets.DEFAULT_BLACK_PAPER, defaults.defaultPaperColor)
        assertEquals(PaperPresets.DEFAULT_WHITE_PEN, defaults.defaultPenColor)
        assertTrue(PaperPresets.isDarkPaper(defaults.defaultPaperColor))
    }

    @Test
    fun `page content serializer round trips strokes shapes and text`() {
        val original = PageContent(
            strokes = listOf(
                StrokeItem(
                    id = "s1",
                    isHighlighter = false,
                    penStyle = PenStyle.FOUNTAIN,
                    colorHex = PaperPresets.DEFAULT_WHITE_PEN,
                    strokeWidth = 6f,
                    alpha = 1f,
                    points = listOf(StrokePoint(10f, 20f), StrokePoint(100f, 150f))
                )
            ),
            shapes = listOf(
                ShapeItem(
                    id = "sh1",
                    kind = ShapeKind.ARROW,
                    startX = 20f,
                    startY = 30f,
                    endX = 200f,
                    endY = 240f,
                    colorHex = 0xFF38BDF8L,
                    strokeWidth = 4f
                )
            ),
            texts = listOf(
                TextBoxItem(
                    id = "t1",
                    text = "テスト注釈",
                    x = 50f,
                    y = 80f,
                    width = 300f,
                    fontSize = 28f,
                    colorHex = PaperPresets.DEFAULT_WHITE_PEN
                )
            )
        )

        val decoded = PageContentSerializer.decodePageContent(
            strokesJson = PageContentSerializer.encodeStrokes(original.strokes),
            shapesJson = PageContentSerializer.encodeShapes(original.shapes),
            textsJson = PageContentSerializer.encodeTexts(original.texts),
            imagesJson = PageContentSerializer.encodeImages(original.images)
        )

        assertEquals(original, decoded)
    }

    @Test
    fun `repository creates notebook manages pages and saves ink`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, SlateNoteDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val pdfManager = PdfManager(context)
        val repo = NotebookRepository(db, pdfManager)

        val folder = repo.createFolder("仕事", 0xFF60A5FAL)
        val notebookId = repo.createNotebook(
            title = "会議メモ",
            folderId = folder.id,
            coverStyle = CoverStyle.OBSIDIAN,
            paperColor = PaperPresets.DEFAULT_BLACK_PAPER,
            template = PaperTemplate.DOTS
        )

        val pagesAfterCreate = repo.getPages(notebookId)
        assertEquals(1, pagesAfterCreate.size)
        assertEquals(PaperPresets.DEFAULT_BLACK_PAPER, pagesAfterCreate.first().paperColor)

        val secondPageIdx = repo.insertPageAfter(
            notebookId = notebookId,
            afterIndex = 0,
            paperColor = PaperPresets.DEFAULT_BLACK_PAPER,
            template = PaperTemplate.RULED
        )
        assertEquals(1, secondPageIdx)
        val twoPages = repo.getPages(notebookId)
        assertEquals(2, twoPages.size)

        // Save ink & text onto first page
        val updatedContent = PageContent(
            strokes = listOf(
                StrokeItem(
                    id = "stroke_1",
                    colorHex = PaperPresets.DEFAULT_WHITE_PEN,
                    points = listOf(StrokePoint(100f, 100f), StrokePoint(300f, 300f))
                )
            ),
            texts = listOf(
                TextBoxItem(id = "text_1", text = "重要メモ", x = 120f, y = 120f)
            )
        )
        repo.savePageContent(twoPages.first(), updatedContent)

        val reloadedFirst = repo.getPages(notebookId).first()
        val reloadedContent = PageContentSerializer.decodePageContent(
            reloadedFirst.strokesJson,
            reloadedFirst.shapesJson,
            reloadedFirst.textsJson,
            reloadedFirst.imagesJson
        )
        assertEquals(1, reloadedContent.strokes.size)
        assertEquals("重要メモ", reloadedContent.texts.first().text)

        // Duplicate, move, and delete page
        val dupIdx = repo.duplicatePage(notebookId, 0)
        assertEquals(1, dupIdx)
        assertEquals(3, repo.getPages(notebookId).size)

        repo.movePage(notebookId, 0, 2)
        val movedPages = repo.getPages(notebookId)
        assertEquals(reloadedFirst.id, movedPages[2].id)

        repo.deletePage(notebookId, movedPages.last().id)
        assertEquals(2, repo.getPages(notebookId).size)

        // Change paper appearance to light sheet
        repo.updatePageAppearance(
            page = repo.getPages(notebookId).first(),
            paperColor = 0xFFFFFFFFL,
            template = PaperTemplate.GRID,
            applyToAllPages = true
        )
        assertEquals(0xFFFFFFFFL, repo.getPages(notebookId).last().paperColor)

        db.close()
    }

    @Test
    fun `preferences repository updates theme paper and pen settings`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = PreferencesRepository(context)

        val initial = prefsRepo.preferences.first()
        assertEquals(AppThemeMode.DARK, initial.themeMode)
        assertEquals(PaperPresets.DEFAULT_BLACK_PAPER, initial.defaultPaperColor)
        assertEquals(PaperPresets.DEFAULT_WHITE_PEN, initial.defaultPenColor)

        prefsRepo.setThemeMode(AppThemeMode.LIGHT)
        prefsRepo.setDefaultPaperColor(0xFFFFFFFFL)
        prefsRepo.setDefaultPenColor(0xFF111827L)

        val updated = prefsRepo.preferences.first()
        assertEquals(AppThemeMode.LIGHT, updated.themeMode)
        assertEquals(0xFFFFFFFFL, updated.defaultPaperColor)
        assertEquals(0xFF111827L, updated.defaultPenColor)
    }
}
