package com.dinesh.foldcolorlab.ui.probe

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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.dinesh.foldcolorlab.root.SamsungSettingsBackend
import com.dinesh.foldcolorlab.ui.FoldColorLabUiState
import com.dinesh.foldcolorlab.ui.components.HairlineCard
import com.dinesh.foldcolorlab.ui.components.HairlineChip
import com.dinesh.foldcolorlab.ui.components.PrecisionSlider
import com.dinesh.foldcolorlab.ui.components.SectionHeader
import com.dinesh.foldcolorlab.ui.theme.AmoledColors

@Composable
fun ProbeScreen(
    state: FoldColorLabUiState,
    onRefreshSamsung: () -> Unit,
    onSetScreenMode: (Int) -> Unit,
    onSetVividness: (Int) -> Unit,
    onApplyNaturalStep: (Int) -> Unit,
    onSetWhiteBalance: (Int, Int, Int) -> Unit,
    onToggleCmdColorDisplay: (Boolean) -> Unit,
    onApplyCmdSaturation: (Int) -> Unit,
    onRunProbe: () -> Unit,
    onGetProbeReport: () -> String
) {
    val context = LocalContext.current
    val ss = state.samsungSettings
    var cmdSat by remember { mutableFloatStateOf(100f) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HairlineCard {
                SectionHeader(
                    title = "Samsung One UI 9 Display Keys",
                    trailing = {
                        OutlinedButton(
                            onClick = onRefreshSamsung,
                            border = BorderStroke(0.75.dp, AmoledColors.HairlineStrong),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, null, tint = AmoledColors.TextPrimary, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Read", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                )
                Text(
                    text = "screen_mode_setting = ${ss.screenMode ?: "null"} · ${ss.vividnessKeyUsed} = ${ss.vividnessIntensity ?: "null"} · Extra Dim = ${ss.extraDimActive ?: "null"} (${ss.extraDimLevel ?: "-"})",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SamsungSettingsBackend.SCREEN_MODES.forEach { (code, label) ->
                        HairlineChip(
                            text = label,
                            selected = ss.screenMode == code,
                            onClick = { onSetScreenMode(code) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Vividness (${ss.vividnessKeyUsed})", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0..2).forEach { level ->
                        HairlineChip(
                            text = "Step $level",
                            selected = ss.vividnessIntensity == level,
                            onClick = { onSetVividness(level) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Natural Intensity (switches to Natural mode + matrix sat)",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val naturalSatSteps = listOf(0 to 1.00f, 1 to 1.025f, 2 to 1.05f)
                    naturalSatSteps.forEach { (step, targetSat) ->
                        val isActive = ss.screenMode == 3 &&
                            kotlin.math.abs(state.currentParams.saturation - targetSat) < 0.005f
                        HairlineChip(
                            text = "Step $step",
                            selected = isActive,
                            onClick = { onApplyNaturalStep(step) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "One UI RGB WB: R=${ss.tempRed ?: 0} G=${ss.tempGreen ?: 0} B=${ss.tempBlue ?: 0}",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HairlineChip(
                        text = "Reset 0/0/0",
                        selected = ss.tempRed == 0 && ss.tempGreen == 0 && ss.tempBlue == 0,
                        onClick = { onSetWhiteBalance(0, 0, 0) },
                        modifier = Modifier.weight(1f)
                    )
                    HairlineChip(
                        text = "Warm 0/-2/-4",
                        selected = false,
                        onClick = { onSetWhiteBalance(0, -2, -4) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            HairlineCard {
                SectionHeader("Optional `cmd color_display` (Off by Default)")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("Enable `cmd color_display` Saturation", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Watchdog conflict note: registers competing {android=0} matrix against SurfaceFlinger 1015. Prefer matrix-native saturation in Studio.",
                            style = MaterialTheme.typography.bodySmall.copy(color = AmoledColors.Caution)
                        )
                    }
                    Switch(
                        checked = state.prefs.cmdColorDisplayEnabled,
                        onCheckedChange = onToggleCmdColorDisplay,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AmoledColors.Black,
                            checkedTrackColor = AmoledColors.Caution
                        )
                    )
                }
                if (state.prefs.cmdColorDisplayEnabled) {
                    Spacer(Modifier.height(8.dp))
                    PrecisionSlider(
                        label = "cmd saturation (AOSP 0–100%)",
                        helperText = "Verify exact firmware behavior via `cmd color_display help` below",
                        value = cmdSat,
                        valueRange = 0f..100f,
                        formattedValue = "${cmdSat.toInt()}%",
                        defaultValue = 100f,
                        accentColor = AmoledColors.Caution,
                        onValueChange = { cmdSat = it }
                    )
                    OutlinedButton(
                        onClick = { onApplyCmdSaturation(cmdSat.toInt()) },
                        border = BorderStroke(0.75.dp, AmoledColors.Caution),
                        modifier = Modifier.fillMaxWidth().height(34.dp)
                    ) {
                        Text("Apply cmd color_display", style = MaterialTheme.typography.labelSmall.copy(color = AmoledColors.Caution))
                    }
                }
            }
        }

        item {
            HairlineCard {
                SectionHeader("Read-Only Hardware Probe")
                Text(
                    text = "Inspects dumpsys color_display, display settings, /sys/class/lcd/panel/, and display services. Vendor binder codes (1022, 1023, etc.) are probe-only and never auto-fired.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onRunProbe,
                        enabled = !state.probeLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = AmoledColors.Accent),
                        modifier = Modifier.weight(1f).height(38.dp)
                    ) {
                        Icon(Icons.Rounded.Search, null, tint = AmoledColors.Black, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            if (state.probeLoading) "Probing..." else "Run Safe Probe",
                            style = MaterialTheme.typography.labelMedium.copy(color = AmoledColors.Black)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val report = onGetProbeReport()
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("FoldColorLab Probe", report))
                        },
                        enabled = state.probeSections.isNotEmpty(),
                        border = BorderStroke(0.75.dp, AmoledColors.HairlineStrong),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, tint = AmoledColors.Accent, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy", style = MaterialTheme.typography.labelMedium.copy(color = AmoledColors.Accent))
                    }
                }
            }
        }

        items(state.probeSections) { section ->
            HairlineCard {
                SectionHeader(section.title)
                Text(
                    text = section.content,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        color = AmoledColors.TextPrimary
                    )
                )
            }
        }
    }
}
