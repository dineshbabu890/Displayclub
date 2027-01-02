package com.dinesh.foldcolorlab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dinesh.foldcolorlab.ui.MainViewModel
import com.dinesh.foldcolorlab.ui.components.RevertCountdownDialog
import com.dinesh.foldcolorlab.ui.components.RootStatusChip
import com.dinesh.foldcolorlab.ui.components.TempRootBanner
import com.dinesh.foldcolorlab.ui.home.HomeScreen
import com.dinesh.foldcolorlab.ui.lab.LabScreen
import com.dinesh.foldcolorlab.ui.onboarding.OnboardingScreen
import com.dinesh.foldcolorlab.ui.patterns.PatternsFullScreenSheet
import com.dinesh.foldcolorlab.ui.profiles.ProfilesScreen
import com.dinesh.foldcolorlab.ui.studio.StudioScreen
import com.dinesh.foldcolorlab.ui.theme.AmoledColors
import com.dinesh.foldcolorlab.ui.theme.AmoledMotion
import com.dinesh.foldcolorlab.ui.theme.FoldColorLabTheme

private enum class LabTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    LOOKS("Looks", Icons.Rounded.AutoAwesome),
    TUNE("Tune", Icons.Rounded.Tune),
    LAB("Lab", Icons.Rounded.Science)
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
                val isWide = LocalConfiguration.current.screenWidthDp >= 600
                var activeTab by rememberSaveable { mutableStateOf(LabTab.HOME) }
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
                    when {
                        !state.prefs.onboardingCompleted -> {
                            OnboardingScreen(
                                state = state,
                                onRecheckRoot = viewModel::recheckRoot,
                                onSelectStartingLook = viewModel::selectProfile,
                                onComplete = viewModel::completeOnboarding
                            )
                        }
                        showPatterns -> {
                            PatternsFullScreenSheet(
                                isHoldBypassActive = state.isHoldBypassActive,
                                onHoldBypassChange = viewModel::setHoldBypass,
                                onDismiss = {
                                    viewModel.setHoldBypass(false)
                                    showPatterns = false
                                }
                            )
                        }
                        else -> {
                            val contentBody: @Composable (Modifier) -> Unit = { mod ->
                                Column(modifier = mod) {
                                    // Minimal One UI-inspired top bar (no permanent destructive button)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(activeTab.label, style = MaterialTheme.typography.titleLarge)
                                            Text(
                                                text = "DisplayClub · ${state.activePanel.panelType.label}",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                        RootStatusChip(state.rootState, onClick = viewModel::recheckRoot)
                                    }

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
                                                LabTab.HOME -> HomeScreen(
                                                    state = state,
                                                    conflicts = viewModel.getConflicts(),
                                                    onSelectProfile = viewModel::selectProfile,
                                                    onOpenLooks = { activeTab = LabTab.LOOKS },
                                                    onOpenTune = { activeTab = LabTab.TUNE },
                                                    onOpenPatterns = { showPatterns = true },
                                                    onOpenLab = { activeTab = LabTab.LAB },
                                                    onOpenOnboarding = viewModel::reopenOnboarding,
                                                    onPanicReset = viewModel::panicResetToStock,
                                                    onRestoreBaseline = viewModel::resetSamsungBaseline
                                                )
                                                LabTab.LOOKS -> ProfilesScreen(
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
                                                LabTab.TUNE -> StudioScreen(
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
                                                LabTab.LAB -> LabScreen(
                                                    state = state,
                                                    passportItems = viewModel.getPassportItems(),
                                                    pipelineLayers = viewModel.getPipelineLayers(),
                                                    conflicts = viewModel.getConflicts(),
                                                    serviceCallCommand = viewModel.getCurrentServiceCallCommand(true),
                                                    onOpenPatterns = { showPatterns = true },
                                                    onSetPerAppSaturation = viewModel::setPerAppSaturation,
                                                    onRemovePerAppSaturation = viewModel::removePerAppSaturation,
                                                    onResetAllPerAppSaturation = viewModel::resetAllPerAppSaturation,
                                                    onSetPayloadMode = viewModel::setPayloadMode,
                                                    onToggleShellFallback = { fb ->
                                                        viewModel.updatePrefs { it.copy(useShellFallback = fb) }
                                                    },
                                                    onToggleExpertOverride = { ov ->
                                                        viewModel.updatePrefs { it.copy(expertOverride = ov) }
                                                    },
                                                    onRunSelfTest = viewModel::runFormatSelfTest,
                                                    onApplyRawMatrix = viewModel::applyRawMatrix,
                                                    onResetIdentity = viewModel::resetToIdentity,
                                                    onRefreshSamsung = viewModel::refreshSamsungSettings,
                                                    onSetScreenMode = viewModel::setSamsungScreenMode,
                                                    onSetVividness = viewModel::setSamsungVividness,
                                                    onApplyNaturalStep = viewModel::applyNaturalStep,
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

                                    if (!isWide) {
                                        FloatingBottomNav(activeTab = activeTab, onSelect = { activeTab = it })
                                    }
                                }
                            }

                            if (isWide) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    FoldNavRail(activeTab = activeTab, onSelect = { activeTab = it })
                                    contentBody(Modifier.weight(1f).fillMaxHeight())
                                }
                            } else {
                                contentBody(Modifier.fillMaxSize())
                            }
                        }
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = if (isWide) 18.dp else 84.dp)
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
private fun FloatingBottomNav(
    activeTab: LabTab,
    onSelect: (LabTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(AmoledColors.FloatingNavBg)
                .border(0.75.dp, AmoledColors.Hairline, RoundedCornerShape(24.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LabTab.entries.forEach { tab ->
                val selected = tab == activeTab
                val tint = if (selected) AmoledColors.Accent else AmoledColors.TextSecondary
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) AmoledColors.Accent.copy(alpha = 0.12f) else AmoledColors.Black.copy(alpha = 0f))
                        .clickable { onSelect(tab) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(tab.icon, contentDescription = tab.label, tint = tint, modifier = Modifier.size(19.dp))
                    Text(tab.label, style = MaterialTheme.typography.labelSmall.copy(color = tint))
                }
            }
        }
    }
}

@Composable
private fun FoldNavRail(
    activeTab: LabTab,
    onSelect: (LabTab) -> Unit
) {
    Column(
        modifier = Modifier
            .width(84.dp)
            .fillMaxHeight()
            .padding(start = 12.dp, top = 16.dp, bottom = 16.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(AmoledColors.FloatingNavBg)
            .border(0.75.dp, AmoledColors.Hairline, RoundedCornerShape(24.dp))
            .padding(vertical = 14.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "DC",
            style = MaterialTheme.typography.titleMedium.copy(color = AmoledColors.Accent),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        LabTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val tint = if (selected) AmoledColors.Accent else AmoledColors.TextSecondary
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (selected) AmoledColors.Accent.copy(alpha = 0.12f) else AmoledColors.Black.copy(alpha = 0f))
                    .clickable { onSelect(tab) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(tab.icon, contentDescription = tab.label, tint = tint, modifier = Modifier.size(20.dp))
                Text(tab.label, style = MaterialTheme.typography.labelSmall.copy(color = tint))
            }
        }
        Spacer(Modifier.weight(1f))
    }
}
