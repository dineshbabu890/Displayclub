package com.dinesh.foldcolorlab.ui.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.dinesh.foldcolorlab.color.ColorCalibrationParams
import com.dinesh.foldcolorlab.color.LuminanceMode
import com.dinesh.foldcolorlab.data.ColorProfile
import com.dinesh.foldcolorlab.data.PanelTarget
import com.dinesh.foldcolorlab.ui.FoldColorLabUiState
import com.dinesh.foldcolorlab.ui.components.HairlineCard
import com.dinesh.foldcolorlab.ui.components.HairlineChip
import com.dinesh.foldcolorlab.ui.components.PrecisionSlider
import com.dinesh.foldcolorlab.ui.components.SectionHeader
import com.dinesh.foldcolorlab.ui.theme.AmoledColors
import java.util.Locale

@Composable
fun StudioScreen(
    state: FoldColorLabUiState,
    onUpdateParams: ((ColorCalibrationParams) -> ColorCalibrationParams) -> Unit,
    onSelectProfile: (ColorProfile, PanelTarget?) -> Unit,
    onResetIdentity: () -> Unit,
    onSaveAsProfile: (String, String, PanelTarget) -> Unit,
    onOpenPatterns: () -> Unit,
    onToggleLinked: (Boolean) -> Unit,
    onToggleSimpleMode: (Boolean) -> Unit,
    onHoldBypassChange: (Boolean) -> Unit
) {
    val isInnerWide = LocalConfiguration.current.screenWidthDp >= 600
    var showSaveDialog by remember { mutableStateOf(false) }

    val params = state.currentParams
    val simpleMode = state.prefs.simpleMode

    if (isInnerWide) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LazyColumn(
                modifier = Modifier.weight(1.1f),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { QuickPresetsCard(state, onSelectProfile) }
                item { SimpleAdvancedToggleCard(simpleMode, onToggleSimpleMode) }
                if (simpleMode) {
                    item { SimpleTuneCard(params, onUpdateParams) }
                } else {
                    item { TemperatureCard(params, onUpdateParams) }
                    item { RgbGainCard(params, onUpdateParams) }
                    item { SaturationCard(params, onUpdateParams) }
                    item { ContrastBlackFloorCard(params, onUpdateParams) }
                }
            }
            LazyColumn(
                modifier = Modifier.weight(0.9f),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { PanelStatusCard(state, onToggleLinked, onOpenPatterns) }
                item {
                    LiveColorPreviewCard(
                        state = state,
                        onResetIdentity = onResetIdentity,
                        onOpenSave = { showSaveDialog = true },
                        onHoldBypassChange = onHoldBypassChange
                    )
                }
                if (!simpleMode) {
                    item { CrossChannelMixerCard(params, onUpdateParams) }
                }
                state.safetyBanner?.let { msg ->
                    item { SafetyBannerCard(msg) }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { QuickPresetsCard(state, onSelectProfile) }
            state.safetyBanner?.let { msg ->
                item { SafetyBannerCard(msg) }
            }
            item {
                LiveColorPreviewCard(
                    state = state,
                    onResetIdentity = onResetIdentity,
                    onOpenSave = { showSaveDialog = true },
                    onHoldBypassChange = onHoldBypassChange
                )
            }
            item { SimpleAdvancedToggleCard(simpleMode, onToggleSimpleMode) }
            if (simpleMode) {
                item { SimpleTuneCard(params, onUpdateParams) }
            } else {
                item { TemperatureCard(params, onUpdateParams) }
                item { RgbGainCard(params, onUpdateParams) }
                item { SaturationCard(params, onUpdateParams) }
                item { CrossChannelMixerCard(params, onUpdateParams) }
                item { ContrastBlackFloorCard(params, onUpdateParams) }
            }
            item { PanelStatusCard(state, onToggleLinked, onOpenPatterns) }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showSaveDialog) {
        SaveProfileDialog(
            defaultTarget = state.activePanel.panelType,
            onDismiss = { showSaveDialog = false },
            onSave = { name, desc, target ->
                onSaveAsProfile(name, desc, target)
                showSaveDialog = false
            }
        )
    }
}

@Composable
private fun QuickPresetsCard(
    state: FoldColorLabUiState,
    onSelectProfile: (ColorProfile, PanelTarget?) -> Unit
) {
    val activeId = when {
        state.prefs.linkedPanels -> state.prefs.activeProfileId
        state.activePanel.panelType == PanelTarget.COVER -> state.prefs.coverProfileId
        else -> state.prefs.innerProfileId
    }
    val activeProfile = state.profiles.firstOrNull { it.id == activeId }
    val quickList = state.profiles.filter { it.isFavorite }.ifEmpty { state.profiles.take(5) }

    HairlineCard {
        SectionHeader(
            title = "1-Tap Color Looks",
            trailing = {
                Text(
                    text = activeProfile?.name ?: "Custom",
                    style = MaterialTheme.typography.labelSmall.copy(color = AmoledColors.Accent)
                )
            }
        )
        Text(
            text = activeProfile?.description ?: "Tap any look below to preview it instantly on your screen.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(bottom = 10.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickList.forEach { profile ->
                val selected = profile.id == activeId
                val shortLabel = when (profile.name) {
                    "Pure Reference" -> "Reference"
                    "Soft Neutral" -> "Soft"
                    "Natural Vivid" -> "Natural+"
                    "Stock Bypass" -> "Stock"
                    else -> profile.name
                }
                HairlineChip(
                    text = if (profile.recommendedVividness != null && profile.recommendedVividness > 0) {
                        "$shortLabel · V${profile.recommendedVividness}"
                    } else shortLabel,
                    selected = selected,
                    onClick = { onSelectProfile(profile, null) }
                )
            }
        }
    }
}

@Composable
private fun SimpleAdvancedToggleCard(
    simpleMode: Boolean,
    onToggleSimpleMode: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HairlineChip(
            text = "Simple Sliders",
            selected = simpleMode,
            onClick = { onToggleSimpleMode(true) },
            modifier = Modifier.weight(1f)
        )
        HairlineChip(
            text = "Advanced Lab",
            selected = !simpleMode,
            onClick = { onToggleSimpleMode(false) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SimpleTuneCard(
    params: ColorCalibrationParams,
    onUpdateParams: ((ColorCalibrationParams) -> ColorCalibrationParams) -> Unit
) {
    // Convert green vs red gain offset into one intuitive tint slider:
    // negative = less green / slightly rosier, positive = less red / slightly cooler
    val tintBalance = (params.redGain - params.greenGain).coerceIn(-0.15f, 0.15f)

    HairlineCard {
        SectionHeader("Easy Fine-Tuning")
        PrecisionSlider(
            label = "Warmth",
            helperText = "Left = warmer & softer on eyes · Right = cooler & crisper whites",
            value = params.colorTemperatureK,
            valueRange = 3500f..8500f,
            formattedValue = when {
                params.colorTemperatureK < 6200f -> "Warm (${params.colorTemperatureK.toInt()} K)"
                params.colorTemperatureK > 6800f -> "Cool (${params.colorTemperatureK.toInt()} K)"
                else -> "Neutral (${params.colorTemperatureK.toInt()} K)"
            },
            defaultValue = 6500f,
            onValueChange = { v -> onUpdateParams { it.copy(colorTemperatureK = v, useRawMatrix = false) } }
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFFFFB066), Color(0xFFFFFFFF), Color(0xFF9AC5FF))
                    )
                )
        )
        Spacer(Modifier.height(12.dp))
        PrecisionSlider(
            label = "Color Richness",
            helperText = "Left = ultra-realistic & natural · Right = brighter & punchier",
            value = params.saturation,
            valueRange = 0.50f..1.50f,
            formattedValue = "${(params.saturation * 100).toInt()}%",
            defaultValue = 1.0f,
            onValueChange = { v -> onUpdateParams { it.copy(saturation = v, useRawMatrix = false) } }
        )
        Spacer(Modifier.height(8.dp))
        PrecisionSlider(
            label = "Green ↔ Rose Tint",
            helperText = "Move right to remove Samsung's greenish tint on grays & whites",
            value = tintBalance,
            valueRange = -0.12f..0.12f,
            formattedValue = when {
                tintBalance > 0.005f -> "+${"%.2f".format(Locale.US, tintBalance * 100)} Rose"
                tintBalance < -0.005f -> "+${"%.2f".format(Locale.US, -tintBalance * 100)} Green"
                else -> "Balanced"
            },
            defaultValue = 0f,
            accentColor = AmoledColors.ChannelG,
            onValueChange = { delta ->
                onUpdateParams {
                    it.copy(
                        redGain = (1f + delta * 0.5f).coerceIn(0.75f, 1.15f),
                        greenGain = (1f - delta * 0.5f).coerceIn(0.75f, 1.15f),
                        useRawMatrix = false
                    )
                }
            }
        )
        Spacer(Modifier.height(8.dp))
        PrecisionSlider(
            label = "Output Scale (Blacks Stay Off)",
            helperText = "Scales non-black brightness linearly while keeping #000000 pixels off",
            value = params.contrast,
            valueRange = 0.80f..1.25f,
            formattedValue = "${(params.contrast * 100).toInt()}%",
            defaultValue = 1f,
            onValueChange = { v ->
                onUpdateParams { it.copy(contrast = v, lockBlackFloor = true, useRawMatrix = false) }
            }
        )
    }
}

@Composable
private fun PanelStatusCard(
    state: FoldColorLabUiState,
    onToggleLinked: (Boolean) -> Unit,
    onOpenPatterns: () -> Unit
) {
    HairlineCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Screen: ${state.activePanel.panelType.label} Display",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (state.prefs.linkedPanels) "Same look on both Cover & Inner screens"
                    else "Separate looks for Cover & Inner screens",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            OutlinedButton(
                onClick = onOpenPatterns,
                border = BorderStroke(0.75.dp, AmoledColors.Accent),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Icon(
                    Icons.Rounded.GridView,
                    contentDescription = null,
                    tint = AmoledColors.Accent,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text("Test Cards", style = MaterialTheme.typography.labelMedium.copy(color = AmoledColors.Accent))
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HairlineChip(
                text = "Same on Both",
                selected = state.prefs.linkedPanels,
                onClick = { onToggleLinked(true) },
                modifier = Modifier.weight(1f)
            )
            HairlineChip(
                text = "Separate Cover / Inner",
                selected = !state.prefs.linkedPanels,
                onClick = { onToggleLinked(false) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun LiveColorPreviewCard(
    state: FoldColorLabUiState,
    onResetIdentity: () -> Unit,
    onOpenSave: () -> Unit,
    onHoldBypassChange: (Boolean) -> Unit
) {
    HairlineCard {
        SectionHeader(
            title = if (state.isHoldBypassActive) "Comparing · Original Samsung Stock"
            else if (state.currentParams.isStockBypass) "Currently Showing · Stock Samsung"
            else "Live Preview · Brightness ${(state.whiteLuminance * 100).toInt()}%",
            trailing = {
                val clip = state.clippingReport
                val label = when {
                    clip.hasHighlightClipping -> "Clip >100% (${(clip.maxChannelOutput * 100).toInt()}%)"
                    clip.hasShadowClipping -> "Underflow <0%"
                    clip.hasBlackLevelShift -> "Black Level Shift"
                    else -> "Gamut Clean · V${state.samsungSettings.vividnessIntensity ?: "?"}"
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (clip.isClean) AmoledColors.TextSecondary else AmoledColors.Caution
                    )
                )
            }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(0.5.dp, AmoledColors.Hairline)
        ) {
            Box(Modifier.weight(1f).fillMaxSize().background(Color.Black))
            Box(Modifier.weight(1f).fillMaxSize().background(Color(0xFF0A0A0A)))
            Box(Modifier.weight(1f).fillMaxSize().background(Color(0xFF808080)))
            Box(Modifier.weight(1f).fillMaxSize().background(Color.White))
            Box(Modifier.weight(1f).fillMaxSize().background(AmoledColors.ChannelR))
            Box(Modifier.weight(1f).fillMaxSize().background(AmoledColors.ChannelG))
            Box(Modifier.weight(1f).fillMaxSize().background(AmoledColors.ChannelB))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .border(
                        0.75.dp,
                        if (state.isHoldBypassActive) AmoledColors.Caution else AmoledColors.HairlineStrong,
                        RoundedCornerShape(999.dp)
                    )
                    .background(
                        if (state.isHoldBypassActive) AmoledColors.Caution.copy(alpha = 0.14f) else AmoledColors.Black
                    )
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                onHoldBypassChange(true)
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    onHoldBypassChange(false)
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Compare,
                        null,
                        tint = if (state.isHoldBypassActive) AmoledColors.Caution else AmoledColors.TextPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (state.isHoldBypassActive) "Stock View" else "Hold: Stock",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (state.isHoldBypassActive) AmoledColors.Caution else AmoledColors.TextPrimary
                        )
                    )
                }
            }
            OutlinedButton(
                onClick = onResetIdentity,
                border = BorderStroke(0.75.dp, AmoledColors.HairlineStrong),
                modifier = Modifier.height(36.dp),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(Icons.Rounded.RestartAlt, null, tint = AmoledColors.TextPrimary, modifier = Modifier.size(16.dp))
            }
            Button(
                onClick = onOpenSave,
                colors = ButtonDefaults.buttonColors(containerColor = AmoledColors.Accent),
                modifier = Modifier.weight(1f).height(36.dp)
            ) {
                Icon(Icons.Rounded.BookmarkAdd, null, tint = AmoledColors.Black, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Look", style = MaterialTheme.typography.labelMedium.copy(color = AmoledColors.Black))
            }
        }
    }
}

@Composable
private fun TemperatureCard(
    params: ColorCalibrationParams,
    onUpdateParams: ((ColorCalibrationParams) -> ColorCalibrationParams) -> Unit
) {
    HairlineCard {
        SectionHeader("Color Temperature (D65 Normalized)")
        PrecisionSlider(
            label = "Kelvin (1000–10000 K)",
            helperText = "6500 K is pure neutral daylight white",
            value = params.colorTemperatureK,
            valueRange = 1000f..10000f,
            formattedValue = "${params.colorTemperatureK.toInt()} K",
            defaultValue = 6500f,
            onValueChange = { v -> onUpdateParams { it.copy(colorTemperatureK = v, useRawMatrix = false) } }
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFFFF8833), Color(0xFFFFFFFF), Color(0xFF9AC5FF))
                    )
                )
        )
        Spacer(Modifier.height(10.dp))
        PrecisionSlider(
            label = "Cool-Side Amplification (>6500 K)",
            helperText = "Keeps cool whites crisp blue instead of muddy",
            value = params.coolAmplification,
            valueRange = 1.0f..3.5f,
            formattedValue = "${"%.2f".format(Locale.US, params.coolAmplification)}×",
            defaultValue = 2.5f,
            accentColor = Color(0xFF7DD3FC),
            onValueChange = { v -> onUpdateParams { it.copy(coolAmplification = v, useRawMatrix = false) } }
        )
    }
}

@Composable
private fun RgbGainCard(
    params: ColorCalibrationParams,
    onUpdateParams: ((ColorCalibrationParams) -> ColorCalibrationParams) -> Unit
) {
    HairlineCard {
        SectionHeader("Fine RGB Channel Gains")
        PrecisionSlider(
            label = "Red Gain",
            value = params.redGain,
            valueRange = 0.25f..1.5f,
            formattedValue = "%.3f".format(Locale.US, params.redGain),
            defaultValue = 1f,
            accentColor = AmoledColors.ChannelR,
            onValueChange = { v -> onUpdateParams { it.copy(redGain = v, useRawMatrix = false) } }
        )
        PrecisionSlider(
            label = "Green Gain",
            value = params.greenGain,
            valueRange = 0.25f..1.5f,
            formattedValue = "%.3f".format(Locale.US, params.greenGain),
            defaultValue = 1f,
            accentColor = AmoledColors.ChannelG,
            onValueChange = { v -> onUpdateParams { it.copy(greenGain = v, useRawMatrix = false) } }
        )
        PrecisionSlider(
            label = "Blue Gain",
            value = params.blueGain,
            valueRange = 0.25f..1.5f,
            formattedValue = "%.3f".format(Locale.US, params.blueGain),
            defaultValue = 1f,
            accentColor = AmoledColors.ChannelB,
            onValueChange = { v -> onUpdateParams { it.copy(blueGain = v, useRawMatrix = false) } }
        )
    }
}

@Composable
private fun SaturationCard(
    params: ColorCalibrationParams,
    onUpdateParams: ((ColorCalibrationParams) -> ColorCalibrationParams) -> Unit
) {
    HairlineCard {
        SectionHeader("Saturation (Matrix-Native)")
        PrecisionSlider(
            label = "Saturation",
            helperText = "Rec. 709 is best for realism; Equal 1/3 avoids green casts when boosting",
            value = params.saturation,
            valueRange = 0.0f..2.0f,
            formattedValue = "${"%.2f".format(Locale.US, params.saturation)}×",
            defaultValue = 1f,
            onValueChange = { v -> onUpdateParams { it.copy(saturation = v, useRawMatrix = false) } }
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LuminanceMode.entries.forEach { mode ->
                HairlineChip(
                    text = mode.label,
                    selected = params.luminanceMode == mode,
                    onClick = { onUpdateParams { it.copy(luminanceMode = mode, useRawMatrix = false) } },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CrossChannelMixerCard(
    params: ColorCalibrationParams,
    onUpdateParams: ((ColorCalibrationParams) -> ColorCalibrationParams) -> Unit
) {
    HairlineCard {
        SectionHeader("3×3 Cross-Channel Color Mixer")
        Text(
            text = "Advanced: blends tiny amounts of one color channel into another to cancel stubborn OLED tints.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        PrecisionSlider(
            label = "R ← G",
            value = params.rFromG,
            valueRange = -0.5f..0.5f,
            formattedValue = "%+.3f".format(Locale.US, params.rFromG),
            defaultValue = 0f,
            accentColor = AmoledColors.ChannelR,
            onValueChange = { v -> onUpdateParams { it.copy(rFromG = v, useRawMatrix = false) } }
        )
        PrecisionSlider(
            label = "R ← B",
            value = params.rFromB,
            valueRange = -0.5f..0.5f,
            formattedValue = "%+.3f".format(Locale.US, params.rFromB),
            defaultValue = 0f,
            accentColor = AmoledColors.ChannelR,
            onValueChange = { v -> onUpdateParams { it.copy(rFromB = v, useRawMatrix = false) } }
        )
        PrecisionSlider(
            label = "G ← R",
            value = params.gFromR,
            valueRange = -0.5f..0.5f,
            formattedValue = "%+.3f".format(Locale.US, params.gFromR),
            defaultValue = 0f,
            accentColor = AmoledColors.ChannelG,
            onValueChange = { v -> onUpdateParams { it.copy(gFromR = v, useRawMatrix = false) } }
        )
        PrecisionSlider(
            label = "G ← B",
            value = params.gFromB,
            valueRange = -0.5f..0.5f,
            formattedValue = "%+.3f".format(Locale.US, params.gFromB),
            defaultValue = 0f,
            accentColor = AmoledColors.ChannelG,
            onValueChange = { v -> onUpdateParams { it.copy(gFromB = v, useRawMatrix = false) } }
        )
        PrecisionSlider(
            label = "B ← R",
            value = params.bFromR,
            valueRange = -0.5f..0.5f,
            formattedValue = "%+.3f".format(Locale.US, params.bFromR),
            defaultValue = 0f,
            accentColor = AmoledColors.ChannelB,
            onValueChange = { v -> onUpdateParams { it.copy(bFromR = v, useRawMatrix = false) } }
        )
        PrecisionSlider(
            label = "B ← G",
            value = params.bFromG,
            valueRange = -0.5f..0.5f,
            formattedValue = "%+.3f".format(Locale.US, params.bFromG),
            defaultValue = 0f,
            accentColor = AmoledColors.ChannelB,
            onValueChange = { v -> onUpdateParams { it.copy(bFromG = v, useRawMatrix = false) } }
        )
    }
}

@Composable
private fun ContrastBlackFloorCard(
    params: ColorCalibrationParams,
    onUpdateParams: ((ColorCalibrationParams) -> ColorCalibrationParams) -> Unit
) {
    HairlineCard {
        SectionHeader(
            title = "Contrast & Black-Floor Offset",
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable {
                        onUpdateParams {
                            it.copy(
                                lockBlackFloor = !it.lockBlackFloor,
                                redOffset = if (!it.lockBlackFloor) 0f else it.redOffset,
                                greenOffset = if (!it.lockBlackFloor) 0f else it.greenOffset,
                                blueOffset = if (!it.lockBlackFloor) 0f else it.blueOffset
                            )
                        }
                    }
                ) {
                    Icon(
                        if (params.lockBlackFloor) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint = if (params.lockBlackFloor) AmoledColors.Success else AmoledColors.Caution,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (params.lockBlackFloor) "#000000 Locked" else "Unlocked",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (params.lockBlackFloor) AmoledColors.Success else AmoledColors.Caution
                        )
                    )
                }
            }
        )
        PrecisionSlider(
            label = if (params.lockBlackFloor) "Output Scale (Linear Gain)" else "Midpoint Contrast",
            helperText = if (params.lockBlackFloor) "Rout = Rin × C so pure #000000 stays off" else "Pivots around 50% mid-gray",
            value = params.contrast,
            valueRange = 0.5f..1.5f,
            formattedValue = "${"%.2f".format(Locale.US, params.contrast)}×",
            defaultValue = 1f,
            onValueChange = { v -> onUpdateParams { it.copy(contrast = v, useRawMatrix = false) } }
        )
        if (!params.lockBlackFloor) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Warning: Non-zero offsets light up AMOLED black pixels.",
                style = MaterialTheme.typography.bodySmall.copy(color = AmoledColors.Caution)
            )
            PrecisionSlider(
                label = "Red Offset",
                value = params.redOffset,
                valueRange = -0.25f..0.25f,
                formattedValue = "%+.3f".format(Locale.US, params.redOffset),
                defaultValue = 0f,
                accentColor = AmoledColors.ChannelR,
                onValueChange = { v -> onUpdateParams { it.copy(redOffset = v, useRawMatrix = false) } }
            )
            PrecisionSlider(
                label = "Green Offset",
                value = params.greenOffset,
                valueRange = -0.25f..0.25f,
                formattedValue = "%+.3f".format(Locale.US, params.greenOffset),
                defaultValue = 0f,
                accentColor = AmoledColors.ChannelG,
                onValueChange = { v -> onUpdateParams { it.copy(greenOffset = v, useRawMatrix = false) } }
            )
            PrecisionSlider(
                label = "Blue Offset",
                value = params.blueOffset,
                valueRange = -0.25f..0.25f,
                formattedValue = "%+.3f".format(Locale.US, params.blueOffset),
                defaultValue = 0f,
                accentColor = AmoledColors.ChannelB,
                onValueChange = { v -> onUpdateParams { it.copy(blueOffset = v, useRawMatrix = false) } }
            )
        }
    }
}

@Composable
private fun SafetyBannerCard(message: String) {
    HairlineCard(borderColor = AmoledColors.Danger.copy(alpha = 0.7f)) {
        Text(
            text = "SAFETY GUARD",
            style = MaterialTheme.typography.labelSmall.copy(color = AmoledColors.Danger)
        )
        Spacer(Modifier.height(4.dp))
        Text(text = message, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SaveProfileDialog(
    defaultTarget: PanelTarget,
    onDismiss: () -> Unit,
    onSave: (String, String, PanelTarget) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var target by remember { mutableStateOf(defaultTarget) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AmoledColors.CardBg,
        title = { Text("Save Custom Look") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name (e.g. My Daily Natural)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PanelTarget.entries.forEach { t ->
                        HairlineChip(
                            text = t.label,
                            selected = target == t,
                            onClick = { target = t },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, desc, target) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = AmoledColors.Accent)
            ) {
                Text("Save", color = AmoledColors.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = AmoledColors.TextSecondary)
            }
        }
    )
}
