package com.dinesh.foldcolorlab.root

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import com.dinesh.foldcolorlab.color.ColorMatrix4x4
import com.dinesh.foldcolorlab.color.PayloadMode
import com.dinesh.foldcolorlab.color.SurfaceFlingerPayload
import com.topjohnwu.superuser.Shell
import com.topjohnwu.superuser.ipc.RootService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

enum class RootState {
    CHECKING,
    ACTIVE_BINDER,
    ACTIVE_SHELL_ONLY,
    INACTIVE
}

/**
 * Manages libsu root lifecycle, RootService Binder IPC, and optional shell fallback.
 * Gracefully degrades when temp root (1Root-v2.0 / CVE-2026-99491) is inactive.
 */
class RootController(private val appContext: Context) {

    private val _rootState = MutableStateFlow(RootState.CHECKING)
    val rootState: StateFlow<RootState> = _rootState.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    @Volatile
    private var controlService: ISurfaceFlingerControl? = null

    private var bound = false

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            controlService = ISurfaceFlingerControl.Stub.asInterface(service)
            _rootState.value = RootState.ACTIVE_BINDER
            _lastError.value = null
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            controlService = null
            bound = false
            _rootState.value = if (Shell.isAppGrantedRoot() == true) {
                RootState.ACTIVE_SHELL_ONLY
            } else {
                RootState.INACTIVE
            }
        }
    }

    suspend fun checkAndBindRoot() = withContext(Dispatchers.IO) {
        _rootState.value = RootState.CHECKING
        val hasRoot = try {
            Shell.getShell().isRoot
        } catch (t: Throwable) {
            _lastError.value = t.message
            false
        }

        if (!hasRoot) {
            _rootState.value = RootState.INACTIVE
            return@withContext
        }

        if (controlService != null) {
            _rootState.value = RootState.ACTIVE_BINDER
            return@withContext
        }

        _rootState.value = RootState.ACTIVE_SHELL_ONLY
        withContext(Dispatchers.Main) {
            if (!bound) {
                try {
                    val intent = Intent(appContext, SurfaceFlingerRootService::class.java)
                    RootService.bind(intent, serviceConnection)
                    bound = true
                } catch (t: Throwable) {
                    _lastError.value = "RootService bind failed: ${t.message}"
                }
            }
        }
    }

    suspend fun applyMatrix(
        matrix: ColorMatrix4x4,
        mode: PayloadMode,
        useShellFallback: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        val state = _rootState.value
        if (state == RootState.INACTIVE || state == RootState.CHECKING) return@withContext false

        if (!useShellFallback) {
            val svc = controlService
            if (svc != null) {
                val ok = try {
                    svc.applyColorMatrix(matrix.m, mode.ordinal)
                } catch (t: Throwable) {
                    _lastError.value = "Binder transact failed: ${t.message}"
                    false
                }
                if (ok) return@withContext true
            }
        }

        // Shell fallback (either explicitly enabled or Binder unavailable)
        val cmd = SurfaceFlingerPayload.buildServiceCallCommand(matrix, mode, wrapWithSu = false)
        val result = runRootCommand(cmd)
        val ok = result.isSuccess
        if (!ok) _lastError.value = "Shell fallback failed: ${result.err}"
        ok
    }

    suspend fun clearMatrix(useShellFallback: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        val state = _rootState.value
        if (state == RootState.INACTIVE || state == RootState.CHECKING) return@withContext false

        if (!useShellFallback) {
            val svc = controlService
            if (svc != null) {
                val ok = try {
                    svc.clearColorMatrix()
                } catch (_: Throwable) {
                    false
                }
                if (ok) return@withContext true
            }
        }

        val cmd = SurfaceFlingerPayload.buildServiceCallCommand(null, PayloadMode.MAT4_16_COL_MAJOR, wrapWithSu = false)
        runRootCommand(cmd).isSuccess
    }

    suspend fun runRootCommand(command: String): ShellResult = withContext(Dispatchers.IO) {
        try {
            val res = Shell.cmd(command).exec()
            ShellResult(
                isSuccess = res.isSuccess,
                out = res.out.joinToString("\n").trim(),
                err = res.err.joinToString("\n").trim()
            )
        } catch (t: Throwable) {
            ShellResult(isSuccess = false, out = "", err = t.message ?: "Shell error")
        }
    }

    fun clearMatrixSync() {
        try {
            val svc = controlService
            if (svc != null && svc.clearColorMatrix()) return
        } catch (_: Throwable) {
            // Fall through to shell
        }
        try {
            Shell.cmd(
                SurfaceFlingerPayload.buildServiceCallCommand(
                    null,
                    PayloadMode.MAT4_16_COL_MAJOR,
                    wrapWithSu = false
                )
            ).submit()
        } catch (_: Throwable) {
            // Ignore when root is inactive
        }
    }

    data class ShellResult(
        val isSuccess: Boolean,
        val out: String,
        val err: String
    )
}
