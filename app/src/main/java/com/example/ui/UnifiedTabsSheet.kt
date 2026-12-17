package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.browser.TabRuntimeState
import com.example.browser.UrlUtils
import com.example.data.ProfileEntity
import com.example.data.TabEntity
import com.example.ui.theme.ProfileGradient
import com.example.ui.theme.ProfileGradients

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedTabsSheet(
    tabs: List<TabEntity>,
    profiles: List<ProfileEntity>,
    activeTabId: Long,
    secondarySplitTabId: Long?,
    selectedFilterProfileId: Long?,
    runtimeStates: Map<Long, TabRuntimeState>,
    onSelectFilter: (Long?) -> Unit,
    onSelectTab: (Long) -> Unit,
    onNewTab: (Long?) -> Unit,
    onCloseTab: (Long) -> Unit,
    onCloseAllTabs: () -> Unit,
    onAssignProfileToTab: (Long) -> Unit,
    onTogglePin: (Long) -> Unit,
    onSplitWithTab: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val profileMap = profiles.associateBy { it.id }
    var searchQuery by remember { mutableStateOf("") }

    val filteredByProfile = if (selectedFilterProfileId == null) {
        tabs
    } else {
        tabs.filter { it.profileId == selectedFilterProfileId }
    }
    val visibleTabs = remember(filteredByProfile, searchQuery, runtimeStates, profileMap) {
        val clean = searchQuery.trim().lowercase()
        if (clean.isEmpty()) {
            filteredByProfile
        } else {
            filteredByProfile.filter { tab ->
                val runtime = runtimeStates[tab.id]
                val title = (runtime?.title?.ifBlank { tab.title } ?: tab.title).lowercase()
                val url = (runtime?.url?.ifBlank { tab.url } ?: tab.url).lowercase()
                val profName = profileMap[tab.profileId]?.name?.lowercase().orEmpty()
                title.contains(clean) || url.contains(clean) || profName.contains(clean)
            }
        }
    }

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
                .padding(top = 14.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.label_tabs),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Text(
                            text = tabs.size.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = onCloseAllTabs,
                        modifier = Modifier.testTag("tabs_close_all_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = stringResource(R.string.label_clear),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    val newTabGradient = selectedFilterProfileId
                        ?.let { profileMap[it]?.resolveGradient() }
                        ?: ProfileGradients.fromColors(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary,
                        )

                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(newTabGradient.linearBrush())
                            .clickable { onNewTab(selectedFilterProfileId) }
                            .padding(horizontal = 14.dp)
                            .testTag("tabs_new_tab_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.label_new_tab),
                            tint = newTabGradient.onGradient,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.label_new_tab),
                            style = MaterialTheme.typography.labelLarge,
                            color = newTabGradient.onGradient,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Compact Search Tabs bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(42.dp),
                shape = RoundedCornerShape(21.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.label_search_tabs),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.label_search_tabs),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tabs_search_input"),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.label_clear),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Profile color filter chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    val isAll = selectedFilterProfileId == null
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(38.dp)
                            .clip(RoundedCornerShape(19.dp))
                            .clickable { onSelectFilter(null) }
                            .testTag("tabs_filter_all"),
                        shape = RoundedCornerShape(19.dp),
                        color = if (isAll) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.label_all),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isAll) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                items(profiles, key = { it.id }) { profile ->
                    val gradient = profile.resolveGradient()
                    val selected = selectedFilterProfileId == profile.id
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(38.dp)
                            .clip(RoundedCornerShape(19.dp))
                            .background(
                                if (selected) gradient.linearBrush()
                                else SolidColor(MaterialTheme.colorScheme.surfaceContainerLow),
                            )
                            .border(
                                width = if (selected) 0.dp else 1.2.dp,
                                brush = gradient.horizontalBrush(),
                                shape = RoundedCornerShape(19.dp),
                            )
                            .clickable { onSelectFilter(if (selected) null else profile.id) }
                            .padding(horizontal = 12.dp)
                            .testTag("tabs_filter_profile_${profile.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = ProfileIcons.resolve(profile.iconKey),
                            contentDescription = null,
                            tint = if (selected) gradient.onGradient else gradient.accent,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) gradient.onGradient else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(visibleTabs, key = { it.id }) { tab ->
                    val profile = profileMap[tab.profileId] ?: profiles.firstOrNull()
                    val gradient = profile?.resolveGradient() ?: ProfileGradients.fromColors(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.tertiary,
                    )
                    val runtime = runtimeStates[tab.id]
                    val currentUrl = runtime?.url?.ifBlank { tab.url } ?: tab.url
                    val currentTitle = runtime?.title?.ifBlank { tab.title } ?: tab.title
                    val isActive = tab.id == activeTabId || tab.id == secondarySplitTabId

                    UnifiedTabCard(
                        tab = tab,
                        profileName = profile?.name ?: stringResource(R.string.label_profile),
                        profileIconKey = profile?.iconKey ?: "person",
                        gradient = gradient,
                        title = currentTitle.ifBlank { stringResource(R.string.label_new_tab) },
                        host = UrlUtils.extractHost(currentUrl).ifBlank { stringResource(R.string.label_new_tab) },
                        runtime = runtime,
                        isActive = isActive,
                        onClick = { onSelectTab(tab.id) },
                        onClose = { onCloseTab(tab.id) },
                        onAssignProfile = { onAssignProfileToTab(tab.id) },
                        onTogglePin = { onTogglePin(tab.id) },
                        onSplit = { onSplitWithTab(tab.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun UnifiedTabCard(
    tab: TabEntity,
    profileName: String,
    profileIconKey: String,
    gradient: ProfileGradient,
    title: String,
    host: String,
    runtime: TabRuntimeState?,
    isActive: Boolean,
    onClick: () -> Unit,
    onClose: () -> Unit,
    onAssignProfile: () -> Unit,
    onTogglePin: () -> Unit,
    onSplit: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(
                width = if (isActive) 2.5.dp else 1.2.dp,
                brush = gradient.linearBrush(),
                shape = RoundedCornerShape(20.dp),
            )
            .clickable(onClick = onClick)
            .testTag("tab_card_${tab.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = if (isActive) 4.dp else 1.dp,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Gradient Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .background(gradient.linearBrush())
                    .padding(start = 10.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val favicon = runtime?.favicon
                if (favicon != null) {
                    Image(
                        bitmap = favicon.asImageBitmap(),
                        contentDescription = title,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = title,
                        tint = gradient.onGradient,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = gradient.onGradient,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("tab_close_${tab.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.label_close),
                        tint = gradient.onGradient,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }

            // Middle host
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = host,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Bottom action strip: 1-tap Profile Assign + Pin + Split
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 2.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .minimumInteractiveComponentSize()
                        .height(30.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, gradient.horizontalBrush(), RoundedCornerShape(15.dp))
                        .clickable(onClick = onAssignProfile)
                        .padding(horizontal = 8.dp)
                        .testTag("tab_assign_profile_${tab.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = ProfileIcons.resolve(profileIconKey),
                        contentDescription = null,
                        tint = gradient.accent,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = profileName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = stringResource(R.string.label_assign_profile),
                        tint = gradient.accent,
                        modifier = Modifier.size(13.dp),
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.testTag("tab_pin_${tab.id}"),
                    ) {
                        Icon(
                            imageVector = if (tab.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                            contentDescription = stringResource(R.string.label_pin),
                            tint = if (tab.isPinned) gradient.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    IconButton(
                        onClick = onSplit,
                        modifier = Modifier.testTag("tab_split_${tab.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Splitscreen,
                            contentDescription = stringResource(R.string.label_split),
                            tint = gradient.accent,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }
    }
}
