package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppThemeMode
import com.example.model.PaperPresets
import com.example.model.PaperTemplate
import com.example.model.PenStyle
import com.example.model.UserPreferences
import com.example.ui.components.CustomColorPickerDialog
import com.example.ui.viewmodel.LibraryViewModel

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    viewModel: LibraryViewModel
) {
    var showCustomPaperColor by remember { mutableStateOf(false) }
    var showCustomPenColor by remember { mutableStateOf(false) }

    if (showCustomPaperColor) {
        CustomColorPickerDialog(
            initialColorHex = preferences.defaultPaperColor,
            presets = PaperPresets.colors.map { it.colorHex },
            title = "標準シートのカスタムカラー",
            onDismiss = { showCustomPaperColor = false },
            onSelectColor = {
                viewModel.setDefaultPaperColor(it)
                showCustomPaperColor = false
            }
        )
    }

    if (showCustomPenColor) {
        CustomColorPickerDialog(
            initialColorHex = preferences.defaultPenColor,
            presets = PaperPresets.penColors,
            title = "標準ペンのカスタムカラー",
            onDismiss = { showCustomPenColor = false },
            onSelectColor = {
                viewModel.setDefaultPenColor(it)
                showCustomPenColor = false
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. App Theme
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.settings_theme_section), style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // 2. Default Paper Sheet
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.settings_default_paper_section), style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PaperPresets.colors.forEach { preset ->
                            val isSelected = preferences.defaultPaperColor == preset.colorHex
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewModel.setDefaultPaperColor(preset.colorHex) }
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
                        OutlinedButton(
                            onClick = { showCustomPaperColor = true },
                            modifier = Modifier.align(Alignment.CenterVertically)
                        ) { Text("カスタム色") }
                    }

                    Text("標準テンプレート", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaperTemplate.entries.forEach { template ->
                            FilterChip(
                                selected = preferences.defaultTemplate == template,
                                onClick = { viewModel.setDefaultTemplate(template) },
                                label = { Text(template.label) }
                            )
                        }
                    }
                }
            }

            // 3. Default Pen
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.settings_default_pen_section), style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PaperPresets.penColors.forEach { hex ->
                            val isSelected = preferences.defaultPenColor == hex
                            val isDarkColor = PaperPresets.isDarkPaper(hex)
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                                    .clickable { viewModel.setDefaultPenColor(hex) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = if (isDarkColor) Color.White else Color.Black,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        OutlinedButton(onClick = { showCustomPenColor = true }) {
                            Text("カスタム色")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PenStyle.entries.forEach { style ->
                            FilterChip(
                                selected = preferences.defaultPenStyle == style,
                                onClick = { viewModel.setDefaultPenStyle(style) },
                                label = { Text(style.label) }
                            )
                        }
                    }

                    Text("標準ペンの太さ: ${preferences.defaultPenWidth.toInt()} px", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = preferences.defaultPenWidth,
                        onValueChange = { viewModel.setDefaultPenWidth(it) },
                        valueRange = 2f..20f
                    )
                }
            }

            // 4. PDF Reading
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("インポートPDFのダーク反転を標準にする", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "白背景のPDFを自動で黒背景・白文字として表示します",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.invertPdfInDarkSheet,
                        onCheckedChange = { viewModel.setInvertPdfInDarkSheet(it) },
                        modifier = Modifier.testTag("settings_pdf_invert_switch")
                    )
                }
            }
        }
    }
}
