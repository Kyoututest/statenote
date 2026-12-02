package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CoverStyle
import com.example.model.PaperPresets
import com.example.model.PaperTemplate
import kotlin.math.roundToInt

@Composable
fun NewNotebookDialog(
    defaultPaperColor: Long,
    defaultTemplate: PaperTemplate,
    onDismiss: () -> Unit,
    onCreate: (title: String, coverStyle: CoverStyle, paperColor: Long, template: PaperTemplate) -> Unit
) {
    var title by remember { mutableStateOf("新しいノート") }
    var selectedCover by remember { mutableStateOf(CoverStyle.OBSIDIAN) }
    var selectedPaperColor by remember { mutableLongStateOf(defaultPaperColor) }
    var selectedTemplate by remember { mutableStateOf(defaultTemplate) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新規ノート作成", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("ノートタイトル") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_notebook_title_input")
                )

                Text("表紙デザイン", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CoverStyle.entries.filter { it != CoverStyle.PDF_COVER }.forEach { style ->
                        val isSelected = selectedCover == style
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedCover = style }
                                .padding(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 44.dp, height = 58.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(style.primaryHex))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color(style.accentHex),
                                        shape = RoundedCornerShape(8.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = style.label,
                                        tint = Color(style.accentHex),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(style.label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                Text("シート（ペーパー）の色", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PaperPresets.colors.forEach { preset ->
                        val isSelected = selectedPaperColor == preset.colorHex
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedPaperColor = preset.colorHex }
                                .padding(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.colorHex))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = preset.name,
                                        tint = if (preset.isDark) Color.White else Color.Black,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(preset.name, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                Text("用紙テンプレート", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaperTemplate.entries.forEach { template ->
                        FilterChip(
                            selected = selectedTemplate == template,
                            onClick = { selectedTemplate = template },
                            label = { Text(template.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, selectedCover, selectedPaperColor, selectedTemplate) },
                modifier = Modifier.testTag("confirm_create_notebook_button")
            ) {
                Text("作成")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("キャンセル") }
        }
    )
}

@Composable
fun NewFolderDialog(
    initialName: String = "",
    titleText: String = "新規フォルダ作成",
    onDismiss: () -> Unit,
    onConfirm: (name: String, colorHex: Long) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    val folderColors = listOf(0xFF60A5FAL, 0xFF34D399L, 0xFFFBBF24L, 0xFFFB7185L, 0xFFA78BFAL)
    var selectedColor by remember { mutableLongStateOf(folderColors.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titleText) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("フォルダ名") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("folder_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    folderColors.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selectedColor == hex) 2.5.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, selectedColor) },
                modifier = Modifier.testTag("confirm_folder_button")
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("キャンセル") }
        }
    )
}

@Composable
fun CustomColorPickerDialog(
    initialColorHex: Long,
    presets: List<Long>,
    title: String = "カラー選択",
    onDismiss: () -> Unit,
    onSelectColor: (Long) -> Unit
) {
    val initColor = Color(initialColorHex)
    var r by remember { mutableFloatStateOf(initColor.red * 255f) }
    var g by remember { mutableFloatStateOf(initColor.green * 255f) }
    var b by remember { mutableFloatStateOf(initColor.blue * 255f) }
    val currentColor = Color(
        red = r.roundToInt().coerceIn(0, 255),
        green = g.roundToInt().coerceIn(0, 255),
        blue = b.roundToInt().coerceIn(0, 255)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(currentColor)
                            .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    )
                    Text(
                        text = "#%06X".format(0xFFFFFF and currentColor.toArgb()),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { hex ->
                        val c = Color(hex)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                .clickable {
                                    r = c.red * 255f
                                    g = c.green * 255f
                                    b = c.blue * 255f
                                }
                        )
                    }
                }

                Text("R: ${r.roundToInt()}", style = MaterialTheme.typography.labelSmall)
                Slider(value = r, onValueChange = { r = it }, valueRange = 0f..255f)
                Text("G: ${g.roundToInt()}", style = MaterialTheme.typography.labelSmall)
                Slider(value = g, onValueChange = { g = it }, valueRange = 0f..255f)
                Text("B: ${b.roundToInt()}", style = MaterialTheme.typography.labelSmall)
                Slider(value = b, onValueChange = { b = it }, valueRange = 0f..255f)
            }
        },
        confirmButton = {
            Button(onClick = {
                val argbLong = (0xFF000000L or (currentColor.toArgb().toLong() and 0xFFFFFFL))
                onSelectColor(argbLong)
            }) {
                Text("適用")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("キャンセル") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaperSettingsBottomSheet(
    currentPaperColor: Long,
    currentTemplate: PaperTemplate,
    isPdfPage: Boolean,
    invertPdfColors: Boolean,
    onToggleInvertPdf: () -> Unit,
    onDismiss: () -> Unit,
    onApply: (paperColor: Long, template: PaperTemplate, applyToAll: Boolean) -> Unit
) {
    var selectedColor by remember(currentPaperColor) { mutableLongStateOf(currentPaperColor) }
    var selectedTemplate by remember(currentTemplate) { mutableStateOf(currentTemplate) }
    var applyToAll by remember { mutableStateOf(false) }
    var showCustomColor by remember { mutableStateOf(false) }

    if (showCustomColor) {
        CustomColorPickerDialog(
            initialColorHex = selectedColor,
            presets = PaperPresets.colors.map { it.colorHex },
            title = "シートのカスタムカラー",
            onDismiss = { showCustomColor = false },
            onSelectColor = {
                selectedColor = it
                showCustomColor = false
            }
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("シート・用紙設定", style = MaterialTheme.typography.titleLarge)

            if (isPdfPage) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("PDFダークモード反転", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "白背景のPDFを黒背景・白文字に反転して表示します",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = invertPdfColors,
                        onCheckedChange = { onToggleInvertPdf() },
                        modifier = Modifier.testTag("toggle_pdf_invert_switch")
                    )
                }
            }

            Text("シート（ペーパー）の色", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PaperPresets.colors.forEach { preset ->
                    val isSelected = selectedColor == preset.colorHex
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedColor = preset.colorHex }
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color(preset.colorHex))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = preset.name,
                                    tint = if (preset.isDark) Color.White else Color.Black,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(preset.name, style = MaterialTheme.typography.labelSmall)
                    }
                }
                OutlinedButton(
                    onClick = { showCustomColor = true },
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    Text("カスタム色")
                }
            }

            if (!isPdfPage) {
                Text("用紙テンプレート", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaperTemplate.entries.forEach { template ->
                        FilterChip(
                            selected = selectedTemplate == template,
                            onClick = { selectedTemplate = template },
                            label = { Text(template.label) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("すべてのノートページに適用", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = applyToAll, onCheckedChange = { applyToAll = it })
            }

            Button(
                onClick = {
                    onApply(selectedColor, selectedTemplate, applyToAll)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().testTag("apply_paper_settings_button")
            ) {
                Text("シート設定を適用")
            }
        }
    }
}

@Composable
fun ExportPdfDialog(
    notebookTitle: String,
    currentPageNumber: Int,
    totalPages: Int,
    isExporting: Boolean,
    onDismiss: () -> Unit,
    onSaveToDevice: (onlyCurrentPage: Boolean, includePaperBackground: Boolean) -> Unit,
    onSharePdf: (onlyCurrentPage: Boolean, includePaperBackground: Boolean) -> Unit
) {
    var onlyCurrentPage by remember { mutableStateOf(false) }
    var includeBackground by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = { if (!isExporting) onDismiss() },
        icon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null) },
        title = { Text("PDFエクスポート", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "「$notebookTitle」の注釈・手書きを含めたPDFを生成します。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("出力範囲", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !onlyCurrentPage,
                        onClick = { onlyCurrentPage = false },
                        label = { Text("全ページ ($totalPages)") }
                    )
                    FilterChip(
                        selected = onlyCurrentPage,
                        onClick = { onlyCurrentPage = true },
                        label = { Text("現在のページ ($currentPageNumber)") }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("背景シート・罫線を含める", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = includeBackground, onCheckedChange = { includeBackground = it })
                }
            }
        },
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onSaveToDevice(onlyCurrentPage, includeBackground) },
                    enabled = !isExporting,
                    modifier = Modifier.fillMaxWidth().testTag("export_save_device_button")
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isExporting) "書き出し中..." else "ファイルに保存")
                }
                OutlinedButton(
                    onClick = { onSharePdf(onlyCurrentPage, includeBackground) },
                    enabled = !isExporting,
                    modifier = Modifier.fillMaxWidth().testTag("export_share_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("PDFを共有 / 別アプリで開く")
                }
                TextButton(
                    onClick = onDismiss,
                    enabled = !isExporting,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("キャンセル")
                }
            }
        }
    )
}
