package com.example.data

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

    val profiles: Flow<List<ProfileEntity>> = profileDao.observeAll()
    val tabs: Flow<List<TabEntity>> = tabDao.observeAll()
    val bookmarks: Flow<List<BookmarkEntity>> = bookmarkDao.observeAll()
    val history: Flow<List<HistoryEntity>> = historyDao.observeRecent()
    val settings: Flow<BrowserSettings> = settingsStore.settings

    suspend fun ensureInitialized(): Long {
        var existingProfiles = profileDao.getAllOnce()
        if (existingProfiles.isEmpty()) {
            val mainId = profileDao.insert(
                ProfileEntity(
                    name = "Main",
                    webkitProfileKey = "duo_main",
                    gradientIndex = 0,
                )
            )
            profileDao.insert(
                ProfileEntity(
                    name = "Duo",
                    webkitProfileKey = "duo_alt",
                    gradientIndex = 1,
                )
            )
            existingProfiles = profileDao.getAllOnce()
            if (existingProfiles.isEmpty()) return -1L
            val initialTabId = tabDao.insert(
                TabEntity(
                    profileId = mainId,
                    url = "",
                    title = "New Tab",
                    position = 0,
                )
            )
            settingsStore.setActiveTabId(initialTabId)
            return initialTabId
        }

        val currentSettings = settingsStore.settings.first()
        if (currentSettings.clearTabsOnExit) {
            tabDao.deleteAll()
        }
        val existingTabs = tabDao.getAllOnce()
        if (existingTabs.isEmpty()) {
            val tabId = tabDao.insert(
                TabEntity(
                    profileId = existingProfiles.first().id,
                    url = "",
                    title = "New Tab",
                    position = 0,
                )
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

    suspend fun createProfile(
        name: String,
        gradientIndex: Int,
        javaScriptEnabled: Boolean = true,
        cookiesEnabled: Boolean = true,
        thirdPartyCookiesEnabled: Boolean = false,
        blockPopups: Boolean = true,
        trackerBlockEnabled: Boolean = true,
        desktopMode: Boolean = false,
        forceDarkWeb: Boolean = false,
        textZoom: Int = 100,
    ): ProfileEntity {
        val cleanName = name.trim().ifEmpty { "Profile" }.take(20)
        val key = "duo_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val entity = ProfileEntity(
            name = cleanName,
            webkitProfileKey = key,
            gradientIndex = gradientIndex,
            javaScriptEnabled = javaScriptEnabled,
            cookiesEnabled = cookiesEnabled,
            thirdPartyCookiesEnabled = thirdPartyCookiesEnabled,
            blockPopups = blockPopups,
            trackerBlockEnabled = trackerBlockEnabled,
            desktopMode = desktopMode,
            forceDarkWeb = forceDarkWeb,
            textZoom = textZoom,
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
            )
        )
        settingsStore.setActiveTabId(newId)
        return newId
    }

    suspend fun setActiveTab(tabId: Long) {
        settingsStore.setActiveTabId(tabId)
    }

    suspend fun assignProfileToTab(tabId: Long, profileId: Long) {
        tabDao.assignProfile(tabId, profileId)
    }

    suspend fun updateTabNavigation(tabId: Long, url: String, title: String) {
        val cleanTitle = title.ifBlank { url.ifBlank { "New Tab" } }
        tabDao.updateNavigation(tabId, url, cleanTitle)
    }

    suspend fun updateTabTitle(tabId: Long, title: String) {
        if (title.isNotBlank()) {
            tabDao.updateTitle(tabId, title)
        }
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

    suspend fun closeAllTabs(defaultProfileId: Long): Long {
        tabDao.deleteAll()
        return createTab(defaultProfileId)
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
                )
            )
            true
        }
    }

    suspend fun deleteBookmark(id: Long) = bookmarkDao.deleteById(id)

    suspend fun addHistory(profileId: Long, title: String, url: String) {
        if (url.isBlank() || url == "about:blank") return
        historyDao.insert(
            HistoryEntity(
                profileId = profileId,
                title = title.ifBlank { url },
                url = url,
            )
        )
    }

    suspend fun deleteHistoryItem(id: Long) = historyDao.deleteById(id)

    suspend fun clearHistory(profileId: Long? = null) {
        if (profileId == null) historyDao.deleteAll() else historyDao.deleteByProfile(profileId)
    }

    suspend fun setSearchEngine(engine: SearchEngine) = settingsStore.setSearchEngine(engine)
    suspend fun setThemeMode(mode: ThemeMode) = settingsStore.setThemeMode(mode)
    suspend fun setDynamicColor(enabled: Boolean) = settingsStore.setDynamicColor(enabled)
    suspend fun setClearTabsOnExit(enabled: Boolean) = settingsStore.setClearTabsOnExit(enabled)
    suspend fun setCompactOmnibox(enabled: Boolean) = settingsStore.setCompactOmnibox(enabled)
    suspend fun setPullToRefresh(enabled: Boolean) = settingsStore.setPullToRefresh(enabled)
}
