package com.example.browser

import android.app.Application
import android.content.Context
import android.net.Uri
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BookmarkEntity
import com.example.data.BrowserDatabase
import com.example.data.BrowserRepository
import com.example.data.BrowserSettings
import com.example.data.HistoryEntity
import com.example.data.ProfileEntity
import com.example.data.SearchEngine
import com.example.data.SettingsDataStore
import com.example.data.TabEntity
import com.example.data.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ActiveSheet {
    NONE,
    TABS,
    PROFILES,
    PROFILE_EDITOR,
    BOOKMARKS,
    HISTORY,
    SETTINGS,
    SITE_INFO,
}

data class BrowserUiState(
    val isReady: Boolean = false,
    val profiles: List<ProfileEntity> = emptyList(),
    val tabs: List<TabEntity> = emptyList(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val history: List<HistoryEntity> = emptyList(),
    val settings: BrowserSettings = BrowserSettings(),
    val runtimeStates: Map<Long, TabRuntimeState> = emptyMap(),
    val activeTab: TabEntity? = null,
    val activeProfile: ProfileEntity? = null,
    val isBookmarked: Boolean = false,
    val activeSheet: ActiveSheet = ActiveSheet.NONE,
    val editingProfile: ProfileEntity? = null,
    val assigningTabId: Long? = null,
    val tabProfileFilterId: Long? = null,
    val findInPageOpen: Boolean = false,
    val supportsMultiProfile: Boolean = true,
)

class BrowserViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = BrowserRepository(
        database = BrowserDatabase.getInstance(application),
        settingsStore = SettingsDataStore(application),
    )

    val engine = WebViewEngineManager(application)

    private val _activeSheet = MutableStateFlow(ActiveSheet.NONE)
    private val _editingProfile = MutableStateFlow<ProfileEntity?>(null)
    private val _assigningTabId = MutableStateFlow<Long?>(null)
    private val _tabProfileFilterId = MutableStateFlow<Long?>(null)
    private val _findInPageOpen = MutableStateFlow(false)
    private val _ready = MutableStateFlow(false)
    private val _supportsMultiProfile = MutableStateFlow(true)

    private val _toastEvent = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvent = _toastEvent.asSharedFlow()

    val fullscreenView: StateFlow<Pair<View, WebChromeClient.CustomViewCallback>?> = engine.fullscreenView

    private val dataTuple = combine(
        repository.profiles,
        repository.tabs,
        repository.bookmarks,
        repository.history,
        repository.settings,
    ) { profiles, tabs, bookmarks, history, settings ->
        DataSnapshot(profiles, tabs, bookmarks, history, settings)
    }

    private val uiControlsTuple = combine(
        _activeSheet,
        _editingProfile,
        _assigningTabId,
        _tabProfileFilterId,
        _findInPageOpen,
    ) { sheet, editingProfile, assigningTabId, tabFilter, findOpen ->
        UiControlsSnapshot(sheet, editingProfile, assigningTabId, tabFilter, findOpen)
    }

    val uiState: StateFlow<BrowserUiState> = combine(
        _ready,
        dataTuple,
        engine.runtimeStates,
        uiControlsTuple,
        _supportsMultiProfile,
    ) { values ->
        val ready = values[0] as Boolean
        val data = values[1] as DataSnapshot
        @Suppress("UNCHECKED_CAST")
        val runtimes = values[2] as Map<Long, TabRuntimeState>
        val controls = values[3] as UiControlsSnapshot
        val multiProfile = values[4] as Boolean

        val activeTab = data.tabs.firstOrNull { it.id == data.settings.activeTabId } ?: data.tabs.firstOrNull()
        val activeProfile = activeTab?.let { tab ->
            data.profiles.firstOrNull { it.id == tab.profileId }
        } ?: data.profiles.firstOrNull()

        val activeUrl = activeTab?.let { runtimes[it.id]?.url?.ifBlank { it.url } ?: it.url }.orEmpty()
        val bookmarked = activeTab != null && activeProfile != null && activeUrl.isNotBlank() &&
            data.bookmarks.any { it.url == activeUrl && it.profileId == activeProfile.id }

        BrowserUiState(
            isReady = ready,
            profiles = data.profiles,
            tabs = data.tabs,
            bookmarks = data.bookmarks,
            history = data.history,
            settings = data.settings,
            runtimeStates = runtimes,
            activeTab = activeTab,
            activeProfile = activeProfile,
            isBookmarked = bookmarked,
            activeSheet = controls.sheet,
            editingProfile = controls.editingProfile,
            assigningTabId = controls.assigningTabId,
            tabProfileFilterId = controls.tabFilter,
            findInPageOpen = controls.findOpen,
            supportsMultiProfile = multiProfile,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BrowserUiState(),
    )

    init {
        engine.onTabPageUpdate = { tabId, url, title, recordHistory ->
            viewModelScope.launch {
                repository.updateTabNavigation(tabId, url, title)
                if (recordHistory) {
                    val tab = uiState.value.tabs.firstOrNull { it.id == tabId }
                    if (tab != null) {
                        repository.addHistory(tab.profileId, title, url)
                    }
                }
            }
        }
        engine.onDownloadStarted = { fileName ->
            _toastEvent.tryEmit(fileName)
        }

        viewModelScope.launch {
            repository.ensureInitialized()
            _ready.value = true
            _supportsMultiProfile.value = withContext(Dispatchers.Default) {
                engine.checkMultiProfileSupport()
            }
        }
    }

    fun getOrCreateWebView(context: Context, tab: TabEntity, profile: ProfileEntity): WebView {
        return engine.getOrCreateWebView(context, tab.id, profile, tab.url)
    }

    fun submitOmnibox(rawInput: String) {
        val state = uiState.value
        val tab = state.activeTab ?: return
        val profile = state.activeProfile ?: return
        val resolved = UrlUtils.resolveInputToUrl(rawInput, state.settings.searchEngine)
        if (resolved.isBlank()) return
        viewModelScope.launch {
            repository.updateTabNavigation(tab.id, resolved, UrlUtils.extractHost(resolved))
            engine.loadUrl(tab.id, profile, resolved)
        }
    }

    fun navigateHome() {
        val tab = uiState.value.activeTab ?: return
        val profile = uiState.value.activeProfile ?: return
        viewModelScope.launch {
            repository.updateTabNavigation(tab.id, "", "New Tab")
            engine.loadUrl(tab.id, profile, "")
        }
    }

    fun openUrlInActiveOrNewTab(url: String, profileId: Long? = null) {
        val state = uiState.value
        val active = state.activeTab
        val targetProfileId = profileId ?: active?.profileId ?: state.profiles.firstOrNull()?.id ?: return
        val profile = state.profiles.firstOrNull { it.id == targetProfileId } ?: return
        viewModelScope.launch {
            if (active != null && active.profileId == targetProfileId) {
                repository.updateTabNavigation(active.id, url, UrlUtils.extractHost(url))
                engine.loadUrl(active.id, profile, url)
            } else {
                repository.createTab(targetProfileId, url, UrlUtils.extractHost(url))
            }
            _activeSheet.value = ActiveSheet.NONE
        }
    }

    fun goBack() {
        val tab = uiState.value.activeTab ?: return
        engine.goBack(tab.id, tab.profileId)
    }

    fun goForward() {
        val tab = uiState.value.activeTab ?: return
        engine.goForward(tab.id, tab.profileId)
    }

    fun reloadOrStop() {
        val tab = uiState.value.activeTab ?: return
        val runtime = uiState.value.runtimeStates[tab.id]
        if (runtime?.isLoading == true) {
            engine.stopLoading(tab.id, tab.profileId)
        } else {
            engine.reload(tab.id, tab.profileId)
        }
    }

    fun selectTab(tabId: Long) {
        viewModelScope.launch {
            repository.setActiveTab(tabId)
            _activeSheet.value = ActiveSheet.NONE
        }
    }

    fun createNewTab(profileId: Long? = null) {
        val state = uiState.value
        val targetProfileId = profileId
            ?: state.tabProfileFilterId
            ?: state.activeProfile?.id
            ?: state.profiles.firstOrNull()?.id
            ?: return
        viewModelScope.launch {
            repository.createTab(targetProfileId)
            _activeSheet.value = ActiveSheet.NONE
        }
    }

    fun closeTab(tabId: Long) {
        val fallbackProfileId = uiState.value.profiles.firstOrNull()?.id ?: return
        viewModelScope.launch {
            engine.destroyTabWebViews(tabId)
            repository.closeTab(tabId, fallbackProfileId)
        }
    }

    fun closeAllTabs() {
        val fallbackProfileId = uiState.value.activeProfile?.id ?: uiState.value.profiles.firstOrNull()?.id ?: return
        viewModelScope.launch {
            uiState.value.tabs.forEach { engine.destroyTabWebViews(it.id) }
            repository.closeAllTabs(fallbackProfileId)
            _activeSheet.value = ActiveSheet.NONE
        }
    }

    fun openAssignProfileSheet(tabId: Long) {
        _assigningTabId.value = tabId
        _activeSheet.value = ActiveSheet.PROFILES
    }

    fun assignProfileToTab(tabId: Long, newProfileId: Long) {
        viewModelScope.launch {
            repository.assignProfileToTab(tabId, newProfileId)
            _assigningTabId.value = null
            if (_activeSheet.value == ActiveSheet.PROFILES) {
                _activeSheet.value = ActiveSheet.NONE
            }
        }
    }

    fun openProfileEditor(profile: ProfileEntity? = null) {
        _editingProfile.value = profile
        _activeSheet.value = ActiveSheet.PROFILE_EDITOR
    }

    fun saveProfile(
        existing: ProfileEntity?,
        name: String,
        gradientIndex: Int,
        javaScriptEnabled: Boolean,
        cookiesEnabled: Boolean,
        thirdPartyCookiesEnabled: Boolean,
        blockPopups: Boolean,
        trackerBlockEnabled: Boolean,
        desktopMode: Boolean,
        forceDarkWeb: Boolean,
        textZoom: Int,
    ) {
        viewModelScope.launch {
            if (existing == null) {
                val created = repository.createProfile(
                    name = name,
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
                val assignTarget = _assigningTabId.value
                if (assignTarget != null) {
                    repository.assignProfileToTab(assignTarget, created.id)
                    _assigningTabId.value = null
                }
            } else {
                val updated = existing.copy(
                    name = name.trim().ifEmpty { "Profile" }.take(20),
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
                repository.updateProfile(updated)
                engine.updateProfileSettingsForAll(updated)
            }
            _editingProfile.value = null
            _activeSheet.value = ActiveSheet.PROFILES
        }
    }

    fun updateActiveProfile(transform: (ProfileEntity) -> ProfileEntity) {
        val current = uiState.value.activeProfile ?: return
        val updated = transform(current)
        viewModelScope.launch {
            repository.updateProfile(updated)
            engine.updateProfileSettingsForAll(updated)
        }
    }

    fun deleteProfile(profileId: Long) {
        viewModelScope.launch {
            val deleted = repository.deleteProfile(profileId)
            if (deleted != null) {
                engine.deleteProfileStorage(deleted)
                if (_tabProfileFilterId.value == profileId) {
                    _tabProfileFilterId.value = null
                }
            }
        }
    }

    fun toggleBookmark() {
        val state = uiState.value
        val tab = state.activeTab ?: return
        val profile = state.activeProfile ?: return
        val url = state.runtimeStates[tab.id]?.url?.ifBlank { tab.url } ?: tab.url
        val title = state.runtimeStates[tab.id]?.title?.ifBlank { tab.title } ?: tab.title
        if (url.isBlank()) return
        viewModelScope.launch {
            repository.toggleBookmark(profile.id, title, url)
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { repository.deleteBookmark(id) }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { repository.deleteHistoryItem(id) }
    }

    fun clearHistory(profileId: Long? = null) {
        viewModelScope.launch { repository.clearHistory(profileId) }
    }

    fun clearCookies(profile: ProfileEntity) {
        engine.clearCookiesForProfile(profile)
        _toastEvent.tryEmit("Cookies")
    }

    fun clearCache(profile: ProfileEntity) {
        engine.clearCacheForProfile(profile)
        _toastEvent.tryEmit("Cache")
    }

    fun clearAllProfileData(profile: ProfileEntity) {
        engine.clearAllDataForProfile(profile)
        viewModelScope.launch { repository.clearHistory(profile.id) }
        _toastEvent.tryEmit("All Data")
    }

    fun setSearchEngine(engineChoice: SearchEngine) {
        viewModelScope.launch { repository.setSearchEngine(engineChoice) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { repository.setDynamicColor(enabled) }
    }

    fun setClearTabsOnExit(enabled: Boolean) {
        viewModelScope.launch { repository.setClearTabsOnExit(enabled) }
    }

    fun setCompactOmnibox(enabled: Boolean) {
        viewModelScope.launch { repository.setCompactOmnibox(enabled) }
    }

    fun setPullToRefresh(enabled: Boolean) {
        viewModelScope.launch { repository.setPullToRefresh(enabled) }
    }

    fun openSheet(sheet: ActiveSheet) {
        if (sheet != ActiveSheet.PROFILES && sheet != ActiveSheet.PROFILE_EDITOR) {
            _assigningTabId.value = null
        }
        _activeSheet.value = sheet
    }

    fun dismissSheet() {
        _activeSheet.value = ActiveSheet.NONE
        _assigningTabId.value = null
        _editingProfile.value = null
    }

    fun setTabFilter(profileId: Long?) {
        _tabProfileFilterId.value = profileId
    }

    fun toggleFindInPage(open: Boolean) {
        _findInPageOpen.value = open
        if (!open) {
            val tab = uiState.value.activeTab ?: return
            engine.clearFind(tab.id, tab.profileId)
        }
    }

    fun findInPage(query: String) {
        val tab = uiState.value.activeTab ?: return
        engine.findInPage(tab.id, tab.profileId, query)
    }

    fun findNext(forward: Boolean) {
        val tab = uiState.value.activeTab ?: return
        engine.findNext(tab.id, tab.profileId, forward)
    }

    fun onAppPause() = engine.onPauseAll()
    fun onAppResume() = engine.onResumeAll()

    override fun onCleared() {
        if (uiState.value.settings.clearTabsOnExit) {
            // Best-effort non-blocking cleanup on exit handled by engine destroy
        }
        engine.destroyAll()
        super.onCleared()
    }

    private data class DataSnapshot(
        val profiles: List<ProfileEntity>,
        val tabs: List<TabEntity>,
        val bookmarks: List<BookmarkEntity>,
        val history: List<HistoryEntity>,
        val settings: BrowserSettings,
    )

    private data class UiControlsSnapshot(
        val sheet: ActiveSheet,
        val editingProfile: ProfileEntity?,
        val assigningTabId: Long?,
        val tabFilter: Long?,
        val findOpen: Boolean,
    )
}
