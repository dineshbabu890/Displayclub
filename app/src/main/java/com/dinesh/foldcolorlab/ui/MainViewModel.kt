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
                val prefs = _uiState.value.prefs
                if (params.isStockBypass) {
                    app.rootController.clearMatrix(prefs.useShellFallback)
                } else {
                    app.rootController.applyMatrix(matrix, prefs.payloadMode, prefs.useShellFallback)
                }
            }
        }
    }

    private fun loadInitialState() {
        viewModelScope.launch {
            val profiles = app.repository.loadProfiles()
            val prefs = app.repository.loadPreferences()
            val panel = FoldPanelClassifier.classifyActivePanel(app)
            val profileId = resolveProfileId(prefs, panel.panelType)
            val active = profiles.firstOrNull { it.id == profileId } ?: profiles.firstOrNull()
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
            if (prefs.autoSwitchEnabled) {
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
                    applyParamsLocallyAndLive(profile.params, forceSafeCheck = true)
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
            refreshSamsungSettings()
            val state = app.rootController.rootState.value
            val msg = when (state) {
                RootState.ACTIVE_BINDER -> "Root active (Binder RootService)"
                RootState.ACTIVE_SHELL_ONLY -> "Root active (shell fallback ready)"
                else -> "Temp root still inactive"
            }
            toast(msg)
        }
    }

    fun updateParams(transform: (ColorCalibrationParams) -> ColorCalibrationParams) {
        val updated = transform(_uiState.value.currentParams).copy(isStockBypass = false)
        applyParamsLocallyAndLive(updated, forceSafeCheck = false)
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
        applyParamsLocallyAndLive(updated, forceSafeCheck = true)
    }

    private fun applyParamsLocallyAndLive(
        params: ColorCalibrationParams,
        forceSafeCheck: Boolean
    ) {
        val matrix = ColorMatrixEngine.compose(params)
        val validation = AntiBlackoutGuard.evaluate(
            matrix = matrix,
            params = params,
            expertOverride = _uiState.value.prefs.expertOverride
        )

        when (validation) {
            is AntiBlackoutGuard.ValidationResult.Rejected -> {
                _uiState.update {
                    it.copy(
                        safetyBanner = validation.reason,
                        currentParams = params,
                        currentMatrix = validation.clampedFallback,
                        whiteLuminance = computeWhiteLuminance(validation.clampedFallback),
                        clippingReport = AntiBlackoutGuard.analyzeClipping(validation.clampedFallback)
                    )
                }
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
                if (forceSafeCheck || revertJob == null) {
                    startRevertCountdown(validation.reason, validation.matrix)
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

    private fun startRevertCountdown(reason: String, matrix: ColorMatrix4x4) {
        revertJob?.cancel()
        revertJob = viewModelScope.launch {
            for (sec in AntiBlackoutGuard.REVERT_COUNTDOWN_SECONDS downTo 1) {
                _uiState.update {
                    it.copy(revertDialog = RevertDialogState(sec, reason, matrix))
                }
                delay(1000L)
            }
            panicResetToStock()
            toast("Auto-reverted to Stock (10s timeout)")
        }
    }

    fun confirmExtremeMatrix() {
        cancelRevertCountdown()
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
                isHoldBypassActive = false
            )
        }
        viewModelScope.launch {
            app.rootController.clearMatrix(_uiState.value.prefs.useShellFallback)
            updatePrefs { it.copy(activeProfileId = StarterPresets.ID_STOCK_BYPASS) }
        }
        toast("Reset to Stock Bypass (1015 i32 0)")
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
        applyParamsLocallyAndLive(identity, forceSafeCheck = false)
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
        applyParamsLocallyAndLive(profile.params, forceSafeCheck = true)
        val recVivid = profile.recommendedVividness
        if (recVivid != null && _uiState.value.prefs.autoApplyVividness) {
            viewModelScope.launch {
                val key = _uiState.value.samsungSettings.vividnessKeyUsed
                app.samsungBackend.setVividness(recVivid, key)
                refreshSamsungSettings()
            }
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
        updatePrefs { it.copy(autoSwitchEnabled = enabled) }
        if (enabled) {
            DisplayProfileMonitorService.start(app)
            toast("Auto Cover↔Inner monitor enabled")
        } else {
            DisplayProfileMonitorService.stop(app)
            toast("Auto monitor stopped")
        }
    }

    fun refreshSamsungSettings() {
        viewModelScope.launch {
            val settings = app.samsungBackend.readCurrent()
            _uiState.update { it.copy(samsungSettings = settings) }
        }
    }

    fun setSamsungScreenMode(mode: Int) {
        viewModelScope.launch {
            val ok = app.samsungBackend.setScreenMode(mode)
            toast(if (ok) "screen_mode_setting = $mode" else "Failed (root inactive or read-only)")
            refreshSamsungSettings()
        }
    }

    fun setSamsungVividness(value: Int) {
        viewModelScope.launch {
            val key = _uiState.value.samsungSettings.vividnessKeyUsed
            val ok = app.samsungBackend.setVividness(value, key)
            toast(if (ok) "$key = $value" else "Failed (key unavailable or root inactive)")
            refreshSamsungSettings()
        }
    }

    fun setSamsungWhiteBalance(r: Int, g: Int, b: Int) {
        viewModelScope.launch {
            val ok = app.samsungBackend.setWhiteBalanceRgb(r, g, b)
            toast(if (ok) "RGB WB updated ($r/$g/$b)" else "Failed (root inactive)")
            refreshSamsungSettings()
        }
    }

    fun resetSamsungBaseline() {
        viewModelScope.launch {
            val okMode = app.samsungBackend.setScreenMode(4)
            val key = _uiState.value.samsungSettings.vividnessKeyUsed
            val okVivid = app.samsungBackend.setVividness(0, key)
            val okWb = app.samsungBackend.setWhiteBalanceRgb(0, 0, 0)
            toast(
                if (okMode && okVivid && okWb) "Samsung baseline reset: Vivid + Step 0 + WB 0/0/0"
                else "Baseline reset partial/failed (check root)"
            )
            refreshSamsungSettings()
        }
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

    fun getCurrentServiceCallCommand(includeSu: Boolean = true): String {
        val state = _uiState.value
        val mat = if (state.currentParams.isStockBypass) null else state.currentMatrix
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
