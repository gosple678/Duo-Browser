package com.example.browser

import android.app.Application
import android.content.Context
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BookmarkEntity
import com.example.data.BrowserDatabase
import com.example.data.BrowserRepository
import com.example.data.BrowserSettings
import com.example.data.DownloadEntity
import com.example.data.HistoryEntity
import com.example.data.PinSecurity
import com.example.data.ProfileEntity
import com.example.data.QuickDialEntity
import com.example.data.ReaderPaperMode
import com.example.data.RefreshMode
import com.example.data.SearchEngine
import com.example.data.SettingsDataStore
import com.example.data.TabEntity
import com.example.data.ThemeMode
import com.example.data.ToolbarStyle
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ActiveSheet {
    NONE,
    TABS,
    PROFILES,
    PROFILE_EDITOR,
    BOOKMARKS,
    HISTORY,
    DOWNLOADS,
    SETTINGS,
    SITE_INFO,
    PIN_PROMPT,
    ADD_QUICK_DIAL,
}

enum class SplitPane {
    PRIMARY,
    SECONDARY,
}

enum class SuggestionType {
    TAB,
    BOOKMARK,
    HISTORY,
}

data class OmniboxSuggestion(
    val type: SuggestionType,
    val title: String,
    val url: String,
    val profileId: Long,
    val tabId: Long? = null,
)

data class PinChallenge(
    val isSettingNewPin: Boolean,
    val targetProfileId: Long? = null,
    val hasError: Boolean = false,
)

object OmniboxSuggestionBuilder {
    fun build(
        query: String,
        tabs: List<TabEntity>,
        bookmarks: List<BookmarkEntity>,
        history: List<HistoryEntity>,
        activeTabId: Long,
        limit: Int = 6,
    ): List<OmniboxSuggestion> {
        val clean = query.trim().lowercase()
        val seenUrls = LinkedHashSet<String>()
        val results = ArrayList<OmniboxSuggestion>(limit)

        fun tryAdd(item: OmniboxSuggestion) {
            if (results.size >= limit) return
            val key = item.url.trim().lowercase()
            if (key.isBlank() || seenUrls.contains(key)) return
            seenUrls.add(key)
            results.add(item)
        }

        if (clean.isEmpty()) {
            bookmarks.take(4).forEach {
                tryAdd(OmniboxSuggestion(SuggestionType.BOOKMARK, it.title, it.url, it.profileId))
            }
            history.take(4).forEach {
                tryAdd(OmniboxSuggestion(SuggestionType.HISTORY, it.title, it.url, it.profileId))
            }
            return results
        }

        tabs.filter { it.id != activeTabId && it.url.isNotBlank() }
            .filter { it.title.lowercase().contains(clean) || it.url.lowercase().contains(clean) }
            .forEach {
                tryAdd(OmniboxSuggestion(SuggestionType.TAB, it.title, it.url, it.profileId, tabId = it.id))
            }

        bookmarks.filter { it.title.lowercase().contains(clean) || it.url.lowercase().contains(clean) }
            .forEach {
                tryAdd(OmniboxSuggestion(SuggestionType.BOOKMARK, it.title, it.url, it.profileId))
            }

        history.filter { it.title.lowercase().contains(clean) || it.url.lowercase().contains(clean) }
            .forEach {
                tryAdd(OmniboxSuggestion(SuggestionType.HISTORY, it.title, it.url, it.profileId))
            }

        return results
    }
}

data class BrowserUiState(
    val isReady: Boolean = false,
    val profiles: List<ProfileEntity> = emptyList(),
    val tabs: List<TabEntity> = emptyList(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val history: List<HistoryEntity> = emptyList(),
    val downloads: List<DownloadEntity> = emptyList(),
    val quickDials: List<QuickDialEntity> = emptyList(),
    val settings: BrowserSettings = BrowserSettings(),
    val runtimeStates: Map<Long, TabRuntimeState> = emptyMap(),
    val activeTab: TabEntity? = null,
    val secondaryTab: TabEntity? = null,
    val focusedPane: SplitPane = SplitPane.PRIMARY,
    val activeProfile: ProfileEntity? = null,
    val secondaryProfile: ProfileEntity? = null,
    val isBookmarked: Boolean = false,
    val activeSheet: ActiveSheet = ActiveSheet.NONE,
    val editingProfile: ProfileEntity? = null,
    val assigningTabId: Long? = null,
    val tabProfileFilterId: Long? = null,
    val findInPageOpen: Boolean = false,
    val supportsMultiProfile: Boolean = true,
    val readerArticle: ReaderArticle? = null,
    val readerLoading: Boolean = false,
    val unlockedProfileIds: Set<Long> = emptySet(),
    val pinChallenge: PinChallenge? = null,
) {
    val inSplitMode: Boolean
        get() = secondaryTab != null && activeTab != null && secondaryTab.id != activeTab.id

    val focusedTab: TabEntity?
        get() = if (inSplitMode && focusedPane == SplitPane.SECONDARY) secondaryTab else activeTab

    val focusedProfile: ProfileEntity?
        get() = if (inSplitMode && focusedPane == SplitPane.SECONDARY) secondaryProfile else activeProfile

    fun isProfileGateRequired(profile: ProfileEntity?): Boolean {
        return profile != null && profile.isLocked && !unlockedProfileIds.contains(profile.id)
    }
}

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
    private val _manualToolbarCollapsed = MutableStateFlow(false)

    private val _secondarySplitTabId = MutableStateFlow<Long?>(null)
    private val _focusedPane = MutableStateFlow(SplitPane.PRIMARY)
    private val _readerArticle = MutableStateFlow<ReaderArticle?>(null)
    private val _readerLoading = MutableStateFlow(false)
    private val _unlockedProfileIds = MutableStateFlow<Set<Long>>(emptySet())
    private val _pinChallenge = MutableStateFlow<PinChallenge?>(null)
    private var pendingUnlockedAction: (() -> Unit)? = null

    private val _toastEvent = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val toastEvent = _toastEvent.asSharedFlow()

    val fullscreenView: StateFlow<Pair<View, WebChromeClient.CustomViewCallback>?> = engine.fullscreenView
    val isScrollHidden: StateFlow<Boolean> = engine.isScrollHidden
    val isActiveAtTop: StateFlow<Boolean> = engine.isActiveAtTop
    val manualToolbarCollapsed: StateFlow<Boolean> = _manualToolbarCollapsed

    private val coreDataTuple = combine(
        repository.profiles,
        repository.tabs,
        repository.bookmarks,
        repository.history,
        repository.settings,
    ) { profiles, tabs, bookmarks, history, settings ->
        CoreDataSnapshot(profiles, tabs, bookmarks, history, settings)
    }

    private val extraDataTuple = combine(
        repository.downloads,
        repository.quickDials,
        _secondarySplitTabId,
        _focusedPane,
    ) { downloads, quickDials, splitTabId, focusedPane ->
        ExtraDataSnapshot(downloads, quickDials, splitTabId, focusedPane)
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

    private val privacyAndReaderTuple = combine(
        _readerArticle,
        _readerLoading,
        _unlockedProfileIds,
        _pinChallenge,
        _supportsMultiProfile,
    ) { article, loading, unlockedIds, pinChallenge, multiProfile ->
        PrivacyReaderSnapshot(article, loading, unlockedIds, pinChallenge, multiProfile)
    }

    @Suppress("UNCHECKED_CAST")
    val uiState: StateFlow<BrowserUiState> = combine(
        _ready,
        coreDataTuple,
        extraDataTuple,
        engine.runtimeStates,
        uiControlsTuple,
        privacyAndReaderTuple,
    ) { values ->
        val ready = values[0] as Boolean
        val core = values[1] as CoreDataSnapshot
        val extra = values[2] as ExtraDataSnapshot
        val runtimes = values[3] as Map<Long, TabRuntimeState>
        val controls = values[4] as UiControlsSnapshot
        val privacy = values[5] as PrivacyReaderSnapshot

        val activeTab = core.tabs.firstOrNull { it.id == core.settings.activeTabId } ?: core.tabs.firstOrNull()
        val secondaryTab = extra.splitTabId?.let { splitId ->
            core.tabs.firstOrNull { it.id == splitId && it.id != activeTab?.id }
        }
        val activeProfile = activeTab?.let { t -> core.profiles.firstOrNull { it.id == t.profileId } }
            ?: core.profiles.firstOrNull()
        val secondaryProfile = secondaryTab?.let { t -> core.profiles.firstOrNull { it.id == t.profileId } }

        val focusedTab = if (secondaryTab != null && extra.focusedPane == SplitPane.SECONDARY) {
            secondaryTab
        } else {
            activeTab
        }
        val focusedProfile = if (secondaryTab != null && extra.focusedPane == SplitPane.SECONDARY) {
            secondaryProfile ?: activeProfile
        } else {
            activeProfile
        }

        val focusedUrl = focusedTab?.let { runtimes[it.id]?.url?.ifBlank { it.url } ?: it.url }.orEmpty()
        val bookmarked = focusedTab != null && focusedProfile != null && focusedUrl.isNotBlank() &&
            core.bookmarks.any { it.url == focusedUrl && it.profileId == focusedProfile.id }

        BrowserUiState(
            isReady = ready,
            profiles = core.profiles,
            tabs = core.tabs,
            bookmarks = core.bookmarks,
            history = core.history,
            downloads = extra.downloads,
            quickDials = extra.quickDials,
            settings = core.settings,
            runtimeStates = runtimes,
            activeTab = activeTab,
            secondaryTab = secondaryTab,
            focusedPane = extra.focusedPane,
            activeProfile = activeProfile,
            secondaryProfile = secondaryProfile,
            isBookmarked = bookmarked,
            activeSheet = controls.sheet,
            editingProfile = controls.editingProfile,
            assigningTabId = controls.assigningTabId,
            tabProfileFilterId = controls.tabFilter,
            findInPageOpen = controls.findOpen,
            supportsMultiProfile = privacy.supportsMultiProfile,
            readerArticle = privacy.readerArticle,
            readerLoading = privacy.readerLoading,
            unlockedProfileIds = privacy.unlockedProfileIds,
            pinChallenge = privacy.pinChallenge,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BrowserUiState(),
    )

    init {
        engine.onTabPageUpdate = { tabId, url, title, recordHistory ->
            viewModelScope.launch {
                val existing = uiState.value.tabs.firstOrNull { it.id == tabId }
                val cleanTitle = title.ifBlank { url.ifBlank { "New Tab" } }
                if (existing == null || existing.url != url || existing.title != cleanTitle) {
                    repository.updateTabNavigation(tabId, url, cleanTitle)
                }
                if (recordHistory) {
                    val tab = uiState.value.tabs.firstOrNull { it.id == tabId }
                    if (tab != null) {
                        repository.addHistory(tab.profileId, cleanTitle, url)
                    }
                }
            }
        }
        engine.onDownloadStarted = { fileName ->
            _toastEvent.tryEmit(fileName)
        }
        engine.onDownloadRecorded = { profileId, fileName, url, mimeType, dmId ->
            viewModelScope.launch {
                repository.recordDownload(profileId, fileName, url, mimeType, dmId)
            }
        }

        engine.warmUpAsync { multiProfile ->
            _supportsMultiProfile.value = multiProfile
        }

        viewModelScope.launch {
            repository.ensureInitialized()
            _ready.value = true
        }
    }

    fun getOrCreateWebView(context: Context, tab: TabEntity, profile: ProfileEntity): WebView {
        return engine.getOrCreateWebView(context, tab.id, profile, tab.url)
    }

    fun submitOmnibox(rawInput: String) {
        val state = uiState.value
        val tab = state.focusedTab ?: return
        val profile = state.focusedProfile ?: return
        val resolved = UrlUtils.resolveInputToUrl(rawInput, state.settings.searchEngine)
        if (resolved.isBlank()) return
        _manualToolbarCollapsed.value = false
        viewModelScope.launch {
            repository.updateTabNavigation(tab.id, resolved, UrlUtils.extractHost(resolved))
            engine.loadUrl(tab.id, profile, resolved)
        }
    }

    fun openSuggestion(suggestion: OmniboxSuggestion) {
        if (suggestion.type == SuggestionType.TAB && suggestion.tabId != null) {
            selectTab(suggestion.tabId)
            return
        }
        val state = uiState.value
        val tab = state.focusedTab ?: return
        val profile = state.focusedProfile ?: return
        _manualToolbarCollapsed.value = false
        viewModelScope.launch {
            repository.updateTabNavigation(tab.id, suggestion.url, suggestion.title)
            engine.loadUrl(tab.id, profile, suggestion.url)
        }
    }

    fun navigateHome() {
        val state = uiState.value
        val tab = state.focusedTab ?: return
        val profile = state.focusedProfile ?: return
        _manualToolbarCollapsed.value = false
        engine.resetScrollChrome()
        viewModelScope.launch {
            repository.updateTabNavigation(tab.id, "", "New Tab")
            engine.loadUrl(tab.id, profile, "")
        }
    }

    fun openUrlInActiveOrNewTab(url: String, profileId: Long? = null) {
        val state = uiState.value
        val active = state.focusedTab
        val targetProfileId = profileId ?: active?.profileId ?: state.profiles.firstOrNull()?.id ?: return
        val profile = state.profiles.firstOrNull { it.id == targetProfileId } ?: return
        runWithProfileUnlock(targetProfileId) {
            _manualToolbarCollapsed.value = false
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
    }

    fun goBack() {
        val tab = uiState.value.focusedTab ?: return
        _manualToolbarCollapsed.value = false
        engine.goBack(tab.id, tab.profileId)
    }

    fun goForward() {
        val tab = uiState.value.focusedTab ?: return
        _manualToolbarCollapsed.value = false
        engine.goForward(tab.id, tab.profileId)
    }

    fun reloadOrStop() {
        val tab = uiState.value.focusedTab ?: return
        val runtime = uiState.value.runtimeStates[tab.id]
        if (runtime?.isLoading == true) {
            engine.stopLoading(tab.id, tab.profileId)
        } else {
            engine.reload(tab.id, tab.profileId)
        }
    }

    fun setFocusedPane(pane: SplitPane) {
        _focusedPane.value = pane
    }

    fun enterSplitMode(secondTabId: Long) {
        val state = uiState.value
        val primary = state.activeTab ?: return
        if (secondTabId != primary.id) {
            val secondTab = state.tabs.firstOrNull { it.id == secondTabId } ?: return
            runWithProfileUnlock(secondTab.profileId) {
                _secondarySplitTabId.value = secondTab.id
                _focusedPane.value = SplitPane.SECONDARY
                _activeSheet.value = ActiveSheet.NONE
            }
            return
        }
        val other = state.tabs.firstOrNull { it.id != primary.id }
        if (other != null) {
            runWithProfileUnlock(other.profileId) {
                _secondarySplitTabId.value = other.id
                _focusedPane.value = SplitPane.SECONDARY
                _activeSheet.value = ActiveSheet.NONE
            }
        } else {
            viewModelScope.launch {
                val createdId = repository.createTab(primary.profileId)
                // Keep original tab primary and new tab secondary
                repository.setActiveTab(primary.id)
                _secondarySplitTabId.value = createdId
                _focusedPane.value = SplitPane.SECONDARY
                _activeSheet.value = ActiveSheet.NONE
            }
        }
    }

    fun exitSplitMode() {
        _secondarySplitTabId.value = null
        _focusedPane.value = SplitPane.PRIMARY
    }

    fun selectTab(tabId: Long) {
        val tab = uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        runWithProfileUnlock(tab.profileId) {
            _manualToolbarCollapsed.value = false
            engine.resetScrollChrome()
            viewModelScope.launch {
                repository.setActiveTab(tabId)
                if (_secondarySplitTabId.value == tabId) {
                    _secondarySplitTabId.value = null
                    _focusedPane.value = SplitPane.PRIMARY
                }
                _activeSheet.value = ActiveSheet.NONE
            }
        }
    }

    fun switchAdjacentTab(direction: Int) {
        val state = uiState.value
        val tabs = state.tabs
        val active = state.activeTab ?: return
        if (tabs.isEmpty()) return
        val idx = tabs.indexOfFirst { it.id == active.id }
        if (idx == -1) return
        val targetIdx = idx + direction
        when {
            targetIdx in tabs.indices -> selectTab(tabs[targetIdx].id)
            targetIdx >= tabs.size -> createNewTab(active.profileId)
        }
    }

    fun setManualToolbarCollapsed(collapsed: Boolean) {
        _manualToolbarCollapsed.value = collapsed
        if (!collapsed) engine.resetScrollChrome()
    }

    fun toggleTabPinned(tabId: Long) {
        val tab = uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        viewModelScope.launch {
            repository.setTabPinned(tabId, !tab.isPinned)
        }
    }

    fun createNewTab(profileId: Long? = null) {
        val state = uiState.value
        val targetProfileId = profileId
            ?: state.tabProfileFilterId
            ?: state.focusedProfile?.id
            ?: state.profiles.firstOrNull()?.id
            ?: return
        runWithProfileUnlock(targetProfileId) {
            _manualToolbarCollapsed.value = false
            engine.resetScrollChrome()
            viewModelScope.launch {
                repository.createTab(targetProfileId)
                _activeSheet.value = ActiveSheet.NONE
            }
        }
    }

    fun closeTab(tabId: Long) {
        val state = uiState.value
        val closingTab = state.tabs.firstOrNull { it.id == tabId }
        val fallbackProfileId = state.profiles.firstOrNull { !it.isLocked }?.id
            ?: state.profiles.firstOrNull()?.id ?: return

        if (_secondarySplitTabId.value == tabId) {
            exitSplitMode()
        }

        viewModelScope.launch {
            engine.destroyTabWebViews(tabId)
            repository.closeTab(tabId, fallbackProfileId)

            if (closingTab != null) {
                val profile = state.profiles.firstOrNull { it.id == closingTab.profileId }
                val hasRemainingTabs = state.tabs.any { it.id != tabId && it.profileId == closingTab.profileId }
                if (profile?.isEphemeral == true && !hasRemainingTabs) {
                    engine.clearAllDataForProfile(profile)
                }
            }
        }
    }

    fun closeAllTabs() {
        val state = uiState.value
        val fallbackProfileId = state.activeProfile?.id ?: state.profiles.firstOrNull()?.id ?: return
        val unpinned = state.tabs.filter { !it.isPinned }
        if (_secondarySplitTabId.value != null && unpinned.any { it.id == _secondarySplitTabId.value }) {
            exitSplitMode()
        }
        viewModelScope.launch {
            unpinned.forEach { engine.destroyTabWebViews(it.id) }
            repository.closeUnpinnedTabs(fallbackProfileId)
            state.profiles.filter { it.isEphemeral }.forEach { profile ->
                val pinnedRemains = state.tabs.any { it.isPinned && it.profileId == profile.id }
                if (!pinnedRemains) {
                    engine.clearAllDataForProfile(profile)
                }
            }
            _activeSheet.value = ActiveSheet.NONE
        }
    }

    fun openAssignProfileSheet(tabId: Long) {
        _assigningTabId.value = tabId
        _activeSheet.value = ActiveSheet.PROFILES
    }

    fun assignProfileToTab(tabId: Long, newProfileId: Long) {
        runWithProfileUnlock(newProfileId) {
            viewModelScope.launch {
                repository.assignProfileToTab(tabId, newProfileId)
                _assigningTabId.value = null
                if (_activeSheet.value == ActiveSheet.PROFILES) {
                    _activeSheet.value = ActiveSheet.NONE
                }
            }
        }
    }

    fun openProfileEditor(profile: ProfileEntity? = null) {
        if (profile != null && profile.isLocked && !_unlockedProfileIds.value.contains(profile.id)) {
            runWithProfileUnlock(profile.id) {
                _editingProfile.value = profile
                _activeSheet.value = ActiveSheet.PROFILE_EDITOR
            }
        } else {
            _editingProfile.value = profile
            _activeSheet.value = ActiveSheet.PROFILE_EDITOR
        }
    }

    fun saveProfile(
        existing: ProfileEntity?,
        name: String,
        iconKey: String,
        startColorArgb: Int,
        endColorArgb: Int,
        javaScriptEnabled: Boolean,
        cookiesEnabled: Boolean,
        thirdPartyCookiesEnabled: Boolean,
        blockPopups: Boolean,
        trackerBlockEnabled: Boolean,
        desktopMode: Boolean,
        forceDarkWeb: Boolean,
        textZoom: Int,
        isLocked: Boolean,
        isEphemeral: Boolean,
    ) {
        viewModelScope.launch {
            val savedId: Long
            if (existing == null) {
                val created = repository.createProfile(
                    name = name,
                    iconKey = iconKey,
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
                savedId = created.id
                val assignTarget = _assigningTabId.value
                if (assignTarget != null) {
                    repository.assignProfileToTab(assignTarget, created.id)
                    _assigningTabId.value = null
                }
            } else {
                val updated = existing.copy(
                    name = name.trim().ifEmpty { "Profile" }.take(20),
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
                savedId = updated.id
                repository.updateProfile(updated)
                engine.updateProfileSettingsForAll(updated)
                if (isEphemeral && !existing.isEphemeral) {
                    repository.clearHistory(updated.id)
                }
            }
            if (isLocked) {
                _unlockedProfileIds.value = _unlockedProfileIds.value + savedId
            }
            _editingProfile.value = null
            if (isLocked && uiState.value.settings.profilePinHash.isBlank()) {
                _pinChallenge.value = PinChallenge(isSettingNewPin = true, targetProfileId = savedId)
                _activeSheet.value = ActiveSheet.PIN_PROMPT
            } else {
                _activeSheet.value = ActiveSheet.PROFILES
            }
        }
    }

    fun updateActiveProfile(transform: (ProfileEntity) -> ProfileEntity) {
        val current = uiState.value.focusedProfile ?: return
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

    fun requestUnlockProfile(profileId: Long) {
        runWithProfileUnlock(profileId) {
            _activeSheet.value = ActiveSheet.NONE
        }
    }

    fun lockAllProfiles() {
        _unlockedProfileIds.value = emptySet()
        _toastEvent.tryEmit("Locked")
    }

    fun openSetPinPrompt() {
        pendingUnlockedAction = null
        _pinChallenge.value = PinChallenge(isSettingNewPin = true, targetProfileId = null)
        _activeSheet.value = ActiveSheet.PIN_PROMPT
    }

    fun submitPin(pin: String) {
        val challenge = _pinChallenge.value ?: return
        if (pin.length < 4) return
        if (challenge.isSettingNewPin) {
            viewModelScope.launch {
                repository.setProfilePinHash(PinSecurity.hashPin(pin))
                challenge.targetProfileId?.let { id ->
                    _unlockedProfileIds.value = _unlockedProfileIds.value + id
                }
                _pinChallenge.value = null
                _activeSheet.value = ActiveSheet.NONE
                val action = pendingUnlockedAction
                pendingUnlockedAction = null
                action?.invoke()
                _toastEvent.tryEmit("PIN")
            }
        } else {
            val storedHash = uiState.value.settings.profilePinHash
            if (PinSecurity.verifyPin(pin, storedHash)) {
                challenge.targetProfileId?.let { id ->
                    _unlockedProfileIds.value = _unlockedProfileIds.value + id
                }
                _pinChallenge.value = null
                _activeSheet.value = ActiveSheet.NONE
                val action = pendingUnlockedAction
                pendingUnlockedAction = null
                action?.invoke()
            } else {
                _pinChallenge.value = challenge.copy(hasError = true)
            }
        }
    }

    fun cancelPinPrompt() {
        _pinChallenge.value = null
        pendingUnlockedAction = null
        _activeSheet.value = ActiveSheet.NONE
    }

    private fun runWithProfileUnlock(profileId: Long, action: () -> Unit) {
        val state = uiState.value
        val profile = state.profiles.firstOrNull { it.id == profileId }
        if (profile == null || !profile.isLocked || state.unlockedProfileIds.contains(profileId)) {
            action()
            return
        }
        pendingUnlockedAction = action
        _pinChallenge.value = PinChallenge(
            isSettingNewPin = state.settings.profilePinHash.isBlank(),
            targetProfileId = profileId,
        )
        _activeSheet.value = ActiveSheet.PIN_PROMPT
    }

    fun openReaderMode() {
        val state = uiState.value
        val tab = state.focusedTab ?: return
        _readerLoading.value = true
        _activeSheet.value = ActiveSheet.NONE
        engine.extractReaderArticle(tab.id, tab.profileId) { article ->
            _readerLoading.value = false
            if (article == null || article.paragraphs.isEmpty()) {
                _toastEvent.tryEmit("Empty")
            } else {
                _readerArticle.value = article
            }
        }
    }

    fun closeReaderMode() {
        _readerArticle.value = null
    }

    fun setReaderPaperMode(mode: ReaderPaperMode) {
        viewModelScope.launch { repository.setReaderPaperMode(mode) }
    }

    fun setReaderFontSizeSp(size: Int) {
        viewModelScope.launch { repository.setReaderFontSizeSp(size.coerceIn(14, 28)) }
    }

    fun toggleBookmark() {
        val state = uiState.value
        val tab = state.focusedTab ?: return
        val profile = state.focusedProfile ?: return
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

    fun deleteDownload(id: Long) {
        viewModelScope.launch { repository.deleteDownload(id) }
    }

    fun clearDownloads() {
        viewModelScope.launch { repository.clearDownloads() }
    }

    fun addQuickDial(title: String, url: String) {
        val state = uiState.value
        val profileId = state.focusedProfile?.id ?: state.profiles.firstOrNull()?.id ?: return
        val resolved = UrlUtils.resolveInputToUrl(url, state.settings.searchEngine)
        if (resolved.isBlank()) return
        viewModelScope.launch {
            repository.addQuickDial(profileId, title.ifBlank { UrlUtils.extractHost(resolved) }, resolved)
            _activeSheet.value = ActiveSheet.NONE
        }
    }

    fun deleteQuickDial(id: Long) {
        viewModelScope.launch { repository.deleteQuickDial(id) }
    }

    fun setQuickDialsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setQuickDialsEnabled(enabled) }
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            runCatching {
                repository.importBackupJson(rawJson)
            }.onSuccess { count ->
                _toastEvent.tryEmit("+$count")
            }.onFailure {
                _toastEvent.tryEmit("Invalid")
            }
        }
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

    fun setToolbarStyle(style: ToolbarStyle) {
        _manualToolbarCollapsed.value = false
        engine.resetScrollChrome()
        viewModelScope.launch { repository.setToolbarStyle(style) }
    }

    fun setAutoHideToolbar(enabled: Boolean) {
        if (!enabled) engine.resetScrollChrome()
        viewModelScope.launch { repository.setAutoHideToolbar(enabled) }
    }

    fun setToolbarGesturesEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setToolbarGesturesEnabled(enabled) }
    }

    fun setRefreshMode(mode: RefreshMode) {
        viewModelScope.launch { repository.setRefreshMode(mode) }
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
        _pinChallenge.value = null
        pendingUnlockedAction = null
    }

    fun setTabFilter(profileId: Long?) {
        _tabProfileFilterId.value = profileId
    }

    fun toggleFindInPage(open: Boolean) {
        _findInPageOpen.value = open
        if (!open) {
            val tab = uiState.value.focusedTab ?: return
            engine.clearFind(tab.id, tab.profileId)
        }
    }

    fun findInPage(query: String) {
        val tab = uiState.value.focusedTab ?: return
        engine.findInPage(tab.id, tab.profileId, query)
    }

    fun findNext(forward: Boolean) {
        val tab = uiState.value.focusedTab ?: return
        engine.findNext(tab.id, tab.profileId, forward)
    }

    fun onAppPause() = engine.onPauseAll()
    fun onAppResume() = engine.onResumeAll()

    override fun onCleared() {
        engine.destroyAll()
        super.onCleared()
    }

    private data class CoreDataSnapshot(
        val profiles: List<ProfileEntity>,
        val tabs: List<TabEntity>,
        val bookmarks: List<BookmarkEntity>,
        val history: List<HistoryEntity>,
        val settings: BrowserSettings,
    )

    private data class ExtraDataSnapshot(
        val downloads: List<DownloadEntity>,
        val quickDials: List<QuickDialEntity>,
        val splitTabId: Long?,
        val focusedPane: SplitPane,
    )

    private data class UiControlsSnapshot(
        val sheet: ActiveSheet,
        val editingProfile: ProfileEntity?,
        val assigningTabId: Long?,
        val tabFilter: Long?,
        val findOpen: Boolean,
    )

    private data class PrivacyReaderSnapshot(
        val readerArticle: ReaderArticle?,
        val readerLoading: Boolean,
        val unlockedProfileIds: Set<Long>,
        val pinChallenge: PinChallenge?,
        val supportsMultiProfile: Boolean,
    )
}
