package com.example.model

import androidx.compose.ui.graphics.Color
import java.util.UUID

enum class AppThemeMode(val label: String) {
    DARK("ダーク"),
    LIGHT("ライト"),
    SYSTEM("システム")
}

enum class PaperTemplate(val label: String) {
    BLANK("無地"),
    DOTS("ドット"),
    RULED("横罫線"),
    GRID("方眼"),
    CORNELL("コーネル")
}

enum class CoverStyle(val label: String, val primaryHex: Long, val accentHex: Long) {
    OBSIDIAN("オブシディアン", 0xFF141821L, 0xFFFBBF24L),
    AURORA("オーロラ", 0xFF0F172AL, 0xFF38BDF8L),
    SLATE("スレートグレー", 0xFF1E293BL, 0xFF94A3B8L),
    EMERALD("フォレスト", 0xFF0D211CL, 0xFF34D399L),
    CRIMSON("バーガンディ", 0xFF28121BL, 0xFFFB7185L),
    IVORY("アイボリー", 0xFFF5EFE6L, 0xFF475569L),
    PDF_COVER("PDF書類", 0xFF1B2436L, 0xFF60A5FAL)
}

data class PaperColorPreset(
    val name: String,
    val colorHex: Long,
    val isDark: Boolean
)

object PaperPresets {
    const val DEFAULT_BLACK_PAPER = 0xFF0F1115L
    const val DEFAULT_WHITE_PEN = 0xFFFFFFFFL

    val colors = listOf(
        PaperColorPreset("ブラック（標準）", 0xFF0F1115L, true),
        PaperColorPreset("漆黒 (AMOLED)", 0xFF000000L, true),
        PaperColorPreset("スレート", 0xFF1C2029L, true),
        PaperColorPreset("ネイビー", 0xFF0F172AL, true),
        PaperColorPreset("ダークグリーン", 0xFF0D1D18L, true),
        PaperColorPreset("アイボリー", 0xFFFAF6EEL, false),
        PaperColorPreset("ホワイト", 0xFFFFFFFFL, false)
    )

    val penColors = listOf(
        0xFFFFFFFFL, // White (Default)
        0xFF38BDF8L, // Cyan
        0xFF34D399L, // Mint
        0xFFFBBF24L, // Amber
        0xFFFB7185L, // Rose
        0xFFA78BFAL, // Lavender
        0xFF111827L  // Black (for light sheets)
    )

    val highlighterColors = listOf(
        0xFFFDE047L, // Yellow
        0xFF38BDF8L, // Sky Blue
        0xFF4ADE80L, // Lime
        0xFFF472B6L, // Pink
        0xFFFB923CL  // Orange
    )

    fun isDarkPaper(colorHex: Long): Boolean {
        val color = Color(colorHex)
        val luminance = 0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
        return luminance < 0.5f
    }

    fun patternLineColor(paperColorHex: Long): Long {
        return if (isDarkPaper(paperColorHex)) 0xFF283040L else 0xFFD4DCE8L
    }
}

enum class ToolMode(val label: String) {
    PEN("ペン"),
    HIGHLIGHTER("蛍光ペン"),
    ERASER("消しゴム"),
    SHAPE("図形"),
    LASSO("投げ縄"),
    TEXT("テキスト"),
    LASER("レーザー"),
    PAN("移動・閲覧")
}

enum class PenStyle(val label: String) {
    FOUNTAIN("万年筆"),
    BALLPOINT("ボールペン"),
    BRUSH("ブラシ")
}

enum class ShapeKind(val label: String) {
    LINE("直線"),
    ARROW("矢印"),
    RECTANGLE("四角形"),
    OVAL("円・楕円"),
    TRIANGLE("三角形")
}

data class StrokePoint(
    val x: Float,
    val y: Float,
    val pressure: Float = 1f
)

data class StrokeItem(
    val id: String = UUID.randomUUID().toString(),
    val isHighlighter: Boolean = false,
    val penStyle: PenStyle = PenStyle.FOUNTAIN,
    val colorHex: Long = PaperPresets.DEFAULT_WHITE_PEN,
    val strokeWidth: Float = 5f,
    val alpha: Float = 1f,
    val points: List<StrokePoint> = emptyList()
)

data class ShapeItem(
    val id: String = UUID.randomUUID().toString(),
    val kind: ShapeKind = ShapeKind.RECTANGLE,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val colorHex: Long = PaperPresets.DEFAULT_WHITE_PEN,
    val strokeWidth: Float = 5f
)

data class TextBoxItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val x: Float,
    val y: Float,
    val width: Float = 360f,
    val fontSize: Float = 28f,
    val colorHex: Long = PaperPresets.DEFAULT_WHITE_PEN
)

data class ImageItem(
    val id: String = UUID.randomUUID().toString(),
    val filePath: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

data class PageContent(
    val strokes: List<StrokeItem> = emptyList(),
    val shapes: List<ShapeItem> = emptyList(),
    val texts: List<TextBoxItem> = emptyList(),
    val images: List<ImageItem> = emptyList()
)

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val defaultPaperColor: Long = PaperPresets.DEFAULT_BLACK_PAPER,
    val defaultTemplate: PaperTemplate = PaperTemplate.DOTS,
    val defaultPenColor: Long = PaperPresets.DEFAULT_WHITE_PEN,
    val defaultPenWidth: Float = 5f,
    val defaultPenStyle: PenStyle = PenStyle.FOUNTAIN,
    val invertPdfInDarkSheet: Boolean = false
)

enum class LibraryFilter {
    ALL,
    FAVORITES
}

enum class LibrarySort {
    RECENT,
    TITLE
}
