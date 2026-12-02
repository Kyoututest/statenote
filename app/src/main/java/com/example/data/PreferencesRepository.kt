package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppThemeMode
import com.example.model.PaperPresets
import com.example.model.PaperTemplate
import com.example.model.PenStyle
import com.example.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "slatenote_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_PAPER_COLOR = longPreferencesKey("default_paper_color")
        val DEFAULT_TEMPLATE = stringPreferencesKey("default_template")
        val DEFAULT_PEN_COLOR = longPreferencesKey("default_pen_color")
        val DEFAULT_PEN_WIDTH = floatPreferencesKey("default_pen_width")
        val DEFAULT_PEN_STYLE = stringPreferencesKey("default_pen_style")
        val INVERT_PDF_DARK = booleanPreferencesKey("invert_pdf_dark")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val themeMode = prefs[Keys.THEME_MODE]
            ?.let { raw -> AppThemeMode.entries.firstOrNull { it.name == raw } }
            ?: AppThemeMode.DARK

        val template = prefs[Keys.DEFAULT_TEMPLATE]
            ?.let { raw -> PaperTemplate.entries.firstOrNull { it.name == raw } }
            ?: PaperTemplate.DOTS

        val penStyle = prefs[Keys.DEFAULT_PEN_STYLE]
            ?.let { raw -> PenStyle.entries.firstOrNull { it.name == raw } }
            ?: PenStyle.FOUNTAIN

        UserPreferences(
            themeMode = themeMode,
            defaultPaperColor = prefs[Keys.DEFAULT_PAPER_COLOR] ?: PaperPresets.DEFAULT_BLACK_PAPER,
            defaultTemplate = template,
            defaultPenColor = prefs[Keys.DEFAULT_PEN_COLOR] ?: PaperPresets.DEFAULT_WHITE_PEN,
            defaultPenWidth = prefs[Keys.DEFAULT_PEN_WIDTH] ?: 5f,
            defaultPenStyle = penStyle,
            invertPdfInDarkSheet = prefs[Keys.INVERT_PDF_DARK] ?: false
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultPaperColor(colorHex: Long) {
        context.dataStore.edit { it[Keys.DEFAULT_PAPER_COLOR] = colorHex }
    }

    suspend fun setDefaultTemplate(template: PaperTemplate) {
        context.dataStore.edit { it[Keys.DEFAULT_TEMPLATE] = template.name }
    }

    suspend fun setDefaultPenColor(colorHex: Long) {
        context.dataStore.edit { it[Keys.DEFAULT_PEN_COLOR] = colorHex }
    }

    suspend fun setDefaultPenWidth(width: Float) {
        context.dataStore.edit { it[Keys.DEFAULT_PEN_WIDTH] = width }
    }

    suspend fun setDefaultPenStyle(style: PenStyle) {
        context.dataStore.edit { it[Keys.DEFAULT_PEN_STYLE] = style.name }
    }

    suspend fun setInvertPdfInDarkSheet(invert: Boolean) {
        context.dataStore.edit { it[Keys.INVERT_PDF_DARK] = invert }
    }
}
