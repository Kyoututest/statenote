package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PageContentSerializer
import com.example.data.PageEntity
import com.example.data.PdfManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageOverviewSheet(
    pages: List<PageEntity>,
    currentPageIndex: Int,
    pdfManager: PdfManager,
    invertPdfColors: Boolean,
    onSelectPage: (Int) -> Unit,
    onAddPageAfter: (Int) -> Unit,
    onDuplicatePage: (Int) -> Unit,
    onMovePage: (Int, Int) -> Unit,
    onDeletePage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showOnlyBookmarked by remember { mutableStateOf(false) }

    val displayedPages = remember(pages, showOnlyBookmarked) {
        if (showOnlyBookmarked) pages.filter { it.isBookmarked } else pages
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(540.dp)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("ページ一覧 (${pages.size})", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = !showOnlyBookmarked,
                        onClick = { showOnlyBookmarked = false },
                        label = { Text("すべて") }
                    )
                    FilterChip(
                        selected = showOnlyBookmarked,
                        onClick = { showOnlyBookmarked = true },
                        leadingIcon = { Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("しおり") }
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "閉じる")
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 132.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(displayedPages, key = { it.id }) { page ->
                    val isCurrent = page.pageIndex == currentPageIndex
                    var menuOpen by remember { mutableStateOf(false) }
                    var thumbBitmap by remember(page.id, invertPdfColors) { mutableStateOf<Bitmap?>(null) }

                    LaunchedEffect(page.pdfFilePath, page.pdfPageIndex, invertPdfColors) {
                        val path = page.pdfFilePath
                        if (path != null && page.pdfPageIndex >= 0) {
                            thumbBitmap = pdfManager.renderPdfPageBitmap(
                                pdfFilePath = path,
                                pdfPageIndex = page.pdfPageIndex,
                                targetWidth = 360,
                                invertColors = invertPdfColors
                            )
                        }
                    }

                    val content = remember(page.strokesJson, page.shapesJson, page.textsJson, page.imagesJson) {
                        PageContentSerializer.decodePageContent(
                            page.strokesJson,
                            page.shapesJson,
                            page.textsJson,
                            page.imagesJson
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectPage(page.pageIndex)
                                onDismiss()
                            }
                            .testTag("page_thumb_${page.pageIndex}")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio((page.pageWidth / page.pageHeight.coerceAtLeast(1f)).coerceIn(0.55f, 1.4f))
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (isCurrent) 2.5.dp else 1.dp,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(10.dp)
                                )
                        ) {
                            PageCanvasContent(
                                pageWidth = page.pageWidth,
                                pageHeight = page.pageHeight,
                                paperColorHex = page.paperColor,
                                templateName = page.template,
                                pdfBitmap = thumbBitmap,
                                content = content,
                                modifier = Modifier.fillMaxSize()
                            )

                            if (page.isBookmarked) {
                                Icon(
                                    imageVector = Icons.Default.Bookmark,
                                    contentDescription = "ブックマーク済み",
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(20.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "P.${page.pageIndex + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Box {
                                IconButton(
                                    onClick = { menuOpen = true },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.MoreVert, contentDescription = "ページ操作", modifier = Modifier.size(18.dp))
                                }
                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                                        text = { Text("後ろに新規ページを追加") },
                                        onClick = {
                                            menuOpen = false
                                            onAddPageAfter(page.pageIndex)
                                        }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                        text = { Text("ページを複製") },
                                        onClick = {
                                            menuOpen = false
                                            onDuplicatePage(page.pageIndex)
                                        }
                                    )
                                    if (page.pageIndex > 0) {
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null) },
                                            text = { Text("前に移動") },
                                            onClick = {
                                                menuOpen = false
                                                onMovePage(page.pageIndex, page.pageIndex - 1)
                                            }
                                        )
                                    }
                                    if (page.pageIndex < pages.lastIndex) {
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null) },
                                            text = { Text("後ろに移動") },
                                            onClick = {
                                                menuOpen = false
                                                onMovePage(page.pageIndex, page.pageIndex + 1)
                                            }
                                        )
                                    }
                                    if (pages.size > 1) {
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            },
                                            text = { Text("削除", color = MaterialTheme.colorScheme.error) },
                                            onClick = {
                                                menuOpen = false
                                                onDeletePage(page.id)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
