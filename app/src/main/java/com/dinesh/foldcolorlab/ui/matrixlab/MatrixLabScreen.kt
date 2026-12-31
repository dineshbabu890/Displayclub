package com.dinesh.foldcolorlab.ui.matrixlab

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dinesh.foldcolorlab.color.PayloadMode
import com.dinesh.foldcolorlab.ui.FoldColorLabUiState
import com.dinesh.foldcolorlab.ui.components.HairlineCard
import com.dinesh.foldcolorlab.ui.components.HairlineChip
import com.dinesh.foldcolorlab.ui.components.SectionHeader
import com.dinesh.foldcolorlab.ui.theme.AmoledColors
import java.util.Locale

@Composable
fun MatrixLabScreen(
    state: FoldColorLabUiState,
    serviceCallCommand: String,
    onSetPayloadMode: (PayloadMode) -> Unit,
    onToggleShellFallback: (Boolean) -> Unit,
    onToggleExpertOverride: (Boolean) -> Unit,
    onRunSelfTest: () -> Unit,
    onApplyRawMatrix: (List<Float>) -> Unit,
    onResetIdentity: () -> Unit
) {
    val context = LocalContext.current
    val cells = remember { mutableStateListOf(*Array(16) { "0.0000" }) }

    LaunchedEffect(state.currentMatrix) {
        // Display in row-major visual order [row, col]
        for (row in 0 until 4) {
            for (col in 0 until 4) {
                cells[row * 4 + col] = "%.4f".format(Locale.US, state.currentMatrix[row, col])
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HairlineCard {
                SectionHeader("SurfaceFlinger 1015 Payload Format")
                Text(
                    text = "Verified default: mat4 (16 floats, col-major). Stock Android reads 16 floats — the legacy 12-float compat option is locked unless Expert Override is enabled.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PayloadMode.entries.forEach { mode ->
                        val isLegacy = mode == PayloadMode.MAT3X4_12_COL_MAJOR
                        val locked = isLegacy && !state.prefs.expertOverride
                        HairlineChip(
                            text = if (locked) "${mode.label} (Expert Override required)" else mode.label,
                            selected = state.prefs.payloadMode == mode,
                            onClick = { if (!locked) onSetPayloadMode(mode) },
                            accent = if (isLegacy) AmoledColors.Caution else AmoledColors.Accent,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onRunSelfTest,
                    enabled = !state.selfTestRunning,
                    colors = ButtonDefaults.buttonColors(containerColor = AmoledColors.Accent),
                    modifier = Modifier.fillMaxWidth().height(38.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = AmoledColors.Black, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (state.selfTestRunning) "Running 2s Warm Shift..." else "1-Tap Matrix Format Self-Test (2s)",
                        style = MaterialTheme.typography.labelMedium.copy(color = AmoledColors.Black)
                    )
                }
            }
        }

        item {
            HairlineCard {
                SectionHeader(
                    title = "Raw 4×4 Matrix Lab (Row-Major View)",
                    trailing = {
                        Text(
                            text = "10s auto-revert",
                            style = MaterialTheme.typography.labelSmall.copy(color = AmoledColors.Caution)
                        )
                    }
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val rowLabels = listOf("R", "G", "B", "W")
                    for (row in 0 until 4) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = rowLabels[row],
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = when (row) {
                                        0 -> AmoledColors.ChannelR
                                        1 -> AmoledColors.ChannelG
                                        2 -> AmoledColors.ChannelB
                                        else -> AmoledColors.TextSecondary
                                    }
                                ),
                                modifier = Modifier.width(14.dp)
                            )
                            for (col in 0 until 4) {
                                val idx = row * 4 + col
                                OutlinedTextField(
                                    value = cells[idx],
                                    onValueChange = { cells[idx] = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = AmoledColors.TextPrimary
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onResetIdentity,
                        border = BorderStroke(0.75.dp, AmoledColors.HairlineStrong),
                        modifier = Modifier.weight(1f).height(38.dp)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, null, tint = AmoledColors.TextPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Identity", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = {
                            // Convert edited row-major grid back to column-major 16-float list
                            val colMajor = FloatArray(16)
                            for (row in 0 until 4) {
                                for (col in 0 until 4) {
                                    val parsed = cells[row * 4 + col].toFloatOrNull() ?: if (row == col) 1f else 0f
                                    colMajor[col * 4 + row] = parsed
                                }
                            }
                            onApplyRawMatrix(colMajor.toList())
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AmoledColors.Accent),
                        modifier = Modifier.weight(1f).height(38.dp)
                    ) {
                        Text("Apply Matrix", style = MaterialTheme.typography.labelMedium.copy(color = AmoledColors.Black))
                    }
                }
            }
        }

        item {
            HairlineCard {
                SectionHeader("Copyable Termux / Root Command")
                Text(
                    text = serviceCallCommand,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        color = AmoledColors.TextPrimary
                    ),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("SurfaceFlinger 1015", serviceCallCommand))
                    },
                    border = BorderStroke(0.75.dp, AmoledColors.HairlineStrong),
                    modifier = Modifier.fillMaxWidth().height(36.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, null, tint = AmoledColors.Accent, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Command", style = MaterialTheme.typography.labelMedium.copy(color = AmoledColors.Accent))
                }
            }
        }

        item {
            HairlineCard {
                SectionHeader("Debug & Safety Overrides")
                ToggleRow(
                    title = "Shell fallback (`service call`)",
                    subtitle = "Bypass libsu RootService Binder IPC for debugging",
                    checked = state.prefs.useShellFallback,
                    onCheckedChange = onToggleShellFallback
                )
                Spacer(Modifier.height(8.dp))
                ToggleRow(
                    title = "Expert Override (disable floor < 0.20)",
                    subtitle = "Allow extreme dim matrices; 10s auto-revert stays active",
                    checked = state.prefs.expertOverride,
                    onCheckedChange = onToggleExpertOverride
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AmoledColors.Black,
                checkedTrackColor = AmoledColors.Accent,
                uncheckedThumbColor = AmoledColors.TextSecondary,
                uncheckedTrackColor = AmoledColors.Hairline
            )
        )
    }
}
