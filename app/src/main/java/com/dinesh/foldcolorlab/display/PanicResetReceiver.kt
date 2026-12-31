package com.dinesh.foldcolorlab.display

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dinesh.foldcolorlab.FoldColorLabApp
import com.dinesh.foldcolorlab.data.StarterPresets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Instant Panic Reset triggered from the persistent foreground notification.
 * Immediately clears SurfaceFlinger 1015 (i32 0), persists Stock Bypass so the
 * background monitor will not re-apply the old profile, and restores the captured
 * Samsung baseline Vividness if available.
 */
class PanicResetReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_PANIC_RESET) return
        val app = context.applicationContext as FoldColorLabApp
        val pendingResult = goAsync()

        app.rootController.clearMatrixSync()
        val prefs = app.repository.loadPreferencesBlocking()
        val stockPrefs = prefs.copy(
            activeProfileId = StarterPresets.ID_STOCK_BYPASS,
            coverProfileId = StarterPresets.ID_STOCK_BYPASS,
            innerProfileId = StarterPresets.ID_STOCK_BYPASS
        )
        app.repository.savePreferencesBlocking(stockPrefs)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val baseline = stockPrefs.samsungBaseline
                val baselineVivid = baseline?.vividnessIntensity
                if (baselineVivid != null) {
                    app.samsungBackend.setVividness(baselineVivid, baseline.vividnessKeyUsed)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_PANIC_RESET = "com.dinesh.foldcolorlab.ACTION_PANIC_RESET"
    }
}
