package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.ValueCallback
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.ActiveSheet
import com.example.browser.BrowserViewModel
import com.example.ui.BookmarksSheet
import com.example.ui.BottomBrowserBar
import com.example.ui.HistorySheet
import com.example.ui.NewTabHome
import com.example.ui.ProfileEditorSheet
import com.example.ui.ProfilePickerSheet
import com.example.ui.SiteInfoSheet
import com.example.ui.ToolsAndSettingsSheet
import com.example.ui.TopOmniboxBar
import com.example.ui.UnifiedTabsSheet
import com.example.ui.theme.DuoBrowserTheme
import com.example.ui.theme.ProfileGradients

class MainActivity : ComponentActivity() {
    private val viewModel: BrowserViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            DuoBrowserApp(
                viewModel = viewModel,
                onShareUrl = { url, title ->
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, title)
                        putExtra(Intent.EXTRA_TEXT, url)
                    }
                    startActivity(Intent.createChooser(intent, title.ifBlank { url }))
                },
            )
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppPause()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResume()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DuoBrowserApp(
    viewModel: BrowserViewModel,
    onShareUrl: (String, String) -> Unit,
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val fullscreenPair by viewModel.fullscreenView.collectAsStateWithLifecycle()

    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        pendingFileCallback?.onReceiveValue(uris.toTypedArray())
        pendingFileCallback = null
    }

    DisposableEffect(viewModel) {
        viewModel.engine.onFileChooserRequested = { callback, acceptTypes ->
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = callback
            val mimeTypes = if (acceptTypes.isEmpty()) arrayOf("*/*") else acceptTypes
            fileChooserLauncher.launch(mimeTypes)
        }
        onDispose {
            viewModel.engine.onFileChooserRequested = null
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.toastEvent.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    val activeProfile = state.activeProfile
    val activeGradient = ProfileGradients.byIndex(activeProfile?.gradientIndex ?: 0)
    val activeTab = state.activeTab
    val activeRuntime = activeTab?.let { state.runtimeStates[it.id] }
    val currentUrl = activeRuntime?.url?.ifBlank { activeTab.url } ?: activeTab?.url.orEmpty()
    val currentTitle = activeRuntime?.title?.ifBlank { activeTab?.title.orEmpty() } ?: activeTab?.title.orEmpty()
    val isLoading = activeRuntime?.isLoading ?: false
    val progress = activeRuntime?.progress ?: 0
    val canGoBack = activeRuntime?.canGoBack ?: false
    val canGoForward = activeRuntime?.canGoForward ?: false

    DuoBrowserTheme(
        themeMode = state.settings.themeMode,
        accentColor = activeGradient.accent,
        dynamicColor = state.settings.dynamicColor,
    ) {
        if (fullscreenPair != null) {
            val (customView, customCallback) = fullscreenPair!!
            BackHandler {
                customCallback.onCustomViewHidden()
            }
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        (customView.parent as? ViewGroup)?.removeView(customView)
                        addView(
                            customView,
                            ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            ),
                        )
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            return@DuoBrowserTheme
        }

        // System back button navigates back in WebView history when available
        BackHandler(enabled = state.activeSheet == ActiveSheet.NONE && canGoBack) {
            viewModel.goBack()
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
            ) {
                TopOmniboxBar(
                    currentUrl = currentUrl,
                    isLoading = isLoading,
                    progress = progress,
                    isBookmarked = state.isBookmarked,
                    compactMode = state.settings.compactOmnibox,
                    activeProfile = activeProfile,
                    profileGradient = activeGradient,
                    findOpen = state.findInPageOpen,
                    findCurrent = activeRuntime?.findCurrent ?: 0,
                    findTotal = activeRuntime?.findTotal ?: 0,
                    onSubmitUrl = viewModel::submitOmnibox,
                    onReloadOrStop = viewModel::reloadOrStop,
                    onToggleBookmark = viewModel::toggleBookmark,
                    onOpenSiteInfo = { viewModel.openSheet(ActiveSheet.SITE_INFO) },
                    onFindQuery = viewModel::findInPage,
                    onFindNext = viewModel::findNext,
                    onCloseFind = { viewModel.toggleFindInPage(false) },
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    if (activeTab != null && activeProfile != null) {
                        if (currentUrl.isBlank()) {
                            NewTabHome(
                                activeProfile = activeProfile,
                                profileGradient = activeGradient,
                                onSubmitQuery = viewModel::submitOmnibox,
                                onAssignProfileClick = { viewModel.openAssignProfileSheet(activeTab.id) },
                            )
                        } else {
                            val webViewContent: @Composable () -> Unit = {
                                key(activeTab.id, activeProfile.id) {
                                    AndroidView(
                                        factory = { ctx ->
                                            FrameLayout(ctx).apply {
                                                val webView: WebView = viewModel.getOrCreateWebView(ctx, activeTab, activeProfile)
                                                (webView.parent as? ViewGroup)?.removeView(webView)
                                                addView(
                                                    webView,
                                                    ViewGroup.LayoutParams(
                                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                                    ),
                                                )
                                            }
                                        },
                                        update = { container ->
                                            val webView = viewModel.getOrCreateWebView(container.context, activeTab, activeProfile)
                                            if (webView.parent !== container) {
                                                (webView.parent as? ViewGroup)?.removeView(webView)
                                                container.removeAllViews()
                                                container.addView(
                                                    webView,
                                                    ViewGroup.LayoutParams(
                                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                                    ),
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }

                            if (state.settings.pullToRefresh) {
                                PullToRefreshBox(
                                    isRefreshing = isLoading && progress < 35,
                                    onRefresh = viewModel::reloadOrStop,
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    webViewContent()
                                }
                            } else {
                                webViewContent()
                            }
                        }
                    }
                }

                BottomBrowserBar(
                    canGoBack = canGoBack,
                    canGoForward = canGoForward,
                    tabCount = state.tabs.size,
                    activeProfile = activeProfile,
                    profileGradient = activeGradient,
                    onBack = viewModel::goBack,
                    onForward = viewModel::goForward,
                    onHome = viewModel::navigateHome,
                    onOpenTabs = { viewModel.openSheet(ActiveSheet.TABS) },
                    onOpenProfilePicker = {
                        val tabId = activeTab?.id
                        if (tabId != null) {
                            viewModel.openAssignProfileSheet(tabId)
                        } else {
                            viewModel.openSheet(ActiveSheet.PROFILES)
                        }
                    },
                    onOpenSettings = { viewModel.openSheet(ActiveSheet.SETTINGS) },
                )
            }
        }

        // Modal Sheets
        when (state.activeSheet) {
            ActiveSheet.TABS -> {
                UnifiedTabsSheet(
                    tabs = state.tabs,
                    profiles = state.profiles,
                    activeTabId = activeTab?.id ?: -1L,
                    selectedFilterProfileId = state.tabProfileFilterId,
                    runtimeStates = state.runtimeStates,
                    onSelectFilter = viewModel::setTabFilter,
                    onSelectTab = viewModel::selectTab,
                    onNewTab = viewModel::createNewTab,
                    onCloseTab = viewModel::closeTab,
                    onCloseAllTabs = viewModel::closeAllTabs,
                    onAssignProfileToTab = viewModel::openAssignProfileSheet,
                    onDismiss = viewModel::dismissSheet,
                )
            }

            ActiveSheet.PROFILES -> {
                val targetTabId = state.assigningTabId ?: activeTab?.id
                val targetTabProfileId = targetTabId
                    ?.let { id -> state.tabs.firstOrNull { it.id == id }?.profileId }
                    ?: activeProfile?.id
                ProfilePickerSheet(
                    profiles = state.profiles,
                    tabs = state.tabs,
                    activeProfileId = targetTabProfileId,
                    assigningTabId = state.assigningTabId,
                    supportsMultiProfile = state.supportsMultiProfile,
                    onSelectProfileForTab = { profileId ->
                        if (targetTabId != null) {
                            viewModel.assignProfileToTab(targetTabId, profileId)
                        } else {
                            viewModel.dismissSheet()
                        }
                    },
                    onCreateProfile = { viewModel.openProfileEditor(null) },
                    onEditProfile = { viewModel.openProfileEditor(it) },
                    onClearProfileData = viewModel::clearAllProfileData,
                    onDismiss = viewModel::dismissSheet,
                )
            }

            ActiveSheet.PROFILE_EDITOR -> {
                ProfileEditorSheet(
                    editingProfile = state.editingProfile,
                    canDelete = state.profiles.size > 1,
                    onBack = { viewModel.openSheet(ActiveSheet.PROFILES) },
                    onSave = { name, gradIdx, js, cookies, thirdP, popups, tracker, desktop, darkWeb, zoom ->
                        viewModel.saveProfile(
                            existing = state.editingProfile,
                            name = name,
                            gradientIndex = gradIdx,
                            javaScriptEnabled = js,
                            cookiesEnabled = cookies,
                            thirdPartyCookiesEnabled = thirdP,
                            blockPopups = popups,
                            trackerBlockEnabled = tracker,
                            desktopMode = desktop,
                            forceDarkWeb = darkWeb,
                            textZoom = zoom,
                        )
                    },
                    onClearCookies = viewModel::clearCookies,
                    onClearCache = viewModel::clearCache,
                    onClearAll = viewModel::clearAllProfileData,
                    onDelete = viewModel::deleteProfile,
                )
            }

            ActiveSheet.SETTINGS -> {
                ToolsAndSettingsSheet(
                    settings = state.settings,
                    activeProfile = activeProfile,
                    profileGradient = activeGradient,
                    hasActiveUrl = currentUrl.isNotBlank(),
                    onOpenBookmarks = { viewModel.openSheet(ActiveSheet.BOOKMARKS) },
                    onOpenHistory = { viewModel.openSheet(ActiveSheet.HISTORY) },
                    onOpenProfiles = { viewModel.openSheet(ActiveSheet.PROFILES) },
                    onOpenFindInPage = {
                        viewModel.dismissSheet()
                        viewModel.toggleFindInPage(true)
                    },
                    onSharePage = {
                        viewModel.dismissSheet()
                        if (currentUrl.isNotBlank()) onShareUrl(currentUrl, currentTitle)
                    },
                    onNewTab = { viewModel.createNewTab() },
                    onReload = {
                        viewModel.dismissSheet()
                        viewModel.reloadOrStop()
                    },
                    onSetSearchEngine = viewModel::setSearchEngine,
                    onSetThemeMode = viewModel::setThemeMode,
                    onSetDynamicColor = viewModel::setDynamicColor,
                    onSetCompactOmnibox = viewModel::setCompactOmnibox,
                    onSetPullToRefresh = viewModel::setPullToRefresh,
                    onSetClearTabsOnExit = viewModel::setClearTabsOnExit,
                    onUpdateActiveProfile = viewModel::updateActiveProfile,
                    onClearCookies = viewModel::clearCookies,
                    onClearCache = viewModel::clearCache,
                    onClearAll = viewModel::clearAllProfileData,
                    onDismiss = viewModel::dismissSheet,
                )
            }

            ActiveSheet.BOOKMARKS -> {
                BookmarksSheet(
                    bookmarks = state.bookmarks,
                    profiles = state.profiles,
                    onOpenBookmark = { bm -> viewModel.openUrlInActiveOrNewTab(bm.url, bm.profileId) },
                    onDeleteBookmark = viewModel::deleteBookmark,
                    onDismiss = viewModel::dismissSheet,
                )
            }

            ActiveSheet.HISTORY -> {
                HistorySheet(
                    history = state.history,
                    profiles = state.profiles,
                    onOpenHistory = { h -> viewModel.openUrlInActiveOrNewTab(h.url, h.profileId) },
                    onDeleteHistory = viewModel::deleteHistoryItem,
                    onClearAll = { viewModel.clearHistory(null) },
                    onDismiss = viewModel::dismissSheet,
                )
            }

            ActiveSheet.SITE_INFO -> {
                SiteInfoSheet(
                    url = currentUrl,
                    blockedCount = activeRuntime?.blockedCount ?: 0,
                    activeProfile = activeProfile,
                    profileGradient = activeGradient,
                    supportsMultiProfile = state.supportsMultiProfile,
                    onClearCookies = { activeProfile?.let(viewModel::clearCookies) },
                    onClearCache = { activeProfile?.let(viewModel::clearCache) },
                    onAssignProfile = {
                        val id = activeTab?.id
                        if (id != null) viewModel.openAssignProfileSheet(id)
                        else viewModel.openSheet(ActiveSheet.PROFILES)
                    },
                    onDismiss = viewModel::dismissSheet,
                )
            }

            ActiveSheet.NONE -> Unit
        }
    }
}
