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
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ProfileEntity
import com.example.data.TabEntity
import com.example.ui.theme.M3CleanPalette
import com.example.ui.theme.M3ColorEngine
import com.example.ui.theme.ProfileGradient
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
    unlockedProfileIds: Set<Long>,
    onSelectProfileForTab: (Long) -> Unit,
    onCreateProfile: () -> Unit,
    onEditProfile: (ProfileEntity) -> Unit,
    onClearProfileData: (ProfileEntity) -> Unit,
    onLockAllProfiles: () -> Unit,
    onSetPin: () -> Unit,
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
                                tint = MaterialTheme.colorScheme.primary,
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

                val addGradient = ProfileGradients.fromColors(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.tertiary,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (profiles.any { it.isLocked }) {
                        IconButton(
                            onClick = onLockAllProfiles,
                            modifier = Modifier.testTag("profiles_lock_all_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = stringResource(R.string.label_lock_all),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    IconButton(
                        onClick = onSetPin,
                        modifier = Modifier.testTag("profiles_set_pin_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pin,
                            contentDescription = stringResource(R.string.label_set_pin),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(addGradient.linearBrush())
                            .clickable(onClick = onCreateProfile)
                            .padding(horizontal = 14.dp)
                            .testTag("profiles_add_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.label_new_profile),
                            tint = addGradient.onGradient,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.label_add),
                            style = MaterialTheme.typography.labelLarge,
                            color = addGradient.onGradient,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(profiles, key = { it.id }) { profile ->
                    val gradient = remember(profile.startColorArgb, profile.endColorArgb, profile.gradientIndex) {
                        profile.resolveGradient()
                    }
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
                                Icon(
                                    imageVector = ProfileIcons.resolve(profile.iconKey),
                                    contentDescription = profile.name,
                                    tint = gradient.onGradient,
                                    modifier = Modifier.size(22.dp),
                                )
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
                                    if (isCurrent) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = gradient.accent,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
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
                                    if (profile.isLocked) {
                                        val isUnlocked = unlockedProfileIds.contains(profile.id)
                                        StatusTag(
                                            stringResource(
                                                if (isUnlocked) R.string.label_unlock else R.string.label_locked,
                                            ),
                                        )
                                    }
                                    if (profile.isEphemeral) StatusTag(stringResource(R.string.label_ephemeral))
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
    ) -> Unit,
    onClearCookies: (ProfileEntity) -> Unit,
    onClearCache: (ProfileEntity) -> Unit,
    onClearAll: (ProfileEntity) -> Unit,
    onDelete: (Long) -> Unit,
) {
    BackHandler(onBack = onBack)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val defaultStart = ProfileGradients.DEFAULT_START_ARGB
    val defaultEnd = ProfileGradients.DEFAULT_END_ARGB

    var name by remember(editingProfile) { mutableStateOf(editingProfile?.name ?: "") }
    var iconKey by remember(editingProfile) { mutableStateOf(editingProfile?.iconKey ?: "person") }
    var startArgb by remember(editingProfile) {
        mutableIntStateOf(editingProfile?.startColorArgb ?: defaultStart)
    }
    var endArgb by remember(editingProfile) {
        mutableIntStateOf(editingProfile?.endColorArgb ?: defaultEnd)
    }
    var jsEnabled by remember(editingProfile) { mutableStateOf(editingProfile?.javaScriptEnabled ?: true) }
    var cookiesEnabled by remember(editingProfile) { mutableStateOf(editingProfile?.cookiesEnabled ?: true) }
    var thirdPartyCookies by remember(editingProfile) { mutableStateOf(editingProfile?.thirdPartyCookiesEnabled ?: false) }
    var blockPopups by remember(editingProfile) { mutableStateOf(editingProfile?.blockPopups ?: true) }
    var trackerBlock by remember(editingProfile) { mutableStateOf(editingProfile?.trackerBlockEnabled ?: true) }
    var desktopMode by remember(editingProfile) { mutableStateOf(editingProfile?.desktopMode ?: false) }
    var forceDarkWeb by remember(editingProfile) { mutableStateOf(editingProfile?.forceDarkWeb ?: false) }
    var textZoom by remember(editingProfile) { mutableIntStateOf(editingProfile?.textZoom ?: 100) }
    var isLocked by remember(editingProfile) { mutableStateOf(editingProfile?.isLocked ?: false) }
    var isEphemeral by remember(editingProfile) { mutableStateOf(editingProfile?.isEphemeral ?: false) }

    val selectedGradient = remember(startArgb, endArgb) {
        ProfileGradients.fromArgb(startArgb, endArgb)
    }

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
                                    name.ifBlank { "Profile" },
                                    iconKey,
                                    startArgb,
                                    endArgb,
                                    jsEnabled,
                                    cookiesEnabled,
                                    thirdPartyCookies,
                                    blockPopups,
                                    trackerBlock,
                                    desktopMode,
                                    forceDarkWeb,
                                    textZoom,
                                    isLocked,
                                    isEphemeral,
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

                // Profile Icon Picker
                ProfileIconPickerCard(
                    selectedIconKey = iconKey,
                    gradient = selectedGradient,
                    onSelectIcon = { iconKey = it },
                )

                // Clean Material 3 Tonal Swatch & Gradient Pair Picker
                M3CleanColorPicker(
                    previewName = name.ifBlank { stringResource(R.string.label_profile) },
                    iconKey = iconKey,
                    startArgb = startArgb,
                    endArgb = endArgb,
                    gradient = selectedGradient,
                    onUpdateColors = { newStart, newEnd ->
                        startArgb = newStart
                        endArgb = newEnd
                    },
                )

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
                        ProfileToggleRow(
                            icon = Icons.Rounded.Lock,
                            label = stringResource(R.string.label_lock),
                            checked = isLocked,
                            accent = selectedGradient.accent,
                            tag = "toggle_profile_lock",
                            onCheckedChange = { isLocked = it },
                        )
                        ProfileToggleRow(
                            icon = Icons.Rounded.VisibilityOff,
                            label = stringResource(R.string.label_ephemeral),
                            checked = isEphemeral,
                            accent = selectedGradient.accent,
                            tag = "toggle_profile_ephemeral",
                            onCheckedChange = { isEphemeral = it },
                        )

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
private fun ProfileIconPickerCard(
    selectedIconKey: String,
    gradient: ProfileGradient,
    onSelectIcon: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.label_icon),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(ProfileIcons.options, key = { it.key }) { option ->
                    val selected = option.key == selectedIconKey
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (selected) gradient.linearBrush()
                                else SolidColor(MaterialTheme.colorScheme.surfaceContainer),
                            )
                            .border(
                                width = if (selected) 0.dp else 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(14.dp),
                            )
                            .clickable { onSelectIcon(option.key) }
                            .testTag("profile_icon_${option.key}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = option.icon,
                            contentDescription = option.label,
                            tint = if (selected) gradient.onGradient else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun M3CleanColorPicker(
    previewName: String,
    iconKey: String,
    startArgb: Int,
    endArgb: Int,
    gradient: ProfileGradient,
    onUpdateColors: (Int, Int) -> Unit,
) {
    var editingStart by remember { mutableStateOf(true) }
    val activeArgb = if (editingStart) startArgb else endArgb
    val activeHct = remember(activeArgb) { M3ColorEngine.fromArgb(activeArgb) }

    val scheme = MaterialTheme.colorScheme
    val systemTokens = remember(scheme) {
        listOf(
            scheme.primary,
            scheme.secondary,
            scheme.tertiary,
            scheme.primaryContainer,
            scheme.secondaryContainer,
            scheme.tertiaryContainer,
        )
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Live Gradient Preview Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(gradient.linearBrush())
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = ProfileIcons.resolve(iconKey),
                        contentDescription = previewName,
                        tint = gradient.onGradient,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = previewName,
                        style = MaterialTheme.typography.titleMedium,
                        color = gradient.onGradient,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Curated Harmonious M3 Gradient Pairs
            Text(
                text = stringResource(R.string.label_pairs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(M3CleanPalette.curatedPairs, key = { it.label }) { pair ->
                    val pairGradient = ProfileGradients.fromArgb(pair.startArgb, pair.endArgb)
                    val selected = (startArgb == pair.startArgb && endArgb == pair.endArgb)
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(pairGradient.linearBrush())
                            .border(
                                width = if (selected) 2.5.dp else 0.dp,
                                color = MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(20.dp),
                            )
                            .clickable { onUpdateColors(pair.startArgb, pair.endArgb) }
                            .padding(horizontal = 14.dp)
                            .testTag("m3_pair_${pair.label}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = pair.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = pairGradient.onGradient,
                        )
                    }
                }
            }

            // Start / End Stop Selector + Swap
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StopTabChip(
                    label = stringResource(R.string.label_start_color),
                    color = Color(startArgb),
                    selected = editingStart,
                    modifier = Modifier.weight(1f),
                    tag = "m3_stop_start",
                    onClick = { editingStart = true },
                )
                StopTabChip(
                    label = stringResource(R.string.label_end_color),
                    color = Color(endArgb),
                    selected = !editingStart,
                    modifier = Modifier.weight(1f),
                    tag = "m3_stop_end",
                    onClick = { editingStart = false },
                )
                IconButton(
                    onClick = { onUpdateColors(endArgb, startArgb) },
                    modifier = Modifier.testTag("m3_swap_colors"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = stringResource(R.string.label_swap),
                        tint = gradient.accent,
                    )
                }
            }

            // Dynamic Material You System Swatches
            Text(
                text = stringResource(R.string.label_m3_system),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(systemTokens) { tokenColor ->
                    val tokenArgb = tokenColor.toArgb()
                    val selected = tokenArgb == activeArgb
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(tokenColor)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape,
                            )
                            .clickable {
                                if (editingStart) onUpdateColors(tokenArgb, endArgb)
                                else onUpdateColors(startArgb, tokenArgb)
                            },
                    )
                }
            }

            // Clean M3 Tonal Swatch Grid
            Text(
                text = stringResource(R.string.label_swatches),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                M3CleanPalette.curatedSwatches.forEach { swatchArgb ->
                    val selected = swatchArgb == activeArgb
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color(swatchArgb))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape,
                            )
                            .clickable {
                                if (editingStart) onUpdateColors(swatchArgb, endArgb)
                                else onUpdateColors(startArgb, swatchArgb)
                            },
                    )
                }
            }

            // Subtle M3 Tone Depth Slider (Deep <-> Soft)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.label_tone),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = activeHct.tone,
                    onValueChange = { newTone ->
                        val updated = M3ColorEngine.withTone(activeArgb, newTone)
                        if (editingStart) onUpdateColors(updated, endArgb)
                        else onUpdateColors(startArgb, updated)
                    },
                    valueRange = 28f..74f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(activeArgb),
                        activeTrackColor = Color(activeArgb),
                    ),
                    modifier = Modifier.testTag("m3_tone_slider"),
                )
            }
        }
    }
}

@Composable
private fun StopTabChip(
    label: String,
    color: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    tag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(40.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.surface
                else MaterialTheme.colorScheme.surfaceContainer,
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) color else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ProfileToggleRow(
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
