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

            val updatedPrefs = prefs.copy(
                activeProfileId = next.id,
                coverProfileId = if (prefs.linkedPanels) next.id else prefs.coverProfileId,
                innerProfileId = if (prefs.linkedPanels) next.id else prefs.innerProfileId
            )
            app.repository.savePreferences(updatedPrefs)
            app.rootController.checkAndBindRoot()

            if (next.params.isStockBypass) {
                app.rootController.clearMatrix(updatedPrefs.useShellFallback)
            } else {
                val matrix = ColorMatrixEngine.compose(next.params)
                val check = AntiBlackoutGuard.evaluate(matrix, next.params, updatedPrefs.expertOverride)
                if (check is AntiBlackoutGuard.ValidationResult.Safe) {
                    app.rootController.applyMatrix(check.matrix, updatedPrefs.payloadMode, updatedPrefs.useShellFallback)
                }
            }
            refreshTile()
        }
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val app = applicationContext as FoldColorLabApp
        val prefs = app.repository.loadPreferencesBlocking()
        val profiles = app.repository.loadProfilesBlocking()
        val active = profiles.firstOrNull { it.id == prefs.activeProfileId }

        tile.label = "FoldColorLab"
        tile.subtitle = active?.name ?: "Stock Bypass"
        tile.state = if (active == null || active.params.isStockBypass) {
            Tile.STATE_INACTIVE
        } else {
            Tile.STATE_ACTIVE
        }
        tile.updateTile()
    }
}
