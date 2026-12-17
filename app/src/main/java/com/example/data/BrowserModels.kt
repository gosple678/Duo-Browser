package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.ui.theme.ProfileGradient
import com.example.ui.theme.ProfileGradients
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

enum class ToolbarStyle(val label: String) {
    FLOAT_DOWN("Float Down"),
    FLOAT_TOP("Float Top"),
    BOTTOM_BAR("Bottom"),
    TOP_BAR("Top"),
}

enum class RefreshMode(val label: String) {
    BUTTON_ONLY("Button"),
    PULL_AT_TOP("Pull Top"),
}

enum class ReaderPaperMode(val label: String) {
    LIGHT("Light"),
    SEPIA("Sepia"),
    DARK("Dark"),
}

data class BrowserSettings(
    val activeTabId: Long = -1L,
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val clearTabsOnExit: Boolean = false,
    val compactOmnibox: Boolean = false,
    val toolbarStyle: ToolbarStyle = ToolbarStyle.FLOAT_DOWN,
    val autoHideToolbar: Boolean = true,
    val toolbarGesturesEnabled: Boolean = true,
    val refreshMode: RefreshMode = RefreshMode.BUTTON_ONLY,
    val quickDialsEnabled: Boolean = true,
    val readerPaperMode: ReaderPaperMode = ReaderPaperMode.LIGHT,
    val readerFontSizeSp: Int = 18,
    val profilePinHash: String = "",
)

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val webkitProfileKey: String,
    val iconKey: String = "person",
    val gradientIndex: Int = 0,
    val startColorArgb: Int = ProfileGradients.DEFAULT_START_ARGB,
    val endColorArgb: Int = ProfileGradients.DEFAULT_END_ARGB,
    val javaScriptEnabled: Boolean = true,
    val cookiesEnabled: Boolean = true,
    val thirdPartyCookiesEnabled: Boolean = false,
    val blockPopups: Boolean = true,
    val trackerBlockEnabled: Boolean = true,
    val desktopMode: Boolean = false,
    val forceDarkWeb: Boolean = false,
    val textZoom: Int = 100,
    val isLocked: Boolean = false,
    val isEphemeral: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun resolveGradient(): ProfileGradient {
        val start = if (startColorArgb != 0) startColorArgb else ProfileGradients.legacyPair(gradientIndex).first
        val end = if (endColorArgb != 0) endColorArgb else ProfileGradients.legacyPair(gradientIndex).second
        return ProfileGradients.fromArgb(start, end)
    }
}

@Entity(tableName = "tabs")
data class TabEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    val url: String = "",
    val title: String = "New Tab",
    val position: Int = 0,
    val isPinned: Boolean = false,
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

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    val fileName: String,
    val url: String,
    val mimeType: String,
    val downloadManagerId: Long,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "quick_dials")
data class QuickDialEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    val title: String,
    val url: String,
    val createdAt: Long = System.currentTimeMillis(),
)
