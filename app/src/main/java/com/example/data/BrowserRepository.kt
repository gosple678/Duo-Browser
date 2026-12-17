package com.example.data

import com.example.ui.theme.ProfileGradients
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID

class BrowserRepository(
    private val database: BrowserDatabase,
    private val settingsStore: SettingsDataStore,
) {
    private val profileDao = database.profileDao()
    private val tabDao = database.tabDao()
    private val bookmarkDao = database.bookmarkDao()
    private val historyDao = database.historyDao()
    private val downloadDao = database.downloadDao()
    private val quickDialDao = database.quickDialDao()

    val profiles: Flow<List<ProfileEntity>> = profileDao.observeAll()
    val tabs: Flow<List<TabEntity>> = tabDao.observeAll()
    val bookmarks: Flow<List<BookmarkEntity>> = bookmarkDao.observeAll()
    val history: Flow<List<HistoryEntity>> = historyDao.observeRecent()
    val downloads: Flow<List<DownloadEntity>> = downloadDao.observeAll()
    val quickDials: Flow<List<QuickDialEntity>> = quickDialDao.observeAll()
    val settings: Flow<BrowserSettings> = settingsStore.settings

    suspend fun ensureInitialized(): Long {
        var existingProfiles = profileDao.getAllOnce()
        if (existingProfiles.isEmpty()) {
            val mainId = profileDao.insert(
                ProfileEntity(
                    name = "Main",
                    webkitProfileKey = "duo_main",
                    iconKey = "person",
                    startColorArgb = ProfileGradients.DEFAULT_START_ARGB,
                    endColorArgb = ProfileGradients.DEFAULT_END_ARGB,
                ),
            )
            profileDao.insert(
                ProfileEntity(
                    name = "Duo",
                    webkitProfileKey = "duo_alt",
                    iconKey = "work",
                    startColorArgb = ProfileGradients.ALT_START_ARGB,
                    endColorArgb = ProfileGradients.ALT_END_ARGB,
                ),
            )
            seedDefaultQuickDials(mainId)
            existingProfiles = profileDao.getAllOnce()
            if (existingProfiles.isEmpty()) return -1L
            val initialTabId = tabDao.insert(
                TabEntity(
                    profileId = mainId,
                    url = "",
                    title = "New Tab",
                    position = 0,
                ),
            )
            settingsStore.setActiveTabId(initialTabId)
            return initialTabId
        }

        val firstProfile = existingProfiles.first()
        if (quickDialDao.getByProfileOnce(firstProfile.id).isEmpty()) {
            // Seed starter shortcuts once if none exist yet
            seedDefaultQuickDials(firstProfile.id)
        }

        val currentSettings = settingsStore.settings.first()
        if (currentSettings.clearTabsOnExit) {
            tabDao.deleteUnpinned()
        }
        val existingTabs = tabDao.getAllOnce()
        if (existingTabs.isEmpty()) {
            val tabId = tabDao.insert(
                TabEntity(
                    profileId = firstProfile.id,
                    url = "",
                    title = "New Tab",
                    position = 0,
                ),
            )
            settingsStore.setActiveTabId(tabId)
            return tabId
        }

        val validActive = existingTabs.any { it.id == currentSettings.activeTabId }
        val activeId = if (validActive) currentSettings.activeTabId else existingTabs.first().id
        if (!validActive) {
            settingsStore.setActiveTabId(activeId)
        }
        return activeId
    }

    private suspend fun seedDefaultQuickDials(profileId: Long) {
        quickDialDao.insert(QuickDialEntity(profileId = profileId, title = "Wikipedia", url = "https://www.wikipedia.org"))
        quickDialDao.insert(QuickDialEntity(profileId = profileId, title = "GitHub", url = "https://github.com"))
        quickDialDao.insert(QuickDialEntity(profileId = profileId, title = "News", url = "https://news.ycombinator.com"))
        quickDialDao.insert(QuickDialEntity(profileId = profileId, title = "DuckDuckGo", url = "https://duckduckgo.com"))
    }

    suspend fun createProfile(
        name: String,
        iconKey: String = "person",
        startColorArgb: Int,
        endColorArgb: Int,
        javaScriptEnabled: Boolean = true,
        cookiesEnabled: Boolean = true,
        thirdPartyCookiesEnabled: Boolean = false,
        blockPopups: Boolean = true,
        trackerBlockEnabled: Boolean = true,
        desktopMode: Boolean = false,
        forceDarkWeb: Boolean = false,
        textZoom: Int = 100,
        isLocked: Boolean = false,
        isEphemeral: Boolean = false,
    ): ProfileEntity {
        val cleanName = name.trim().ifEmpty { "Profile" }.take(20)
        val key = "duo_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val entity = ProfileEntity(
            name = cleanName,
            webkitProfileKey = key,
            iconKey = iconKey.ifBlank { "person" },
            startColorArgb = startColorArgb,
            endColorArgb = endColorArgb,
            javaScriptEnabled = javaScriptEnabled,
            cookiesEnabled = cookiesEnabled,
            thirdPartyCookiesEnabled = thirdPartyCookiesEnabled,
            blockPopups = blockPopups,
            trackerBlockEnabled = trackerBlockEnabled,
            desktopMode = desktopMode,
            forceDarkWeb = forceDarkWeb,
            textZoom = textZoom,
            isLocked = isLocked,
            isEphemeral = isEphemeral,
        )
        val id = profileDao.insert(entity)
        return entity.copy(id = id)
    }

    suspend fun updateProfile(profile: ProfileEntity) {
        profileDao.update(profile.copy(name = profile.name.trim().ifEmpty { "Profile" }.take(20)))
    }

    suspend fun deleteProfile(profileId: Long): ProfileEntity? {
        val all = profileDao.getAllOnce()
        if (all.size <= 1) return null
        val target = all.firstOrNull { it.id == profileId } ?: return null
        val fallback = all.first { it.id != profileId }
        tabDao.reassignAllFromProfile(deletedProfileId = profileId, fallbackProfileId = fallback.id)
        historyDao.deleteByProfile(profileId)
        profileDao.deleteById(profileId)
        return target
    }

    suspend fun createTab(profileId: Long, url: String = "", title: String = "New Tab"): Long {
        val maxPos = tabDao.getAllOnce().maxOfOrNull { it.position } ?: -1
        val newId = tabDao.insert(
            TabEntity(
                profileId = profileId,
                url = url,
                title = title,
                position = maxPos + 1,
            ),
        )
        settingsStore.setActiveTabId(newId)
        return newId
    }

    suspend fun setActiveTab(tabId: Long) = settingsStore.setActiveTabId(tabId)
    suspend fun assignProfileToTab(tabId: Long, profileId: Long) = tabDao.assignProfile(tabId, profileId)
    suspend fun setTabPinned(tabId: Long, pinned: Boolean) = tabDao.setPinned(tabId, pinned)

    suspend fun updateTabNavigation(tabId: Long, url: String, title: String) {
        val cleanTitle = title.ifBlank { url.ifBlank { "New Tab" } }
        tabDao.updateNavigation(tabId, url, cleanTitle)
    }

    suspend fun closeTab(tabId: Long, fallbackProfileId: Long): Long {
        val currentTabs = tabDao.getAllOnce()
        val remaining = currentTabs.filter { it.id != tabId }
        tabDao.deleteById(tabId)
        return if (remaining.isEmpty()) {
            createTab(fallbackProfileId)
        } else {
            val nextId = remaining.maxByOrNull { it.lastAccessedAt }?.id ?: remaining.first().id
            val activeId = settingsStore.settings.first().activeTabId
            if (activeId == tabId) {
                settingsStore.setActiveTabId(nextId)
                nextId
            } else {
                activeId
            }
        }
    }

    suspend fun closeUnpinnedTabs(defaultProfileId: Long): Long {
        tabDao.deleteUnpinned()
        val remaining = tabDao.getAllOnce()
        return if (remaining.isEmpty()) {
            createTab(defaultProfileId)
        } else {
            val nextId = remaining.first().id
            settingsStore.setActiveTabId(nextId)
            nextId
        }
    }

    suspend fun toggleBookmark(profileId: Long, title: String, url: String): Boolean {
        if (url.isBlank()) return false
        val existing = bookmarkDao.findByUrlAndProfile(url, profileId)
        return if (existing != null) {
            bookmarkDao.deleteById(existing.id)
            false
        } else {
            bookmarkDao.insert(
                BookmarkEntity(
                    profileId = profileId,
                    title = title.ifBlank { url },
                    url = url,
                ),
            )
            true
        }
    }

    suspend fun deleteBookmark(id: Long) = bookmarkDao.deleteById(id)

    suspend fun addHistory(profileId: Long, title: String, url: String) {
        if (url.isBlank() || url == "about:blank") return
        val profile = profileDao.getById(profileId)
        if (profile?.isEphemeral == true) return
        historyDao.insert(
            HistoryEntity(
                profileId = profileId,
                title = title.ifBlank { url },
                url = url,
            ),
        )
    }

    suspend fun deleteHistoryItem(id: Long) = historyDao.deleteById(id)

    suspend fun clearHistory(profileId: Long? = null) {
        if (profileId == null) historyDao.deleteAll() else historyDao.deleteByProfile(profileId)
    }

    suspend fun recordDownload(
        profileId: Long,
        fileName: String,
        url: String,
        mimeType: String,
        downloadManagerId: Long,
    ) {
        downloadDao.insert(
            DownloadEntity(
                profileId = profileId,
                fileName = fileName,
                url = url,
                mimeType = mimeType,
                downloadManagerId = downloadManagerId,
            ),
        )
    }

    suspend fun deleteDownload(id: Long) = downloadDao.deleteById(id)
    suspend fun clearDownloads() = downloadDao.deleteAll()

    suspend fun addQuickDial(profileId: Long, title: String, url: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) return
        val cleanTitle = title.trim().ifBlank { cleanUrl }.take(24)
        quickDialDao.insert(
            QuickDialEntity(
                profileId = profileId,
                title = cleanTitle,
                url = cleanUrl,
            ),
        )
    }

    suspend fun deleteQuickDial(id: Long) = quickDialDao.deleteById(id)

    suspend fun exportBackupJson(): String {
        return BackupJsonSerializer.exportToJson(
            profiles = profileDao.getAllOnce(),
            bookmarks = bookmarkDao.getAllOnce(),
        )
    }

    suspend fun importBackupJson(rawJson: String): Int {
        val payload = BackupJsonSerializer.importFromJson(rawJson)
        val idMapping = mutableMapOf<Long, Long>()
        val existingProfiles = profileDao.getAllOnce()
        val fallbackProfileId = existingProfiles.firstOrNull()?.id ?: 0L

        payload.profiles.forEach { imported ->
            val match = existingProfiles.firstOrNull { it.name.equals(imported.name, ignoreCase = true) }
            val newId = if (match != null) {
                match.id
            } else {
                profileDao.insert(imported.copy(id = 0L))
            }
            if (imported.id > 0L) {
                idMapping[imported.id] = newId
            }
        }

        val currentProfiles = profileDao.getAllOnce()
        val defaultId = currentProfiles.firstOrNull()?.id ?: fallbackProfileId
        var importedCount = payload.profiles.size
        payload.bookmarks.forEach { bm ->
            val mappedProfileId = idMapping[bm.profileId] ?: defaultId
            if (mappedProfileId > 0L && bookmarkDao.findByUrlAndProfile(bm.url, mappedProfileId) == null) {
                bookmarkDao.insert(bm.copy(id = 0L, profileId = mappedProfileId))
                importedCount++
            }
        }
        return importedCount
    }

    suspend fun setSearchEngine(engine: SearchEngine) = settingsStore.setSearchEngine(engine)
    suspend fun setThemeMode(mode: ThemeMode) = settingsStore.setThemeMode(mode)
    suspend fun setDynamicColor(enabled: Boolean) = settingsStore.setDynamicColor(enabled)
    suspend fun setClearTabsOnExit(enabled: Boolean) = settingsStore.setClearTabsOnExit(enabled)
    suspend fun setCompactOmnibox(enabled: Boolean) = settingsStore.setCompactOmnibox(enabled)
    suspend fun setToolbarStyle(style: ToolbarStyle) = settingsStore.setToolbarStyle(style)
    suspend fun setAutoHideToolbar(enabled: Boolean) = settingsStore.setAutoHideToolbar(enabled)
    suspend fun setToolbarGesturesEnabled(enabled: Boolean) = settingsStore.setToolbarGesturesEnabled(enabled)
    suspend fun setRefreshMode(mode: RefreshMode) = settingsStore.setRefreshMode(mode)
    suspend fun setQuickDialsEnabled(enabled: Boolean) = settingsStore.setQuickDialsEnabled(enabled)
    suspend fun setReaderPaperMode(mode: ReaderPaperMode) = settingsStore.setReaderPaperMode(mode)
    suspend fun setReaderFontSizeSp(size: Int) = settingsStore.setReaderFontSizeSp(size)
    suspend fun setProfilePinHash(hash: String) = settingsStore.setProfilePinHash(hash)
}
