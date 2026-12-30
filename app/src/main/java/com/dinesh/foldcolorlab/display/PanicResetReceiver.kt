package com.dinesh.foldcolorlab.display

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dinesh.foldcolorlab.FoldColorLabApp

/**
 * Instant Panic Reset triggered from the persistent foreground notification.
 * Immediately clears SurfaceFlinger 1015 (i32 0).
 */
class PanicResetReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_PANIC_RESET) {
            val app = context.applicationContext as FoldColorLabApp
            app.rootController.clearMatrixSync()
        }
    }

    companion object {
        const val ACTION_PANIC_RESET = "com.dinesh.foldcolorlab.ACTION_PANIC_RESET"
    }
}
