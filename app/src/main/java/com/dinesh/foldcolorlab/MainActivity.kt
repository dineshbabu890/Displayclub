package com.dinesh.foldcolorlab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Grid4x4
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dinesh.foldcolorlab.ui.MainViewModel
import com.dinesh.foldcolorlab.ui.components.RevertCountdownDialog
import com.dinesh.foldcolorlab.ui.components.RootStatusChip
import com.dinesh.foldcolorlab.ui.components.TempRootBanner
import com.dinesh.foldcolorlab.ui.matrixlab.MatrixLabScreen
import com.dinesh.foldcolorlab.ui.patterns.PatternsFullScreenSheet
import com.dinesh.foldcolorlab.ui.probe.ProbeScreen
import com.dinesh.foldcolorlab.ui.profiles.ProfilesScreen
import com.dinesh.foldcolorlab.ui.studio.StudioScreen
import com.dinesh.foldcolorlab.ui.theme.AmoledColors
import com.dinesh.foldcolorlab.ui.theme.AmoledMotion
import com.dinesh.foldcolorlab.ui.theme.FoldColorLabTheme

private enum class LabTab(val label: String, val icon: ImageVector) {
    STUDIO("Tune", Icons.Rounded.Tune),
    PROFILES("Looks", Icons.Rounded.Bookmark),
    MATRIX("Matrix", Icons.Rounded.Grid4x4),
    PROBE("System", Icons.Rounded.Terminal)
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK)
        )
        super.onCreate(savedInstanceState)
        setContent {
            FoldColorLabTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                var activeTab by rememberSaveable { mutableStateOf(LabTab.STUDIO) }
                var showPatterns by rememberSaveable { mutableStateOf(false) }
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(state.statusToast) {
                    val msg = state.statusToast ?: return@LaunchedEffect
                    snackbarHostState.showSnackbar(msg)
                    viewModel.clearToast()
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AmoledColors.Black)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    if (showPatterns) {
                        PatternsFullScreenSheet(
                            isHoldBypassActive = state.isHoldBypassActive,
                            onHoldBypassChange = viewModel::setHoldBypass,
                            onDismiss = {
                                viewModel.setHoldBypass(false)
                                showPatterns = false
                            }
                        )
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Minimalist top studio bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("FoldColorLab", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        text = "Display Calibration · Galaxy Z Fold 8",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RootStatusChip(state.rootState, onClick = viewModel::recheckRoot)
                                    OutlinedButton(
                                        onClick = viewModel::panicResetToStock,
                                        border = BorderStroke(0.75.dp, AmoledColors.Danger.copy(alpha = 0.7f)),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.PowerSettingsNew,
                                            contentDescription = "Clear DisplayClub Matrix",
                                            tint = AmoledColors.Danger,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.size(4.dp))
                                        Text(
                                            "Bypass",
                                            style = MaterialTheme.typography.labelSmall.copy(color = AmoledColors.Danger)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(thickness = 0.75.dp, color = AmoledColors.Hairline)

                            TempRootBanner(
                                rootState = state.rootState,
                                onRecheck = viewModel::recheckRoot
                            )

                            Box(modifier = Modifier.weight(1f)) {
                                Crossfade(
                                    targetState = activeTab,
                                    animationSpec = AmoledMotion.crispSpring(),
                                    label = "tab_crossfade"
                                ) { tab ->
                                    when (tab) {
                                        LabTab.STUDIO -> StudioScreen(
                                            state = state,
                                            onUpdateParams = viewModel::updateParams,
                                            onSelectProfile = viewModel::selectProfile,
                                            onResetIdentity = viewModel::resetToIdentity,
                                            onSaveAsProfile = viewModel::saveCurrentAsProfile,
                                            onOpenPatterns = { showPatterns = true },
                                            onToggleLinked = { linked ->
                                                viewModel.updatePrefs { it.copy(linkedPanels = linked) }
                                            },
                                            onToggleSimpleMode = { simple ->
                                                viewModel.updatePrefs { it.copy(simpleMode = simple) }
                                            },
                                            onHoldBypassChange = viewModel::setHoldBypass
                                        )
                                        LabTab.PROFILES -> ProfilesScreen(
                                            state = state,
                                            onSelectProfile = viewModel::selectProfile,
                                            onDuplicate = viewModel::duplicateProfile,
                                            onRename = viewModel::renameProfile,
                                            onToggleFavorite = viewModel::toggleFavorite,
                                            onOverwrite = viewModel::overwriteProfileWithCurrent,
                                            onDelete = viewModel::deleteProfile,
                                            onSetAutoSwitch = viewModel::setAutoSwitchEnabled,
                                            onSetReassert = { r ->
                                                viewModel.updatePrefs { it.copy(reassertOnModeChange = r) }
                                            },
                                            onSetAutoApplyVividness = { v ->
                                                viewModel.updatePrefs { it.copy(autoApplyVividness = v) }
                                            },
                                            onResetSamsungBaseline = viewModel::resetSamsungBaseline,
                                            onExportJson = viewModel::exportProfilesJson,
                                            onImportJson = viewModel::importProfilesJson
                                        )
                                        LabTab.MATRIX -> MatrixLabScreen(
                                            state = state,
                                            serviceCallCommand = viewModel.getCurrentServiceCallCommand(true),
                                            onSetPayloadMode = viewModel::setPayloadMode,
                                            onToggleShellFallback = { fb ->
                                                viewModel.updatePrefs { it.copy(useShellFallback = fb) }
                                            },
                                            onToggleExpertOverride = { ov ->
                                                viewModel.updatePrefs { it.copy(expertOverride = ov) }
                                            },
                                            onRunSelfTest = viewModel::runFormatSelfTest,
                                            onApplyRawMatrix = viewModel::applyRawMatrix,
                                            onResetIdentity = viewModel::resetToIdentity
                                        )
                                        LabTab.PROBE -> ProbeScreen(
                                            state = state,
                                            onRefreshSamsung = viewModel::refreshSamsungSettings,
                                            onSetScreenMode = viewModel::setSamsungScreenMode,
                                            onSetVividness = viewModel::setSamsungVividness,
                                            onSetWhiteBalance = viewModel::setSamsungWhiteBalance,
                                            onToggleCmdColorDisplay = { en ->
                                                viewModel.updatePrefs { it.copy(cmdColorDisplayEnabled = en) }
                                            },
                                            onApplyCmdSaturation = viewModel::setCmdColorDisplaySaturation,
                                            onRunProbe = viewModel::runHardwareProbe,
                                            onGetProbeReport = viewModel::getFormattedProbeReport
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(thickness = 0.75.dp, color = AmoledColors.Hairline)
                            AmoledBottomNav(activeTab = activeTab, onSelect = { activeTab = it })
                        }
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 70.dp)
                    )

                    state.revertDialog?.let { dlg ->
                        RevertCountdownDialog(
                            state = dlg,
                            onKeep = viewModel::confirmExtremeMatrix,
                            onRevert = viewModel::cancelExtremeMatrix
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AmoledBottomNav(
    activeTab: LabTab,
    onSelect: (LabTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AmoledColors.Black)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LabTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val tint = if (selected) AmoledColors.Accent else AmoledColors.TextSecondary
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .then(
                        if (selected) Modifier.border(0.75.dp, AmoledColors.Accent.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        else Modifier
                    )
                    .clickable { onSelect(tab) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(tab.icon, contentDescription = tab.label, tint = tint, modifier = Modifier.size(18.dp))
                Text(tab.label, style = MaterialTheme.typography.labelSmall.copy(color = tint))
            }
        }
    }
}
