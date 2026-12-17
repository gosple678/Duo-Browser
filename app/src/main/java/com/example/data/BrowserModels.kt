package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

enum class SearchEngine(
    val label: String,
    val searchTemplate: String,
) {
    GOOGLE("Google", "https://www.google.com/search?q=%s"),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=%s"),
    BING("Bing", "https://www.bing.com/search?q=%s"),
    BRAVE("Brave", "https://search.brave.com/search?q=%s"),
    ECOSIA("Ecosia", "https://www.ecosia.org/search?q=%s"),
    STARTPAGE("Startpage", "https://www.startpage.com/sp/search?query=%s");

    fun buildSearchUrl(query: String): String {
        val encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8.toString())
        return searchTemplate.replace("%s", encoded)
    }
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

data class BrowserSettings(
    val activeTabId: Long = -1L,
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val clearTabsOnExit: Boolean = false,
    val compactOmnibox: Boolean = false,
    val pullToRefresh: Boolean = true,
)

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val webkitProfileKey: String,
    val gradientIndex: Int = 0,
    val javaScriptEnabled: Boolean = true,
    val cookiesEnabled: Boolean = true,
    val thirdPartyCookiesEnabled: Boolean = false,
    val blockPopups: Boolean = true,
    val trackerBlockEnabled: Boolean = true,
    val desktopMode: Boolean = false,
    val forceDarkWeb: Boolean = false,
    val textZoom: Int = 100,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "tabs")
data class TabEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    val url: String = "",
    val title: String = "New Tab",
    val position: Int = 0,
    val lastAccessedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    val title: String,
    val url: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis(),
)
