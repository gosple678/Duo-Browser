package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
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
        val PULL_TO_REFRESH = booleanPreferencesKey("pull_to_refresh")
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
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            clearTabsOnExit = prefs[Keys.CLEAR_TABS_ON_EXIT] ?: false,
            compactOmnibox = prefs[Keys.COMPACT_OMNIBOX] ?: false,
            pullToRefresh = prefs[Keys.PULL_TO_REFRESH] ?: true,
        )
    }

    suspend fun setActiveTabId(tabId: Long) {
        context.browserDataStore.edit { it[Keys.ACTIVE_TAB_ID] = tabId }
    }

    suspend fun setSearchEngine(engine: SearchEngine) {
        context.browserDataStore.edit { it[Keys.SEARCH_ENGINE] = engine.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.browserDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setClearTabsOnExit(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.CLEAR_TABS_ON_EXIT] = enabled }
    }

    suspend fun setCompactOmnibox(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.COMPACT_OMNIBOX] = enabled }
    }

    suspend fun setPullToRefresh(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.PULL_TO_REFRESH] = enabled }
    }
}
