package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPasteGo
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.browser.OmniboxSuggestion
import com.example.browser.OmniboxSuggestionBuilder
import com.example.browser.SuggestionType
import com.example.browser.UrlUtils
import com.example.data.BookmarkEntity
import com.example.data.HistoryEntity
import com.example.data.ProfileEntity
import com.example.data.TabEntity
import com.example.data.ToolbarStyle
import com.example.ui.theme.ProfileGradient
import com.example.ui.theme.ProfileGradients
import kotlin.math.abs

@Composable
fun BrowserStatusStrip(
    isLoading: Boolean,
    progress: Int,
    profileGradient: ProfileGradient,
    findOpen: Boolean,
    findCurrent: Int,
    findTotal: Int,
    onFindQuery: (String) -> Unit,
    onFindNext: (Boolean) -> Unit,
    onCloseFind: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding(),
    ) {
        if (isLoading) {
            LinearProgressIndicator(
                progress = { (progress.coerceIn(5, 100)) / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = profileGradient.accent,
                trackColor = MaterialTheme.colorScheme.surfaceContainer,
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(profileGradient.horizontalBrush()),
            )
        }

        AnimatedVisibility(
            visible = findOpen,
            enter = expandVertically(tween(180)),
            exit = shrinkVertically(tween(180)),
        ) {
            FindInPageBar(
                findCurrent = findCurrent,
                findTotal = findTotal,
                accentBrush = profileGradient.horizontalBrush(),
                onQueryChange = onFindQuery,
                onNext = onFindNext,
                onClose = onCloseFind,
            )
        }
    }
}

@Composable
fun TopOmniboxBar(
    currentUrl: String,
    isLoading: Boolean,
    progress: Int,
    isBookmarked: Boolean,
    compactMode: Boolean,
    gesturesEnabled: Boolean,
    activeProfile: ProfileEntity?,
    profileGradient: ProfileGradient,
    findOpen: Boolean,
    findCurrent: Int,
    findTotal: Int,
    tabs: List<TabEntity>,
    bookmarks: List<BookmarkEntity>,
    history: List<HistoryEntity>,
    profiles: List<ProfileEntity>,
    activeTabId: Long,
    onSubmitUrl: (String) -> Unit,
    onOpenSuggestion: (OmniboxSuggestion) -> Unit,
    onReloadOrStop: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenSiteInfo: () -> Unit,
    onSwipeTab: (Int) -> Unit,
    onSwipeOpenTabs: () -> Unit,
    onFindQuery: (String) -> Unit,
    onFindNext: (Boolean) -> Unit,
    onCloseFind: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val verticalPadding = if (compactMode) 4.dp else 8.dp
    val pillHeight = if (compactMode) 42.dp else 48.dp
    var omniboxFocused by remember { mutableStateOf(false) }
    var liveQuery by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = verticalPadding),
            ) {
                BrowserOmniboxPill(
                    currentUrl = currentUrl,
                    isLoading = isLoading,
                    isBookmarked = isBookmarked,
                    pillHeight = pillHeight,
                    compactActions = false,
                    gesturesEnabled = gesturesEnabled,
                    isBottomAnchored = false,
                    activeProfile = activeProfile,
                    profileGradient = profileGradient,
                    onFocusAndQueryChange = { focused, q ->
                        omniboxFocused = focused
                        liveQuery = q
                    },
                    onSubmitUrl = onSubmitUrl,
                    onReloadOrStop = onReloadOrStop,
                    onToggleBookmark = onToggleBookmark,
                    onOpenSiteInfo = onOpenSiteInfo,
                    onSwipeTab = onSwipeTab,
                    onSwipeOpenTabs = onSwipeOpenTabs,
                    onSwipeCollapse = {},
                )
            }

            if (omniboxFocused) {
                OmniboxSuggestionsCard(
                    query = liveQuery,
                    tabs = tabs,
                    bookmarks = bookmarks,
                    history = history,
                    profiles = profiles,
                    activeTabId = activeTabId,
                    profileGradient = profileGradient,
                    onPasteAndGo = { pasted ->
                        onSubmitUrl(pasted)
                        focusManager.clearFocus()
                    },
                    onOpenSuggestion = { suggestion ->
                        onOpenSuggestion(suggestion)
                        focusManager.clearFocus()
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

            AnimatedVisibility(
                visible = findOpen,
                enter = expandVertically(tween(180)),
                exit = shrinkVertically(tween(180)),
            ) {
                FindInPageBar(
                    findCurrent = findCurrent,
                    findTotal = findTotal,
                    accentBrush = profileGradient.horizontalBrush(),
                    onQueryChange = onFindQuery,
                    onNext = onFindNext,
                    onClose = onCloseFind,
                )
            }

            if (isLoading) {
                LinearProgressIndicator(
                    progress = { (progress.coerceIn(5, 100)) / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = profileGradient.accent,
                    trackColor = MaterialTheme.colorScheme.surfaceContainer,
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(profileGradient.horizontalBrush()),
                )
            }
        }
    }
}

@Composable
fun BrowserTopFloatDeck(
    visible: Boolean,
    currentUrl: String,
    isLoading: Boolean,
    progress: Int,
    isBookmarked: Boolean,
    compactMode: Boolean,
    gesturesEnabled: Boolean,
    canGoBack: Boolean,
    tabCount: Int,
    activeProfile: ProfileEntity?,
    profileGradient: ProfileGradient,
    tabs: List<TabEntity>,
    bookmarks: List<BookmarkEntity>,
    history: List<HistoryEntity>,
    profiles: List<ProfileEntity>,
    activeTabId: Long,
    onSubmitUrl: (String) -> Unit,
    onOpenSuggestion: (OmniboxSuggestion) -> Unit,
    onReloadOrStop: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenSiteInfo: () -> Unit,
    onBack: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenSettings: () -> Unit,
    onSwipeTab: (Int) -> Unit,
    onCollapseToolbar: () -> Unit,
    onExpandToolbar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var omniboxFocused by remember { mutableStateOf(false) }
    var liveQuery by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(tween(200)) { -it } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(200)) { -it } + fadeOut(tween(150)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 12.dp,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = if (compactMode) 4.dp else 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            IconButton(
                                onClick = onBack,
                                enabled = canGoBack,
                                modifier = Modifier.testTag("top_float_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.label_back),
                                    tint = if (canGoBack) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                    },
                                )
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                BrowserOmniboxPill(
                                    currentUrl = currentUrl,
                                    isLoading = isLoading,
                                    isBookmarked = isBookmarked,
                                    pillHeight = if (compactMode) 40.dp else 44.dp,
                                    compactActions = true,
                                    gesturesEnabled = gesturesEnabled,
                                    isBottomAnchored = false,
                                    activeProfile = activeProfile,
                                    profileGradient = profileGradient,
                                    onFocusAndQueryChange = { focused, q ->
                                        omniboxFocused = focused
                                        liveQuery = q
                                    },
                                    onSubmitUrl = onSubmitUrl,
                                    onReloadOrStop = onReloadOrStop,
                                    onToggleBookmark = onToggleBookmark,
                                    onOpenSiteInfo = onOpenSiteInfo,
                                    onSwipeTab = onSwipeTab,
                                    onSwipeOpenTabs = onOpenTabs,
                                    onSwipeCollapse = onCollapseToolbar,
                                )
                            }

                            TabCountBadgeButton(
                                tabCount = tabCount,
                                profileGradient = profileGradient,
                                onClick = onOpenTabs,
                            )

                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("top_float_settings_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = stringResource(R.string.label_settings),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        if (isLoading) {
                            LinearProgressIndicator(
                                progress = { (progress.coerceIn(5, 100)) / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp),
                                color = profileGradient.accent,
                                trackColor = MaterialTheme.colorScheme.surfaceContainer,
                            )
                        }
                    }
                }

                if (omniboxFocused) {
                    OmniboxSuggestionsCard(
                        query = liveQuery,
                        tabs = tabs,
                        bookmarks = bookmarks,
                        history = history,
                        profiles = profiles,
                        activeTabId = activeTabId,
                        profileGradient = profileGradient,
                        onPasteAndGo = { pasted ->
                            onSubmitUrl(pasted)
                            focusManager.clearFocus()
                        },
                        onOpenSuggestion = { suggestion ->
                            onOpenSuggestion(suggestion)
                            focusManager.clearFocus()
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = !visible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(120)),
        ) {
            ToolbarRevealPill(
                activeProfile = activeProfile,
                profileGradient = profileGradient,
                isBottomAnchored = false,
                onClick = onExpandToolbar,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

@Composable
fun BrowserBottomDeck(
    toolbarStyle: ToolbarStyle,
    visible: Boolean,
    currentUrl: String,
    isLoading: Boolean,
    progress: Int,
    isBookmarked: Boolean,
    compactMode: Boolean,
    gesturesEnabled: Boolean,
    canGoBack: Boolean,
    canGoForward: Boolean,
    tabCount: Int,
    activeProfile: ProfileEntity?,
    profileGradient: ProfileGradient,
    tabs: List<TabEntity>,
    bookmarks: List<BookmarkEntity>,
    history: List<HistoryEntity>,
    profiles: List<ProfileEntity>,
    activeTabId: Long,
    onSubmitUrl: (String) -> Unit,
    onOpenSuggestion: (OmniboxSuggestion) -> Unit,
    onReloadOrStop: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenSiteInfo: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenProfilePicker: () -> Unit,
    onOpenSettings: () -> Unit,
    onSwipeTab: (Int) -> Unit,
    onCollapseToolbar: () -> Unit,
    onExpandToolbar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (toolbarStyle == ToolbarStyle.FLOAT_TOP) return

    var omniboxFocused by remember { mutableStateOf(false) }
    var liveQuery by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(tween(200)) { it } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(150)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (omniboxFocused && toolbarStyle != ToolbarStyle.TOP_BAR) {
                    OmniboxSuggestionsCard(
                        query = liveQuery,
                        tabs = tabs,
                        bookmarks = bookmarks,
                        history = history,
                        profiles = profiles,
                        activeTabId = activeTabId,
                        profileGradient = profileGradient,
                        onPasteAndGo = { pasted ->
                            onSubmitUrl(pasted)
                            focusManager.clearFocus()
                        },
                        onOpenSuggestion = { suggestion ->
                            onOpenSuggestion(suggestion)
                            focusManager.clearFocus()
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }

                when (toolbarStyle) {
                    ToolbarStyle.BOTTOM_BAR -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp,
                            shadowElevation = 10.dp,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding(),
                            ) {
                                if (isLoading) {
                                    LinearProgressIndicator(
                                        progress = { (progress.coerceIn(5, 100)) / 100f },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(2.5.dp),
                                        color = profileGradient.accent,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainer,
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(2.dp)
                                            .background(profileGradient.horizontalBrush()),
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = 10.dp,
                                            end = 10.dp,
                                            top = if (compactMode) 6.dp else 8.dp,
                                            bottom = 2.dp,
                                        ),
                                ) {
                                    BrowserOmniboxPill(
                                        currentUrl = currentUrl,
                                        isLoading = isLoading,
                                        isBookmarked = isBookmarked,
                                        pillHeight = if (compactMode) 42.dp else 46.dp,
                                        compactActions = false,
                                        gesturesEnabled = gesturesEnabled,
                                        isBottomAnchored = true,
                                        activeProfile = activeProfile,
                                        profileGradient = profileGradient,
                                        onFocusAndQueryChange = { focused, q ->
                                            omniboxFocused = focused
                                            liveQuery = q
                                        },
                                        onSubmitUrl = onSubmitUrl,
                                        onReloadOrStop = onReloadOrStop,
                                        onToggleBookmark = onToggleBookmark,
                                        onOpenSiteInfo = onOpenSiteInfo,
                                        onSwipeTab = onSwipeTab,
                                        onSwipeOpenTabs = onOpenTabs,
                                        onSwipeCollapse = onCollapseToolbar,
                                    )
                                }

                                NavigationActionRow(
                                    canGoBack = canGoBack,
                                    canGoForward = canGoForward,
                                    tabCount = tabCount,
                                    activeProfile = activeProfile,
                                    profileGradient = profileGradient,
                                    onBack = onBack,
                                    onForward = onForward,
                                    onHome = onHome,
                                    onOpenTabs = onOpenTabs,
                                    onOpenProfilePicker = onOpenProfilePicker,
                                    onOpenSettings = onOpenSettings,
                                )
                            }
                        }
                    }

                    ToolbarStyle.FLOAT_DOWN -> {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 6.dp,
                            shadowElevation = 12.dp,
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (isLoading) {
                                    LinearProgressIndicator(
                                        progress = { (progress.coerceIn(5, 100)) / 100f },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(2.dp),
                                        color = profileGradient.accent,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainer,
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = if (compactMode) 4.dp else 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    IconButton(
                                        onClick = onBack,
                                        enabled = canGoBack,
                                        modifier = Modifier.testTag("bottom_back_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = stringResource(R.string.label_back),
                                            tint = if (canGoBack) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                            },
                                        )
                                    }

                                    Box(modifier = Modifier.weight(1f)) {
                                        BrowserOmniboxPill(
                                            currentUrl = currentUrl,
                                            isLoading = isLoading,
                                            isBookmarked = isBookmarked,
                                            pillHeight = if (compactMode) 40.dp else 44.dp,
                                            compactActions = true,
                                            gesturesEnabled = gesturesEnabled,
                                            isBottomAnchored = true,
                                            activeProfile = activeProfile,
                                            profileGradient = profileGradient,
                                            onFocusAndQueryChange = { focused, q ->
                                                omniboxFocused = focused
                                                liveQuery = q
                                            },
                                            onSubmitUrl = onSubmitUrl,
                                            onReloadOrStop = onReloadOrStop,
                                            onToggleBookmark = onToggleBookmark,
                                            onOpenSiteInfo = onOpenSiteInfo,
                                            onSwipeTab = onSwipeTab,
                                            onSwipeOpenTabs = onOpenTabs,
                                            onSwipeCollapse = onCollapseToolbar,
                                        )
                                    }

                                    TabCountBadgeButton(
                                        tabCount = tabCount,
                                        profileGradient = profileGradient,
                                        onClick = onOpenTabs,
                                    )

                                    IconButton(
                                        onClick = onOpenSettings,
                                        modifier = Modifier.testTag("bottom_settings_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Tune,
                                            contentDescription = stringResource(R.string.label_settings),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ToolbarStyle.TOP_BAR -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp,
                            shadowElevation = 8.dp,
                        ) {
                            Box(modifier = Modifier.navigationBarsPadding()) {
                                NavigationActionRow(
                                    canGoBack = canGoBack,
                                    canGoForward = canGoForward,
                                    tabCount = tabCount,
                                    activeProfile = activeProfile,
                                    profileGradient = profileGradient,
                                    onBack = onBack,
                                    onForward = onForward,
                                    onHome = onHome,
                                    onOpenTabs = onOpenTabs,
                                    onOpenProfilePicker = onOpenProfilePicker,
                                    onOpenSettings = onOpenSettings,
                                )
                            }
                        }
                    }

                    ToolbarStyle.FLOAT_TOP -> Unit
                }
            }
        }

        AnimatedVisibility(
            visible = !visible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(120)),
        ) {
            ToolbarRevealPill(
                activeProfile = activeProfile,
                profileGradient = profileGradient,
                isBottomAnchored = true,
                onClick = onExpandToolbar,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 10.dp),
            )
        }
    }
}

@Composable
private fun ToolbarRevealPill(
    activeProfile: ProfileEntity?,
    profileGradient: ProfileGradient,
    isBottomAnchored: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(profileGradient.linearBrush())
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag("toolbar_reveal_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = if (isBottomAnchored) {
                Icons.Rounded.KeyboardArrowUp
            } else {
                Icons.Rounded.KeyboardArrowDown
            },
            contentDescription = stringResource(R.string.label_toolbar),
            tint = profileGradient.onGradient,
            modifier = Modifier.size(18.dp),
        )
        Icon(
            imageVector = ProfileIcons.resolve(activeProfile?.iconKey),
            contentDescription = null,
            tint = profileGradient.onGradient,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = activeProfile?.name ?: stringResource(R.string.label_profile),
            style = MaterialTheme.typography.labelSmall,
            color = profileGradient.onGradient,
        )
    }
}

@Composable
private fun OmniboxSuggestionsCard(
    query: String,
    tabs: List<TabEntity>,
    bookmarks: List<BookmarkEntity>,
    history: List<HistoryEntity>,
    profiles: List<ProfileEntity>,
    activeTabId: Long,
    profileGradient: ProfileGradient,
    onPasteAndGo: (String) -> Unit,
    onOpenSuggestion: (OmniboxSuggestion) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboardManager = LocalClipboardManager.current
    val clipboardText = remember(query) {
        clipboardManager.getText()?.text?.trim()?.takeIf { it.isNotBlank() && it.length <= 240 }
    }
    val profileMap = remember(profiles) { profiles.associateBy { it.id } }
    val suggestions = remember(query, tabs, bookmarks, history, activeTabId) {
        OmniboxSuggestionBuilder.build(query, tabs, bookmarks, history, activeTabId)
    }

    if (clipboardText == null && suggestions.isEmpty()) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, profileGradient.horizontalBrush(), RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 8.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
        ) {
            if (clipboardText != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable { onPasteAndGo(clipboardText) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("omnibox_paste_go"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPasteGo,
                        contentDescription = stringResource(R.string.label_paste_go),
                        tint = profileGradient.accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.label_paste_go),
                        style = MaterialTheme.typography.labelLarge,
                        color = profileGradient.accent,
                    )
                    Text(
                        text = clipboardText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (suggestions.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                ) {
                    items(suggestions, key = { "${it.type.name}_${it.url}_${it.tabId ?: 0L}" }) { item ->
                        val profGradient = profileMap[item.profileId]?.resolveGradient()
                            ?: ProfileGradients.fromColors(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.tertiary,
                            )
                        val icon = when (item.type) {
                            SuggestionType.TAB -> Icons.Rounded.Tab
                            SuggestionType.BOOKMARK -> Icons.Rounded.Bookmark
                            SuggestionType.HISTORY -> Icons.Rounded.History
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { onOpenSuggestion(item) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("omnibox_suggestion_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = profGradient.accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title.ifBlank { UrlUtils.extractHost(item.url) },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = UrlUtils.extractHost(item.url),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(profGradient.linearBrush()),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowserOmniboxPill(
    currentUrl: String,
    isLoading: Boolean,
    isBookmarked: Boolean,
    pillHeight: androidx.compose.ui.unit.Dp,
    compactActions: Boolean,
    gesturesEnabled: Boolean,
    isBottomAnchored: Boolean,
    activeProfile: ProfileEntity?,
    profileGradient: ProfileGradient,
    onFocusAndQueryChange: (Boolean, String) -> Unit,
    onSubmitUrl: (String) -> Unit,
    onReloadOrStop: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenSiteInfo: () -> Unit,
    onSwipeTab: (Int) -> Unit,
    onSwipeOpenTabs: () -> Unit,
    onSwipeCollapse: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    var isFocused by remember { mutableStateOf(false) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    val displayText = remember(currentUrl, isFocused) {
        if (isFocused) currentUrl else UrlUtils.extractHost(currentUrl)
    }
    var fieldValue by remember { mutableStateOf(TextFieldValue(displayText)) }

    LaunchedEffect(currentUrl, isFocused) {
        val next = if (isFocused) currentUrl else UrlUtils.extractHost(currentUrl)
        fieldValue = if (isFocused) {
            TextFieldValue(next, selection = TextRange(0, next.length))
        } else {
            TextFieldValue(next)
        }
        onFocusAndQueryChange(isFocused, next)
    }

    val borderBrush = if (isFocused) {
        profileGradient.horizontalBrush()
    } else {
        Brush.horizontalGradient(
            listOf(
                profileGradient.accent.copy(alpha = 0.5f),
                MaterialTheme.colorScheme.outlineVariant,
            ),
        )
    }

    val gestureModifier = if (gesturesEnabled && !isFocused) {
        Modifier.pointerInput(isBottomAnchored) {
            detectDragGestures(
                onDragEnd = {
                    if (abs(dragX) > abs(dragY) && abs(dragX) > 90f) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (dragX > 0f) onSwipeTab(-1) else onSwipeTab(1)
                    } else if (abs(dragY) > abs(dragX)) {
                        if (isBottomAnchored) {
                            if (dragY < -75f) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSwipeOpenTabs()
                            } else if (dragY > 70f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSwipeCollapse()
                            }
                        } else {
                            if (dragY > 75f) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSwipeOpenTabs()
                            } else if (dragY < -70f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSwipeCollapse()
                            }
                        }
                    }
                    dragX = 0f
                    dragY = 0f
                },
                onDragCancel = {
                    dragX = 0f
                    dragY = 0f
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    dragX += dragAmount.x
                    dragY += dragAmount.y
                },
            )
        }
    } else {
        Modifier
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(pillHeight)
            .graphicsLayer {
                translationX = (dragX * 0.22f).coerceIn(-36f, 36f)
            }
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(width = if (isFocused) 2.dp else 1.2.dp, brush = borderBrush, shape = RoundedCornerShape(24.dp))
            .then(gestureModifier)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onOpenSiteInfo,
            modifier = Modifier.testTag("omnibox_site_info_button"),
        ) {
            val hasUrl = currentUrl.isNotBlank()
            if (!hasUrl) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(profileGradient.linearBrush()),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ProfileIcons.resolve(activeProfile?.iconKey),
                        contentDescription = stringResource(R.string.label_site_info),
                        tint = profileGradient.onGradient,
                        modifier = Modifier.size(15.dp),
                    )
                }
            } else {
                val icon = if (UrlUtils.isHttps(currentUrl)) Icons.Rounded.Lock else Icons.Rounded.LockOpen
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(R.string.label_site_info),
                    tint = if (UrlUtils.isHttps(currentUrl)) {
                        profileGradient.accent
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (fieldValue.text.isEmpty()) {
                Text(
                    text = stringResource(R.string.label_search_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = fieldValue,
                onValueChange = {
                    fieldValue = it
                    onFocusAndQueryChange(isFocused, it.text)
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(profileGradient.accent),
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Go,
                    keyboardType = KeyboardType.Uri,
                ),
                keyboardActions = KeyboardActions(
                    onGo = {
                        onSubmitUrl(fieldValue.text)
                        focusManager.clearFocus()
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focusState ->
                        isFocused = focusState.isFocused
                        onFocusAndQueryChange(focusState.isFocused, fieldValue.text)
                    }
                    .testTag("omnibox_input"),
            )
        }

        if (isFocused && fieldValue.text.isNotEmpty()) {
            IconButton(
                onClick = {
                    fieldValue = TextFieldValue("")
                    onFocusAndQueryChange(isFocused, "")
                },
                modifier = Modifier.testTag("omnibox_clear_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.label_clear),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else if (currentUrl.isNotBlank()) {
            if (!compactActions) {
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.testTag("omnibox_bookmark_button"),
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = stringResource(R.string.label_bookmarks),
                        tint = if (isBookmarked) profileGradient.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            IconButton(
                onClick = onReloadOrStop,
                modifier = Modifier.testTag("omnibox_reload_button"),
            ) {
                Icon(
                    imageVector = if (isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                    contentDescription = stringResource(
                        if (isLoading) R.string.label_stop else R.string.label_reload,
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun NavigationActionRow(
    canGoBack: Boolean,
    canGoForward: Boolean,
    tabCount: Int,
    activeProfile: ProfileEntity?,
    profileGradient: ProfileGradient,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenProfilePicker: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = onBack,
            enabled = canGoBack,
            modifier = Modifier.testTag("bottom_back_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.label_back),
                tint = if (canGoBack) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                },
            )
        }

        IconButton(
            onClick = onForward,
            enabled = canGoForward,
            modifier = Modifier.testTag("bottom_forward_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = stringResource(R.string.label_forward),
                tint = if (canGoForward) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                },
            )
        }

        IconButton(
            onClick = onHome,
            modifier = Modifier.testTag("bottom_home_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Home,
                contentDescription = stringResource(R.string.label_home),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }

        TabCountBadgeButton(
            tabCount = tabCount,
            profileGradient = profileGradient,
            onClick = onOpenTabs,
        )

        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .height(36.dp)
                .widthIn(min = 60.dp, max = 120.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(profileGradient.linearBrush())
                .clickable(onClick = onOpenProfilePicker)
                .padding(horizontal = 12.dp)
                .testTag("bottom_profile_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = ProfileIcons.resolve(activeProfile?.iconKey),
                contentDescription = null,
                tint = profileGradient.onGradient,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = activeProfile?.name ?: stringResource(R.string.label_profile),
                style = MaterialTheme.typography.labelMedium,
                color = profileGradient.onGradient,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.testTag("bottom_settings_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = stringResource(R.string.label_settings),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun TabCountBadgeButton(
    tabCount: Int,
    profileGradient: ProfileGradient,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("bottom_tabs_button"),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(2.2.dp, profileGradient.linearBrush(), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = tabCount.coerceAtMost(99).toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun FindInPageBar(
    findCurrent: Int,
    findTotal: Int,
    accentBrush: Brush,
    onQueryChange: (String) -> Unit,
    onNext: (Boolean) -> Unit,
    onClose: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(40.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, accentBrush, RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (query.isEmpty()) {
                Text(
                    text = stringResource(R.string.label_find),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = {
                    query = it
                    onQueryChange(it)
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("find_in_page_input"),
            )
        }
        Text(
            text = "$findCurrent/$findTotal",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        IconButton(onClick = { onNext(false) }, modifier = Modifier.testTag("find_prev_button")) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowUp,
                contentDescription = stringResource(R.string.label_back),
            )
        }
        IconButton(onClick = { onNext(true) }, modifier = Modifier.testTag("find_next_button")) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(R.string.label_forward),
            )
        }
        IconButton(onClick = onClose, modifier = Modifier.testTag("find_close_button")) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.label_close),
            )
        }
    }
}
