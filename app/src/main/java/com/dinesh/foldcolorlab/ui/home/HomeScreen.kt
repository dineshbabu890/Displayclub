package com.dinesh.foldcolorlab.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.dinesh.foldcolorlab.data.ColorProfile
import com.dinesh.foldcolorlab.data.PanelTarget
import com.dinesh.foldcolorlab.root.ConflictWarning
import com.dinesh.foldcolorlab.root.RootState
import com.dinesh.foldcolorlab.root.SamsungSettingsBackend
import com.dinesh.foldcolorlab.ui.FoldColorLabUiState
import com.dinesh.foldcolorlab.ui.components.HairlineCard
import com.dinesh.foldcolorlab.ui.components.HairlineChip
import com.dinesh.foldcolorlab.ui.components.SectionHeader
import com.dinesh.foldcolorlab.ui.theme.AmoledColors

/**
 * DisplayClub 3.0 Home Screen.
 * Immediately answers: active display, active profile, root service health,
 * Samsung screen mode, and how to change or safely recover the display.
 */
@Composable
fun HomeScreen(
    state: FoldColorLabUiState,
    conflicts: List<ConflictWarning>,
    onSelectProfile: (ColorProfile, PanelTarget?) -> Unit,
    onOpenLooks: () -> Unit,
    onOpenTune: () -> Unit,
    onOpenPatterns: () -> Unit,
    onOpenLab: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onPanicReset: () -> Unit,
    onRestoreBaseline: () -> Unit
) {
    val isWide = LocalConfiguration.current.screenWidthDp >= 600
    val activeId = when {
        state.prefs.linkedPanels -> state.prefs.activeProfileId
        state.activePanel.panelType == PanelTarget.COVER -> state.prefs.coverProfileId
        else -> state.prefs.innerProfileId
    }
    val activeProfile = state.profiles.firstOrNull { it.id == activeId }

    if (isWide) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LazyColumn(
                modifier = Modifier.weight(1.1f),
                contentPadding = PaddingValues(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item { HeroSummaryCard(state, activeProfile, onOpenLooks, onOpenTune) }
                item { QuickLooksStrip(state, activeId, onSelectProfile) }
                if (conflicts.isNotEmpty()) {
                    item { ConflictsCard(conflicts, onOpenLab) }
                }
            }
            LazyColumn(
                modifier = Modifier.weight(0.9f),
                contentPadding = PaddingValues(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item { SystemSnapshotCard(state, onOpenLab, onOpenPatterns, onOpenOnboarding) }
                item { RecoveryCard(onPanicReset, onRestoreBaseline, state.prefs.samsungBaseline != null) }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { HeroSummaryCard(state, activeProfile, onOpenLooks, onOpenTune) }
            if (conflicts.isNotEmpty()) {
                item { ConflictsCard(conflicts, onOpenLab) }
            }
            item { QuickLooksStrip(state, activeId, onSelectProfile) }
            item { SystemSnapshotCard(state, onOpenLab, onOpenPatterns, onOpenOnboarding) }
            item { RecoveryCard(onPanicReset, onRestoreBaseline, state.prefs.samsungBaseline != null) }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HeroSummaryCard(
    state: FoldColorLabUiState,
    activeProfile: ColorProfile?,
    onOpenLooks: () -> Unit,
    onOpenTune: () -> Unit
) {
    HairlineCard {
        Text(
            text = "DISPLAYCLUB",
            style = MaterialTheme.typography.labelSmall.copy(color = AmoledColors.Accent)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Your display, under control.",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${state.activePanel.panelType.label} Display · ${state.activePanel.physicalWidth}×${state.activePanel.physicalHeight}",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(AmoledColors.SecondarySurface)
                .padding(14.dp)
        ) {
            Column {
                Text(
                    text = "ACTIVE LOOK",
                    style = MaterialTheme.typography.labelSmall
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = activeProfile?.name ?: "Stock Bypass",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = activeProfile?.category ?: "Stock",
                        style = MaterialTheme.typography.labelSmall.copy(color = AmoledColors.Accent)
                    )
                }
                if (!activeProfile?.description.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = activeProfile?.description.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onOpenLooks,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AmoledColors.Accent),
                modifier = Modifier.weight(1f).height(44.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = AmoledColors.Black, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Choose Look", style = MaterialTheme.typography.labelMedium.copy(color = AmoledColors.Black))
            }
            OutlinedButton(
                onClick = onOpenTune,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(0.75.dp, AmoledColors.HairlineStrong),
                modifier = Modifier.weight(1f).height(44.dp)
            ) {
                Icon(Icons.Rounded.Tune, null, tint = AmoledColors.TextPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Tune", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun QuickLooksStrip(
    state: FoldColorLabUiState,
    activeId: String,
    onSelectProfile: (ColorProfile, PanelTarget?) -> Unit
) {
    val favorites = state.profiles.filter { it.isFavorite }.ifEmpty { state.profiles.take(5) }
    HairlineCard {
        SectionHeader("Quick Switch")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            favorites.forEach { profile ->
                HairlineChip(
                    text = profile.name,
                    selected = profile.id == activeId,
                    onClick = { onSelectProfile(profile, null) }
                )
            }
        }
    }
}

@Composable
private fun SystemSnapshotCard(
    state: FoldColorLabUiState,
    onOpenLab: () -> Unit,
    onOpenPatterns: () -> Unit,
    onOpenOnboarding: () -> Unit
) {
    val rootLabel = when (state.rootState) {
        RootState.ACTIVE_BINDER -> "Connected (Binder IPC)"
        RootState.ACTIVE_SHELL_ONLY -> "Shell available"
        RootState.CHECKING -> "Checking..."
        RootState.INACTIVE -> "Not active"
    }
    val modeName = SamsungSettingsBackend.SCREEN_MODES
        .firstOrNull { it.first == state.samsungSettings.screenMode }?.second ?: "Unknown"

    HairlineCard {
        SectionHeader(
            title = "Display Snapshot",
            trailing = {
                TextButton(onClick = onOpenOnboarding, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
                    Icon(Icons.Rounded.HelpOutline, null, tint = AmoledColors.TextSecondary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Guide", style = MaterialTheme.typography.labelSmall)
                }
            }
        )
        SnapshotRow("Root service", rootLabel)
        SnapshotRow("Samsung mode", "$modeName · Vividness ${state.samsungSettings.vividnessIntensity ?: "?"}")
        SnapshotRow("Panel matching", if (state.prefs.linkedPanels) "Linked (same on both)" else "Separate Cover / Inner")
        SnapshotRow(
            "Gamut status",
            if (state.clippingReport.isClean) "Clean (no matrix clipping)"
            else "Check Lab — clipping detected"
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onOpenPatterns,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.75.dp, AmoledColors.HairlineStrong),
                modifier = Modifier.weight(1f).height(40.dp)
            ) {
                Icon(Icons.Rounded.GridView, null, tint = AmoledColors.TextPrimary, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("Test Cards", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = onOpenLab,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.75.dp, AmoledColors.HairlineStrong),
                modifier = Modifier.weight(1f).height(40.dp)
            ) {
                Text("Open Lab", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun SnapshotRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Text(value, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun ConflictsCard(
    conflicts: List<ConflictWarning>,
    onOpenLab: () -> Unit
) {
    HairlineCard(borderColor = AmoledColors.Caution.copy(alpha = 0.45f)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.WarningAmber, null, tint = AmoledColors.Caution, modifier = Modifier.size(18.dp))
            Text(
                text = "${conflicts.size} Pipeline Notice${if (conflicts.size > 1) "s" else ""}",
                style = MaterialTheme.typography.titleMedium.copy(color = AmoledColors.Caution)
            )
        }
        Spacer(Modifier.height(6.dp))
        conflicts.take(2).forEach { w ->
            Text(w.title, style = MaterialTheme.typography.bodyMedium)
            Text(w.detail, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 6.dp))
        }
        TextButton(onClick = onOpenLab, contentPadding = PaddingValues(0.dp)) {
            Text("Inspect in Lab →", style = MaterialTheme.typography.labelMedium.copy(color = AmoledColors.Accent))
        }
    }
}

@Composable
private fun RecoveryCard(
    onPanicReset: () -> Unit,
    onRestoreBaseline: () -> Unit,
    hasBaseline: Boolean
) {
    HairlineCard {
        SectionHeader("Protection & Recovery")
        Text(
            text = "Emergency actions live here so they never get tapped by mistake while choosing looks.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        OutlinedButton(
            onClick = onPanicReset,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(0.75.dp, AmoledColors.Danger.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth().height(42.dp)
        ) {
            Icon(Icons.Rounded.PowerSettingsNew, null, tint = AmoledColors.Danger, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                "Clear Display Matrix (Bypass)",
                style = MaterialTheme.typography.labelMedium.copy(color = AmoledColors.Danger)
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onRestoreBaseline,
            enabled = hasBaseline,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(0.75.dp, AmoledColors.HairlineStrong),
            modifier = Modifier.fillMaxWidth().height(42.dp)
        ) {
            Icon(Icons.Rounded.Restore, null, tint = AmoledColors.TextPrimary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                if (hasBaseline) "Restore Captured Samsung Settings" else "No Baseline Captured Yet",
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}
