package com.example.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ProfileEntity
import com.example.data.TabEntity
import com.example.ui.theme.ProfileGradients
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilePickerSheet(
    profiles: List<ProfileEntity>,
    tabs: List<TabEntity>,
    activeProfileId: Long?,
    assigningTabId: Long?,
    supportsMultiProfile: Boolean,
    onSelectProfileForTab: (Long) -> Unit,
    onCreateProfile: () -> Unit,
    onEditProfile: (ProfileEntity) -> Unit,
    onClearProfileData: (ProfileEntity) -> Unit,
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
                .fillMaxHeight(0.82f)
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (assigningTabId != null) R.string.label_assign_profile else R.string.label_profiles,
                        ),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = ProfileGradients.byIndex(0).accent,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(
                                    if (supportsMultiProfile) R.string.label_isolated else R.string.label_shared_engine,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                val quad = ProfileGradients.byIndex(19)
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(quad.linearBrush())
                        .clickable(onClick = onCreateProfile)
                        .padding(horizontal = 14.dp)
                        .testTag("profiles_add_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.label_new_profile),
                        tint = quad.onGradient,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.label_add),
                        style = MaterialTheme.typography.labelLarge,
                        color = quad.onGradient,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(profiles, key = { it.id }) { profile ->
                    val gradient = ProfileGradients.byIndex(profile.gradientIndex)
                    val tabCount = tabs.count { it.profileId == profile.id }
                    val isCurrent = profile.id == activeProfileId

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .border(
                                width = if (isCurrent) 2.5.dp else 1.2.dp,
                                brush = gradient.linearBrush(),
                                shape = RoundedCornerShape(20.dp),
                            )
                            .clickable { onSelectProfileForTab(profile.id) }
                            .testTag("profile_row_${profile.id}"),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(gradient.linearBrush()),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isCurrent) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = profile.name,
                                        tint = gradient.onGradient,
                                        modifier = Modifier.size(22.dp),
                                    )
                                } else {
                                    Text(
                                        text = profile.name.take(2).uppercase(),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = gradient.onGradient,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = profile.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                    ) {
                                        Text(
                                            text = "$tabCount ${stringResource(R.string.label_tabs)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusTag(gradient.label)
                                    if (profile.trackerBlockEnabled) StatusTag(stringResource(R.string.label_isolated))
                                    if (profile.desktopMode) StatusTag(stringResource(R.string.label_desktop))
                                    if (profile.forceDarkWeb) StatusTag(stringResource(R.string.label_dark_web))
                                }
                            }

                            IconButton(
                                onClick = { onClearProfileData(profile) },
                                modifier = Modifier.testTag("profile_clear_${profile.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CleaningServices,
                                    contentDescription = stringResource(R.string.label_clear),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }

                            IconButton(
                                onClick = { onEditProfile(profile) },
                                modifier = Modifier.testTag("profile_edit_${profile.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.label_edit),
                                    tint = gradient.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusTag(label: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditorSheet(
    editingProfile: ProfileEntity?,
    canDelete: Boolean,
    onBack: () -> Unit,
    onSave: (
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
    ) -> Unit,
    onClearCookies: (ProfileEntity) -> Unit,
    onClearCache: (ProfileEntity) -> Unit,
    onClearAll: (ProfileEntity) -> Unit,
    onDelete: (Long) -> Unit,
) {
    BackHandler(onBack = onBack)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(editingProfile) { mutableStateOf(editingProfile?.name ?: "") }
    var gradientIndex by remember(editingProfile) { mutableIntStateOf(editingProfile?.gradientIndex ?: 0) }
    var jsEnabled by remember(editingProfile) { mutableStateOf(editingProfile?.javaScriptEnabled ?: true) }
    var cookiesEnabled by remember(editingProfile) { mutableStateOf(editingProfile?.cookiesEnabled ?: true) }
    var thirdPartyCookies by remember(editingProfile) { mutableStateOf(editingProfile?.thirdPartyCookiesEnabled ?: false) }
    var blockPopups by remember(editingProfile) { mutableStateOf(editingProfile?.blockPopups ?: true) }
    var trackerBlock by remember(editingProfile) { mutableStateOf(editingProfile?.trackerBlockEnabled ?: true) }
    var desktopMode by remember(editingProfile) { mutableStateOf(editingProfile?.desktopMode ?: false) }
    var forceDarkWeb by remember(editingProfile) { mutableStateOf(editingProfile?.forceDarkWeb ?: false) }
    var textZoom by remember(editingProfile) { mutableIntStateOf(editingProfile?.textZoom ?: 100) }

    val selectedGradient = ProfileGradients.byIndex(gradientIndex)

    ModalBottomSheet(
        onDismissRequest = onBack,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(top = 12.dp),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("profile_editor_back")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.label_back),
                        )
                    }
                    Text(
                        text = stringResource(
                            if (editingProfile == null) R.string.label_new_profile else R.string.label_profile,
                        ),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (editingProfile != null && canDelete) {
                        IconButton(
                            onClick = {
                                onDelete(editingProfile.id)
                                onBack()
                            },
                            modifier = Modifier.testTag("profile_editor_delete"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = stringResource(R.string.label_delete),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(selectedGradient.linearBrush())
                            .clickable {
                                onSave(
                                    name.ifBlank { selectedGradient.label.split(" ").first() },
                                    gradientIndex,
                                    jsEnabled,
                                    cookiesEnabled,
                                    thirdPartyCookies,
                                    blockPopups,
                                    trackerBlock,
                                    desktopMode,
                                    forceDarkWeb,
                                    textZoom,
                                )
                            }
                            .padding(horizontal = 18.dp)
                            .testTag("profile_editor_save"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.label_save),
                            style = MaterialTheme.typography.labelLarge,
                            color = selectedGradient.onGradient,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 20) name = it },
                    label = { Text(stringResource(R.string.label_name)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input"),
                )

                // 20 Gradient Colors Grid
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.label_colors),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Text(
                                text = selectedGradient.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = selectedGradient.accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    // 20 swatches in 5 columns x 4 rows
                    val rows = ProfileGradients.all.chunked(5)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                rowItems.forEach { item ->
                                    val selected = item.index == gradientIndex
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(item.linearBrush())
                                            .border(
                                                width = if (selected) 3.dp else 0.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface else item.accent,
                                                shape = CircleShape,
                                            )
                                            .clickable { gradientIndex = item.index }
                                            .testTag("gradient_swatch_${item.index}"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = item.label,
                                                tint = item.onGradient,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Per-profile privacy & rendering toggles (labels + icons only)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        ProfileToggleRow(
                            icon = Icons.Rounded.Code,
                            label = stringResource(R.string.label_javascript),
                            checked = jsEnabled,
                            accent = selectedGradient.accent,
                            tag = "toggle_profile_js",
                            onCheckedChange = { jsEnabled = it },
                        )
                        ProfileToggleRow(
                            icon = Icons.Rounded.Cookie,
                            label = stringResource(R.string.label_cookies),
                            checked = cookiesEnabled,
                            accent = selectedGradient.accent,
                            tag = "toggle_profile_cookies",
                            onCheckedChange = { cookiesEnabled = it },
                        )
                        ProfileToggleRow(
                            icon = Icons.Rounded.Security,
                            label = stringResource(R.string.label_third_party_cookies),
                            checked = thirdPartyCookies,
                            accent = selectedGradient.accent,
                            tag = "toggle_profile_3p_cookies",
                            onCheckedChange = { thirdPartyCookies = it },
                        )
                        ProfileToggleRow(
                            icon = Icons.Rounded.Layers,
                            label = stringResource(R.string.label_popups),
                            checked = blockPopups,
                            accent = selectedGradient.accent,
                            tag = "toggle_profile_popups",
                            onCheckedChange = { blockPopups = it },
                        )
                        ProfileToggleRow(
                            icon = Icons.Rounded.Block,
                            label = stringResource(R.string.label_trackers),
                            checked = trackerBlock,
                            accent = selectedGradient.accent,
                            tag = "toggle_profile_trackers",
                            onCheckedChange = { trackerBlock = it },
                        )
                        ProfileToggleRow(
                            icon = Icons.Rounded.DesktopWindows,
                            label = stringResource(R.string.label_desktop),
                            checked = desktopMode,
                            accent = selectedGradient.accent,
                            tag = "toggle_profile_desktop",
                            onCheckedChange = { desktopMode = it },
                        )
                        ProfileToggleRow(
                            icon = Icons.Rounded.DarkMode,
                            label = stringResource(R.string.label_dark_web),
                            checked = forceDarkWeb,
                            accent = selectedGradient.accent,
                            tag = "toggle_profile_dark_web",
                            onCheckedChange = { forceDarkWeb = it },
                        )

                        // Text zoom slider
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                        ) {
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
                                        tint = selectedGradient.accent,
                                    )
                                    Text(
                                        text = stringResource(R.string.label_zoom),
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                }
                                Text(
                                    text = "$textZoom%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = selectedGradient.accent,
                                )
                            }
                            Slider(
                                value = textZoom.toFloat(),
                                onValueChange = { textZoom = ((it / 5f).roundToInt() * 5).coerceIn(50, 200) },
                                valueRange = 50f..200f,
                                colors = SliderDefaults.colors(
                                    thumbColor = selectedGradient.accent,
                                    activeTrackColor = selectedGradient.accent,
                                ),
                                modifier = Modifier.testTag("profile_zoom_slider"),
                            )
                        }
                    }
                }

                // Clear Data Triggers for existing profile
                if (editingProfile != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ClearChip(
                            label = stringResource(R.string.label_clear_cookies),
                            modifier = Modifier.weight(1f),
                            tag = "editor_clear_cookies",
                            onClick = { onClearCookies(editingProfile) },
                        )
                        ClearChip(
                            label = stringResource(R.string.label_clear_cache),
                            modifier = Modifier.weight(1f),
                            tag = "editor_clear_cache",
                            onClick = { onClearCache(editingProfile) },
                        )
                        ClearChip(
                            label = stringResource(R.string.label_clear_all),
                            modifier = Modifier.weight(1f),
                            tag = "editor_clear_all",
                            onClick = { onClearAll(editingProfile) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ProfileToggleRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    tag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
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

@Composable
private fun ClearChip(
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
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}
