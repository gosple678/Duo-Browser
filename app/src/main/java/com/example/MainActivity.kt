package com.example

import android.app.DownloadManager
import android.content.Context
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.ActiveSheet
import com.example.browser.BrowserViewModel
import com.example.browser.SplitPane
import com.example.browser.TabRuntimeState
import com.example.browser.UrlUtils
import com.example.data.DownloadEntity
import com.example.data.ProfileEntity
import com.example.data.QuickDialEntity
import com.example.data.RefreshMode
import com.example.data.TabEntity
import com.example.data.ToolbarStyle
import com.example.ui.AddQuickDialSheet
import com.example.ui.BookmarksSheet
import com.example.ui.BrowserBottomDeck
import com.example.ui.BrowserStatusStrip
import com.example.ui.BrowserTopFloatDeck
import com.example.ui.DownloadsSheet
import com.example.ui.HistorySheet
import com.example.ui.LockedProfileGate
import com.example.ui.NewTabHome
import com.example.ui.PinPadSheet
import com.example.ui.ProfileEditorSheet
import com.example.ui.ProfileIcons
import com.example.ui.ProfilePickerSheet
import com.example.ui.ReaderOverlay
import com.example.ui.SiteInfoSheet
import com.example.ui.ToolsAndSettingsSheet
import com.example.ui.TopOmniboxBar
import com.example.ui.UnifiedTabsSheet
import com.example.ui.theme.DuoBrowserTheme
import com.example.ui.theme.ProfileGradient
import com.example.ui.theme.ProfileGradients
import kotlinx.coroutines.launch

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
                onOpenDownload = { item -> openDownloadItem(item) },
            )
        }
    }

    private fun openDownloadItem(item: DownloadEntity) {
        val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val uri = runCatching { dm.getUriForDownloadedFile(item.downloadManagerId) }.getOrNull()
        val intent = if (uri != null) {
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, item.mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)
        }
        runCatching { startActivity(intent) }.onFailure {
            runCatching { startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)) }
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
    onOpenDownload: (DownloadEntity) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val fullscreenPair by viewModel.fullscreenView.collectAsStateWithLifecycle()
    val isScrollHidden by viewModel.isScrollHidden.collectAsStateWithLifecycle()
    val isActiveAtTop by viewModel.isActiveAtTop.collectAsStateWithLifecycle()
    val manualCollapsed by viewModel.manualToolbarCollapsed.collectAsStateWithLifecycle()

    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        pendingFileCallback?.onReceiveValue(uris.toTypedArray())
        pendingFileCallback = null
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.exportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    Toast.makeText(context, R.string.label_export, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { raw ->
                viewModel.importBackupJson(raw)
            }
        }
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

    val defaultGradient = ProfileGradients.fromArgb(
        ProfileGradients.DEFAULT_START_ARGB,
        ProfileGradients.DEFAULT_END_ARGB,
    )

    val focusedProfile = state.focusedProfile
    val focusedGradient = remember(
        focusedProfile?.id,
        focusedProfile?.startColorArgb,
        focusedProfile?.endColorArgb,
        focusedProfile?.gradientIndex,
    ) {
        focusedProfile?.resolveGradient()
    } ?: defaultGradient

    val primaryProfile = state.activeProfile
    val primaryGradient = remember(
        primaryProfile?.id,
        primaryProfile?.startColorArgb,
        primaryProfile?.endColorArgb,
        primaryProfile?.gradientIndex,
    ) {
        primaryProfile?.resolveGradient()
    } ?: defaultGradient

    val secondaryProfile = state.secondaryProfile
    val secondaryGradient = remember(
        secondaryProfile?.id,
        secondaryProfile?.startColorArgb,
        secondaryProfile?.endColorArgb,
        secondaryProfile?.gradientIndex,
    ) {
        secondaryProfile?.resolveGradient()
    } ?: defaultGradient

    val focusedTab = state.focusedTab
    val focusedRuntime = focusedTab?.let { state.runtimeStates[it.id] }
    val currentUrl = focusedRuntime?.url?.ifBlank { focusedTab.url } ?: focusedTab?.url.orEmpty()
    val currentTitle = focusedRuntime?.title?.ifBlank { focusedTab?.title.orEmpty() } ?: focusedTab?.title.orEmpty()
    val isLoading = focusedRuntime?.isLoading ?: false
    val progress = focusedRuntime?.progress ?: 0
    val canGoBack = focusedRuntime?.canGoBack ?: false
    val canGoForward = focusedRuntime?.canGoForward ?: false

    val isWebPage = currentUrl.isNotBlank()
    val shouldShowToolbar = when {
        state.findInPageOpen -> true
        !isWebPage || state.inSplitMode -> true
        manualCollapsed -> false
        state.settings.autoHideToolbar && isScrollHidden -> false
        else -> true
    }

    DuoBrowserTheme(
        themeMode = state.settings.themeMode,
        accentColor = focusedGradient.accent,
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

        BackHandler(enabled = state.activeSheet == ActiveSheet.NONE && state.readerArticle == null && canGoBack) {
            viewModel.goBack()
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (state.settings.toolbarStyle == ToolbarStyle.TOP_BAR) {
                        TopOmniboxBar(
                            currentUrl = currentUrl,
                            isLoading = isLoading,
                            progress = progress,
                            isBookmarked = state.isBookmarked,
                            compactMode = state.settings.compactOmnibox,
                            gesturesEnabled = state.settings.toolbarGesturesEnabled,
                            activeProfile = focusedProfile,
                            profileGradient = focusedGradient,
                            findOpen = state.findInPageOpen,
                            findCurrent = focusedRuntime?.findCurrent ?: 0,
                            findTotal = focusedRuntime?.findTotal ?: 0,
                            tabs = state.tabs,
                            bookmarks = state.bookmarks,
                            history = state.history,
                            profiles = state.profiles,
                            activeTabId = focusedTab?.id ?: -1L,
                            onSubmitUrl = viewModel::submitOmnibox,
                            onOpenSuggestion = viewModel::openSuggestion,
                            onReloadOrStop = viewModel::reloadOrStop,
                            onToggleBookmark = viewModel::toggleBookmark,
                            onOpenSiteInfo = { viewModel.openSheet(ActiveSheet.SITE_INFO) },
                            onSwipeTab = viewModel::switchAdjacentTab,
                            onSwipeOpenTabs = { viewModel.openSheet(ActiveSheet.TABS) },
                            onFindQuery = viewModel::findInPage,
                            onFindNext = viewModel::findNext,
                            onCloseFind = { viewModel.toggleFindInPage(false) },
                        )
                    } else {
                        BrowserStatusStrip(
                            isLoading = isLoading,
                            progress = progress,
                            profileGradient = focusedGradient,
                            findOpen = state.findInPageOpen,
                            findCurrent = focusedRuntime?.findCurrent ?: 0,
                            findTotal = focusedRuntime?.findTotal ?: 0,
                            onFindQuery = viewModel::findInPage,
                            onFindNext = viewModel::findNext,
                            onCloseFind = { viewModel.toggleFindInPage(false) },
                        )
                    }

                    // Single or Dual Split-Screen Stage
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        val wideLayout = maxWidth >= 600.dp
                        val primaryTab = state.activeTab
                        val secondaryTab = state.secondaryTab

                        if (state.inSplitMode && primaryTab != null && primaryProfile != null &&
                            secondaryTab != null && secondaryProfile != null
                        ) {
                            if (wideLayout) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    SplitPaneHost(
                                        tab = primaryTab,
                                        profile = primaryProfile,
                                        gradient = primaryGradient,
                                        runtime = state.runtimeStates[primaryTab.id],
                                        isFocused = state.focusedPane == SplitPane.PRIMARY,
                                        isLockedGate = state.isProfileGateRequired(primaryProfile),
                                        quickDialsEnabled = state.settings.quickDialsEnabled,
                                        quickDials = state.quickDials.filter { it.profileId == primaryProfile.id },
                                        refreshMode = state.settings.refreshMode,
                                        isAtTop = isActiveAtTop,
                                        isSecondary = false,
                                        onFocusPane = { viewModel.setFocusedPane(SplitPane.PRIMARY) },
                                        onExitSplit = viewModel::exitSplitMode,
                                        onUnlock = { viewModel.requestUnlockProfile(primaryProfile.id) },
                                        onSubmitQuery = { q ->
                                            viewModel.setFocusedPane(SplitPane.PRIMARY)
                                            viewModel.submitOmnibox(q)
                                        },
                                        onAssignProfile = { viewModel.openAssignProfileSheet(primaryTab.id) },
                                        onOpenQuickDial = { url ->
                                            viewModel.setFocusedPane(SplitPane.PRIMARY)
                                            viewModel.openUrlInActiveOrNewTab(url, primaryProfile.id)
                                        },
                                        onAddQuickDial = {
                                            viewModel.setFocusedPane(SplitPane.PRIMARY)
                                            viewModel.openSheet(ActiveSheet.ADD_QUICK_DIAL)
                                        },
                                        onDeleteQuickDial = viewModel::deleteQuickDial,
                                        onReload = {
                                            viewModel.setFocusedPane(SplitPane.PRIMARY)
                                            viewModel.reloadOrStop()
                                        },
                                        getOrCreateWebView = viewModel::getOrCreateWebView,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .fillMaxHeight()
                                            .background(MaterialTheme.colorScheme.outlineVariant),
                                    )
                                    SplitPaneHost(
                                        tab = secondaryTab,
                                        profile = secondaryProfile,
                                        gradient = secondaryGradient,
                                        runtime = state.runtimeStates[secondaryTab.id],
                                        isFocused = state.focusedPane == SplitPane.SECONDARY,
                                        isLockedGate = state.isProfileGateRequired(secondaryProfile),
                                        quickDialsEnabled = state.settings.quickDialsEnabled,
                                        quickDials = state.quickDials.filter { it.profileId == secondaryProfile.id },
                                        refreshMode = state.settings.refreshMode,
                                        isAtTop = isActiveAtTop,
                                        isSecondary = true,
                                        onFocusPane = { viewModel.setFocusedPane(SplitPane.SECONDARY) },
                                        onExitSplit = viewModel::exitSplitMode,
                                        onUnlock = { viewModel.requestUnlockProfile(secondaryProfile.id) },
                                        onSubmitQuery = { q ->
                                            viewModel.setFocusedPane(SplitPane.SECONDARY)
                                            viewModel.submitOmnibox(q)
                                        },
                                        onAssignProfile = { viewModel.openAssignProfileSheet(secondaryTab.id) },
                                        onOpenQuickDial = { url ->
                                            viewModel.setFocusedPane(SplitPane.SECONDARY)
                                            viewModel.openUrlInActiveOrNewTab(url, secondaryProfile.id)
                                        },
                                        onAddQuickDial = {
                                            viewModel.setFocusedPane(SplitPane.SECONDARY)
                                            viewModel.openSheet(ActiveSheet.ADD_QUICK_DIAL)
                                        },
                                        onDeleteQuickDial = viewModel::deleteQuickDial,
                                        onReload = {
                                            viewModel.setFocusedPane(SplitPane.SECONDARY)
                                            viewModel.reloadOrStop()
                                        },
                                        getOrCreateWebView = viewModel::getOrCreateWebView,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                    )
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    SplitPaneHost(
                                        tab = primaryTab,
                                        profile = primaryProfile,
                                        gradient = primaryGradient,
                                        runtime = state.runtimeStates[primaryTab.id],
                                        isFocused = state.focusedPane == SplitPane.PRIMARY,
                                        isLockedGate = state.isProfileGateRequired(primaryProfile),
                                        quickDialsEnabled = state.settings.quickDialsEnabled,
                                        quickDials = state.quickDials.filter { it.profileId == primaryProfile.id },
                                        refreshMode = state.settings.refreshMode,
                                        isAtTop = isActiveAtTop,
                                        isSecondary = false,
                                        onFocusPane = { viewModel.setFocusedPane(SplitPane.PRIMARY) },
                                        onExitSplit = viewModel::exitSplitMode,
                                        onUnlock = { viewModel.requestUnlockProfile(primaryProfile.id) },
                                        onSubmitQuery = { q ->
                                            viewModel.setFocusedPane(SplitPane.PRIMARY)
                                            viewModel.submitOmnibox(q)
                                        },
                                        onAssignProfile = { viewModel.openAssignProfileSheet(primaryTab.id) },
                                        onOpenQuickDial = { url ->
                                            viewModel.setFocusedPane(SplitPane.PRIMARY)
                                            viewModel.openUrlInActiveOrNewTab(url, primaryProfile.id)
                                        },
                                        onAddQuickDial = {
                                            viewModel.setFocusedPane(SplitPane.PRIMARY)
                                            viewModel.openSheet(ActiveSheet.ADD_QUICK_DIAL)
                                        },
                                        onDeleteQuickDial = viewModel::deleteQuickDial,
                                        onReload = {
                                            viewModel.setFocusedPane(SplitPane.PRIMARY)
                                            viewModel.reloadOrStop()
                                        },
                                        getOrCreateWebView = viewModel::getOrCreateWebView,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .height(2.dp)
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.outlineVariant),
                                    )
                                    SplitPaneHost(
                                        tab = secondaryTab,
                                        profile = secondaryProfile,
                                        gradient = secondaryGradient,
                                        runtime = state.runtimeStates[secondaryTab.id],
                                        isFocused = state.focusedPane == SplitPane.SECONDARY,
                                        isLockedGate = state.isProfileGateRequired(secondaryProfile),
                                        quickDialsEnabled = state.settings.quickDialsEnabled,
                                        quickDials = state.quickDials.filter { it.profileId == secondaryProfile.id },
                                        refreshMode = state.settings.refreshMode,
                                        isAtTop = isActiveAtTop,
                                        isSecondary = true,
                                        onFocusPane = { viewModel.setFocusedPane(SplitPane.SECONDARY) },
                                        onExitSplit = viewModel::exitSplitMode,
                                        onUnlock = { viewModel.requestUnlockProfile(secondaryProfile.id) },
                                        onSubmitQuery = { q ->
                                            viewModel.setFocusedPane(SplitPane.SECONDARY)
                                            viewModel.submitOmnibox(q)
                                        },
                                        onAssignProfile = { viewModel.openAssignProfileSheet(secondaryTab.id) },
                                        onOpenQuickDial = { url ->
                                            viewModel.setFocusedPane(SplitPane.SECONDARY)
                                            viewModel.openUrlInActiveOrNewTab(url, secondaryProfile.id)
                                        },
                                        onAddQuickDial = {
                                            viewModel.setFocusedPane(SplitPane.SECONDARY)
                                            viewModel.openSheet(ActiveSheet.ADD_QUICK_DIAL)
                                        },
                                        onDeleteQuickDial = viewModel::deleteQuickDial,
                                        onReload = {
                                            viewModel.setFocusedPane(SplitPane.SECONDARY)
                                            viewModel.reloadOrStop()
                                        },
                                        getOrCreateWebView = viewModel::getOrCreateWebView,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                    )
                                }
                            }
                        } else if (primaryTab != null && primaryProfile != null) {
                            SinglePaneContent(
                                tab = primaryTab,
                                profile = primaryProfile,
                                gradient = primaryGradient,
                                runtime = state.runtimeStates[primaryTab.id],
                                isLockedGate = state.isProfileGateRequired(primaryProfile),
                                quickDialsEnabled = state.settings.quickDialsEnabled,
                                quickDials = state.quickDials.filter { it.profileId == primaryProfile.id },
                                refreshMode = state.settings.refreshMode,
                                isAtTop = isActiveAtTop,
                                onUnlock = { viewModel.requestUnlockProfile(primaryProfile.id) },
                                onSubmitQuery = viewModel::submitOmnibox,
                                onAssignProfile = { viewModel.openAssignProfileSheet(primaryTab.id) },
                                onOpenQuickDial = { url -> viewModel.openUrlInActiveOrNewTab(url, primaryProfile.id) },
                                onAddQuickDial = { viewModel.openSheet(ActiveSheet.ADD_QUICK_DIAL) },
                                onDeleteQuickDial = viewModel::deleteQuickDial,
                                onReload = viewModel::reloadOrStop,
                                getOrCreateWebView = viewModel::getOrCreateWebView,
                            )
                        }
                    }

                    val isDockedBottomStyle = state.settings.toolbarStyle == ToolbarStyle.BOTTOM_BAR ||
                        state.settings.toolbarStyle == ToolbarStyle.TOP_BAR

                    if (isDockedBottomStyle && shouldShowToolbar) {
                        BrowserBottomDeck(
                            toolbarStyle = state.settings.toolbarStyle,
                            visible = true,
                            currentUrl = currentUrl,
                            isLoading = isLoading,
                            progress = progress,
                            isBookmarked = state.isBookmarked,
                            compactMode = state.settings.compactOmnibox,
                            gesturesEnabled = state.settings.toolbarGesturesEnabled,
                            canGoBack = canGoBack,
                            canGoForward = canGoForward,
                            tabCount = state.tabs.size,
                            activeProfile = focusedProfile,
                            profileGradient = focusedGradient,
                            tabs = state.tabs,
                            bookmarks = state.bookmarks,
                            history = state.history,
                            profiles = state.profiles,
                            activeTabId = focusedTab?.id ?: -1L,
                            onSubmitUrl = viewModel::submitOmnibox,
                            onOpenSuggestion = viewModel::openSuggestion,
                            onReloadOrStop = viewModel::reloadOrStop,
                            onToggleBookmark = viewModel::toggleBookmark,
                            onOpenSiteInfo = { viewModel.openSheet(ActiveSheet.SITE_INFO) },
                            onBack = viewModel::goBack,
                            onForward = viewModel::goForward,
                            onHome = viewModel::navigateHome,
                            onOpenTabs = { viewModel.openSheet(ActiveSheet.TABS) },
                            onOpenProfilePicker = {
                                val tabId = focusedTab?.id
                                if (tabId != null) viewModel.openAssignProfileSheet(tabId)
                                else viewModel.openSheet(ActiveSheet.PROFILES)
                            },
                            onOpenSettings = { viewModel.openSheet(ActiveSheet.SETTINGS) },
                            onSwipeTab = viewModel::switchAdjacentTab,
                            onCollapseToolbar = { viewModel.setManualToolbarCollapsed(true) },
                            onExpandToolbar = { viewModel.setManualToolbarCollapsed(false) },
                        )
                    }
                }

                if (state.settings.toolbarStyle == ToolbarStyle.FLOAT_TOP) {
                    BrowserTopFloatDeck(
                        visible = shouldShowToolbar,
                        currentUrl = currentUrl,
                        isLoading = isLoading,
                        progress = progress,
                        isBookmarked = state.isBookmarked,
                        compactMode = state.settings.compactOmnibox,
                        gesturesEnabled = state.settings.toolbarGesturesEnabled,
                        canGoBack = canGoBack,
                        tabCount = state.tabs.size,
                        activeProfile = focusedProfile,
                        profileGradient = focusedGradient,
                        tabs = state.tabs,
                        bookmarks = state.bookmarks,
                        history = state.history,
                        profiles = state.profiles,
                        activeTabId = focusedTab?.id ?: -1L,
                        onSubmitUrl = viewModel::submitOmnibox,
                        onOpenSuggestion = viewModel::openSuggestion,
                        onReloadOrStop = viewModel::reloadOrStop,
                        onToggleBookmark = viewModel::toggleBookmark,
                        onOpenSiteInfo = { viewModel.openSheet(ActiveSheet.SITE_INFO) },
                        onBack = viewModel::goBack,
                        onOpenTabs = { viewModel.openSheet(ActiveSheet.TABS) },
                        onOpenSettings = { viewModel.openSheet(ActiveSheet.SETTINGS) },
                        onSwipeTab = viewModel::switchAdjacentTab,
                        onCollapseToolbar = { viewModel.setManualToolbarCollapsed(true) },
                        onExpandToolbar = { viewModel.setManualToolbarCollapsed(false) },
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                } else if (state.settings.toolbarStyle == ToolbarStyle.FLOAT_DOWN || !shouldShowToolbar) {
                    BrowserBottomDeck(
                        toolbarStyle = state.settings.toolbarStyle,
                        visible = shouldShowToolbar,
                        currentUrl = currentUrl,
                        isLoading = isLoading,
                        progress = progress,
                        isBookmarked = state.isBookmarked,
                        compactMode = state.settings.compactOmnibox,
                        gesturesEnabled = state.settings.toolbarGesturesEnabled,
                        canGoBack = canGoBack,
                        canGoForward = canGoForward,
                        tabCount = state.tabs.size,
                        activeProfile = focusedProfile,
                        profileGradient = focusedGradient,
                        tabs = state.tabs,
                        bookmarks = state.bookmarks,
                        history = state.history,
                        profiles = state.profiles,
                        activeTabId = focusedTab?.id ?: -1L,
                        onSubmitUrl = viewModel::submitOmnibox,
                        onOpenSuggestion = viewModel::openSuggestion,
                        onReloadOrStop = viewModel::reloadOrStop,
                        onToggleBookmark = viewModel::toggleBookmark,
                        onOpenSiteInfo = { viewModel.openSheet(ActiveSheet.SITE_INFO) },
                        onBack = viewModel::goBack,
                        onForward = viewModel::goForward,
                        onHome = viewModel::navigateHome,
                        onOpenTabs = { viewModel.openSheet(ActiveSheet.TABS) },
                        onOpenProfilePicker = {
                            val tabId = focusedTab?.id
                            if (tabId != null) viewModel.openAssignProfileSheet(tabId)
                            else viewModel.openSheet(ActiveSheet.PROFILES)
                        },
                        onOpenSettings = { viewModel.openSheet(ActiveSheet.SETTINGS) },
                        onSwipeTab = viewModel::switchAdjacentTab,
                        onCollapseToolbar = { viewModel.setManualToolbarCollapsed(true) },
                        onExpandToolbar = { viewModel.setManualToolbarCollapsed(false) },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }

                // Reader Mode full-screen M3 overlay
                state.readerArticle?.let { article ->
                    ReaderOverlay(
                        article = article,
                        paperMode = state.settings.readerPaperMode,
                        fontSizeSp = state.settings.readerFontSizeSp,
                        profileGradient = focusedGradient,
                        onSetPaperMode = viewModel::setReaderPaperMode,
                        onSetFontSizeSp = viewModel::setReaderFontSizeSp,
                        onClose = viewModel::closeReaderMode,
                    )
                }
            }
        }

        // Modal Sheets
        when (state.activeSheet) {
            ActiveSheet.TABS -> {
                UnifiedTabsSheet(
                    tabs = state.tabs,
                    profiles = state.profiles,
                    activeTabId = state.activeTab?.id ?: -1L,
                    secondarySplitTabId = state.secondaryTab?.id,
                    selectedFilterProfileId = state.tabProfileFilterId,
                    runtimeStates = state.runtimeStates,
                    onSelectFilter = viewModel::setTabFilter,
                    onSelectTab = viewModel::selectTab,
                    onNewTab = viewModel::createNewTab,
                    onCloseTab = viewModel::closeTab,
                    onCloseAllTabs = viewModel::closeAllTabs,
                    onAssignProfileToTab = viewModel::openAssignProfileSheet,
                    onTogglePin = viewModel::toggleTabPinned,
                    onSplitWithTab = viewModel::enterSplitMode,
                    onDismiss = viewModel::dismissSheet,
                )
            }

            ActiveSheet.PROFILES -> {
                val targetTabId = state.assigningTabId ?: focusedTab?.id
                val targetTabProfileId = targetTabId
                    ?.let { id -> state.tabs.firstOrNull { it.id == id }?.profileId }
                    ?: focusedProfile?.id
                ProfilePickerSheet(
                    profiles = state.profiles,
                    tabs = state.tabs,
                    activeProfileId = targetTabProfileId,
                    assigningTabId = state.assigningTabId,
                    supportsMultiProfile = state.supportsMultiProfile,
                    unlockedProfileIds = state.unlockedProfileIds,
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
                    onLockAllProfiles = viewModel::lockAllProfiles,
                    onSetPin = viewModel::openSetPinPrompt,
                    onDismiss = viewModel::dismissSheet,
                )
            }

            ActiveSheet.PROFILE_EDITOR -> {
                ProfileEditorSheet(
                    editingProfile = state.editingProfile,
                    canDelete = state.profiles.size > 1,
                    onBack = { viewModel.openSheet(ActiveSheet.PROFILES) },
                    onSave = { name, iconKey, startArgb, endArgb, js, cookies, thirdP, popups, tracker, desktop, darkWeb, zoom, isLocked, isEphemeral ->
                        viewModel.saveProfile(
                            existing = state.editingProfile,
                            name = name,
                            iconKey = iconKey,
                            startColorArgb = startArgb,
                            endColorArgb = endArgb,
                            javaScriptEnabled = js,
                            cookiesEnabled = cookies,
                            thirdPartyCookiesEnabled = thirdP,
                            blockPopups = popups,
                            trackerBlockEnabled = tracker,
                            desktopMode = desktop,
                            forceDarkWeb = darkWeb,
                            textZoom = zoom,
                            isLocked = isLocked,
                            isEphemeral = isEphemeral,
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
                    activeProfile = focusedProfile,
                    profileGradient = focusedGradient,
                    hasActiveUrl = isWebPage,
                    inSplitMode = state.inSplitMode,
                    hasLockedProfiles = state.profiles.any { it.isLocked },
                    onOpenBookmarks = { viewModel.openSheet(ActiveSheet.BOOKMARKS) },
                    onOpenHistory = { viewModel.openSheet(ActiveSheet.HISTORY) },
                    onOpenDownloads = { viewModel.openSheet(ActiveSheet.DOWNLOADS) },
                    onOpenProfiles = { viewModel.openSheet(ActiveSheet.PROFILES) },
                    onOpenReader = viewModel::openReaderMode,
                    onToggleSplit = {
                        viewModel.dismissSheet()
                        if (state.inSplitMode) {
                            viewModel.exitSplitMode()
                        } else if (focusedTab != null) {
                            viewModel.enterSplitMode(focusedTab.id)
                        }
                    },
                    onLockAllProfiles = {
                        viewModel.dismissSheet()
                        viewModel.lockAllProfiles()
                    },
                    onOpenFindInPage = {
                        viewModel.dismissSheet()
                        viewModel.toggleFindInPage(true)
                    },
                    onSharePage = {
                        viewModel.dismissSheet()
                        if (isWebPage) onShareUrl(currentUrl, currentTitle)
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
                    onSetToolbarStyle = viewModel::setToolbarStyle,
                    onSetAutoHideToolbar = viewModel::setAutoHideToolbar,
                    onSetToolbarGesturesEnabled = viewModel::setToolbarGesturesEnabled,
                    onSetRefreshMode = viewModel::setRefreshMode,
                    onSetQuickDialsEnabled = viewModel::setQuickDialsEnabled,
                    onSetClearTabsOnExit = viewModel::setClearTabsOnExit,
                    onExportBackup = {
                        viewModel.dismissSheet()
                        exportBackupLauncher.launch("duo_browser_backup.json")
                    },
                    onImportBackup = {
                        viewModel.dismissSheet()
                        importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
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

            ActiveSheet.DOWNLOADS -> {
                DownloadsSheet(
                    downloads = state.downloads,
                    profiles = state.profiles,
                    onOpenDownload = onOpenDownload,
                    onDeleteDownload = viewModel::deleteDownload,
                    onClearAll = viewModel::clearDownloads,
                    onDismiss = viewModel::dismissSheet,
                )
            }

            ActiveSheet.SITE_INFO -> {
                SiteInfoSheet(
                    url = currentUrl,
                    blockedCount = focusedRuntime?.blockedCount ?: 0,
                    activeProfile = focusedProfile,
                    profileGradient = focusedGradient,
                    supportsMultiProfile = state.supportsMultiProfile,
                    onClearCookies = { focusedProfile?.let(viewModel::clearCookies) },
                    onClearCache = { focusedProfile?.let(viewModel::clearCache) },
                    onAssignProfile = {
                        val id = focusedTab?.id
                        if (id != null) viewModel.openAssignProfileSheet(id)
                        else viewModel.openSheet(ActiveSheet.PROFILES)
                    },
                    onDismiss = viewModel::dismissSheet,
                )
            }

            ActiveSheet.PIN_PROMPT -> {
                val challenge = state.pinChallenge
                if (challenge != null) {
                    PinPadSheet(
                        challenge = challenge,
                        profileGradient = focusedGradient,
                        onSubmitPin = viewModel::submitPin,
                        onDismiss = viewModel::cancelPinPrompt,
                    )
                }
            }

            ActiveSheet.ADD_QUICK_DIAL -> {
                AddQuickDialSheet(
                    profileGradient = focusedGradient,
                    onSave = viewModel::addQuickDial,
                    onDismiss = viewModel::dismissSheet,
                )
            }

            ActiveSheet.NONE -> Unit
        }
    }
}

@Composable
private fun SplitPaneHost(
    tab: TabEntity,
    profile: ProfileEntity,
    gradient: ProfileGradient,
    runtime: TabRuntimeState?,
    isFocused: Boolean,
    isLockedGate: Boolean,
    quickDialsEnabled: Boolean,
    quickDials: List<QuickDialEntity>,
    refreshMode: RefreshMode,
    isAtTop: Boolean,
    isSecondary: Boolean,
    onFocusPane: () -> Unit,
    onExitSplit: () -> Unit,
    onUnlock: () -> Unit,
    onSubmitQuery: (String) -> Unit,
    onAssignProfile: () -> Unit,
    onOpenQuickDial: (String) -> Unit,
    onAddQuickDial: () -> Unit,
    onDeleteQuickDial: (Long) -> Unit,
    onReload: () -> Unit,
    getOrCreateWebView: (Context, TabEntity, ProfileEntity) -> WebView,
    modifier: Modifier = Modifier,
) {
    val paneUrl = runtime?.url?.ifBlank { tab.url } ?: tab.url
    val borderColor = if (isFocused) gradient.accent else MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = modifier
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = borderColor,
            ),
    ) {
        // Compact tap-to-focus pane bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(
                    if (isFocused) MaterialTheme.colorScheme.surfaceContainerHigh
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                )
                .clickable(onClick = onFocusPane)
                .padding(start = 10.dp, end = 2.dp)
                .testTag(if (isSecondary) "split_pane_secondary_bar" else "split_pane_primary_bar"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = ProfileIcons.resolve(profile.iconKey),
                    contentDescription = null,
                    tint = gradient.accent,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = gradient.accent,
                    maxLines = 1,
                )
                Text(
                    text = UrlUtils.extractHost(paneUrl).ifBlank { stringResource(R.string.label_new_tab) },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isSecondary) {
                IconButton(
                    onClick = onExitSplit,
                    modifier = Modifier.testTag("split_exit_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.label_exit_split),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            SinglePaneContent(
                tab = tab,
                profile = profile,
                gradient = gradient,
                runtime = runtime,
                isLockedGate = isLockedGate,
                quickDialsEnabled = quickDialsEnabled,
                quickDials = quickDials,
                refreshMode = refreshMode,
                isAtTop = isAtTop,
                onUnlock = onUnlock,
                onSubmitQuery = onSubmitQuery,
                onAssignProfile = onAssignProfile,
                onOpenQuickDial = onOpenQuickDial,
                onAddQuickDial = onAddQuickDial,
                onDeleteQuickDial = onDeleteQuickDial,
                onReload = onReload,
                getOrCreateWebView = getOrCreateWebView,
            )
        }
    }
}

@Composable
private fun SinglePaneContent(
    tab: TabEntity,
    profile: ProfileEntity,
    gradient: ProfileGradient,
    runtime: TabRuntimeState?,
    isLockedGate: Boolean,
    quickDialsEnabled: Boolean,
    quickDials: List<QuickDialEntity>,
    refreshMode: RefreshMode,
    isAtTop: Boolean,
    onUnlock: () -> Unit,
    onSubmitQuery: (String) -> Unit,
    onAssignProfile: () -> Unit,
    onOpenQuickDial: (String) -> Unit,
    onAddQuickDial: () -> Unit,
    onDeleteQuickDial: (Long) -> Unit,
    onReload: () -> Unit,
    getOrCreateWebView: (Context, TabEntity, ProfileEntity) -> WebView,
) {
    val currentUrl = runtime?.url?.ifBlank { tab.url } ?: tab.url
    val isLoading = runtime?.isLoading ?: false
    val progress = runtime?.progress ?: 0

    when {
        isLockedGate -> {
            LockedProfileGate(
                profile = profile,
                profileGradient = gradient,
                onUnlockClick = onUnlock,
            )
        }

        currentUrl.isBlank() -> {
            NewTabHome(
                activeProfile = profile,
                profileGradient = gradient,
                quickDialsEnabled = quickDialsEnabled,
                quickDials = quickDials,
                onSubmitQuery = onSubmitQuery,
                onAssignProfileClick = onAssignProfile,
                onOpenQuickDial = onOpenQuickDial,
                onAddQuickDial = onAddQuickDial,
                onDeleteQuickDial = onDeleteQuickDial,
            )
        }

        else -> {
            WebViewStage(
                tab = tab,
                profile = profile,
                refreshMode = refreshMode,
                isRefreshing = isLoading && progress < 35,
                isAtTop = isAtTop,
                onReload = onReload,
                getOrCreateWebView = getOrCreateWebView,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WebViewStage(
    tab: TabEntity,
    profile: ProfileEntity,
    refreshMode: RefreshMode,
    isRefreshing: Boolean,
    isAtTop: Boolean,
    onReload: () -> Unit,
    getOrCreateWebView: (Context, TabEntity, ProfileEntity) -> WebView,
) {
    val hostContent: @Composable () -> Unit = {
        key(tab.id, profile.id) {
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        val webView = getOrCreateWebView(ctx, tab, profile)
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
                    val webView = getOrCreateWebView(container.context, tab, profile)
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

    if (refreshMode == RefreshMode.PULL_AT_TOP) {
        val pullState = rememberPullToRefreshState()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pullToRefresh(
                    isRefreshing = isRefreshing,
                    state = pullState,
                    enabled = isAtTop,
                    onRefresh = onReload,
                ),
        ) {
            hostContent()
            PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    } else {
        hostContent()
    }
}
