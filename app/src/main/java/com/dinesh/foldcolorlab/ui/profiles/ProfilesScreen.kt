package com.dinesh.foldcolorlab.ui.profiles

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dinesh.foldcolorlab.data.ColorProfile
import com.dinesh.foldcolorlab.data.PanelTarget
import com.dinesh.foldcolorlab.data.StarterPresets
import com.dinesh.foldcolorlab.ui.FoldColorLabUiState
import com.dinesh.foldcolorlab.ui.components.HairlineCard
import com.dinesh.foldcolorlab.ui.components.HairlineChip
import com.dinesh.foldcolorlab.ui.components.SectionHeader
import com.dinesh.foldcolorlab.ui.theme.AmoledColors

@Composable
fun ProfilesScreen(
    state: FoldColorLabUiState,
    onSelectProfile: (ColorProfile, PanelTarget?) -> Unit,
    onDuplicate: (ColorProfile) -> Unit,
    onRename: (ColorProfile, String) -> Unit,
    onToggleFavorite: (ColorProfile) -> Unit,
    onOverwrite: (ColorProfile) -> Unit,
    onDelete: (ColorProfile) -> Unit,
    onSetAutoSwitch: (Boolean) -> Unit,
    onSetReassert: (Boolean) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Unit
) {
    val context = LocalContext.current
    var renameTarget by remember { mutableStateOf<ColorProfile?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            HairlineCard {
                SectionHeader("Dual-Screen Auto Switcher")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("Cover ↔ Inner Monitor Service", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Listens to DisplayListener & SCREEN_ON (no polling). Includes Panic Reset notification.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = state.prefs.autoSwitchEnabled,
                        onCheckedChange = onSetAutoSwitch,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AmoledColors.Black,
                            checkedTrackColor = AmoledColors.Accent
                        )
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("Re-assert on Mode / Eye Comfort Change", style = MaterialTheme.typography.bodyMedium)
                        Text("Re-applies matrix if One UI resets display mode", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = state.prefs.reassertOnModeChange,
                        onCheckedChange = onSetReassert,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AmoledColors.Black,
                            checkedTrackColor = AmoledColors.Accent
                        )
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val json = onExportJson()
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("FoldColorLab Profiles", json))
                        },
                        border = BorderStroke(0.75.dp, AmoledColors.HairlineStrong),
                        modifier = Modifier.weight(1f).height(34.dp)
                    ) {
                        Icon(Icons.Rounded.Upload, null, tint = AmoledColors.Accent, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy JSON", style = MaterialTheme.typography.labelSmall.copy(color = AmoledColors.Accent))
                    }
                    OutlinedButton(
                        onClick = { showImportDialog = true },
                        border = BorderStroke(0.75.dp, AmoledColors.HairlineStrong),
                        modifier = Modifier.weight(1f).height(34.dp)
                    ) {
                        Icon(Icons.Rounded.Download, null, tint = AmoledColors.TextPrimary, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import JSON", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        items(state.profiles, key = { it.id }) { profile ->
            val isCoverBound = state.prefs.coverProfileId == profile.id
            val isInnerBound = state.prefs.innerProfileId == profile.id
            val borderColor = when {
                isCoverBound || isInnerBound -> AmoledColors.Accent.copy(alpha = 0.7f)
                else -> AmoledColors.Hairline
            }
            HairlineCard(borderColor = borderColor) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.name, style = MaterialTheme.typography.titleMedium)
                        if (profile.description.isNotBlank()) {
                            Text(profile.description, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    IconButton(onClick = { onToggleFavorite(profile) }) {
                        Icon(
                            if (profile.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = "Favorite",
                            tint = if (profile.isFavorite) AmoledColors.Caution else AmoledColors.TextMuted
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HairlineChip(
                        text = if (isCoverBound) "Cover ✓" else "→ Cover",
                        selected = isCoverBound,
                        onClick = { onSelectProfile(profile, PanelTarget.COVER) },
                        modifier = Modifier.weight(1f)
                    )
                    HairlineChip(
                        text = if (isInnerBound) "Inner ✓" else "→ Inner",
                        selected = isInnerBound,
                        onClick = { onSelectProfile(profile, PanelTarget.INNER) },
                        modifier = Modifier.weight(1f)
                    )
                    HairlineChip(
                        text = "Both",
                        selected = isCoverBound && isInnerBound,
                        onClick = { onSelectProfile(profile, PanelTarget.BOTH) },
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row {
                        IconButton(onClick = { onDuplicate(profile) }) {
                            Icon(Icons.Rounded.ContentCopy, "Duplicate", tint = AmoledColors.TextSecondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { renameTarget = profile }) {
                            Icon(Icons.Rounded.Edit, "Rename", tint = AmoledColors.TextSecondary, modifier = Modifier.size(18.dp))
                        }
                        if (profile.id != StarterPresets.ID_STOCK_BYPASS) {
                            IconButton(onClick = { onDelete(profile) }) {
                                Icon(Icons.Rounded.Delete, "Delete", tint = AmoledColors.Danger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    if (!profile.params.isStockBypass) {
                        TextButton(onClick = { onOverwrite(profile) }) {
                            Text("Update w/ Live", style = MaterialTheme.typography.labelSmall.copy(color = AmoledColors.Accent))
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        var newName by remember { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = AmoledColors.CardBg,
            title = { Text("Rename Profile") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRename(target, newName)
                        renameTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmoledColors.Accent)
                ) {
                    Text("Save", color = AmoledColors.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel", color = AmoledColors.TextSecondary)
                }
            }
        )
    }

    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = AmoledColors.CardBg,
            title = { Text("Import Profiles JSON (v1)") },
            text = {
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    label = { Text("Paste exported JSON") },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportJson(jsonInput)
                        showImportDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmoledColors.Accent)
                ) {
                    Text("Import", color = AmoledColors.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Cancel", color = AmoledColors.TextSecondary)
                }
            }
        )
    }
}
