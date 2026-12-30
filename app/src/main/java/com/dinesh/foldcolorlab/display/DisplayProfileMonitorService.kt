package com.dinesh.foldcolorlab.display

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.dinesh.foldcolorlab.FoldColorLabApp
import com.dinesh.foldcolorlab.MainActivity
import com.dinesh.foldcolorlab.R
import com.dinesh.foldcolorlab.color.AntiBlackoutGuard
import com.dinesh.foldcolorlab.color.ColorMatrixEngine
import com.dinesh.foldcolorlab.data.PanelTarget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Lightweight opt-in foreground service listening to DisplayManager.DisplayListener,
 * ACTION_SCREEN_ON, and optional Screen Mode / Eye Comfort Shield changes to swap
 * Cover ↔ Inner profiles without polling loops.
 */
class DisplayProfileMonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var displayManager: DisplayManager
    private lateinit var app: FoldColorLabApp
    private var lastAppliedPanel: PanelTarget? = null

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = applyForCurrentPanel("display_added")
        override fun onDisplayRemoved(displayId: Int) = applyForCurrentPanel("display_removed")
        override fun onDisplayChanged(displayId: Int) = applyForCurrentPanel("display_changed")
    }

    private val screenOnReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_ON) {
                lastAppliedPanel = null
                applyForCurrentPanel("screen_on")
            }
        }
    }

    private val settingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            val prefs = app.repository.loadPreferencesBlocking()
            if (prefs.reassertOnModeChange) {
                lastAppliedPanel = null
                applyForCurrentPanel("mode_change")
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        app = applicationContext as FoldColorLabApp
        displayManager = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification("Monitoring Cover ↔ Inner"))

        displayManager.registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))
        registerReceiver(screenOnReceiver, IntentFilter(Intent.ACTION_SCREEN_ON))
        registerSettingsObserver()
        applyForCurrentPanel("start")
    }

    private fun registerSettingsObserver() {
        val uris = listOf(
            Settings.System.getUriFor("screen_mode_setting"),
            Settings.System.getUriFor("blue_light_filter")
        )
        uris.forEach { uri ->
            runCatching {
                contentResolver.registerContentObserver(uri, false, settingsObserver)
            }
        }
    }

    private fun applyForCurrentPanel(reason: String) {
        val info = FoldPanelClassifier.classifyActivePanel(this)
        if (reason == "display_changed" && lastAppliedPanel == info.panelType) return
        lastAppliedPanel = info.panelType

        scope.launch {
            val prefs = app.repository.loadPreferences()
            if (!prefs.autoSwitchEnabled) return@launch
            val profiles = app.repository.loadProfiles()
            val targetId = when {
                prefs.linkedPanels -> prefs.activeProfileId
                info.panelType == PanelTarget.COVER -> prefs.coverProfileId
                else -> prefs.innerProfileId
            }
            val profile = profiles.firstOrNull { it.id == targetId } ?: return@launch

            app.rootController.checkAndBindRoot()
            if (profile.params.isStockBypass) {
                app.rootController.clearMatrix(prefs.useShellFallback)
            } else {
                val matrix = ColorMatrixEngine.compose(profile.params)
                val check = AntiBlackoutGuard.evaluate(matrix, profile.params, prefs.expertOverride)
                if (check is AntiBlackoutGuard.ValidationResult.Safe) {
                    app.rootController.applyMatrix(check.matrix, prefs.payloadMode, prefs.useShellFallback)
                }
            }
            val recVivid = profile.recommendedVividness
            if (recVivid != null && prefs.autoApplyVividness) {
                val settings = app.samsungBackend.readCurrent()
                app.samsungBackend.setVividness(recVivid, settings.vividnessKeyUsed)
            }
            updateNotification("${info.panelType.label} · ${profile.name}")
        }
    }

    private fun createNotificationChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_desc)
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(statusText: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val panicIntent = PendingIntent.getBroadcast(
            this,
            1,
            Intent(this, PanicResetReceiver::class.java).apply {
                action = PanicResetReceiver.ACTION_PANIC_RESET
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_qs_color_lab)
            .setContentTitle("FoldColorLab Active")
            .setContentText(statusText)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, "Reset to Stock", panicIntent)
            .build()
    }

    private fun updateNotification(statusText: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(statusText))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        applyForCurrentPanel("command")
        return START_STICKY
    }

    override fun onDestroy() {
        displayManager.unregisterDisplayListener(displayListener)
        runCatching { unregisterReceiver(screenOnReceiver) }
        runCatching { contentResolver.unregisterContentObserver(settingsObserver) }
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "foldcolorlab_monitor"
        private const val NOTIFICATION_ID = 1015

        fun start(context: Context) {
            val intent = Intent(context, DisplayProfileMonitorService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, DisplayProfileMonitorService::class.java))
        }
    }
}
