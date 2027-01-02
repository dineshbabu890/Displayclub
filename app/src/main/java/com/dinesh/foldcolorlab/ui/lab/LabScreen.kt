package com.dinesh.foldcolorlab.ui.lab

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dinesh.foldcolorlab.color.PayloadMode
import com.dinesh.foldcolorlab.root.CapabilityItem
import com.dinesh.foldcolorlab.root.ConflictWarning
import com.dinesh.foldcolorlab.root.PipelineLayer
import com.dinesh.foldcolorlab.ui.FoldColorLabUiState
import com.dinesh.foldcolorlab.ui.components.HairlineCard
import com.dinesh.foldcolorlab.ui.components.HairlineChip
import com.dinesh.foldcolorlab.ui.components.SectionHeader
import com.dinesh.foldcolorlab.ui.matrixlab.MatrixLabScreen
import com.dinesh.foldcolorlab.ui.probe.ProbeScreen
import com.dinesh.foldcolorlab.ui.theme.AmoledColors

private enum class LabSection(val label: String) {
    PASSPORT("Passport"),
    MATRIX("Matrix"),
    SYSTEM("System")
}

/**
 * DisplayClub 3.0 Lab Workspace.
 * Consolidates Hardware Passport, Live Colour Pipeline Monitor, Conflict Detector,
 * Raw Matrix Editor, Samsung System Controls, and Read-Only Hardware Probe.
 */
@Composable
fun LabScreen(
    state: FoldColorLabUiState,
    passportItems: List<CapabilityItem>,
    pipelineLayers: List<PipelineLayer>,
    conflicts: List<ConflictWarning>,
    serviceCallCommand: String,
    onOpenPatterns: () -> Unit,
    onSetPayloadMode: (PayloadMode) -> Unit,
    onToggleShellFallback: (Boolean) -> Unit,
    onToggleExpertOverride: (Boolean) -> Unit,
    onRunSelfTest: () -> Unit,
    onApplyRawMatrix: (List<Float>) -> Unit,
    onResetIdentity: () -> Unit,
    onRefreshSamsung: () -> Unit,
    onSetScreenMode: (Int) -> Unit,
    onSetVividness: (Int) -> Unit,
    onSetWhiteBalance: (Int, Int, Int) -> Unit,
    onToggleCmdColorDisplay: (Boolean) -> Unit,
    onApplyCmdSaturation: (Int) -> Unit,
    onRunProbe: () -> Unit,
    onGetProbeReport: () -> String
) {
    var section by rememberSaveable { mutableStateOf(LabSection.PASSPORT) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LabSection.entries.forEach { item ->
                HairlineChip(
                    text = item.label,
                    selected = section == item,
                    onClick = { section = item },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        when (section) {
            LabSection.PASSPORT -> PassportPane(
                passportItems = passportItems,
                pipelineLayers = pipelineLayers,
                conflicts = conflicts,
                onOpenPatterns = onOpenPatterns
            )
            LabSection.MATRIX -> MatrixLabScreen(
                state = state,
                serviceCallCommand = serviceCallCommand,
                onSetPayloadMode = onSetPayloadMode,
                onToggleShellFallback = onToggleShellFallback,
                onToggleExpertOverride = onToggleExpertOverride,
                onRunSelfTest = onRunSelfTest,
                onApplyRawMatrix = onApplyRawMatrix,
                onResetIdentity = onResetIdentity
            )
            LabSection.SYSTEM -> ProbeScreen(
                state = state,
                onRefreshSamsung = onRefreshSamsung,
                onSetScreenMode = onSetScreenMode,
                onSetVividness = onSetVividness,
                onSetWhiteBalance = onSetWhiteBalance,
                onToggleCmdColorDisplay = onToggleCmdColorDisplay,
                onApplyCmdSaturation = onApplyCmdSaturation,
                onRunProbe = onRunProbe,
                onGetProbeReport = onGetProbeReport
            )
        }
    }
}

@Composable
private fun PassportPane(
    passportItems: List<CapabilityItem>,
    pipelineLayers: List<PipelineLayer>,
    conflicts: List<ConflictWarning>,
    onOpenPatterns: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HairlineCard {
                SectionHeader(
                    title = "Hardware Passport",
                    trailing = {
                        OutlinedButton(
                            onClick = onOpenPatterns,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.75.dp, AmoledColors.HairlineStrong),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Icon(Icons.Rounded.GridView, null, tint = AmoledColors.TextPrimary, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Test Cards", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                )
                Text(
                    text = "Read-only capability report separating detected, applied, and unknown states. Never assumes unverified hardware LUTs.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
                passportItems.forEach { item ->
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(item.label, style = MaterialTheme.typography.bodySmall)
                            Text(
                                item.status,
                                style = MaterialTheme.typography.labelSmall.copy(color = AmoledColors.Accent)
                            )
                        }
                        Text(item.value, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        item {
            HairlineCard {
                SectionHeader("Live Colour Pipeline Monitor")
                pipelineLayers.forEach { layer ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(layer.layer, style = MaterialTheme.typography.bodySmall)
                        Text(
                            layer.state,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (layer.isWarning) AmoledColors.Caution else AmoledColors.TextPrimary
                            )
                        )
                    }
                }
            }
        }

        if (conflicts.isNotEmpty()) {
            item {
                HairlineCard(borderColor = AmoledColors.Caution.copy(alpha = 0.5f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, null, tint = AmoledColors.Caution, modifier = Modifier.size(18.dp))
                        SectionHeader("Colour Conflict Detector")
                    }
                    conflicts.forEach { conflict ->
                        Text(conflict.title, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            conflict.detail,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}
