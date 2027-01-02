package com.dinesh.foldcolorlab.ui

import android.app.Application
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dinesh.foldcolorlab.FoldColorLabApp
import com.dinesh.foldcolorlab.color.AntiBlackoutGuard
import com.dinesh.foldcolorlab.color.ColorCalibrationParams
import com.dinesh.foldcolorlab.color.ColorMatrix4x4
import com.dinesh.foldcolorlab.color.ColorMatrixEngine
import com.dinesh.foldcolorlab.color.PayloadMode
import com.dinesh.foldcolorlab.color.SurfaceFlingerPayload
import com.dinesh.foldcolorlab.data.AppPreferences
import com.dinesh.foldcolorlab.data.ColorProfile
import com.dinesh.foldcolorlab.data.PanelTarget
import com.dinesh.foldcolorlab.data.ProfileJsonCodec
import com.dinesh.foldcolorlab.data.StarterPresets
import com.dinesh.foldcolorlab.display.DisplayProfileMonitorService
import com.dinesh.foldcolorlab.display.FoldPanelClassifier
import com.dinesh.foldcolorlab.root.HardwareProbe
import com.dinesh.foldcolorlab.root.RootState
import com.dinesh.foldcolorlab.root.SamsungDisplaySettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class RevertDialogState(
    val secondsRemaining: Int,
    val reason: String,
    val pendingMatrix: ColorMatrix4x4
)

data class FoldColorLabUiState(
    val rootState: RootState = RootState.CHECKING,
    val activePanel: FoldPanelClassifier.PanelInfo = FoldPanelClassifier.PanelInfo(0, 0, 0, PanelTarget.INNER),
    val profiles: List<ColorProfile> = emptyList(),
    val prefs: AppPreferences = AppPreferences(),
    val currentParams: ColorCalibrationParams = ColorCalibrationParams(isStockBypass = true),
    val currentMatrix: ColorMatrix4x4 = ColorMatrix4x4.IDENTITY,
    val whiteLuminance: Float = 1f,
    val clippingReport: AntiBlackoutGuard.ClippingReport = AntiBlackoutGuard.ClippingReport(1f, 0f, false, false),
    val isHoldBypassActive: Boolean = false,
    val selfTestRunning: Boolean = false,
    val safetyBanner: String? = null,
    val statusToast: String? = null,
    val revertDialog: RevertDialogState? = null,
    val samsungSettings: SamsungDisplaySettings = SamsungDisplaySettings(),
    val panelDetails: Map<String, String> = emptyMap(),
    val probeSections: List<HardwareProbe.ProbeSection> = emptyList(),
    val probeLoading: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as FoldColorLabApp
    private val _uiState = MutableStateFlow(FoldColorLabUiState())
    val uiState: StateFlow<FoldColorLabUiState> = _uiState.asStateFlow()

    private val liveMatrixFlow = MutableSharedFlow<Pair<ColorMatrix4x4, ColorCalibrationParams>>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    private var revertJob: Job? = null
    private var preBypassParams: ColorCalibrationParams? = null

    private val displayManager = app.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = refreshActivePanel()
        override fun onDisplayRemoved(displayId: Int) = refreshActivePanel()
        override fun onDisplayChanged(displayId: Int) = refreshActivePanel()
    }

    init {
        displayManager.registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))
        observeRootState()
        observeLiveMatrixUpdates()
        loadInitialState()
    }

    private fun observeRootState() {
        viewModelScope.launch {
            app.rootController.rootState.collect { state ->
                _uiState.update { it.copy(rootState = state) }
            }
        }
    }

    private fun observeLiveMatrixUpdates() {
        viewModelScope.launch {
            liveMatrixFlow.collect { (matrix, params) ->
                val state = _uiState.value
                // Ignore any buffered update superseded by a newer slider/profile/reset
                // action, and never reapply while hold-to-bypass is active.
                if (params != state.currentParams || state.isHoldBypassActive) return@collect
                if (state.rootState == RootState.INACTIVE || state.rootState == RootState.CHECKING) {
                    return@collect
                }
                val prefs = state.prefs
                val applied = if (params.isStockBypass) {
                    app.rootController.clearMatrix(prefs.useShellFallback)
                } else {
                    app.rootController.applyMatrix(matrix, prefs.payloadMode, prefs.useShellFallback)
                }
                if (!applied) {
                    val cleared = app.rootController.clearMatrix(prefs.useShellFallback)
                    _uiState.update { current ->
                        current.copy(
                            safetyBanner = if (cleared) {
                                "Display matrix apply failed; previous matrix was cleared. Check root permission and recheck root."
                            } else {
                                "Display matrix apply and fallback clear both failed. Check root permission immediately."
                            }
                        )
                    }
                }
            }
        }
    }

    private fun loadInitialState() {
        viewModelScope.launch {
            val profiles = app.repository.loadProfiles()
            val storedPrefs = app.repository.loadPreferences()
            val panel = FoldPanelClassifier.classifyActivePanel(app)
            val validIds = profiles.mapTo(mutableSetOf()) { it.id }
            val fallbackId = StarterPresets.ID_STOCK_BYPASS.takeIf { it in validIds }
                ?: profiles.firstOrNull()?.id
                ?: StarterPresets.ID_STOCK_BYPASS
            // A deleted/missing profile ID must not leave startup and the background
            // monitor disagreeing about which profile is active.
            val prefs = storedPrefs.copy(
                activeProfileId = storedPrefs.activeProfileId.takeIf { it in validIds } ?: fallbackId,
                coverProfileId = storedPrefs.coverProfileId.takeIf { it in validIds } ?: fallbackId,
                innerProfileId = storedPrefs.innerProfileId.takeIf { it in validIds } ?: fallbackId
            )
            if (prefs != storedPrefs) app.repository.savePreferences(prefs)
            val profileId = resolveProfileId(prefs, panel.panelType)
            val active = profiles.firstOrNull { it.id == profileId }
            val params = active?.params ?: ColorCalibrationParams(isStockBypass = true)
            val matrix = ColorMatrixEngine.compose(params)
            val lum = computeWhiteLuminance(matrix)

            _uiState.update {
                it.copy(
                    profiles = profiles,
                    prefs = prefs,
                    activePanel = panel,
                    currentParams = params,
                    currentMatrix = matrix,
                    whiteLuminance = lum
                )
            }

            app.rootController.checkAndBindRoot()

            // Capture the first readable Samsung state before FoldColorLab changes
            // any Samsung-managed display settings. This is a saved baseline, not a
            // claim that the values are factory defaults.
            var effectivePrefs = prefs
            if (effectivePrefs.samsungBaseline == null) {
                val baseline = app.samsungBackend.captureBaseline()
                if (baseline.hasReadableValues) {
                    effectivePrefs = effectivePrefs.copy(samsungBaseline = baseline)
                    app.repository.savePreferences(effectivePrefs)
                    _uiState.update { it.copy(prefs = effectivePrefs) }
                }
            }

            // A failed/unsafe startup application must not leave a stale matrix from
            // a previous process session active. Unsafe startup profiles are bypassed.
            val applied = applyParamsToRoot(params, effectivePrefs)
            if (applied && active != null) {
                applyRecommendedVividness(active, effectivePrefs)
            }
            if (effectivePrefs.autoSwitchEnabled) {
                DisplayProfileMonitorService.start(app)
            }
            refreshSamsungSettings()
        }
    }

    fun refreshActivePanel() {
        val newPanel = FoldPanelClassifier.classifyActivePanel(app)
        val prev = _uiState.value.activePanel
        if (newPanel.panelType != prev.panelType || newPanel.physicalWidth != prev.physicalWidth) {
            _uiState.update { it.copy(activePanel = newPanel) }
            if (!_uiState.value.prefs.linkedPanels) {
                val targetId = resolveProfileId(_uiState.value.prefs, newPanel.panelType)
                _uiState.value.profiles.firstOrNull { it.id == targetId }?.let { profile ->
                    applyParamsLocallyAndLive(profile.params)
                    if (_uiState.value.revertDialog == null && _uiState.value.safetyBanner == null) {
                        viewModelScope.launch { applyRecommendedVividness(profile) }
                    }
                }
            }
        }
    }

    private fun resolveProfileId(prefs: AppPreferences, panel: PanelTarget): String = when {
        prefs.linkedPanels -> prefs.activeProfileId
        panel == PanelTarget.COVER -> prefs.coverProfileId
        else -> prefs.innerProfileId
    }

    fun recheckRoot() {
        viewModelScope.launch {
            app.rootController.checkAndBindRoot()
            val prefs = _uiState.value.prefs
            val applied = applyParamsToRoot(_uiState.value.currentParams, prefs)
            if (applied) {
                currentSelectedProfile()?.let { applyRecommendedVividness(it, prefs) }
            }
            refreshSamsungSettings()
            val state = app.rootController.rootState.value
            val msg = when (state) {
                RootState.ACTIVE_BINDER -> if (applied) "Root active · current profile reapplied" else "Root active · profile requires attention"
                RootState.ACTIVE_SHELL_ONLY -> if (applied) "Root active (shell) · current profile reapplied" else "Root active (shell) · profile requires attention"
                else -> "Root inactive · display matrix not changed"
            }
            toast(msg)
        }
    }

    /** Applies the current state only after safety validation; unsafe startup/recheck
     * profiles clear the old global matrix so the display cannot retain stale output. */
    private suspend fun applyParamsToRoot(
        params: ColorCalibrationParams,
        prefs: AppPreferences
    ): Boolean {
        val currentRoot = app.rootController.rootState.value
        if (currentRoot == RootState.INACTIVE || currentRoot == RootState.CHECKING) {
            return false
        }
        if (params.isStockBypass) {
            val cleared = app.rootController.clearMatrix(prefs.useShellFallback)
            _uiState.update {
                it.copy(
                    currentMatrix = ColorMatrix4x4.IDENTITY,
                    whiteLuminance = 1f,
                    clippingReport = AntiBlackoutGuard.analyzeClipping(ColorMatrix4x4.IDENTITY),
                    safetyBanner = if (cleared) null else "Could not clear the display matrix. Check root access."
                )
            }
            return cleared
        }

        val matrix = ColorMatrixEngine.compose(params)
        val validation = AntiBlackoutGuard.evaluate(matrix, params, prefs.expertOverride)
        val requestedClipping = AntiBlackoutGuard.analyzeClipping(matrix)
        _uiState.update { it.copy(clippingReport = requestedClipping) }
        val applied = when (validation) {
            is AntiBlackoutGuard.ValidationResult.Safe -> {
                val safeApply = app.rootController.applyMatrix(validation.matrix, prefs.payloadMode, prefs.useShellFallback)
                if (safeApply) {
                    _uiState.update {
                        it.copy(
                            currentMatrix = validation.matrix,
                            whiteLuminance = validation.whiteLuminance,
                            safetyBanner = null
                        )
                    }
                } else {
                    val cleared = app.rootController.clearMatrix(prefs.useShellFallback)
                    _uiState.update {
                        it.copy(
                            currentMatrix = ColorMatrix4x4.IDENTITY,
                            whiteLuminance = 1f,
                            safetyBanner = if (cleared) {
                                "Profile validated but could not be applied; previous matrix was cleared. Check root access."
                            } else {
                                "Profile apply and fallback clear both failed. Check root access immediately."
                            }
                        )
                    }
                }
                safeApply
            }
            is AntiBlackoutGuard.ValidationResult.RequiresConfirmation -> {
                val cleared = app.rootController.clearMatrix(prefs.useShellFallback)
                _uiState.update {
                    it.copy(
                        currentMatrix = ColorMatrix4x4.IDENTITY,
                        whiteLuminance = 1f,
                        safetyBanner = if (cleared) {
                            "Profile not auto-applied: ${validation.reason} Previous matrix was cleared."
                        } else {
                            "Profile not auto-applied: ${validation.reason} Could not clear previous matrix; check root access."
                        }
                    )
                }
                false
            }
            is AntiBlackoutGuard.ValidationResult.Rejected -> {
                val fallback = validation.clampedFallback
                val fallbackApplied = if (fallback == ColorMatrix4x4.IDENTITY) {
                    app.rootController.clearMatrix(prefs.useShellFallback)
                } else {
                    val installed = app.rootController.applyMatrix(fallback, prefs.payloadMode, prefs.useShellFallback)
                    if (!installed) app.rootController.clearMatrix(prefs.useShellFallback) else true
                }
                val effectiveFallback = if (fallbackApplied) fallback else ColorMatrix4x4.IDENTITY
                _uiState.update { state ->
                    state.copy(
                        currentMatrix = effectiveFallback,
                        whiteLuminance = computeWhiteLuminance(effectiveFallback),
                        safetyBanner = if (fallbackApplied) {
                            "Profile rejected; safe fallback used: ${validation.reason}"
                        } else {
                            "Profile rejected and safe fallback could not be applied. Check root access. ${validation.reason}"
                        }
                    )
                }
                false
            }
        }
        return applied
    }

    private fun currentSelectedProfile(): ColorProfile? {
        val state = _uiState.value
        val id = resolveProfileId(state.prefs, state.activePanel.panelType)
        return state.profiles.firstOrNull { it.id == id }
    }

    private suspend fun applyRecommendedVividness(profile: ColorProfile, prefs: AppPreferences = _uiState.value.prefs) {
        val recMode = profile.recommendedScreenMode
        val recVivid = profile.recommendedVividness
        if (recMode == null && recVivid == null) return
        if (!prefs.autoApplyVividness) return
        captureSamsungBaselineIfNeeded()
        if (recMode != null) {
            app.samsungBackend.setScreenMode(recMode)
        }
        if (recVivid != null) {
            val key = _uiState.value.prefs.samsungBaseline?.vividnessKeyUsed
                ?: _uiState.value.samsungSettings.vividnessKeyUsed
            app.samsungBackend.setVividness(recVivid, key)
        }
        refreshSamsungSettings()
    }

    /** Switches Samsung to Natural mode (3) and applies the matching Natural Step preset (0/1/2). */
    fun applyNaturalStep(step: Int) {
        val targetId = when (step.coerceIn(0, 2)) {
            0 -> StarterPresets.ID_NATURAL_STEP_0
            1 -> StarterPresets.ID_NATURAL_STEP_1
            else -> StarterPresets.ID_NATURAL_STEP_2
        }
        val profile = _uiState.value.profiles.firstOrNull { it.id == targetId }
            ?: StarterPresets.createAll().first { it.id == targetId }
        selectProfile(profile, null)
    }

    fun updateParams(transform: (ColorCalibrationParams) -> ColorCalibrationParams) {
        val updated = transform(_uiState.value.currentParams).copy(isStockBypass = false)
        applyParamsLocallyAndLive(updated)
    }

    fun applyRawMatrix(values: List<Float>) {
        if (values.size != 16) {
            toast("Raw matrix must contain exactly 16 floats")
            return
        }
        val updated = _uiState.value.currentParams.copy(
            isStockBypass = false,
            useRawMatrix = true,
            rawMatrix = values
        )
        applyParamsLocallyAndLive(updated)
    }

    private fun applyParamsLocallyAndLive(params: ColorCalibrationParams) {
        val matrix = ColorMatrixEngine.compose(params)
        val validation = AntiBlackoutGuard.evaluate(
            matrix = matrix,
            params = params,
            expertOverride = _uiState.value.prefs.expertOverride
        )

        when (validation) {
            is AntiBlackoutGuard.ValidationResult.Rejected -> {
                cancelRevertCountdown()
                _uiState.update {
                    it.copy(
                        safetyBanner = "Rejected: ${validation.reason} Safe fallback is active.",
                        currentParams = params,
                        currentMatrix = validation.clampedFallback,
                        whiteLuminance = computeWhiteLuminance(validation.clampedFallback),
                        clippingReport = AntiBlackoutGuard.analyzeClipping(validation.clampedFallback)
                    )
                }
                // Do not leave the previous (possibly unsafe) matrix on the panel.
                liveMatrixFlow.tryEmit(validation.clampedFallback to params)
            }
            is AntiBlackoutGuard.ValidationResult.RequiresConfirmation -> {
                _uiState.update {
                    it.copy(
                        safetyBanner = null,
                        currentParams = params,
                        currentMatrix = validation.matrix,
                        whiteLuminance = validation.whiteLuminance,
                        clippingReport = AntiBlackoutGuard.analyzeClipping(validation.matrix)
                    )
                }
                liveMatrixFlow.tryEmit(validation.matrix to params)
                if (revertJob == null) {
                    startRevertCountdown(validation.reason)
                } else {
                    _uiState.update {
                        it.copy(revertDialog = it.revertDialog?.copy(reason = validation.reason, pendingMatrix = validation.matrix))
                    }
                }
            }
            is AntiBlackoutGuard.ValidationResult.Safe -> {
                cancelRevertCountdown()
                _uiState.update {
                    it.copy(
                        safetyBanner = null,
                        currentParams = params,
                        currentMatrix = validation.matrix,
                        whiteLuminance = validation.whiteLuminance,
                        clippingReport = AntiBlackoutGuard.analyzeClipping(validation.matrix)
                    )
                }
                liveMatrixFlow.tryEmit(validation.matrix to params)
            }
        }
    }

    private fun startRevertCountdown(reason: String) {
        revertJob?.cancel()
        revertJob = viewModelScope.launch {
            for (sec in AntiBlackoutGuard.REVERT_COUNTDOWN_SECONDS downTo 1) {
                _uiState.update { state ->
                    state.copy(
                        revertDialog = RevertDialogState(
                            sec,
                            state.revertDialog?.reason ?: reason,
                            state.currentMatrix
                        )
                    )
                }
                delay(1000L)
            }
            panicResetToStock()
            toast("DisplayClub matrix cleared (10s safety timeout)")
        }
    }

    fun confirmExtremeMatrix() {
        val state = _uiState.value
        if (state.revertDialog == null) return
        if (state.safetyBanner != null) {
            cancelRevertCountdown()
            panicResetToStock()
            toast("Matrix could not be confirmed because application failed; bypass restored")
            return
        }
        cancelRevertCountdown()
        currentSelectedProfile()?.let { profile ->
            viewModelScope.launch { applyRecommendedVividness(profile) }
        }
        toast("Matrix confirmed")
    }

    fun cancelExtremeMatrix() {
        cancelRevertCountdown()
        panicResetToStock()
    }

    private fun cancelRevertCountdown() {
        revertJob?.cancel()
        revertJob = null
        _uiState.update { it.copy(revertDialog = null) }
    }

    fun panicResetToStock() {
        cancelRevertCountdown()
        val stockParams = ColorCalibrationParams(isStockBypass = true)
        _uiState.update {
            it.copy(
                currentParams = stockParams,
                currentMatrix = ColorMatrix4x4.IDENTITY,
                whiteLuminance = 1f,
                safetyBanner = null,
                isHoldBypassActive = false,
                clippingReport = AntiBlackoutGuard.analyzeClipping(ColorMatrix4x4.IDENTITY)
            )
        }
        viewModelScope.launch {
            val prefs = _uiState.value.prefs.copy(
                activeProfileId = StarterPresets.ID_STOCK_BYPASS,
                coverProfileId = StarterPresets.ID_STOCK_BYPASS,
                innerProfileId = StarterPresets.ID_STOCK_BYPASS
            )
            val cleared = app.rootController.clearMatrix(prefs.useShellFallback)
            _uiState.update {
                it.copy(
                    prefs = prefs,
                    safetyBanner = if (cleared) null else "Panic reset could not clear the SurfaceFlinger matrix. Check root access."
                )
            }
            app.repository.savePreferences(prefs)
            val baseline = prefs.samsungBaseline
            val baselineVivid = baseline?.vividnessIntensity
            if (cleared && baselineVivid != null) {
                app.samsungBackend.setVividness(baselineVivid, baseline.vividnessKeyUsed)
                refreshSamsungSettings()
            }
            val msg = when {
                !cleared -> "Panic reset failed — check root access"
                baselineVivid != null -> "Matrix cleared · restored Vividness Step $baselineVivid"
                else -> "DisplayClub matrix cleared (Vividness left unchanged)"
            }
            toast(msg)
        }
    }

    fun setHoldBypass(active: Boolean) {
        if (active == _uiState.value.isHoldBypassActive) return
        if (active) {
            preBypassParams = _uiState.value.currentParams
            _uiState.update { it.copy(isHoldBypassActive = true) }
            viewModelScope.launch {
                app.rootController.clearMatrix(_uiState.value.prefs.useShellFallback)
            }
        } else {
            _uiState.update { it.copy(isHoldBypassActive = false) }
            val restore = preBypassParams ?: return
            preBypassParams = null
            if (!restore.isStockBypass) {
                val matrix = ColorMatrixEngine.compose(restore)
                liveMatrixFlow.tryEmit(matrix to restore)
            }
        }
    }

    fun runFormatSelfTest() {
        if (_uiState.value.selfTestRunning) return
        viewModelScope.launch {
            _uiState.update { it.copy(selfTestRunning = true) }
            val prefs = _uiState.value.prefs
            val priorParams = _uiState.value.currentParams
            val ok = app.rootController.applyMatrix(
                ColorMatrixEngine.SELF_TEST_WARM_MATRIX,
                prefs.payloadMode,
                prefs.useShellFallback
            )
            toast(
                if (ok) "Self-test active (10% warm shift, 2s) using ${prefs.payloadMode.name}"
                else "Self-test skipped — root inactive"
            )
            delay(2000L)
            if (priorParams.isStockBypass) {
                app.rootController.clearMatrix(prefs.useShellFallback)
            } else {
                val priorMatrix = ColorMatrixEngine.compose(priorParams)
                app.rootController.applyMatrix(priorMatrix, prefs.payloadMode, prefs.useShellFallback)
            }
            _uiState.update { it.copy(selfTestRunning = false) }
        }
    }

    fun resetToIdentity() {
        val identity = ColorCalibrationParams(isStockBypass = false, useRawMatrix = false, rawMatrix = null)
        applyParamsLocallyAndLive(identity)
        toast("Reset to Identity matrix")
    }

    fun selectProfile(profile: ColorProfile, assignTo: PanelTarget? = null) {
        val target = assignTo ?: if (_uiState.value.prefs.linkedPanels) PanelTarget.BOTH else _uiState.value.activePanel.panelType
        updatePrefs { prefs ->
            when (target) {
                PanelTarget.COVER -> prefs.copy(coverProfileId = profile.id)
                PanelTarget.INNER -> prefs.copy(innerProfileId = profile.id)
                PanelTarget.BOTH -> prefs.copy(
                    activeProfileId = profile.id,
                    coverProfileId = profile.id,
                    innerProfileId = profile.id
                )
            }
        }
        applyParamsLocallyAndLive(profile.params)
        val confirmationPending = _uiState.value.revertDialog != null
        val rejected = _uiState.value.safetyBanner != null
        val recVivid = profile.recommendedVividness
        if (confirmationPending) {
            toast("\"${profile.name}\" needs confirmation; Samsung Vividness was left unchanged")
        } else if (rejected) {
            toast("\"${profile.name}\" was rejected; safe fallback is active")
        } else if (recVivid != null && _uiState.value.prefs.autoApplyVividness) {
            viewModelScope.launch { applyRecommendedVividness(profile) }
            toast("Applied \"${profile.name}\" · Vividness Step $recVivid")
        } else {
            toast("Applied \"${profile.name}\" → ${target.label}")
        }
    }

    fun saveCurrentAsProfile(name: String, description: String, target: PanelTarget) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val newProfile = ColorProfile(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            description = description.trim(),
            target = target,
            params = _uiState.value.currentParams,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        persistProfiles(_uiState.value.profiles + newProfile)
        selectProfile(newProfile, target)
    }

    fun duplicateProfile(profile: ColorProfile) {
        val copy = profile.copy(
            id = UUID.randomUUID().toString(),
            name = "${profile.name} (Copy)",
            isPreset = false,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        persistProfiles(_uiState.value.profiles + copy)
        toast("Duplicated \"${profile.name}\"")
    }

    fun renameProfile(profile: ColorProfile, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val updated = _uiState.value.profiles.map {
            if (it.id == profile.id) it.copy(name = trimmed, updatedAtEpochMs = System.currentTimeMillis()) else it
        }
        persistProfiles(updated)
    }

    fun updateProfileTarget(profile: ColorProfile, target: PanelTarget) {
        val updated = _uiState.value.profiles.map {
            if (it.id == profile.id) it.copy(target = target, updatedAtEpochMs = System.currentTimeMillis()) else it
        }
        persistProfiles(updated)
    }

    fun toggleFavorite(profile: ColorProfile) {
        val updated = _uiState.value.profiles.map {
            if (it.id == profile.id) it.copy(isFavorite = !it.isFavorite) else it
        }
        persistProfiles(updated)
    }

    fun overwriteProfileWithCurrent(profile: ColorProfile) {
        val updated = _uiState.value.profiles.map {
            if (it.id == profile.id) {
                it.copy(params = _uiState.value.currentParams, updatedAtEpochMs = System.currentTimeMillis())
            } else it
        }
        persistProfiles(updated)
        toast("Updated \"${profile.name}\"")
    }

    fun deleteProfile(profile: ColorProfile) {
        if (profile.id == StarterPresets.ID_STOCK_BYPASS) {
            toast("Stock Bypass cannot be deleted")
            return
        }
        val remaining = _uiState.value.profiles.filterNot { it.id == profile.id }
        persistProfiles(remaining)
        val fallback = remaining.firstOrNull { it.id == StarterPresets.ID_STOCK_BYPASS }
            ?: remaining.firstOrNull()
        if (fallback != null) {
            val oldPrefs = _uiState.value.prefs
            val nextPrefs = oldPrefs.copy(
                activeProfileId = if (oldPrefs.activeProfileId == profile.id) fallback.id else oldPrefs.activeProfileId,
                coverProfileId = if (oldPrefs.coverProfileId == profile.id) fallback.id else oldPrefs.coverProfileId,
                innerProfileId = if (oldPrefs.innerProfileId == profile.id) fallback.id else oldPrefs.innerProfileId
            )
            if (nextPrefs != oldPrefs) {
                _uiState.update { it.copy(prefs = nextPrefs) }
                viewModelScope.launch { app.repository.savePreferences(nextPrefs) }
                if (resolveProfileId(oldPrefs, _uiState.value.activePanel.panelType) == profile.id) {
                    val target = if (oldPrefs.linkedPanels) PanelTarget.BOTH else _uiState.value.activePanel.panelType
                    selectProfile(fallback, target)
                }
            }
        }
        toast("Deleted \"${profile.name}\"")
    }

    fun exportProfilesJson(): String = ProfileJsonCodec.exportProfiles(_uiState.value.profiles)

    fun importProfilesJson(rawJson: String) {
        ProfileJsonCodec.importProfiles(rawJson)
            .onSuccess { imported ->
                val existingIds = _uiState.value.profiles.map { it.id }.toSet()
                val merged = _uiState.value.profiles + imported.map { p ->
                    if (p.id in existingIds) p.copy(id = UUID.randomUUID().toString()) else p
                }
                persistProfiles(merged)
                toast("Imported ${imported.size} profile(s)")
            }
            .onFailure { err ->
                toast("Import failed: ${err.message}")
            }
    }

    fun updatePrefs(transform: (AppPreferences) -> AppPreferences) {
        val updated = transform(_uiState.value.prefs)
        _uiState.update { it.copy(prefs = updated) }
        viewModelScope.launch { app.repository.savePreferences(updated) }
    }

    fun setPayloadMode(mode: PayloadMode) {
        updatePrefs { it.copy(payloadMode = mode) }
        toast("Payload mode: ${mode.name}")
    }

    fun setAutoSwitchEnabled(enabled: Boolean) {
        val updated = _uiState.value.prefs.copy(autoSwitchEnabled = enabled)
        _uiState.update { it.copy(prefs = updated) }
        viewModelScope.launch {
            app.repository.savePreferences(updated)
            if (enabled) {
                DisplayProfileMonitorService.start(app)
                toast("Auto Cover↔Inner monitor enabled")
            } else {
                DisplayProfileMonitorService.stop(app)
                toast("Auto monitor stopped")
            }
        }
    }

    fun refreshSamsungSettings() {
        viewModelScope.launch {
            val settings = app.samsungBackend.readCurrent()
            val details = if (app.rootController.rootState.value == RootState.INACTIVE) {
                emptyMap()
            } else {
                app.samsungBackend.readSafePanelDetails()
            }
            _uiState.update { it.copy(samsungSettings = settings, panelDetails = details) }
        }
    }

    fun setSamsungScreenMode(mode: Int) {
        viewModelScope.launch {
            captureSamsungBaselineIfNeeded()
            val ok = app.samsungBackend.setScreenMode(mode)
            toast(if (ok) "screen_mode_setting = $mode" else "Failed (root inactive or read-only)")
            refreshSamsungSettings()
        }
    }

    fun setSamsungVividness(value: Int) {
        viewModelScope.launch {
            captureSamsungBaselineIfNeeded()
            val key = _uiState.value.samsungSettings.vividnessKeyUsed
            val ok = app.samsungBackend.setVividness(value, key)
            toast(if (ok) "$key = $value" else "Failed (key unavailable or root inactive)")
            refreshSamsungSettings()
        }
    }

    fun setSamsungWhiteBalance(r: Int, g: Int, b: Int) {
        viewModelScope.launch {
            captureSamsungBaselineIfNeeded()
            val ok = app.samsungBackend.setWhiteBalanceRgb(r, g, b)
            toast(if (ok) "RGB WB updated ($r/$g/$b)" else "Failed (root inactive)")
            refreshSamsungSettings()
        }
    }

    fun resetSamsungBaseline() {
        viewModelScope.launch {
            val baseline = _uiState.value.prefs.samsungBaseline
            if (baseline == null) {
                toast("No Samsung baseline has been captured; refusing to guess factory values")
                return@launch
            }
            val result = app.samsungBackend.restoreBaseline(baseline)
            val message = when {
                result.attempted == 0 -> "No readable Samsung settings were saved in the baseline"
                result.complete -> "Restored ${result.succeeded}/${result.attempted} captured Samsung settings"
                else -> "Partially restored ${result.succeeded}/${result.attempted} captured settings; ${result.failed} write(s) failed"
            }
            toast(message)
            refreshSamsungSettings()
        }
    }

    private suspend fun captureSamsungBaselineIfNeeded() {
        if (_uiState.value.prefs.samsungBaseline != null) return
        val snapshot = app.samsungBackend.captureBaseline()
        if (!snapshot.hasReadableValues) return
        val updated = _uiState.value.prefs.copy(samsungBaseline = snapshot)
        _uiState.update { it.copy(prefs = updated) }
        app.repository.savePreferences(updated)
    }

    fun setCmdColorDisplaySaturation(percent: Int) {
        viewModelScope.launch {
            val ok = app.samsungBackend.setCmdColorDisplaySaturation(percent)
            toast(if (ok) "cmd color_display set-saturation $percent" else "Failed")
        }
    }

    fun runHardwareProbe() {
        if (_uiState.value.probeLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(probeLoading = true) }
            val sections = app.hardwareProbe.runFullProbe()
            _uiState.update { it.copy(probeSections = sections, probeLoading = false) }
        }
    }

    fun getFormattedProbeReport(): String = app.hardwareProbe.formatForExport(_uiState.value.probeSections)

    fun setPerAppSaturation(targetPackage: String, level: Int) {
        val pkg = targetPackage.trim()
        if (!com.dinesh.foldcolorlab.root.SamsungSettingsBackend.isValidPackageName(pkg)) {
            toast("Invalid package name (e.g. com.google.android.youtube)")
            return
        }
        val clamped = level.coerceIn(0, 100)
        viewModelScope.launch {
            val ok = app.samsungBackend.setLayerSaturation(pkg, clamped)
            if (ok) {
                val updatedMap = _uiState.value.prefs.perAppSaturation.toMutableMap().apply {
                    if (clamped == 100) remove(pkg) else put(pkg, clamped)
                }
                updatePrefs { it.copy(perAppSaturation = updatedMap) }
                toast(if (clamped == 100) "Reset $pkg to normal (100%)" else "Set $pkg saturation → $clamped%")
            } else {
                toast("Failed to apply per-app saturation (check root)")
            }
        }
    }

    fun removePerAppSaturation(targetPackage: String) {
        setPerAppSaturation(targetPackage, 100)
    }

    fun resetAllPerAppSaturation() {
        viewModelScope.launch {
            val packages = _uiState.value.prefs.perAppSaturation.keys.toList()
            for (pkg in packages) {
                app.samsungBackend.setLayerSaturation(pkg, 100)
            }
            updatePrefs { it.copy(perAppSaturation = emptyMap()) }
            toast("Reset ${packages.size} per-app saturation rule(s)")
        }
    }

    fun getPassportItems() = com.dinesh.foldcolorlab.root.HardwarePassport.buildItems(
        context = app,
        panel = _uiState.value.activePanel,
        rootState = _uiState.value.rootState,
        samsung = _uiState.value.samsungSettings,
        params = _uiState.value.currentParams,
        cmdColorDisplayEnabled = _uiState.value.prefs.cmdColorDisplayEnabled,
        drmNodesSummary = _uiState.value.probeSections
            .firstOrNull { it.title.startsWith("DRM") }?.content?.lines()?.firstOrNull()
            ?: "card0-DSI-1 / card0-DSI-2",
        panelDetails = _uiState.value.panelDetails,
        perAppRuleCount = _uiState.value.prefs.perAppSaturation.size
    )

    fun getPipelineLayers() = com.dinesh.foldcolorlab.root.HardwarePassport.buildPipelineLayers(
        panel = _uiState.value.activePanel,
        rootState = _uiState.value.rootState,
        samsung = _uiState.value.samsungSettings,
        params = _uiState.value.currentParams,
        cmdColorDisplayEnabled = _uiState.value.prefs.cmdColorDisplayEnabled
    )

    fun getConflicts() = com.dinesh.foldcolorlab.root.HardwarePassport.detectConflicts(
        samsung = _uiState.value.samsungSettings,
        params = _uiState.value.currentParams,
        cmdColorDisplayEnabled = _uiState.value.prefs.cmdColorDisplayEnabled
    )

    fun completeOnboarding() {
        updatePrefs { it.copy(onboardingCompleted = true) }
    }

    fun reopenOnboarding() {
        updatePrefs { it.copy(onboardingCompleted = false) }
    }

    fun getCurrentServiceCallCommand(includeSu: Boolean = true): String {
        val state = _uiState.value
        // Never offer a copyable apply command while a matrix is awaiting confirmation
        // or after a validation/root failure. In those states the safe operation is bypass.
        val unsafeOrPending = state.revertDialog != null || state.safetyBanner != null
        val mat = if (state.currentParams.isStockBypass || unsafeOrPending) null else state.currentMatrix
        return SurfaceFlingerPayload.buildServiceCallCommand(mat, state.prefs.payloadMode, includeSu)
    }

    private fun persistProfiles(list: List<ColorProfile>) {
        _uiState.update { it.copy(profiles = list) }
        viewModelScope.launch { app.repository.saveProfiles(list) }
    }

    fun clearToast() {
        _uiState.update { it.copy(statusToast = null) }
    }

    private fun toast(message: String) {
        _uiState.update { it.copy(statusToast = message) }
    }

    private fun computeWhiteLuminance(matrix: ColorMatrix4x4): Float {
        val (r, g, b) = matrix.transformRgb(1f, 1f, 1f)
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    override fun onCleared() {
        displayManager.unregisterDisplayListener(displayListener)
        cancelRevertCountdown()
        super.onCleared()
    }
}
