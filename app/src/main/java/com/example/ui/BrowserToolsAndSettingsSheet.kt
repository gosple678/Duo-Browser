package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.browser.UrlUtils
import com.example.data.BookmarkEntity
import com.example.data.BrowserSettings
import com.example.data.HistoryEntity
import com.example.data.ProfileEntity
import com.example.data.RefreshMode
import com.example.data.SearchEngine
import com.example.data.ThemeMode
import com.example.data.ToolbarStyle
import com.example.ui.theme.ProfileGradient
import com.example.ui.theme.ProfileGradients
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ToolsAndSettingsSheet(
    settings: BrowserSettings,
    activeProfile: ProfileEntity?,
    profileGradient: ProfileGradient,
    hasActiveUrl: Boolean,
    inSplitMode: Boolean,
    hasLockedProfiles: Boolean,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenReader: () -> Unit,
    onToggleSplit: () -> Unit,
    onLockAllProfiles: () -> Unit,
    onOpenFindInPage: () -> Unit,
    onSharePage: () -> Unit,
    onNewTab: () -> Unit,
    onReload: () -> Unit,
    onSetSearchEngine: (SearchEngine) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetCompactOmnibox: (Boolean) -> Unit,
    onSetToolbarStyle: (ToolbarStyle) -> Unit,
    onSetAutoHideToolbar: (Boolean) -> Unit,
    onSetToolbarGesturesEnabled: (Boolean) -> Unit,
    onSetRefreshMode: (RefreshMode) -> Unit,
    onSetQuickDialsEnabled: (Boolean) -> Unit,
    onSetClearTabsOnExit: (Boolean) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onUpdateActiveProfile: ((ProfileEntity) -> ProfileEntity) -> Unit,
    onClearCookies: (ProfileEntity) -> Unit,
    onClearCache: (ProfileEntity) -> Unit,
    onClearAll: (ProfileEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                DuoBrandLockup(compact = true)
                if (activeProfile != null) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(profileGradient.linearBrush())
                            .clickable(onClick = onOpenProfiles)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = ProfileIcons.resolve(activeProfile.iconKey),
                            contentDescription = null,
                            tint = profileGradient.onGradient,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = activeProfile.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = profileGradient.onGradient,
                        )
                    }
                }
            }

            // Quick Action Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickTile(
                    icon = Icons.Rounded.Bookmark,
                    label = stringResource(R.string.label_bookmarks),
                    accent = profileGradient.accent,
                    modifier = Modifier.weight(1f),
                    tag = "tools_bookmarks",
                    onClick = onOpenBookmarks,
                )
                QuickTile(
                    icon = Icons.Rounded.History,
                    label = stringResource(R.string.label_history),
                    accent = profileGradient.accent,
                    modifier = Modifier.weight(1f),
                    tag = "tools_history",
                    onClick = onOpenHistory,
                )
                QuickTile(
                    icon = Icons.Rounded.Download,
                    label = stringResource(R.string.label_downloads),
                    accent = profileGradient.accent,
                    modifier = Modifier.weight(1f),
                    tag = "tools_downloads",
                    onClick = onOpenDownloads,
                )
                QuickTile(
                    icon = Icons.Rounded.Splitscreen,
                    label = stringResource(if (inSplitMode) R.string.label_exit_split else R.string.label_split),
                    accent = profileGradient.accent,
                    modifier = Modifier.weight(1f),
                    tag = "tools_split",
                    onClick = onToggleSplit,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickTile(
                    icon = Icons.Rounded.Add,
                    label = stringResource(R.string.label_new_tab),
                    accent = profileGradient.accent,
                    modifier = Modifier.weight(1f),
                    tag = "tools_new_tab",
                    onClick = onNewTab,
                )
                if (hasActiveUrl) {
                    QuickTile(
                        icon = Icons.Rounded.AutoStories,
                        label = stringResource(R.string.label_reader),
                        accent = profileGradient.accent,
                        modifier = Modifier.weight(1f),
                        tag = "tools_reader",
                        onClick = onOpenReader,
                    )
                    QuickTile(
                        icon = Icons.Rounded.FindInPage,
                        label = stringResource(R.string.label_find),
                        accent = profileGradient.accent,
                        modifier = Modifier.weight(1f),
                        tag = "tools_find",
                        onClick = onOpenFindInPage,
                    )
                    QuickTile(
                        icon = Icons.Rounded.Share,
                        label = stringResource(R.string.label_share),
                        accent = profileGradient.accent,
                        modifier = Modifier.weight(1f),
                        tag = "tools_share",
                        onClick = onSharePage,
                    )
                } else if (hasLockedProfiles) {
                    QuickTile(
                        icon = Icons.Rounded.Lock,
                        label = stringResource(R.string.label_lock_all),
                        accent = profileGradient.accent,
                        modifier = Modifier.weight(1f),
                        tag = "tools_lock_all",
                        onClick = onLockAllProfiles,
                    )
                }
            }

            if (hasActiveUrl) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickTile(
                        icon = Icons.Rounded.Refresh,
                        label = stringResource(R.string.label_reload),
                        accent = profileGradient.accent,
                        modifier = Modifier.weight(1f),
                        tag = "tools_reload",
                        onClick = onReload,
                    )
                    if (hasLockedProfiles) {
                        QuickTile(
                            icon = Icons.Rounded.Lock,
                            label = stringResource(R.string.label_lock_all),
                            accent = profileGradient.accent,
                            modifier = Modifier.weight(1f),
                            tag = "tools_lock_all",
                            onClick = onLockAllProfiles,
                        )
                    }
                }
            }

            // Toolbar Layout & Refresh Mode options
            SectionLabel(
                icon = Icons.Rounded.Dock,
                label = stringResource(R.string.label_toolbar),
                accent = profileGradient.accent,
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ToolbarStyle.entries.chunked(2).forEach { rowStyles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowStyles.forEach { style ->
                            SelectableColorChip(
                                label = style.label,
                                selected = style == settings.toolbarStyle,
                                gradient = profileGradient,
                                modifier = Modifier.weight(1f),
                                tag = "toolbar_chip_${style.name}",
                                onClick = { onSetToolbarStyle(style) },
                            )
                        }
                    }
                }
            }

            SectionLabel(
                icon = Icons.Rounded.Refresh,
                label = stringResource(R.string.label_refresh),
                accent = profileGradient.accent,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RefreshMode.entries.forEach { mode ->
                    SelectableColorChip(
                        label = mode.label,
                        selected = mode == settings.refreshMode,
                        gradient = profileGradient,
                        modifier = Modifier.weight(1f),
                        tag = "refresh_chip_${mode.name}",
                        onClick = { onSetRefreshMode(mode) },
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    SettingSwitchRow(
                        icon = Icons.Rounded.VisibilityOff,
                        label = stringResource(R.string.label_auto_hide),
                        checked = settings.autoHideToolbar,
                        accent = profileGradient.accent,
                        tag = "setting_auto_hide",
                        onCheckedChange = onSetAutoHideToolbar,
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.Gesture,
                        label = stringResource(R.string.label_gestures),
                        checked = settings.toolbarGesturesEnabled,
                        accent = profileGradient.accent,
                        tag = "setting_gestures",
                        onCheckedChange = onSetToolbarGesturesEnabled,
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.Public,
                        label = "Compact Bar",
                        checked = settings.compactOmnibox,
                        accent = profileGradient.accent,
                        tag = "setting_compact_bar",
                        onCheckedChange = onSetCompactOmnibox,
                    )
                }
            }

            // Active Profile Quick Controls
            if (activeProfile != null) {
                SectionLabel(icon = Icons.Rounded.Shield, label = activeProfile.name, accent = profileGradient.accent)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        SettingSwitchRow(
                            icon = Icons.Rounded.DesktopWindows,
                            label = stringResource(R.string.label_desktop),
                            checked = activeProfile.desktopMode,
                            accent = profileGradient.accent,
                            tag = "quick_desktop_switch",
                            onCheckedChange = { v -> onUpdateActiveProfile { it.copy(desktopMode = v) } },
                        )
                        SettingSwitchRow(
                            icon = Icons.Rounded.DarkMode,
                            label = stringResource(R.string.label_dark_web),
                            checked = activeProfile.forceDarkWeb,
                            accent = profileGradient.accent,
                            tag = "quick_dark_web_switch",
                            onCheckedChange = { v -> onUpdateActiveProfile { it.copy(forceDarkWeb = v) } },
                        )
                        SettingSwitchRow(
                            icon = Icons.Rounded.Block,
                            label = stringResource(R.string.label_trackers),
                            checked = activeProfile.trackerBlockEnabled,
                            accent = profileGradient.accent,
                            tag = "quick_tracker_switch",
                            onCheckedChange = { v -> onUpdateActiveProfile { it.copy(trackerBlockEnabled = v) } },
                        )
                        SettingSwitchRow(
                            icon = Icons.Rounded.Code,
                            label = stringResource(R.string.label_javascript),
                            checked = activeProfile.javaScriptEnabled,
                            accent = profileGradient.accent,
                            tag = "quick_js_switch",
                            onCheckedChange = { v -> onUpdateActiveProfile { it.copy(javaScriptEnabled = v) } },
                        )
                        SettingSwitchRow(
                            icon = Icons.Rounded.Cookie,
                            label = stringResource(R.string.label_cookies),
                            checked = activeProfile.cookiesEnabled,
                            accent = profileGradient.accent,
                            tag = "quick_cookies_switch",
                            onCheckedChange = { v -> onUpdateActiveProfile { it.copy(cookiesEnabled = v) } },
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FormatSize,
                                    contentDescription = null,
                                    tint = profileGradient.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = stringResource(R.string.label_zoom),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                            Text(
                                text = "${activeProfile.textZoom}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = profileGradient.accent,
                            )
                        }
                        Slider(
                            value = activeProfile.textZoom.toFloat(),
                            onValueChange = { v ->
                                val snapped = ((v / 5f).roundToInt() * 5).coerceIn(50, 200)
                                onUpdateActiveProfile { it.copy(textZoom = snapped) }
                            },
                            valueRange = 50f..200f,
                            colors = SliderDefaults.colors(
                                thumbColor = profileGradient.accent,
                                activeTrackColor = profileGradient.accent,
                            ),
                            modifier = Modifier.testTag("quick_zoom_slider"),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ActionPill(
                        icon = Icons.Rounded.Cookie,
                        label = stringResource(R.string.label_clear_cookies),
                        modifier = Modifier.weight(1f),
                        tag = "settings_clear_cookies",
                        onClick = { onClearCookies(activeProfile) },
                    )
                    ActionPill(
                        icon = Icons.Rounded.CleaningServices,
                        label = stringResource(R.string.label_clear_cache),
                        modifier = Modifier.weight(1f),
                        tag = "settings_clear_cache",
                        onClick = { onClearCache(activeProfile) },
                    )
                    ActionPill(
                        icon = Icons.Rounded.Delete,
                        label = stringResource(R.string.label_clear_all),
                        modifier = Modifier.weight(1f),
                        tag = "settings_clear_all",
                        onClick = { onClearAll(activeProfile) },
                    )
                }
            }

            // Search Engine selector
            SectionLabel(
                icon = Icons.Rounded.Search,
                label = stringResource(R.string.label_engine),
                accent = profileGradient.accent,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SearchEngine.entries.forEach { engine ->
                    SelectableColorChip(
                        label = engine.label,
                        selected = engine == settings.searchEngine,
                        gradient = profileGradient,
                        tag = "engine_chip_${engine.name}",
                        onClick = { onSetSearchEngine(engine) },
                    )
                }
            }

            // Theme selector
            SectionLabel(
                icon = Icons.Rounded.Palette,
                label = stringResource(R.string.label_theme),
                accent = profileGradient.accent,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    SelectableColorChip(
                        label = mode.label,
                        selected = mode == settings.themeMode,
                        gradient = profileGradient,
                        modifier = Modifier.weight(1f),
                        tag = "theme_chip_${mode.name}",
                        onClick = { onSetThemeMode(mode) },
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    SettingSwitchRow(
                        icon = Icons.Rounded.Palette,
                        label = stringResource(R.string.label_m3_system),
                        checked = settings.dynamicColor,
                        accent = profileGradient.accent,
                        tag = "setting_dynamic_color",
                        onCheckedChange = onSetDynamicColor,
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.GridView,
                        label = stringResource(R.string.label_quick_dials),
                        checked = settings.quickDialsEnabled,
                        accent = profileGradient.accent,
                        tag = "setting_quick_dials",
                        onCheckedChange = onSetQuickDialsEnabled,
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.Delete,
                        label = stringResource(R.string.label_clear_on_exit),
                        checked = settings.clearTabsOnExit,
                        accent = profileGradient.accent,
                        tag = "setting_clear_on_exit",
                        onCheckedChange = onSetClearTabsOnExit,
                    )
                }
            }

            // Local Backup Export / Import
            SectionLabel(
                icon = Icons.Rounded.Shield,
                label = stringResource(R.string.label_backup),
                accent = profileGradient.accent,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionPill(
                    icon = Icons.Rounded.FileUpload,
                    label = stringResource(R.string.label_export),
                    modifier = Modifier.weight(1f),
                    tag = "backup_export_button",
                    onClick = onExportBackup,
                )
                ActionPill(
                    icon = Icons.Rounded.FileDownload,
                    label = stringResource(R.string.label_import),
                    modifier = Modifier.weight(1f),
                    tag = "backup_import_button",
                    onClick = onImportBackup,
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SectionLabel(
    icon: ImageVector,
    label: String,
    accent: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(68.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ActionPill(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SelectableColorChip(
    label: String,
    selected: Boolean,
    gradient: ProfileGradient,
    modifier: Modifier = Modifier,
    tag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (selected) gradient.linearBrush()
                else SolidColor(MaterialTheme.colorScheme.surfaceContainerLow),
            )
            .border(
                width = if (selected) 0.dp else 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(20.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) gradient.onGradient else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    accent: Color,
    tag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = accent),
            modifier = Modifier.testTag(tag),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksSheet(
    bookmarks: List<BookmarkEntity>,
    profiles: List<ProfileEntity>,
    onOpenBookmark: (BookmarkEntity) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val profileMap = profiles.associateBy { it.id }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.8f)
                .padding(top = 14.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.label_bookmarks),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = bookmarks.size.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (bookmarks.isEmpty()) {
                EmptyIconState(icon = Icons.Rounded.Bookmark, label = stringResource(R.string.label_empty))
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(bookmarks, key = { it.id }) { item ->
                        val profile = profileMap[item.profileId]
                        val gradient = profile?.resolveGradient() ?: ProfileGradients.fromColors(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary,
                        )
                        SavedUrlRow(
                            title = item.title,
                            url = item.url,
                            profileName = profile?.name ?: stringResource(R.string.label_profile),
                            gradient = gradient,
                            onClick = { onOpenBookmark(item) },
                            onDelete = { onDeleteBookmark(item.id) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorySheet(
    history: List<HistoryEntity>,
    profiles: List<ProfileEntity>,
    onOpenHistory: (HistoryEntity) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val profileMap = profiles.associateBy { it.id }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.8f)
                .padding(top = 14.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.label_history),
                    style = MaterialTheme.typography.headlineSmall,
                )
                IconButton(onClick = onClearAll, modifier = Modifier.testTag("history_clear_all")) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = stringResource(R.string.label_clear),
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (history.isEmpty()) {
                EmptyIconState(icon = Icons.Rounded.History, label = stringResource(R.string.label_empty))
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(history, key = { it.id }) { item ->
                        val profile = profileMap[item.profileId]
                        val gradient = profile?.resolveGradient() ?: ProfileGradients.fromColors(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary,
                        )
                        SavedUrlRow(
                            title = item.title,
                            url = item.url,
                            profileName = profile?.name ?: stringResource(R.string.label_profile),
                            gradient = gradient,
                            onClick = { onOpenHistory(item) },
                            onDelete = { onDeleteHistory(item.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedUrlRow(
    title: String,
    url: String,
    profileName: String,
    gradient: ProfileGradient,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(gradient.linearBrush()),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title.ifBlank { UrlUtils.extractHost(url) },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = profileName,
                        style = MaterialTheme.typography.labelSmall,
                        color = gradient.accent,
                    )
                    Text(
                        text = UrlUtils.extractHost(url),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.label_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteInfoSheet(
    url: String,
    blockedCount: Int,
    activeProfile: ProfileEntity?,
    profileGradient: ProfileGradient,
    supportsMultiProfile: Boolean,
    onClearCookies: () -> Unit,
    onClearCache: () -> Unit,
    onAssignProfile: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val secure = UrlUtils.isHttps(url)
                Icon(
                    imageVector = if (secure) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    contentDescription = null,
                    tint = if (secure) profileGradient.accent else MaterialTheme.colorScheme.error,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = UrlUtils.extractHost(url).ifBlank { stringResource(R.string.label_new_tab) },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(if (secure) R.string.label_ssl_secure else R.string.label_ssl_plain),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (secure) profileGradient.accent else MaterialTheme.colorScheme.error,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onAssignProfile),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = ProfileIcons.resolve(activeProfile?.iconKey),
                            contentDescription = null,
                            tint = profileGradient.accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = activeProfile?.name ?: stringResource(R.string.label_profile),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = profileGradient.accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${if (supportsMultiProfile) stringResource(R.string.label_isolated) else stringResource(R.string.label_shared_engine)} · $blockedCount",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionPill(
                    icon = Icons.Rounded.Cookie,
                    label = stringResource(R.string.label_clear_cookies),
                    modifier = Modifier.weight(1f),
                    tag = "site_clear_cookies",
                    onClick = onClearCookies,
                )
                ActionPill(
                    icon = Icons.Rounded.CleaningServices,
                    label = stringResource(R.string.label_clear_cache),
                    modifier = Modifier.weight(1f),
                    tag = "site_clear_cache",
                    onClick = onClearCache,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun EmptyIconState(
    icon: ImageVector,
    label: String,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(44.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
