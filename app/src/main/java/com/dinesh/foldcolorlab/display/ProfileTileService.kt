package com.dinesh.foldcolorlab.display

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.dinesh.foldcolorlab.FoldColorLabApp
import com.dinesh.foldcolorlab.color.AntiBlackoutGuard
import com.dinesh.foldcolorlab.color.ColorMatrixEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Quick Settings Tile: tap to cycle favorite profiles (including Stock Bypass).
 * Only persists and displays a profile after safety validation and root apply succeed.
 */
class ProfileTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val app = applicationContext as FoldColorLabApp
        scope.launch {
            val prefs = app.repository.loadPreferences()
            val profiles = app.repository.loadProfiles()
            val favorites = profiles.filter { it.isFavorite }.ifEmpty { profiles }
            if (favorites.isEmpty()) return@launch

            val currentIdx = favorites.indexOfFirst { it.id == prefs.activeProfileId }
            val next = favorites[(currentIdx + 1) % favorites.size]

            app.rootController.checkAndBindRoot()

            val applied = if (next.params.isStockBypass) {
                app.rootController.clearMatrix(prefs.useShellFallback)
            } else {
                val matrix = ColorMatrixEngine.compose(next.params)
                val check = AntiBlackoutGuard.evaluate(matrix, next.params, prefs.expertOverride)
                if (check is AntiBlackoutGuard.ValidationResult.Safe) {
                    app.rootController.applyMatrix(check.matrix, prefs.payloadMode, prefs.useShellFallback)
                } else {
                    refreshTile(statusOverride = "Needs app confirmation")
                    return@launch
                }
            }

            if (!applied) {
                refreshTile(statusOverride = "Root inactive / failed")
                return@launch
            }

            var effectivePrefs = prefs.copy(
                activeProfileId = next.id,
                coverProfileId = if (prefs.linkedPanels) next.id else prefs.coverProfileId,
                innerProfileId = if (prefs.linkedPanels) next.id else prefs.innerProfileId
            )

            val recMode = next.recommendedScreenMode
            val recVivid = next.recommendedVividness
            if ((recMode != null || recVivid != null) && effectivePrefs.autoApplyVividness) {
                if (effectivePrefs.samsungBaseline == null) {
                    val baseline = app.samsungBackend.captureBaseline()
                    if (baseline.hasReadableValues) {
                        effectivePrefs = effectivePrefs.copy(samsungBaseline = baseline)
                    }
                }
                if (recMode != null) {
                    app.samsungBackend.setScreenMode(recMode)
                }
                if (recVivid != null) {
                    val settings = app.samsungBackend.readCurrent()
                    app.samsungBackend.setVividness(
                        recVivid,
                        effectivePrefs.samsungBaseline?.vividnessKeyUsed ?: settings.vividnessKeyUsed
                    )
                }
            }

            app.repository.savePreferences(effectivePrefs)
            refreshTile()
        }
    }

    private fun refreshTile(statusOverride: String? = null) {
        val tile = qsTile ?: return
        val app = applicationContext as FoldColorLabApp
        val prefs = app.repository.loadPreferencesBlocking()
        val profiles = app.repository.loadProfilesBlocking()
        val active = profiles.firstOrNull { it.id == prefs.activeProfileId }

        tile.label = "FoldColorLab"
        tile.subtitle = statusOverride ?: active?.name ?: "Stock Bypass"
        tile.state = if (active == null || active.params.isStockBypass) {
            Tile.STATE_INACTIVE
        } else {
            Tile.STATE_ACTIVE
        }
        tile.updateTile()
    }
}
