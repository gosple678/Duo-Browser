package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.browserDataStore: DataStore<Preferences> by preferencesDataStore(name = "duo_browser_settings")

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val ACTIVE_TAB_ID = longPreferencesKey("active_tab_id")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val CLEAR_TABS_ON_EXIT = booleanPreferencesKey("clear_tabs_on_exit")
        val COMPACT_OMNIBOX = booleanPreferencesKey("compact_omnibox")
        val TOOLBAR_STYLE = stringPreferencesKey("toolbar_style")
        val AUTO_HIDE_TOOLBAR = booleanPreferencesKey("auto_hide_toolbar")
        val TOOLBAR_GESTURES = booleanPreferencesKey("toolbar_gestures")
        val REFRESH_MODE = stringPreferencesKey("refresh_mode")
        val QUICK_DIALS_ENABLED = booleanPreferencesKey("quick_dials_enabled")
        val READER_PAPER_MODE = stringPreferencesKey("reader_paper_mode")
        val READER_FONT_SIZE = intPreferencesKey("reader_font_size")
        val PROFILE_PIN_HASH = stringPreferencesKey("profile_pin_hash")
    }

    val settings: Flow<BrowserSettings> = context.browserDataStore.data.map { prefs ->
        BrowserSettings(
            activeTabId = prefs[Keys.ACTIVE_TAB_ID] ?: -1L,
            searchEngine = prefs[Keys.SEARCH_ENGINE]
                ?.let { runCatching { SearchEngine.valueOf(it) }.getOrNull() }
                ?: SearchEngine.GOOGLE,
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            clearTabsOnExit = prefs[Keys.CLEAR_TABS_ON_EXIT] ?: false,
            compactOmnibox = prefs[Keys.COMPACT_OMNIBOX] ?: false,
            toolbarStyle = prefs[Keys.TOOLBAR_STYLE]
                ?.let { saved ->
                    when (saved) {
                        "QUETTA_BOTTOM" -> ToolbarStyle.BOTTOM_BAR
                        "FLOATING_PILL" -> ToolbarStyle.FLOAT_DOWN
                        else -> runCatching { ToolbarStyle.valueOf(saved) }.getOrNull()
                    }
                }
                ?: ToolbarStyle.FLOAT_DOWN,
            autoHideToolbar = prefs[Keys.AUTO_HIDE_TOOLBAR] ?: true,
            toolbarGesturesEnabled = prefs[Keys.TOOLBAR_GESTURES] ?: true,
            refreshMode = prefs[Keys.REFRESH_MODE]
                ?.let { runCatching { RefreshMode.valueOf(it) }.getOrNull() }
                ?: RefreshMode.BUTTON_ONLY,
            quickDialsEnabled = prefs[Keys.QUICK_DIALS_ENABLED] ?: true,
            readerPaperMode = prefs[Keys.READER_PAPER_MODE]
                ?.let { runCatching { ReaderPaperMode.valueOf(it) }.getOrNull() }
                ?: ReaderPaperMode.LIGHT,
            readerFontSizeSp = prefs[Keys.READER_FONT_SIZE] ?: 18,
            profilePinHash = prefs[Keys.PROFILE_PIN_HASH] ?: "",
        )
    }

    suspend fun setActiveTabId(tabId: Long) = context.browserDataStore.edit { it[Keys.ACTIVE_TAB_ID] = tabId }
    suspend fun setSearchEngine(engine: SearchEngine) = context.browserDataStore.edit { it[Keys.SEARCH_ENGINE] = engine.name }
    suspend fun setThemeMode(mode: ThemeMode) = context.browserDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun setDynamicColor(enabled: Boolean) = context.browserDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    suspend fun setClearTabsOnExit(enabled: Boolean) = context.browserDataStore.edit { it[Keys.CLEAR_TABS_ON_EXIT] = enabled }
    suspend fun setCompactOmnibox(enabled: Boolean) = context.browserDataStore.edit { it[Keys.COMPACT_OMNIBOX] = enabled }
    suspend fun setToolbarStyle(style: ToolbarStyle) = context.browserDataStore.edit { it[Keys.TOOLBAR_STYLE] = style.name }
    suspend fun setAutoHideToolbar(enabled: Boolean) = context.browserDataStore.edit { it[Keys.AUTO_HIDE_TOOLBAR] = enabled }
    suspend fun setToolbarGesturesEnabled(enabled: Boolean) = context.browserDataStore.edit { it[Keys.TOOLBAR_GESTURES] = enabled }
    suspend fun setRefreshMode(mode: RefreshMode) = context.browserDataStore.edit { it[Keys.REFRESH_MODE] = mode.name }
    suspend fun setQuickDialsEnabled(enabled: Boolean) = context.browserDataStore.edit { it[Keys.QUICK_DIALS_ENABLED] = enabled }
    suspend fun setReaderPaperMode(mode: ReaderPaperMode) = context.browserDataStore.edit { it[Keys.READER_PAPER_MODE] = mode.name }
    suspend fun setReaderFontSizeSp(size: Int) = context.browserDataStore.edit { it[Keys.READER_FONT_SIZE] = size.coerceIn(14, 28) }
    suspend fun setProfilePinHash(hash: String) = context.browserDataStore.edit { it[Keys.PROFILE_PIN_HASH] = hash }
}
